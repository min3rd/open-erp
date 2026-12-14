package com.vn9melody.openerp.modules.plugin.db.restore;

import com.vn9melody.openerp.core.api.ApiException;
import com.vn9melody.openerp.core.enums.TenantPluginStatus;
import com.vn9melody.openerp.modules.plugin.api.PluginErrorCode;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbConnectionPurpose;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbCredentialAction;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbRestoreMode;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbRestoreStatus;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbRestoreStrategy;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbSettingsStatus;
import com.vn9melody.openerp.modules.plugin.db.backup.PluginDbControlSupport;
import com.vn9melody.openerp.modules.plugin.db.credential.PluginDbCredentialService;
import com.vn9melody.openerp.modules.plugin.db.dto.PluginDbRestoreResultRequest;
import com.vn9melody.openerp.modules.plugin.db.dto.PluginDbRestoreRunDescriptor;
import com.vn9melody.openerp.modules.plugin.db.dto.PluginDbRestoreRunListItem;
import com.vn9melody.openerp.modules.plugin.db.dto.PluginDbRestoreRunRequest;
import com.vn9melody.openerp.modules.plugin.db.dto.PluginDbRestoreVerification;
import com.vn9melody.openerp.modules.plugin.db.dto.SecretString;
import com.vn9melody.openerp.modules.plugin.db.metrics.PluginDbMetrics;
import com.vn9melody.openerp.modules.plugin.db.view.PluginDbContractCatalog;
import com.vn9melody.openerp.modules.plugin.db.view.PluginDbContractViewService;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Instance;
import jakarta.inject.Inject;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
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
 * Core restore/drill control plane (DES-DB-S21-001 0.8 sections 3.9, 5.6 and
 * 11.3; DES-API-S21-001 0.8 section 11; M-06).
 *
 * <p>Preflight is fail-closed and runs before a {@code prs_*} role is issued:
 * the target database must exist (the catalog is checked before
 * {@code has_database_privilege}, because PostgreSQL raises SQLSTATE
 * {@code 3D000} for a missing database), the schema/objects must belong to
 * {@code <schema>_owner}, contract views to {@code openerp_meta}, PUBLIC must
 * not hold database privileges and a drill schema must be empty. The plugin
 * restores with {@code --role=<schema>_owner --schema=<schema>} (drill without
 * {@code --clean}; production with {@code --clean --if-exists}); Core drops
 * and reprovisions {@code api_*_v} around a production restore and re-grants
 * the ACLs that {@code --no-privileges} removed.</p>
 */
@ApplicationScoped
public class PluginDbRestoreService {

    private static final Logger LOG = Logger.getLogger(PluginDbRestoreService.class);

    @Inject
    PluginDbControlSupport support;

    @Inject
    PluginDbContractViewService contractViewService;

    @Inject
    Instance<PluginDbCredentialService> credentialService;

    @Inject
    PluginDbMetrics metrics;

    public record RestorePage(List<PluginDbRestoreRunListItem> items, int page, int size,
                              long totalItems) {}

    private record BackupInfo(UUID id, UUID tenantId, String pluginKey, String schema,
                              String status, String locationUri, String keyId,
                              String schemaFingerprint, Instant retentionUntil) {}

    private record RestoreRun(UUID id, UUID backupId, UUID tenantId, String pluginKey,
                              String schema, String mode, String targetDatabase,
                              String targetSchema, String roleName, String roleSettingsStatus,
                              String status, Instant requestedAt, Instant startedAt,
                              Instant finishedAt, Instant restoredAt, String restoredBy,
                              String fingerprintBefore, String fingerprintAfter,
                              String errorCode, String traceId, String requestedBy) {}

    private record ContractGrant(String consumerPlugin, String contractName,
                                 String contractVersion, String viewName) {}

    /**
     * Opens a restore/drill run. A first call creates the {@code prs_*} role
     * and fails closed until the DBA settings gate applied; the second call
     * activates the role, drops production contract views and returns the
     * one-time descriptor.
     */
    public PluginDbRestoreRunDescriptor issue(UUID tenantId, String pluginKey,
                                              PluginDbRestoreRunRequest request, String actor) {
        support.requireTenantAndPlugin(tenantId, pluginKey);
        if (request == null || request.backupId() == null || request.mode() == null) {
            throw new ApiException(400, PluginErrorCode.PLUGIN_DB_RESTORE_REQUEST_INVALID,
                    "backup_id and mode are required", Map.of("field", "mode"));
        }
        String auditActor = support.actor(actor);
        String schema = support.schemaName(tenantId, pluginKey);
        try (Connection connection = support.openAppConnection()) {
            connection.setAutoCommit(false);
            try {
                support.applyTenant(connection, tenantId);
                support.assertPluginActive(connection, tenantId, pluginKey);
                RestoreRun pending = pendingRun(connection, tenantId, pluginKey);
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
                            throw roleUnavailable(pending.roleName(), pending.startedAt());
                        }
                        failRun(connection, pending,
                                PluginErrorCode.PLUGIN_DB_RESTORE_ROLE_UNAVAILABLE, auditActor);
                        support.markBindingRevoked(connection, pending.roleName());
                    } else {
                        PluginDbRestoreRunDescriptor descriptor = activate(connection, pending,
                                auditActor);
                        connection.commit();
                        if (metrics != null) {
                            metrics.recordRestoreRun(pluginKey, pending.mode(), "started", -1L);
                        }
                        return descriptor;
                    }
                }

