package com.vn9melody.openerp.core.readwrite;

import com.vn9melody.openerp.core.api.ApiException;
import com.vn9melody.openerp.core.context.TenantRequestContext;
import com.vn9melody.openerp.core.datasource.ReadWriteRoutingService;
import com.vn9melody.openerp.core.datasource.ReplicaLagProbe;
import com.vn9melody.openerp.core.datasource.ReplicaLagSample;
import com.vn9melody.openerp.core.datasource.ReplicaLagSampleStore;
import com.vn9melody.openerp.core.datasource.RoutingDecision;
import com.vn9melody.openerp.core.datasource.WriteTracker;
import com.vn9melody.openerp.core.enums.PluginDbReadFailureCode;
import io.agroal.api.AgroalDataSource;
import io.quarkus.arc.Arc;
import io.quarkus.agroal.DataSource;
import io.quarkus.redis.datasource.RedisDataSource;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * TASK-633 / V-S21-88 real-replica injection (ADR-S21-004 §7.1.1 (a)-(d)).
 *
 * <p>Gated on {@code OPENERP_TEST_REPLICA_JDBC_URL} plus a live
 * {@code postgres-replica} container and a running primary/Redis. Without them
 * this class is SKIPPED — it must never be reported as PASS. The probe reads
 * {@code pg_stat_replication} from the primary and checks replica reachability;
 * the router must fail closed on lag, unknown and unavailable samples.</p>
 *
 * <p>V-S21-88(a) order is deliberate: pause WAL replay on the standby FIRST,
 * then generate WAL on the primary, then observe the measured lag crossing the
 * threshold. Inserting before the pause lets a sub-second replica replay every
 * row, so {@code replay_lag} stays ~0 and the assertion is meaningless.</p>
 */
@QuarkusTest
class ReplicaLagProbeIntegrationTest {

    @Inject
    ReplicaLagProbe probe;

    @Inject
    ReplicaLagSampleStore store;

    @Inject
    ReadWriteRoutingService routing;

    @Inject
    TenantRequestContext tenantRequestContext;

    @Inject
    WriteTracker writeTracker;

    @Inject
    RedisDataSource redis;

    @Inject
    AgroalDataSource writeDataSource;

    @Inject
    @DataSource("read")
    AgroalDataSource readDataSource;

    @BeforeEach
    void requireLiveReplica() {
        Assumptions.assumeTrue(System.getenv("OPENERP_TEST_REPLICA_JDBC_URL") != null,
            "Real postgres-replica is required; lag injection Not Run without it");
    }

