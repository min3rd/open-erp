package com.vn9melody.openerp.plugin.sdk.data;

import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import jakarta.annotation.PreDestroy;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.sql.Array;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLTransientConnectionException;
import java.sql.Statement;
import java.time.Instant;
import java.util.Arrays;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

/**
 * Per {@code (tenant, plugin)} JDBC pool manager for the direct data plane
 * (DES-ARCH-S21-001 section 6). A pool is created from a short-lived
 * {@link PluginDbConnectionDescriptor}, validates {@code session_user} and
 * {@code public.op_plugin_tenant()}, and is evicted on expiry, rotation or
 * revoke. No credential is cached in a static/global map.
 */
@ApplicationScoped
public class PluginDbConnectionManager {

    private static final Logger LOG = Logger.getLogger(PluginDbConnectionManager.class);
    private static final Set<String> SSL_MODES =
            Set.of("disable", "allow", "prefer", "require", "verify-ca", "verify-full");
    private static final java.util.regex.Pattern HOST =
            java.util.regex.Pattern.compile("[A-Za-z0-9._-]{1,255}");
    private static final java.util.regex.Pattern DATABASE =
            java.util.regex.Pattern.compile("[A-Za-z0-9_]{1,63}");
    private static final java.util.regex.Pattern SEARCH_PATH =
            java.util.regex.Pattern.compile("[A-Za-z0-9_, ]{1,512}");

    private final PluginDataSettings settings;
    private final PluginDbCredentialProvider credentialProvider;
    private final ConcurrentHashMap<PoolKey, ManagedPool> pools = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<PoolKey, HealthState> healthStates = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<PoolKey, Object> locks = new ConcurrentHashMap<>();

    /**
     * Scale-out bounds (ADR-S21-004 §8.2.1 / V-S21-90). Proposed values pending
     * O-R21-05; a non-positive value disables the bound for plain unit tests that
     * construct this manager without CDI config.
     */
    @ConfigProperty(name = "plugin.data.pool.max-pools", defaultValue = "256")
    int maxPools;

    @ConfigProperty(name = "plugin.data.pool.idle-close-seconds", defaultValue = "120")
    long idleCloseSeconds;

    @Inject
    public PluginDbConnectionManager(PluginDataSettings settings, PluginDbCredentialProvider credentialProvider) {
        this.settings = Objects.requireNonNull(settings, "settings");
        this.credentialProvider = Objects.requireNonNull(credentialProvider, "credentialProvider");
    }

    /**
     * Opens a read connection: primary inside the read-after-write window,
     * otherwise the replica when present. Replica failures fall back to the
     * primary unless {@code plugin.data.strict-replica=true}.
     */
    public Connection openReadConnection(UUID tenantId, String pluginKey) {
        ManagedPool pool = resolve(tenantId, pluginKey);
        if (pool.primaryWindowOpen()) {
            return pool.primaryConnection(tenantId, pluginKey);
        }
        if (pool.hasReplica()) {
            try {
                return pool.replicaConnection(tenantId, pluginKey);
            } catch (RuntimeException e) {
                recordQuery(tenantId, pluginKey, PluginDbErrorCode.PLUGIN_DB_REPLICA_UNAVAILABLE);
                if (settings.strictReplica()) {
                    throw new ApiException(503, PluginDbErrorCode.PLUGIN_DB_REPLICA_UNAVAILABLE,
                            "Plugin database replica is unavailable",
                            Map.of(PluginDataJson.PLUGIN_KEY, pluginKey));
                }
                LOG.warnf("Plugin DB replica unavailable, falling back to primary tenant=%s plugin=%s",
                        tenantId, pluginKey);
            }
        }
        return pool.primaryConnection(tenantId, pluginKey);
    }

    /** Opens a write connection; writes always go to the primary. */
    public Connection openWriteConnection(UUID tenantId, String pluginKey) {
        return resolve(tenantId, pluginKey).primaryConnection(tenantId, pluginKey);
    }

