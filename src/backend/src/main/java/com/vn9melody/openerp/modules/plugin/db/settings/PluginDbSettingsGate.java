package com.vn9melody.openerp.modules.plugin.db.settings;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vn9melody.openerp.core.api.ApiException;
import com.vn9melody.openerp.modules.plugin.api.PluginErrorCode;
import com.vn9melody.openerp.modules.plugin.datasource.TenantDatasourceService;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbCredentialAction;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbSettingsStatus;
import com.vn9melody.openerp.modules.plugin.db.metrics.PluginDbMetrics;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

/**
 * DBA settings gate and deadline sweeper for generated plugin roles
 * (DES-DB-S21-001 sections 5.1, 12 and 14; TASK-619).
 *
 * <p>A {@code pdb_*}/{@code pbk_*}/{@code prs_*} role is always created
 * {@code NOLOGIN}. This gate is the only component allowed to apply the SUSET
 * logging settings ({@code log_statement=all},
 * {@code log_parameter_max_length=0}, {@code log_min_duration_statement=-1}) and
 * flip the binding to {@code APPLIED}; it never enables {@code LOGIN}. The
 * control plane enables login only after it reads {@code APPLIED}. If the
 * deadline passes first, the role is dropped and
 * {@code LOG_SETTINGS_PENDING} is audited.</p>
 *
 * <p>Execution is idempotent: re-running an {@code APPLIED} binding is a no-op,
 * and a missing/dropped role is recorded as revoked instead of crashing the
 * job. The job must run with a DBA identity (superuser in the reference
 * deployment); an identity that cannot apply SUSET fails closed with
 * {@code PLUGIN_DB_PROVISIONER_NOT_READY}.</p>
 */
@ApplicationScoped
public class PluginDbSettingsGate {

    private static final Logger LOG = Logger.getLogger(PluginDbSettingsGate.class);

    /**
     * pdb generations use {@code g%08d}; backup/restore runs use an 8-char
     * run id. Both remain strictly machine-generated (DES-DB 5.1).
     */
    private static final Pattern DYNAMIC_ROLE =
            Pattern.compile("^(pdb|pbk|prs)_[a-f0-9]{8}_[a-f0-9]{8}"
                    + "_(?:g[0-9]{8}|[a-z0-9]{8})$");

    @Inject
    TenantDatasourceService datasourceService;

    @Inject
    ObjectMapper objectMapper;

    @Inject
    PluginDbMetrics metrics;

    @ConfigProperty(name = "quarkus.datasource.jdbc.url")
    String jdbcUrl;

    @ConfigProperty(name = "openerp.plugin.db.settings.dba.username")
    java.util.Optional<String> dbaUsername;

    @ConfigProperty(name = "openerp.plugin.db.settings.dba.password")
    java.util.Optional<String> dbaPassword;

    @ConfigProperty(name = "openerp.plugin.db.control.role", defaultValue = "openerp_control")
    String controlRole;

    @ConfigProperty(name = "openerp.plugin.db.migrator.role", defaultValue = "openerp_migrator")
    String migratorRole;

    @ConfigProperty(name = "openerp.plugin.db.settings.deadline-seconds", defaultValue = "900")
    long settingsDeadlineSeconds;

    public record SettingsResult(String roleName, PluginDbSettingsStatus status,
                                 Instant appliedAt) {}

    public record SweepResult(int applied, int dropped, int failed) {}

