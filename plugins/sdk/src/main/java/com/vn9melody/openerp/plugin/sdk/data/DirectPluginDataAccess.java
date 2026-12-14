package com.vn9melody.openerp.plugin.sdk.data;

import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Instance;
import jakarta.enterprise.inject.Typed;
import jakarta.inject.Inject;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * DIRECT implementation (DES-ARCH-S21-001 sections 6 and 10). Reads/writes
 * go through {@link PluginDbClient}; legacy named-query calls are translated
 * only when a {@link PluginQueryRegistry} is provided, otherwise they fail
 * with {@code PLUGIN_DATA_PROTOCOL_RETIRED} as specified by ADR-S21-003.
 */
@ApplicationScoped
@Typed(DirectPluginDataAccess.class)
public class DirectPluginDataAccess implements PluginDataAccess {

    private final PluginDbClient client;
    private final PluginQueryRegistry registry;

    @Inject
    public DirectPluginDataAccess(PluginDbClient client, Instance<PluginQueryRegistry> registry) {
        this(client, registry.isUnsatisfied() ? null : registry.get());
    }

    public DirectPluginDataAccess(PluginDbClient client, PluginQueryRegistry registry) {
        this.client = client;
        this.registry = registry;
    }

    @Override
    public PluginQueryResult query(String queryId, Map<String, ?> params) {
        return query(queryId, params, false, null);
    }

    @Override
    public PluginQueryResult query(String queryId, Map<String, ?> params, boolean primary) {
        return query(queryId, params, primary, null);
    }

    @Override
    public PluginQueryResult write(String queryId, Map<String, ?> params) {
        PluginQueryDefinition definition = definition(queryId);
        Object[] args = arguments(definition, params);
        int affected = client.update(definition.sql(), args);
        return new PluginQueryResult(List.of(), 0, affected);
    }

    @Override
    public PluginQueryResult query(String queryId, Map<String, ?> params, boolean primary, String idempotencyKey) {
        PluginQueryDefinition definition = definition(queryId);
        Object[] args = arguments(definition, params);
        if (definition.write()) {
            int affected = client.update(definition.sql(), args);
            return new PluginQueryResult(List.of(), 0, affected);
        }
        List<Map<String, Object>> rows = primary
                ? client.queryMapsPrimary(definition.sql(), args)
                : client.queryMaps(definition.sql(), args);
        return new PluginQueryResult(rows, rows.size(), 0);
    }

    @Override
    public PluginQueryResult query(String queryId, PluginSqlQuery sql, Map<String, ?> gatewayParams) {
        return query(queryId, sql, gatewayParams, false);
    }

    @Override
    public PluginQueryResult query(String queryId, PluginSqlQuery sql, Map<String, ?> gatewayParams,
                                   boolean primary) {
        PluginSqlQuery required = requireSql(queryId, sql);
        if (required.write()) {
            return executeSqlWrite(required);
        }
        if (required.hasCountSql()) {
            PageResult<Map<String, Object>> page = client.queryMapsPage(
                    required.sql(), required.countSql(), required.args(), required.countArgs(), primary);
            return new PluginQueryResult(page.rows(), page.totalRows(), 0);
        }
        Object[] args = required.argsArray();
        List<Map<String, Object>> rows = primary
                ? client.queryMapsPrimary(required.sql(), args)
                : client.queryMaps(required.sql(), args);
        return new PluginQueryResult(rows, 0, 0);
    }

    @Override
    public PluginQueryResult write(String queryId, PluginSqlQuery sql, Map<String, ?> gatewayParams) {
        return executeSqlWrite(requireSql(queryId, sql));
    }

    private PluginQueryResult executeSqlWrite(PluginSqlQuery sql) {
        Object[] args = sql.argsArray();
        if (sql.returnsRows()) {
            List<Map<String, Object>> rows = client.writeReturningMaps(sql.sql(), args);
            return new PluginQueryResult(rows, 0, rows.size());
        }
        int affected = client.update(sql.sql(), args);
        return new PluginQueryResult(List.of(), 0, affected);
    }

    private static PluginSqlQuery requireSql(String queryId, PluginSqlQuery sql) {
        if (sql == null) {
            throw new ApiException(400, PluginDbErrorCode.PLUGIN_DB_REQUEST_INVALID,
                    "Direct SQL query is required in DIRECT mode",
                    Map.of("query_id", String.valueOf(queryId)));
        }
        return sql;
    }

    @Override
    public List<PluginQueryResult> executeBatch(List<PluginDataBatchStatement> statements) {
        return executeBatch(statements, null);
    }

    @Override
    public List<PluginQueryResult> executeBatch(List<PluginDataBatchStatement> statements, String idempotencyKey) {
        if (statements == null || statements.isEmpty()) {
            return List.of();
        }
        return client.transaction(session -> {
            List<PluginQueryResult> results = new ArrayList<>(statements.size());
            for (PluginDataBatchStatement statement : statements) {
                PluginQueryDefinition definition = definition(statement.queryId());
                Object[] args = arguments(definition, statement.params());
                if (definition.write()) {
                    results.add(new PluginQueryResult(List.of(), 0,
                            session.update(definition.sql(), args)));
                } else {
                    List<Map<String, Object>> rows = session.queryMaps(definition.sql(), args);
                    results.add(new PluginQueryResult(rows, rows.size(), 0));
                }
            }
            return results;
        });
    }

    @Override
    public PluginDbHealthSummary health() {
        return client.healthSummary();
    }

    private PluginQueryDefinition definition(String queryId) {
        if (registry != null) {
            return registry.find(queryId).orElseThrow(() -> retired(queryId));
        }
        throw retired(queryId);
    }

    private static ApiException retired(String queryId) {
        return new ApiException(410, PluginDbErrorCode.PLUGIN_DATA_PROTOCOL_RETIRED,
                "Named query descriptors are retired in DIRECT mode; use PluginDbClient SQL/ORM",
                Map.of("query_id", String.valueOf(queryId)));
    }

    private static Object[] arguments(PluginQueryDefinition definition, Map<String, ?> params) {
        Map<String, ?> values = params == null ? Map.of() : params;
        return definition.parameterOrder().stream().map(values::get).toArray();
    }
}