    /** Starts the read-after-write window for a successful write/commit. */
    public void markWrite(UUID tenantId, String pluginKey) {
        ManagedPool pool = pools.get(new PoolKey(tenantId, pluginKey));
        if (pool != null) {
            pool.markWrite();
        }
    }

    /** Row limit of the active descriptor (issuing a credential when needed). */
    public PluginDbLimits limits(UUID tenantId, String pluginKey) {
        return resolve(tenantId, pluginKey).descriptor().limits();
    }

    /**
     * Health snapshot of the cached pool. It never issues a credential: when
     * no pool exists the state is honestly {@code UNKNOWN}.
     */
    public PluginDbHealth health(UUID tenantId, String pluginKey) {
        return probeHealth(tenantId, pluginKey).health();
    }

    /**
     * Detailed health probe including measured {@code SELECT 1} latency,
     * pool active/idle/max counts and active schema name (AC-S21-11). Never
     * issues a credential or exposes secrets.
     */
    public HealthProbeResult probeHealth(UUID tenantId, String pluginKey) {
        PoolKey key = new PoolKey(tenantId, pluginKey);
        HealthState state = healthStates.computeIfAbsent(key, ignored -> new HealthState());
        ManagedPool pool = pools.get(key);
        Instant now = Instant.now();
        if (pool == null) {
            PluginDbHealth health = new PluginDbHealth(PluginDbHealthStatus.UNKNOWN, false, 0, 0,
                    state.lastQueryAt, state.lastErrorCode, now);
            return new HealthProbeResult(health, 0, -1L, null);
        }
        long startNanos = System.nanoTime();
        boolean reachable = probe(pool, tenantId, pluginKey);
        long latencyMs = Math.max(0L, (System.nanoTime() - startNanos) / 1_000_000L);
        PluginDbHealthStatus status = reachable
                ? (state.lastErrorCode == null ? PluginDbHealthStatus.UP : PluginDbHealthStatus.DEGRADED)
                : PluginDbHealthStatus.DOWN;
        PluginDbHealth health = new PluginDbHealth(status, reachable, pool.activeConnections(),
                pool.maxConnections(), state.lastQueryAt, state.lastErrorCode, now);
        return new HealthProbeResult(health, pool.idleConnections(), latencyMs, pool.descriptor().schema());
    }

    /** Returns the tenant IDs currently holding a direct pool for the given plugin key. */
    public Set<UUID> activeTenants(String pluginKey) {
        if (pluginKey == null || pluginKey.isBlank()) {
            return Set.of();
        }
        java.util.LinkedHashSet<UUID> tenants = new java.util.LinkedHashSet<>();
        for (PoolKey key : pools.keySet()) {
            if (pluginKey.equals(key.pluginKey())) {
                tenants.add(key.tenantId());
            }
        }
        return Set.copyOf(tenants);
    }

    /** Detailed health probe output produced by {@link #probeHealth(UUID, String)}. */
    public record HealthProbeResult(PluginDbHealth health, int poolIdle, long latencyMs, String schema) {}

    public void recordQuery(UUID tenantId, String pluginKey, String errorCode) {
        HealthState state = healthStates.computeIfAbsent(new PoolKey(tenantId, pluginKey),
                ignored -> new HealthState());
        state.lastQueryAt = Instant.now();
        state.lastErrorCode = errorCode;
    }

    /** Closes and forgets the pool for one tenant/plugin (rollback, rotation, revoke). */
    public void evict(UUID tenantId, String pluginKey) {
        PoolKey key = new PoolKey(tenantId, pluginKey);
        ManagedPool pool = pools.remove(key);
        healthStates.remove(key);
        locks.remove(key);
        if (pool != null) {
            pool.close();
            LOG.infof("Plugin DB pool evicted tenant=%s plugin=%s", tenantId, pluginKey);
        }
    }

