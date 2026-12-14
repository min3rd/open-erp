package com.vn9melody.openerp.modules.plugin.db.backup;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vn9melody.openerp.core.api.ApiException;
import com.vn9melody.openerp.core.enums.TenantPluginStatus;
import com.vn9melody.openerp.modules.plugin.api.PluginErrorCode;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbBackupCompression;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbBackupFormat;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbBackupScope;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbHealthStatus;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbStorageProvider;
import com.vn9melody.openerp.modules.plugin.db.dto.PluginDbEndpoint;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Pattern;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

/**
 * Shared low-level support for the Sprint 21 backup/restore/health/proof
 * control plane (DES-DB-S21-001 0.8 sections 3.8-3.12, 5.6 and 11).
 *
 * <p>Every method that reads or mutates control metadata runs on the
 * authenticated tenant context ({@code app.current_tenant_id}) and never
 * accepts a client supplied tenant. Generated roles are always machine-named
 * ({@code pbk_*}, {@code prs_*}) and every identifier is validated before it
 * is interpolated into DDL.</p>
 */
@ApplicationScoped
public class PluginDbControlSupport {

    private static final Logger LOG = Logger.getLogger(PluginDbControlSupport.class);

    private static final Pattern SAFE_IDENTIFIER = Pattern.compile("[A-Za-z_][A-Za-z0-9_]*");
    private static final Pattern SHA256 = Pattern.compile("^[0-9a-f]{64}$");

    private final SecureRandom random = new SecureRandom();

    @Inject
    ObjectMapper objectMapper;

    @ConfigProperty(name = "quarkus.datasource.jdbc.url")
    String jdbcUrl;

    @ConfigProperty(name = "quarkus.datasource.username")
    Optional<String> datasourceUsername;

    @ConfigProperty(name = "quarkus.datasource.password")
    Optional<String> datasourcePassword;

    @ConfigProperty(name = "openerp.plugin.provisioning.username")
    Optional<String> provisioningUsername;

    @ConfigProperty(name = "openerp.plugin.provisioning.password")
    Optional<String> provisioningPassword;

    @ConfigProperty(name = "openerp.plugin.db.control.role", defaultValue = "openerp_control")
    String controlRole;

    @ConfigProperty(name = "openerp.plugin.db.migrator.role", defaultValue = "openerp_migrator")
    String migratorRole;

    @ConfigProperty(name = "openerp.plugin.db.verifier.role", defaultValue = "openerp_verifier")
    String verifierRole;

    @ConfigProperty(name = "openerp.plugin.datasource.schema-prefix", defaultValue = "tenant_")
    String schemaPrefix;

    @ConfigProperty(name = "openerp.plugin.db.endpoint.host")
    Optional<String> endpointHost;

    @ConfigProperty(name = "openerp.plugin.db.endpoint.port", defaultValue = "0")
    int endpointPort;

    @ConfigProperty(name = "openerp.plugin.db.endpoint.database")
    Optional<String> endpointDatabase;

    @ConfigProperty(name = "openerp.plugin.db.endpoint.sslmode", defaultValue = "verify-full")
    String sslMode;

    @ConfigProperty(name = "openerp.plugin.db.backup.root", defaultValue = "")
    String configuredBackupRoot;

    @ConfigProperty(name = "openerp.plugin.db.backup.s3.bucket", defaultValue = "openerp-plugin-backups")
    String configuredS3Bucket;

    @ConfigProperty(name = "openerp.plugin.db.health.report-interval-seconds", defaultValue = "60")
    long healthReportIntervalSeconds;

    @ConfigProperty(name = "openerp.plugin.db.health.stale-multiplier", defaultValue = "3")
    long healthStaleMultiplier;

    @ConfigProperty(name = "openerp.plugin.db.restore.drill.database", defaultValue = "")
    String configuredDrillDatabase;

    @ConfigProperty(name = "openerp.plugin.db.restore.drill.cleanup-after-complete",
            defaultValue = "false")
    boolean drillCleanupAfterComplete;

    /** In-scope backup/restore policy resolved for one (tenant, plugin). */
    public record Policy(boolean backupEnabled, PluginDbStorageProvider backupProvider,
                         String backupRoot, String backupKeyId, int retentionDays,
                         int proofMaxAgeHours, int drillIntervalDays, int drillMaxAgeDays,
                         int deadlineMinutes, int restoreWindowDays,
                         boolean immutableRetention) {}

    /** Binding state used by the two-phase DBA settings gate. */
    public record Binding(String roleName, UUID tenantId, String pluginKey, String schemaName,
                          String status, String settingsStatus, Instant createdAt,
                          Instant validUntil) {}

    /** Minimal endpoint defaults used by the one-time run descriptors. */
    public record EndpointDefaults(String host, int port, String database) {}

    // ------------------------------------------------------------------
    // Connections and tenant context
    // ------------------------------------------------------------------

    /** Application connection used for control metadata (RLS enforced). */
    public Connection openAppConnection() throws SQLException {
        String user = datasourceUsername.orElse("");
        if (user.isBlank()) {
            throw new ApiException(503, PluginErrorCode.PLUGIN_DB_CONNECTION_UNAVAILABLE,
                    "Plugin database identity is not configured");
        }
        return DriverManager.getConnection(jdbcUrl, user, datasourcePassword.orElse(""));
    }

    /** DBA/provisioning connection used for catalog and role cleanup. */
    public Connection openAdminConnection() throws SQLException {
        String user = provisioningUsername.filter(value -> !value.isBlank())
                .orElseGet(() -> datasourceUsername.orElse(""));
        if (user.isBlank()) {
            throw new ApiException(503, PluginErrorCode.PLUGIN_DB_PROVISIONER_NOT_READY,
                    "Plugin database provisioning identity is not configured");
        }
        String password = provisioningUsername.filter(value -> !value.isBlank()).isPresent()
                ? provisioningPassword.orElse("") : datasourcePassword.orElse("");
        return DriverManager.getConnection(jdbcUrl, user, password);
    }

