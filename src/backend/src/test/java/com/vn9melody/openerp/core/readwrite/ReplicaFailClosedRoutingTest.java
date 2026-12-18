package com.vn9melody.openerp.core.readwrite;

import com.vn9melody.openerp.core.api.ApiException;
import com.vn9melody.openerp.core.context.TenantRequestContext;
import com.vn9melody.openerp.core.datasource.ReadWriteRoutingService;
import com.vn9melody.openerp.core.datasource.ReplicaLagSample;
import com.vn9melody.openerp.core.datasource.ReplicaLagSampleStore;
import com.vn9melody.openerp.core.datasource.RoutingDecision;
import com.vn9melody.openerp.core.datasource.WriteTracker;
import com.vn9melody.openerp.core.enums.PluginDbReadFailureCode;
import io.agroal.api.AgroalDataSource;
import io.quarkus.arc.Arc;
import io.quarkus.redis.datasource.RedisDataSource;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.time.Instant;
import java.util.UUID;
import com.vn9melody.openerp.support.ReadReplicaTestProfile;
import io.quarkus.test.junit.TestProfile;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * TASK-633 / AC-S21-10: sample-driven fail-closed injection (ADR-S21-004
 * §7.1.1). Uses real PostgreSQL primary and real Redis; the lag sample is
 * injected through the same Redis key the production probe publishes to.
 * Real-replica injection (WAL pause / stop replica) lives in
 * {@code ReplicaLagProbeIntegrationTest} and is gated on a live replica.
 */
@QuarkusTest
@TestProfile(ReadReplicaTestProfile.class)
class ReplicaFailClosedRoutingTest {

    @Inject
    ReadWriteRoutingService routing;

    @Inject
    ReplicaLagSampleStore lagSampleStore;

    @Inject
    RedisDataSource redis;

    @Inject
    TenantRequestContext tenantRequestContext;

    @Inject
    WriteTracker writeTracker;

    @Inject
    AgroalDataSource writeDataSource;

    private UUID tenantId;
    private UUID userId;
    private boolean activatedByTest;

    @BeforeEach
    void setUp() {
        tenantId = UUID.randomUUID();
        userId = UUID.randomUUID();
        var requestContext = Arc.container().requestContext();
        activatedByTest = !requestContext.isActive();
        if (activatedByTest) {
            requestContext.activate();
        }
        tenantRequestContext.setTenantId(tenantId);
        tenantRequestContext.setUserId(userId);
        writeTracker.reset();
        redis.key(String.class).del(routing.rywKey(tenantId, userId));
        publishSample(ReplicaLagSample.LagState.OK, 0L, Instant.now(), true, "test-seed");
    }

    @AfterEach
    void tearDown() {
        redis.key(String.class).del(routing.rywKey(tenantId, userId));
        redis.key(String.class).del(lagSampleStore.key("shared"));
        if (activatedByTest) {
            Arc.container().requestContext().terminate();
        }
    }

    @Test
    @DisplayName("Clean read with a fresh healthy sample uses the replica")
    void cleanReadUsesReplica() {
        RoutingDecision decision = routing.routeDecision(null);
        Assertions.assertEquals(RoutingDecision.REPLICA_OK, decision.decision());
        Assertions.assertEquals(ReadWriteRoutingService.RoutedDatasource.READ, decision.datasource());
        Assertions.assertNull(decision.code());
        Assertions.assertFalse(decision.hardError());
    }

    @Test
    @DisplayName("Lag above the (proposed) threshold fails closed with canonical code")
    void lagExceededFailsClosed() {
        long overThreshold = routing.replicaLagThresholdSeconds() * 1000L + 5_000L;
        publishSample(ReplicaLagSample.LagState.OK, overThreshold, Instant.now(), true, "injection-lag");

        RoutingDecision decision = routing.routeDecision(null);
        Assertions.assertTrue(decision.hardError());
        Assertions.assertEquals(PluginDbReadFailureCode.PLUGIN_DB_READ_REPLICA_LAG, decision.code());
        Assertions.assertEquals("lag_exceeds_threshold", decision.reason());

        ApiException thrown = Assertions.assertThrows(ApiException.class, () -> routing.route(null));
        Assertions.assertEquals(503, thrown.getStatusCode());
        Assertions.assertEquals(PluginDbReadFailureCode.PLUGIN_DB_READ_REPLICA_LAG.code(), thrown.getCode());
        Assertions.assertEquals("lag_exceeds_threshold", thrown.getParams().get("reason"));
    }

    @Test
    @DisplayName("Unmeasurable lag (NULL state) fails closed, not lag=0")
    void unknownLagFailsClosed() {
        publishSample(ReplicaLagSample.LagState.UNKNOWN, null, Instant.now(), true, "injection-null");

        RoutingDecision decision = routing.routeDecision(null);
        Assertions.assertTrue(decision.hardError());
        Assertions.assertEquals(PluginDbReadFailureCode.PLUGIN_DB_READ_REPLICA_LAG_UNKNOWN, decision.code());
        Assertions.assertEquals("lag_measurement_unknown", decision.reason());
    }

    @Test
    @DisplayName("Stale sample past the (proposed) TTL fails closed")
    void staleSampleFailsClosed() {
        publishSample(ReplicaLagSample.LagState.OK, 0L, Instant.now().minusSeconds(10), true, "injection-stale");

        RoutingDecision decision = routing.routeDecision(null);
        Assertions.assertTrue(decision.hardError());
        Assertions.assertEquals(PluginDbReadFailureCode.PLUGIN_DB_READ_REPLICA_LAG_UNKNOWN, decision.code());
        Assertions.assertEquals("lag_sample_stale", decision.reason());
    }

