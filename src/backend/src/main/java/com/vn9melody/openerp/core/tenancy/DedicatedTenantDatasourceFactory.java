package com.vn9melody.openerp.core.tenancy;

import io.agroal.api.AgroalDataSource;
import io.agroal.api.configuration.supplier.AgroalDataSourceConfigurationSupplier;
import io.agroal.api.security.NamePrincipal;
import io.agroal.api.security.SimplePassword;
import io.agroal.narayana.NarayanaTransactionIntegration;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import jakarta.annotation.PreDestroy;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.TransactionManager;
import jakarta.transaction.TransactionSynchronizationRegistry;
import java.sql.SQLException;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

/**
 * Creates and caches one Agroal pool per {@code (tenant, plugin, datasource_role,
 * credential_generation)} (ADR-S19-005 / TASK-559, refactored by ADR-S21-004
 * §8.2.1 / DES-ARCH §19.3 — V-S21-90).
 *
 * <p><strong>Scale-out invariants:</strong> the cache is a <em>bounded</em>,
 * access-ordered LRU keyed by all four coordinates; a pool is opened lazily
 * (initialSize 0) on first use; idle pools are closed after
 * {@code openerp.datasource.dedicated.pool.idle-close-seconds}; rotation/revoke
 * advances {@code credential_generation} so a stale generation can never be
 * reused; and disabling a tenant evicts only that tenant's pools. Tenant
 * identity is never held in a static field — the map is an instance field of
 * this {@code @ApplicationScoped} bean and all access is synchronized.</p>
 *
 * <p>Passwords are resolved by {@link TenantSecretResolver} and never logged.</p>
 */
@ApplicationScoped
public class DedicatedTenantDatasourceFactory {

    private static final Logger LOG = Logger.getLogger(DedicatedTenantDatasourceFactory.class);
    private static final String POSTGRESQL_PREFIX = "jdbc:postgresql:";
    private static final String CORE_PLUGIN = "__core__";
    private static final String DEFAULT_ROLE = "DEFAULT";
    private static final String DEFAULT_GENERATION = "0";

    @Inject
    TenantSecretResolver secretResolver;

    @Inject
    TransactionManager transactionManager;

    @Inject
    TransactionSynchronizationRegistry transactionSynchronizationRegistry;

    @Inject
    MeterRegistry meterRegistry;

    @ConfigProperty(name = "openerp.datasource.dedicated.pool.min-size", defaultValue = "0")
    int minSize;

    @ConfigProperty(name = "openerp.datasource.dedicated.pool.max-size", defaultValue = "4")
    int maxSize;

    @ConfigProperty(name = "openerp.datasource.dedicated.pool.acquisition-timeout-seconds", defaultValue = "5")
    long acquisitionTimeoutSeconds;

    /** Proposed scale-out bound; O-R21-05 may raise/lower it (never fabricate a measured value). */
    @ConfigProperty(name = "openerp.datasource.dedicated.pool.max-pools", defaultValue = "256")
    int maxPools;

    /** Proposed idle-close window; O-R21-05 pending. */
    @ConfigProperty(name = "openerp.datasource.dedicated.pool.idle-close-seconds", defaultValue = "120")
    long idleCloseSeconds;

    /** Access-ordered LRU; guarded by {@code this} so creation and eviction are atomic. */
    private final LinkedHashMap<PoolKey, CachedPool> pools = new LinkedHashMap<>(16, 0.75f, true);
    private boolean gaugeRegistered;

    /**
     * Backward-compatible Core entrypoint. Uses the core/default coordinates and
     * derives the generation from the secret reference so a rotation replaces
     * the pool instead of reusing credentials.
     */
    public AgroalDataSource pool(UUID tenantId, String jdbcUrl, String usernameSecretRef) throws SQLException {
        return pool(tenantId, CORE_PLUGIN, DEFAULT_ROLE,
                generationOf(usernameSecretRef), jdbcUrl, usernameSecretRef);
    }

