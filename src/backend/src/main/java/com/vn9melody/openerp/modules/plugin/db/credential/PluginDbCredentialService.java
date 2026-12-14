package com.vn9melody.openerp.modules.plugin.db.credential;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vn9melody.openerp.core.api.ApiException;
import com.vn9melody.openerp.modules.plugin.api.PluginErrorCode;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDataAccessMode;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbBackupStatus;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbConnectionPurpose;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbCredentialAction;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbCredentialStatus;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbHealthStatus;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbRestoreTestStatus;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbSettingsStatus;
import com.vn9melody.openerp.modules.plugin.db.dto.PluginDbBackupSummary;
import com.vn9melody.openerp.modules.plugin.db.dto.PluginDbConnectionDescriptor;
import com.vn9melody.openerp.modules.plugin.db.dto.PluginDbConnectionStatus;
import com.vn9melody.openerp.modules.plugin.db.dto.PluginDbCredentialListItem;
import com.vn9melody.openerp.modules.plugin.db.dto.PluginDbCredentialRevocation;
import com.vn9melody.openerp.modules.plugin.db.dto.PluginDbCredentialRotation;
import com.vn9melody.openerp.modules.plugin.db.dto.PluginDbEndpoint;
import com.vn9melody.openerp.modules.plugin.db.dto.PluginDbHealthSummary;
import com.vn9melody.openerp.modules.plugin.db.dto.PluginDbLimits;
import com.vn9melody.openerp.modules.plugin.db.dto.PluginDbSessionSettings;
import com.vn9melody.openerp.modules.plugin.db.dto.SecretString;
import com.vn9melody.openerp.modules.plugin.db.metrics.PluginDbMetrics;
import com.vn9melody.openerp.modules.plugin.db.secret.SecretFingerprint;
import com.vn9melody.openerp.modules.plugin.db.secret.SecretStore;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Savepoint;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

/**
 * Credential lifecycle for plugin direct database access
 * (DES-DB-S21-001 section 12, DES-API-S21-001 sections 4-7 and ADR-S21-002).
 *
 * <p>The service enforces the M-02 gate: a generated {@code pdb_*} role is
 * created {@code NOLOGIN} with a {@code PENDING_DBA} binding, the DBA settings
 * job (see {@code db/settings}) applies the SUSET logging settings, and only
 * then does an issue request activate the role, write the encrypted secret and
 * create the {@code ACTIVE} credential. Revocation sets {@code VALID UNTIL
 * 'now'}, terminates existing sessions, deletes the secret and leaves an audit
 * trail. No method logs or returns a secret outside the one-time descriptor.</p>
 */
@ApplicationScoped
public class PluginDbCredentialService {

    private static final Logger LOG = Logger.getLogger(PluginDbCredentialService.class);

    private static final int DEFAULT_TTL_SECONDS = 900;
    private static final int DEFAULT_MAX_CONNECTIONS = 5;
    private static final int DEFAULT_MAX_POOL_SIZE = 5;
    private static final int DEFAULT_STATEMENT_TIMEOUT_MS = 3000;
    private static final int DEFAULT_LOCK_TIMEOUT_MS = 2000;
    private static final int DEFAULT_IDLE_TIMEOUT_MS = 10000;
    private static final int DEFAULT_MAX_ROWS = 1000;
    private static final int DEFAULT_READ_AFTER_WRITE_MS = 2000;
    private static final Pattern ROLE_GENERATION =
            Pattern.compile("^pdb_[a-f0-9]{8}_[a-f0-9]{8}_g(\\d{8})$");
    private static final Pattern SAFE_IDENTIFIER = Pattern.compile("[A-Za-z0-9_]+");

    @Inject
    SecretStore secretStore;

    @Inject
    SecretFingerprint fingerprint;

    @Inject
    ObjectMapper objectMapper;

    @Inject
    PluginDbMetrics metrics;

    @ConfigProperty(name = "quarkus.datasource.jdbc.url")
    String jdbcUrl;

    @ConfigProperty(name = "quarkus.datasource.username")
    Optional<String> datasourceUsername;

    @ConfigProperty(name = "quarkus.datasource.password")
    Optional<String> datasourcePassword;

    @ConfigProperty(name = "openerp.plugin.datasource.schema-prefix", defaultValue = "tenant_")
    String schemaPrefix;

    @ConfigProperty(name = "openerp.plugin.db.control.role", defaultValue = "openerp_control")
    String controlRole;

    @ConfigProperty(name = "openerp.plugin.db.migrator.role", defaultValue = "openerp_migrator")
    String migratorRole;

    @ConfigProperty(name = "openerp.plugin.db.provisioner.role", defaultValue = "openerp_provisioner")
    String provisionerRole;

    @ConfigProperty(name = "openerp.plugin.db.credential.grace-seconds", defaultValue = "120")
    long graceSeconds;

    @ConfigProperty(name = "openerp.plugin.db.settings.deadline-seconds", defaultValue = "900")
    long settingsDeadlineSeconds;

    @ConfigProperty(name = "openerp.plugin.db.endpoint.host")
    Optional<String> configuredHost;

    @ConfigProperty(name = "openerp.plugin.db.endpoint.port", defaultValue = "0")
    int configuredPort;

    @ConfigProperty(name = "openerp.plugin.db.endpoint.database")
    Optional<String> configuredDatabase;

    @ConfigProperty(name = "openerp.plugin.db.endpoint.sslmode", defaultValue = "verify-full")
    String sslMode;

    @ConfigProperty(name = "openerp.plugin.db.replica.host")
    Optional<String> replicaHost;

    @ConfigProperty(name = "openerp.plugin.db.replica.port", defaultValue = "5433")
    int replicaPort;

    @ConfigProperty(name = "openerp.plugin.db.replica.database")
    Optional<String> replicaDatabase;

    @ConfigProperty(name = "openerp.plugin.db.replica.sslmode", defaultValue = "verify-full")
    String replicaSslMode;

    @ConfigProperty(name = "openerp.plugin.db.replica.connect-timeout-ms", defaultValue = "2000")
    int replicaConnectTimeoutMs;

    @ConfigProperty(name = "openerp.plugin.db.pgbouncer.enabled", defaultValue = "false")
    boolean pgbouncerEnabled;

    @ConfigProperty(name = "openerp.plugin.db.pgbouncer.host", defaultValue = "localhost")
    String pgbouncerHost;

    @ConfigProperty(name = "openerp.plugin.db.pgbouncer.port", defaultValue = "6432")
    int pgbouncerPort;

    private final SecureRandom random = new SecureRandom();

    public record CredentialPage(List<PluginDbCredentialListItem> items, int page, int size, long totalItems) {}

    private record RoleInfo(boolean canLogin, boolean superuser, boolean bypassRls,
                            boolean createDb, boolean createRole) {}

    private record Membership(boolean adminOption, boolean inheritOption, boolean setOption) {}

    private record Binding(String roleName, UUID tenantId, String pluginKey, String schemaName,
                           UUID credentialId, String status, String settingsStatus,
                           Instant createdAt, Instant validUntil) {}

    private record CredentialRow(UUID id, String roleName, String schemaName, int generation,
                                 String status, String secretRef, Instant expiresAt,
                                 Instant revokedAt, String revokeReason, Instant issuedAt) {}

    private record Policy(int ttlSeconds, int maxConnections, int maxPoolSize,
                          int statementTimeoutMs, int lockTimeoutMs, int idleTimeoutMs,
                          int maxRows, int readAfterWriteWindowMs, boolean readReplicaEnabled,
                          boolean strictReplica) {}

    private record EndpointDefaults(String host, int port, String database) {}

    private record DedicatedTarget(String jdbcUrl, EndpointDefaults endpoint) {}

    private interface SqlWork<T> {
        T run(Connection connection) throws SQLException;
    }

