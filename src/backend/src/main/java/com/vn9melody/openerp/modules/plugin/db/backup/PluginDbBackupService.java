package com.vn9melody.openerp.modules.plugin.db.backup;

import com.vn9melody.openerp.core.api.ApiException;
import com.vn9melody.openerp.modules.plugin.api.PluginErrorCode;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbBackupEncryption;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbBackupStatus;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbBackupVerificationMethod;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbCredentialAction;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbRestoreTestStatus;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbSettingsStatus;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbStorageProvider;
import com.vn9melody.openerp.modules.plugin.db.dto.PluginDbBackupCompletion;
import com.vn9melody.openerp.modules.plugin.db.dto.PluginDbBackupFailure;
import com.vn9melody.openerp.modules.plugin.db.dto.PluginDbBackupListItem;
import com.vn9melody.openerp.modules.plugin.db.dto.PluginDbBackupProofRequest;
import com.vn9melody.openerp.modules.plugin.db.dto.PluginDbBackupRunDescriptor;
import com.vn9melody.openerp.modules.plugin.db.dto.PluginDbStorageDescriptor;
import com.vn9melody.openerp.modules.plugin.db.dto.SecretString;
import com.vn9melody.openerp.modules.plugin.db.metrics.PluginDbMetrics;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.jboss.logging.Logger;

/**
 * Core backup control plane (DES-DB-S21-001 0.8 sections 3.8, 5.6 and 11.2;
 * DES-API-S21-001 0.8 section 10).
 *
 * <p>The plugin never writes {@code core_meta.plugin_db_backup}. Core issues a
 * two-phase run: a {@code pbk_*} {@code NOLOGIN} role waiting for the DBA
 * settings gate, then a one-time descriptor with login, storage prefix and
 * deadline. A completion is only marked {@code VERIFIED} after the real
 * artifact HEAD/checksum/size/key checks (M-07); failures are terminal and the
 * generated role is dropped.</p>
 */
@ApplicationScoped
public class PluginDbBackupService {

    private static final Logger LOG = Logger.getLogger(PluginDbBackupService.class);

    private static final String ZERO_SHA256 = "0".repeat(64);

    @Inject
    PluginDbControlSupport support;

    @Inject
    PluginDbBackupArtifactVerifier artifactVerifier;

    @Inject
    PluginDbMetrics metrics;

    public record BackupPage(List<PluginDbBackupListItem> items, int page, int size,
                             long totalItems) {}

    private record PendingRun(UUID id, String roleName, String schema, String locationUri,
                              String encryption, String keyId, String schemaFingerprint,
                              Instant deadlineAt, Instant retentionUntil, int retentionDays,
                              String status, String roleSettingsStatus) {}

    private record KeyInfo(String keyId, PluginDbBackupEncryption encryption, String kmsRef,
                           String status) {}

    private record BackupRow(UUID id, UUID tenantId, String pluginKey, String schema,
                             String scope, String format, String compression, String encryption,
                             String keyId, String locationUri, String roleName,
                             String roleSettingsStatus, String artifactSha256,
                             String manifestSha256, long artifactSizeBytes, String storageEtag,
                             String storageVersionId, Instant artifactCheckedAt,
                             String schemaFingerprint, int tableCount, Instant takenAt,
                             Instant deadlineAt, int retentionDays, Instant retentionUntil,
                             String status, String verificationMethod, Instant verifiedAt,
                             String verifiedBy, Instant restoreTestedAt, String restoreTestStatus,
                             String createdBy, Instant createdAt, String errorCode, String traceId) {}

