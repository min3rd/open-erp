package com.vn9melody.openerp.modules.plugin.db.credential;

import com.vn9melody.openerp.core.api.ApiException;
import com.vn9melody.openerp.modules.plugin.api.PluginErrorCode;
import com.vn9melody.openerp.modules.plugin.db.dto.PluginDbConnectionDescriptor;
import com.vn9melody.openerp.modules.plugin.db.dto.PluginDbEndpoint;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.time.Clock;
import java.util.Map;
import java.util.Objects;
import java.util.Properties;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Stateful read/write router for a single issued
 * {@link PluginDbConnectionDescriptor} (DES-ARCH-S21-001 0.12 §8, AC-S21-10).
 *
 * <ul>
 *   <li>Writes always connect to {@code primary} and open the read-after-write
 *       window ({@code primaryUntil = now + readAfterWriteWindowMs}).</li>
 *   <li>Reads inside the read-after-write window route to {@code primary}
 *       ({@code pg_is_in_recovery() = false}).</li>
 *   <li>Reads outside the window route to {@code replica}
 *       ({@code pg_is_in_recovery() = true}) when configured.</li>
 *   <li>When the replica is unavailable (or absent):
 *       {@code strictReplica = true} fails closed with
 *       {@code 503 PLUGIN_DB_REPLICA_UNAVAILABLE};
 *       {@code strictReplica = false} falls back to {@code primary} and
 *       increments {@link #replicaFallbackCount()}.</li>
 * </ul>
 */
public final class PluginDbReadWriteRouter {

    private final PluginDbConnectionDescriptor descriptor;
    private final boolean strictReplica;
    private final int connectTimeoutSeconds;
    private final Clock clock;
    private final AtomicLong primaryUntilEpochMs = new AtomicLong(0L);
    private final AtomicLong replicaFallbackCount = new AtomicLong(0L);

    public PluginDbReadWriteRouter(PluginDbConnectionDescriptor descriptor, boolean strictReplica) {
        this(descriptor, strictReplica, 3, Clock.systemUTC());
    }

    public PluginDbReadWriteRouter(PluginDbConnectionDescriptor descriptor, boolean strictReplica,
                                   int connectTimeoutSeconds, Clock clock) {
        this.descriptor = Objects.requireNonNull(descriptor, "descriptor");
        this.strictReplica = strictReplica;
        this.connectTimeoutSeconds = Math.max(1, connectTimeoutSeconds);
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    /** Opens a connection to the primary endpoint for write statements. */
    public Connection openWriteConnection() throws SQLException {
        return connect(descriptor.primary());
    }

    /** Records that a write committed, opening the read-after-write window. */
    public void markWrite() {
        int windowMs = descriptor.limits() != null
                ? Math.max(0, descriptor.limits().readAfterWriteWindowMs()) : 0;
        primaryUntilEpochMs.set(clock.millis() + windowMs);
    }

    /** Clears the read-after-write window (useful when waiting out the window). */
    public void clearReadAfterWriteWindow() {
        primaryUntilEpochMs.set(0L);
    }

    public boolean isInReadAfterWriteWindow() {
        return clock.millis() < primaryUntilEpochMs.get();
    }

    public long replicaFallbackCount() {
        return replicaFallbackCount.get();
    }

    /**
     * Opens a read connection according to DES-ARCH-S21-001 §8:
     * primary inside the read-after-write window, otherwise replica with
     * strict fail-closed or primary fallback.
     */
    public Connection openReadConnection() throws SQLException {
        if (isInReadAfterWriteWindow()) {
            return connect(descriptor.primary());
        }
        PluginDbEndpoint replica = descriptor.replica();
        if (replica == null) {
            if (strictReplica) {
                throw replicaUnavailable();
            }
            return connect(descriptor.primary());
        }
        try {
            return connect(replica);
        } catch (SQLException e) {
            if (strictReplica) {
                throw replicaUnavailable();
            }
            replicaFallbackCount.incrementAndGet();
            return connect(descriptor.primary());
        }
    }

    private Connection connect(PluginDbEndpoint endpoint) throws SQLException {
        String url = "jdbc:postgresql://" + endpoint.host() + ":" + endpoint.port()
                + "/" + endpoint.database();
        Properties props = new Properties();
        props.setProperty("user", endpoint.username());
        props.setProperty("password", endpoint.password().value());
        props.setProperty("connectTimeout", String.valueOf(connectTimeoutSeconds));
        if (endpoint.sslmode() != null && !endpoint.sslmode().isBlank()) {
            props.setProperty("sslmode", endpoint.sslmode());
        }
        if (endpoint.options() != null && endpoint.options().startsWith("application_name=")) {
            props.setProperty("ApplicationName",
                    endpoint.options().substring("application_name=".length()));
        }
        return DriverManager.getConnection(url, props);
    }

    private ApiException replicaUnavailable() {
        return new ApiException(503, PluginErrorCode.PLUGIN_DB_REPLICA_UNAVAILABLE,
                "Plugin database read replica is unavailable",
                Map.of("plugin_key", descriptor.pluginKey(), "strict_replica", true));
    }
}
