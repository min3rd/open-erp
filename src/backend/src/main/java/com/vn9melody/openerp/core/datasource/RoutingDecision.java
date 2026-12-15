package com.vn9melody.openerp.core.datasource;

import com.vn9melody.openerp.core.enums.PluginDbReadFailureCode;
import com.vn9melody.openerp.core.datasource.ReadWriteRoutingService.RoutedDatasource;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Explicit outcome of one read-routing decision (ADR-S21-004 §7.1).
 *
 * <p>Every branch is auditable. {@code REPLICA_OK} is the only branch allowed to
 * touch the read datasource. {@code PRIMARY_FALLBACK} is an explicit, audited
 * route to the fresh primary. {@code HARD_ERROR} carries a canonical trigger
 * code and must be converted to an error envelope before any read runs.</p>
 */
public record RoutingDecision(
    RoutedDatasource datasource,
    String decision,
    PluginDbReadFailureCode code,
    boolean hardError,
    String reason,
    Long lagMs,
    String lagState,
    String lagSource
) {

    public static final String REPLICA_OK = "REPLICA_OK";
    public static final String PRIMARY_FALLBACK = "PRIMARY_FALLBACK";
    public static final String HARD_ERROR = "HARD_ERROR";

    public static RoutingDecision replicaOk(ReplicaLagSample sample) {
        return new RoutingDecision(RoutedDatasource.READ, REPLICA_OK, null, false,
            "all_replica_conditions_met", sample.lagMs(), sample.lagState().name(), sample.lagSource());
    }

    public static RoutingDecision fallback(String reason) {
        return new RoutingDecision(RoutedDatasource.WRITE, PRIMARY_FALLBACK,
            PluginDbReadFailureCode.PLUGIN_DB_READ_FALLBACK_PRIMARY, false, reason, null, null, null);
    }

    public static RoutingDecision hardError(PluginDbReadFailureCode code, String reason, ReplicaLagSample sample) {
        return new RoutingDecision(RoutedDatasource.WRITE, HARD_ERROR, code, true, reason,
            sample == null ? null : sample.lagMs(),
            sample == null ? "missing" : sample.lagState().name(),
            sample == null ? "unavailable" : sample.lagSource());
    }

    /** Non-PII interpolation parameters for the canonical error envelope. */
    public Map<String, Object> errorParams(long thresholdSeconds) {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("reason", reason == null ? "unspecified" : reason);
        params.put("lag_state", lagState == null ? "missing" : lagState);
        if (lagMs != null) {
            params.put("lag_ms", lagMs);
        }
        params.put("threshold_ms", Math.max(0, thresholdSeconds) * 1000L);
        if (lagSource != null) {
            params.put("lag_source", lagSource);
        }
        return Map.copyOf(params);
    }
}