    /**
     * Issues or reuses a credential. A missing DBA settings approval returns
     * 503 {@code PLUGIN_DB_LOG_SETTINGS_PENDING} after the pending binding/role
     * is committed; a retry after the DBA job activates the role.
     */
    public PluginDbConnectionDescriptor issue(UUID tenantId, String pluginKey, String actor,
                                              String contractVersion,
                                              PluginDbConnectionPurpose purpose) {
        long startNanos = System.nanoTime();
        requireTenantAndPlugin(tenantId, pluginKey);
        if (contractVersion != null && !"1.0".equals(contractVersion)) {
            recordIssue(pluginKey, "error", startNanos);
            throw new ApiException(400, PluginErrorCode.PLUGIN_DB_CONTRACT_UNSUPPORTED,
                    "Unsupported contract version");
        }
        String schema = schemaName(tenantId, pluginKey);
        String auditActor = actor(actor);
        try (Connection connection = openAppConnection()) {
            connection.setAutoCommit(false);
            try {
                applyTenant(connection, tenantId);
                assertPluginActive(connection, tenantId, pluginKey);
                assertPreflight(connection, tenantId, pluginKey, schema);
                Binding pending = pendingBinding(connection, tenantId, pluginKey);
                if (pending != null) {
                    if (!PluginDbSettingsStatus.APPLIED.name().equals(pending.settingsStatus())) {
                        connection.commit();
                        recordIssue(pluginKey, "pending_dba", startNanos);
                        throw settingsPending(pending);
                    }
                    PluginDbConnectionDescriptor descriptor =
                            activate(connection, pending, auditActor, null, purpose);
                    connection.commit();
                    recordIssue(pluginKey, "issued", startNanos);
                    return descriptor;
                }
                CredentialRow active = activeCredential(connection, tenantId, pluginKey);
                if (active != null) {
                    PluginDbConnectionDescriptor descriptor =
                            descriptor(connection, tenantId, pluginKey, active, auditActor, purpose);
                    connection.commit();
                    recordIssue(pluginKey, "reused", startNanos);
                    return descriptor;
                }
                Policy policy = policy(connection, tenantId, pluginKey);
                int generation = nextGeneration(connection, tenantId, pluginKey);
                Binding created = createPendingRole(connection, tenantId, pluginKey, schema,
                        policy, generation, auditActor);
                connection.commit();
                recordIssue(pluginKey, "pending_dba", startNanos);
                throw settingsPending(created);
            } catch (SQLException e) {
                rollbackQuietly(connection);
                recordIssue(pluginKey, "error", startNanos);
                throw mapSql(e);
            } catch (ApiException e) {
                rollbackQuietly(connection);
                if (!PluginErrorCode.PLUGIN_DB_LOG_SETTINGS_PENDING.equals(e.getCode())) {
                    recordIssue(pluginKey, "error", startNanos);
                }
                auditDenial(tenantId, pluginKey, auditActor, e);
                throw e;
            } catch (RuntimeException e) {
                rollbackQuietly(connection);
                recordIssue(pluginKey, "error", startNanos);
                throw e;
            }
        } catch (SQLException e) {
            recordIssue(pluginKey, "error", startNanos);
            throw new ApiException(503, PluginErrorCode.PLUGIN_DB_CONNECTION_UNAVAILABLE,
                    "Plugin database connection is unavailable");
        }
    }

    /**
     * Starts a new generation. The new role starts {@code NOLOGIN} and the new
     * credential {@code ROTATING}; the old generation keeps a short grace
     * window. After the DBA job applies settings, the next issue call activates
     * the new generation.
     */
    public PluginDbCredentialRotation rotate(UUID tenantId, String pluginKey, String reason,
                                             String actor) {
        requireTenantAndPlugin(tenantId, pluginKey);
        String schema = schemaName(tenantId, pluginKey);
        String auditActor = actor(actor);
        try (Connection connection = openAppConnection()) {
            connection.setAutoCommit(false);
            try {
                applyTenant(connection, tenantId);
                assertPluginActive(connection, tenantId, pluginKey);
                assertPreflight(connection, tenantId, pluginKey, schema);
                CredentialRow active = activeCredential(connection, tenantId, pluginKey);
                if (active == null) {
                    throw new ApiException(404, PluginErrorCode.PLUGIN_DB_CREDENTIAL_NOT_FOUND,
                            "No active credential exists for this tenant/plugin");
                }
                Binding pending = pendingBinding(connection, tenantId, pluginKey);
                if (pending != null) {
                    throw new ApiException(409, PluginErrorCode.PLUGIN_DB_ROTATION_IN_PROGRESS,
                            "Another rotation is already pending", Map.of(
                                    "credential_id", active.id().toString()));
                }
                Policy policy = policy(connection, tenantId, pluginKey);
                Instant now = Instant.now();
                int generation = nextGeneration(connection, tenantId, pluginKey);
                UUID newCredentialId = UUID.randomUUID();
                String role = roleName(tenantId, pluginKey, generation);
                Instant expiresAt = now.plusSeconds(policy.ttlSeconds());
                Instant graceUntil = now.plusSeconds(graceSeconds);
                insertPendingBinding(connection, tenantId, pluginKey, schema, role,
                        expiresAt.plusSeconds(graceSeconds));
                createRole(connection, tenantId, pluginKey, schema, role, policy,
                        expiresAt.plusSeconds(graceSeconds));
                String secretRef = SecretStore.credentialReference(newCredentialId);
                SecretString password = SecretString.of(randomPassword());
                insertCredential(connection, newCredentialId, tenantId, pluginKey, role, schema,
                        generation, PluginDbCredentialStatus.ROTATING, secretRef,
                        fingerprint.compute(password), now, expiresAt, auditActor);
                // The role is NOLOGIN; write the encrypted secret now so the
                // activation after DBA settings only flips role/status.
                secretStore.put(connection, tenantId, secretRef, password);
                markRotating(connection, active.id());
                setBindingValidity(connection, active.roleName(), graceUntil);
                alterRoleValidity(connection, active.roleName(), graceUntil);
                audit(connection, tenantId, pluginKey, newCredentialId, generation,
                        PluginDbCredentialAction.ROTATE, auditActor,
                        detail(Map.of("previous_credential_id", active.id().toString(),
                                "generation", generation, "reason", safeReason(reason))));
                connection.commit();
                if (metrics != null) {
                    metrics.recordCredentialRotation(pluginKey);
                }
                return new PluginDbCredentialRotation(newCredentialId, tenantId, pluginKey,
                        generation, active.id(), expiresAt, graceUntil);
            } catch (SQLException e) {
                rollbackQuietly(connection);
                throw mapSql(e);
            } catch (ApiException e) {
                rollbackQuietly(connection);
                auditDenial(tenantId, pluginKey, auditActor, e);
                throw e;
            } catch (RuntimeException e) {
                rollbackQuietly(connection);
                throw e;
            }
        } catch (SQLException e) {
            throw new ApiException(503, PluginErrorCode.PLUGIN_DB_CONNECTION_UNAVAILABLE,
                    "Plugin database connection is unavailable");
        }
    }

    /** Revokes a credential; a null id revokes the latest active generation. */
    public PluginDbCredentialRevocation revoke(UUID tenantId, String pluginKey, UUID credentialId,
                                               String reason, String actor) {
        requireTenantAndPlugin(tenantId, pluginKey);
        String auditActor = actor(actor);
        try (Connection connection = openAppConnection()) {
            connection.setAutoCommit(false);
            try {
                applyTenant(connection, tenantId);
                CredentialRow row = credentialId != null
                        ? credentialForUpdate(connection, tenantId, pluginKey, credentialId)
                        : latestActiveForUpdate(connection, tenantId, pluginKey);
                if (row == null) {
                    throw new ApiException(404, PluginErrorCode.PLUGIN_DB_CREDENTIAL_NOT_FOUND,
                            "Credential was not found for this tenant/plugin", Map.of(
                                    "credential_id", credentialId == null ? "" : credentialId.toString()));
                }
                Instant revokedAt = row.revokedAt() != null
                        ? row.revokedAt()
                        : Instant.now().truncatedTo(java.time.temporal.ChronoUnit.MICROS);
                String revokeReason = row.revokeReason() != null
                        ? row.revokeReason() : safeReason(reason);
                boolean revokedNow = !PluginDbCredentialStatus.REVOKED.name().equals(row.status());
                if (revokedNow) {
                    updateCredentialRevoked(connection, row.id(), revokedAt, revokeReason);
                    updateBindingRevoked(connection, row.roleName(), revokedAt);
                    terminateAndExpireRole(connection, row.roleName());
                    secretStore.delete(connection, tenantId, row.secretRef());
                    audit(connection, tenantId, pluginKey, row.id(), row.generation(),
                            PluginDbCredentialAction.REVOKE, auditActor,
                            detail(Map.of("reason", revokeReason)));
                }
                connection.commit();
                if (revokedNow && metrics != null) {
                    metrics.recordCredentialRevocation(pluginKey, revokeReason);
                }
                return new PluginDbCredentialRevocation(row.id(), tenantId, pluginKey,
                        revokedAt, revokeReason);
            } catch (SQLException e) {
                rollbackQuietly(connection);
                throw mapSql(e);
            } catch (ApiException e) {
                rollbackQuietly(connection);
                auditDenial(tenantId, pluginKey, auditActor, e);
                throw e;
            } catch (RuntimeException e) {
                rollbackQuietly(connection);
                throw e;
            }
        } catch (SQLException e) {
            throw new ApiException(503, PluginErrorCode.PLUGIN_DB_CONNECTION_UNAVAILABLE,
                    "Plugin database connection is unavailable");
        }
    }