    /**
     * Returns the pool for one {@code (tenant, plugin, role, generation)} tuple,
     * creating it lazily and evicting the LRU/oldest idle pool when the bounded
     * cache is full.
     */
    public synchronized AgroalDataSource pool(UUID tenantId, String pluginKey, String datasourceRole,
                                               String credentialGeneration, String jdbcUrl,
                                               String usernameSecretRef) throws SQLException {
        Objects.requireNonNull(tenantId, "A tenant id is required to create a dedicated datasource");
        Objects.requireNonNull(pluginKey, "A plugin key is required to create a dedicated datasource");
        Objects.requireNonNull(datasourceRole, "A datasource role is required to create a dedicated datasource");
        String generation = credentialGeneration == null || credentialGeneration.isBlank()
                ? DEFAULT_GENERATION : credentialGeneration;
        if (jdbcUrl == null || !jdbcUrl.startsWith(POSTGRESQL_PREFIX)) {
            throw new SQLException("Dedicated tenant datasource must use a PostgreSQL JDBC URL");
        }
        Instant now = Instant.now();
        evictIdleLocked(now);
        PoolKey key = new PoolKey(tenantId, pluginKey, datasourceRole, generation);
        CachedPool current = pools.get(key);
        if (current != null) {
            if (!current.matches(jdbcUrl, usernameSecretRef)) {
                // Same generation but moved coordinates: fail closed, do not
                // silently reuse a pool pointing at another database/credential.
                closeQuietly(tenantId, current.dataSource);
                pools.remove(key);
            } else {
                current.lastUsedAt = now;
                if (!current.dataSource.isHealthy(false)) {
                    throw new SQLException("Dedicated tenant datasource is not healthy");
                }
                return current.dataSource;
            }
        }
        evictLeastRecentlyUsedLocked();
        AgroalDataSource created = create(key, jdbcUrl, usernameSecretRef);
        pools.put(key, new CachedPool(jdbcUrl, usernameSecretRef, created, now));
        registerGaugeOnce();
        counter("openerp.tenant_db.pool_created", tenantId).increment();
        LOG.infof("Created dedicated datasource pool tenant=%s plugin=%s role=%s generation=%s",
                tenantId, pluginKey, datasourceRole, generation);
        return created;
    }

    public synchronized boolean isHealthy(UUID tenantId) {
        evictIdleLocked(Instant.now());
        boolean healthy = false;
        for (Map.Entry<PoolKey, CachedPool> entry : pools.entrySet()) {
            if (!entry.getKey().tenantId().equals(tenantId)) {
                continue;
            }
            try {
                healthy |= entry.getValue().dataSource.isHealthy(true);
            } catch (SQLException e) {
                counter("openerp.tenant_db.health_failures", tenantId).increment();
            }
        }
        return healthy;
    }

    /** Closes and forgets every pool of one tenant (registry moved to SHARED or DISABLED). */
    public synchronized void evict(UUID tenantId) {
        if (tenantId == null) {
            return;
        }
        List<PoolKey> doomed = new ArrayList<>();
        for (PoolKey key : pools.keySet()) {
            if (key.tenantId().equals(tenantId)) {
                doomed.add(key);
            }
        }
        for (PoolKey key : doomed) {
            CachedPool removed = pools.remove(key);
            if (removed != null) {
                closeQuietly(tenantId, removed.dataSource);
            }
        }
        if (!doomed.isEmpty()) {
            LOG.infof("Closed %d dedicated datasource pool(s) for tenant %s", doomed.size(), tenantId);
        }
    }

    /** Evicts one credential generation (rotation/revoke); other tenants are untouched. */
    public synchronized void evictGeneration(UUID tenantId, String pluginKey, String credentialGeneration) {
        String generation = credentialGeneration == null || credentialGeneration.isBlank()
                ? DEFAULT_GENERATION : credentialGeneration;
        PoolKey key = new PoolKey(tenantId,
                pluginKey == null ? CORE_PLUGIN : pluginKey,
                DEFAULT_ROLE, generation);
        CachedPool removed = pools.remove(key);
        if (removed != null) {
            closeQuietly(tenantId, removed.dataSource);
            LOG.infof("Closed rotated dedicated datasource pool tenant=%s plugin=%s generation=%s",
                    tenantId, key.pluginKey(), generation);
        }
    }

    public synchronized int activePoolCount() {
        evictIdleLocked(Instant.now());
        return pools.size();
    }

    public synchronized void invalidateAll() {
        for (Map.Entry<PoolKey, CachedPool> entry : pools.entrySet()) {
            closeQuietly(entry.getKey().tenantId(), entry.getValue().dataSource);
        }
        pools.clear();
    }

