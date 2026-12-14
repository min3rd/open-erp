package com.vn9melody.openerp.plugin.sdk.data;

import java.util.List;
import java.util.Map;

/**
 * Data access facade selected by {@code plugin.data.mode} (DES-ARCH-S21-001
 * section 10). The legacy named-query contract is preserved for the nine
 * plugins that inject {@link PluginDataClient}; direct mode additionally
 * exposes SQL/ORM through {@link PluginDbClient}.
 */
public interface PluginDataAccess {

    PluginQueryResult query(String queryId, Map<String, ?> params);

    PluginQueryResult query(String queryId, Map<String, ?> params, boolean primary);

    PluginQueryResult write(String queryId, Map<String, ?> params);

    PluginQueryResult query(String queryId, Map<String, ?> params, boolean primary, String idempotencyKey);

    /** Dual-mode read pairing a gateway {@code queryId} with a direct {@link PluginSqlQuery}. */
    default PluginQueryResult query(String queryId, PluginSqlQuery sql, Map<String, ?> gatewayParams) {
        return query(queryId, sql, gatewayParams, false);
    }

    /** Dual-mode read pairing a gateway {@code queryId} with a direct {@link PluginSqlQuery}. */
    PluginQueryResult query(String queryId, PluginSqlQuery sql, Map<String, ?> gatewayParams, boolean primary);

    /** Dual-mode write pairing a gateway {@code queryId} with a direct {@link PluginSqlQuery}. */
    PluginQueryResult write(String queryId, PluginSqlQuery sql, Map<String, ?> gatewayParams);

    List<PluginQueryResult> executeBatch(List<PluginDataBatchStatement> statements);

    List<PluginQueryResult> executeBatch(List<PluginDataBatchStatement> statements, String idempotencyKey);

    /** Q13 health object; never a bare scalar status. */
    PluginDbHealthSummary health();
}