    /** Opens a connection to another database on the same server (drill target). */
    public Connection openTargetConnection(String database) throws SQLException {
        try (Connection probe = openAdminConnection()) {
            if (database == null || database.equals(currentDatabase(probe))) {
                return openAdminConnection();
            }
        }
        return DriverManager.getConnection(jdbcUrlFor(database),
                provisioningUser(), provisioningPasswordValue());
    }

    public String jdbcUrlFor(String database) {
        String prefix = "jdbc:postgresql://";
        if (jdbcUrl == null || !jdbcUrl.startsWith(prefix)) {
            throw new ApiException(500, PluginErrorCode.PLUGIN_DB_INTERNAL_ERROR,
                    "Plugin database URL is not a PostgreSQL JDBC URL");
        }
        String rest = jdbcUrl.substring(prefix.length());
        int slash = rest.indexOf('/');
        if (slash < 0) {
            throw new ApiException(500, PluginErrorCode.PLUGIN_DB_INTERNAL_ERROR,
                    "Plugin database URL has no database name");
        }
        String authority = rest.substring(0, slash);
        String query = "";
        int question = rest.indexOf('?', slash);
        if (question > 0) {
            query = rest.substring(question);
        }
        return prefix + authority + "/" + database + query;
    }

    private String provisioningUser() {
        return provisioningUsername.filter(value -> !value.isBlank())
                .orElseGet(() -> datasourceUsername.orElse(""));
    }

    private String provisioningPasswordValue() {
        return provisioningUsername.filter(value -> !value.isBlank()).isPresent()
                ? provisioningPassword.orElse("") : datasourcePassword.orElse("");
    }