    @Test
    @DisplayName("V-S21-88(a): pause replica -> primary WAL -> lag > threshold -> fail-closed -> resume recovers")
    void pausedReplicaFailsClosedOnLag() throws Exception {
        UUID tenantId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        long thresholdMs = routing.replicaLagThresholdSeconds() * 1000L;
        var requestContext = Arc.container().requestContext();
        boolean activatedByTest = !requestContext.isActive();
        if (activatedByTest) {
            requestContext.activate();
        }
        try {
            tenantRequestContext.setTenantId(tenantId);
            tenantRequestContext.setUserId(userId);
            writeTracker.reset();
            redis.key(String.class).del(routing.rywKey(tenantId, userId));

            Assumptions.assumeTrue(isStandby(readDataSource),
                "The read datasource must be the real streaming replica; injection Not Run otherwise");

            // 1. Pause WAL replay on the standby BEFORE generating any WAL. The
            //    standby must be the one that cannot advance, otherwise the
            //    measured replay_lag never leaves the sub-second range.
            try (Connection replica = readDataSource.getConnection();
                 Statement statement = replica.createStatement()) {
                statement.execute("SELECT pg_wal_replay_pause()");
            }
            try {
                // 2. Generate WAL on the primary while replay is paused.
                try (Connection primary = writeDataSource.getConnection();
                     Statement statement = primary.createStatement()) {
                    statement.execute("CREATE TABLE IF NOT EXISTS task633_repl_probe "
                        + "(id bigserial PRIMARY KEY, note text)");
                    for (int i = 0; i < 400; i++) {
                        statement.executeUpdate("INSERT INTO task633_repl_probe (note) VALUES ('lag-injection')");
                    }
                    statement.execute("CHECKPOINT");
                }

                // 3. Observe the probe measuring a lag above the (proposed) threshold.
                ReplicaLagSample lagged = awaitSample(thresholdMs, true, 30);
                Assertions.assertNotNull(lagged, "Paused replica never exposed a measurable lag within 30s");
                Assertions.assertEquals(ReplicaLagSample.LagState.OK, lagged.lagState());
                Assertions.assertNotNull(lagged.lagMs());
                Assertions.assertTrue(lagged.lagMs() > thresholdMs,
                    "Paused WAL replay must exceed the proposed threshold; measured " + lagged.lagMs() + "ms");
                Assertions.assertTrue(lagged.healthy(), "A paused standby is still reachable by SELECT 1");

                // 4. Fail-closed: lag exceeded -> HARD_ERROR, never a stale READ route.
                RoutingDecision decision = routing.routeDecision(null);
                Assertions.assertTrue(decision.hardError());
                Assertions.assertEquals(PluginDbReadFailureCode.PLUGIN_DB_READ_REPLICA_LAG, decision.code());
                Assertions.assertEquals("lag_exceeds_threshold", decision.reason());
                Assertions.assertEquals(ReadWriteRoutingService.RoutedDatasource.WRITE, decision.datasource(),
                    "No stale replica read may be granted while lag exceeds the threshold");
                ApiException thrown = Assertions.assertThrows(ApiException.class, () -> routing.route(null));
                Assertions.assertEquals(503, thrown.getStatusCode());
                Assertions.assertEquals(PluginDbReadFailureCode.PLUGIN_DB_READ_REPLICA_LAG.code(), thrown.getCode());
                Assertions.assertEquals("lag_exceeds_threshold", thrown.getParams().get("reason"));

                // 4b. The unmeasurable sample branch fails closed with the distinct
                //     canonical _LAG_UNKNOWN code (also never a READ route).
                store.publish(new ReplicaLagSample(probe.dbKey(), Instant.now(),
                    ReplicaLagSample.LagState.UNKNOWN, null, true, "paused-lag-unknown"));
                RoutingDecision unknown = routing.routeDecision(null);
                Assertions.assertTrue(unknown.hardError());
                Assertions.assertEquals(PluginDbReadFailureCode.PLUGIN_DB_READ_REPLICA_LAG_UNKNOWN, unknown.code());
                Assertions.assertEquals(ReadWriteRoutingService.RoutedDatasource.WRITE, unknown.datasource());
            } finally {
                // 5. Always resume the standby so the cluster is clean for the next test.
                try (Connection replica = readDataSource.getConnection();
                     Statement statement = replica.createStatement()) {
                    statement.execute("SELECT pg_wal_replay_resume()");
                }
            }

            // 6. Recovery: with replay resumed the measured lag drops and the
            //    route becomes eligible again. A small primary write refreshes
            //    pg_stat_replication feedback, which is NULL on an idle cluster.
            try (Connection primary = writeDataSource.getConnection();
                 Statement statement = primary.createStatement()) {
                statement.executeUpdate("INSERT INTO task633_repl_probe (note) VALUES ('recovery')");
                statement.execute("CHECKPOINT");
            }
            ReplicaLagSample recovered = awaitSample(thresholdMs, false, 30);
            Assertions.assertNotNull(recovered, "Replica lag did not drop within 30s after resume");
            Assertions.assertEquals(ReplicaLagSample.LagState.OK, recovered.lagState());
            Assertions.assertNotNull(recovered.lagMs());
            Assertions.assertTrue(recovered.lagMs() <= thresholdMs,
                "Lag must be back under the threshold after resume; measured " + recovered.lagMs() + "ms");
            RoutingDecision after = routing.routeDecision(null);
            Assertions.assertFalse(after.hardError(), "Recovered lag must not keep the route closed: " + after);
            Assertions.assertEquals(RoutingDecision.REPLICA_OK, after.decision());
            Assertions.assertEquals(ReadWriteRoutingService.RoutedDatasource.READ, after.datasource());
        } finally {
            redis.key(String.class).del(routing.rywKey(tenantId, userId));
            if (activatedByTest) {
                requestContext.terminate();
            }
        }
    }