                BackupInfo backup = backupForUpdate(connection, tenantId, pluginKey,
                        request.backupId());
                if (backup == null) {
                    throw new ApiException(404, PluginErrorCode.PLUGIN_DB_RESTORE_SOURCE_NOT_FOUND,
                            "Restore source backup was not found", Map.of(
                                    "backup_id", request.backupId().toString()));
                }
                if (!"VERIFIED".equals(backup.status()) && !"RESTORED".equals(backup.status())) {
                    throw new ApiException(409, PluginErrorCode.PLUGIN_DB_RESTORE_SOURCE_INVALID,
                            "Restore source backup is not verified", Map.of(
                                    "backup_id", backup.id().toString(),
                                    "status", backup.status()));
                }
                if (backup.retentionUntil() != null
                        && !backup.retentionUntil().isAfter(Instant.now())) {
                    throw new ApiException(409, PluginErrorCode.PLUGIN_DB_RESTORE_SOURCE_EXPIRED,
                            "Restore source backup is past retention", Map.of(
                                    "retention_until", backup.retentionUntil().toString()));
                }
                String targetDatabase = targetDatabase(connection, pluginKey, request.mode());
                String fingerprintBefore = preflight(connection, backup, request.mode(),
                        targetDatabase, schema);
                UUID runId = UUID.randomUUID();
                String role = support.restoreRoleName(tenantId, pluginKey, runId);
                Instant deadline = Instant.now().plusSeconds(3600);
                insertRun(connection, runId, backup, request.mode(), targetDatabase, schema, role,
                        fingerprintBefore, auditActor);
                support.createRestoreRole(connection, role, schema, targetDatabase, deadline);
                support.insertPendingBinding(connection, role, tenantId, pluginKey, schema,
                        deadline);
                support.audit(connection, tenantId, pluginKey,
                        PluginDbCredentialAction.RESTORE_STARTED.name(), auditActor, null,
                        support.map("restore_run_id", runId.toString(),
                                "backup_id", backup.id().toString(),
                                "mode", request.mode().name(),
                                "target_database", targetDatabase,
                                "target_schema", schema,
                                "reason", request.reason() == null ? "UNSPECIFIED"
                                        : support.truncate(request.reason(), 255)));
                support.audit(connection, tenantId, pluginKey,
                        PluginDbCredentialAction.RESTORE_ROLE_ISSUED.name(), auditActor, null,
                        support.map("restore_run_id", runId.toString(), "role", role));
                support.audit(connection, tenantId, pluginKey,
                        PluginDbCredentialAction.CONTROL_ROLE_USED.name(), auditActor, null,
                        support.map("role", role, "operation", "RESTORE_ROLE_ISSUED"));
                connection.commit();
                throw roleUnavailable(role, deadline);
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

    private PluginDbRestoreRunDescriptor activate(Connection connection, RestoreRun run,
                                                  String actor) {
        String ownerRole = run.schema() + "_owner";
        if (!support.hasRole(connection, run.roleName(), ownerRole, "SET")) {
            failRun(connection, run, PluginErrorCode.PLUGIN_DB_RESTORE_ROLE_UNAVAILABLE, actor);
            connectionCommitQuietly(connection);
            throw new ApiException(503, PluginErrorCode.PLUGIN_DB_RESTORE_ROLE_UNAVAILABLE,
                    "Restore role lacks SET membership on the schema owner",
                    Map.of("schema", run.schema()));
        }
        if (!support.hasDatabasePrivilege(connection, run.roleName(), run.targetDatabase(),
                "CONNECT")) {
            failRun(connection, run, PluginErrorCode.PLUGIN_DB_RESTORE_ROLE_UNAVAILABLE, actor);
            connectionCommitQuietly(connection);
            throw new ApiException(503, PluginErrorCode.PLUGIN_DB_RESTORE_ROLE_UNAVAILABLE,
                    "Restore role cannot connect to the target database", Map.of(
                            "role", run.roleName(), "target_database", run.targetDatabase()));
        }
        if (support.hasDatabasePrivilege(connection, run.roleName(), run.targetDatabase(),
                "CREATE")) {
            failRun(connection, run, PluginErrorCode.PLUGIN_DB_RESTORE_SCHEMA_NOT_READY, actor);
            connectionCommitQuietly(connection);
            throw new ApiException(503, PluginErrorCode.PLUGIN_DB_RESTORE_SCHEMA_NOT_READY,
                    "Restore role must not create schemas or databases",
                    Map.of("target_database", run.targetDatabase()));
        }
        String password = support.randomPassword();
        PluginDbControlSupport.Binding binding = support.binding(connection, run.roleName());
        Instant deadline = binding != null && binding.validUntil() != null
                ? binding.validUntil() : Instant.now().plusSeconds(3600);
        support.activateRole(connection, run.roleName(), password, deadline);
        support.markBindingActive(connection, run.roleName(), deadline);
        try (PreparedStatement statement = connection.prepareStatement("""
                UPDATE core_meta.plugin_db_restore_run
                   SET status = 'RUNNING', role_settings_status = 'APPLIED',
                       role_settings_applied_at = now(), started_at = COALESCE(started_at, now())
                 WHERE id = ? AND status = 'REQUESTED'
                """)) {
            statement.setObject(1, run.id());
            statement.executeUpdate();
        } catch (SQLException e) {
            throw support.mapSql(e);
        }
        support.audit(connection, run.tenantId(), run.pluginKey(),
                PluginDbCredentialAction.RESTORE_ROLE_ISSUED.name(), actor, run.traceId(),
                support.map("restore_run_id", run.id().toString(), "role", run.roleName()));
        support.audit(connection, run.tenantId(), run.pluginKey(),
                PluginDbCredentialAction.CONTROL_ROLE_USED.name(), actor, run.traceId(),
                support.map("role", run.roleName(), "operation", "RESTORE_ROLE_LOGIN"));
        if (PluginDbRestoreMode.RESTORE.name().equals(run.mode())) {
            // Revoke writers first; the contract views are dropped last so a
            // failure before the restore cannot leave consumers with a missing
            // view while the plugin is still serving.
            revokeDirectCredential(run, actor);
            dropContractViews(connection, run, actor);
        }
        String appName = support.applicationName("restore", run.tenantId(), run.pluginKey(),
                support.runSuffix(run.id()));
        BackupInfo backup = backup(connection, run.tenantId(), run.pluginKey(), run.backupId());
        return new PluginDbRestoreRunDescriptor(run.id(), run.backupId(), run.tenantId(),
                run.pluginKey(), PluginDbRestoreMode.valueOf(run.mode()), strategy(run.mode()),
                run.targetDatabase(), run.targetSchema(), true, run.roleName(),
                support.endpoint(run.roleName(), password, appName, run.targetDatabase()),
                deadline, SecretString.of(support.randomPassword()),
                backup == null ? null : backup.locationUri(), run.fingerprintBefore(), deadline);
    }

    private PluginDbRestoreStrategy strategy(String mode) {
        return PluginDbRestoreMode.DRILL.name().equals(mode)
                ? PluginDbRestoreStrategy.DRILL_EMPTY_SCHEMA
                : PluginDbRestoreStrategy.RESTORE_IN_PLACE;
    }

    private void revokeDirectCredential(RestoreRun run, String actor) {
        if (credentialService == null || credentialService.isUnsatisfied()) {
            LOG.debugf("Credential service absent; production credential revoke skipped for %s/%s",
                    run.tenantId(), run.pluginKey());
            return;
        }
        try {
            credentialService.get().revoke(run.tenantId(), run.pluginKey(), null,
                    "RESTORE_STARTED", actor);
        } catch (ApiException e) {
            if (e.getStatusCode() != 404) {
                throw e;
            }
        }
    }