    /**
     * Starts a backup run or returns the descriptor of a pending run after the
     * DBA settings gate applied. A first call creates the {@code pbk_*} role
     * and fails closed with {@code PLUGIN_DB_BACKUP_ROLE_UNAVAILABLE} until the
     * gate marks it {@code APPLIED}.
     */
    public PluginDbBackupRunDescriptor issue(UUID tenantId, String pluginKey, String actor,
                                             String contractVersion, String reason) {
        support.requireTenantAndPlugin(tenantId, pluginKey);
        if (contractVersion != null && !"1.0".equals(contractVersion)) {
            throw new ApiException(400, PluginErrorCode.PLUGIN_DB_CONTRACT_UNSUPPORTED,
                    "Unsupported contract version", Map.of("supported", "1.0"));
        }
        String auditActor = support.actor(actor);
        String schema = support.schemaName(tenantId, pluginKey);
        try (Connection connection = support.openAppConnection()) {
            connection.setAutoCommit(false);
            try {
                support.applyTenant(connection, tenantId);
                support.assertPluginActive(connection, tenantId, pluginKey);
                PendingRun pending = pendingRun(connection, tenantId, pluginKey);
                if (pending != null) {
                    PluginDbControlSupport.Binding binding =
                            support.binding(connection, pending.roleName());
                    boolean ready = binding != null
                            && PluginDbSettingsStatus.APPLIED.name()
                            .equals(binding.settingsStatus())
                            && !"REVOKED".equals(binding.status());
                    if (!ready) {
                        boolean expired = binding == null
                                || !"PENDING".equals(binding.status())
                                || !binding.createdAt().plusSeconds(900)
                                .isAfter(Instant.now());
                        if (!expired) {
                            connection.commit();
                            throw roleUnavailable(pending.roleName(),
                                    binding != null ? binding.createdAt() : Instant.now());
                        }
                        failStalePending(connection, pending, auditActor);
                    } else {
                        PluginDbBackupRunDescriptor descriptor =
                                activate(connection, pending, auditActor);
                        connection.commit();
                        if (metrics != null) {
                            metrics.recordBackupRun(pluginKey, "started");
                        }
                        return descriptor;
                    }
                }


                PluginDbControlSupport.Policy policy = support.policy(connection, tenantId,
                        pluginKey);
                if (!policy.backupEnabled()) {
                    throw new ApiException(409, PluginErrorCode.PLUGIN_DB_BACKUP_REQUEST_INVALID,
                            "Backup is disabled by policy", Map.of("field", "backup_enabled"));
                }
                if (!support.schemaExists(connection, schema)
                        || !(schema + "_owner").equals(support.schemaOwner(connection, schema))) {
                    throw new ApiException(503, PluginErrorCode.PLUGIN_DB_BACKUP_ROLE_UNAVAILABLE,
                            "Plugin schema is not ready for backup", Map.of("schema", schema));
                }
                KeyInfo key = activeKey(connection, tenantId, pluginKey, policy.backupKeyId());
                if (key == null) {
                    throw new ApiException(503, PluginErrorCode.PLUGIN_DB_BACKUP_KEY_UNAVAILABLE,
                            "Backup encryption key is not active",
                            Map.of("key_id", policy.backupKeyId() == null
                                    ? "" : policy.backupKeyId()));
                }
                Instant now = Instant.now().truncatedTo(ChronoUnit.MICROS);
                UUID backupId = UUID.randomUUID();
                Instant deadlineAt = now.plusSeconds(policy.deadlineMinutes() * 60L);
                Instant retentionUntil = now.plusSeconds(policy.retentionDays() * 86_400L);
                String fingerprint = support.schemaFingerprint(connection, schema);
                String location = support.backupLocation(policy, tenantId, pluginKey, backupId);
                String role = support.backupRoleName(tenantId, pluginKey, backupId);
                int tables = (int) support.tableCount(connection, schema);
                insertBackup(connection, backupId, tenantId, pluginKey, schema, key, location,
                        role, fingerprint, tables, now, deadlineAt, policy.retentionDays(),
                        retentionUntil, auditActor);
                support.createBackupRole(connection, role, schema,
                        support.endpointDefaults().database(), deadlineAt);
                support.insertPendingBinding(connection, role, tenantId, pluginKey, schema,
                        deadlineAt);
                support.audit(connection, tenantId, pluginKey,
                        PluginDbCredentialAction.BACKUP_STARTED.name(), auditActor, null,
                        support.map("backup_id", backupId.toString(), "schema", schema,
                                "retention_until", retentionUntil.toString(),
                                "reason", safeReason(reason)));
                support.audit(connection, tenantId, pluginKey,
                        PluginDbCredentialAction.BACKUP_ROLE_ISSUED.name(), auditActor, null,
                        support.map("backup_id", backupId.toString(), "role", role));
                support.audit(connection, tenantId, pluginKey,
                        PluginDbCredentialAction.CONTROL_ROLE_USED.name(), auditActor, null,
                        support.map("role", role, "operation", "BACKUP_ROLE_ISSUED"));
                connection.commit();
                throw roleUnavailable(role, deadlineAt);
            } catch (SQLException e) {
                support.rollbackQuietly(connection);
                throw support.mapSql(e);
            } catch (ApiException e) {
                support.rollbackQuietly(connection);
                throw e;
            } catch (RuntimeException e) {
                support.rollbackQuietly(connection);
                throw e;
            }
        } catch (SQLException e) {
            throw new ApiException(503, PluginErrorCode.PLUGIN_DB_CONNECTION_UNAVAILABLE,
                    "Plugin database connection is unavailable");
        }
    }

    private void failStalePending(Connection connection, PendingRun run, String actor) {
        try (PreparedStatement statement = connection.prepareStatement("""
                UPDATE core_meta.plugin_db_backup
                   SET status = 'FAILED', error_code = ?
                 WHERE id = ? AND status = 'REQUESTED'
                """)) {
            statement.setString(1, PluginErrorCode.PLUGIN_DB_BACKUP_ROLE_UNAVAILABLE);
            statement.setObject(2, run.id());
            statement.executeUpdate();
        } catch (SQLException e) {
            throw support.mapSql(e);
        }
        support.markBindingRevoked(connection, run.roleName());
        UUID tenantId = tenantOf(connection, run.id());
        String pluginKey = pluginOf(connection, run.id());
        support.audit(connection, tenantId, pluginKey,
                PluginDbCredentialAction.BACKUP_FAILED.name(), actor, null,
                support.map("backup_id", run.id().toString(), "reason",
                        PluginErrorCode.PLUGIN_DB_BACKUP_ROLE_UNAVAILABLE));
    }