    /** Expires all due credentials of one tenant/plugin and revokes their roles. */
    public int expireDue(UUID tenantId, String pluginKey) {
        requireTenantAndPlugin(tenantId, pluginKey);
        try (Connection connection = openAppConnection()) {
            connection.setAutoCommit(false);
            try {
                applyTenant(connection, tenantId);
                List<CredentialRow> due = new ArrayList<>();
                try (PreparedStatement statement = connection.prepareStatement("""
                        SELECT id, role_name, schema_name, generation, status, secret_ref,
                               expires_at, revoked_at, revoke_reason, issued_at
                          FROM core_meta.plugin_db_credential
                         WHERE tenant_id = ? AND plugin_key = ?
                           AND status IN ('ACTIVE', 'ROTATING')
                           AND expires_at <= now()
                         FOR UPDATE
                        """)) {
                    statement.setObject(1, tenantId);
                    statement.setString(2, pluginKey);
                    try (ResultSet rows = statement.executeQuery()) {
                        while (rows.next()) {
                            due.add(credentialRow(rows));
                        }
                    }
                }
                for (CredentialRow row : due) {
                    updateCredentialStatus(connection, row.id(), PluginDbCredentialStatus.EXPIRED,
                            "TTL_EXPIRED");
                    updateBindingRevoked(connection, row.roleName(), Instant.now());
                    terminateAndExpireRole(connection, row.roleName());
                    secretStore.delete(connection, tenantId, row.secretRef());
                    audit(connection, tenantId, pluginKey, row.id(), row.generation(),
                            PluginDbCredentialAction.EXPIRE, "openerp_expiry_job",
                            detail(Map.of("reason", "TTL_EXPIRED")));
                }
                connection.commit();
                if (metrics != null) {
                    for (int i = 0; i < due.size(); i++) {
                        metrics.recordCredentialRevocation(pluginKey, "TTL_EXPIRED");
                    }
                }
                return due.size();
            } catch (SQLException e) {
                rollbackQuietly(connection);
                throw mapSql(e);
            } catch (RuntimeException e) {
                rollbackQuietly(connection);
                throw e;
            }
        } catch (SQLException e) {
            throw new ApiException(503, PluginErrorCode.PLUGIN_DB_CONNECTION_UNAVAILABLE,
                    "Plugin database connection is unavailable");
        }
    }

    /**
     * Sweeps all due credentials across every tenant/plugin (TASK-630 / OBS-01).
     * Discovery runs under {@code openerp_platform} when the session user is
     * non-superuser; each discovered (tenant, plugin) is then expired inside its
     * own tenant-scoped transaction via {@link #expireDue(UUID, String)}.
     */
    public int expireAllDue() {
        record ScopeKey(UUID tenantId, String pluginKey) {}
        List<ScopeKey> scopes = new ArrayList<>();
        try (Connection connection = openAppConnection()) {
            connection.setAutoCommit(false);
            try {
                String sessionUser = currentUser(connection);
                RoleInfo session = role(connection, sessionUser);
                boolean switchedRole = false;
                if (session == null || !session.superuser()) {
                    if (hasRole(connection, sessionUser, "openerp_platform", "SET")) {
                        execute(connection, "SET LOCAL ROLE openerp_platform");
                        switchedRole = true;
                    } else if (hasRole(connection, sessionUser, "openerp_meta", "SET")) {
                        execute(connection, "SET LOCAL ROLE openerp_meta");
                        switchedRole = true;
                    }
                }
                try (PreparedStatement statement = connection.prepareStatement("""
                        SELECT DISTINCT tenant_id, plugin_key
                          FROM core_meta.plugin_db_credential
                         WHERE status IN ('ACTIVE', 'ROTATING')
                           AND expires_at <= now()
                         ORDER BY tenant_id, plugin_key
                        """);
                     ResultSet rows = statement.executeQuery()) {
                    while (rows.next()) {
                        scopes.add(new ScopeKey((UUID) rows.getObject(1), rows.getString(2)));
                    }
                } finally {
                    if (switchedRole) {
                        execute(connection, "RESET ROLE");
                    }
                }
                connection.commit();
            } catch (SQLException e) {
                rollbackQuietly(connection);
                throw mapSql(e);
            }
        } catch (SQLException e) {
            throw new ApiException(503, PluginErrorCode.PLUGIN_DB_CONNECTION_UNAVAILABLE,
                    "Plugin database connection is unavailable");
        }

        int totalExpired = 0;
        for (ScopeKey scope : scopes) {
            totalExpired += expireDue(scope.tenantId(), scope.pluginKey());
        }
        return totalExpired;
    }

    private void recordIssue(String pluginKey, String status, long startNanos) {
        if (metrics != null) {
            metrics.recordConnectionIssue(pluginKey, status, System.nanoTime() - startNanos);
        }
    }

    public CredentialPage list(UUID tenantId, String pluginKey, String status, int page, int size,
                               String sort) {
        requireTenantAndPlugin(tenantId, pluginKey);
        if (page < 0 || size <= 0 || size > 200) {
            throw new ApiException(400, PluginErrorCode.PLUGIN_DB_REQUEST_INVALID,
                    "page must be >= 0 and size must be between 1 and 200");
        }
        String statusFilter = normalizeStatus(status);
        String order = orderBy(sort);
        try (Connection connection = openAppConnection()) {
            applyTenant(connection, tenantId);
            long total;
            try (PreparedStatement statement = connection.prepareStatement(
                    "SELECT count(*) FROM core_meta.plugin_db_credential"
                            + " WHERE tenant_id = ? AND plugin_key = ?"
                            + (statusFilter != null ? " AND status = ?" : ""))) {
                statement.setObject(1, tenantId);
                statement.setString(2, pluginKey);
                if (statusFilter != null) {
                    statement.setString(3, statusFilter);
                }
                try (ResultSet rows = statement.executeQuery()) {
                    rows.next();
                    total = rows.getLong(1);
                }
            }
            List<PluginDbCredentialListItem> items = new ArrayList<>();
            try (PreparedStatement statement = connection.prepareStatement("""
                    SELECT id, tenant_id, plugin_key, role_name, schema_name, generation, status,
                           issued_at, expires_at, last_used_at, revoked_at, revoke_reason
                      FROM core_meta.plugin_db_credential
                     WHERE tenant_id = ? AND plugin_key = ?
                    """ + (statusFilter != null ? " AND status = ?" : "")
                    + " ORDER BY " + order + " LIMIT ? OFFSET ?")) {
                int index = 1;
                statement.setObject(index++, tenantId);
                statement.setString(index++, pluginKey);
                if (statusFilter != null) {
                    statement.setString(index++, statusFilter);
                }
                statement.setInt(index++, size);
                statement.setLong(index, (long) page * size);
                try (ResultSet rows = statement.executeQuery()) {
                    while (rows.next()) {
                        items.add(new PluginDbCredentialListItem(
                                (UUID) rows.getObject(1), (UUID) rows.getObject(2),
                                rows.getString(3), rows.getString(4), rows.getString(5),
                                rows.getInt(6),
                                PluginDbSettingsStatus.APPLIED,
                                PluginDbCredentialStatus.valueOf(rows.getString(7)),
                                instant(rows.getTimestamp(8)), instant(rows.getTimestamp(9)),
                                instant(rows.getTimestamp(10)), instant(rows.getTimestamp(11)),
                                rows.getString(12)));
                    }
                }
            }
            return new CredentialPage(items, page, size, total);
        } catch (SQLException e) {
            throw new ApiException(503, PluginErrorCode.PLUGIN_DB_CONNECTION_UNAVAILABLE,
                    "Plugin database connection is unavailable");
        }
    }

    /** Tenant-visible status; never contains a password, secret ref or host. */
    public PluginDbConnectionStatus status(UUID tenantId, String pluginKey) {
        requireTenantAndPlugin(tenantId, pluginKey);
        try (Connection connection = openAppConnection()) {
            applyTenant(connection, tenantId);
            PluginDataAccessMode mode = PluginDataAccessMode.GATEWAY;
            try (PreparedStatement statement = connection.prepareStatement("""
                    SELECT data_access_mode FROM public.tenant_plugins
                     WHERE tenant_id = ? AND plugin_key = ?
                    """)) {
                statement.setObject(1, tenantId);
                statement.setString(2, pluginKey);
                try (ResultSet rows = statement.executeQuery()) {
                    if (!rows.next()) {
                        throw new ApiException(403, PluginErrorCode.PLUGIN_DB_PLUGIN_NOT_ACTIVE,
                                "Plugin is not active for this tenant", Map.of("plugin_key", pluginKey));
                    }
                    String value = rows.getString(1);
                    if (value != null) {
                        mode = PluginDataAccessMode.valueOf(value);
                    }
                }
            }
            CredentialRow latest = latestCredential(connection, tenantId, pluginKey);
            Binding binding = bindingByRole(connection,
                    latest != null ? latest.roleName() : null);
            PluginDbHealthSummary health = health(connection, tenantId, pluginKey);
            PluginDbBackupSummary backup = backup(connection, tenantId, pluginKey);
            return new PluginDbConnectionStatus(
                    tenantId, pluginKey, mode,
                    latest != null ? PluginDbCredentialStatus.valueOf(latest.status()) : null,
                    binding != null ? PluginDbSettingsStatus.valueOf(binding.settingsStatus()) : null,
                    latest != null ? latest.roleName() : null,
                    latest != null ? latest.generation() : 0,
                    latest != null ? latest.expiresAt() : null,
                    health,
                    health != null ? health.reportedAt() : null,
                    null,
                    backup);
        } catch (SQLException e) {
            throw new ApiException(503, PluginErrorCode.PLUGIN_DB_CONNECTION_UNAVAILABLE,
                    "Plugin database connection is unavailable");
        }
    }

