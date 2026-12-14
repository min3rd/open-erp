package com.vn9melody.openerp.modules.plugin.datasource;

import com.vn9melody.openerp.core.api.ApiException;
import com.vn9melody.openerp.modules.plugin.api.PluginErrorCode;
import jakarta.enterprise.context.ApplicationScoped;
import java.security.SecureRandom;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Pattern;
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
 *
 * <p>Sprint 21 / TASK-605: schema ownership moves to a dedicated
 * {@code <schema>_owner} role (NOLOGIN) with {@code openerp_migrator} as a
 * {@code SET TRUE, INHERIT FALSE} member, a SELECT-only
 * {@code <schema>_backup} role, and least privilege grants for
 * {@code <schema>_app}. Schema/role DDL uses the DBA provisioning identity
 * (fail-closed capability check); the migration/contract-view chain uses the
 * dedicated {@code openerp_provisioner} identity and its
 * {@code openerp_migrator} membership/settings preflight
 * ({@code PLUGIN_DB_PROVISIONER_NOT_READY}).</p>
 */
@ApplicationScoped
public class TenantDatasourceService {

    private static final Logger LOG = Logger.getLogger(TenantDatasourceService.class);
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final Pattern SAFE_IDENTIFIER = Pattern.compile("[A-Za-z0-9_]+");

    public static final String CODE_PROVISIONER_NOT_READY =
            PluginErrorCode.PLUGIN_DB_PROVISIONER_NOT_READY;

    @ConfigProperty(name = "openerp.plugin.provisioning.username")
    Optional<String> provisioningUsername;

    @ConfigProperty(name = "openerp.plugin.provisioning.password")
    Optional<String> provisioningPassword;

    /** M-05: dedicated migration/provisioning login (secret store / ops). */
    @ConfigProperty(name = "openerp.plugin.db.provisioner.username")
    Optional<String> provisionerUsername;

    @ConfigProperty(name = "openerp.plugin.db.provisioner.password")
    Optional<String> provisionerPassword;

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

    /** Sprint 21 / M-05: provisioning identity; fail-closed when not ready. */
    @ConfigProperty(name = "openerp.plugin.db.provisioner.role", defaultValue = "openerp_provisioner")
    String provisionerRole;

    @ConfigProperty(name = "openerp.plugin.db.migrator.role", defaultValue = "openerp_migrator")
    String migratorRole;

    public record TenantDatasource(String schema, String role, String password, String jdbcUrl) {}

    private record RoleInfo(boolean canLogin, boolean superuser, boolean bypassRls,
                            boolean createDb, boolean createRole) {}

    public TenantDatasource ensureDatasource(UUID tenantId, String pluginKey) {
        if (tenantId == null || pluginKey == null || pluginKey.isBlank()) {
            throw new ApiException(400, PluginErrorCode.PLUGIN_TENANT_DATASOURCE_FAILED,
                    "Tenant and plugin are required");
        }
        String suffix = tenantId.toString().replace("-", "").substring(0, 8);
        String schema = schemaPrefix + suffix + "_" + sanitize(pluginKey);
        String password = randomPassword();
        provision(schema, TenantProvisioningOptions.forTenant(tenantId, pluginKey, password));
        return new TenantDatasource(schema, schema + "_app", password, jdbcUrl);
    }

    /**
     * Idempotent schema ownership/ACL repair used by the startup bootstrap and
     * the role backfill job. Never rotates the {@code <schema>_app} password so
     * running plugin containers keep their current credential.
     */
    public void ensureSchemaOwnership(String schema) {
        if (!isManagedSchema(schema)) {
            LOG.warnf("Skipping plugin schema ownership repair for non-managed schema: %s", schema);
            return;
        }
        provision(schema, TenantProvisioningOptions.repairOnly());
    }

    /** Only {@code <schema-prefix><id8hex>_<plugin>} schemas are Core-managed. */
    public boolean isManagedSchema(String schema) {
        if (schema == null || !schema.startsWith(schemaPrefix)
                || schema.length() <= schemaPrefix.length()
                || !SAFE_IDENTIFIER.matcher(schema).matches()) {
            return false;
        }
        String rest = schema.substring(schemaPrefix.length());
        int separator = rest.indexOf('_');
        if (separator != 8) {
            return false;
        }
        String id8 = rest.substring(0, separator);
        if (!id8.matches("[0-9a-f]{8}")) {
            return false;
        }
        String plugin = rest.substring(separator + 1);
        return !plugin.isBlank() && plugin.matches("[a-z0-9_]+");
    }

