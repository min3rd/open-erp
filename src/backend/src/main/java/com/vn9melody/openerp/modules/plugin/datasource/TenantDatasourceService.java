package com.vn9melody.openerp.modules.plugin.datasource;

import com.vn9melody.openerp.core.api.ApiException;
import com.vn9melody.openerp.modules.plugin.api.PluginErrorCode;
import jakarta.enterprise.context.ApplicationScoped;
import java.security.SecureRandom;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Base64;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

/**
 * Tenant Datasource Router (SOL-02 section 3, TASK-337): provisions one
 * PostgreSQL schema + login role per (tenant, plugin) with least privilege.
 * Credentials are re-generated on every deploy and never persisted in plain text.
 *
 * <p>Sprint 19 / G1 follow-up: DDL/DCL must not run on the request
 * {@code EntityManager}. Tenant requests execute inside the filter transaction
 * as {@code openerp_app} (NOBYPASSRLS, NOCREATEROLE), so {@code CREATE
 * SCHEMA}/{@code CREATE ROLE} would fail with SQLState 42501. Provisioning
 * therefore opens its own JDBC connection authenticated as the owner/provisioner
 * role ({@code openerp.plugin.provisioning.username}, falling back to the
 * primary datasource user) and never joins the request transaction.</p>
 */
@ApplicationScoped
public class TenantDatasourceService {

    private static final Logger LOG = Logger.getLogger(TenantDatasourceService.class);
    private static final SecureRandom RANDOM = new SecureRandom();

    @ConfigProperty(name = "openerp.plugin.provisioning.username")
    Optional<String> provisioningUsername;

    @ConfigProperty(name = "openerp.plugin.provisioning.password")
    Optional<String> provisioningPassword;

    @ConfigProperty(name = "quarkus.datasource.username")
    Optional<String> datasourceUsername;

    @ConfigProperty(name = "quarkus.datasource.password")
    Optional<String> datasourcePassword;

    @ConfigProperty(name = "openerp.plugin.datasource.schema-prefix", defaultValue = "tenant_")
    String schemaPrefix;

    @ConfigProperty(name = "quarkus.datasource.jdbc.url")
    String jdbcUrl;

    /** Sprint 20 / FEAT-68 D-04: in-process roles are NOLOGIN. */
    @ConfigProperty(name = "openerp.plugin.runtime.mode", defaultValue = "container")
    String runtimeMode;

    public record TenantDatasource(String schema, String role, String password, String jdbcUrl) {}

    public TenantDatasource ensureDatasource(UUID tenantId, String pluginKey) {
        if (tenantId == null || pluginKey == null || pluginKey.isBlank()) {
            throw new ApiException(400, PluginErrorCode.PLUGIN_TENANT_DATASOURCE_FAILED,
                    "Tenant and plugin are required");
        }
        String suffix = tenantId.toString().replace("-", "").substring(0, 8);
        String schema = schemaPrefix + suffix + "_" + sanitize(pluginKey);
        String role = schema + "_app";
        String password = randomPassword();
        boolean inprocess = "inprocess".equalsIgnoreCase(runtimeMode);
        try (Connection connection = DriverManager.getConnection(jdbcUrl,
                resolveProvisioningUser(), resolveProvisioningPassword());
                Statement statement = connection.createStatement()) {
            statement.execute("CREATE SCHEMA IF NOT EXISTS " + schema);
            alignSchemaOwner(statement, schema);
            // D-04: the in-process executor assumes this role with SET LOCAL ROLE,
            // so it never needs a login/password. Container mode keeps LOGIN for
            // compatibility with older installations.
            statement.execute("""
                    DO $$
                    BEGIN
                        IF NOT EXISTS (SELECT FROM pg_roles WHERE rolname = '%s') THEN
                            CREATE ROLE %s %s;
                        END IF;
                    END $$;
                    """.formatted(role, role, inprocess ? "NOLOGIN" : "LOGIN"));
            if (!inprocess) {
                statement.execute("ALTER ROLE " + role + " WITH PASSWORD '" + password + "'");
            }
            if (inprocess) {
                // Existing installations may have created the role with LOGIN.
                statement.execute("ALTER ROLE " + quoteIdent(role) + " NOLOGIN");
                // The owner/provisioning session must be a member to SET LOCAL ROLE.
                statement.execute("GRANT " + role + " TO " + quoteIdent(resolveProvisioningUser()));
            }
            statement.execute("GRANT USAGE, CREATE ON SCHEMA " + schema + " TO " + role);
            // Core migrations seed the tenant schema before the plugin container
            // starts, so the runtime role must also get privileges on existing
            // tables/sequences (and on future ones created by the owner).
            statement.execute("GRANT ALL PRIVILEGES ON ALL TABLES IN SCHEMA " + schema + " TO " + role);
            statement.execute("GRANT ALL PRIVILEGES ON ALL SEQUENCES IN SCHEMA " + schema + " TO " + role);
            statement.execute("ALTER DEFAULT PRIVILEGES IN SCHEMA " + schema
                    + " GRANT ALL PRIVILEGES ON TABLES TO " + role);
            statement.execute("ALTER DEFAULT PRIVILEGES IN SCHEMA " + schema
                    + " GRANT ALL PRIVILEGES ON SEQUENCES TO " + role);
            statement.execute("REVOKE ALL ON SCHEMA public FROM " + role);
        } catch (SQLException e) {
            LOG.errorf("Plugin datasource provisioning failed for tenant %s plugin %s: %s",
                    tenantId, pluginKey, e.getMessage());
            throw new ApiException(500, PluginErrorCode.PLUGIN_TENANT_DATASOURCE_FAILED,
                    "Cannot provision tenant datasource");
        }
        return new TenantDatasource(schema, role, password, jdbcUrl);
    }

