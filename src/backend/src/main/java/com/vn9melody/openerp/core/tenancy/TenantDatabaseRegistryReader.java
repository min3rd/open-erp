package com.vn9melody.openerp.core.tenancy;

import com.vn9melody.openerp.core.enums.TenantDatabaseStatus;
import com.vn9melody.openerp.core.enums.TenantDatabaseTier;
import io.agroal.api.AgroalDataSource;
import io.agroal.api.configuration.supplier.AgroalDataSourceConfigurationSupplier;
import io.agroal.api.security.NamePrincipal;
import io.agroal.api.security.SimplePassword;
import jakarta.annotation.PreDestroy;
import jakarta.enterprise.context.ApplicationScoped;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

/**
 * Reads the platform-global {@code tenant_database_registry} without joining the
 * request transaction (ADR-S19-005).
 *
 * <p>Hibernate asks for a target datasource while it is already acquiring a
 * connection. Reusing the JTA-enlisted default datasource at that point would
 * add a second enlisted connection to the same transaction, so this reader owns
 * a tiny independent pool with auto-commit semantics. The registry is metadata,
 * never tenant business data.</p>
 *
 * <p>Lookups are cached briefly ({@code openerp.datasource.dedicated.registry-cache-seconds})
 * so a per-session resolve does not issue a query every time. Registry writers
 * call {@link #invalidate(UUID)} after a tier change.</p>
 */
@ApplicationScoped
public class TenantDatabaseRegistryReader {

    private static final Logger LOG = Logger.getLogger(TenantDatabaseRegistryReader.class);
    private static final String SELECT_ONE = """
        SELECT tier, status, jdbc_url, username_secret_ref
          FROM tenant_database_registry
         WHERE tenant_id = ?
        """;
    private static final String SELECT_DEDICATED = """
        SELECT tenant_id, tier, status, jdbc_url, username_secret_ref
          FROM tenant_database_registry
         WHERE tier = 'DEDICATED'
         ORDER BY tenant_id
        """;

    @ConfigProperty(name = "quarkus.datasource.jdbc.url")
    String registryJdbcUrl;

    @ConfigProperty(name = "quarkus.datasource.username")
    String registryUsername;

    @ConfigProperty(name = "quarkus.datasource.password")
    String registryPassword;

    @ConfigProperty(name = "openerp.datasource.dedicated.registry-cache-seconds", defaultValue = "30")
    long cacheSeconds;

    /**
     * Bounded negative cache (ADR-S21-004 §8.2.1): a missing registry row must
     * never let an unbounded map grow with arbitrary tenant ids. O-R21-05 pending.
     */
    @ConfigProperty(name = "openerp.datasource.dedicated.registry-negative-cache-max", defaultValue = "256")
    int negativeCacheMax;

    private final ConcurrentHashMap<UUID, CachedRoute> cache = new ConcurrentHashMap<>();
    private volatile AgroalDataSource registryDataSource;

    public record TenantDatabaseRoute(UUID tenantId, TenantDatabaseTier tier, TenantDatabaseStatus status,
                                      String jdbcUrl, String usernameSecretRef) {
        public boolean isDedicated() {
            return tier == TenantDatabaseTier.DEDICATED;
        }
    }

    /** Returns the registry row for a tenant, or {@code null} when the tenant uses the shared database. */
    public TenantDatabaseRoute find(UUID tenantId) {
        if (tenantId == null) {
            return null;
        }
        long now = System.nanoTime();
        CachedRoute cached = cache.get(tenantId);
        if (cached != null && cached.expiresAtNanos > now) {
            return cached.route;
        }
        TenantDatabaseRoute route = queryOne(tenantId);
        if (cacheSeconds > 0 && (route != null || negativeCount() < negativeCacheMax)) {
            cache.put(tenantId, new CachedRoute(route, now + Duration.ofSeconds(cacheSeconds).toNanos()));
        }
        return route;
    }

    private long negativeCount() {
        return cache.values().stream().filter(cached -> cached.route == null).count();
    }

    /** Every DEDICATED registry row; used by provisioning and the dedicated DB health check. */
    public List<TenantDatabaseRoute> listDedicated() {
        List<TenantDatabaseRoute> routes = new ArrayList<>();
        try (Connection connection = registryDataSource().getConnection();
             PreparedStatement statement = connection.prepareStatement(SELECT_DEDICATED);
             ResultSet resultSet = statement.executeQuery()) {
            while (resultSet.next()) {
                routes.add(new TenantDatabaseRoute(
                    resultSet.getObject("tenant_id", UUID.class),
                    TenantDatabaseTier.valueOf(resultSet.getString("tier")),
                    TenantDatabaseStatus.valueOf(resultSet.getString("status")),
                    resultSet.getString("jdbc_url"),
                    resultSet.getString("username_secret_ref")));
            }
        } catch (SQLException | RuntimeException e) {
            LOG.warnf("Could not read the tenant database registry: %s", e.getMessage());
        }
        return routes;
    }

    public void invalidate(UUID tenantId) {
        if (tenantId != null) {
            cache.remove(tenantId);
        }
    }

    public void invalidateAll() {
        cache.clear();
    }

    private TenantDatabaseRoute queryOne(UUID tenantId) {
        try (Connection connection = registryDataSource().getConnection();
             PreparedStatement statement = connection.prepareStatement(SELECT_ONE)) {
            statement.setObject(1, tenantId);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (!resultSet.next()) {
                    return null;
                }
                return new TenantDatabaseRoute(
                    tenantId,
                    TenantDatabaseTier.valueOf(resultSet.getString("tier")),
                    TenantDatabaseStatus.valueOf(resultSet.getString("status")),
                    resultSet.getString("jdbc_url"),
                    resultSet.getString("username_secret_ref"));
            }
        } catch (SQLException | RuntimeException e) {
            throw new IllegalStateException(
                "Could not resolve the tenant database registry for tenant " + tenantId, e);
        }
    }

    private AgroalDataSource registryDataSource() {
        AgroalDataSource current = registryDataSource;
        if (current != null) {
            return current;
        }
        synchronized (this) {
            if (registryDataSource == null) {
                try {
                    registryDataSource = AgroalDataSource.from(
                        new AgroalDataSourceConfigurationSupplier()
                            .metricsEnabled(false)
                            .connectionPoolConfiguration(pool -> pool
                                .maxSize(2)
                                .minSize(0)
                                .initialSize(0)
                                .acquisitionTimeout(Duration.ofSeconds(5))
                                .connectionFactoryConfiguration(factory -> factory
                                    .connectionProviderClassName("org.postgresql.Driver")
                                    .jdbcUrl(registryJdbcUrl)
                                    .principal(new NamePrincipal(registryUsername))
                                    .credential(new SimplePassword(registryPassword))
                                    // PgBouncer transaction pooling compatibility.
                                    .jdbcProperty("prepareThreshold", "0"))));
                } catch (SQLException e) {
                    throw new IllegalStateException("Could not open the tenant registry datasource", e);
                }
            }
            return registryDataSource;
        }
    }

    @PreDestroy
    void close() {
        AgroalDataSource current = registryDataSource;
        if (current != null) {
            current.close();
        }
    }

    private record CachedRoute(TenantDatabaseRoute route, long expiresAtNanos) {
    }
}
