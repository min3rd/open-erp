package com.vn9melody.openerp.plugin.sdk.data;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.util.List;
import java.util.Map;

/**
 * Backwards-compatible entry point for the nine plugins that inject this
 * client. Every call is delegated to {@link PluginDataAccess}, which selects
 * GATEWAY/DIRECT/SHADOW_READ from {@code plugin.data.mode}; no plugin source
 * change is required for the Sprint 21 rollout.
 *
 * @deprecated migrate new plugin code to {@link PluginDataAccess} and
 *         {@link PluginDbClient}; this class is removed after P4
 *         (ADR-S21-003 section 2.2.1).
 */
@Deprecated
@ApplicationScoped
public class PluginDataClient {

    private final PluginDataAccess dataAccess;

    @Inject
    public PluginDataClient(PluginDataAccess dataAccess) {
        this.dataAccess = dataAccess;
    }

    /**
     * Kept for existing plugin unit-test subclasses that instantiate the
     * client directly and override the methods they use. Production code must
     * use CDI injection.
     */
    protected PluginDataClient() {
        this.dataAccess = null;
    }

    public PluginQueryResult query(String queryId, Map<String, ?> params) {
        return access().query(queryId, params);
    }

    public PluginQueryResult query(String queryId, Map<String, ?> params, boolean primary) {
        return access().query(queryId, params, primary);
    }

    /** WRITE call with an auto-generated idempotency key. */
    public PluginQueryResult write(String queryId, Map<String, ?> params) {
        return access().write(queryId, params);
    }

    public PluginQueryResult query(String queryId, Map<String, ?> params, boolean primary,
                                   String idempotencyKey) {
        return access().query(queryId, params, primary, idempotencyKey);
    }

    /** Dual-mode read pairing a gateway {@code queryId} with a direct {@link PluginSqlQuery}. */
    public PluginQueryResult query(String queryId, PluginSqlQuery sql, Map<String, ?> gatewayParams) {
        return query(queryId, sql, gatewayParams, false);
    }

    /** Dual-mode read pairing a gateway {@code queryId} with a direct {@link PluginSqlQuery}. */
    public PluginQueryResult query(String queryId, PluginSqlQuery sql, Map<String, ?> gatewayParams,
                                   boolean primary) {
        if (dataAccess == null) {
            return primary ? query(queryId, gatewayParams, true) : query(queryId, gatewayParams);
        }
        return dataAccess.query(queryId, sql, gatewayParams, primary);
    }

    /** Dual-mode write pairing a gateway {@code queryId} with a direct {@link PluginSqlQuery}. */
    public PluginQueryResult write(String queryId, PluginSqlQuery sql, Map<String, ?> gatewayParams) {
        if (dataAccess == null) {
            return write(queryId, gatewayParams);
        }
        return dataAccess.write(queryId, sql, gatewayParams);
    }

    public record BatchStatement(String queryId, Map<String, ?> params) {}

    public List<PluginQueryResult> executeBatch(List<BatchStatement> statements) {
        return access().executeBatch(convert(statements));
    }

    public List<PluginQueryResult> executeBatch(List<BatchStatement> statements, String idempotencyKey) {
        return access().executeBatch(convert(statements), idempotencyKey);
    }

    /** Q13 health object (never a bare scalar status). */
    public PluginDbHealthSummary health() {
        return access().health();
    }

    private PluginDataAccess access() {
        if (dataAccess == null) {
            throw new IllegalStateException(
                    "PluginDataClient must be injected; use PluginDataAccess in new code");
        }
        return dataAccess;
    }

    private static List<PluginDataBatchStatement> convert(List<BatchStatement> statements) {
        if (statements == null) {
            return List.of();
        }
        return statements.stream()
                .map(statement -> new PluginDataBatchStatement(statement.queryId(), statement.params()))
                .toList();
    }
}
