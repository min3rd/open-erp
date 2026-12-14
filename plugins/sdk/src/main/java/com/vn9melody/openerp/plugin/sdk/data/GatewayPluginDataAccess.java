package com.vn9melody.openerp.plugin.sdk.data;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Typed;
import jakarta.inject.Inject;
import java.util.List;
import java.util.Map;

/**
 * GATEWAY implementation: wraps the legacy gRPC/token data gateway
 * (SOL-S05-002) without changing its behaviour. Used by default and as the
 * rollback path.
 */
@ApplicationScoped
@Typed(GatewayPluginDataAccess.class)
public class GatewayPluginDataAccess implements PluginDataAccess {

    private final PluginDataGatewayTransport transport;
    private final PluginDataSettings settings;

    @Inject
    public GatewayPluginDataAccess(PluginDataGatewayTransport transport, PluginDataSettings settings) {
        this.transport = transport;
        this.settings = settings;
    }

    @Override
    public PluginQueryResult query(String queryId, Map<String, ?> params) {
        return transport.query(queryId, params);
    }

    @Override
    public PluginQueryResult query(String queryId, Map<String, ?> params, boolean primary) {
        return transport.query(queryId, params, primary);
    }

    @Override
    public PluginQueryResult write(String queryId, Map<String, ?> params) {
        return transport.write(queryId, params);
    }

    @Override
    public PluginQueryResult query(String queryId, Map<String, ?> params, boolean primary, String idempotencyKey) {
        return transport.query(queryId, params, primary, idempotencyKey);
    }

    @Override
    public PluginQueryResult query(String queryId, PluginSqlQuery sql, Map<String, ?> gatewayParams) {
        return query(queryId, gatewayParams);
    }

    @Override
    public PluginQueryResult query(String queryId, PluginSqlQuery sql, Map<String, ?> gatewayParams,
                                   boolean primary) {
        return query(queryId, gatewayParams, primary);
    }

    @Override
    public PluginQueryResult write(String queryId, PluginSqlQuery sql, Map<String, ?> gatewayParams) {
        return write(queryId, gatewayParams);
    }

    @Override
    public List<PluginQueryResult> executeBatch(List<PluginDataBatchStatement> statements) {
        return transport.executeBatch(statements);
    }

    @Override
    public List<PluginQueryResult> executeBatch(List<PluginDataBatchStatement> statements, String idempotencyKey) {
        return transport.executeBatch(statements, idempotencyKey);
    }

    @Override
    public PluginDbHealthSummary health() {
        return PluginDbHealthSummary.unknown(settings.staleAfterSeconds());
    }
}