    /**
     * Applies the SUSET logging settings for one pending binding and marks it
     * {@code APPLIED}. The role stays {@code NOLOGIN}.
     */
    public SettingsResult applyPendingSettings(String roleName) {
        requireDynamicRole(roleName);
        try (Connection connection = openDbaConnection()) {
            connection.setAutoCommit(false);
            try {
                PendingBinding binding = lockPendingBinding(connection, roleName);
                if (binding == null) {
                    throw new ApiException(404, PluginErrorCode.PLUGIN_DB_CREDENTIAL_NOT_FOUND,
                            "Role binding was not found", Map.of("role", roleName));
                }
                if (PluginDbSettingsStatus.APPLIED.name().equals(binding.settingsStatus())) {
                    connection.commit();
                    return new SettingsResult(roleName, PluginDbSettingsStatus.APPLIED,
                            binding.appliedAt());
                }
                if (!"PENDING".equals(binding.status())) {
                    throw new ApiException(409, PluginErrorCode.PLUGIN_DB_PREFLIGHT_FAILED,
                            "Role binding is not pending", Map.of(
                                    "role", roleName, "status", binding.status()));
                }
                Boolean canLogin = roleCanLogin(connection, roleName);
                if (canLogin == null) {
                    throw new ApiException(404, PluginErrorCode.PLUGIN_DB_CREDENTIAL_NOT_FOUND,
                            "Generated role was not found", Map.of("role", roleName));
                }
                if (canLogin) {
                    throw new ApiException(409, PluginErrorCode.PLUGIN_DB_PREFLIGHT_FAILED,
                            "Generated role must stay NOLOGIN until DBA settings are APPLIED",
                            Map.of("role", roleName));
                }
                applySusetSettings(connection, roleName);
                Instant appliedAt = Instant.now();
                updateApplied(connection, roleName, appliedAt,
                        dbaActor());
                connection.commit();
                audit(binding.tenantId(), binding.pluginKey(), roleName,
                        PluginDbCredentialAction.LOG_SETTINGS_APPLIED, dbaActor(),
                        Map.of("role", roleName));
                return new SettingsResult(roleName, PluginDbSettingsStatus.APPLIED, appliedAt);
            } catch (SQLException e) {
                rollbackQuietly(connection);
                throw mapSql(e);
            } catch (ApiException e) {
                rollbackQuietly(connection);
                throw e;
            } catch (RuntimeException e) {
                rollbackQuietly(connection);
                throw e;
            }
        } catch (SQLException e) {
            throw new ApiException(503, PluginErrorCode.PLUGIN_DB_PROVISIONER_NOT_READY,
                    "Plugin database DBA settings identity is unavailable");
        }
    }

    /**
     * One job pass: apply settings for pending roles that are still inside the
     * deadline, drop roles that are overdue and audit
     * {@code LOG_SETTINGS_PENDING}. Failures are counted and do not abort the
     * remaining rows.
     */
    public SweepResult sweep() {
        int applied = 0;
        int dropped = 0;
        int failed = 0;
        for (PendingBinding binding : pendingBindings()) {
            Instant deadline = binding.createdAt().plusSeconds(settingsDeadlineSeconds);
            if (!deadline.isAfter(Instant.now())) {
                try {
                    dropRole(binding);
                    markRevoked(binding);
                    audit(binding.tenantId(), binding.pluginKey(), binding.roleName(),
                            PluginDbCredentialAction.LOG_SETTINGS_PENDING, dbaActor(),
                            Map.of("role", binding.roleName(),
                                    "reason", "DBA_SETTINGS_DEADLINE_EXCEEDED"));
                    dropped++;
                } catch (RuntimeException e) {
                    failed++;
                    LOG.warnf("Plugin DB settings deadline drop failed for %s: state=%s",
                            binding.roleName(), sqlState(e));
                }
                continue;
            }
            try {
                applyPendingSettings(binding.roleName());
                applied++;
            } catch (RuntimeException e) {
                failed++;
                LOG.warnf("Plugin DB settings pass failed for %s: code=%s state=%s",
                        binding.roleName(), errorCode(e), sqlState(e));
            }
        }
        return new SweepResult(applied, dropped, failed);
    }

    /** Alias used by the scheduler / operations runbook. */
    public SweepResult runOnce() {
        return sweep();
    }

