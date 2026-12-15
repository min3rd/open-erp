package com.vn9melody.openerp.core.datasource;

import io.agroal.api.AgroalDataSource;
import io.quarkus.agroal.DataSource;
import io.quarkus.runtime.StartupEvent;
import jakarta.annotation.PreDestroy;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.inject.Inject;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

/**
 * Background lag probe (ADR-S21-004 §7.1.1 / DES-DB §17.2, F-05).
 *
 * <p>Every 1s (proposed, O-R21-05) it measures primary-side
 * {@code pg_stat_replication.replay_lag}/{@code write_lag} and cross-checks
 * {@code pg_wal_lsn_diff(pg_current_wal_lsn(), replay_lsn)}, checks replica
 * reachability with {@code SELECT 1}, and publishes a {@link ReplicaLagSample}
 * to Redis. It reads the primary only and never writes application data, so a
 * probe/replica failure cannot lose writes.</p>
 *
 * <p>Disabled by default: enabling {@code read.enabled} without enabling this
 * probe leaves no fresh sample, and the router fails closed with
 * {@code PLUGIN_DB_READ_REPLICA_LAG_UNKNOWN} rather than serving stale data.
 * Both the interval and the TTL are proposed values pending O-R21-05.</p>
 */
@ApplicationScoped
public class ReplicaLagProbe {

    private static final Logger LOG = Logger.getLogger(ReplicaLagProbe.class);
    private static final String LAG_SQL = """
        SELECT application_name, state,
               EXTRACT(EPOCH FROM replay_lag) * 1000.0 AS replay_lag_ms,
               EXTRACT(EPOCH FROM write_lag) * 1000.0 AS write_lag_ms,
               pg_wal_lsn_diff(pg_current_wal_lsn(), replay_lsn) AS lag_bytes
        FROM pg_stat_replication
        """;

    @Inject
    AgroalDataSource writeDataSource;

    @Inject
    @DataSource("read")
    AgroalDataSource readDataSource;

    @Inject
    ReplicaLagSampleStore store;

    @ConfigProperty(name = "openerp.datasource.replica.probe.enabled", defaultValue = "false")
    boolean probeEnabled;

    @ConfigProperty(name = "openerp.datasource.replica.application-name")
    Optional<String> replicaApplicationName;

    @ConfigProperty(name = "openerp.datasource.replica.db-key", defaultValue = "shared")
    String dbKey;

    @ConfigProperty(name = "openerp.datasource.replica-lag-probe-interval-ms", defaultValue = "1000")
    long intervalMillis;

    private volatile ScheduledExecutorService scheduler;

    void onStart(@Observes StartupEvent event) {
        if (!probeEnabled) {
            LOG.info("Replica lag probe disabled; router will fail closed when no fresh sample exists");
            return;
        }
        ScheduledExecutorService executor = Executors.newSingleThreadScheduledExecutor(runnable -> {
            Thread thread = new Thread(runnable, "openerp-replica-lag-probe");
            thread.setDaemon(true);
            return thread;
        });
        this.scheduler = executor;
        long period = Math.max(100L, intervalMillis);
        executor.scheduleAtFixedRate(this::safeProbe, 0L, period, TimeUnit.MILLISECONDS);
        LOG.infof("Replica lag probe started: interval=%dms dbKey=%s", period, dbKey);
    }

    @PreDestroy
    void stop() {
        ScheduledExecutorService executor = this.scheduler;
        if (executor != null) {
            executor.shutdownNow();
            this.scheduler = null;
        }
    }

    /** Configuration key used for the Redis sample; exposed for QA injection. */
    public String dbKey() {
        return dbKey;
    }

    /** One measurement cycle; public so tests can drive it without the scheduler. */
    public ReplicaLagSample probe() {
        Measurement measurement = measurePrimary();
        boolean healthy = replicaReachable();
        ReplicaLagSample.LagState state = measurement.lagMs == null
            ? ReplicaLagSample.LagState.UNKNOWN
            : ReplicaLagSample.LagState.OK;
        ReplicaLagSample sample = new ReplicaLagSample(
            dbKey, Instant.now(), state, measurement.lagMs, healthy, measurement.source);
        store.publish(sample);
        return sample;
    }

    private void safeProbe() {
        try {
            probe();
        } catch (Throwable t) {
            // A failed cycle must not kill the schedule; next cycle publishes a
            // fresh sample or the router sees a stale one and fails closed.
            LOG.debugf("Replica lag probe cycle failed: %s", t.getMessage());
        }
    }

    private Measurement measurePrimary() {
        String appName = replicaApplicationName.orElse("").trim();
        String sql = appName.isEmpty() ? LAG_SQL : LAG_SQL + " WHERE application_name = ?";
        List<Long> lags = new ArrayList<>();
        long lagBytes = -1L;
        try (Connection connection = writeDataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            if (!appName.isEmpty()) {
                statement.setString(1, appName);
            }
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    if (!"streaming".equalsIgnoreCase(resultSet.getString("state"))) {
                        continue;
                    }
                    Double replay = nullableDouble(resultSet, "replay_lag_ms");
                    Double write = nullableDouble(resultSet, "write_lag_ms");
                    // Conservative: the worst of the two measurements wins.
                    if (replay != null) {
                        lags.add(Math.max(0L, Math.round(replay)));
                    }
                    if (write != null) {
                        lags.add(Math.max(0L, Math.round(write)));
                    }
                    long bytes = resultSet.getLong("lag_bytes");
                    if (!resultSet.wasNull() && bytes > lagBytes) {
                        lagBytes = bytes;
                    }
                }
            }
        } catch (SQLException e) {
            LOG.debugf("Primary pg_stat_replication probe failed: %s", e.getMessage());
            return new Measurement(null, "primary_query_error");
        }
        if (lags.isEmpty()) {
            return new Measurement(null, lagBytes >= 0 ? "lsn_only" : "no_streaming_replica");
        }
        long lag = lags.stream().mapToLong(Long::longValue).max().orElseThrow();
        return new Measurement(lag, lagBytes >= 0 ? "pg_stat_replication+lsn_diff" : "pg_stat_replication");
    }

    private boolean replicaReachable() {
        try (Connection connection = readDataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement("SELECT 1");
             ResultSet ignored = statement.executeQuery()) {
            return true;
        } catch (SQLException e) {
            LOG.debugf("Replica health check failed: %s", e.getMessage());
            return false;
        }
    }

    private static Double nullableDouble(ResultSet resultSet, String column) throws SQLException {
        double value = resultSet.getDouble(column);
        return resultSet.wasNull() ? null : value;
    }

    private record Measurement(Long lagMs, String source) {
    }
}