    private void dropContractViews(Connection coreConnection, RestoreRun run, String actor) {
        List<ContractGrant> grants = activeGrants(coreConnection, run.tenantId(), run.pluginKey());
        if (grants.isEmpty()) {
            return;
        }
        try (Connection target = support.openTargetConnection(run.targetDatabase())) {
            target.setAutoCommit(false);
            try {
                for (ContractGrant grant : grants) {
                    support.setLocalRole(target, support.migratorRoleName());
                    support.setLocalRole(target, "openerp_meta");
                    support.execute(target, "DROP VIEW IF EXISTS "
                            + support.quoteIdent(run.schema()) + "."
                            + support.quoteIdent(grant.viewName()));
                    support.resetRole(target);
                    support.audit(coreConnection, run.tenantId(), run.pluginKey(),
                            PluginDbCredentialAction.RESTORE_CONTRACT_VIEW_DROP.name(), actor,
                            run.traceId(), support.map(
                                    "restore_run_id", run.id().toString(),
                                    "backup_id", run.backupId().toString(),
                                    "view_name", grant.viewName(),
                                    "contract_name", grant.contractName(),
                                    "consumer", grant.consumerPlugin()));
                }
                target.commit();
            } catch (SQLException e) {
                support.rollbackQuietly(target);
                throw e;
            }
        } catch (SQLException e) {
            // Fail closed before touching data; the caller transaction rolls
            // back the role activation and the run stays REQUESTED for a retry.
            throw new ApiException(503, PluginErrorCode.PLUGIN_DB_RESTORE_SCHEMA_NOT_READY,
                    "Contract views could not be dropped before restore", Map.of(
                            "target_schema", run.schema()));
        }
    }

