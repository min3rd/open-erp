package com.vn9melody.openerp.core.datasource;

import com.vn9melody.openerp.core.api.ApiException;
import com.vn9melody.openerp.core.context.TenantRequestContext;
import com.vn9melody.openerp.core.enums.PluginDbReadFailureCode;
import com.vn9melody.openerp.core.observability.DbReadRouteDecisionAuditor;
import io.quarkus.redis.datasource.RedisDataSource;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.time.Instant;
import java.util.UUID;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

/**
 * Explicit read/write routing decisions with fail-closed replica reads
 * (ADR-S19-002; reopened by ADR-S21-004 §7.1 / DES-DB §17.2 / AC-S21-10).
 *
 * <p>Writes always go to the primary. A read may use the replica only when all
 * of these hold: {@code read.enabled}, no mutation in the current request
 * (L1 {@link WriteTracker}), no Redis {@code ryw:} marker (L2), no
 * {@code strong} header, a fresh lag sample with {@code lag <= threshold}
 * (proposed 5s, O-R21-05), and a healthy replica. Any eligibility miss is an
 * explicit, audited {@code PRIMARY_FALLBACK} to the fresh primary; a lag that
 * is missing/stale/unknown/exceeded or an unhealthy replica is a
 * {@code HARD_ERROR} with a canonical code. Stale data is never returned.</p>
 */
@ApplicationScoped
public class ReadWriteRoutingService {

    private static final Logger LOG = Logger.getLogger(ReadWriteRoutingService.class);
    public static final String RYW_KEY_PREFIX = "ryw:";
    public static final String STRONG_CONSISTENCY = "strong";

    @Inject
    WriteTracker writeTracker;

    @Inject
    TenantRequestContext tenantRequestContext;

    @Inject
    RedisDataSource redis;

    @Inject
    ReplicaLagSampleStore lagSampleStore;

    @Inject
    DbReadRouteDecisionAuditor auditor;

    @ConfigProperty(name = "openerp.datasource.read.enabled", defaultValue = "false")
    boolean readEnabled;

    @ConfigProperty(name = "openerp.datasource.read-your-writes-ttl-seconds", defaultValue = "2")
    long readYourWritesTtlSeconds;

    @ConfigProperty(name = "openerp.datasource.replica-lag-threshold-seconds", defaultValue = "5")
    long replicaLagThresholdSeconds;

    @ConfigProperty(name = "openerp.datasource.replica-lag-ttl-seconds", defaultValue = "2")
    long lagSampleTtlSeconds;

    @ConfigProperty(name = "openerp.datasource.replica.db-key", defaultValue = "shared")
    String replicaDbKey;

    public boolean isReadEnabled() {
        return readEnabled;
    }

    /** Backward-compatible predicate: true only for the audited REPLICA_OK route. */
    public boolean shouldUseRead(String consistencyHeader) {
        return routeDecision(consistencyHeader).datasource() == RoutedDatasource.READ;
    }

    /** Backward-compatible route accessor; a fail-closed decision throws. */
    public RoutedDatasource route(String consistencyHeader) {
        RoutingDecision decision = routeDecision(consistencyHeader);
        if (decision.hardError()) {
            throw hardErrorException(decision);
        }
        return decision.datasource();
    }

    /**
     * Full, audited decision. This is the entry point the read executor must
     * use: no caller may open a replica connection without passing through it.
     */
    public RoutingDecision routeDecision(String consistencyHeader) {
        RoutingDecision decision = decide(consistencyHeader);
        auditor.record(decision, currentTenantId(), currentUserId(),
            tenantRequestContext.getPluginKey(), tenantRequestContext.getQueryId());
        return decision;
    }

