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
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

/**
 * Creates and caches one Agroal pool per DEDICATED tenant (ADR-S19-005 /
 * TASK-559).
 *
 * <p>Pools are created only when a tenant has an ACTIVE DEDICATED registry row.
 * Each pool participates in the Narayana JTA transaction so Hibernate commits
 * and rolls back with the request transaction. A registry tier/URL change
 * replaces the pool; a disabled tenant gets its pool closed and removed.
 * Passwords are resolved by {@link TenantSecretResolver} and never logged.</p>
 */
@ApplicationScoped
public class DedicatedTenantDatasourceFactory {

    private static final Logger LOG = Logger.getLogger(DedicatedTenantDatasourceFactory.class);
    private static final String POSTGRESQL_PREFIX = "jdbc:postgresql:";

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

    private final ConcurrentHashMap<UUID, CachedPool> pools = new ConcurrentHashMap<>();

    public DedicatedTenantDatasourceFactory() {
        // Gauge is registered lazily in the first pool creation to avoid a CDI
        // constructor dependency on the registry during native-image analysis.
    }

    /**
     * Returns the pool for a DEDICATED tenant, creating or replacing it when the
     * registry coordinates changed.
     */
    public AgroalDataSource pool(UUID tenantId, String jdbcUrl, String usernameSecretRef) throws SQLException {
        if (tenantId == null) {
            throw new SQLException("A tenant id is required to create a dedicated datasource");
        }
        if (jdbcUrl == null || !jdbcUrl.startsWith(POSTGRESQL_PREFIX)) {
            throw new SQLException("Dedicated tenant datasource must use a PostgreSQL JDBC URL");
        }
        CachedPool current = pools.get(tenantId);
        if (current != null && current.matches(jdbcUrl, usernameSecretRef)) {
            if (!current.dataSource.isHealthy(false)) {
                throw new SQLException("Dedicated tenant datasource is not healthy");
            }
            return current.dataSource;
        }
        synchronized (this) {
            current = pools.get(tenantId);
            if (current != null && current.matches(jdbcUrl, usernameSecretRef)) {
                return current.dataSource;
            }
            if (current != null) {
                closeQuietly(tenantId, current.dataSource);
                pools.remove(tenantId);
            }
            AgroalDataSource created = create(tenantId, jdbcUrl, usernameSecretRef);
            pools.put(tenantId, new CachedPool(jdbcUrl, usernameSecretRef, created));
            registerGauges();
            counter("openerp.tenant_db.pool_created", tenantId).increment();
            LOG.infof("Created dedicated datasource pool for tenant %s", tenantId);
            return created;
        }
    }

    public boolean isHealthy(UUID tenantId) {
        CachedPool pool = pools.get(tenantId);
        if (pool == null) {
            return false;
        }
        try {
            return pool.dataSource.isHealthy(true);
        } catch (SQLException e) {
            counter("openerp.tenant_db.health_failures", tenantId).increment();
            return false;
        }
    }

    /** Closes and forgets the tenant pool (registry moved to SHARED or DISABLED). */
    public void evict(UUID tenantId) {
        CachedPool removed = pools.remove(tenantId);
        if (removed != null) {
            closeQuietly(tenantId, removed.dataSource);
            LOG.infof("Closed dedicated datasource pool for tenant %s", tenantId);
        }
    }

    public int activePoolCount() {
        return pools.size();
    }

    public void invalidateAll() {
        pools.keySet().forEach(this::evict);
    }

    private AgroalDataSource create(UUID tenantId, String jdbcUrl, String usernameSecretRef) throws SQLException {
        TenantSecretResolver.Credentials credentials;
        try {
            credentials = secretResolver.resolve(usernameSecretRef);
        } catch (RuntimeException e) {
            counter("openerp.tenant_db.connection_failures", tenantId).increment();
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
            counter("openerp.tenant_db.connection_failures", tenantId).increment();
            throw new SQLException("Dedicated tenant datasource could not be created", e);
        }
    }

    private void registerGauges() {
        Gauge.builder("openerp.tenant_db.pools.active", this, DedicatedTenantDatasourceFactory::activePoolCount)
            .description("Number of cached dedicated tenant datasource pools")
            .register(meterRegistry);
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

    @PreDestroy
    void shutdown() {
        invalidateAll();
    }

    private record CachedPool(String jdbcUrl, String usernameSecretRef, AgroalDataSource dataSource) {
        boolean matches(String candidateUrl, String candidateSecretRef) {
            return jdbcUrl.equals(candidateUrl)
                && (usernameSecretRef == null ? candidateSecretRef == null
                    : usernameSecretRef.equals(candidateSecretRef));
        }
    }
}