    @Test
    @DisplayName("Missing sample fails closed")
    void missingSampleFailsClosed() {
        redis.key(String.class).del(lagSampleStore.key("shared"));

        RoutingDecision decision = routing.routeDecision(null);
        Assertions.assertTrue(decision.hardError());
        Assertions.assertEquals(PluginDbReadFailureCode.PLUGIN_DB_READ_REPLICA_LAG_UNKNOWN, decision.code());
        Assertions.assertEquals("lag_sample_missing", decision.reason());
    }

    @Test
    @DisplayName("Unhealthy replica fails closed with UNAVAILABLE")
    void unhealthyReplicaFailsClosed() {
        publishSample(ReplicaLagSample.LagState.OK, 0L, Instant.now(), false, "injection-down");

        RoutingDecision decision = routing.routeDecision(null);
        Assertions.assertTrue(decision.hardError());
        Assertions.assertEquals(PluginDbReadFailureCode.PLUGIN_DB_READ_REPLICA_UNAVAILABLE, decision.code());
        Assertions.assertEquals("replica_unhealthy", decision.reason());
    }

    @Test
    @DisplayName("Eligibility misses are explicit audited PRIMARY_FALLBACK, not hard errors")
    void eligibilityMissesFallBackToPrimary() {
        Assertions.assertEquals(PluginDbReadFailureCode.PLUGIN_DB_READ_FALLBACK_PRIMARY,
            routing.routeDecision("strong").code(), "strong header");

        writeTracker.markWrite();
        RoutingDecision l1 = routing.routeDecision(null);
        Assertions.assertEquals(RoutingDecision.PRIMARY_FALLBACK, l1.decision());
        Assertions.assertEquals("write_in_current_request", l1.reason());
        Assertions.assertFalse(l1.hardError());

        writeTracker.reset();
        routing.recordMutation(tenantId, userId);
        writeTracker.reset();
        RoutingDecision l2 = routing.routeDecision(null);
        Assertions.assertEquals("ryw_marker_present", l2.reason());
        Assertions.assertEquals(ReadWriteRoutingService.RoutedDatasource.WRITE, l2.datasource());
        Assertions.assertFalse(l2.hardError());
    }

    @Test
    @DisplayName("Replica failure cannot lose writes: primary write still commits")
    void replicaFailureDoesNotLoseWrites() throws Exception {
        publishSample(ReplicaLagSample.LagState.OK, 0L, Instant.now(), false, "injection-down");
        Assertions.assertEquals(PluginDbReadFailureCode.PLUGIN_DB_READ_REPLICA_UNAVAILABLE,
            routing.routeDecision(null).code());

        UUID rowId = UUID.randomUUID();
        try (Connection connection = writeDataSource.getConnection();
             Statement statement = connection.createStatement()) {
            statement.execute("CREATE TABLE IF NOT EXISTS task633_write_probe (id uuid PRIMARY KEY, note text NOT NULL)");
            statement.executeUpdate("INSERT INTO task633_write_probe (id, note) VALUES ('" + rowId
                + "', 'primary-committed') ON CONFLICT (id) DO NOTHING");
            try (ResultSet result = statement.executeQuery(
                "SELECT note FROM task633_write_probe WHERE id = '" + rowId + "'")) {
                Assertions.assertTrue(result.next(), "Primary write must survive a replica outage");
                Assertions.assertEquals("primary-committed", result.getString(1));
            }
        }
    }

    @Test
    @DisplayName("Canonical catalog and legacy aliases stay in sync")
    void canonicalCodesAndAliases() {
        Assertions.assertEquals(PluginDbReadFailureCode.PLUGIN_DB_READ_REPLICA_UNAVAILABLE,
            PluginDbReadFailureCode.fromCode("PLUGIN_DB_READ_UNAVAILABLE"));
        Assertions.assertEquals(PluginDbReadFailureCode.PLUGIN_DB_READ_REPLICA_UNAVAILABLE,
            PluginDbReadFailureCode.fromCode("PLUGIN_DB_REPLICA_UNAVAILABLE"));
        Assertions.assertEquals(PluginDbReadFailureCode.PLUGIN_DB_READ_REPLICA_UNAVAILABLE,
            PluginDbReadFailureCode.fromCode("PLUGIN_READ_REPLICA_UNAVAILABLE"));
        Assertions.assertEquals(PluginDbReadFailureCode.PLUGIN_DB_READ_REPLICA_LAG,
            PluginDbReadFailureCode.fromCode("PLUGIN_READ_REPLICA_LAG_FORBIDDEN"));
        Assertions.assertEquals("plugin.db.read.failure.replica_lag_unknown",
            PluginDbReadFailureCode.PLUGIN_DB_READ_REPLICA_LAG_UNKNOWN.i18nKey());
        Assertions.assertEquals("plugin.db.read.decision.fallback_primary",
            PluginDbReadFailureCode.PLUGIN_DB_READ_FALLBACK_PRIMARY.i18nKey());
        Assertions.assertEquals("plugin.db.read.failure.route_failed",
            PluginDbReadFailureCode.PLUGIN_DB_ROUTE_FAILED.i18nKey());
    }

    private void publishSample(ReplicaLagSample.LagState state, Long lagMs, Instant sampledAt,
                              boolean healthy, String source) {
        lagSampleStore.publish(new ReplicaLagSample("shared", sampledAt, state, lagMs, healthy, source));
    }
}