    // ------------------------------------------------------------------
    // Activation / pending role creation
    // ------------------------------------------------------------------

    private PluginDbConnectionDescriptor activate(Connection connection, Binding binding,
                                                  String actor, UUID previousCredentialId,
                                                  PluginDbConnectionPurpose purpose) {
        Policy policy = policy(connection, binding.tenantId(), binding.pluginKey());
        CredentialRow existing = credentialByRoleForUpdate(connection, binding.roleName());
        UUID credentialId;
        int generation = generationOf(binding.roleName());
        Instant expiresAt;
        SecretString password;
        if (existing != null) {
            credentialId = existing.id();
            expiresAt = existing.expiresAt();
            password = secretStore.get(connection, binding.tenantId(), existing.secretRef())
                    .orElseThrow(() -> new ApiException(503,
                            PluginErrorCode.PLUGIN_DB_SECRET_UNAVAILABLE,
                            "Credential secret is unavailable"));
            updateCredentialStatus(connection, credentialId, PluginDbCredentialStatus.ACTIVE, null);
        } else {
            credentialId = UUID.randomUUID();
            generation = generationOf(binding.roleName());
            expiresAt = Instant.now().plusSeconds(policy.ttlSeconds());
            password = SecretString.of(randomPassword());
            String role = binding.roleName();
            String schema = binding.schemaName();
            String secretRef = SecretStore.credentialReference(credentialId);
            insertCredential(connection, credentialId, binding.tenantId(), binding.pluginKey(),
                    role, schema, generation, PluginDbCredentialStatus.ACTIVE, secretRef,
                    fingerprint.compute(password), Instant.now(), expiresAt, actor);
            secretStore.put(connection, binding.tenantId(), secretRef, password);
        }
        activateRole(connection, binding.roleName(), password.value(),
                expiresAt.plusSeconds(graceSeconds));
        updateBindingActive(connection, binding.roleName(), credentialId,
                expiresAt.plusSeconds(graceSeconds));
        PluginDbCredentialAction action = existing != null
                ? PluginDbCredentialAction.ROTATE : PluginDbCredentialAction.ISSUE;
        audit(connection, binding.tenantId(), binding.pluginKey(), credentialId, generation,
                action, actor, detail(previousCredentialId != null
                        ? Map.of("previous_credential_id", previousCredentialId.toString(),
                                "generation", generation)
                        : Map.of("generation", generation)));
        CredentialRow row = new CredentialRow(credentialId, binding.roleName(),
                binding.schemaName(), generation, PluginDbCredentialStatus.ACTIVE.name(),
                SecretStore.credentialReference(credentialId), expiresAt, null, null, Instant.now());
        return buildDescriptor(connection, binding.tenantId(), binding.pluginKey(), row,
                password.value(), policy, purpose);
    }

    private Binding createPendingRole(Connection connection, UUID tenantId, String pluginKey,
                                      String schema, Policy policy, int generation, String actor) {
        Instant now = Instant.now();
        Instant expiresAt = now.plusSeconds(policy.ttlSeconds());
        Instant validUntil = expiresAt.plusSeconds(graceSeconds);
        String role = roleName(tenantId, pluginKey, generation);
        insertPendingBinding(connection, tenantId, pluginKey, schema, role, validUntil);
        createRole(connection, tenantId, pluginKey, schema, role, policy, validUntil);
        audit(connection, tenantId, pluginKey, null, generation,
                PluginDbCredentialAction.CONTROL_ROLE_USED, actor,
                detail(Map.of("role", role, "schema", schema)));
        return new Binding(role, tenantId, pluginKey, schema, null, "PENDING",
                PluginDbSettingsStatus.PENDING_DBA.name(), now, validUntil);
    }

