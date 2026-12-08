package com.vn9melody.openerp.core.tenancy;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Pattern;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.output.MigrateResult;
import org.jboss.logging.Logger;

/**
 * Creates a physical PostgreSQL database for a DEDICATED tenant, applies the
 * same Flyway migrations as Core and verifies the result (TASK-559).
 *
 * <p>Idempotent: the database is created only when missing and Flyway only
 * applies pending migrations, so an interrupted run can be retried. No
 * credential is logged and the database name is validated as a PostgreSQL
 * identifier before it is interpolated into DDL.</p>
 *
 * <p>The ops runbook calls this from the platform provisioning job, then flips
 * the registry row to ACTIVE. A failed migration leaves the row in
 * PROVISIONING; the router fails closed for that tenant.</p>
 */
@ApplicationScoped
public class TenantDatabaseProvisioner {

    private static final Logger LOG = Logger.getLogger(TenantDatabaseProvisioner.class);
    private static final Pattern DATABASE_NAME = Pattern.compile("[a-z][a-z0-9_]{0,62}");
    private static final String POSTGRESQL_PREFIX = "jdbc:postgresql:";
    private static final String MIGRATION_LOCATION = "classpath:db/migration";

    @Inject
    TenantSecretResolver secretResolver;

    @ConfigProperty(name = "openerp.datasource.dedicated.admin-url",
        defaultValue = "jdbc:postgresql://localhost:5432/postgres")
    String adminUrl;

    @ConfigProperty(name = "openerp.datasource.dedicated.admin-username")
    Optional<String> adminUsername;

    @ConfigProperty(name = "openerp.datasource.dedicated.admin-password")
    Optional<String> adminPassword;

    @ConfigProperty(name = "openerp.datasource.dedicated.provisioning-connect-timeout-seconds",
        defaultValue = "5")
    int connectTimeoutSeconds;

    public record ProvisioningResult(UUID tenantId, String databaseName, boolean databaseCreated,
                                     int migrationsExecuted, String schemaVersion, boolean healthy) {
    }

    public ProvisioningResult provision(UUID tenantId, String databaseName, String jdbcUrl,
                                        String usernameSecretRef) {
        if (tenantId == null) {
            throw new IllegalArgumentException("tenantId is required to provision a dedicated database");
        }
        if (databaseName == null || !DATABASE_NAME.matcher(databaseName).matches()) {
            throw new IllegalArgumentException("Invalid dedicated database name");
        }
        if (jdbcUrl == null || !jdbcUrl.startsWith(POSTGRESQL_PREFIX)) {
            throw new IllegalArgumentException("Dedicated tenant provisioning requires a PostgreSQL JDBC URL");
        }
        boolean created = createDatabaseIfMissing(databaseName);
        TenantSecretResolver.Credentials credentials = secretResolver.resolve(usernameSecretRef);

        Flyway flyway = Flyway.configure()
            .dataSource(jdbcUrl, credentials.username(), credentials.password())
            .locations(MIGRATION_LOCATION)
            .baselineOnMigrate(true)
            .load();
        MigrateResult migrate = flyway.migrate();
        String schemaVersion = flyway.info().current() == null
            ? null : flyway.info().current().getVersion().getVersion();
        boolean healthy = healthCheck(jdbcUrl, credentials);
        LOG.infof("Tenant %s dedicated database %s provisioned (created=%s, migrations=%d, version=%s, healthy=%s)",
            tenantId, databaseName, created, migrate.migrationsExecuted, schemaVersion, healthy);
        return new ProvisioningResult(tenantId, databaseName, created,
            migrate.migrationsExecuted, schemaVersion, healthy);
    }

    /** Pings the dedicated database and verifies Flyway completed successfully. */
    public boolean healthCheck(String jdbcUrl, TenantSecretResolver.Credentials credentials) {
        try (Connection connection = DriverManager.getConnection(
            withConnectTimeout(jdbcUrl), credentials.username(), credentials.password())) {
            try (Statement statement = connection.createStatement();
                 ResultSet result = statement.executeQuery("SELECT 1")) {
                if (!result.next()) {
                    return false;
                }
            }
            try (PreparedStatement statement = connection.prepareStatement(
                "SELECT count(*) FROM flyway_schema_history WHERE success = false");
                 ResultSet result = statement.executeQuery()) {
                return result.next() && result.getInt(1) == 0;
            }
        } catch (SQLException e) {
            LOG.warnf("Dedicated tenant database health check failed: %s", e.getMessage());
            return false;
        }
    }

    private boolean createDatabaseIfMissing(String databaseName) {
        String user = resolveAdminUsername();
        String password = resolveAdminPassword();
        try (Connection connection = DriverManager.getConnection(
            withConnectTimeout(adminUrl), user, password)) {
            connection.setAutoCommit(true);
            if (databaseExists(connection, databaseName)) {
                return false;
            }
            try (Statement statement = connection.createStatement()) {
                statement.execute("CREATE DATABASE \"" + databaseName + "\"");
            }
            LOG.infof("Created dedicated tenant database %s", databaseName);
            return true;
        } catch (SQLException e) {
            throw new IllegalStateException(
                "Could not create the dedicated tenant database " + databaseName + ": " + e.getMessage(), e);
        }
    }

    private boolean databaseExists(Connection connection, String databaseName) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
            "SELECT 1 FROM pg_database WHERE datname = ?")) {
            statement.setString(1, databaseName);
            try (ResultSet result = statement.executeQuery()) {
                return result.next();
            }
        }
    }

    private String resolveAdminUsername() {
        String username = adminUsername.orElse("");
        if (!username.isBlank()) {
            return username;
        }
        throw new IllegalStateException(
            "openerp.datasource.dedicated.admin-username is required to provision a dedicated database");
    }

    private String resolveAdminPassword() {
        String password = adminPassword.orElse("");
        if (!password.isBlank()) {
            return password;
        }
        throw new IllegalStateException(
            "openerp.datasource.dedicated.admin-password is required to provision a dedicated database");
    }

    private String withConnectTimeout(String jdbcUrl) {
        if (jdbcUrl.contains("connectTimeout=")) {
            return jdbcUrl;
        }
        return jdbcUrl + (jdbcUrl.contains("?") ? "&" : "?")
            + "connectTimeout=" + Math.max(1, connectTimeoutSeconds);
    }
}