    /**
     * Revokes a credential: local pools are closed first (fail-closed), then
     * the Core control plane is asked to revoke the database role.
     */
    public void revoke(UUID tenantId, String pluginKey, UUID credentialId, String reason) {
        evict(tenantId, pluginKey);
        try {
            credentialProvider.revoke(tenantId, pluginKey, credentialId, reason);
        } catch (RuntimeException e) {
            String code = e instanceof ApiException api ? api.getCode()
                    : PluginDbErrorCode.PLUGIN_DB_CREDENTIAL_REVOKE_FAILED;
            LOG.warnf("Plugin DB credential revoke failed tenant=%s plugin=%s code=%s",
                    tenantId, pluginKey, code);
            throw new ApiException(503, PluginDbErrorCode.PLUGIN_DB_CREDENTIAL_REVOKE_FAILED,
                    "Plugin database credential could not be revoked",
                    Map.of(PluginDataJson.PLUGIN_KEY, pluginKey));
        }
    }

    public int poolCount() {
        evictIdlePools(Instant.now());
        return pools.size();
    }

    /** Runtime kill switch, also enforced here for callers that inject {@link PluginDbClient} directly. */
    public void requireDirectEnabled() {
        if (!settings.directEnabled()) {
            throw new ApiException(503, PluginDbErrorCode.PLUGIN_DB_DIRECT_DISABLED,
                    "Plugin direct database access is disabled", Map.of());
        }
    }

    private ManagedPool resolve(UUID tenantId, String pluginKey) {
        requireDirectEnabled();
        Instant now = Instant.now();
        evictIdlePools(now);
        PoolKey key = new PoolKey(tenantId, pluginKey);
        ManagedPool current = pools.get(key);
        if (current != null && !current.needsRefresh(now, settings.credentialExpirySkewMs())) {
            current.touch(now);
            return current;
        }
        synchronized (locks.computeIfAbsent(key, ignored -> new Object())) {
            current = pools.get(key);
            if (current != null && !current.needsRefresh(Instant.now(), settings.credentialExpirySkewMs())) {
                return current;
            }
            if (current != null) {
                current.close();
                pools.remove(key);
            }
            PluginDbConnectionDescriptor descriptor =
                    credentialProvider.issue(tenantId, pluginKey, PluginDbCredentialPurpose.READ_WRITE);
            validateDescriptor(descriptor, tenantId, pluginKey);
            ManagedPool created = new ManagedPool(descriptor, settings, tenantId, pluginKey);
            try {
                created.validatePrimaryIdentity();
            } catch (RuntimeException e) {
                created.close();
                throw e;
            }
            evictLeastRecentlyUsed();
            created.touch(Instant.now());
            pools.put(key, created);
            LOG.infof("Plugin DB pool created tenant=%s plugin=%s generation=%s",
                    tenantId, pluginKey, descriptor.generation());
            return created;
        }
    }

    /** Closes pools idle beyond the configured window; never touches another tenant. */
    private void evictIdlePools(Instant now) {
        if (idleCloseSeconds <= 0 || pools.isEmpty()) {
            return;
        }
        for (Map.Entry<PoolKey, ManagedPool> entry : pools.entrySet()) {
            ManagedPool pool = entry.getValue();
            if (now.isAfter(pool.lastUsedAt().plusSeconds(idleCloseSeconds))
                    && pool.activeConnections() == 0) {
                pools.remove(entry.getKey());
                healthStates.remove(entry.getKey());
                locks.remove(entry.getKey());
                pool.close();
                LOG.infof("Plugin DB idle pool closed tenant=%s plugin=%s",
                        entry.getKey().tenantId(), entry.getKey().pluginKey());
            }
        }
    }