    private PluginDbBackupRunDescriptor activate(Connection connection, PendingRun run,
                                                 String actor) {
        UUID tenantId = tenantOf(connection, run.id());
        String pluginKey = pluginOf(connection, run.id());
        if (run.deadlineAt() != null && !run.deadlineAt().isAfter(Instant.now())) {
            try (PreparedStatement statement = connection.prepareStatement("""
                    UPDATE core_meta.plugin_db_backup
                       SET status = 'FAILED', error_code = ?
                     WHERE id = ?
                    """)) {
                statement.setString(1, PluginErrorCode.PLUGIN_DB_BACKUP_DEADLINE_EXCEEDED);
                statement.setObject(2, run.id());
                statement.executeUpdate();
            } catch (SQLException e) {
                throw support.mapSql(e);
            }
            support.audit(connection, tenantId, pluginKey,
                    PluginDbCredentialAction.BACKUP_FAILED.name(), actor, null,
                    support.map("backup_id", run.id().toString(), "reason", "DEADLINE_EXCEEDED"));
            support.markBindingRevoked(connection, run.roleName());
            throw new ApiException(409, PluginErrorCode.PLUGIN_DB_BACKUP_DEADLINE_EXCEEDED,
                    "Backup run deadline exceeded", Map.of(
                            "deadline_at", run.deadlineAt().toString()));
        }
        String password = support.randomPassword();
        support.activateRole(connection, run.roleName(), password, run.deadlineAt());
        support.markBindingActive(connection, run.roleName(), run.deadlineAt());
        try (PreparedStatement statement = connection.prepareStatement("""
                UPDATE core_meta.plugin_db_backup
                   SET status = 'RUNNING', role_settings_status = 'APPLIED',
                       role_settings_applied_at = now()
                 WHERE id = ? AND status = 'REQUESTED'
                """)) {
            statement.setObject(1, run.id());
            statement.executeUpdate();
        } catch (SQLException e) {
            throw support.mapSql(e);
        }
        UUID backupId = run.id();
        support.audit(connection, tenantId, pluginKey,
                PluginDbCredentialAction.BACKUP_ROLE_ISSUED.name(), actor, null,
                support.map("backup_id", backupId.toString(), "role", run.roleName()));
        support.audit(connection, tenantId, pluginKey,
                PluginDbCredentialAction.CONTROL_ROLE_USED.name(), actor, null,
                support.map("role", run.roleName(), "operation", "BACKUP_ROLE_LOGIN"));
        String appName = support.applicationName("backup", tenantId, pluginKey,
                support.runSuffix(backupId));
        PluginDbStorageDescriptor storage = new PluginDbStorageDescriptor(
                storageProvider(run), run.locationUri(), SecretString.of(randomUploadToken()));
        return new PluginDbBackupRunDescriptor(backupId, backupId, tenantId, pluginKey, run.schema(),
                support.backupScope(), support.backupFormat(), support.backupCompression(),
                encryption(run), run.keyId(), run.keyId(), run.roleName(),
                support.endpoint(run.roleName(), password, appName), storage,
                run.schemaFingerprint(), run.deadlineAt(), run.retentionUntil());
    }