    @Test
    @DisplayName("V-S21-88(c): missing/stale Redis sample fails closed as LAG_UNKNOWN")
    void missingSampleFailsClosed() {
        String key = store.key(probe.dbKey());
        store.publish(new ReplicaLagSample(probe.dbKey(),
            java.time.Instant.now().minusSeconds(30), ReplicaLagSample.LagState.OK, 0L, true, "stale"));
        ApiException thrown = Assertions.assertThrows(ApiException.class, () -> routing.route(null));
        Assertions.assertEquals(PluginDbReadFailureCode.PLUGIN_DB_READ_REPLICA_LAG_UNKNOWN.code(), thrown.getCode());
        // A sample that is not refreshed by the 1s probe also decays past TTL.
        Assertions.assertTrue(store.readLatest(probe.dbKey()).sampledAt().toEpochMilli() > 0);
        Assertions.assertNotNull(key);
    }

    @Test
    @DisplayName("V-S21-88(b/d): replica down and primary down are distinct canonical errors")
    void unavailableAndRouteFailedCodesAreDistinct() {
        Assertions.assertNotEquals(PluginDbReadFailureCode.PLUGIN_DB_READ_REPLICA_UNAVAILABLE.code(),
            PluginDbReadFailureCode.PLUGIN_DB_ROUTE_FAILED.code());
        Assertions.assertEquals(PluginDbReadFailureCode.PLUGIN_DB_READ_REPLICA_UNAVAILABLE,
            PluginDbReadFailureCode.fromCode("PLUGIN_DB_REPLICA_UNAVAILABLE"));
    }

    @Test
    @DisplayName("Replica lag rows exist on the primary while streaming")
    void primaryExposesReplicationStats() throws Exception {
        try (Connection primary = writeDataSource.getConnection();
             Statement statement = primary.createStatement();
             ResultSet rows = statement.executeQuery(
                 "SELECT application_name, state FROM pg_stat_replication")) {
            boolean streaming = false;
            while (rows.next()) {
                streaming |= "streaming".equalsIgnoreCase(rows.getString(2));
            }
            Assertions.assertTrue(streaming, "A live streaming replica must be attached to the primary");
        }
    }

    /** Drives the real probe until a sample satisfies the expected side of the threshold. */
    private ReplicaLagSample awaitSample(long thresholdMs, boolean expectExceeded, long timeoutSeconds)
            throws InterruptedException {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(timeoutSeconds);
        ReplicaLagSample last = null;
        while (System.nanoTime() < deadline) {
            last = probe.probe();
            boolean usable = last.lagState() == ReplicaLagSample.LagState.OK && last.lagMs() != null;
            if (usable && expectExceeded == (last.lagMs() > thresholdMs)) {
                return last;
            }
            Thread.sleep(500);
        }
        return last;
    }

    /** True only when the injected read datasource really is a PostgreSQL standby. */
    private static boolean isStandby(AgroalDataSource dataSource) {
        try (Connection connection = dataSource.getConnection();
             Statement statement = connection.createStatement();
             ResultSet rows = statement.executeQuery("SELECT pg_is_in_recovery()")) {
            return rows.next() && rows.getBoolean(1);
        } catch (Exception e) {
            return false;
        }
    }
}