    private AgroalDataSource create(PoolKey key, String jdbcUrl, String usernameSecretRef) throws SQLException {
        TenantSecretResolver.Credentials credentials;
        try {
            credentials = secretResolver.resolve(usernameSecretRef);
        } catch (RuntimeException e) {
            counter("openerp.tenant_db.connection_failures", key.tenantId()).increment();
            // The exception message never contains the secret value.
            throw new SQLException("Dedicated tenant credentials could not be resolved: " + e.getMessage());
        }
        try {
            return AgroalDataSource.from(
                new AgroalDataSourceConfigurationSupplier()
                    .metricsEnabled(false)
                    .connectionPoolConfiguration(pool -> pool
                        .maxSize(Math.max(1, maxSize))
                        .minSize(Math.max(0, minSize))
                        .initialSize(0)
                        .acquisitionTimeout(Duration.ofSeconds(Math.max(1, acquisitionTimeoutSeconds)))
                        .reapTimeout(Duration.ofSeconds(Math.max(1, idleCloseSeconds)))
                        .transactionIntegration(new NarayanaTransactionIntegration(
                            transactionManager, transactionSynchronizationRegistry))
                        .connectionFactoryConfiguration(factory -> factory
                            .connectionProviderClassName("org.postgresql.Driver")
                            .jdbcUrl(jdbcUrl)
                            .principal(new NamePrincipal(credentials.username()))
                            .credential(new SimplePassword(credentials.password()))
                            // PgBouncer transaction pooling compatibility.
                            .jdbcProperty("prepareThreshold", "0"))));
        } catch (SQLException | RuntimeException e) {
            counter("openerp.tenant_db.connection_failures", key.tenantId()).increment();
            throw new SQLException("Dedicated tenant datasource could not be created", e);
        }
    }

    private void evictIdleLocked(Instant now) {
        if (idleCloseSeconds <= 0 || pools.isEmpty()) {
            return;
        }
        Duration idleLimit = Duration.ofSeconds(idleCloseSeconds);
        Iterator<Map.Entry<PoolKey, CachedPool>> iterator = pools.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<PoolKey, CachedPool> entry = iterator.next();
            CachedPool pool = entry.getValue();
            if (now.isAfter(pool.lastUsedAt.plus(idleLimit))
                    && pool.dataSource.getMetrics().activeCount() == 0) {
                closeQuietly(entry.getKey().tenantId(), pool.dataSource);
                iterator.remove();
                counter("openerp.tenant_db.pool_idle_closed", entry.getKey().tenantId()).increment();
                LOG.infof("Closed idle dedicated datasource pool tenant=%s plugin=%s",
                        entry.getKey().tenantId(), entry.getKey().pluginKey());
            }
        }
    }

    private void evictLeastRecentlyUsedLocked() {
        if (maxPools <= 0 || pools.size() < maxPools) {
            return;
        }
        Iterator<Map.Entry<PoolKey, CachedPool>> iterator = pools.entrySet().iterator();
        if (iterator.hasNext()) {
            Map.Entry<PoolKey, CachedPool> oldest = iterator.next();
            closeQuietly(oldest.getKey().tenantId(), oldest.getValue().dataSource);
            iterator.remove();
            counter("openerp.tenant_db.pool_lru_evicted", oldest.getKey().tenantId()).increment();
            LOG.infof("Evicted least-recently-used dedicated datasource pool tenant=%s plugin=%s",
                    oldest.getKey().tenantId(), oldest.getKey().pluginKey());
        }
    }

    private void registerGaugeOnce() {
        if (gaugeRegistered) {
            return;
        }
        Gauge.builder("openerp.tenant_db.pools.active", this, DedicatedTenantDatasourceFactory::activePoolCount)
            .description("Number of cached dedicated tenant datasource pools (bounded per (tenant,plugin,role,generation))")
            .register(meterRegistry);
        gaugeRegistered = true;
    }

    private Counter counter(String name, UUID tenantId) {
        return Counter.builder(name)
            .tag("tenant", tenantId == null ? "unknown" : tenantId.toString())
            .register(meterRegistry);
    }

    private void closeQuietly(UUID tenantId, AgroalDataSource dataSource) {
        try {
            dataSource.close();
        } catch (RuntimeException e) {
            LOG.warnf("Could not close the dedicated datasource pool for tenant %s: %s",
                tenantId, e.getMessage());
        }
    }

    private static String generationOf(String usernameSecretRef) {
        return usernameSecretRef == null || usernameSecretRef.isBlank()
                ? DEFAULT_GENERATION : usernameSecretRef;
    }

    @PreDestroy
    void shutdown() {
        invalidateAll();
    }

    private record PoolKey(UUID tenantId, String pluginKey, String datasourceRole, String credentialGeneration) {
    }

    private static final class CachedPool {
        private final String jdbcUrl;
        private final String usernameSecretRef;
        private final AgroalDataSource dataSource;
        private Instant lastUsedAt;

        private CachedPool(String jdbcUrl, String usernameSecretRef, AgroalDataSource dataSource,
                           Instant lastUsedAt) {
            this.jdbcUrl = jdbcUrl;
            this.usernameSecretRef = usernameSecretRef;
            this.dataSource = dataSource;
            this.lastUsedAt = lastUsedAt;
        }

        private boolean matches(String candidateUrl, String candidateSecretRef) {
            return jdbcUrl.equals(candidateUrl)
                && (usernameSecretRef == null ? candidateSecretRef == null
                    : usernameSecretRef.equals(candidateSecretRef));
        }
    }
}