    /**
     * Records the plugin proof, verifies the real artifact (HEAD/size/SHA-256)
     * and only then marks the run {@code VERIFIED}. A failed verification is
     * terminal, audits {@code BACKUP_FAILED} and drops the run role.
     */
    public PluginDbBackupCompletion complete(UUID tenantId, String pluginKey, UUID backupId,
                                             PluginDbBackupProofRequest request, String actor) {
        support.requireTenantAndPlugin(tenantId, pluginKey);
        if (backupId == null || request == null) {
            throw new ApiException(400, PluginErrorCode.PLUGIN_DB_BACKUP_REQUEST_INVALID,
                    "Backup run and proof metadata are required",
                    Map.of("field", "backup_run_id"));
        }
        String auditActor = support.actor(actor);
        Connection connection = null;
        try {
            connection = support.openAppConnection();
            connection.setAutoCommit(false);
            support.applyTenant(connection, tenantId);
            BackupRow row = runForUpdate(connection, tenantId, pluginKey, backupId);
            if (row == null) {
                throw new ApiException(404, PluginErrorCode.PLUGIN_DB_BACKUP_RUN_NOT_FOUND,
                        "Backup run was not found", Map.of(
                                "backup_run_id", backupId.toString()));
            }
            if (isTerminal(row.status())) {
                throw new ApiException(409,
                        PluginErrorCode.PLUGIN_DB_BACKUP_ALREADY_COMPLETED,
                        "Backup run is already completed", Map.of(
                                "backup_run_id", backupId.toString(), "status", row.status()));
            }
            if (row.deadlineAt() != null && !row.deadlineAt().isAfter(Instant.now())) {
                failRun(connection, row, PluginErrorCode.PLUGIN_DB_BACKUP_DEADLINE_EXCEEDED,
                        auditActor);
                connection.commit();
                cleanupRunRole(row, tenantId, pluginKey, auditActor);
                throw new ApiException(409,
                        PluginErrorCode.PLUGIN_DB_BACKUP_DEADLINE_EXCEEDED,
                        "Backup run deadline exceeded", Map.of(
                                "deadline_at", row.deadlineAt().toString()));
            }
            validateProof(request, row);
            KeyInfo key = activeKey(connection, tenantId, pluginKey, row.keyId());
            if (key == null) {
                failRun(connection, row, PluginErrorCode.PLUGIN_DB_BACKUP_KEY_UNAVAILABLE,
                        auditActor);
                connection.commit();
                cleanupRunRole(row, tenantId, pluginKey, auditActor);
                throw new ApiException(503, PluginErrorCode.PLUGIN_DB_BACKUP_KEY_UNAVAILABLE,
                        "Backup encryption key is not active", Map.of("key_id", row.keyId()));
            }
            if (!row.schemaFingerprint().equals(request.schemaFingerprint())) {
                failRun(connection, row, PluginErrorCode.PLUGIN_DB_BACKUP_VERIFY_FAILED,
                        auditActor);
                connection.commit();
                cleanupRunRole(row, tenantId, pluginKey, auditActor);
                throw new ApiException(422, PluginErrorCode.PLUGIN_DB_BACKUP_VERIFY_FAILED,
                        "Backup schema fingerprint does not match",
                        Map.of("backup_id", backupId.toString(), "reason", "FINGERPRINT_MISMATCH"));
            }
            PluginDbControlSupport.Policy policy = support.policy(connection, tenantId, pluginKey);
            Instant takenAt = request.takenAt().truncatedTo(ChronoUnit.MICROS);
            Instant retentionUntil = takenAt.plusSeconds(row.retentionDays() * 86_400L);
            if (!retentionUntil.isAfter(Instant.now()
                    .plusSeconds(policy.restoreWindowDays() * 86_400L))) {
                failRun(connection, row, PluginErrorCode.PLUGIN_DB_BACKUP_RETENTION_INVALID,
                        auditActor);
                connection.commit();
                cleanupRunRole(row, tenantId, pluginKey, auditActor);
                throw new ApiException(409, PluginErrorCode.PLUGIN_DB_BACKUP_RETENTION_INVALID,
                        "Backup retention does not cover the restore window", Map.of(
                                "retention_until", retentionUntil.toString()));
            }
            PluginDbBackupArtifactVerifier.ArtifactInfo artifact;
            String providerName = policy.backupProvider() != null
                    ? policy.backupProvider().name() : "FILESYSTEM";
            try {
                artifact = artifactVerifier.verify(row.locationUri(), request.artifactSizeBytes(),
                        request.artifactSha256(), request.manifestSha256());
                if (metrics != null) {
                    metrics.recordBackupVerify(providerName, "verified");
                }
            } catch (ApiException e) {
                if (metrics != null) {
                    metrics.recordBackupVerify(providerName, "failed");
                    metrics.recordBackupRun(pluginKey, "failed");
                }
                failRun(connection, row, e.getCode(), auditActor);
                connection.commit();
                cleanupRunRole(row, tenantId, pluginKey, auditActor);
                throw e;
            }
            try (PreparedStatement statement = connection.prepareStatement("""
                    UPDATE core_meta.plugin_db_backup
                       SET status = 'VERIFIED', artifact_sha256 = ?, manifest_sha256 = ?,
                           artifact_size_bytes = ?, storage_etag = ?, storage_version_id = ?,
                           artifact_checked_at = ?, schema_fingerprint = ?, table_count = ?,
                           taken_at = ?, retention_until = ?, verification_method = ?,
                           verified_at = now(), verified_by = ?, error_code = NULL
                     WHERE id = ?
                    """)) {
                statement.setString(1, artifact.sha256());
                statement.setString(2, blankToNull(request.manifestSha256()));
                statement.setLong(3, artifact.sizeBytes());
                statement.setString(4, artifact.etag());
                statement.setString(5, artifact.versionId());
                statement.setTimestamp(6, Timestamp.from(artifact.checkedAt()));
                statement.setString(7, row.schemaFingerprint());
                statement.setInt(8, Math.max(0, request.tableCount()));
                statement.setTimestamp(9, Timestamp.from(takenAt));
                statement.setTimestamp(10, Timestamp.from(retentionUntil));
                statement.setString(11, PluginDbBackupVerificationMethod.CHECKSUM_RECOMPUTE.name());
                statement.setString(12, auditActor);
                statement.setObject(13, row.id());
                statement.executeUpdate();
            }
            support.audit(connection, tenantId, pluginKey,
                    PluginDbCredentialAction.BACKUP_VERIFIED.name(), auditActor, null,
                    support.map("backup_id", backupId.toString(),
                            "artifact_sha256", artifact.sha256(),
                            "artifact_size_bytes", artifact.sizeBytes(),
                            "verification_method", "CHECKSUM_RECOMPUTE"));
            support.audit(connection, tenantId, pluginKey,
                    PluginDbCredentialAction.BACKUP_COMPLETED.name(), auditActor, null,
                    support.map("backup_id", backupId.toString(),
                            "table_count", request.tableCount(),
                            "tool", safeTool(request.tool()),
                            "tool_version", safeTool(request.toolVersion()),
                            "pg_version", safeTool(request.pgVersion())));
            connection.commit();
            cleanupRunRole(row, tenantId, pluginKey, auditActor);
            if (metrics != null) {
                metrics.recordBackupRun(pluginKey, "verified");
            }
            return new PluginDbBackupCompletion(backupId, backupId,
                    PluginDbBackupStatus.VERIFIED, "VERIFIED", retentionUntil);
        } catch (SQLException e) {
            if (connection != null) {
                support.rollbackQuietly(connection);
            }
            throw support.mapSql(e);
        } catch (ApiException e) {
            if (connection != null) {
                support.rollbackQuietly(connection);
            }
            throw e;
        } catch (RuntimeException e) {
            if (connection != null) {
                support.rollbackQuietly(connection);
            }
            throw e;
        } finally {
            if (connection != null) {
                try {
                    connection.close();
                } catch (SQLException ignored) {
                    // best effort
                }
            }
        }
    }