    private RoutingDecision decide(String consistencyHeader) {
        if (!readEnabled) {
            return RoutingDecision.fallback("read_disabled");
        }
        if (hasWrittenInCurrentRequest()) {
            return RoutingDecision.fallback("write_in_current_request");
        }
        if (consistencyHeader != null && STRONG_CONSISTENCY.equalsIgnoreCase(consistencyHeader.trim())) {
            return RoutingDecision.fallback("strong_consistency_requested");
        }

        UUID tenantId = currentTenantId();
        UUID userId = currentUserId();
        if (tenantId != null && userId != null) {
            try {
                String marker = redis.value(String.class).get(rywKey(tenantId, userId));
                if (marker != null && !marker.isBlank()) {
                    return RoutingDecision.fallback("ryw_marker_present");
                }
            } catch (RuntimeException e) {
                LOG.debugf("Read-your-writes marker check failed, falling back to primary: %s", e.getMessage());
                return RoutingDecision.fallback("ryw_check_failed");
            }
        }

        ReplicaLagSample sample = lagSampleStore.readLatest(replicaDbKey);
        if (sample == null) {
            return RoutingDecision.hardError(
                PluginDbReadFailureCode.PLUGIN_DB_READ_REPLICA_LAG_UNKNOWN, "lag_sample_missing", null);
        }
        if (sample.isStale(lagSampleTtlSeconds, Instant.now())) {
            return RoutingDecision.hardError(
                PluginDbReadFailureCode.PLUGIN_DB_READ_REPLICA_LAG_UNKNOWN, "lag_sample_stale", sample);
        }
        if (sample.lagState() == ReplicaLagSample.LagState.UNKNOWN || sample.lagMs() == null) {
            return RoutingDecision.hardError(
                PluginDbReadFailureCode.PLUGIN_DB_READ_REPLICA_LAG_UNKNOWN, "lag_measurement_unknown", sample);
        }
        if (!sample.healthy()) {
            return RoutingDecision.hardError(
                PluginDbReadFailureCode.PLUGIN_DB_READ_REPLICA_UNAVAILABLE, "replica_unhealthy", sample);
        }
        if (sample.lagMs() > Math.max(0, replicaLagThresholdSeconds) * 1000L) {
            return RoutingDecision.hardError(
                PluginDbReadFailureCode.PLUGIN_DB_READ_REPLICA_LAG, "lag_exceeds_threshold", sample);
        }
        return RoutingDecision.replicaOk(sample);
    }

    /** Converts a fail-closed decision into the canonical 4-archetype error code. */
    public ApiException hardErrorException(RoutingDecision decision) {
        if (decision == null || !decision.hardError() || decision.code() == null) {
            return new ApiException(503, PluginDbReadFailureCode.PLUGIN_DB_ROUTE_FAILED.code(),
                "Read route failed closed", new java.util.HashMap<>());
        }
        return new ApiException(503, decision.code().code(),
            "Replica read failed closed; no stale data was served", decision.errorParams(replicaLagThresholdSeconds));
    }

    public long replicaLagThresholdSeconds() {
        return replicaLagThresholdSeconds;
    }

    /** Marks the current request as a mutation so every later read uses the primary. */
    public void markMutationInCurrentRequest() {
        markWriteInCurrentRequest();
        // S21-078 routing evidence: writes never consult the replica. Emit the
        // same auditable action as read decisions so the scale harness can prove
        // the write route is the primary while GETs are READ above.
        LOG.infof(
            "action=%s tenant=%s plugin=%s decision=WRITE_PRIMARY code=NONE route=WRITE "
                + "lag_ms=- lag_state=- lag_source=- reason=mutation_in_request",
            DbReadRouteDecisionAuditor.ACTION,
            currentTenantId() == null ? "-" : currentTenantId(),
            tenantRequestContext.getPluginKey() == null || tenantRequestContext.getPluginKey().isBlank()
                ? "-" : tenantRequestContext.getPluginKey());
    }

    /** Records a successful mutation for L1 and L2 read-your-writes. */
    public void recordMutation(UUID tenantId, UUID userId) {
        markWriteInCurrentRequest();
        if (!readEnabled || tenantId == null || userId == null) {
            return;
        }
        try {
            redis.value(String.class).setex(rywKey(tenantId, userId), readYourWritesTtlSeconds, "1");
        } catch (RuntimeException e) {
            LOG.debugf("Read-your-writes marker write failed: %s", e.getMessage());
        }
    }

    public String rywKey(UUID tenantId, UUID userId) {
        return RYW_KEY_PREFIX + tenantId + ":" + userId;
    }

    private boolean hasWrittenInCurrentRequest() {
        try {
            return writeTracker.hasWritten();
        } catch (RuntimeException e) {
            // Cannot prove the request is clean -> fail closed to the primary.
            LOG.debugf("Write tracker state unavailable, using primary: %s", e.getMessage());
            return true;
        }
    }

    private void markWriteInCurrentRequest() {
        try {
            writeTracker.markWrite();
        } catch (RuntimeException e) {
            LOG.debugf("Write tracker not active: %s", e.getMessage());
        }
    }

    private UUID currentTenantId() {
        try {
            return tenantRequestContext.getTenantId();
        } catch (RuntimeException e) {
            return null;
        }
    }

    private UUID currentUserId() {
        try {
            return tenantRequestContext.getUserId();
        } catch (RuntimeException e) {
            return null;
        }
    }

    public enum RoutedDatasource {
        WRITE,
        READ
    }
}