    /**
     * D-04 backfill: ensure the provisioning/owner session can SET LOCAL ROLE
     * for an existing tenant plugin schema. Idempotent; never creates a role
     * or drops data.
     */
    public void grantRoleToOwner(String schema) {
        if (schema == null || schema.isBlank()) {
            return;
        }
        String role = schema + "_app";
        try (Connection connection = DriverManager.getConnection(jdbcUrl,
                resolveProvisioningUser(), resolveProvisioningPassword());
                Statement statement = connection.createStatement()) {
            statement.execute("ALTER ROLE " + quoteIdent(role) + " NOLOGIN");
            statement.execute("GRANT " + quoteIdent(role) + " TO "
                    + quoteIdent(resolveProvisioningUser()));
        } catch (SQLException e) {
            LOG.warnf("Plugin role backfill failed for schema %s: %s", schema, e.getMessage());
        }
    }

    /**
     * BUG-321: migrations run on an owner connection. If the schema already
     * exists and was created by another role (older installs, restored
     * databases), take ownership when allowed, otherwise at least grant the
     * provisioner USAGE+CREATE so CREATE TABLE can run. Fail with a clear
     * provisioning error when neither is possible.
     */
    private void alignSchemaOwner(Statement statement, String schema) throws SQLException {
        String provisioner;
        try {
            provisioner = resolveProvisioningUser();
        } catch (SQLException e) {
            return;
        }
        String owner = null;
        try (java.sql.PreparedStatement query = statement.getConnection().prepareStatement(
                "SELECT pg_get_userbyid(nspowner) FROM pg_namespace WHERE nspname = ?")) {
            query.setString(1, schema);
            try (java.sql.ResultSet resultSet = query.executeQuery()) {
                if (resultSet.next()) {
                    owner = resultSet.getString(1);
                }
            }
        } catch (SQLException e) {
            LOG.debugf("Cannot inspect owner of plugin schema %s: %s", schema, e.getMessage());
        }
        if (owner == null || owner.equals(provisioner)) {
            return;
        }
        try {
            statement.execute("ALTER SCHEMA " + quoteIdent(schema) + " OWNER TO " + quoteIdent(provisioner));
            LOG.infof("Plugin schema %s ownership moved from %s to %s", schema, owner, provisioner);
            return;
        } catch (SQLException alterError) {
            LOG.warnf("Cannot move plugin schema %s owner %s to %s: %s",
                    schema, owner, provisioner, alterError.getMessage());
        }
        try {
            statement.execute("GRANT USAGE, CREATE ON SCHEMA " + quoteIdent(schema)
                    + " TO " + quoteIdent(provisioner));
        } catch (SQLException grantError) {
            LOG.errorf("Plugin schema %s is owned by %s and provisioning user %s cannot be granted "
                    + "USAGE/CREATE: %s", schema, owner, provisioner, grantError.getMessage());
            throw new SQLException("PLUGIN_SCHEMA_OWNERSHIP_CONFLICT:" + schema, grantError);
        }
    }

    private String quoteIdent(String value) {
        return '"' + value.replace("\"", "\"\"") + '"';
    }

    private String resolveProvisioningUser() throws SQLException {
        return provisioningUsername.or(() -> datasourceUsername)
                .filter(value -> !value.isBlank())
                .orElseThrow(() -> new SQLException("No plugin provisioning database user configured"));
    }

    private String resolveProvisioningPassword() {
        return provisioningPassword.or(() -> datasourcePassword).orElse("");
    }

    private String sanitize(String pluginKey) {
        String value = pluginKey.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "_");
        return value.length() > 40 ? value.substring(0, 40) : value;
    }

    private String randomPassword() {
        byte[] bytes = new byte[24];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