    /** Reports a failed backup run; terminal and idempotent. */
    public PluginDbBackupFailure fail(UUID tenantId, String pluginKey, UUID backupId,
                                      String errorCode, boolean retryable, String actor) {
        support.requireTenantAndPlugin(tenantId, pluginKey);
        if (backupId == null) {
            throw new ApiException(400, PluginErrorCode.PLUGIN_DB_BACKUP_REQUEST_INVALID,
                    "Backup run is required", Map.of("field", "backup_run_id"));
        }
        String auditActor = support.actor(actor);
        String code = support.safeCode(errorCode, PluginErrorCode.PLUGIN_DB_BACKUP_VERIFY_FAILED);
        try (Connection connection = support.openAppConnection()) {
            connection.setAutoCommit(false);
            try {
                support.applyTenant(connection, tenantId);
                BackupRow row = runForUpdate(connection, tenantId, pluginKey, backupId);
                if (row == null) {
                    throw new ApiException(404, PluginErrorCode.PLUGIN_DB_BACKUP_RUN_NOT_FOUND,
                            "Backup run was not found", Map.of(
                                    "backup_run_id", backupId.toString()));
                }
                if (isTerminal(row.status())) {
                    throw new ApiException(409,
                            PluginErrorCode.PLUGIN_DB_BACKUP_ALREADY_COMPLETED,
                            "Backup run is already completed", Map.of(
                                    "backup_run_id", backupId.toString(),
                                    "status", row.status()));
                }
                failRun(connection, row, code, auditActor);
                connection.commit();
                cleanupRunRole(row, tenantId, pluginKey, auditActor);
                if (metrics != null) {
                    metrics.recordBackupRun(pluginKey, "failed");
                }
                return new PluginDbBackupFailure(backupId, backupId,
                        PluginDbBackupStatus.FAILED, code);
            } catch (SQLException e) {
                support.rollbackQuietly(connection);
                throw support.mapSql(e);
            } catch (ApiException e) {
                support.rollbackQuietly(connection);
                throw e;
            } catch (RuntimeException e) {
                support.rollbackQuietly(connection);
                throw e;
            }
        } catch (SQLException e) {
            throw new ApiException(503, PluginErrorCode.PLUGIN_DB_CONNECTION_UNAVAILABLE,
                    "Plugin database connection is unavailable");
        }
    }