    /**
     * Records the plugin restore result, verifies the schema/fingerprint and
     * performs the production post-restore ACL/contract repair. Only then is
     * the run {@code VERIFIED}; a failure keeps the source backup.
     */
    public PluginDbRestoreVerification complete(UUID tenantId, String pluginKey, UUID restoreRunId,
                                                PluginDbRestoreResultRequest request,
                                                String actor) {
        support.requireTenantAndPlugin(tenantId, pluginKey);
        if (restoreRunId == null || request == null || request.status() == null) {
            throw new ApiException(400, PluginErrorCode.PLUGIN_DB_RESTORE_REQUEST_INVALID,
                    "restore_run_id and status are required", Map.of("field", "status"));
        }
        String auditActor = support.actor(actor);
        try (Connection connection = support.openAppConnection()) {
            connection.setAutoCommit(false);
            try {
                support.applyTenant(connection, tenantId);
                RestoreRun run = runForUpdate(connection, tenantId, pluginKey, restoreRunId);
                if (run == null) {
                    throw new ApiException(404, PluginErrorCode.PLUGIN_DB_RESTORE_SOURCE_NOT_FOUND,
                            "Restore run was not found", Map.of(
                                    "restore_run_id", restoreRunId.toString()));
                }
                if (PluginDbRestoreStatus.VERIFIED.name().equals(run.status())) {
                    throw new ApiException(409,
                            PluginErrorCode.PLUGIN_DB_RESTORE_ALREADY_COMPLETED,
                            "Restore run is already verified", Map.of(
                                    "restore_run_id", restoreRunId.toString(),
                                    "status", run.status()));
                }
                if (request.status() != PluginDbRestoreStatus.SUCCEEDED) {
                    failRun(connection, run, support.safeCode(request.errorCode(),
                            PluginErrorCode.PLUGIN_DB_RESTORE_VERIFY_FAILED), auditActor);
                    connection.commit();
                    auditReprovisionSkippedIfNeeded(connection, run, auditActor);
                    cleanupRole(run, auditActor);
                    recordRestoreCompletion(pluginKey, run, "failed");
                    return new PluginDbRestoreVerification(run.id(), run.backupId(),
                            PluginDbRestoreMode.valueOf(run.mode()),
                            PluginDbRestoreStatus.FAILED, false,
                            support.pluginStatus(connection, tenantId, pluginKey));
                }
                String verifyError = verifyRestore(connection, run, request);
                if (verifyError != null) {
                    failRun(connection, run, PluginErrorCode.PLUGIN_DB_RESTORE_VERIFY_FAILED,
                            auditActor);
                    connection.commit();
                    auditReprovisionSkippedIfNeeded(connection, run, auditActor);
                    cleanupRole(run, auditActor);
                    recordRestoreCompletion(pluginKey, run, "failed");
                    throw new ApiException(422,
                            PluginErrorCode.PLUGIN_DB_RESTORE_VERIFY_FAILED,
                            "Restore verification failed", Map.of(
                                    "restore_run_id", run.id().toString(),
                                    "reason", verifyError));
                }
                boolean credentialReissued = false;
                if (PluginDbRestoreMode.RESTORE.name().equals(run.mode())) {
                    try {
                        credentialReissued = reissueCredential(run, auditActor);
                    } catch (RuntimeException e) {
                        failRun(connection, run,
                                PluginErrorCode.PLUGIN_DB_RESTORE_VERIFY_FAILED, auditActor);
                        connection.commit();
                        auditReprovisionSkippedIfNeeded(connection, run, auditActor);
                        cleanupRole(run, auditActor);
                        recordRestoreCompletion(pluginKey, run, "failed");
                        throw new ApiException(422,
                                PluginErrorCode.PLUGIN_DB_RESTORE_VERIFY_FAILED,
                                "Restore credential reissue failed", Map.of(
                                        "restore_run_id", run.id().toString(),
                                        "reason", "CREDENTIAL_REISSUE"));
                    }
                }
                try (PreparedStatement statement = connection.prepareStatement("""
                        UPDATE core_meta.plugin_db_restore_run
                           SET status = 'VERIFIED', finished_at = now(),
                               restored_at = COALESCE(?, restored_at),
                               restored_by = ?, schema_fingerprint_after = ?,
                               error_code = NULL
                         WHERE id = ?
                        """)) {
                    if (request.restoredAt() == null) {
                        statement.setNull(1, java.sql.Types.TIMESTAMP);
                    } else {
                        statement.setTimestamp(1, Timestamp.from(request.restoredAt()));
                    }
                    statement.setString(2, auditActor);
                    statement.setString(3, request.schemaFingerprintAfter());
                    statement.setObject(4, run.id());
                    statement.executeUpdate();
                }
                TenantPluginStatus pluginStatus = support.pluginStatus(connection, tenantId,
                        pluginKey);
                if (PluginDbRestoreMode.DRILL.name().equals(run.mode())) {
                    markDrillPassed(connection, run);
                    support.audit(connection, tenantId, pluginKey,
                            PluginDbCredentialAction.RESTORE_DRILL_SUCCEEDED.name(), auditActor,
                            run.traceId(), support.map(
                                    "restore_run_id", run.id().toString(),
                                    "backup_id", run.backupId().toString(),
                                    "schema_fingerprint", request.schemaFingerprintAfter()));
                } else {
                    support.audit(connection, tenantId, pluginKey,
                            PluginDbCredentialAction.RESTORE_SUCCEEDED.name(), auditActor,
                            run.traceId(), support.map(
                                    "restore_run_id", run.id().toString(),
                                    "backup_id", run.backupId().toString(),
                                    "schema_fingerprint_before", run.fingerprintBefore(),
                                    "schema_fingerprint_after", request.schemaFingerprintAfter(),
                                    "credential_reissued", credentialReissued));
                }
                connection.commit();
                cleanupRole(run, auditActor);
                recordRestoreCompletion(pluginKey, run, "verified");
                if (PluginDbRestoreMode.DRILL.name().equals(run.mode())
                        && support.drillCleanupAfterComplete()) {
                    cleanupDrillDatabase(run.targetDatabase());
                }
                return new PluginDbRestoreVerification(run.id(), run.backupId(),
                        PluginDbRestoreMode.valueOf(run.mode()),
                        PluginDbRestoreStatus.VERIFIED, credentialReissued, pluginStatus);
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

    private void recordRestoreCompletion(String pluginKey, RestoreRun run, String status) {
        if (metrics == null) {
            return;
        }
        long durationNanos = run.startedAt() != null
                ? Math.max(0L, java.time.Duration.between(run.startedAt(), Instant.now()).toNanos())
                : 0L;
        metrics.recordRestoreRun(pluginKey, run.mode(), status, durationNanos);
        if (PluginDbRestoreMode.DRILL.name().equals(run.mode())) {
            metrics.recordRestoreDrill(pluginKey, status);
        }
    }

    // ------------------------------------------------------------------
    // Preflight (M-06)
    // ------------------------------------------------------------------

    private String preflight(Connection coreConnection, BackupInfo backup,
                             PluginDbRestoreMode mode, String targetDatabase, String schema) {
        if (!support.databaseExists(coreConnection, targetDatabase)) {
            throw new ApiException(503, PluginErrorCode.PLUGIN_DB_RESTORE_DRILL_UNAVAILABLE,
                    "Restore target database is unavailable", Map.of(
                            "target_database", targetDatabase));
        }
        String databaseOwner = support.databaseOwner(coreConnection, targetDatabase);
        if (databaseOwner != null && databaseOwner.startsWith("prs_")) {
            throw new ApiException(409, PluginErrorCode.PLUGIN_DB_RESTORE_OWNER_NOT_MIGRATED,
                    "Restore target database must not be owned by a restore role",
                    Map.of("target_database", targetDatabase));
        }
        if (support.publicHasDatabasePrivilege(coreConnection, targetDatabase, "CONNECT")
                || support.publicHasDatabasePrivilege(coreConnection, targetDatabase, "CREATE")) {
            throw new ApiException(503, PluginErrorCode.PLUGIN_DB_RESTORE_SCHEMA_NOT_READY,
                    "PUBLIC database privileges were not revoked", Map.of(
                            "target_database", targetDatabase));
        }
        String fingerprint;
        try (Connection target = support.openTargetConnection(targetDatabase)) {
            if (!support.schemaExists(target, schema)) {
                throw new ApiException(503, PluginErrorCode.PLUGIN_DB_RESTORE_SCHEMA_NOT_READY,
                        "Restore target schema does not exist", Map.of("target_schema", schema));
            }
            if (!(schema + "_owner").equals(support.schemaOwner(target, schema))) {
                throw new ApiException(409, PluginErrorCode.PLUGIN_DB_RESTORE_OWNER_NOT_MIGRATED,
                        "Restore target schema owner is not the generated owner",
                        Map.of("target_schema", schema));
            }
            if (mode == PluginDbRestoreMode.DRILL && !support.schemaIsEmpty(target, schema)) {
                throw new ApiException(503, PluginErrorCode.PLUGIN_DB_RESTORE_SCHEMA_NOT_READY,
                        "Drill target schema must be empty", Map.of("target_schema", schema));
            }
            if (support.businessObjectOwnerIssues(target, schema) > 0
                    || support.nonContractViewOwnerIssues(target, schema) > 0
                    || support.functionOwnerIssues(target, schema) > 0
                    || support.typeOwnerIssues(target, schema) > 0) {
                throw new ApiException(409, PluginErrorCode.PLUGIN_DB_RESTORE_OWNER_NOT_MIGRATED,
                        "Restore target contains objects not owned by the schema owner",
                        Map.of("target_schema", schema));
            }
            if (support.contractViewOwnerIssues(target, schema) > 0) {
                throw new ApiException(503, PluginErrorCode.PLUGIN_DB_RESTORE_SCHEMA_NOT_READY,
                        "Contract view is not owned by openerp_meta", Map.of(
                                "target_schema", schema));
            }
            fingerprint = mode == PluginDbRestoreMode.DRILL
                    ? backup.schemaFingerprint()
                    : support.schemaFingerprint(target, schema);
        } catch (SQLException e) {
            if ("3D000".equals(e.getSQLState())) {
                throw new ApiException(503,
                        PluginErrorCode.PLUGIN_DB_RESTORE_DRILL_UNAVAILABLE,
                        "Restore target database is unavailable", Map.of(
                                "target_database", targetDatabase, "sql_state", "3D000"));
            }
            throw support.mapSql(e);
        }
        return fingerprint;
    }

    // ------------------------------------------------------------------
    // Completion verification / repair
    // ------------------------------------------------------------------

    private String verifyRestore(Connection coreConnection, RestoreRun run,
                                 PluginDbRestoreResultRequest request) {
        if (!support.isSha256(request.schemaFingerprintAfter())) {
            return "FINGERPRINT_INVALID";
        }
        BackupInfo backup = backup(coreConnection, run.tenantId(), run.pluginKey(), run.backupId());
        if (backup == null) {
            return "SOURCE_MISSING";
        }
        try (Connection target = support.openTargetConnection(run.targetDatabase())) {
            String actual = support.schemaFingerprint(target, run.schema());
            if (!request.schemaFingerprintAfter().equals(actual)
                    || !actual.equals(backup.schemaFingerprint())) {
                return "FINGERPRINT_MISMATCH";
            }
            if (PluginDbRestoreMode.RESTORE.name().equals(run.mode())
                    && run.fingerprintBefore() != null
                    && !run.fingerprintBefore().equals(actual)) {
                return "PRODUCTION_FINGERPRINT_CHANGED";
            }
            if (PluginDbRestoreMode.RESTORE.name().equals(run.mode())) {
                String repairError = postRestoreRepair(target, coreConnection, run);
                if (repairError != null) {
                    return repairError;
                }
            } else if (!verifyOwnerAccess(target, run.schema())) {
                return "OWNER_ACCESS_FAILED";
            }
        } catch (SQLException e) {
            if ("3D000".equals(e.getSQLState())) {
                return "TARGET_DATABASE_MISSING";
            }
            return "TARGET_UNAVAILABLE";
        }
        return null;
    }

    private String postRestoreRepair(Connection target, Connection coreConnection,
                                     RestoreRun run) {
        String schema = run.schema();
        String appRole = schema + "_app";
        String backupRole = schema + "_backup";
        List<ContractGrant> grants = activeGrants(coreConnection, run.tenantId(), run.pluginKey());
        try {
            target.setAutoCommit(false);
            try {
                support.setLocalRole(target, support.migratorRoleName());
                support.setLocalRole(target, schema + "_owner");
                support.execute(target, "GRANT USAGE ON SCHEMA " + support.quoteIdent(schema)
                        + " TO " + support.quoteIdent(appRole) + ", "
                        + support.quoteIdent(backupRole) + ", openerp_meta");
                support.execute(target, "GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA "
                        + support.quoteIdent(schema) + " TO " + support.quoteIdent(appRole));
                support.execute(target, "GRANT USAGE, SELECT ON ALL SEQUENCES IN SCHEMA "
                        + support.quoteIdent(schema) + " TO " + support.quoteIdent(appRole));
                support.execute(target, "GRANT SELECT ON ALL TABLES IN SCHEMA "
                        + support.quoteIdent(schema) + " TO " + support.quoteIdent(backupRole));
                support.execute(target, "GRANT SELECT ON ALL SEQUENCES IN SCHEMA "
                        + support.quoteIdent(schema) + " TO " + support.quoteIdent(backupRole));
                support.execute(target, "ALTER DEFAULT PRIVILEGES FOR ROLE "
                        + support.quoteIdent(schema + "_owner") + " IN SCHEMA "
                        + support.quoteIdent(schema)
                        + " GRANT SELECT, INSERT, UPDATE, DELETE ON TABLES TO "
                        + support.quoteIdent(appRole));
                support.execute(target, "ALTER DEFAULT PRIVILEGES FOR ROLE "
                        + support.quoteIdent(schema + "_owner") + " IN SCHEMA "
                        + support.quoteIdent(schema)
                        + " GRANT USAGE, SELECT ON SEQUENCES TO " + support.quoteIdent(appRole));
                for (ContractGrant grant : grants) {
                    PluginDbContractCatalog.ContractSpec spec = PluginDbContractCatalog
                            .find(grant.contractName(), grant.contractVersion()).orElse(null);
                    if (spec == null) {
                        continue;
                    }
                    support.execute(target, "GRANT USAGE ON SCHEMA " + support.quoteIdent(schema)
                            + " TO openerp_meta");
                    support.execute(target, "GRANT SELECT (" + columnCsv(spec) + ") ON "
                            + support.quoteIdent(schema) + "."
                            + support.quoteIdent(spec.sourceTable()) + " TO openerp_meta");
                    String consumerRole = support.schemaName(run.tenantId(),
                            grant.consumerPlugin()) + "_app";
                    support.resetRole(target);
                    support.setLocalRole(target, support.migratorRoleName());
                    support.setLocalRole(target, "openerp_meta");
                    support.execute(target, "GRANT EXECUTE ON FUNCTION"
                            + " public.op_plugin_tenant() TO " + support.quoteIdent(consumerRole));
                    support.resetRole(target);
                    support.setLocalRole(target, support.migratorRoleName());
                    support.setLocalRole(target, schema + "_owner");
                }
                support.resetRole(target);
                target.commit();
            } catch (SQLException e) {
                support.rollbackQuietly(target);
                throw e;
            }
        } catch (SQLException e) {
            LOG.warnf("Post-restore ACL repair failed for %s: state=%s", schema,
                    e.getSQLState());
            return "ACL_REGRANT_FAILED";
        }
        for (ContractGrant grant : grants) {
            if (contractViewService == null) {
                return "CONTRACT_VIEW_SERVICE_UNAVAILABLE";
            }
            try {
                contractViewService.provision(run.tenantId(), grant.consumerPlugin(),
                        grant.contractName(), grant.contractVersion(), run.id().toString());
                support.auditInNewTransaction(run.tenantId(), run.pluginKey(),
                        PluginDbCredentialAction.RESTORE_CONTRACT_VIEW_REPROVISION.name(),
                        run.requestedBy(), run.traceId(), support.map(
                                "restore_run_id", run.id().toString(),
                                "backup_id", run.backupId().toString(),
                                "view_name", grant.viewName(),
                                "contract_name", grant.contractName(),
                                "consumer", grant.consumerPlugin()));
            } catch (RuntimeException e) {
                LOG.warnf("Contract view reprovision failed for %s/%s: %s",
                        run.pluginKey(), grant.viewName(), e.getMessage());
                return "CONTRACT_VIEW_REPROVISION_FAILED";
            }
        }
        if (!verifyAppAccess(target, run, grants)) {
            return "POST_RESTORE_VERIFY_FAILED";
        }
        return null;
    }

    private boolean verifyAppAccess(Connection target, RestoreRun run,
                                    List<ContractGrant> grants) {
        String appRole = run.schema() + "_app";
        try {
            if (!roleExists(target, appRole)) {
                return true;
            }
            for (String table : relationalTables(target, run.schema())) {
                if (!hasTablePrivilege(target, appRole, run.schema(), table, "SELECT")) {
                    LOG.warnf("Post-restore verify: %s lacks SELECT on %s.%s",
                            appRole, run.schema(), table);
                    return false;
                }
                if (!selectCount(target, appRole, run.schema(), table)) {
                    LOG.warnf("Post-restore verify: %s cannot select %s.%s",
                            appRole, run.schema(), table);
                    return false;
                }
            }
            for (ContractGrant grant : grants) {
                String consumerSchema = support.schemaName(run.tenantId(), grant.consumerPlugin());
                String consumerRole = consumerSchema + "_app";
                if (!roleExists(target, consumerRole)) {
                    continue;
                }
                if (!hasTablePrivilege(target, consumerRole, run.schema(), grant.viewName(),
                        "SELECT")) {
                    LOG.warnf("Post-restore verify: %s lacks SELECT on view %s.%s",
                            consumerRole, run.schema(), grant.viewName());
                    return false;
                }
                if (!selectCount(target, consumerRole, run.schema(), grant.viewName())) {
                    LOG.warnf("Post-restore verify: %s cannot select view %s.%s",
                            consumerRole, run.schema(), grant.viewName());
                    return false;
                }
            }
            return true;
        } catch (SQLException e) {
            LOG.warnf("Post-restore access verification failed: state=%s", e.getSQLState());
            return false;
        }
    }

    private boolean verifyOwnerAccess(Connection target, String schema) {
        try {
            for (String table : relationalTables(target, schema)) {
                if (!selectCount(target, schema + "_owner", schema, table)) {
                    return false;
                }
            }
            return true;
        } catch (SQLException e) {
            return false;
        }
    }

    private List<String> relationalTables(Connection connection, String schema)
            throws SQLException {
        List<String> tables = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement("""
                SELECT c.relname FROM pg_class c
                  JOIN pg_namespace n ON n.oid = c.relnamespace
                 WHERE n.nspname = ? AND c.relkind IN ('r', 'p')
                 ORDER BY c.relname
                """)) {
            statement.setString(1, schema);
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    tables.add(rows.getString(1));
                }
            }
        }
        return tables;
    }