    private void provision(String schema, TenantProvisioningOptions options) {
        if (!isManagedSchema(schema)) {
            throw new ApiException(500, PluginErrorCode.PLUGIN_TENANT_DATASOURCE_FAILED,
                    "Invalid plugin schema name");
        }
        String ownerRole = schema + "_owner";
        if (ownerRole.length() > 63 || (schema + "_backup").length() > 63) {
            throw new ApiException(500, PluginErrorCode.PLUGIN_TENANT_DATASOURCE_FAILED,
                    "Plugin schema name is too long for a role name");
        }
        try (Connection connection = openAdminConnection()) {
            boolean previousAutoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);
            try {
                assertAdminReady(connection);
                provisionSchema(connection, schema, options);
                connection.commit();
            } catch (SQLException e) {
                rollbackQuietly(connection);
                LOG.errorf("Plugin datasource provisioning failed for schema %s: %s", schema, e.getMessage());
                throw new ApiException(500, PluginErrorCode.PLUGIN_TENANT_DATASOURCE_FAILED,
                        "Cannot provision tenant datasource");
            } catch (RuntimeException e) {
                rollbackQuietly(connection);
                throw e;
            } finally {
                try {
                    connection.setAutoCommit(previousAutoCommit);
                } catch (SQLException ignored) {
                    // closing the connection below
                }
            }
        } catch (SQLException e) {
            LOG.errorf("Plugin provisioning connection failed for schema %s: %s", schema, e.getMessage());
            throw new ApiException(500, PluginErrorCode.PLUGIN_TENANT_DATASOURCE_FAILED,
                    "Cannot connect to the plugin provisioning database");
        }
    }

    private void provisionSchema(Connection connection, String schema,
                                 TenantProvisioningOptions options) throws SQLException {
        String owner = schema + "_owner";
        String backup = schema + "_backup";
        String app = schema + "_app";
        String sessionUser = currentUser(connection);
        boolean inprocess = "inprocess".equalsIgnoreCase(runtimeMode);

        ensureRole(connection, owner, false, "Plugin schema owner role");
        ensureRole(connection, backup, false, "Plugin backup role");
        ensureRole(connection, app, !inprocess, "Plugin application role");
        // Enforce the stable attributes even for legacy installations.
        alterRoleLogin(connection, owner, false);
        alterRoleLogin(connection, backup, false);
        alterRoleLogin(connection, app, !inprocess);

        if (options.password() != null && !inprocess) {
            execute(connection, "ALTER ROLE " + quoteIdent(app) + " WITH PASSWORD "
                    + quoteLiteral(options.password()));
        }
        if (inprocess) {
            // Legacy in-process executor uses SET LOCAL ROLE; it never needs a login.
            execute(connection, "GRANT " + quoteIdent(app) + " TO " + quoteIdent(sessionUser));
        }

        if (!schemaExists(connection, schema)) {
            execute(connection, "CREATE SCHEMA " + quoteIdent(schema));
        }
        // Schema/object ownership moves to the dedicated NOLOGIN owner. This
        // command runs as the provisioning/DBA identity (or superuser) because
        // <schema>_owner cannot transfer its own schema before it owns it.
        execute(connection, "ALTER SCHEMA " + quoteIdent(schema) + " OWNER TO " + quoteIdent(owner));
        transferLegacyOwnership(connection, schema, owner);
        execute(connection, "GRANT " + quoteIdent(owner) + " TO " + quoteIdent(migratorRole)
                + " WITH INHERIT FALSE, SET TRUE");
        grantTenantLookup(connection, owner);

        // DDL is applied as the schema owner; runtime roles never inherit owner.
        setLocalRole(connection, owner);
        try {
            execute(connection, "REVOKE CREATE ON SCHEMA " + quoteIdent(schema) + " FROM " + quoteIdent(app));
            execute(connection, "GRANT USAGE ON SCHEMA " + quoteIdent(schema) + " TO "
                    + quoteIdent(app) + ", " + quoteIdent(backup));
            execute(connection, "GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA "
                    + quoteIdent(schema) + " TO " + quoteIdent(app));
            execute(connection, "GRANT USAGE, SELECT ON ALL SEQUENCES IN SCHEMA "
                    + quoteIdent(schema) + " TO " + quoteIdent(app));
            execute(connection, "GRANT SELECT ON ALL TABLES IN SCHEMA "
                    + quoteIdent(schema) + " TO " + quoteIdent(backup));
            execute(connection, "GRANT SELECT ON ALL SEQUENCES IN SCHEMA "
                    + quoteIdent(schema) + " TO " + quoteIdent(backup));
            execute(connection, "ALTER DEFAULT PRIVILEGES FOR ROLE " + quoteIdent(owner)
                    + " IN SCHEMA " + quoteIdent(schema)
                    + " GRANT SELECT, INSERT, UPDATE, DELETE ON TABLES TO " + quoteIdent(app));
            execute(connection, "ALTER DEFAULT PRIVILEGES FOR ROLE " + quoteIdent(owner)
                    + " IN SCHEMA " + quoteIdent(schema)
                    + " GRANT USAGE, SELECT ON SEQUENCES TO " + quoteIdent(app));
            execute(connection, "ALTER DEFAULT PRIVILEGES FOR ROLE " + quoteIdent(owner)
                    + " IN SCHEMA " + quoteIdent(schema)
                    + " GRANT SELECT ON TABLES TO " + quoteIdent(backup));
            execute(connection, "ALTER DEFAULT PRIVILEGES FOR ROLE " + quoteIdent(owner)
                    + " IN SCHEMA " + quoteIdent(schema)
                    + " GRANT SELECT ON SEQUENCES TO " + quoteIdent(backup));
        } finally {
            resetRole(connection);
        }

        execute(connection, "REVOKE ALL ON SCHEMA public FROM " + quoteIdent(app)
                + ", " + quoteIdent(backup));

        if (options.tenantId() != null || schema.startsWith(schemaPrefix)) {
            ensureTenantReader(connection, schema);
        }
    }

    /**
     * BUG-329: the published {@code document-template} migration
     * {@code V1.0.1__system_seeded_templates.sql} resolves the owning tenant by
     * matching {@code public.tenants.id} with the first eight hex characters of
     * the schema name. Plugin DDL runs under
     * {@code SET LOCAL ROLE <schema>_owner}, so that role needs the smallest
     * possible read privilege: column-level {@code SELECT (id)} only, never a
     * table-level {@code SELECT} and never another table. Core migration
     * {@code V11.0.5} grants the same column to existing owners and delegates
     * the grant to {@code openerp_provisioner}; this method covers owners
     * created or repaired afterwards. Idempotent.
     */
    private void grantTenantLookup(Connection connection, String owner) throws SQLException {
        if (!relationExists(connection, "public.tenants")) {
            // Legacy/spike databases without the Core tenants table cannot run
            // tenant-resolving plugin migrations; fail later with the
            // migration's own error instead of granting nothing silently.
            LOG.warnf("Skipping tenant lookup grant; public.tenants is missing (owner %s)", owner);
            return;
        }
        execute(connection, "GRANT SELECT (id) ON TABLE public.tenants TO " + quoteIdent(owner));
    }

    private void ensureTenantReader(Connection connection, String schema) throws SQLException {
        String suffix = schema.substring(schemaPrefix.length());
        int separator = suffix.indexOf('_');
        if (separator > 0) {
            suffix = suffix.substring(0, separator);
        }
        if (suffix.isBlank()) {
            return;
        }
        String reader = schemaPrefix + suffix + "_reader";
        ensureRole(connection, reader, false, "Tenant core-read role");
        if (!relationExists(connection, "core_read.user_scope_v")) {
            // Sprint 21 Package A migration creates core_read; direct mode stays
            // unavailable until the views and grants exist.
            return;
        }
        execute(connection, "GRANT USAGE ON SCHEMA core_read TO " + quoteIdent(reader));
        execute(connection, "GRANT SELECT ON core_read.user_scope_v, core_read.user_manager_edge_v,"
                + " core_read.department_closure_v TO " + quoteIdent(reader));
        execute(connection, "GRANT EXECUTE ON FUNCTION public.op_plugin_tenant() TO "
                + quoteIdent(reader));
    }

    /**
     * Moves legacy objects owned by {@code openerp_migrator}/old owners to the
     * dedicated schema owner. Contract views ({@code api_*_v}) stay owned by
     * {@code openerp_meta} and are excluded on purpose (DES-DB 5.2/5.6).
     */
    private void transferLegacyOwnership(Connection connection, String schema, String owner)
            throws SQLException {
        List<String> statements = new ArrayList<>();
        String relationSql = """
                SELECT c.relkind, c.relname
                  FROM pg_class c
                  JOIN pg_namespace n ON n.oid = c.relnamespace
                 WHERE n.nspname = ?
                   AND c.relkind IN ('r','p','S','v','m','f')
                   AND c.relowner <> (SELECT oid FROM pg_roles WHERE rolname = ?)
                   AND NOT (c.relkind = 'v' AND c.relname LIKE 'api\\_%\\_v')
                """;
        try (PreparedStatement statement = connection.prepareStatement(relationSql)) {
            statement.setString(1, schema);
            statement.setString(2, owner);
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    String kind = rows.getString(1);
                    String name = rows.getString(2);
                    String target = quoteIdent(schema) + "." + quoteIdent(name);
                    statements.add(switch (kind) {
                        case "S" -> "ALTER SEQUENCE " + target + " OWNER TO " + quoteIdent(owner);
                        case "v" -> "ALTER VIEW " + target + " OWNER TO " + quoteIdent(owner);
                        case "m" -> "ALTER MATERIALIZED VIEW " + target + " OWNER TO " + quoteIdent(owner);
                        case "f" -> "ALTER FOREIGN TABLE " + target + " OWNER TO " + quoteIdent(owner);
                        default -> "ALTER TABLE " + target + " OWNER TO " + quoteIdent(owner);
                    });
                }
            }
        }
        String functionSql = """
                SELECT p.proname, pg_get_function_identity_arguments(p.oid)
                  FROM pg_proc p
                  JOIN pg_namespace n ON n.oid = p.pronamespace
                 WHERE n.nspname = ?
                   AND p.proowner <> (SELECT oid FROM pg_roles WHERE rolname = ?)
                """;
        try (PreparedStatement statement = connection.prepareStatement(functionSql)) {
            statement.setString(1, schema);
            statement.setString(2, owner);
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    statements.add("ALTER FUNCTION " + quoteIdent(schema) + "." + quoteIdent(rows.getString(1))
                            + "(" + rows.getString(2) + ") OWNER TO " + quoteIdent(owner));
                }
            }
        }
        String typeSql = """
                SELECT t.typname
                  FROM pg_type t
                  JOIN pg_namespace n ON n.oid = t.typnamespace
                 WHERE n.nspname = ?
                   AND t.typrelid = 0
                   AND t.typelem = 0
                   AND t.typtype IN ('e','d','c')
                   AND t.typowner <> (SELECT oid FROM pg_roles WHERE rolname = ?)
                """;
        try (PreparedStatement statement = connection.prepareStatement(typeSql)) {
            statement.setString(1, schema);
            statement.setString(2, owner);
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    statements.add("ALTER TYPE " + quoteIdent(schema) + "." + quoteIdent(rows.getString(1))
                            + " OWNER TO " + quoteIdent(owner));
                }
            }
        }
        for (String sql : statements) {
            execute(connection, sql);
        }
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
        try (Connection connection = openAdminConnection();
             Statement statement = connection.createStatement()) {
            statement.execute("ALTER ROLE " + quoteIdent(role) + " NOLOGIN");
            statement.execute("GRANT " + quoteIdent(role) + " TO "
                    + quoteIdent(currentUser(connection)));
        } catch (SQLException e) {
            LOG.warnf("Plugin role backfill failed for schema %s: %s", schema, e.getMessage());
        }
    }

    /**
     * Opens a connection authenticated as the dedicated migration/provisioning
     * identity ({@code openerp_provisioner}). Ops supplies
     * {@code openerp.plugin.db.provisioner.username/password} from the secret
     * store; when absent the legacy provisioning identity is used (local /
     * test / first-run) and the preflight still enforces role attributes.
     */
    public Connection openProvisionerConnection() throws SQLException {
        if (provisionerUsername.filter(value -> !value.isBlank()).isPresent()) {
            return DriverManager.getConnection(jdbcUrl,
                    provisionerUsername.get(), provisionerPassword.orElse(""));
        }
        return openAdminConnection();
    }

    /**
     * Opens a connection authenticated as the DBA/provisioning identity used
     * for schema and role provisioning (existing {@code
     * openerp.plugin.provisioning.*} configuration).
     */
    public Connection openAdminConnection() throws SQLException {
        return DriverManager.getConnection(jdbcUrl, resolveProvisioningUser(), resolveProvisioningPassword());
    }

    /**
     * Fail-closed preflight for the provisioner identity (M-05/S-15/S-17):
     * role exists and can login, is a member of {@code openerp_migrator} with
     * SET TRUE, and carries the required SUSET application-name/audit settings
     * ({@code log_statement=ddl}, {@code log_parameter_max_length=0},
     * {@code search_path=pg_catalog}). A database superuser is accepted as the
     * explicit DBA bootstrap identity used by tests/on-prem first-run and only
     * ensures the stable NOLOGIN migrator role exists.
     */
    /**
     * Fail-closed capability check for the schema/role provisioning identity.
     * This is the DBA identity from {@code openerp.plugin.provisioning.*};
     * migrations use {@link #assertProvisionerReady(Connection)} instead.
     */
    private void assertAdminReady(Connection connection) throws SQLException {
        String sessionUser = currentUser(connection);
        RoleInfo sessionRole = role(connection, sessionUser);
        if (sessionRole == null) {
            throw provisionerNotReady("provisioning session role is missing");
        }
        if (!sessionRole.superuser() && !sessionRole.createRole()) {
            throw provisionerNotReady("provisioning identity cannot create schema roles; use a DBA identity");
        }
        ensureRole(connection, migratorRole, false, "Plugin migration role");
        RoleInfo migrator = role(connection, migratorRole);
        if (migrator != null && migrator.canLogin()) {
            execute(connection, "ALTER ROLE " + quoteIdent(migratorRole) + " NOLOGIN");
        }
    }

    public void assertProvisionerReady(Connection connection) throws SQLException {
        String sessionUser = currentUser(connection);
        RoleInfo sessionRole = role(connection, sessionUser);
        if (sessionRole == null) {
            throw provisionerNotReady("session role is missing");
        }
        if (sessionRole.superuser()) {
            ensureRole(connection, migratorRole, false, "Plugin migration role");
            RoleInfo migrator = role(connection, migratorRole);
            if (migrator == null) {
                throw provisionerNotReady("openerp_migrator role is missing");
            }
            if (migrator.canLogin()) {
                execute(connection, "ALTER ROLE " + quoteIdent(migratorRole) + " NOLOGIN");
            }
            return;
        }
        if (!sessionUser.equals(provisionerRole)) {
            throw provisionerNotReady("session_user " + sessionUser + " is not " + provisionerRole);
        }
        if (!sessionRole.canLogin() || sessionRole.bypassRls() || sessionRole.createDb()
                || sessionRole.createRole()) {
            throw provisionerNotReady("provisioner role attributes are invalid");
        }
        RoleInfo migrator = role(connection, migratorRole);
        if (migrator == null) {
            throw provisionerNotReady("openerp_migrator role is missing");
        }
        if (migrator.canLogin()) {
            throw provisionerNotReady("openerp_migrator must be NOLOGIN");
        }
        if (!hasRole(connection, provisionerRole, migratorRole, "SET")) {
            throw provisionerNotReady("provisioner lacks SET membership on openerp_migrator");
        }
        if (!hasSetting(connection, provisionerRole, "log_statement", "ddl")) {
            throw provisionerNotReady("provisioner log_statement must be ddl");
        }
        if (!hasSetting(connection, provisionerRole, "log_parameter_max_length", "0")) {
            throw provisionerNotReady("provisioner log_parameter_max_length must be 0");
        }
        if (!hasSetting(connection, provisionerRole, "search_path", "pg_catalog")) {
            throw provisionerNotReady("provisioner search_path must be pg_catalog");
        }
    }

    public String provisioningUser() {
        return provisioningUsername.or(() -> datasourceUsername)
                .filter(value -> !value.isBlank())
                .orElse("openerp_provisioner");
    }

    private String resolveProvisioningUser() {
        return provisioningUser();
    }

    private String resolveProvisioningPassword() {
        return provisioningPassword.or(() -> datasourcePassword).orElse("");
    }

    private void ensureRole(Connection connection, String role, boolean canLogin, String purpose)
            throws SQLException {
        if (!SAFE_IDENTIFIER.matcher(role).matches()) {
            throw new ApiException(500, PluginErrorCode.PLUGIN_TENANT_DATASOURCE_FAILED,
                    "Invalid database role name");
        }
        if (roleExists(connection, role)) {
            return;
        }
        if (!canCreateRoles(connection)) {
            throw provisionerNotReady("cannot create " + purpose + " " + role);
        }
        execute(connection, "CREATE ROLE " + quoteIdent(role)
                + (canLogin ? " LOGIN" : " NOLOGIN")
                + " NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE");
    }

    private boolean canCreateRoles(Connection connection) throws SQLException {
        RoleInfo info = role(connection, currentUser(connection));
        return info != null && (info.superuser() || info.createRole());
    }

    private void alterRoleLogin(Connection connection, String role, boolean login) throws SQLException {
        execute(connection, "ALTER ROLE " + quoteIdent(role) + (login ? " LOGIN" : " NOLOGIN"));
    }

    private boolean schemaExists(Connection connection, String schema) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT 1 FROM pg_namespace WHERE nspname = ?")) {
            statement.setString(1, schema);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next();
            }
        }
    }

    private boolean relationExists(Connection connection, String qualifiedName) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("SELECT to_regclass(?)")) {
            statement.setString(1, qualifiedName);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next() && rows.getObject(1) != null;
            }
        }
    }

    private boolean roleExists(Connection connection, String role) throws SQLException {
        return role(connection, role) != null;
    }

    private RoleInfo role(Connection connection, String role) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT rolcanlogin, rolsuper, rolbypassrls, rolcreatedb, rolcreaterole"
                        + " FROM pg_roles WHERE rolname = ?")) {
            statement.setString(1, role);
            try (ResultSet rows = statement.executeQuery()) {
                if (!rows.next()) {
                    return null;
                }
                return new RoleInfo(rows.getBoolean(1), rows.getBoolean(2), rows.getBoolean(3),
                        rows.getBoolean(4), rows.getBoolean(5));
            }
        }
    }

    private boolean hasRole(Connection connection, String member, String role, String mode)
            throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT pg_has_role(CAST(? AS name), CAST(? AS name), CAST(? AS text))")) {
            statement.setString(1, member);
            statement.setString(2, role);
            statement.setString(3, mode);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next() && rows.getBoolean(1);
            }
        }
    }

    private boolean hasSetting(Connection connection, String role, String key, String expected)
            throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("""
                SELECT coalesce(array_to_string(s.setconfig, E'\\n'), '')
                  FROM pg_db_role_setting s
                  JOIN pg_roles r ON r.oid = s.setrole
                  LEFT JOIN pg_database d ON d.oid = s.setdatabase
                 WHERE r.rolname = ?
                   AND (s.setdatabase = 0 OR d.datname = current_database())
                """)) {
            statement.setString(1, role);
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    String settings = rows.getString(1);
                    if (settings == null) {
                        continue;
                    }
                    for (String entry : settings.split("\\n")) {
                        int separator = entry.indexOf('=');
                        if (separator <= 0) {
                            continue;
                        }
                        String actualKey = entry.substring(0, separator).trim();
                        String actualValue = entry.substring(separator + 1).trim();
                        if (actualKey.equalsIgnoreCase(key) && actualValue.equalsIgnoreCase(expected)) {
                            return true;
                        }
                    }
                }
            }
        }
        return false;
    }

    private String currentUser(Connection connection) throws SQLException {
        try (Statement statement = connection.createStatement();
             ResultSet rows = statement.executeQuery("SELECT current_user")) {
            rows.next();
            return rows.getString(1);
        }
    }

    private void setLocalRole(Connection connection, String role) throws SQLException {
        execute(connection, "SET LOCAL ROLE " + quoteIdent(role));
    }

    private void resetRole(Connection connection) throws SQLException {
        execute(connection, "RESET ROLE");
    }

    private void execute(Connection connection, String sql) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.execute(sql);
        }
    }

    private void rollbackQuietly(Connection connection) {
        try {
            connection.rollback();
        } catch (SQLException ignored) {
            // best effort
        }
    }

    private ApiException provisionerNotReady(String reason) {
        return new ApiException(503, CODE_PROVISIONER_NOT_READY,
                "Plugin provisioning identity is not ready: " + reason);
    }
    private String quoteIdent(String value) {
        return '"' + value.replace("\"", "\"\"") + '"';
    }

    private String quoteLiteral(String value) {
        return "'" + value.replace("'", "''") + "'";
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

    private record TenantProvisioningOptions(UUID tenantId, String pluginKey, String password) {
        static TenantProvisioningOptions forTenant(UUID tenantId, String pluginKey, String password) {
            return new TenantProvisioningOptions(tenantId, pluginKey, password);
        }

        static TenantProvisioningOptions repairOnly() {
            return new TenantProvisioningOptions(null, null, null);
        }
    }
}