    /** Keeps the number of live pools bounded; evicts the least recently used one. */
    private void evictLeastRecentlyUsed() {
        if (maxPools <= 0 || pools.size() < maxPools) {
            return;
        }
        PoolKey oldestKey = null;
        Instant oldestAt = null;
        for (Map.Entry<PoolKey, ManagedPool> entry : pools.entrySet()) {
            Instant used = entry.getValue().lastUsedAt();
            if (oldestAt == null || used.isBefore(oldestAt)) {
                oldestKey = entry.getKey();
                oldestAt = used;
            }
        }
        if (oldestKey != null) {
            ManagedPool removed = pools.remove(oldestKey);
            healthStates.remove(oldestKey);
            locks.remove(oldestKey);
            if (removed != null) {
                removed.close();
                LOG.infof("Plugin DB LRU pool evicted tenant=%s plugin=%s",
                        oldestKey.tenantId(), oldestKey.pluginKey());
            }
        }
    }

    private void validateDescriptor(PluginDbConnectionDescriptor descriptor, UUID tenantId, String pluginKey) {
        if (!tenantId.equals(descriptor.tenantId()) || !pluginKey.equals(descriptor.pluginKey())) {
            throw new ApiException(500, PluginDbErrorCode.PLUGIN_DB_IDENTITY_MISMATCH,
                    "Connection descriptor does not match the caller",
                    Map.of(PluginDataJson.PLUGIN_KEY, pluginKey));
        }
        if (descriptor.settingsStatus() != PluginDbSettingsStatus.APPLIED) {
            throw new ApiException(503, PluginDbErrorCode.PLUGIN_DB_LOG_SETTINGS_PENDING,
                    "Database role settings are pending DBA application",
                    Map.of(PluginDataJson.ROLE, descriptor.role()));
        }
        String expectedContract = settings.contractVersion();
        if (expectedContract != null && !expectedContract.isBlank()
                && !expectedContract.equals(descriptor.contractVersion())) {
            throw new ApiException(400, PluginDbErrorCode.PLUGIN_DB_CONTRACT_UNSUPPORTED,
                    "Connection descriptor contract version is unsupported",
                    Map.of("supported", expectedContract, "received", descriptor.contractVersion()));
        }
        if (descriptor.isExpired(Instant.now())) {
            throw new ApiException(503, PluginDbErrorCode.PLUGIN_DB_CREDENTIAL_EXPIRED,
                    "Connection descriptor has expired",
                    Map.of(PluginDataJson.PLUGIN_KEY, pluginKey));
        }
    }

    private boolean probe(ManagedPool pool, UUID tenantId, String pluginKey) {
        try (Connection connection = pool.primaryConnection(tenantId, pluginKey);
             Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery("SELECT 1")) {
            return result.next();
        } catch (SQLException | RuntimeException e) {
            return false;
        }
    }

    @PreDestroy
    public void close() {
        pools.values().forEach(ManagedPool::close);
        pools.clear();
        healthStates.clear();
        locks.clear();
    }

    private record PoolKey(UUID tenantId, String pluginKey) {}

    private static final class HealthState {
        private volatile Instant lastQueryAt;
        private volatile String lastErrorCode;
    }

    private static final class ManagedPool {

        private final PluginDbConnectionDescriptor descriptor;
        private final PluginDataSettings settings;
        private final UUID tenantId;
        private final String pluginKey;
        private final HikariDataSource primary;
        private final AtomicLong primaryUntil = new AtomicLong(0L);
        private volatile Instant lastUsedAt = Instant.now();
        private volatile HikariDataSource replica;
        private volatile RuntimeException replicaFailure;

        private ManagedPool(PluginDbConnectionDescriptor descriptor, PluginDataSettings settings,
                            UUID tenantId, String pluginKey) {
            this.descriptor = descriptor;
            this.settings = settings;
            this.tenantId = tenantId;
            this.pluginKey = pluginKey;
            this.primary = createDataSource(descriptor, descriptor.primary(), settings, tenantId, pluginKey, "primary");
        }

        private PluginDbConnectionDescriptor descriptor() {
            return descriptor;
        }