    private boolean hasTablePrivilege(Connection connection, String role, String schema,
                                      String object, String privilege) {
        try (PreparedStatement statement = connection.prepareStatement("""
                SELECT has_table_privilege(CAST(? AS name), CAST(? AS regclass), CAST(? AS text))
                """)) {
            statement.setString(1, role);
            statement.setString(2, schema + "." + object);
            statement.setString(3, privilege);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next() && rows.getBoolean(1);
            }
        } catch (SQLException e) {
            return false;
        }
    }

    private boolean selectCount(Connection connection, String role, String schema, String object)
            throws SQLException {
        boolean previous = connection.getAutoCommit();
        try {
            connection.setAutoCommit(false);
            try {
                support.setLocalRole(connection, role);
                try (Statement statement = connection.createStatement();
                     ResultSet rows = statement.executeQuery("SELECT count(*) FROM "
                             + support.quoteIdent(schema) + "." + support.quoteIdent(object))) {
                    rows.next();
                    return true;
                }
            } finally {
                // Roll back even after a permission/query failure so the shared
                // verification connection never enters an aborted transaction.
                connection.rollback();
            }
        } finally {
            connection.setAutoCommit(previous);
        }
    }

    private boolean roleExists(Connection connection, String role) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT 1 FROM pg_roles WHERE rolname = ?")) {
            statement.setString(1, role);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next();
            }
        }
    }

    private String columnCsv(PluginDbContractCatalog.ContractSpec spec) {
        List<String> quoted = new ArrayList<>();
        for (String column : spec.sourceColumns()) {
            quoted.add(support.quoteIdent(column));
        }
        return String.join(", ", quoted);
    }

    private boolean reissueCredential(RestoreRun run, String actor) {
        if (credentialService == null || credentialService.isUnsatisfied()) {
            LOG.warnf("Credential service absent; production restore %s left without a reissue",
                    run.id());
            return false;
        }
        try {
            credentialService.get().issue(run.tenantId(), run.pluginKey(), actor, "1.0",
                    PluginDbConnectionPurpose.READ_WRITE);
            return true;
        } catch (ApiException e) {
            if (PluginErrorCode.PLUGIN_DB_LOG_SETTINGS_PENDING.equals(e.getCode())) {
                // Two-phase DBA gate (M-02): pending pdb_* role is staged and awaits DBA
                // SUSET settings before the plugin's next POST /connections activates it.
                LOG.infof("Production restore %s staged pending DBA settings for reissued credential",
                        run.id());
                return false;
            }
            throw e;
        }
    }

    private void markDrillPassed(Connection connection, RestoreRun run) {
        try (PreparedStatement statement = connection.prepareStatement("""
                UPDATE core_meta.plugin_db_backup
                   SET restore_test_status = 'PASS', restore_tested_at = now()
                 WHERE id = ?
                """)) {
            statement.setObject(1, run.backupId());
            statement.executeUpdate();
        } catch (SQLException e) {
            throw support.mapSql(e);
        }
        try (PreparedStatement statement = connection.prepareStatement("""
                UPDATE core_meta.plugin_db_health
                   SET last_restore_drill_at = now(), restore_drill_status = 'PASS'
                 WHERE tenant_id = ? AND plugin_key = ?
                """)) {
            statement.setObject(1, run.tenantId());
            statement.setString(2, run.pluginKey());
            statement.executeUpdate();
        } catch (SQLException e) {
            throw support.mapSql(e);
        }
    }

    // ------------------------------------------------------------------
    // Cleanup / list
    // ------------------------------------------------------------------

    /** Drops a drill database; called by the runbook/test harness after QA evidence. */
    public void cleanupDrillDatabase(String database) {
        if (database == null || database.isBlank()) {
            return;
        }
        try (Connection admin = support.openAdminConnection()) {
            String current = support.currentDatabase(admin);
            if (database.equals(current)) {
                throw new ApiException(409, PluginErrorCode.PLUGIN_DB_RESTORE_REQUEST_INVALID,
                        "Refusing to drop the current database", Map.of(
                                "target_database", database));
            }
            support.execute(admin, "DROP DATABASE IF EXISTS " + support.quoteIdent(database)
                    + " WITH (FORCE)");
        } catch (SQLException e) {
            throw support.mapSql(e);
        }
    }

    public RestorePage list(UUID tenantId, String pluginKey, String status, int page, int size,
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
            long total;
            try (PreparedStatement statement = connection.prepareStatement(
                    "SELECT count(*) FROM core_meta.plugin_db_restore_run"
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
            List<PluginDbRestoreRunListItem> items = new ArrayList<>();
            try (PreparedStatement statement = connection.prepareStatement("""
                    SELECT id, backup_id, tenant_id, mode, status, requested_at, finished_at,
                           error_code
                      FROM core_meta.plugin_db_restore_run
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
                        items.add(new PluginDbRestoreRunListItem(
                                (UUID) rows.getObject(1), (UUID) rows.getObject(2),
                                (UUID) rows.getObject(3),
                                PluginDbRestoreMode.valueOf(rows.getString(4)),
                                PluginDbRestoreStatus.valueOf(rows.getString(5)),
                                support.instant(rows.getTimestamp(6)),
                                support.instant(rows.getTimestamp(7)), rows.getString(8)));
                    }
                }
            }
            connection.commit();
            return new RestorePage(items, page, size, total);
        } catch (SQLException e) {
            throw new ApiException(503, PluginErrorCode.PLUGIN_DB_CONNECTION_UNAVAILABLE,
                    "Plugin database connection is unavailable");
        }
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private String targetDatabase(Connection connection, String pluginKey, PluginDbRestoreMode mode) {
        if (mode == PluginDbRestoreMode.DRILL) {
            String drill = support.drillDatabase();
            if (drill.isBlank()) {
                throw new ApiException(503, PluginErrorCode.PLUGIN_DB_RESTORE_DRILL_UNAVAILABLE,
                        "No pre-provisioned drill database is configured", Map.of(
                                "plugin_key", pluginKey));
            }
            return drill;
        }
        String configured = support.endpointDefaults().database();
        return configured == null || configured.isBlank()
                ? support.currentDatabase(connection) : configured;
    }

    private BackupInfo backupForUpdate(Connection connection, UUID tenantId, String pluginKey,
                                       UUID backupId) {
        try (PreparedStatement statement = connection.prepareStatement("""
                SELECT id, tenant_id, plugin_key, schema_name, status, location_uri, key_id,
                       schema_fingerprint, retention_until
                  FROM core_meta.plugin_db_backup
                 WHERE id = ? AND tenant_id = ? AND plugin_key = ?
                 FOR UPDATE
                """)) {
            statement.setObject(1, backupId);
            statement.setObject(2, tenantId);
            statement.setString(3, pluginKey);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next() ? backupRow(rows) : null;
            }
        } catch (SQLException e) {
            throw support.mapSql(e);
        }
    }

    private BackupInfo backup(Connection connection, UUID tenantId, String pluginKey,
                              UUID backupId) {
        try (PreparedStatement statement = connection.prepareStatement("""
                SELECT id, tenant_id, plugin_key, schema_name, status, location_uri, key_id,
                       schema_fingerprint, retention_until
                  FROM core_meta.plugin_db_backup
                 WHERE id = ? AND tenant_id = ? AND plugin_key = ?
                """)) {
            statement.setObject(1, backupId);
            statement.setObject(2, tenantId);
            statement.setString(3, pluginKey);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next() ? backupRow(rows) : null;
            }
        } catch (SQLException e) {
            throw support.mapSql(e);
        }
    }

    private BackupInfo backupRow(ResultSet rows) throws SQLException {
        return new BackupInfo((UUID) rows.getObject(1), (UUID) rows.getObject(2),
                rows.getString(3), rows.getString(4), rows.getString(5), rows.getString(6),
                rows.getString(7), rows.getString(8),
                support.instant(rows.getTimestamp(9)));
    }

    private RestoreRun pendingRun(Connection connection, UUID tenantId, String pluginKey) {
        try (PreparedStatement statement = connection.prepareStatement("""
                SELECT id, backup_id, tenant_id, plugin_key, schema_name, mode,
                       target_database, target_schema, restore_role_name,
                       role_settings_status, status, requested_at, started_at, finished_at,
                       restored_at, restored_by, schema_fingerprint_before,
                       schema_fingerprint_after, error_code, trace_id, requested_by
                  FROM core_meta.plugin_db_restore_run
                 WHERE tenant_id = ? AND plugin_key = ?
                   AND status = 'REQUESTED' AND role_settings_status = 'PENDING_DBA'
                 ORDER BY requested_at DESC
                 LIMIT 1
                 FOR UPDATE
                """)) {
            statement.setObject(1, tenantId);
            statement.setString(2, pluginKey);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next() ? restoreRun(rows) : null;
            }
        } catch (SQLException e) {
            throw support.mapSql(e);
        }
    }

    private RestoreRun runForUpdate(Connection connection, UUID tenantId, String pluginKey,
                                    UUID runId) {
        try (PreparedStatement statement = connection.prepareStatement("""
                SELECT id, backup_id, tenant_id, plugin_key, schema_name, mode,
                       target_database, target_schema, restore_role_name,
                       role_settings_status, status, requested_at, started_at, finished_at,
                       restored_at, restored_by, schema_fingerprint_before,
                       schema_fingerprint_after, error_code, trace_id, requested_by
                  FROM core_meta.plugin_db_restore_run
                 WHERE id = ? AND tenant_id = ? AND plugin_key = ?
                 FOR UPDATE
                """)) {
            statement.setObject(1, runId);
            statement.setObject(2, tenantId);
            statement.setString(3, pluginKey);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next() ? restoreRun(rows) : null;
            }
        } catch (SQLException e) {
            throw support.mapSql(e);
        }
    }

    private RestoreRun restoreRun(ResultSet rows) throws SQLException {
        return new RestoreRun((UUID) rows.getObject(1), (UUID) rows.getObject(2),
                (UUID) rows.getObject(3), rows.getString(4), rows.getString(5),
                rows.getString(6), rows.getString(7), rows.getString(8), rows.getString(9),
                rows.getString(10), rows.getString(11), support.instant(rows.getTimestamp(12)),
                support.instant(rows.getTimestamp(13)), support.instant(rows.getTimestamp(14)),
                support.instant(rows.getTimestamp(15)), rows.getString(16), rows.getString(17),
                rows.getString(18), rows.getString(19), rows.getString(20), rows.getString(21));
    }

    private void insertRun(Connection connection, UUID runId, BackupInfo backup,
                           PluginDbRestoreMode mode, String targetDatabase, String schema,
                           String role, String fingerprintBefore, String requestedBy) {
        try (PreparedStatement statement = connection.prepareStatement("""
                INSERT INTO core_meta.plugin_db_restore_run
                    (id, backup_id, tenant_id, plugin_key, schema_name, mode, target_database,
                     target_schema, restore_role_name, role_settings_status, status,
                     schema_fingerprint_before, requested_by)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, 'PENDING_DBA', 'REQUESTED', ?, ?)
                """)) {
            statement.setObject(1, runId);
            statement.setObject(2, backup.id());
            statement.setObject(3, backup.tenantId());
            statement.setString(4, backup.pluginKey());
            statement.setString(5, schema);
            statement.setString(6, mode.name());
            statement.setString(7, targetDatabase);
            statement.setString(8, schema);
            statement.setString(9, role);
            statement.setString(10, fingerprintBefore);
            statement.setString(11, requestedBy);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw support.mapSql(e);
        }
    }

    private void failRun(Connection connection, RestoreRun run, String errorCode, String actor) {
        try (PreparedStatement statement = connection.prepareStatement("""
                UPDATE core_meta.plugin_db_restore_run
                   SET status = 'FAILED', finished_at = now(), error_code = ?
                 WHERE id = ? AND status <> 'VERIFIED'
                """)) {
            statement.setString(1, support.safeCode(errorCode,
                    PluginErrorCode.PLUGIN_DB_RESTORE_VERIFY_FAILED));
            statement.setObject(2, run.id());
            statement.executeUpdate();
        } catch (SQLException e) {
            throw support.mapSql(e);
        }
        String action = PluginDbRestoreMode.DRILL.name().equals(run.mode())
                ? PluginDbCredentialAction.RESTORE_DRILL_FAILED.name()
                : PluginDbCredentialAction.RESTORE_FAILED.name();
        support.audit(connection, run.tenantId(), run.pluginKey(), action, actor, run.traceId(),
                support.map("restore_run_id", run.id().toString(),
                        "backup_id", run.backupId().toString(),
                        "error_code", support.safeCode(errorCode,
                                PluginErrorCode.PLUGIN_DB_RESTORE_VERIFY_FAILED)));
    }

    private void auditReprovisionSkippedIfNeeded(Connection coreConnection, RestoreRun run,
                                                 String actor) {
        if (!PluginDbRestoreMode.RESTORE.name().equals(run.mode())) {
            return;
        }
        List<ContractGrant> grants = activeGrants(coreConnection, run.tenantId(), run.pluginKey());
        if (grants.isEmpty()) {
            return;
        }
        try (Connection target = support.openTargetConnection(run.targetDatabase())) {
            for (ContractGrant grant : grants) {
                if (!viewExists(target, run.schema(), grant.viewName())) {
                    support.audit(coreConnection, run.tenantId(), run.pluginKey(),
                            PluginDbCredentialAction.RESTORE_CONTRACT_VIEW_REPROVISION_SKIPPED
                                    .name(), actor, run.traceId(), support.map(
                                    "restore_run_id", run.id().toString(),
                                    "backup_id", run.backupId().toString(),
                                    "view_name", grant.viewName(),
                                    "contract_name", grant.contractName(),
                                    "error_code", run.errorCode() == null
                                            ? PluginErrorCode.PLUGIN_DB_RESTORE_VERIFY_FAILED
                                            : run.errorCode()));
                }
            }
        } catch (SQLException | RuntimeException e) {
            LOG.debugf("Reprovision-skipped audit failed for %s: %s", run.id(), e.getMessage());
        }
    }

    private boolean viewExists(Connection connection, String schema, String view) {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT 1 FROM pg_class c JOIN pg_namespace n ON n.oid = c.relnamespace"
                        + " WHERE n.nspname = ? AND c.relname = ? AND c.relkind = 'v'")) {
            statement.setString(1, schema);
            statement.setString(2, view);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next();
            }
        } catch (SQLException e) {
            return false;
        }
    }

    private List<ContractGrant> activeGrants(Connection connection, UUID tenantId,
                                             String producerPlugin) {
        List<ContractGrant> grants = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement("""
                SELECT consumer_plugin, contract_name, contract_version, view_name
                  FROM core_meta.plugin_cross_plugin_grant
                 WHERE tenant_id = ? AND producer_plugin = ? AND status = 'ACTIVE'
                 ORDER BY contract_name, contract_version
                """)) {
            statement.setObject(1, tenantId);
            statement.setString(2, producerPlugin);
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    grants.add(new ContractGrant(rows.getString(1), rows.getString(2),
                            rows.getString(3), rows.getString(4)));
                }
            }
        } catch (SQLException e) {
            throw support.mapSql(e);
        }
        return grants;
    }

    private void cleanupRole(RestoreRun run, String actor) {
        try {
            support.dropDynamicRole(run.roleName(), run.targetDatabase());
            support.markBindingRevokedInNewTransaction(run.tenantId(), run.roleName());
            support.auditInNewTransaction(run.tenantId(), run.pluginKey(),
                    PluginDbCredentialAction.RESTORE_ROLE_REVOKED.name(), actor, run.traceId(),
                    support.map("restore_run_id", run.id().toString(), "role", run.roleName()));
        } catch (RuntimeException e) {
            LOG.warnf("Restore role cleanup failed for %s: code=%s state=%s",
                    run.roleName(), support.errorCode(e), support.sqlState(e));
        }
    }

    private ApiException roleUnavailable(String role, Instant deadline) {
        return new ApiException(503, PluginErrorCode.PLUGIN_DB_RESTORE_ROLE_UNAVAILABLE,
                "Restore role is waiting for DBA logging settings", support.map(
                        "role", role,
                        "settings_deadline", deadline == null ? "" : deadline.toString()));
    }

    private void connectionCommitQuietly(Connection connection) {
        try {
            connection.commit();
        } catch (SQLException ignored) {
            // best effort
        }
    }

    private String normalizeStatus(String status) {
        if (status == null || status.isBlank()) {
            return null;
        }
        try {
            return PluginDbRestoreStatus.valueOf(status.trim().toUpperCase(Locale.ROOT)).name();
        } catch (IllegalArgumentException e) {
            throw new ApiException(400, PluginErrorCode.PLUGIN_DB_REQUEST_INVALID,
                    "Restore status filter is invalid");
        }
    }

    private String orderBy(String sort) {
        if (sort == null || sort.isBlank()) {
            return "requested_at DESC";
        }
        String[] parts = sort.split(",");
        String column = parts[0].trim().toLowerCase(Locale.ROOT);
        String direction = parts.length > 1 && "asc".equalsIgnoreCase(parts[1].trim())
                ? "ASC" : "DESC";
        return switch (column) {
            case "requested_at" -> "requested_at " + direction;
            case "finished_at" -> "finished_at " + direction;
            case "status" -> "status " + direction;
            default -> throw new ApiException(400, PluginErrorCode.PLUGIN_DB_REQUEST_INVALID,
                    "Restore sort field is invalid");
        };
    }
}
