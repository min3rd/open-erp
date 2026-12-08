package com.vn9melody.openerp.onprem.spike;

import com.fasterxml.jackson.databind.JsonNode;
import com.google.protobuf.ListValue;
import com.google.protobuf.NullValue;
import com.google.protobuf.Struct;
import com.google.protobuf.Value;
import com.vn9melody.openerp.modules.plugin.data.PluginDataException;
import com.vn9melody.openerp.modules.plugin.data.PluginDataExecutor;
import com.vn9melody.openerp.modules.plugin.data.PluginServiceIdentity;
import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import com.vn9melody.openerp.plugin.sdk.data.PluginDataClient;
import com.vn9melody.openerp.plugin.sdk.data.PluginQueryResult;
import com.vn9melody.openerp.plugin.sdk.runtime.TenantContext;
import jakarta.annotation.Priority;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Alternative;
import jakarta.inject.Inject;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.eclipse.microprofile.config.inject.ConfigProperty;

/**
 * Spike S2: replaces the gRPC transport with a direct call to Core's
 * {@link PluginDataExecutor}. Tenant identity comes from the authenticated
 * request context (gate + SDK filter), never from the plugin payload.
 *
 * <p>This is an alternative bean discovered by Quarkus Arc; the production
 * {@link PluginDataClient} is untouched. It is intentionally a spike module
 * class, not Core code.</p>
 */
@Alternative
@Priority(1000)
@ApplicationScoped
public class SpikeInProcessDataClient extends PluginDataClient {

    @Inject
    PluginDataExecutor executor;

    @Inject
    TenantContext tenantContext;

    @Inject
    SpikeInProcessContext inProcessContext;

    @ConfigProperty(name = "plugin.key", defaultValue = "catalog")
    String defaultPluginKey;

    @ConfigProperty(name = "plugin.scope", defaultValue = "tenant")
    String pluginScope;

    @Override
    public PluginQueryResult query(String queryId, Map<String, ?> params, boolean primary,
                                   String idempotencyKey) {
        try {
            PluginDataExecutor.Result result = executor.execute(identity(), queryId,
                    UUID.randomUUID().toString(), values(params), idempotencyKey);
            return new PluginQueryResult(result.rows(), result.totalRows(), result.affectedRows());
        } catch (PluginDataException e) {
            throw mapError(e);
        }
    }

    @Override
    public List<PluginQueryResult> executeBatch(List<BatchStatement> statements, String idempotencyKey) {
        List<PluginDataExecutor.BatchStatement> mapped = new ArrayList<>(statements.size());
        for (BatchStatement statement : statements) {
            mapped.add(new PluginDataExecutor.BatchStatement(statement.queryId(),
                    UUID.randomUUID().toString(), values(statement.params())));
        }
        try {
            return executor.executeBatch(identity(), mapped, idempotencyKey).stream()
                    .map(result -> new PluginQueryResult(result.rows(), result.totalRows(), result.affectedRows()))
                    .toList();
        } catch (PluginDataException e) {
            throw mapError(e);
        }
    }

    private PluginServiceIdentity identity() {
        UUID tenantId = tenantContext.tenantId();
        if (tenantId == null) {
            throw new ApiException(401, "PLUGIN_DATA_FORBIDDEN",
                    "In-process plugin data requires an authenticated tenant context");
        }
        String pluginKey = inProcessContext.pluginKey();
        if (pluginKey == null || pluginKey.isBlank()) {
            pluginKey = defaultPluginKey;
        }
        PluginServiceIdentity.Scope scope = tenantContext.platform()
                || "platform".equalsIgnoreCase(pluginScope)
                ? PluginServiceIdentity.Scope.SYSTEM
                : PluginServiceIdentity.Scope.TENANT;
        return new PluginServiceIdentity(pluginKey, tenantId, scope);
    }

    private Map<String, Value> values(Map<String, ?> params) {
        Map<String, Value> mapped = new LinkedHashMap<>();
        if (params != null) {
            params.forEach((key, value) -> mapped.put(key, toValue(value)));
        }
        return mapped;
    }

    private static Value toValue(Object raw) {
        if (raw == null) {
            return Value.newBuilder().setNullValue(NullValue.NULL_VALUE).build();
        }
        if (raw instanceof Boolean bool) {
            return Value.newBuilder().setBoolValue(bool).build();
        }
        if (raw instanceof Number number) {
            return Value.newBuilder().setNumberValue(number.doubleValue()).build();
        }
        if (raw instanceof Collection<?> collection) {
            ListValue.Builder list = ListValue.newBuilder();
            collection.forEach(item -> list.addValues(toValue(item)));
            return Value.newBuilder().setListValue(list).build();
        }
        if (raw instanceof Map<?, ?> map) {
            Struct.Builder struct = Struct.newBuilder();
            map.forEach((key, value) -> struct.putFields(String.valueOf(key), toValue(value)));
            return Value.newBuilder().setStructValue(struct).build();
        }
        if (raw instanceof JsonNode node) {
            return Value.newBuilder().setStringValue(node.toString()).build();
        }
        return Value.newBuilder().setStringValue(String.valueOf(raw)).build();
    }

    /** Maps Core data-gateway errors to the same envelope the gRPC client produces. */
    private static ApiException mapError(PluginDataException error) {
        return switch (error.code()) {
            case PLUGIN_NOT_ACTIVE -> new ApiException(409, error.getMessage(), "Plugin is not active");
            case QUERY_NOT_FOUND -> new ApiException(403, error.getMessage(), "Query is not allowed");
            case INVALID_QUERY, PARAM_INVALID, PARAM_MISSING ->
                    new ApiException(400, error.getMessage(), "Plugin query is invalid");
            case IDEMPOTENCY_CONFLICT -> new ApiException(409, error.getMessage(), "Idempotency conflict");
            default -> new ApiException(500, error.getMessage(), "Plugin data execution failed");
        };
    }
}