        private void touch(Instant at) {
            lastUsedAt = at;
        }

        private Instant lastUsedAt() {
            return lastUsedAt;
        }

        private boolean needsRefresh(Instant now, long skewMs) {
            if (descriptor.isExpired(now)) {
                return true;
            }
            Instant refreshAt = descriptor.expiresAt().minusMillis(Math.max(0L, skewMs));
            return !refreshAt.isAfter(now);
        }

        private boolean primaryWindowOpen() {
            return System.currentTimeMillis() < primaryUntil.get();
        }

        private void markWrite() {
            int window = descriptor.limits().readAfterWriteWindowMs();
            if (window <= 0) {
                window = settings.readAfterWriteWindowMs();
            }
            primaryUntil.set(System.currentTimeMillis() + Math.max(0, window));
        }

        private Connection primaryConnection(UUID tenantId, String pluginKey) {
            try {
                return primary.getConnection();
            } catch (SQLTransientConnectionException e) {
                throw quotaExceeded(pluginKey);
            } catch (SQLException e) {
                throw new ApiException(503, PluginDbErrorCode.PLUGIN_DB_CONNECTION_UNAVAILABLE,
                        "Plugin database connection is unavailable",
                        Map.of(PluginDataJson.PLUGIN_KEY, pluginKey));
            }
        }

        private boolean hasReplica() {
            return descriptor.replica() != null;
        }

        private Connection replicaConnection(UUID tenantId, String pluginKey) {
            HikariDataSource current = replica;
            if (current == null) {
                synchronized (this) {
                    current = replica;
                    if (current == null) {
                        RuntimeException failure = replicaFailure;
                        if (failure != null) {
                            throw failure;
                        }
                        try {
                            current = createDataSource(descriptor, descriptor.replica(), settings,
                                    tenantId, pluginKey, "replica");
                            validateIdentity(current, descriptor, tenantId, pluginKey);
                            replica = current;
                        } catch (RuntimeException e) {
                            replicaFailure = e;
                            throw e;
                        }
                    }
                }
            }
            try {
                return current.getConnection();
            } catch (SQLTransientConnectionException e) {
                throw quotaExceeded(pluginKey);
            } catch (SQLException e) {
                throw new ApiException(503, PluginDbErrorCode.PLUGIN_DB_CONNECTION_UNAVAILABLE,
                        "Plugin database replica is unavailable",
                        Map.of(PluginDataJson.PLUGIN_KEY, pluginKey));
            }
        }

        private void validatePrimaryIdentity() {
            validateIdentity(primary, descriptor, tenantId, pluginKey);
        }

        private static void validateIdentity(HikariDataSource dataSource,
                                             PluginDbConnectionDescriptor descriptor,
                                             UUID tenantId, String pluginKey) {
            try (Connection connection = dataSource.getConnection();
                 PreparedStatement statement = connection.prepareStatement(
                         "SELECT current_user, session_user, public.op_plugin_tenant(), current_schemas(false)");
                 ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    throw identityMismatch(pluginKey, "identity_check_empty");
                }
                String currentUser = result.getString(1);
                String sessionUser = result.getString(2);
                Object tenantValue = result.getObject(3);
                if (!descriptor.role().equals(currentUser) || !descriptor.role().equals(sessionUser)) {
                    throw identityMismatch(pluginKey, "session_user_mismatch");
                }
                UUID actualTenant = tenantValue instanceof UUID uuid ? uuid : null;
                if (!tenantId.equals(actualTenant)) {
                    throw identityMismatch(pluginKey, "op_plugin_tenant_mismatch");
                }
                if (!searchPathContains(result.getArray(4), descriptor.schema())) {
                    throw identityMismatch(pluginKey, "search_path_mismatch");
                }
            } catch (SQLException e) {
                if ("42883".equals(e.getSQLState())) {
                    throw identityMismatch(pluginKey, "op_plugin_tenant_missing");
                }
                throw new ApiException(503, PluginDbErrorCode.PLUGIN_DB_CONNECTION_UNAVAILABLE,
                        "Plugin database identity check failed",
                        Map.of(PluginDataJson.PLUGIN_KEY, pluginKey));
            }
        }

