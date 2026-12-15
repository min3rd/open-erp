package com.vn9melody.openerp.core.registry;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.agroal.api.AgroalDataSource;
import io.agroal.api.configuration.supplier.AgroalDataSourceConfigurationSupplier;
import io.agroal.api.security.NamePrincipal;
import io.agroal.api.security.SimplePassword;
import jakarta.annotation.PreDestroy;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

/**
 * Fail-closed registry validation for {@code tenant_<id8>_<plugin>} schema
 * resolution (DES-DB-S21-001 0.14 section 17.1.1, ADR-S21-004 1.2 E1).
 *
 * <p>Only metadata is read: the tenant/plugin installation row, the Entity
 * Registry entry (which carries the schema pattern and the typed repository
 * signature) and the physical schema catalog. No plugin business table or
 * column name is ever built from a string here — the schema identifier is
 * computed by {@code TenantSchemaResolver} from an authenticated tenant and a
 * configured plugin key, then checked against these three independent facts.</p>
 *
 * <p>Queries use a small independent pool: Hibernate asks for a connection
 * while a JTA transaction is starting, so reusing the enlisted datasource
 * would add a second enlisted connection. Registry rows are metadata, never
 * tenant business data.</p>
 */
@ApplicationScoped
public class TenantSchemaRegistryValidator {

    /** Canonical schema identifier pattern (DES-DB 17.1.1). */
    public static final Pattern SCHEMA_PATTERN = Pattern.compile("^tenant_[0-9a-f]{8}_[a-z0-9-]+$");

    private static final Logger LOG = Logger.getLogger(TenantSchemaRegistryValidator.class);
    private static final String TENANT_PLUGIN_SQL = """
        SELECT 1 FROM tenant_plugins
         WHERE tenant_id = ? AND plugin_key = ? AND status = 'ACTIVE' AND storage_schema = ?
        """;
    private static final String ENTITY_SQL = """
        SELECT schema_definition::text FROM sys_entity_registry WHERE plugin_id = ?
        """;
    private static final String SCHEMA_SQL = """
        SELECT 1 FROM information_schema.schemata WHERE schema_name = ?
        """;

    @ConfigProperty(name = "quarkus.datasource.jdbc.url")
    String registryJdbcUrl;

    @ConfigProperty(name = "quarkus.datasource.username")
    String registryUsername;

    @ConfigProperty(name = "quarkus.datasource.password")
    String registryPassword;

    @ConfigProperty(name = "openerp.plugin.schema.registry-cache-seconds", defaultValue = "5")
    long cacheSeconds;

    @Inject
    ObjectMapper objectMapper;

    private final ConcurrentHashMap<String, CachedDecision> cache = new ConcurrentHashMap<>();
    private volatile AgroalDataSource registryDataSource;

    /** All three checks must pass; a cached positive is reused briefly. */
    public boolean validate(UUID tenantId, String pluginKey, String schema) {
        if (tenantId == null || pluginKey == null || pluginKey.isBlank() || schema == null) {
            return false;
        }
        if (!SCHEMA_PATTERN.matcher(schema).matches()) {
            return false;
        }
        String key = tenantId + "|" + pluginKey + "|" + schema;
        long now = System.nanoTime();
        CachedDecision cached = cache.get(key);
        if (cached != null && cached.expiresAtNanos > now) {
            return cached.valid;
        }
        boolean valid = isActiveTenantPlugin(tenantId, pluginKey, schema)
            && hasRegisteredEntity(pluginKey, schema)
            && schemaExists(schema);
        if (cacheSeconds > 0) {
            cache.put(key, new CachedDecision(valid, now + Duration.ofSeconds(cacheSeconds).toNanos()));
        }
        return valid;
    }

    boolean isActiveTenantPlugin(UUID tenantId, String pluginKey, String schema) {
        try (Connection connection = registryDataSource().getConnection();
             PreparedStatement statement = connection.prepareStatement(TENANT_PLUGIN_SQL)) {
            statement.setObject(1, tenantId);
            statement.setString(2, pluginKey);
            statement.setString(3, schema);
            try (ResultSet result = statement.executeQuery()) {
                return result.next();
            }
        } catch (SQLException | RuntimeException e) {
            LOG.warnf("Tenant/plugin installation lookup failed: %s", e.getMessage());
            return false;
        }
    }

    public boolean hasRegisteredEntity(String pluginKey, String schema) {
        try (Connection connection = registryDataSource().getConnection();
             PreparedStatement statement = connection.prepareStatement(ENTITY_SQL)) {
            statement.setString(1, pluginKey);
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    JsonNode metadata = objectMapper.readTree(result.getString(1));
                    JsonNode pattern = metadata.get("schema_pattern");
                    if (pattern != null && pattern.isTextual()
                        && Pattern.compile(pattern.asText()).matcher(schema).matches()) {
                        return true;
                    }
                }
            }
        } catch (Exception e) {
            LOG.warnf("Entity Registry schema-pattern lookup failed: %s", e.getMessage());
        }
        return false;
    }

    boolean schemaExists(String schema) {
        try (Connection connection = registryDataSource().getConnection();
             PreparedStatement statement = connection.prepareStatement(SCHEMA_SQL)) {
            statement.setString(1, schema);
            try (ResultSet result = statement.executeQuery()) {
                return result.next();
            }
        } catch (SQLException | RuntimeException e) {
            LOG.warnf("Schema catalog lookup failed: %s", e.getMessage());
            return false;
        }
    }

    /** Called by provisioning/admin flows after a registry or schema change. */
    public void invalidate() {
        cache.clear();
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
                                    .jdbcProperty("prepareThreshold", "0"))));
                } catch (SQLException e) {
                    throw new IllegalStateException("Could not open the schema registry datasource", e);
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

    private record CachedDecision(boolean valid, long expiresAtNanos) {
    }
}