    private List<PendingBinding> pendingBindings() {
        List<PendingBinding> result = new ArrayList<>();
        try (Connection connection = openDbaConnection();
             PreparedStatement statement = connection.prepareStatement("""
                     SELECT role_name, tenant_id, plugin_key, status, settings_status,
                            settings_applied_at, created_at
                       FROM core_meta.plugin_db_role_binding
                      WHERE status = 'PENDING' AND settings_status = 'PENDING_DBA'
                      ORDER BY created_at
                     """);
             ResultSet rows = statement.executeQuery()) {
            while (rows.next()) {
                result.add(pendingBinding(rows));
            }
        } catch (SQLException e) {
            throw mapSql(e);
        }
        return result;
    }

    private PendingBinding lockPendingBinding(Connection connection, String roleName) {
        try (PreparedStatement statement = connection.prepareStatement("""
                SELECT role_name, tenant_id, plugin_key, status, settings_status,
                       settings_applied_at, created_at
                  FROM core_meta.plugin_db_role_binding
                 WHERE role_name = ?
                 FOR UPDATE
                """)) {
            statement.setString(1, roleName);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next() ? pendingBinding(rows) : null;
            }
        } catch (SQLException e) {
            throw mapSql(e);
        }
    }

    private PendingBinding pendingBinding(ResultSet rows) throws SQLException {
        Timestamp applied = rows.getTimestamp(6);
        return new PendingBinding(rows.getString(1), (UUID) rows.getObject(2),
                rows.getString(3), rows.getString(4), rows.getString(5),
                applied == null ? null : applied.toInstant(), rows.getTimestamp(7).toInstant());
    }

    private Boolean roleCanLogin(Connection connection, String roleName) {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT rolcanlogin FROM pg_roles WHERE rolname = ?")) {
            statement.setString(1, roleName);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next() ? rows.getBoolean(1) : null;
            }
        } catch (SQLException e) {
            throw mapSql(e);
        }
    }

    private void applySusetSettings(Connection connection, String roleName) throws SQLException {
        execute(connection, "ALTER ROLE " + quoteIdent(roleName) + " SET log_statement = 'all'");
        execute(connection, "ALTER ROLE " + quoteIdent(roleName)
                + " SET log_parameter_max_length = 0");
        execute(connection, "ALTER ROLE " + quoteIdent(roleName)
                + " SET log_min_duration_statement = -1");
    }

    private void updateApplied(Connection connection, String roleName, Instant appliedAt,
                               String appliedBy) {
        try (PreparedStatement statement = connection.prepareStatement("""
                UPDATE core_meta.plugin_db_role_binding
                   SET settings_status = 'APPLIED', settings_applied_at = ?,
                       settings_applied_by = ?
                 WHERE role_name = ? AND settings_status = 'PENDING_DBA'
                """)) {
            statement.setTimestamp(1, Timestamp.from(appliedAt));
            statement.setString(2, appliedBy);
            statement.setString(3, roleName);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw mapSql(e);
        }
    }

    private void dropRole(PendingBinding binding) {
        try (Connection connection = openDbaConnection()) {
            connection.setAutoCommit(false);
            try {
                execute(connection, "SET LOCAL ROLE " + quoteIdent(controlRole));
                execute(connection, "ALTER ROLE " + quoteIdent(binding.roleName())
                        + " VALID UNTIL 'now'");
                try (PreparedStatement terminate = connection.prepareStatement("""
                        SELECT pg_terminate_backend(pid)
                          FROM pg_stat_activity
                         WHERE usename = ? AND pid <> pg_backend_pid()
                        """)) {
                    terminate.setString(1, binding.roleName());
                    terminate.execute();
                }
                execute(connection, "DROP ROLE IF EXISTS " + quoteIdent(binding.roleName()));
                execute(connection, "RESET ROLE");
                connection.commit();
            } catch (SQLException e) {
                rollbackQuietly(connection);
                throw mapSql(e);
            }
        } catch (SQLException e) {
            throw new ApiException(503, PluginErrorCode.PLUGIN_DB_PROVISIONER_NOT_READY,
                    "Plugin database DBA settings identity is unavailable");
        }
    }

    private void markRevoked(PendingBinding binding) {
        try (Connection connection = openDbaConnection()) {
            connection.setAutoCommit(false);
            try {
                try (PreparedStatement statement = connection.prepareStatement("""
                        UPDATE core_meta.plugin_db_role_binding
                           SET status = 'REVOKED', revoked_at = now()
                         WHERE role_name = ? AND status = 'PENDING'
                        """)) {
                    statement.setString(1, binding.roleName());
                    statement.executeUpdate();
                }
                connection.commit();
            } catch (SQLException e) {
                rollbackQuietly(connection);
                throw mapSql(e);
            }
        } catch (SQLException e) {
            throw new ApiException(503, PluginErrorCode.PLUGIN_DB_PROVISIONER_NOT_READY,
                    "Plugin database DBA settings identity is unavailable");
        }
    }

    private void audit(UUID tenantId, String pluginKey, String roleName,
                       PluginDbCredentialAction action, String actor,
                       Map<String, Object> extra) {
        try (Connection connection = datasourceService.openProvisionerConnection()) {
            connection.setAutoCommit(false);
            try {
                execute(connection, "SET LOCAL ROLE " + quoteIdent(migratorRole));
                Map<String, Object> detail = new java.util.LinkedHashMap<>(extra);
                detail.putIfAbsent("role", roleName);
                try (PreparedStatement statement = connection.prepareStatement("""
                        INSERT INTO core_meta.plugin_db_audit
                            (tenant_id, plugin_key, action, actor, detail)
                        VALUES (?, ?, ?, ?, CAST(? AS jsonb))
                        """)) {
                    statement.setObject(1, tenantId);
                    statement.setString(2, pluginKey);
                    statement.setString(3, action.name());
                    statement.setString(4, actor);
                    statement.setString(5, objectMapper.writeValueAsString(detail));
                    statement.executeUpdate();
                }
                connection.commit();
            } catch (Exception e) {
                rollbackQuietly(connection);
                LOG.warnf("Plugin DB settings audit failed for %s/%s action=%s state=%s",
                        tenantId, pluginKey, action, sqlState(e));
            }
        } catch (SQLException | RuntimeException e) {
            LOG.warnf("Plugin DB settings audit connection failed for %s/%s",
                    tenantId, pluginKey);
        }
    }

    /**
     * Validates that the configured DBA identity is present and holds
     * PostgreSQL {@code SUPERUSER} privileges required for SUSET settings
     * (OBS-02 fail-closed: never falls back to {@code openerp_app}).
     */
    public void validateDbaIdentity() {
        validateDbaIdentity(dbaUsername.orElse(""), dbaPassword.orElse(""));
    }

    /**
     * Validates an explicit DBA identity against the target PostgreSQL instance.
     * Throws {@link IllegalStateException} fail-closed when missing or lacking
     * {@code SUPERUSER}.
     */
    public void validateDbaIdentity(String username, String password) {
        try (Connection ignored = openDbaConnection(username, password)) {
            // Connection opened and verified as SUPERUSER.
        } catch (SQLException e) {
            recordSettingsError("dba_connection_failed");
            LOG.errorf("Plugin DB settings DBA identity close failed (state=%s)", e.getSQLState());
            throw new IllegalStateException(
                    "PLUGIN_DB_PROVISIONER_NOT_READY: DBA settings connection failed", e);
        }
    }

    private Connection openDbaConnection() throws SQLException {
        return openDbaConnection(dbaUsername.orElse(""), dbaPassword.orElse(""));
    }

    private Connection openDbaConnection(String configuredDba, String configuredPassword)
            throws SQLException {
        if (configuredDba == null || configuredDba.isBlank()) {
            recordSettingsError("dba_identity_missing");
            LOG.error("Plugin DB settings job fail-closed (OBS-02): "
                    + "openerp.plugin.db.settings.dba.username is not configured; "
                    + "refusing fallback to application datasource");
            throw new IllegalStateException(
                    "PLUGIN_DB_PROVISIONER_NOT_READY: openerp.plugin.db.settings.dba.username is required");
        }
        Connection connection;
        try {
            connection = DriverManager.getConnection(jdbcUrl, configuredDba.trim(),
                    configuredPassword == null ? "" : configuredPassword);
        } catch (SQLException e) {
            recordSettingsError("dba_connection_failed");
            LOG.errorf("Plugin DB settings job fail-closed (OBS-02): cannot connect with DBA "
                    + "identity '%s' (state=%s)", configuredDba.trim(), e.getSQLState());
            throw new IllegalStateException(
                    "PLUGIN_DB_PROVISIONER_NOT_READY: DBA settings connection failed (state="
                            + e.getSQLState() + ")", e);
        }
        try {
            if (!isSuperuser(connection)) {
                recordSettingsError("dba_not_superuser");
                LOG.errorf("Plugin DB settings job fail-closed (OBS-02): DBA identity '%s' "
                        + "lacks SUPERUSER privilege required for SUSET settings",
                        configuredDba.trim());
                closeQuietly(connection);
                throw new IllegalStateException(
                        "PLUGIN_DB_PROVISIONER_NOT_READY: DBA settings identity '"
                                + configuredDba.trim() + "' lacks SUPERUSER privilege");
            }
            return connection;
        } catch (SQLException e) {
            closeQuietly(connection);
            recordSettingsError("dba_capability_check_failed");
            LOG.errorf("Plugin DB settings job fail-closed (OBS-02): cannot verify SUPERUSER "
                    + "privilege for '%s' (state=%s)", configuredDba.trim(), e.getSQLState());
            throw new IllegalStateException(
                    "PLUGIN_DB_PROVISIONER_NOT_READY: DBA settings privilege verification failed",
                    e);
        }
    }

    private boolean isSuperuser(Connection connection) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT rolsuper FROM pg_roles WHERE rolname = session_user");
             ResultSet rows = statement.executeQuery()) {
            return rows.next() && rows.getBoolean(1);
        }
    }

    private void recordSettingsError(String reason) {
        if (metrics != null) {
            metrics.recordSettingsJobError(reason);
        }
    }

    private void closeQuietly(Connection connection) {
        try {
            connection.close();
        } catch (SQLException ignored) {
            // best effort
        }
    }

    private void requireDynamicRole(String roleName) {
        if (roleName == null || !DYNAMIC_ROLE.matcher(roleName).matches()) {
            throw new ApiException(400, PluginErrorCode.PLUGIN_DB_REQUEST_INVALID,
                    "Generated role name is invalid");
        }
    }

    private String dbaActor() {
        return "openerp_dba_job";
    }

    private void execute(Connection connection, String sql) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.execute(sql);
        }
    }

    private String quoteIdent(String value) {
        if (value == null || !value.matches("[A-Za-z_][A-Za-z0-9_]*")) {
            throw new ApiException(500, PluginErrorCode.PLUGIN_DB_INTERNAL_ERROR,
                    "Generated database identifier is invalid");
        }
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }

    private ApiException mapSql(SQLException e) {
        LOG.debugf("Plugin DB settings SQL failure state=%s", e.getSQLState());
        if ("42501".equals(e.getSQLState())) {
            return new ApiException(503, PluginErrorCode.PLUGIN_DB_PROVISIONER_NOT_READY,
                    "DBA settings identity cannot apply SUSET logging settings");
        }
        return new ApiException(500, PluginErrorCode.PLUGIN_DB_INTERNAL_ERROR,
                "DBA settings operation failed");
    }

    private String sqlState(Throwable error) {
        return error instanceof SQLException sql && sql.getSQLState() != null
                ? sql.getSQLState() : error.getClass().getSimpleName();
    }

    private String errorCode(Throwable error) {
        return error instanceof ApiException api ? api.getCode() : error.getClass().getSimpleName();
    }

    private void rollbackQuietly(Connection connection) {
        try {
            connection.rollback();
        } catch (SQLException ignored) {
            // best effort
        }
    }

    private record PendingBinding(String roleName, UUID tenantId, String pluginKey,
                                  String status, String settingsStatus, Instant appliedAt,
                                  Instant createdAt) {}
}