        private static boolean searchPathContains(Array schemas, String expected) throws SQLException {
            if (schemas == null) {
                return false;
            }
            Object raw = schemas.getArray();
            if (raw instanceof String[] values) {
                return Arrays.asList(values).contains(expected);
            }
            return Arrays.asList((Object[]) raw).stream().anyMatch(expected::equals);
        }

        private static ApiException identityMismatch(String pluginKey, String reason) {
            return new ApiException(500, PluginDbErrorCode.PLUGIN_DB_IDENTITY_MISMATCH,
                    "Plugin database identity validation failed",
                    Map.of(PluginDataJson.PLUGIN_KEY, pluginKey, "reason", reason));
        }

        private static ApiException quotaExceeded(String pluginKey) {
            return new ApiException(429, PluginDbErrorCode.PLUGIN_DB_QUOTA_EXCEEDED,
                    "Plugin database connection quota was exceeded",
                    Map.of(PluginDataJson.PLUGIN_KEY, pluginKey, "quota", "pool", "retry_after", 1));
        }

        private int activeConnections() {
            try {
                return primary.getHikariPoolMXBean() == null ? 0 : primary.getHikariPoolMXBean().getActiveConnections();
            } catch (RuntimeException e) {
                return 0;
            }
        }

        private int idleConnections() {
            try {
                return primary.getHikariPoolMXBean() == null ? 0 : primary.getHikariPoolMXBean().getIdleConnections();
            } catch (RuntimeException e) {
                return 0;
            }
        }

        private int maxConnections() {
            return primary.getMaximumPoolSize();
        }

        private void close() {
            try {
                primary.close();
            } catch (RuntimeException e) {
                LOG.debugf("Plugin DB primary pool close failed tenant=%s plugin=%s", tenantId, pluginKey);
            }
            HikariDataSource currentReplica = replica;
            if (currentReplica != null) {
                try {
                    currentReplica.close();
                } catch (RuntimeException e) {
                    LOG.debugf("Plugin DB replica pool close failed tenant=%s plugin=%s", tenantId, pluginKey);
                }
            }
        }

        private static HikariDataSource createDataSource(PluginDbConnectionDescriptor descriptor,
                                                         PluginDbEndpoint endpoint,
                                                         PluginDataSettings settings,
                                                         UUID tenantId,
                                                         String pluginKey,
                                                         String role) {
            Objects.requireNonNull(endpoint, "endpoint");
            HikariConfig config = new HikariConfig();
            config.setPoolName("plugin-db-" + tenantId.toString().substring(0, 8) + "-" + pluginKey + "-" + role);
            config.setJdbcUrl(jdbcUrl(endpoint));
            config.setUsername(endpoint.username());
            config.setPassword(endpoint.password().value());
            config.setAutoCommit(true);
            config.setMaximumPoolSize(Math.max(1, descriptor.limits().maxPoolSize()));
            config.setMinimumIdle(0);
            config.setIdleTimeout(Math.max(10_000L, settings.poolIdleTimeoutMs()));
            long ttlMillis = Math.max(30_000L, descriptor.expiresAt().toEpochMilli() - System.currentTimeMillis());
            long lifetime = Math.min(Math.max(30_000L, settings.poolMaxLifetimeMs()),
                    Math.max(30_000L, ttlMillis - Math.max(0L, settings.credentialExpirySkewMs()) - 1_000L));
            config.setMaxLifetime(lifetime);
            config.setConnectionTimeout(Math.max(250L, settings.connectionTimeoutMs()));
            config.setValidationTimeout(Math.min(5_000L, Math.max(250L, settings.connectionTimeoutMs())));
            config.setInitializationFailTimeout(1L);
            config.setRegisterMbeans(false);
            config.setConnectionInitSql(initSql(descriptor, tenantId, pluginKey));
            try {
                return new HikariDataSource(config);
            } catch (RuntimeException e) {
                throw new ApiException(503, PluginDbErrorCode.PLUGIN_DB_CONNECTION_UNAVAILABLE,
                        "Plugin database pool could not be created",
                        Map.of(PluginDataJson.PLUGIN_KEY, pluginKey));
            }
        }