    public void applyTenant(Connection connection, UUID tenantId) {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT set_config('app.current_tenant_id', ?, true)")) {
            statement.setString(1, tenantId.toString());
            statement.execute();
        } catch (SQLException e) {
            throw mapSql(e);
        }
    }

    public String currentDatabase(Connection connection) {
        try (Statement statement = connection.createStatement();
             ResultSet rows = statement.executeQuery("SELECT current_database()")) {
            rows.next();
            return rows.getString(1);
        } catch (SQLException e) {
            throw mapSql(e);
        }
    }

    public String currentUser(Connection connection) {
        try (Statement statement = connection.createStatement();
             ResultSet rows = statement.executeQuery("SELECT session_user")) {
            rows.next();
            return rows.getString(1);
        } catch (SQLException e) {
            throw mapSql(e);
        }
    }

    // ------------------------------------------------------------------
    // Names
    // ------------------------------------------------------------------

    public String schemaName(UUID tenantId, String pluginKey) {
        String suffix = tenantId.toString().replace("-", "").substring(0, 8);
        String sanitized = pluginKey.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "_");
        if (sanitized.length() > 40) {
            sanitized = sanitized.substring(0, 40);
        }
        return schemaPrefix + suffix + "_" + sanitized;
    }

    public String readerRole(UUID tenantId) {
        return schemaPrefix + tenantId.toString().replace("-", "").substring(0, 8) + "_reader";
    }

    public String backupRoleName(UUID tenantId, String pluginKey, UUID runId) {
        return "pbk_" + tenantSuffix(tenantId) + "_" + pluginHash(pluginKey) + "_"
                + runSuffix(runId);
    }

    public String restoreRoleName(UUID tenantId, String pluginKey, UUID runId) {
        return "prs_" + tenantSuffix(tenantId) + "_" + pluginHash(pluginKey) + "_"
                + runSuffix(runId);
    }

    public String runSuffix(UUID runId) {
        return runId.toString().replace("-", "").substring(0, 8);
    }

    private String tenantSuffix(UUID tenantId) {
        return tenantId.toString().replace("-", "").substring(0, 8);
    }

    public String pluginHash(String pluginKey) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(
                    digest.digest(pluginKey.toLowerCase(Locale.ROOT)
                            .getBytes(StandardCharsets.UTF_8))).substring(0, 8);
        } catch (Exception e) {
            throw new IllegalStateException("Cannot hash the plugin key", e);
        }
    }

    public String controlRoleName() {
        return controlRole;
    }

    public String migratorRoleName() {
        return migratorRole;
    }

    public String verifierRoleName() {
        return verifierRole;
    }

    public String applicationName(String kind, UUID tenantId, String pluginKey, String run) {
        return "openerp-" + kind + ":" + tenantSuffix(tenantId) + ":" + pluginKey + ":" + run;
    }

    public String quoteIdent(String value) {
        if (value == null || !SAFE_IDENTIFIER.matcher(value).matches()) {
            throw new ApiException(500, PluginErrorCode.PLUGIN_DB_INTERNAL_ERROR,
                    "Generated database identifier is invalid");
        }
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }

    public String quoteLiteral(String value) {
        return "'" + value.replace("'", "''") + "'";
    }

    public String truncate(String value, int max) {
        return value.length() > max ? value.substring(0, max) : value;
    }

    public String actor(String actor) {
        return actor == null || actor.isBlank() ? "openerp_app" : truncate(actor, 128);
    }

    public String safeCode(String code, String fallback) {
        if (code == null || code.isBlank()) {
            return fallback;
        }
        String normalized = code.trim().toUpperCase(Locale.ROOT);
        return normalized.matches("[A-Z][A-Z0-9_]{0,79}") ? normalized : fallback;
    }

    public boolean isSha256(String value) {
        return value != null && SHA256.matcher(value).matches();
    }

    public String randomPassword() {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    public byte[] randomBytes(int size) {
        byte[] bytes = new byte[size];
        random.nextBytes(bytes);
        return bytes;
    }

    public String sha256Hex(byte[] value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value));
        } catch (Exception e) {
            throw new IllegalStateException("Cannot compute SHA-256", e);
        }
    }

    public String encodeSegment(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8).replace("+", "%20");
    }

    // ------------------------------------------------------------------
    // Policy and plugin state
    // ------------------------------------------------------------------

    public Policy policy(Connection connection, UUID tenantId, String pluginKey) {
        try (PreparedStatement statement = connection.prepareStatement("""
                SELECT backup_enabled, backup_provider, backup_root, backup_key_id,
                       backup_retention_days, backup_proof_max_age_hours,
                       restore_drill_interval_days, restore_drill_max_age_days,
                       backup_deadline_minutes, restore_window_days,
                       backup_immutable_retention
                  FROM core_meta.plugin_db_policy
                 WHERE (tenant_id = ? AND plugin_key = ?)
                    OR (tenant_id = ? AND plugin_key IS NULL)
                    OR (tenant_id IS NULL AND plugin_key = ?)
                    OR (tenant_id IS NULL AND plugin_key IS NULL)
                 ORDER BY (tenant_id IS NOT NULL) DESC, (plugin_key IS NOT NULL) DESC
                 LIMIT 1
                """)) {
            statement.setObject(1, tenantId);
            statement.setString(2, pluginKey);
            statement.setObject(3, tenantId);
            statement.setString(4, pluginKey);
            try (ResultSet rows = statement.executeQuery()) {
                if (!rows.next()) {
                    return defaults();
                }
                return new Policy(rows.getBoolean(1),
                        PluginDbStorageProvider.valueOf(rows.getString(2)),
                        rows.getString(3), rows.getString(4), rows.getInt(5), rows.getInt(6),
                        rows.getInt(7), rows.getInt(8), rows.getInt(9), rows.getInt(10),
                        rows.getBoolean(11));
            }
        } catch (SQLException e) {
            throw mapSql(e);
        }
    }

    private Policy defaults() {
        return new Policy(true, PluginDbStorageProvider.FILESYSTEM, null, null, 30, 24, 90,
                180, 60, 7, true);
    }

    public void assertPluginActive(Connection connection, UUID tenantId, String pluginKey) {
        try (PreparedStatement statement = connection.prepareStatement("""
                SELECT status FROM public.tenant_plugins
                 WHERE tenant_id = ? AND plugin_key = ?
                """)) {
            statement.setObject(1, tenantId);
            statement.setString(2, pluginKey);
            try (ResultSet rows = statement.executeQuery()) {
                if (!rows.next()) {
                    throw new ApiException(403, PluginErrorCode.PLUGIN_DB_PLUGIN_NOT_ACTIVE,
                            "Plugin is not active for this tenant",
                            Map.of("plugin_key", pluginKey, "status", "MISSING"));
                }
                String status = rows.getString(1);
                if (!"ACTIVE".equals(status)) {
                    throw new ApiException(403, PluginErrorCode.PLUGIN_DB_PLUGIN_NOT_ACTIVE,
                            "Plugin is not active for this tenant",
                            Map.of("plugin_key", pluginKey, "status", status == null ? "" : status));
                }
            }
        } catch (SQLException e) {
            throw mapSql(e);
        }
    }

    public TenantPluginStatus pluginStatus(Connection connection, UUID tenantId, String pluginKey) {
        try (PreparedStatement statement = connection.prepareStatement("""
                SELECT status FROM public.tenant_plugins
                 WHERE tenant_id = ? AND plugin_key = ?
                """)) {
            statement.setObject(1, tenantId);
            statement.setString(2, pluginKey);
            try (ResultSet rows = statement.executeQuery()) {
                if (!rows.next()) {
                    return TenantPluginStatus.NOT_INSTALLED;
                }
                return TenantPluginStatus.fromString(rows.getString(1));
            }
        } catch (SQLException e) {
            throw mapSql(e);
        }
    }

    // ------------------------------------------------------------------
    // Roles and bindings
    // ------------------------------------------------------------------

    public boolean roleExists(Connection connection, String role) {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT 1 FROM pg_roles WHERE rolname = ?")) {
            statement.setString(1, role);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next();
            }
        } catch (SQLException e) {
            throw mapSql(e);
        }
    }

    public Boolean roleCanLogin(Connection connection, String role) {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT rolcanlogin FROM pg_roles WHERE rolname = ?")) {
            statement.setString(1, role);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next() ? rows.getBoolean(1) : null;
            }
        } catch (SQLException e) {
            throw mapSql(e);
        }
    }

    public boolean hasRole(Connection connection, String member, String role, String mode) {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT pg_has_role(CAST(? AS name), CAST(? AS name), CAST(? AS text))")) {
            statement.setString(1, member);
            statement.setString(2, role);
            statement.setString(3, mode);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next() && rows.getBoolean(1);
            }
        } catch (SQLException e) {
            throw mapSql(e);
        }
    }

    public boolean hasDatabasePrivilege(Connection connection, String role, String database,
                                        String privilege) {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT has_database_privilege(CAST(? AS name), CAST(? AS name), CAST(? AS text))")) {
            statement.setString(1, role);
            statement.setString(2, database);
            statement.setString(3, privilege);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next() && rows.getBoolean(1);
            }
        } catch (SQLException e) {
            throw mapSql(e);
        }
    }

    public boolean hasSetting(Connection connection, String role, String key, String expected) {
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
                        if (entry.substring(0, separator).trim().equalsIgnoreCase(key)
                                && entry.substring(separator + 1).trim()
                                .equalsIgnoreCase(expected)) {
                            return true;
                        }
                    }
                }
            }
            return false;
        } catch (SQLException e) {
            throw mapSql(e);
        }
    }

    public Binding binding(Connection connection, String role) {
        try (PreparedStatement statement = connection.prepareStatement("""
                SELECT role_name, tenant_id, plugin_key, schema_name, status, settings_status,
                       created_at, valid_until
                  FROM core_meta.plugin_db_role_binding
                 WHERE role_name = ?
                """)) {
            statement.setString(1, role);
            try (ResultSet rows = statement.executeQuery()) {
                if (!rows.next()) {
                    return null;
                }
                return new Binding(rows.getString(1), (UUID) rows.getObject(2),
                        rows.getString(3), rows.getString(4), rows.getString(5),
                        rows.getString(6), instant(rows.getTimestamp(7)),
                        instant(rows.getTimestamp(8)));
            }
        } catch (SQLException e) {
            throw mapSql(e);
        }
    }

    public void insertPendingBinding(Connection connection, String role, UUID tenantId,
                                     String pluginKey, String schema, Instant validUntil) {
        try (PreparedStatement statement = connection.prepareStatement("""
                INSERT INTO core_meta.plugin_db_role_binding
                    (role_name, tenant_id, plugin_key, schema_name, credential_id, status,
                     settings_status, valid_until)
                VALUES (?, ?, ?, ?, NULL, 'PENDING', 'PENDING_DBA', ?)
                ON CONFLICT (role_name) DO UPDATE
                   SET status = 'PENDING', settings_status = 'PENDING_DBA',
                       valid_until = EXCLUDED.valid_until
                """)) {
            statement.setString(1, role);
            statement.setObject(2, tenantId);
            statement.setString(3, pluginKey);
            statement.setString(4, schema);
            statement.setTimestamp(5, Timestamp.from(validUntil));
            statement.executeUpdate();
        } catch (SQLException e) {
            throw mapSql(e);
        }
    }

    public void markBindingActive(Connection connection, String role, Instant validUntil) {
        try (PreparedStatement statement = connection.prepareStatement("""
                UPDATE core_meta.plugin_db_role_binding
                   SET status = 'ACTIVE', settings_status = 'APPLIED',
                       settings_applied_at = COALESCE(settings_applied_at, now()),
                       valid_until = ?
                 WHERE role_name = ?
                """)) {
            statement.setTimestamp(1, Timestamp.from(validUntil));
            statement.setString(2, role);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw mapSql(e);
        }
    }

    public void markBindingRevoked(Connection connection, String role) {
        try (PreparedStatement statement = connection.prepareStatement("""
                UPDATE core_meta.plugin_db_role_binding
                   SET status = 'REVOKED', revoked_at = now()
                 WHERE role_name = ?
                """)) {
            statement.setString(1, role);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw mapSql(e);
        }
    }

    /** Marks a binding revoked in its own transaction (post-run cleanup). */
    public void markBindingRevokedInNewTransaction(UUID tenantId, String role) {
        if (tenantId == null) {
            return;
        }
        try (Connection connection = openAppConnection()) {
            connection.setAutoCommit(false);
            try {
                applyTenant(connection, tenantId);
                markBindingRevoked(connection, role);
                connection.commit();
            } catch (RuntimeException | SQLException e) {
                rollbackQuietly(connection);
                LOG.debugf("Binding revoke failed for %s: state=%s", role, sqlState(e));
            }
        } catch (SQLException | RuntimeException e) {
            LOG.debugf("Binding revoke connection failed for %s", role);
        }
    }

    public void createBackupRole(Connection connection, String role, String schema,
                                 String database, Instant validUntil) {
        String backupRole = schema + "_backup";
        try {
            setLocalRole(connection, controlRole);
            execute(connection, "CREATE ROLE " + quoteIdent(role)
                    + " NOLOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE"
                    + " CONNECTION LIMIT 1 VALID UNTIL " + quoteLiteral(validUntil.toString()));
            if (database != null && !database.isBlank()) {
                execute(connection, "GRANT CONNECT ON DATABASE " + quoteIdent(database)
                        + " TO " + quoteIdent(role));
            }
            execute(connection, "GRANT " + quoteIdent(backupRole) + " TO " + quoteIdent(role));
            execute(connection, "ALTER ROLE " + quoteIdent(role)
                    + " SET search_path = " + quoteIdent(schema) + ", pg_catalog");
            execute(connection, "ALTER ROLE " + quoteIdent(role) + " SET statement_timeout = '0'");
            execute(connection, "ALTER ROLE " + quoteIdent(role)
                    + " SET application_name = " + quoteLiteral(
                    "openerp-backup:" + schema));
            resetRole(connection);
        } catch (SQLException e) {
            throw mapSql(e);
        } finally {
            resetQuietly(connection);
        }
    }

    public void createRestoreRole(Connection connection, String role, String schema,
                                  String targetDatabase, Instant validUntil) {
        String ownerRole = schema + "_owner";
        try {
            setLocalRole(connection, controlRole);
            execute(connection, "CREATE ROLE " + quoteIdent(role)
                    + " NOLOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE"
                    + " CONNECTION LIMIT 1 VALID UNTIL " + quoteLiteral(validUntil.toString()));
            execute(connection, "GRANT CONNECT ON DATABASE " + quoteIdent(targetDatabase)
                    + " TO " + quoteIdent(role));
            execute(connection, "GRANT " + quoteIdent(ownerRole) + " TO " + quoteIdent(role)
                    + " WITH INHERIT FALSE, SET TRUE");
            execute(connection, "ALTER ROLE " + quoteIdent(role)
                    + " SET search_path = " + quoteIdent(schema) + ", pg_catalog");
            execute(connection, "ALTER ROLE " + quoteIdent(role) + " SET statement_timeout = '0'");
            execute(connection, "ALTER ROLE " + quoteIdent(role)
                    + " SET application_name = " + quoteLiteral("openerp-restore:" + schema));
            resetRole(connection);
        } catch (SQLException e) {
            throw mapSql(e);
        } finally {
            resetQuietly(connection);
        }
    }

    public void activateRole(Connection connection, String role, String password,
                             Instant validUntil) {
        try {
            setLocalRole(connection, controlRole);
            execute(connection, "ALTER ROLE " + quoteIdent(role)
                    + " LOGIN PASSWORD " + quoteLiteral(password)
                    + " VALID UNTIL " + quoteLiteral(validUntil.toString()));
            resetRole(connection);
        } catch (SQLException e) {
            throw mapSql(e);
        } finally {
            resetQuietly(connection);
        }
    }

    /**
     * Revokes database grants, terminates sessions and drops a generated
     * {@code pbk_*}/{@code prs_*} role. The control role path is tried first;
     * when the local control identity cannot revoke database privileges (a
     * DBA-owned database in tests/on-prem), the DBA identity performs the
     * cleanup so a leaked login role is never left behind.
     */
    public void dropDynamicRole(String role, String database) {
        if (role == null || !role.matches("^(pbk|prs)_[a-f0-9]{8}_[a-f0-9]{8}_[a-z0-9]{8}$")) {
            throw new ApiException(500, PluginErrorCode.PLUGIN_DB_INTERNAL_ERROR,
                    "Generated role name is invalid");
        }
        try {
            if (tryDropWith(openAppConnection(), role, database)) {
                return;
            }
        } catch (SQLException e) {
            if (!"42501".equals(e.getSQLState())) {
                throw mapSql(e);
            }
            LOG.debugf("Control role cleanup denied for %s; falling back to DBA identity: %s",
                    role, e.getSQLState());
        }
        try {
            if (tryDropWith(openAdminConnection(), role, database)) {
                return;
            }
        } catch (SQLException e) {
            throw new ApiException(503, PluginErrorCode.PLUGIN_DB_RESTORE_ROLE_UNAVAILABLE,
                    "Generated restore/backup role could not be dropped", Map.of(
                            "role", role, "sql_state", e.getSQLState() == null
                                    ? "unknown" : e.getSQLState()));
        }
        throw new ApiException(503, PluginErrorCode.PLUGIN_DB_RESTORE_ROLE_UNAVAILABLE,
                "Generated restore/backup role could not be dropped", Map.of("role", role));
    }

    /**
     * Revokes database grants and drops the role in autocommit mode so a
     * dependent-object failure cannot roll back the revoke; a second attempt
     * then succeeds. Returns {@code false} when the identity may not perform
     * the cleanup (SQLSTATE 42501/2BP01) so the DBA identity can retry.
     */
    private boolean tryDropWith(Connection connection, String role, String database)
            throws SQLException {
        try (connection) {
            connection.setAutoCommit(true);
            // The role and its database grant were created by openerp_control;
            // PostgreSQL only lets the grantor revoke that ACL, so the whole
            // cleanup runs under the control role.
            execute(connection, "SET ROLE " + quoteIdent(controlRole));
            try {
                execute(connection, "ALTER ROLE " + quoteIdent(role)
                        + " NOLOGIN VALID UNTIL 'now'");
                try (PreparedStatement statement = connection.prepareStatement("""
                        SELECT pg_terminate_backend(pid)
                          FROM pg_stat_activity
                         WHERE usename = ? AND pid <> pg_backend_pid()
                        """)) {
                    statement.setString(1, role);
                    statement.execute();
                }
                if (database != null && !database.isBlank()) {
                    execute(connection, "REVOKE ALL ON DATABASE " + quoteIdent(database)
                            + " FROM " + quoteIdent(role));
                }
                try {
                    execute(connection, "DROP ROLE IF EXISTS " + quoteIdent(role));
                    return true;
                } catch (SQLException e) {
                    if ("2BP01".equals(e.getSQLState())) {
                        logRoleDependencies(connection, role);
                        // The revoke committed in autocommit mode; one immediate
                        // retry now that the ACL dependency is gone.
                        execute(connection, "DROP ROLE IF EXISTS " + quoteIdent(role));
                        return true;
                    }
                    if ("42501".equals(e.getSQLState())) {
                        return false;
                    }
                    throw e;
                }
            } finally {
                execute(connection, "RESET ROLE");
            }
        }
    }

    private void logRoleDependencies(Connection connection, String role) {
        try (PreparedStatement statement = connection.prepareStatement("""
                SELECT d.classid::regclass::text, d.objid, d.deptype, d.dbid
                  FROM pg_shdepend d
                  JOIN pg_roles r ON r.oid = d.refobjid
                 WHERE r.rolname = ?
                 LIMIT 20
                """)) {
            statement.setString(1, role);
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    LOG.warnf("Role %s dependency: class=%s object=%s type=%s dbid=%s", role,
                            rows.getString(1), rows.getString(2), rows.getString(3),
                            rows.getString(4));
                }
            }
        } catch (SQLException e) {
            LOG.debugf("Cannot inspect role dependencies for %s: %s", role, e.getSQLState());
        }
    }

    public void setLocalRole(Connection connection, String role) throws SQLException {
        execute(connection, "SET LOCAL ROLE " + quoteIdent(role));
    }

    public void resetRole(Connection connection) throws SQLException {
        execute(connection, "RESET ROLE");
    }

    private void resetQuietly(Connection connection) {
        try {
            execute(connection, "RESET ROLE");
        } catch (SQLException ignored) {
            // best effort
        }
    }

    public void execute(Connection connection, String sql) throws SQLException {
        if (sql.contains("CREATE ROLE") || sql.contains("ALTER ROLE")
                || sql.contains("DROP ROLE") || sql.contains("GRANT ")) {
            LOG.debug("Executing plugin DB control statement");
        }
        try (Statement statement = connection.createStatement()) {
            statement.execute(sql);
        }
    }

    // ------------------------------------------------------------------
    // Catalog / schema checks
    // ------------------------------------------------------------------

    public boolean schemaExists(Connection connection, String schema) {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT 1 FROM pg_namespace WHERE nspname = ?")) {
            statement.setString(1, schema);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next();
            }
        } catch (SQLException e) {
            throw mapSql(e);
        }
    }

    public String schemaOwner(Connection connection, String schema) {
        try (PreparedStatement statement = connection.prepareStatement("""
                SELECT nspowner::regrole::text FROM pg_namespace WHERE nspname = ?
                """)) {
            statement.setString(1, schema);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next() ? rows.getString(1) : null;
            }
        } catch (SQLException e) {
            throw mapSql(e);
        }
    }

    public boolean databaseExists(Connection connection, String database) {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT 1 FROM pg_database WHERE datname = ?")) {
            statement.setString(1, database);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next();
            }
        } catch (SQLException e) {
            throw mapSql(e);
        }
    }

    public String databaseOwner(Connection connection, String database) {
        try (PreparedStatement statement = connection.prepareStatement("""
                SELECT pg_get_userbyid(datdba) FROM pg_database WHERE datname = ?
                """)) {
            statement.setString(1, database);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next() ? rows.getString(1) : null;
            }
        } catch (SQLException e) {
            throw mapSql(e);
        }
    }

    public boolean publicHasDatabasePrivilege(Connection connection, String database,
                                              String privilege) {
        try (PreparedStatement statement = connection.prepareStatement("""
                SELECT EXISTS (
                    SELECT 1
                      FROM pg_database d,
                           aclexplode(coalesce(d.datacl, acldefault('d', d.datdba))) acl
                     WHERE d.datname = ?
                       AND acl.grantee = 0
                       AND acl.privilege_type = ?
                )
                """)) {
            statement.setString(1, database);
            statement.setString(2, privilege.toUpperCase(Locale.ROOT));
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next() && rows.getBoolean(1);
            }
        } catch (SQLException e) {
            throw mapSql(e);
        }
    }

    public boolean schemaIsEmpty(Connection connection, String schema) {
        try (PreparedStatement statement = connection.prepareStatement("""
                SELECT count(*)
                  FROM pg_class c
                  JOIN pg_namespace n ON n.oid = c.relnamespace
                 WHERE n.nspname = ?
                   AND c.relkind IN ('r', 'p', 'S', 'i', 'm', 'f', 'v')
                """)) {
            statement.setString(1, schema);
            try (ResultSet rows = statement.executeQuery()) {
                rows.next();
                return rows.getLong(1) == 0;
            }
        } catch (SQLException e) {
            throw mapSql(e);
        }
    }

    /** Objects in the schema not owned by {@code <schema>_owner} (business). */
    public long businessObjectOwnerIssues(Connection connection, String schema) {
        try (PreparedStatement statement = connection.prepareStatement("""
                SELECT count(*)
                  FROM pg_class c
                  JOIN pg_namespace n ON n.oid = c.relnamespace
                 WHERE n.nspname = ?
                   AND c.relkind IN ('r', 'p', 'S', 'i', 'm', 'f')
                   AND c.relowner <> CAST(? AS regrole)
                """)) {
            statement.setString(1, schema);
            statement.setString(2, schema + "_owner");
            try (ResultSet rows = statement.executeQuery()) {
                rows.next();
                return rows.getLong(1);
            }
        } catch (SQLException e) {
            throw mapSql(e);
        }
    }

    /** Non-contract views owned by something other than {@code <schema>_owner}. */
    public long nonContractViewOwnerIssues(Connection connection, String schema) {
        try (PreparedStatement statement = connection.prepareStatement("""
                SELECT count(*)
                  FROM pg_class c
                  JOIN pg_namespace n ON n.oid = c.relnamespace
                 WHERE n.nspname = ?
                   AND c.relkind = 'v'
                   AND c.relname NOT LIKE 'api\\_%\\_v'
                   AND c.relowner <> CAST(? AS regrole)
                """)) {
            statement.setString(1, schema);
            statement.setString(2, schema + "_owner");
            try (ResultSet rows = statement.executeQuery()) {
                rows.next();
                return rows.getLong(1);
            }
        } catch (SQLException e) {
            throw mapSql(e);
        }
    }

    public long functionOwnerIssues(Connection connection, String schema) {
        try (PreparedStatement statement = connection.prepareStatement("""
                SELECT count(*)
                  FROM pg_proc p
                  JOIN pg_namespace n ON n.oid = p.pronamespace
                 WHERE n.nspname = ? AND p.proowner <> CAST(? AS regrole)
                """)) {
            statement.setString(1, schema);
            statement.setString(2, schema + "_owner");
            try (ResultSet rows = statement.executeQuery()) {
                rows.next();
                return rows.getLong(1);
            }
        } catch (SQLException e) {
            throw mapSql(e);
        }
    }

    public long typeOwnerIssues(Connection connection, String schema) {
        try (PreparedStatement statement = connection.prepareStatement("""
                SELECT count(*)
                  FROM pg_type t
                  JOIN pg_namespace n ON n.oid = t.typnamespace
                 WHERE n.nspname = ?
                   AND t.typrelid = 0 AND t.typelem = 0
                   AND t.typowner <> CAST(? AS regrole)
                """)) {
            statement.setString(1, schema);
            statement.setString(2, schema + "_owner");
            try (ResultSet rows = statement.executeQuery()) {
                rows.next();
                return rows.getLong(1);
            }
        } catch (SQLException e) {
            throw mapSql(e);
        }
    }

    public long contractViewOwnerIssues(Connection connection, String schema) {
        try (PreparedStatement statement = connection.prepareStatement("""
                SELECT count(*)
                  FROM pg_class c
                  JOIN pg_namespace n ON n.oid = c.relnamespace
                 WHERE n.nspname = ?
                   AND c.relkind = 'v'
                   AND c.relname LIKE 'api\\_%\\_v'
                   AND c.relowner <> CAST('openerp_meta' AS regrole)
                """)) {
            statement.setString(1, schema);
            try (ResultSet rows = statement.executeQuery()) {
                rows.next();
                return rows.getLong(1);
            }
        } catch (SQLException e) {
            throw mapSql(e);
        }
    }

    /**
     * Portable copy of {@code core_meta.op_schema_fingerprint(text)} so the
     * same value can be computed inside a drill database that does not carry
     * the Core schema.
     */
    public String schemaFingerprint(Connection connection, String schema) {
        try (PreparedStatement statement = connection.prepareStatement("""
                SELECT encode(
                           sha256(convert_to(
                               coalesce(string_agg(
                                   c.relname || ':' || a.attname || ':' ||
                                   format_type(a.atttypid, a.atttypmod) || ':' ||
                                   a.attnotnull::text,
                                   '|' ORDER BY c.relname, a.attnum),
                               ''),
                               'UTF8')),
                           'hex')
                  FROM pg_class c
                  JOIN pg_namespace n ON n.oid = c.relnamespace
                  JOIN pg_attribute a ON a.attrelid = c.oid
                                     AND a.attnum > 0
                                     AND NOT a.attisdropped
                 WHERE n.nspname = ?
                   AND c.relkind IN ('r', 'p', 'S')
                   AND c.relname <> 'plugin_schema_history'
                """)) {
            statement.setString(1, schema);
            try (ResultSet rows = statement.executeQuery()) {
                rows.next();
                return rows.getString(1);
            }
        } catch (SQLException e) {
            throw mapSql(e);
        }
    }

    public long tableCount(Connection connection, String schema) {
        try (PreparedStatement statement = connection.prepareStatement("""
                SELECT count(*) FROM pg_class c
                  JOIN pg_namespace n ON n.oid = c.relnamespace
                 WHERE n.nspname = ? AND c.relkind IN ('r', 'p')
                """)) {
            statement.setString(1, schema);
            try (ResultSet rows = statement.executeQuery()) {
                rows.next();
                return rows.getLong(1);
            }
        } catch (SQLException e) {
            throw mapSql(e);
        }
    }

    // ------------------------------------------------------------------
    // Endpoints / storage
    // ------------------------------------------------------------------

    public EndpointDefaults endpointDefaults() {
        String host = endpointHost.orElse("");
        int port = endpointPort;
        String database = endpointDatabase.orElse("");
        try {
            String raw = jdbcUrl.startsWith("jdbc:") ? jdbcUrl.substring("jdbc:".length()) : jdbcUrl;
            int query = raw.indexOf('?');
            if (query > 0) {
                raw = raw.substring(0, query);
            }
            int scheme = raw.indexOf("://");
            String authorityAndPath = scheme >= 0 ? raw.substring(scheme + 3) : raw;
            int slash = authorityAndPath.indexOf('/');
            String authority = slash >= 0 ? authorityAndPath.substring(0, slash) : authorityAndPath;
            String path = slash >= 0 ? authorityAndPath.substring(slash + 1) : "";
            int colon = authority.lastIndexOf(':');
            if (host.isBlank()) {
                host = colon > 0 ? authority.substring(0, colon) : authority;
            }
            if (port <= 0) {
                port = colon > 0 ? Integer.parseInt(authority.substring(colon + 1)) : 5432;
            }
            if (database.isBlank() && !path.isBlank()) {
                database = path;
            }
        } catch (RuntimeException e) {
            if (host == null || host.isBlank()) {
                host = "localhost";
            }
            if (port <= 0) {
                port = 5432;
            }
            if (database == null || database.isBlank()) {
                database = "openerp";
            }
        }
        return new EndpointDefaults(host, port, database);
    }

    public PluginDbEndpoint endpoint(String role, String secret, String applicationName) {
        return endpoint(role, secret, applicationName, endpointDefaults().database());
    }

    public PluginDbEndpoint endpoint(String role, String secret, String applicationName,
                                     String database) {
        EndpointDefaults defaults = endpointDefaults();
        String target = database == null || database.isBlank()
                ? defaults.database() : database;
        return new PluginDbEndpoint(defaults.host(), defaults.port(), target, sslMode,
                role, com.vn9melody.openerp.modules.plugin.db.dto.SecretString.of(secret),
                "application_name=" + applicationName);
    }

    public String backupRoot(Policy policy) {
        String root = policy.backupRoot();
        if (root == null || root.isBlank()) {
            root = configuredBackupRoot;
        }
        if (root == null || root.isBlank()) {
            root = System.getProperty("java.io.tmpdir", "/tmp") + "/openerp-plugin-backups";
        }
        return root.replaceAll("/+$", "");
    }

    public String backupLocation(Policy policy, UUID tenantId, String pluginKey, UUID backupId) {
        String prefix = tenantId + "/" + encodeSegment(pluginKey) + "/" + backupId + "/";
        if (policy.backupProvider() == PluginDbStorageProvider.FILESYSTEM) {
            String root = backupRoot(policy);
            return "file:" + root + "/" + prefix;
        }
        String policyRoot = policy.backupRoot();
        if (policyRoot != null && !policyRoot.isBlank()) {
            String trimmed = policyRoot.trim().replaceAll("/+$", "");
            if (trimmed.startsWith("s3://") || trimmed.startsWith("minio://")) {
                return trimmed + "/" + prefix;
            }
        }
        String scheme = policy.backupProvider() == PluginDbStorageProvider.MINIO
                ? "minio://" : "s3://";
        String bucket = (configuredS3Bucket == null || configuredS3Bucket.isBlank())
                ? "openerp-plugin-backups"
                : configuredS3Bucket.trim();
        return scheme + bucket + "/" + prefix;
    }

    public String drillDatabase() {
        return configuredDrillDatabase == null ? "" : configuredDrillDatabase.trim();
    }

    public boolean drillCleanupAfterComplete() {
        return drillCleanupAfterComplete;
    }

    public long healthStaleSeconds() {
        return Math.max(1, healthReportIntervalSeconds) * Math.max(1, healthStaleMultiplier);
    }

    public PluginDbBackupFormat backupFormat() {
        return PluginDbBackupFormat.PG_DUMP_CUSTOM;
    }

    public PluginDbBackupCompression backupCompression() {
        return PluginDbBackupCompression.ZSTD;
    }

    public PluginDbBackupScope backupScope() {
        return PluginDbBackupScope.SCHEMA;
    }

    // ------------------------------------------------------------------
    // Audit
    // ------------------------------------------------------------------

    public void audit(Connection connection, UUID tenantId, String pluginKey,
                      String action, String actor, String traceId, Map<String, Object> detail) {
        try (PreparedStatement statement = connection.prepareStatement("""
                INSERT INTO core_meta.plugin_db_audit
                    (tenant_id, plugin_key, action, actor, trace_id, detail)
                VALUES (?, ?, ?, ?, ?, CAST(? AS jsonb))
                """)) {
            statement.setObject(1, tenantId);
            statement.setString(2, pluginKey);
            statement.setString(3, action);
            statement.setString(4, truncate(actor, 128));
            if (traceId == null) {
                statement.setNull(5, java.sql.Types.VARCHAR);
            } else {
                statement.setString(5, truncate(traceId, 64));
            }
            statement.setString(6, detail(detail));
            statement.executeUpdate();
        } catch (SQLException e) {
            throw mapSql(e);
        }
    }

    /** Audit in an independent transaction so a denial rollback keeps the row. */
    public void auditInNewTransaction(UUID tenantId, String pluginKey, String action,
                                      String actor, String traceId, Map<String, Object> detail) {
        if (tenantId == null || pluginKey == null) {
            return;
        }
        try (Connection connection = openAppConnection()) {
            connection.setAutoCommit(false);
            try {
                applyTenant(connection, tenantId);
                audit(connection, tenantId, pluginKey, action, actor, traceId, detail);
                connection.commit();
            } catch (RuntimeException | SQLException e) {
                rollbackQuietly(connection);
                LOG.warnf("Plugin DB audit %s failed for %s/%s: state=%s", action, tenantId,
                        pluginKey, sqlState(e));
            }
        } catch (SQLException | RuntimeException e) {
            LOG.warnf("Plugin DB audit connection failed for %s/%s", tenantId, pluginKey);
        }
    }

    public String detail(Map<String, Object> values) {
        try {
            return objectMapper.writeValueAsString(values == null ? Map.of() : values);
        } catch (Exception e) {
            return "{}";
        }
    }

    public Map<String, Object> map(Object... keyValues) {
        Map<String, Object> result = new LinkedHashMap<>();
        for (int index = 0; index + 1 < keyValues.length; index += 2) {
            result.put(String.valueOf(keyValues[index]), keyValues[index + 1]);
        }
        return result;
    }

    // ------------------------------------------------------------------
    // Errors / conversions
    // ------------------------------------------------------------------

    public ApiException mapSql(SQLException e) {
        LOG.debugf("Plugin DB control SQL failure state=%s", e.getSQLState());
        if ("42501".equals(e.getSQLState()) || "28000".equals(e.getSQLState())) {
            return new ApiException(503, PluginErrorCode.PLUGIN_DB_PROVISIONER_NOT_READY,
                    "Plugin database role control is not permitted");
        }
        if ("3D000".equals(e.getSQLState())) {
            return new ApiException(503, PluginErrorCode.PLUGIN_DB_RESTORE_DRILL_UNAVAILABLE,
                    "Restore target database is unavailable", Map.of("sql_state", "3D000"));
        }
        return new ApiException(500, PluginErrorCode.PLUGIN_DB_INTERNAL_ERROR,
                "Plugin database control operation failed");
    }

    public String sqlState(Throwable error) {
        return error instanceof SQLException sql && sql.getSQLState() != null
                ? sql.getSQLState() : error.getClass().getSimpleName();
    }

    public String errorCode(Throwable error) {
        return error instanceof ApiException api ? api.getCode() : error.getClass().getSimpleName();
    }

    public Instant instant(Timestamp timestamp) {
        return timestamp == null ? null : timestamp.toInstant();
    }

    public <E extends Enum<E>> E enumOrNull(Class<E> type, String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return Enum.valueOf(type, value);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    public PluginDbHealthStatus effectiveHealth(PluginDbHealthStatus status, Instant staleAfter) {
        if (status == null) {
            return PluginDbHealthStatus.UNKNOWN;
        }
        if (staleAfter == null || !staleAfter.isAfter(Instant.now())) {
            return PluginDbHealthStatus.UNKNOWN;
        }
        return status;
    }

    public void rollbackQuietly(Connection connection) {
        try {
            connection.rollback();
        } catch (SQLException ignored) {
            // best effort
        }
    }

    public void requireTenantAndPlugin(UUID tenantId, String pluginKey) {
        if (tenantId == null || pluginKey == null || pluginKey.isBlank()) {
            throw new ApiException(400, PluginErrorCode.PLUGIN_DB_REQUEST_INVALID,
                    "Tenant and plugin are required");
        }
    }
}