    /** Platform metadata list (DES-API 12.3); never returns the full location. */
    public BackupPage list(UUID tenantId, String pluginKey, String status, int page, int size,
                           String sort) {
        support.requireTenantAndPlugin(tenantId, pluginKey);
        if (page < 0 || size <= 0 || size > 200) {
            throw new ApiException(400, PluginErrorCode.PLUGIN_DB_REQUEST_INVALID,
                    "page must be >= 0 and size must be between 1 and 200");
        }
        String statusFilter = normalizeStatus(status);
        String order = orderBy(sort);
        try (Connection connection = support.openAppConnection()) {
            connection.setAutoCommit(false);
            support.applyTenant(connection, tenantId);
            long total = count(connection, tenantId, pluginKey, statusFilter);
            List<PluginDbBackupListItem> items = new ArrayList<>();
            try (PreparedStatement statement = connection.prepareStatement("""
                    SELECT id, tenant_id, schema_name, format, encryption, key_id,
                           artifact_sha256, artifact_size_bytes, taken_at, retention_until,
                           status, verification_method, verified_at, restore_test_status
                      FROM core_meta.plugin_db_backup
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
                        items.add(new PluginDbBackupListItem(
                                (UUID) rows.getObject(1), (UUID) rows.getObject(2),
                                rows.getString(3),
                                support.enumOrNull(com.vn9melody.openerp.modules.plugin.db.api
                                        .PluginDbBackupFormat.class, rows.getString(4)),
                                support.enumOrNull(PluginDbBackupEncryption.class,
                                        rows.getString(5)),
                                rows.getString(6), rows.getString(7), rows.getLong(8),
                                support.instant(rows.getTimestamp(9)),
                                support.instant(rows.getTimestamp(10)),
                                PluginDbBackupStatus.valueOf(rows.getString(11)),
                                support.enumOrNull(PluginDbBackupVerificationMethod.class,
                                        rows.getString(12)),
                                support.instant(rows.getTimestamp(13)),
                                support.enumOrNull(PluginDbRestoreTestStatus.class,
                                        rows.getString(14))));
                    }
                }
            }
            connection.commit();
            return new BackupPage(items, page, size, total);
        } catch (SQLException e) {
            throw new ApiException(503, PluginErrorCode.PLUGIN_DB_CONNECTION_UNAVAILABLE,
                    "Plugin database connection is unavailable");
        }
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private void validateProof(PluginDbBackupProofRequest request, BackupRow row) {
        if (!support.isSha256(request.artifactSha256())) {
            throw new ApiException(400, PluginErrorCode.PLUGIN_DB_BACKUP_REQUEST_INVALID,
                    "Artifact checksum must be a SHA-256 hex value",
                    Map.of("field", "artifact_sha256"));
        }
        if (request.manifestSha256() != null && !request.manifestSha256().isBlank()
                && !support.isSha256(request.manifestSha256())) {
            throw new ApiException(400, PluginErrorCode.PLUGIN_DB_BACKUP_REQUEST_INVALID,
                    "Manifest checksum must be a SHA-256 hex value",
                    Map.of("field", "manifest_sha256"));
        }
        if (request.artifactSizeBytes() < 0) {
            throw new ApiException(400, PluginErrorCode.PLUGIN_DB_BACKUP_REQUEST_INVALID,
                    "Artifact size must be non-negative",
                    Map.of("field", "artifact_size_bytes"));
        }
        if (request.takenAt() == null) {
            throw new ApiException(400, PluginErrorCode.PLUGIN_DB_BACKUP_REQUEST_INVALID,
                    "Backup taken_at is required", Map.of("field", "taken_at"));
        }
        Instant now = Instant.now();
        if (request.takenAt().isAfter(now.plusSeconds(300))) {
            throw new ApiException(400, PluginErrorCode.PLUGIN_DB_BACKUP_REQUEST_INVALID,
                    "Backup taken_at is in the future", Map.of("field", "taken_at"));
        }
        if (request.takenAt().isBefore(row.createdAt().minusSeconds(300))) {
            throw new ApiException(400, PluginErrorCode.PLUGIN_DB_BACKUP_REQUEST_INVALID,
                    "Backup taken_at predates the run", Map.of("field", "taken_at"));
        }
    }

    private void failRun(Connection connection, BackupRow row, String errorCode, String actor) {
        try (PreparedStatement statement = connection.prepareStatement("""
                UPDATE core_meta.plugin_db_backup
                   SET status = 'FAILED', error_code = ?
                 WHERE id = ?
                """)) {
            statement.setString(1, support.safeCode(errorCode,
                    PluginErrorCode.PLUGIN_DB_BACKUP_VERIFY_FAILED));
            statement.setObject(2, row.id());
            statement.executeUpdate();
        } catch (SQLException e) {
            throw support.mapSql(e);
        }
        support.audit(connection, row.tenantId(), row.pluginKey(),
                PluginDbCredentialAction.BACKUP_FAILED.name(), actor, row.traceId(),
                support.map("backup_id", row.id().toString(),
                        "error_code", support.safeCode(errorCode,
                                PluginErrorCode.PLUGIN_DB_BACKUP_VERIFY_FAILED)));
    }

    private void cleanupRunRole(BackupRow row, UUID tenantId, String pluginKey, String actor) {
        try {
            support.dropDynamicRole(row.roleName(), support.endpointDefaults().database());
            support.markBindingRevokedInNewTransaction(tenantId, row.roleName());
            support.auditInNewTransaction(tenantId, pluginKey,
                    PluginDbCredentialAction.BACKUP_ROLE_REVOKED.name(), actor, row.traceId(),
                    support.map("backup_id", row.id().toString(), "role", row.roleName()));
        } catch (RuntimeException e) {
            LOG.warnf("Backup role cleanup failed for %s: code=%s state=%s",
                    row.roleName(), support.errorCode(e), support.sqlState(e));
        }
    }

    private PendingRun pendingRun(Connection connection, UUID tenantId, String pluginKey) {
        try (PreparedStatement statement = connection.prepareStatement("""
                SELECT id, backup_role_name, schema_name, location_uri, encryption, key_id,
                       schema_fingerprint, deadline_at, retention_until, retention_days,
                       status, role_settings_status
                  FROM core_meta.plugin_db_backup
                 WHERE tenant_id = ? AND plugin_key = ?
                   AND status = 'REQUESTED' AND role_settings_status = 'PENDING_DBA'
                 ORDER BY created_at DESC
                 LIMIT 1
                 FOR UPDATE
                """)) {
            statement.setObject(1, tenantId);
            statement.setString(2, pluginKey);
            try (ResultSet rows = statement.executeQuery()) {
                if (!rows.next()) {
                    return null;
                }
                return new PendingRun((UUID) rows.getObject(1), rows.getString(2),
                        rows.getString(3), rows.getString(4), rows.getString(5),
                        rows.getString(6), rows.getString(7),
                        support.instant(rows.getTimestamp(8)),
                        support.instant(rows.getTimestamp(9)), rows.getInt(10),
                        rows.getString(11), rows.getString(12));
            }
        } catch (SQLException e) {
            throw support.mapSql(e);
        }
    }

    private void insertBackup(Connection connection, UUID backupId, UUID tenantId,
                              String pluginKey, String schema, KeyInfo key, String location,
                              String role, String fingerprint, int tables, Instant takenAt,
                              Instant deadlineAt, int retentionDays, Instant retentionUntil,
                              String createdBy) {
        try (PreparedStatement statement = connection.prepareStatement("""
                INSERT INTO core_meta.plugin_db_backup
                    (id, tenant_id, plugin_key, schema_name, scope, format, compression,
                     encryption, key_id, location_uri, backup_role_name,
                     role_settings_status, artifact_sha256, artifact_size_bytes,
                     schema_fingerprint, table_count, taken_at, deadline_at, retention_days,
                     retention_until, status, created_by)
                VALUES (?, ?, ?, ?, 'SCHEMA', 'PG_DUMP_CUSTOM', 'ZSTD', ?, ?, ?, ?,
                        'PENDING_DBA', ?, 0, ?, ?, ?, ?, ?, ?, 'REQUESTED', ?)
                """)) {
            statement.setObject(1, backupId);
            statement.setObject(2, tenantId);
            statement.setString(3, pluginKey);
            statement.setString(4, schema);
            statement.setString(5, key.encryption().name());
            statement.setString(6, key.keyId());
            statement.setString(7, location);
            statement.setString(8, role);
            statement.setString(9, ZERO_SHA256);
            statement.setString(10, fingerprint);
            statement.setInt(11, tables);
            statement.setTimestamp(12, Timestamp.from(takenAt));
            statement.setTimestamp(13, Timestamp.from(deadlineAt));
            statement.setInt(14, retentionDays);
            statement.setTimestamp(15, Timestamp.from(retentionUntil));
            statement.setString(16, createdBy);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw support.mapSql(e);
        }
    }

    private KeyInfo activeKey(Connection connection, UUID tenantId, String pluginKey,
                              String preferredKeyId) {
        String sql = """
                SELECT key_id, encryption, kms_ref, status
                  FROM core_meta.plugin_db_backup_key
                 WHERE tenant_id = ? AND plugin_key = ? AND status = 'ACTIVE'
                """ + (preferredKeyId == null || preferredKeyId.isBlank()
                ? " ORDER BY created_at DESC LIMIT 1" : " AND key_id = ? LIMIT 1");
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setObject(1, tenantId);
            statement.setString(2, pluginKey);
            if (preferredKeyId != null && !preferredKeyId.isBlank()) {
                statement.setString(3, preferredKeyId);
            }
            try (ResultSet rows = statement.executeQuery()) {
                if (!rows.next()) {
                    return null;
                }
                return new KeyInfo(rows.getString(1),
                        PluginDbBackupEncryption.valueOf(rows.getString(2)),
                        rows.getString(3), rows.getString(4));
            }
        } catch (SQLException e) {
            throw support.mapSql(e);
        }
    }

    private BackupRow runForUpdate(Connection connection, UUID tenantId, String pluginKey,
                                   UUID backupId) {
        try (PreparedStatement statement = connection.prepareStatement("""
                SELECT id, tenant_id, plugin_key, schema_name, scope, format, compression,
                       encryption, key_id, location_uri, backup_role_name,
                       role_settings_status, artifact_sha256, manifest_sha256,
                       artifact_size_bytes, storage_etag, storage_version_id,
                       artifact_checked_at, schema_fingerprint, table_count, taken_at,
                       deadline_at, retention_days, retention_until, status,
                       verification_method, verified_at, verified_by, restore_tested_at,
                       restore_test_status, created_by, created_at, error_code, trace_id
                  FROM core_meta.plugin_db_backup
                 WHERE id = ? AND tenant_id = ? AND plugin_key = ?
                 FOR UPDATE
                """)) {
            statement.setObject(1, backupId);
            statement.setObject(2, tenantId);
            statement.setString(3, pluginKey);
            try (ResultSet rows = statement.executeQuery()) {
                if (!rows.next()) {
                    return null;
                }
                return new BackupRow((UUID) rows.getObject(1), (UUID) rows.getObject(2),
                        rows.getString(3), rows.getString(4), rows.getString(5),
                        rows.getString(6), rows.getString(7), rows.getString(8),
                        rows.getString(9), rows.getString(10), rows.getString(11),
                        rows.getString(12), rows.getString(13), rows.getString(14),
                        rows.getLong(15), rows.getString(16), rows.getString(17),
                        support.instant(rows.getTimestamp(18)), rows.getString(19),
                        rows.getInt(20), support.instant(rows.getTimestamp(21)),
                        support.instant(rows.getTimestamp(22)), rows.getInt(23),
                        support.instant(rows.getTimestamp(24)), rows.getString(25),
                        rows.getString(26), support.instant(rows.getTimestamp(27)),
                        rows.getString(28), support.instant(rows.getTimestamp(29)),
                        rows.getString(30), rows.getString(31),
                        support.instant(rows.getTimestamp(32)), rows.getString(33),
                        rows.getString(34));
            }
        } catch (SQLException e) {
            throw support.mapSql(e);
        }
    }

    private UUID tenantOf(Connection connection, UUID backupId) {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT tenant_id FROM core_meta.plugin_db_backup WHERE id = ?")) {
            statement.setObject(1, backupId);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next() ? (UUID) rows.getObject(1) : null;
            }
        } catch (SQLException e) {
            throw support.mapSql(e);
        }
    }

    private String pluginOf(Connection connection, UUID backupId) {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT plugin_key FROM core_meta.plugin_db_backup WHERE id = ?")) {
            statement.setObject(1, backupId);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next() ? rows.getString(1) : null;
            }
        } catch (SQLException e) {
            throw support.mapSql(e);
        }
    }

    private long count(Connection connection, UUID tenantId, String pluginKey, String status) {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT count(*) FROM core_meta.plugin_db_backup"
                        + " WHERE tenant_id = ? AND plugin_key = ?"
                        + (status != null ? " AND status = ?" : ""))) {
            statement.setObject(1, tenantId);
            statement.setString(2, pluginKey);
            if (status != null) {
                statement.setString(3, status);
            }
            try (ResultSet rows = statement.executeQuery()) {
                rows.next();
                return rows.getLong(1);
            }
        } catch (SQLException e) {
            throw support.mapSql(e);
        }
    }

    private String normalizeStatus(String status) {
        if (status == null || status.isBlank()) {
            return null;
        }
        try {
            return PluginDbBackupStatus.valueOf(status.trim().toUpperCase(Locale.ROOT)).name();
        } catch (IllegalArgumentException e) {
            throw new ApiException(400, PluginErrorCode.PLUGIN_DB_REQUEST_INVALID,
                    "Backup status filter is invalid");
        }
    }

    private String orderBy(String sort) {
        if (sort == null || sort.isBlank()) {
            return "taken_at DESC";
        }
        String[] parts = sort.split(",");
        String column = parts[0].trim().toLowerCase(Locale.ROOT);
        String direction = parts.length > 1 && "asc".equalsIgnoreCase(parts[1].trim())
                ? "ASC" : "DESC";
        return switch (column) {
            case "taken_at" -> "taken_at " + direction;
            case "retention_until" -> "retention_until " + direction;
            case "status" -> "status " + direction;
            default -> throw new ApiException(400, PluginErrorCode.PLUGIN_DB_REQUEST_INVALID,
                    "Backup sort field is invalid");
        };
    }

    private boolean isTerminal(String status) {
        return !PluginDbBackupStatus.REQUESTED.name().equals(status)
                && !PluginDbBackupStatus.RUNNING.name().equals(status);
    }

    private ApiException roleUnavailable(String role, Instant deadline) {
        return new ApiException(503, PluginErrorCode.PLUGIN_DB_BACKUP_ROLE_UNAVAILABLE,
                "Backup role is waiting for DBA logging settings", support.map(
                        "role", role,
                        "settings_deadline", deadline == null ? "" : deadline.toString()));
    }

    private String safeReason(String reason) {
        return reason == null || reason.isBlank() ? "UNSPECIFIED" : support.truncate(reason, 255);
    }

    private String safeTool(String value) {
        return value == null ? "" : support.truncate(value, 64);
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value;
    }

    private PluginDbBackupEncryption encryption(PendingRun run) {
        return PluginDbBackupEncryption.valueOf(run.encryption());
    }

    private PluginDbStorageProvider storageProvider(PendingRun run) {
        String uri = run.locationUri() == null ? "" : run.locationUri();
        if (uri.startsWith("s3://")) {
            return PluginDbStorageProvider.S3;
        }
        if (uri.startsWith("minio://")) {
            return PluginDbStorageProvider.MINIO;
        }
        return PluginDbStorageProvider.FILESYSTEM;
    }

    private String randomUploadToken() {
        return java.util.Base64.getUrlEncoder().withoutPadding()
                .encodeToString(support.randomBytes(32));
    }
}