        private static String jdbcUrl(PluginDbEndpoint endpoint) {
            if (!HOST.matcher(endpoint.host()).matches()) {
                throw new ApiException(503, PluginDbErrorCode.PLUGIN_DB_CONNECTION_UNAVAILABLE,
                        "Plugin database host is invalid", Map.of());
            }
            if (!DATABASE.matcher(endpoint.database()).matches()) {
                throw new ApiException(503, PluginDbErrorCode.PLUGIN_DB_CONNECTION_UNAVAILABLE,
                        "Plugin database name is invalid", Map.of());
            }
            StringBuilder url = new StringBuilder("jdbc:postgresql://")
                    .append(endpoint.host()).append(':').append(endpoint.port())
                    .append('/').append(endpoint.database());
            String sslmode = endpoint.sslmode();
            if (sslmode != null && !sslmode.isBlank()) {
                String normalized = sslmode.trim().toLowerCase(Locale.ROOT);
                if (!SSL_MODES.contains(normalized)) {
                    throw new ApiException(503, PluginDbErrorCode.PLUGIN_DB_CONNECTION_UNAVAILABLE,
                            "Plugin database sslmode is invalid", Map.of());
                }
                url.append("?sslmode=").append(normalized);
            }
            return url.toString();
        }

        private static String initSql(PluginDbConnectionDescriptor descriptor, UUID tenantId, String pluginKey) {
            PluginDbSessionSettings session = descriptor.session();
            String searchPath = session.searchPath();
            if (searchPath == null || searchPath.isBlank()) {
                searchPath = descriptor.schema() + ", pg_catalog";
            }
            if (!SEARCH_PATH.matcher(searchPath).matches()) {
                throw new ApiException(503, PluginDbErrorCode.PLUGIN_DB_CONNECTION_UNAVAILABLE,
                        "Plugin database search_path is invalid", Map.of(PluginDataJson.PLUGIN_KEY, pluginKey));
            }
            int statementTimeout = session.statementTimeoutMs() > 0
                    ? session.statementTimeoutMs() : 3000;
            int lockTimeout = session.lockTimeoutMs() > 0 ? session.lockTimeoutMs() : 2000;
            int idleTimeout = session.idleInTransactionTimeoutMs() > 0
                    ? session.idleInTransactionTimeoutMs() : 10000;
            String applicationName = safeApplicationName(session.applicationName(), tenantId, pluginKey);
            return "SELECT set_config('search_path', '" + escapeLiteral(searchPath) + "', false),"
                    + " set_config('statement_timeout', '" + statementTimeout + "', false),"
                    + " set_config('lock_timeout', '" + lockTimeout + "', false),"
                    + " set_config('idle_in_transaction_session_timeout', '" + idleTimeout + "', false),"
                    + " set_config('application_name', '" + escapeLiteral(applicationName) + "', false)";
        }

        private static String safeApplicationName(String candidate, UUID tenantId, String pluginKey) {
            String fallback = "openerp:" + tenantId.toString().substring(0, 8) + ":" + pluginKey;
            if (candidate == null || candidate.isBlank()) {
                return fallback;
            }
            String trimmed = candidate.trim();
            if (trimmed.length() > 63 || !trimmed.matches("[A-Za-z0-9_:.-]+")) {
                return fallback;
            }
            return trimmed;
        }

        private static String escapeLiteral(String value) {
            return value.replace("'", "''");
        }
    }
}