    private void insertPendingBinding(Connection connection, UUID tenantId, String pluginKey,
                                      String schema, String role, Instant validUntil) {
        try (PreparedStatement statement = connection.prepareStatement("""
                INSERT INTO core_meta.plugin_db_role_binding
                    (role_name, tenant_id, plugin_key, schema_name, credential_id, status,
                     settings_status, valid_until)
                VALUES (?, ?, ?, ?, NULL, 'PENDING', 'PENDING_DBA', ?)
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

    private void createRole(Connection connection, UUID tenantId, String pluginKey, String schema,
                            String role, Policy policy, Instant validUntil) {
        String reader = readerRole(tenantId);
        try {
            execute(connection, "SET LOCAL ROLE " + quoteIdent(controlRole));
            execute(connection, "CREATE ROLE " + quoteIdent(role)
                    + " NOLOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE INHERIT"
                    + " CONNECTION LIMIT " + Math.max(1, policy.maxConnections())
                    + " VALID UNTIL " + quoteLiteral(validUntil.toString()));
            execute(connection, "GRANT " + quoteIdent(schema + "_app") + " TO " + quoteIdent(role));
            execute(connection, "GRANT " + quoteIdent(reader) + " TO " + quoteIdent(role));
            execute(connection, "ALTER ROLE " + quoteIdent(role)
                    + " SET search_path = " + schema + ", pg_catalog");
            execute(connection, "ALTER ROLE " + quoteIdent(role)
                    + " SET statement_timeout = " + quoteLiteral(policy.statementTimeoutMs() + "ms"));
            execute(connection, "ALTER ROLE " + quoteIdent(role)
                    + " SET lock_timeout = " + quoteLiteral(policy.lockTimeoutMs() + "ms"));
            execute(connection, "ALTER ROLE " + quoteIdent(role)
                    + " SET idle_in_transaction_session_timeout = "
                    + quoteLiteral(policy.idleTimeoutMs() + "ms"));
            execute(connection, "ALTER ROLE " + quoteIdent(role)
                    + " SET application_name = " + quoteLiteral(applicationName(tenantId, pluginKey)));
        } catch (SQLException e) {
            throw mapSql(e);
        } finally {
            try {
                execute(connection, "RESET ROLE");
            } catch (SQLException e) {
                throw mapSql(e);
            }
        }
    }

    private void activateRole(Connection connection, String role, String password,
                              Instant validUntil) {
        try {
            execute(connection, "SET LOCAL ROLE " + quoteIdent(controlRole));
            // The password literal is never logged by this service. It is sent
            // exactly once to PostgreSQL and is stored encrypted in Core.
            execute(connection, "ALTER ROLE " + quoteIdent(role)
                    + " LOGIN PASSWORD " + quoteLiteral(password)
                    + " VALID UNTIL " + quoteLiteral(validUntil.toString()));
        } catch (SQLException e) {
            throw mapSql(e);
        } finally {
            try {
                execute(connection, "RESET ROLE");
            } catch (SQLException e) {
                throw mapSql(e);
            }
        }
    }

    private void alterRoleValidity(Connection connection, String role, Instant validUntil) {
        try {
            execute(connection, "SET LOCAL ROLE " + quoteIdent(controlRole));
            execute(connection, "ALTER ROLE " + quoteIdent(role)
                    + " VALID UNTIL " + quoteLiteral(validUntil.toString()));
        } catch (SQLException e) {
            throw mapSql(e);
        } finally {
            try {
                execute(connection, "RESET ROLE");
            } catch (SQLException e) {
                throw mapSql(e);
            }
        }
    }

    private void terminateAndExpireRole(Connection connection, String role) {
        try {
            execute(connection, "SET LOCAL ROLE " + quoteIdent(controlRole));
            // Revoke/expire is terminal: block login immediately (VALID UNTIL is
            // also enforced by scram) and terminate any still-open session.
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
        } catch (SQLException e) {
            throw mapSql(e);
        } finally {
            try {
                execute(connection, "RESET ROLE");
            } catch (SQLException e) {
                throw mapSql(e);
            }
        }
    }

    // ------------------------------------------------------------------
    // Preflight
    // ------------------------------------------------------------------

    private void assertPreflight(Connection connection, UUID tenantId, String pluginKey,
                                 String schema) {
        RoleInfo control = role(connection, controlRole);
        if (control == null || !control.createRole() || control.canLogin()) {
            throw provisionerNotReady("openerp_control role is not configured");
        }
        RoleInfo provisioner = role(connection, provisionerRole);
        if (provisioner == null || !provisioner.canLogin() || provisioner.superuser()
                || provisioner.bypassRls() || provisioner.createDb() || provisioner.createRole()) {
            throw provisionerNotReady("provisioner role attributes are invalid");
        }
        RoleInfo migrator = role(connection, migratorRole);
        if (migrator == null || migrator.canLogin()) {
            throw provisionerNotReady("openerp_migrator role is missing or can login");
        }
        if (!hasRole(connection, provisionerRole, migratorRole, "SET")) {
            throw provisionerNotReady("provisioner lacks SET membership on openerp_migrator");
        }
        if (!hasSetting(connection, provisionerRole, "log_statement", "ddl")
                || !hasSetting(connection, provisionerRole, "log_parameter_max_length", "0")
                || !hasSetting(connection, provisionerRole, "log_min_duration_statement", "-1")
                || !hasSetting(connection, provisionerRole, "search_path", "pg_catalog")) {
            throw provisionerNotReady("provisioner DBA settings are incomplete");
        }
        String sessionUser = currentUser(connection);
        RoleInfo session = role(connection, sessionUser);
        if (session == null || (!session.superuser()
                && !hasRole(connection, sessionUser, controlRole, "SET"))) {
            throw provisionerNotReady("session identity cannot SET ROLE openerp_control");
        }
        DedicatedTarget dedicated = resolveDedicatedTarget(connection, tenantId);
        if (dedicated != null) {
            if (!dedicatedSchemaExists(dedicated.jdbcUrl(), schema)) {
                throw provisionerNotReady("dedicated plugin schema " + schema + " does not exist");
            }
        } else if (!schemaExists(connection, schema)) {
            throw provisionerNotReady("plugin schema " + schema + " does not exist");
        }
        String appRole = schema + "_app";
        String reader = readerRole(tenantId);
        if (role(connection, appRole) == null || role(connection, reader) == null) {
            throw provisionerNotReady("plugin runtime roles are missing");
        }
        Membership appMembership = membership(connection, appRole, controlRole);
        if (appMembership == null || !appMembership.adminOption()
                || appMembership.inheritOption()) {
            throw provisionerNotReady("openerp_control lacks admin membership on " + appRole);
        }
        Membership readerMembership = membership(connection, reader, controlRole);
        if (readerMembership == null || !readerMembership.adminOption()
                || readerMembership.inheritOption()) {
            throw provisionerNotReady(
                    "openerp_control lacks admin membership on " + reader);
        }
    }

    private ApiException provisionerNotReady(String check) {
        return new ApiException(503, PluginErrorCode.PLUGIN_DB_PROVISIONER_NOT_READY,
                "Plugin database provisioner is not ready", Map.of(
                        "role", provisionerRole, "check", check));
    }

    // ------------------------------------------------------------------
    // Descriptor / endpoints
    // ------------------------------------------------------------------

    private PluginDbConnectionDescriptor descriptor(Connection connection, UUID tenantId,
                                                    String pluginKey, CredentialRow row,
                                                    String actor,
                                                    PluginDbConnectionPurpose purpose) {
        Policy policy = policy(connection, tenantId, pluginKey);
        SecretString password = secretStore.get(connection, tenantId, row.secretRef())
                .orElseThrow(() -> new ApiException(503,
                        PluginErrorCode.PLUGIN_DB_SECRET_UNAVAILABLE,
                        "Credential secret is unavailable"));
        return buildDescriptor(connection, tenantId, pluginKey, row, password.value(), policy,
                purpose != null ? purpose : PluginDbConnectionPurpose.READ_WRITE);
    }

    private PluginDbConnectionDescriptor buildDescriptor(Connection connection, UUID tenantId,
                                                         String pluginKey, CredentialRow row,
                                                         String password, Policy policy,
                                                         PluginDbConnectionPurpose purpose) {
        DedicatedTarget dedicated = resolveDedicatedTarget(connection, tenantId);
        EndpointDefaults primaryTarget = dedicated != null
                ? dedicated.endpoint()
                : resolveSharedPrimaryEndpoint();
        String applicationName = applicationName(tenantId, pluginKey);
        PluginDbEndpoint primary = new PluginDbEndpoint(primaryTarget.host(), primaryTarget.port(),
                primaryTarget.database(), sslMode, row.roleName(), SecretString.of(password),
                "application_name=" + applicationName);
        PluginDbEndpoint replicaEndpoint = null;
        if (dedicated != null) {
            // DES-ARCH-S21-001 §4.3: DEDICATED tenants never share the shared-tier replica.
            if (policy.readReplicaEnabled() && policy.strictReplica()
                    && purpose == PluginDbConnectionPurpose.READ_ONLY) {
                throw replicaUnavailable(pluginKey, "dedicated_replica_not_configured");
            }
        } else if (policy.readReplicaEnabled()) {
            String replica = replicaHost != null ? replicaHost.orElse("") : "";
            if (replica.isBlank()) {
                if (policy.strictReplica()) {
                    throw replicaUnavailable(pluginKey, "replica_not_configured");
                }
            } else {
                int port = replicaPort > 0 ? replicaPort : 5433;
                String database = replicaDatabase != null ? replicaDatabase.orElse("") : "";
                if (database.isBlank()) {
                    database = primaryTarget.database();
                }
                if (isTcpReachable(replica, port, replicaConnectTimeoutMs)) {
                    replicaEndpoint = new PluginDbEndpoint(replica, port, database, replicaSslMode,
                            row.roleName(), SecretString.of(password),
                            "application_name=" + applicationName);
                } else if (policy.strictReplica()) {
                    throw replicaUnavailable(pluginKey, "replica_unreachable");
                } else {
                    LOG.warnf("Plugin DB replica %s:%d unreachable; falling back to primary for %s/%s",
                            replica, port, tenantId, pluginKey);
                }
            }
        }
        return new PluginDbConnectionDescriptor("1.0", row.id(), tenantId, pluginKey,
                row.schemaName(), row.roleName(), row.generation(),
                PluginDbSettingsStatus.APPLIED, row.expiresAt(), primary, replicaEndpoint,
                new PluginDbSessionSettings(schemaName(tenantId, pluginKey) + ", pg_catalog",
                        policy.statementTimeoutMs(), policy.idleTimeoutMs(),
                        policy.lockTimeoutMs(), applicationName),
                new PluginDbLimits(policy.maxPoolSize(), policy.maxRows(),
                        policy.readAfterWriteWindowMs()));
    }

    private EndpointDefaults resolveSharedPrimaryEndpoint() {
        EndpointDefaults defaults = endpointDefaults();
        if (pgbouncerEnabled) {
            String host = (pgbouncerHost == null || pgbouncerHost.isBlank())
                    ? defaults.host() : pgbouncerHost.trim();
            int port = pgbouncerPort > 0 ? pgbouncerPort : 6432;
            return new EndpointDefaults(host, port, defaults.database());
        }
        return defaults;
    }

    private DedicatedTarget resolveDedicatedTarget(Connection connection, UUID tenantId) {
        Savepoint savepoint = null;
        try {
            if (!connection.getAutoCommit()) {
                savepoint = connection.setSavepoint("s21_dedicated_lookup");
            }
            try (PreparedStatement statement = connection.prepareStatement("""
                    SELECT tier, jdbc_url, status
                      FROM public.tenant_database_registry
                     WHERE tenant_id = ?
                    """)) {
                statement.setObject(1, tenantId);
                try (ResultSet rows = statement.executeQuery()) {
                    if (!rows.next()) {
                        return null;
                    }
                    String tier = rows.getString(1);
                    if (!"DEDICATED".equalsIgnoreCase(tier)) {
                        return null;
                    }
                    String dedicatedUrl = rows.getString(2);
                    String status = rows.getString(3);
                    if (!"ACTIVE".equalsIgnoreCase(status)
                            || dedicatedUrl == null || dedicatedUrl.isBlank()) {
                        throw new ApiException(503, PluginErrorCode.PLUGIN_DB_CONNECTION_UNAVAILABLE,
                                "Dedicated tenant database is unavailable",
                                Map.of("tenant_id", tenantId.toString(),
                                        "reason", "PLUGIN_DB_DEDICATED_UNAVAILABLE",
                                        "status", status == null ? "UNKNOWN" : status));
                    }
                    EndpointDefaults parsed = parseJdbcEndpoint(dedicatedUrl);
                    if (parsed == null) {
                        throw new ApiException(503, PluginErrorCode.PLUGIN_DB_CONNECTION_UNAVAILABLE,
                                "Dedicated tenant database JDBC URL is invalid",
                                Map.of("tenant_id", tenantId.toString(),
                                        "reason", "PLUGIN_DB_DEDICATED_UNAVAILABLE"));
                    }
                    return new DedicatedTarget(dedicatedUrl, parsed);
                }
            }
        } catch (SQLException e) {
            if (savepoint != null) {
                try {
                    connection.rollback(savepoint);
                } catch (SQLException ignored) {
                    // best effort
                }
            }
            if ("42P01".equals(e.getSQLState())) {
                // Minimal schema without tenant_database_registry: SHARED tier.
                return null;
            }
            throw mapSql(e);
        }
    }

    private boolean dedicatedSchemaExists(String dedicatedJdbcUrl, String schema) {
        String user = datasourceUsername.orElse("");
        if (user.isBlank()) {
            throw new ApiException(503, PluginErrorCode.PLUGIN_DB_CONNECTION_UNAVAILABLE,
                    "Dedicated tenant database identity is not configured",
                    Map.of("reason", "PLUGIN_DB_DEDICATED_UNAVAILABLE"));
        }
        try (Connection dedicated = DriverManager.getConnection(dedicatedJdbcUrl, user,
                datasourcePassword.orElse(""))) {
            return schemaExists(dedicated, schema);
        } catch (SQLException e) {
            throw new ApiException(503, PluginErrorCode.PLUGIN_DB_CONNECTION_UNAVAILABLE,
                    "Dedicated tenant database is unreachable",
                    Map.of("reason", "PLUGIN_DB_DEDICATED_UNAVAILABLE"));
        }
    }

    private EndpointDefaults parseJdbcEndpoint(String url) {
        try {
            String raw = url.startsWith("jdbc:") ? url.substring("jdbc:".length()) : url;
            URI uri = URI.create(raw);
            String host = uri.getHost();
            int port = uri.getPort() > 0 ? uri.getPort() : 5432;
            String path = uri.getPath();
            String database = path != null && path.length() > 1 ? path.substring(1) : "";
            if (host == null || host.isBlank() || database.isBlank()) {
                return null;
            }
            return new EndpointDefaults(host, port, database);
        } catch (RuntimeException e) {
            return null;
        }
    }

    private boolean isTcpReachable(String host, int port, int timeoutMs) {
        int effectiveTimeout = Math.max(200, Math.min(timeoutMs > 0 ? timeoutMs : 2000, 10_000));
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), effectiveTimeout);
            return true;
        } catch (IOException | RuntimeException e) {
            return false;
        }
    }

    private ApiException replicaUnavailable(String pluginKey, String reason) {
        return new ApiException(503, PluginErrorCode.PLUGIN_DB_REPLICA_UNAVAILABLE,
                "Plugin database read replica is unavailable",
                Map.of("plugin_key", pluginKey, "strict_replica", true, "reason", reason));
    }

    private EndpointDefaults endpointDefaults() {
        String host = configuredHost.orElse("");
        int port = configuredPort;
        String database = configuredDatabase.orElse("");
        try {
            String raw = jdbcUrl.startsWith("jdbc:") ? jdbcUrl.substring("jdbc:".length()) : jdbcUrl;
            URI uri = URI.create(raw);
            if (host.isBlank()) {
                host = uri.getHost();
            }
            if (port <= 0) {
                port = uri.getPort() > 0 ? uri.getPort() : 5432;
            }
            if (database.isBlank()) {
                String path = uri.getPath();
                database = path != null && path.length() > 1 ? path.substring(1) : "openerp";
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

    // ------------------------------------------------------------------
    // Queries
    // ------------------------------------------------------------------

    private void assertPluginActive(Connection connection, UUID tenantId, String pluginKey) {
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

    private Policy policy(Connection connection, UUID tenantId, String pluginKey) {
        try (PreparedStatement statement = connection.prepareStatement("""
                SELECT credential_ttl_seconds, max_connections, max_pool_size,
                       statement_timeout_ms, lock_timeout_ms, idle_in_transaction_timeout_ms,
                       max_rows, read_after_write_window_ms, read_replica_enabled, strict_replica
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
                    return new Policy(DEFAULT_TTL_SECONDS, DEFAULT_MAX_CONNECTIONS,
                            DEFAULT_MAX_POOL_SIZE, DEFAULT_STATEMENT_TIMEOUT_MS,
                            DEFAULT_LOCK_TIMEOUT_MS, DEFAULT_IDLE_TIMEOUT_MS, DEFAULT_MAX_ROWS,
                            DEFAULT_READ_AFTER_WRITE_MS, false, false);
                }
                return new Policy(rows.getInt(1), rows.getInt(2), rows.getInt(3),
                        rows.getInt(4), rows.getInt(5), rows.getInt(6), rows.getInt(7),
                        rows.getInt(8), rows.getBoolean(9), rows.getBoolean(10));
            }
        } catch (SQLException e) {
            throw mapSql(e);
        }
    }

    private Binding pendingBinding(Connection connection, UUID tenantId, String pluginKey) {
        try (PreparedStatement statement = connection.prepareStatement("""
                SELECT role_name, tenant_id, plugin_key, schema_name, credential_id, status,
                       settings_status, created_at, valid_until
                  FROM core_meta.plugin_db_role_binding
                 WHERE tenant_id = ? AND plugin_key = ? AND status = 'PENDING'
                 ORDER BY created_at DESC
                 LIMIT 1
                 FOR UPDATE
                """)) {
            statement.setObject(1, tenantId);
            statement.setString(2, pluginKey);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next() ? bindingRow(rows) : null;
            }
        } catch (SQLException e) {
            throw mapSql(e);
        }
    }

    private Binding bindingByRole(Connection connection, String role) {
        if (role == null) {
            return null;
        }
        try (PreparedStatement statement = connection.prepareStatement("""
                SELECT role_name, tenant_id, plugin_key, schema_name, credential_id, status,
                       settings_status, created_at, valid_until
                  FROM core_meta.plugin_db_role_binding
                 WHERE role_name = ?
                """)) {
            statement.setString(1, role);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next() ? bindingRow(rows) : null;
            }
        } catch (SQLException e) {
            throw mapSql(e);
        }
    }

    private CredentialRow activeCredential(Connection connection, UUID tenantId, String pluginKey) {
        try (PreparedStatement statement = connection.prepareStatement("""
                SELECT id, role_name, schema_name, generation, status, secret_ref, expires_at,
                       revoked_at, revoke_reason, issued_at
                  FROM core_meta.plugin_db_credential
                 WHERE tenant_id = ? AND plugin_key = ? AND status = 'ACTIVE'
                   AND expires_at > now()
                 ORDER BY generation DESC
                 LIMIT 1
                 FOR UPDATE
                """)) {
            statement.setObject(1, tenantId);
            statement.setString(2, pluginKey);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next() ? credentialRow(rows) : null;
            }
        } catch (SQLException e) {
            throw mapSql(e);
        }
    }

    private CredentialRow latestActiveForUpdate(Connection connection, UUID tenantId,
                                                String pluginKey) {
        try (PreparedStatement statement = connection.prepareStatement("""
                SELECT id, role_name, schema_name, generation, status, secret_ref, expires_at,
                       revoked_at, revoke_reason, issued_at
                  FROM core_meta.plugin_db_credential
                 WHERE tenant_id = ? AND plugin_key = ?
                   AND status IN ('ACTIVE', 'ROTATING')
                 ORDER BY generation DESC
                 LIMIT 1
                 FOR UPDATE
                """)) {
            statement.setObject(1, tenantId);
            statement.setString(2, pluginKey);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next() ? credentialRow(rows) : null;
            }
        } catch (SQLException e) {
            throw mapSql(e);
        }
    }

    private CredentialRow latestCredential(Connection connection, UUID tenantId, String pluginKey) {
        try (PreparedStatement statement = connection.prepareStatement("""
                SELECT id, role_name, schema_name, generation, status, secret_ref, expires_at,
                       revoked_at, revoke_reason, issued_at
                  FROM core_meta.plugin_db_credential
                 WHERE tenant_id = ? AND plugin_key = ?
                 ORDER BY generation DESC
                 LIMIT 1
                """)) {
            statement.setObject(1, tenantId);
            statement.setString(2, pluginKey);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next() ? credentialRow(rows) : null;
            }
        } catch (SQLException e) {
            throw mapSql(e);
        }
    }

    private CredentialRow credentialForUpdate(Connection connection, UUID tenantId,
                                              String pluginKey, UUID credentialId) {
        try (PreparedStatement statement = connection.prepareStatement("""
                SELECT id, role_name, schema_name, generation, status, secret_ref, expires_at,
                       revoked_at, revoke_reason, issued_at
                  FROM core_meta.plugin_db_credential
                 WHERE id = ? AND tenant_id = ? AND plugin_key = ?
                 FOR UPDATE
                """)) {
            statement.setObject(1, credentialId);
            statement.setObject(2, tenantId);
            statement.setString(3, pluginKey);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next() ? credentialRow(rows) : null;
            }
        } catch (SQLException e) {
            throw mapSql(e);
        }
    }

    private CredentialRow credentialByRoleForUpdate(Connection connection, String role) {
        try (PreparedStatement statement = connection.prepareStatement("""
                SELECT id, role_name, schema_name, generation, status, secret_ref, expires_at,
                       revoked_at, revoke_reason, issued_at
                  FROM core_meta.plugin_db_credential
                 WHERE role_name = ?
                 FOR UPDATE
                """)) {
            statement.setString(1, role);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next() ? credentialRow(rows) : null;
            }
        } catch (SQLException e) {
            throw mapSql(e);
        }
    }

    private PluginDbHealthSummary health(Connection connection, UUID tenantId, String pluginKey) {
        try (PreparedStatement statement = connection.prepareStatement("""
                SELECT status, reported_at, stale_after
                  FROM core_meta.plugin_db_health
                 WHERE tenant_id = ? AND plugin_key = ?
                """)) {
            statement.setObject(1, tenantId);
            statement.setString(2, pluginKey);
            try (ResultSet rows = statement.executeQuery()) {
                if (!rows.next()) {
                    return new PluginDbHealthSummary(PluginDbHealthStatus.UNKNOWN, null, null, true);
                }
                Instant staleAfter = instant(rows.getTimestamp(3));
                return new PluginDbHealthSummary(PluginDbHealthStatus.valueOf(rows.getString(1)),
                        instant(rows.getTimestamp(2)), staleAfter,
                        staleAfter == null || !staleAfter.isAfter(Instant.now()));
            }
        } catch (SQLException e) {
            throw mapSql(e);
        }
    }

    private PluginDbBackupSummary backup(Connection connection, UUID tenantId, String pluginKey) {
        try (PreparedStatement statement = connection.prepareStatement("""
                SELECT last_backup_id, last_backup_at, last_backup_status, backup_age_hours,
                       last_restore_drill_at, restore_drill_status
                  FROM core_meta.plugin_db_health
                 WHERE tenant_id = ? AND plugin_key = ?
                """)) {
            statement.setObject(1, tenantId);
            statement.setString(2, pluginKey);
            try (ResultSet rows = statement.executeQuery()) {
                if (!rows.next()) {
                    return null;
                }
                return new PluginDbBackupSummary((UUID) rows.getObject(1),
                        instant(rows.getTimestamp(2)),
                        enumOrNull(PluginDbBackupStatus.class, rows.getString(3)),
                        rows.getBigDecimal(4), instant(rows.getTimestamp(5)),
                        enumOrNull(PluginDbRestoreTestStatus.class, rows.getString(6)));
            }
        } catch (SQLException e) {
            throw mapSql(e);
        }
    }

    // ------------------------------------------------------------------
    // Mutations
    // ------------------------------------------------------------------

    private void insertCredential(Connection connection, UUID credentialId, UUID tenantId,
                                  String pluginKey, String role, String schema, int generation,
                                  PluginDbCredentialStatus status, String secretRef,
                                  String secretFingerprint, Instant issuedAt, Instant expiresAt,
                                  String createdBy) {
        try (PreparedStatement statement = connection.prepareStatement("""
                INSERT INTO core_meta.plugin_db_credential
                    (id, tenant_id, plugin_key, role_name, schema_name, generation, status,
                     secret_ref, secret_fingerprint, issued_at, expires_at, created_by)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """)) {
            statement.setObject(1, credentialId);
            statement.setObject(2, tenantId);
            statement.setString(3, pluginKey);
            statement.setString(4, role);
            statement.setString(5, schema);
            statement.setInt(6, generation);
            statement.setString(7, status.name());
            statement.setString(8, secretRef);
            statement.setString(9, secretFingerprint);
            statement.setTimestamp(10, Timestamp.from(issuedAt));
            statement.setTimestamp(11, Timestamp.from(expiresAt));
            statement.setString(12, createdBy);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw mapSql(e);
        }
    }

    private void updateCredentialStatus(Connection connection, UUID credentialId,
                                        PluginDbCredentialStatus status, String revokeReason) {
        try (PreparedStatement statement = connection.prepareStatement("""
                UPDATE core_meta.plugin_db_credential
                   SET status = ?,
                       revoked_at = CASE WHEN ? = 'REVOKED' OR ? = 'EXPIRED' THEN now()
                                         ELSE revoked_at END,
                       revoke_reason = COALESCE(?, revoke_reason)
                 WHERE id = ?
                """)) {
            statement.setString(1, status.name());
            statement.setString(2, status.name());
            statement.setString(3, status.name());
            statement.setString(4, revokeReason);
            statement.setObject(5, credentialId);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw mapSql(e);
        }
    }

    private void updateCredentialRevoked(Connection connection, UUID credentialId,
                                         Instant revokedAt, String reason) {
        try (PreparedStatement statement = connection.prepareStatement("""
                UPDATE core_meta.plugin_db_credential
                   SET status = 'REVOKED', revoked_at = ?, revoke_reason = ?
                 WHERE id = ?
                """)) {
            statement.setTimestamp(1, Timestamp.from(revokedAt));
            statement.setString(2, reason);
            statement.setObject(3, credentialId);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw mapSql(e);
        }
    }

    private void markRotating(Connection connection, UUID credentialId) {
        try (PreparedStatement statement = connection.prepareStatement("""
                UPDATE core_meta.plugin_db_credential
                   SET status = 'ROTATING'
                 WHERE id = ?
                """)) {
            statement.setObject(1, credentialId);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw mapSql(e);
        }
    }

    private void updateBindingActive(Connection connection, String role, UUID credentialId,
                                     Instant validUntil) {
        try (PreparedStatement statement = connection.prepareStatement("""
                UPDATE core_meta.plugin_db_role_binding
                   SET status = 'ACTIVE', credential_id = ?, valid_until = ?,
                       settings_status = 'APPLIED',
                       settings_applied_at = COALESCE(settings_applied_at, now())
                 WHERE role_name = ?
                """)) {
            statement.setObject(1, credentialId);
            statement.setTimestamp(2, Timestamp.from(validUntil));
            statement.setString(3, role);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw mapSql(e);
        }
    }

    private void setBindingValidity(Connection connection, String role, Instant validUntil) {
        try (PreparedStatement statement = connection.prepareStatement("""
                UPDATE core_meta.plugin_db_role_binding
                   SET valid_until = ?
                 WHERE role_name = ?
                """)) {
            statement.setTimestamp(1, Timestamp.from(validUntil));
            statement.setString(2, role);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw mapSql(e);
        }
    }

    private void updateBindingRevoked(Connection connection, String role, Instant revokedAt) {
        try (PreparedStatement statement = connection.prepareStatement("""
                UPDATE core_meta.plugin_db_role_binding
                   SET status = 'REVOKED', revoked_at = ?
                 WHERE role_name = ?
                """)) {
            statement.setTimestamp(1, Timestamp.from(revokedAt));
            statement.setString(2, role);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw mapSql(e);
        }
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private int nextGeneration(Connection connection, UUID tenantId, String pluginKey) {
        int max = 0;
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT coalesce(max(generation), 0) FROM core_meta.plugin_db_credential"
                        + " WHERE tenant_id = ? AND plugin_key = ?")) {
            statement.setObject(1, tenantId);
            statement.setString(2, pluginKey);
            try (ResultSet rows = statement.executeQuery()) {
                rows.next();
                max = rows.getInt(1);
            }
        } catch (SQLException e) {
            throw mapSql(e);
        }
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT role_name FROM core_meta.plugin_db_role_binding"
                        + " WHERE tenant_id = ? AND plugin_key = ?")) {
            statement.setObject(1, tenantId);
            statement.setString(2, pluginKey);
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    Matcher matcher = ROLE_GENERATION.matcher(rows.getString(1));
                    if (matcher.matches()) {
                        max = Math.max(max, Integer.parseInt(matcher.group(1)));
                    }
                }
            }
        } catch (SQLException e) {
            throw mapSql(e);
        }
        return max + 1;
    }

    private String schemaName(UUID tenantId, String pluginKey) {
        String suffix = tenantId.toString().replace("-", "").substring(0, 8);
        String sanitized = pluginKey.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "_");
        if (sanitized.length() > 40) {
            sanitized = sanitized.substring(0, 40);
        }
        return schemaPrefix + suffix + "_" + sanitized;
    }

    private String roleName(UUID tenantId, String pluginKey, int generation) {
        String tenantSuffix = tenantId.toString().replace("-", "").substring(0, 8);
        String pluginHash = pluginHash(pluginKey);
        return String.format(Locale.ROOT, "pdb_%s_%s_g%08d", tenantSuffix, pluginHash, generation);
    }

    private String readerRole(UUID tenantId) {
        return schemaPrefix + tenantId.toString().replace("-", "").substring(0, 8) + "_reader";
    }

    private String pluginHash(String pluginKey) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(
                    digest.digest(pluginKey.toLowerCase(Locale.ROOT)
                            .getBytes(StandardCharsets.UTF_8))).substring(0, 8);
        } catch (Exception e) {
            throw new IllegalStateException("Cannot hash the plugin key", e);
        }
    }

    private int generationOf(String role) {
        Matcher matcher = ROLE_GENERATION.matcher(role);
        if (!matcher.matches()) {
            throw new ApiException(500, PluginErrorCode.PLUGIN_DB_INTERNAL_ERROR,
                    "Credential role generation is invalid");
        }
        return Integer.parseInt(matcher.group(1));
    }

    private String applicationName(UUID tenantId, String pluginKey) {
        return "openerp:" + tenantId.toString().replace("-", "").substring(0, 8)
                + ":" + pluginKey;
    }

    private String randomPassword() {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private Connection openAppConnection() throws SQLException {
        String user = datasourceUsername.orElse("");
        if (user.isBlank()) {
            throw new ApiException(503, PluginErrorCode.PLUGIN_DB_CONNECTION_UNAVAILABLE,
                    "Plugin database identity is not configured");
        }
        return DriverManager.getConnection(jdbcUrl, user, datasourcePassword.orElse(""));
    }

    private void applyTenant(Connection connection, UUID tenantId) {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT set_config('app.current_tenant_id', ?, true)")) {
            statement.setString(1, tenantId.toString());
            statement.execute();
        } catch (SQLException e) {
            throw mapSql(e);
        }
    }

    private RoleInfo role(Connection connection, String role) {
        try (PreparedStatement statement = connection.prepareStatement("""
                SELECT rolcanlogin, rolsuper, rolbypassrls, rolcreatedb, rolcreaterole
                  FROM pg_roles WHERE rolname = ?
                """)) {
            statement.setString(1, role);
            try (ResultSet rows = statement.executeQuery()) {
                if (!rows.next()) {
                    return null;
                }
                return new RoleInfo(rows.getBoolean(1), rows.getBoolean(2), rows.getBoolean(3),
                        rows.getBoolean(4), rows.getBoolean(5));
            }
        } catch (SQLException e) {
            throw mapSql(e);
        }
    }

    private boolean hasRole(Connection connection, String member, String role, String mode) {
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

    private boolean hasSetting(Connection connection, String role, String key, String expected) {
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

    private Membership membership(Connection connection, String granted, String member) {
        try (PreparedStatement statement = connection.prepareStatement("""
                SELECT m.admin_option, m.inherit_option, m.set_option
                  FROM pg_auth_members m
                  JOIN pg_roles g ON g.oid = m.roleid
                  JOIN pg_roles u ON u.oid = m.member
                 WHERE g.rolname = ? AND u.rolname = ?
                """)) {
            statement.setString(1, granted);
            statement.setString(2, member);
            try (ResultSet rows = statement.executeQuery()) {
                if (!rows.next()) {
                    return null;
                }
                return new Membership(rows.getBoolean(1), rows.getBoolean(2), rows.getBoolean(3));
            }
        } catch (SQLException e) {
            throw mapSql(e);
        }
    }

    private boolean schemaExists(Connection connection, String schema) {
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

    private String currentUser(Connection connection) {
        try (Statement statement = connection.createStatement();
             ResultSet rows = statement.executeQuery("SELECT session_user")) {
            rows.next();
            return rows.getString(1);
        } catch (SQLException e) {
            throw mapSql(e);
        }
    }

    private void execute(Connection connection, String sql) throws SQLException {
        if (sql.contains("CREATE ROLE") || sql.contains("ALTER ROLE")
                || sql.contains("GRANT ")) {
            // Role/schema names are generated or validated identifiers; the
            // role password is always quoted with quoteLiteral and never logged.
            LOG.debug("Executing plugin DB role control statement");
        }
        try (Statement statement = connection.createStatement()) {
            statement.execute(sql);
        }
    }

    private ApiException settingsPending(Binding binding) {
        Instant deadline = binding.createdAt().plusSeconds(settingsDeadlineSeconds);
        return new ApiException(503, PluginErrorCode.PLUGIN_DB_LOG_SETTINGS_PENDING,
                "Plugin database role is waiting for DBA logging settings", Map.of(
                        "role", binding.roleName(),
                        "settings_deadline", deadline.toString()));
    }

    private void audit(Connection connection, UUID tenantId, String pluginKey, UUID credentialId,
                       Integer generation, PluginDbCredentialAction action, String actor,
                       String detailJson) {
        try (PreparedStatement statement = connection.prepareStatement("""
                INSERT INTO core_meta.plugin_db_audit
                    (tenant_id, plugin_key, credential_id, generation, action, actor, detail)
                VALUES (?, ?, ?, ?, ?, ?, CAST(? AS jsonb))
                """)) {
            statement.setObject(1, tenantId);
            statement.setString(2, pluginKey);
            if (credentialId != null) {
                statement.setObject(3, credentialId);
            } else {
                statement.setNull(3, java.sql.Types.OTHER);
            }
            if (generation != null) {
                statement.setInt(4, generation);
            } else {
                statement.setNull(4, java.sql.Types.INTEGER);
            }
            statement.setString(5, action.name());
            statement.setString(6, truncate(actor, 128));
            statement.setString(7, detailJson);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw mapSql(e);
        }
    }

    private void auditDenial(UUID tenantId, String pluginKey, String actor, ApiException error) {
        if (tenantId == null || pluginKey == null) {
            return;
        }
        PluginDbCredentialAction action;
        if (PluginErrorCode.PLUGIN_DB_PROVISIONER_NOT_READY.equals(error.getCode())) {
            action = PluginDbCredentialAction.PROVISIONER_NOT_READY;
        } else if (PluginErrorCode.PLUGIN_DB_LOG_SETTINGS_PENDING.equals(error.getCode())) {
            action = PluginDbCredentialAction.LOG_SETTINGS_PENDING;
        } else {
            action = PluginDbCredentialAction.DENY;
        }
        try (Connection connection = openAppConnection()) {
            connection.setAutoCommit(false);
            try {
                applyTenant(connection, tenantId);
                audit(connection, tenantId, pluginKey, null, null, action, actor,
                        detail(Map.of("error_code", error.getCode())));
                connection.commit();
            } catch (RuntimeException | SQLException e) {
                rollbackQuietly(connection);
                LOG.debugf("Denial audit failed for %s/%s: state=%s", tenantId, pluginKey,
                        e instanceof SQLException sql ? sql.getSQLState() : e.getClass().getSimpleName());
            }
        } catch (SQLException | RuntimeException e) {
            LOG.debugf("Denial audit connection failed for %s/%s", tenantId, pluginKey);
        }
    }

    private String detail(Map<String, Object> values) {
        try {
            return objectMapper.writeValueAsString(values);
        } catch (Exception e) {
            return "{}";
        }
    }

    private String normalizeStatus(String status) {
        if (status == null || status.isBlank()) {
            return null;
        }
        try {
            return PluginDbCredentialStatus.valueOf(status.trim().toUpperCase(Locale.ROOT)).name();
        } catch (IllegalArgumentException e) {
            throw new ApiException(400, PluginErrorCode.PLUGIN_DB_REQUEST_INVALID,
                    "Credential status filter is invalid");
        }
    }

    private String orderBy(String sort) {
        if (sort == null || sort.isBlank()) {
            return "generation DESC";
        }
        String[] parts = sort.split(",");
        String column = parts[0].trim().toLowerCase(Locale.ROOT);
        String direction = parts.length > 1 && "asc".equalsIgnoreCase(parts[1].trim())
                ? "ASC" : "DESC";
        return switch (column) {
            case "expires_at" -> "expires_at " + direction;
            case "issued_at" -> "issued_at " + direction;
            case "generation" -> "generation " + direction;
            default -> throw new ApiException(400, PluginErrorCode.PLUGIN_DB_REQUEST_INVALID,
                    "Credential sort field is invalid");
        };
    }

    private Binding bindingRow(ResultSet rows) throws SQLException {
        return new Binding(rows.getString(1), (UUID) rows.getObject(2), rows.getString(3),
                rows.getString(4), (UUID) rows.getObject(5), rows.getString(6),
                rows.getString(7), instant(rows.getTimestamp(8)), instant(rows.getTimestamp(9)));
    }

    private CredentialRow credentialRow(ResultSet rows) throws SQLException {
        return new CredentialRow((UUID) rows.getObject(1), rows.getString(2), rows.getString(3),
                rows.getInt(4), rows.getString(5), rows.getString(6),
                instant(rows.getTimestamp(7)), instant(rows.getTimestamp(8)),
                rows.getString(9), instant(rows.getTimestamp(10)));
    }

    private Instant instant(Timestamp timestamp) {
        return timestamp == null ? null : timestamp.toInstant();
    }

    private <E extends Enum<E>> E enumOrNull(Class<E> type, String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return Enum.valueOf(type, value);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private void requireTenantAndPlugin(UUID tenantId, String pluginKey) {
        if (tenantId == null || pluginKey == null || pluginKey.isBlank()) {
            throw new ApiException(400, PluginErrorCode.PLUGIN_DB_REQUEST_INVALID,
                    "Tenant and plugin are required");
        }
    }

    private String actor(String actor) {
        return actor == null || actor.isBlank() ? "openerp_app" : truncate(actor, 128);
    }

    private String safeReason(String reason) {
        return reason == null || reason.isBlank() ? "UNSPECIFIED" : truncate(reason, 255);
    }

    private String truncate(String value, int max) {
        return value.length() > max ? value.substring(0, max) : value;
    }

    private String quoteIdent(String value) {
        if (value == null || !SAFE_IDENTIFIER.matcher(value).matches()) {
            throw new ApiException(500, PluginErrorCode.PLUGIN_DB_INTERNAL_ERROR,
                    "Generated database identifier is invalid");
        }
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }

    private String quoteLiteral(String value) {
        return "'" + value.replace("'", "''") + "'";
    }

    private ApiException mapSql(SQLException e) {
        LOG.debugf("Plugin DB credential SQL failure state=%s", e.getSQLState());
        if ("23505".equals(e.getSQLState())) {
            return new ApiException(409, PluginErrorCode.PLUGIN_DB_CREDENTIAL_CONFLICT,
                    "A credential generation already exists");
        }
        if ("42501".equals(e.getSQLState()) || "28000".equals(e.getSQLState())) {
            return new ApiException(503, PluginErrorCode.PLUGIN_DB_PROVISIONER_NOT_READY,
                    "Plugin database role control is not permitted");
        }
        return new ApiException(500, PluginErrorCode.PLUGIN_DB_INTERNAL_ERROR,
                "Plugin database credential operation failed");
    }

    private void rollbackQuietly(Connection connection) {
        try {
            connection.rollback();
        } catch (SQLException ignored) {
            // best effort
        }
    }
}
