package com.vn9melody.openerp.modules.plugin.db.proof;

import com.vn9melody.openerp.core.api.ApiException;
import com.vn9melody.openerp.modules.plugin.api.PluginErrorCode;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbAttestationVerificationMethod;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbCredentialAction;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbProofOperation;
import com.vn9melody.openerp.modules.plugin.db.backup.PluginDbBackupArtifactVerifier;
import com.vn9melody.openerp.modules.plugin.db.backup.PluginDbControlSupport;
import com.vn9melody.openerp.modules.plugin.db.dto.PluginDbBackupProofToken;
import com.vn9melody.openerp.modules.plugin.db.dto.SecretString;
import com.vn9melody.openerp.modules.plugin.db.metrics.PluginDbMetrics;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;
import java.util.UUID;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

/**
 * Backup proof verifier and gate (DES-DB-S21-001 0.8 sections 4.4-4.5 and
 * 11.4; DES-API-S21-001 0.8 section 10.6; M-07).
 *
 * <p>Issuance is two-step and fail-closed: Core loads a {@code VERIFIED}/
 * {@code RESTORED} backup, checks scope/freshness/retention/key registry and
 * really HEADs the artifact/checksum, then calls
 * {@code op_issue_backup_proof_attestation} under
 * {@code SET LOCAL ROLE openerp_verifier}. The returned 256-bit token is kept
 * only in memory (hash stored in the database, never the token) and is
 * consumed by {@code op_assert_backup_proof} inside the DDL transaction.
 * Metadata alone can never pass the gate.</p>
 */
@ApplicationScoped
public class PluginDbBackupProofService {

    private static final Logger LOG = Logger.getLogger(PluginDbBackupProofService.class);

    private static final String ACTION_CHECK = "BACKUP_PROOF_CHECK";
    private static final String ACTION_DENIED = "BACKUP_PROOF_DENIED";
    private static final String ACTION_TOKEN_REJECTED = "BACKUP_PROOF_TOKEN_REJECTED";
    private static final String ACTION_VERIFIER_ROLE_USED = "VERIFIER_ROLE_USED";

    @Inject
    PluginDbControlSupport support;

    @Inject
    PluginDbBackupArtifactVerifier artifactVerifier;

    @Inject
    PluginDbMetrics metrics;

    @ConfigProperty(name = "openerp.plugin.db.backup.proof-token-ttl-seconds",
            defaultValue = "300")
    int proofTokenTtlSeconds;

    private record ProofBackup(UUID id, UUID tenantId, String pluginKey, String schema,
                               String status, String keyId, String locationUri,
                               String artifactSha256, long artifactSizeBytes,
                               String manifestSha256, String schemaFingerprint,
                               Instant takenAt, Instant retentionUntil) {}

    /**
     * Verifies the real artifact and issues a one-time attestation token.
     *
     * @return in-memory token; never logged, persisted raw or returned by HTTP
     */
    public PluginDbBackupProofToken issueProof(UUID tenantId, String pluginKey, String schema,
                                               PluginDbProofOperation operation, String actor,
                                               String traceId) {
        support.requireTenantAndPlugin(tenantId, pluginKey);
        if (schema == null || schema.isBlank() || operation == null) {
            throw new ApiException(400, PluginErrorCode.PLUGIN_DB_BACKUP_PROOF_TOKEN_INVALID,
                    "Proof scope and operation are required", Map.of());
        }
        int ttl = Math.max(60, Math.min(900, proofTokenTtlSeconds));
        String auditActor = support.actor(actor);
        try (Connection connection = support.openAppConnection()) {
            connection.setAutoCommit(false);
            try {
                support.applyTenant(connection, tenantId);
                ProofBackup backup = proofBackup(connection, tenantId, pluginKey, schema);
                if (backup == null) {
                    throw new ApiException(409,
                            PluginErrorCode.PLUGIN_DB_BACKUP_PROOF_REQUIRED,
                            "No verified backup exists for this scope", Map.of(
                                    "tenant_id", tenantId.toString(),
                                    "plugin_key", pluginKey,
                                    "schema", schema));
                }
                PluginDbControlSupport.Policy policy = support.policy(connection, tenantId,
                        pluginKey);
                Instant now = Instant.now();
                if (backup.takenAt().isBefore(now.minusSeconds(
                        policy.proofMaxAgeHours() * 3600L))) {
                    throw new ApiException(409, PluginErrorCode.PLUGIN_DB_BACKUP_PROOF_STALE,
                            "Backup proof is stale", Map.of("backup_id", backup.id().toString()));
                }
                if (backup.takenAt().isAfter(now.plusSeconds(300))) {
                    throw new ApiException(422,
                            PluginErrorCode.PLUGIN_DB_BACKUP_PROOF_UNVERIFIABLE,
                            "Backup taken_at is in the future", Map.of(
                                    "backup_id", backup.id().toString()));
                }
                if (!backup.retentionUntil().isAfter(now.plusSeconds(
                        policy.restoreWindowDays() * 86_400L))) {
                    throw new ApiException(409, PluginErrorCode.PLUGIN_DB_BACKUP_PROOF_EXPIRED,
                            "Backup proof is past the restore window", Map.of(
                                    "backup_id", backup.id().toString()));
                }
                if (!keyActive(connection, tenantId, pluginKey, backup.keyId())) {
                    throw new ApiException(422,
                            PluginErrorCode.PLUGIN_DB_BACKUP_PROOF_UNVERIFIABLE,
                            "Backup encryption key is not active", Map.of(
                                    "backup_id", backup.id().toString(),
                                    "key_id", backup.keyId()));
                }
                if (!backup.schemaFingerprint().equals(
                        support.schemaFingerprint(connection, schema))) {
                    throw new ApiException(409, PluginErrorCode.PLUGIN_DB_BACKUP_PROOF_MISMATCH,
                            "Backup fingerprint does not match the current schema", Map.of(
                                    "backup_id", backup.id().toString()));
                }
                PluginDbBackupArtifactVerifier.ArtifactInfo artifact;
                try {
                    artifact = artifactVerifier.verify(backup.locationUri(),
                            backup.artifactSizeBytes(), backup.artifactSha256(),
                            backup.manifestSha256());
                } catch (ApiException e) {
                    throw new ApiException(422,
                            PluginErrorCode.PLUGIN_DB_BACKUP_PROOF_UNVERIFIABLE,
                            "Backup artifact could not be verified", Map.of(
                                    "backup_id", backup.id().toString(),
                                    "reason", e.getCode()));
                }
                byte[] raw = support.randomBytes(32);
                String token = Base64.getUrlEncoder().withoutPadding().encodeToString(raw);
                String tokenHash = support.sha256Hex(token.getBytes(StandardCharsets.UTF_8));
                support.setLocalRole(connection, support.verifierRoleName());
                UUID attestationId;
                try (PreparedStatement statement = connection.prepareStatement("""
                        SELECT core_meta.op_issue_backup_proof_attestation(
                                   ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                        """)) {
                    statement.setObject(1, backup.id());
                    statement.setString(2, operation.name());
                    statement.setString(3, tokenHash);
                    statement.setString(4, artifact.etag());
                    statement.setString(5, artifact.versionId());
                    statement.setString(6,
                            PluginDbAttestationVerificationMethod.STORAGE_HEAD_SHA256.name());
                    statement.setTimestamp(7, Timestamp.from(artifact.checkedAt()));
                    statement.setInt(8, ttl);
                    statement.setString(9, auditActor);
                    statement.setString(10, traceId);
                    try (ResultSet rows = statement.executeQuery()) {
                        rows.next();
                        attestationId = (UUID) rows.getObject(1);
                    }
                }
                try (PreparedStatement statement = connection.prepareStatement("""
                        INSERT INTO core_meta.plugin_db_audit
                            (tenant_id, plugin_key, action, actor, trace_id, detail)
                        VALUES (?, ?, ?, ?, ?, CAST(? AS jsonb))
                        """)) {
                    statement.setObject(1, backup.tenantId());
                    statement.setString(2, backup.pluginKey());
                    statement.setString(3, ACTION_VERIFIER_ROLE_USED);
                    statement.setString(4, auditActor);
                    statement.setString(5, traceId);
                    statement.setString(6, support.detail(support.map(
                            "attestation_id", attestationId.toString(),
                            "backup_id", backup.id().toString())));
                    statement.executeUpdate();
                } finally {
                    support.resetRole(connection);
                }
                Instant expiresAt = attestationExpiry(connection, attestationId);
                connection.commit();
                if (metrics != null) {
                    metrics.recordBackupProofAttested(pluginKey, operation.name());
                }
                return new PluginDbBackupProofToken(attestationId, backup.id(), operation,
                        SecretString.of(token), expiresAt);
            } catch (SQLException e) {
                support.rollbackQuietly(connection);
                throw mapProofSql(e, tenantId, pluginKey, auditActor, traceId);
            } catch (ApiException e) {
                support.rollbackQuietly(connection);
                deny(tenantId, pluginKey, auditActor, traceId, e.getCode(),
                        Map.of("operation", operation.name()));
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

    /**
     * Calls {@code op_assert_backup_proof} inside the caller's DDL transaction.
     * A denial is audited in a separate transaction before the exception is
     * rethrown; the token is consumed only when the DDL transaction commits.
     *
     * @return the proven backup id
     */
    public UUID assertProof(UUID tenantId, String pluginKey, String schema,
                            PluginDbProofOperation operation, String token) {
        support.requireTenantAndPlugin(tenantId, pluginKey);
        if (token == null || token.isBlank()) {
            ApiException missing = new ApiException(409,
                    PluginErrorCode.PLUGIN_DB_BACKUP_PROOF_TOKEN_REQUIRED,
                    "Backup proof token is required", Map.of(
                            "operation", operation == null ? "" : operation.name()));
            deny(tenantId, pluginKey, "openerp_app", null, missing.getCode(), Map.of());
            throw missing;
        }
        String auditActor = "openerp_app";
        try (Connection connection = support.openAppConnection()) {
            connection.setAutoCommit(false);
            try {
                support.applyTenant(connection, tenantId);
                UUID backupId;
                try (PreparedStatement statement = connection.prepareStatement(
                        "SELECT core_meta.op_assert_backup_proof(?, ?, ?, ?, ?)")) {
                    statement.setObject(1, tenantId);
                    statement.setString(2, pluginKey);
                    statement.setString(3, schema);
                    statement.setString(4, operation == null ? null : operation.name());
                    statement.setString(5, token);
                    try (ResultSet rows = statement.executeQuery()) {
                        rows.next();
                        backupId = (UUID) rows.getObject(1);
                    }
                }
                connection.commit();
                check(tenantId, pluginKey, auditActor, backupId, operation);
                return backupId;
            } catch (SQLException e) {
                support.rollbackQuietly(connection);
                String code = proofErrorCode(e);
                ApiException mapped = proofException(code);
                deny(tenantId, pluginKey, auditActor, null, code,
                        Map.of("operation", operation == null ? "" : operation.name()));
                if (isTokenCode(code)) {
                    support.auditInNewTransaction(tenantId, pluginKey, ACTION_TOKEN_REJECTED,
                            auditActor, null, support.map("error_code", code,
                                    "operation", operation == null ? "" : operation.name()));
                }
                throw mapped;
            } catch (RuntimeException e) {
                support.rollbackQuietly(connection);
                throw e;
            }
        } catch (SQLException e) {
            throw new ApiException(503, PluginErrorCode.PLUGIN_DB_CONNECTION_UNAVAILABLE,
                    "Plugin database connection is unavailable");
        }
    }

    /** Issues a fresh token and immediately asserts it (migration/lifecycle hook). */
    public UUID issueAndAssert(UUID tenantId, String pluginKey, String schema,
                               PluginDbProofOperation operation, String actor, String traceId) {
        PluginDbBackupProofToken token = issueProof(tenantId, pluginKey, schema, operation,
                actor, traceId);
        return assertProof(tenantId, pluginKey, schema, operation, token.token().value());
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private ProofBackup proofBackup(Connection connection, UUID tenantId, String pluginKey,
                                    String schema) {
        try (PreparedStatement statement = connection.prepareStatement("""
                SELECT id, tenant_id, plugin_key, schema_name, status, key_id, location_uri,
                       artifact_sha256, artifact_size_bytes, manifest_sha256,
                       schema_fingerprint, taken_at, retention_until
                  FROM core_meta.plugin_db_backup
                 WHERE tenant_id = ? AND plugin_key = ? AND schema_name = ?
                   AND status IN ('VERIFIED', 'RESTORED')
                 ORDER BY taken_at DESC
                 LIMIT 1
                """)) {
            statement.setObject(1, tenantId);
            statement.setString(2, pluginKey);
            statement.setString(3, schema);
            try (ResultSet rows = statement.executeQuery()) {
                if (!rows.next()) {
                    return null;
                }
                return new ProofBackup((UUID) rows.getObject(1), (UUID) rows.getObject(2),
                        rows.getString(3), rows.getString(4), rows.getString(5),
                        rows.getString(6), rows.getString(7), rows.getString(8),
                        rows.getLong(9), rows.getString(10), rows.getString(11),
                        support.instant(rows.getTimestamp(12)),
                        support.instant(rows.getTimestamp(13)));
            }
        } catch (SQLException e) {
            throw support.mapSql(e);
        }
    }

    private boolean keyActive(Connection connection, UUID tenantId, String pluginKey,
                              String keyId) {
        try (PreparedStatement statement = connection.prepareStatement("""
                SELECT 1 FROM core_meta.plugin_db_backup_key
                 WHERE key_id = ? AND tenant_id = ? AND plugin_key = ? AND status = 'ACTIVE'
                """)) {
            statement.setString(1, keyId);
            statement.setObject(2, tenantId);
            statement.setString(3, pluginKey);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next();
            }
        } catch (SQLException e) {
            throw support.mapSql(e);
        }
    }

    private Instant attestationExpiry(Connection connection, UUID attestationId) {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT expires_at FROM core_meta.plugin_db_backup_attestation WHERE id = ?")) {
            statement.setObject(1, attestationId);
            try (ResultSet rows = statement.executeQuery()) {
                rows.next();
                return support.instant(rows.getTimestamp(1));
            }
        } catch (SQLException e) {
            throw support.mapSql(e);
        }
    }

    private void check(UUID tenantId, String pluginKey, String actor, UUID backupId,
                       PluginDbProofOperation operation) {
        support.auditInNewTransaction(tenantId, pluginKey, ACTION_CHECK, actor, null,
                support.map("backup_id", backupId.toString(),
                        "operation", operation == null ? "" : operation.name(),
                        "result", "ALLOWED"));
    }

    private void deny(UUID tenantId, String pluginKey, String actor, String traceId,
                      String code, Map<String, Object> extra) {
        if (metrics != null) {
            metrics.recordBackupProofDenied(pluginKey, code);
            if (isTokenCode(code)) {
                metrics.recordBackupProofTokenRejected(pluginKey, code);
            }
        }
        Map<String, Object> detail = new java.util.LinkedHashMap<>(extra);
        detail.put("error_code", code);
        support.auditInNewTransaction(tenantId, pluginKey, ACTION_DENIED, actor, traceId,
                detail);
    }

    private ApiException mapProofSql(SQLException e, UUID tenantId, String pluginKey,
                                     String actor, String traceId) {
        String code = proofErrorCode(e);
        deny(tenantId, pluginKey, actor, traceId, code, Map.of());
        return proofException(code);
    }

    private String proofErrorCode(SQLException e) {
        String message = e.getMessage() == null ? "" : e.getMessage();
        for (String code : new String[]{
                PluginErrorCode.PLUGIN_DB_BACKUP_PROOF_TOKEN_REQUIRED,
                PluginErrorCode.PLUGIN_DB_BACKUP_PROOF_TOKEN_CONSUMED,
                PluginErrorCode.PLUGIN_DB_BACKUP_PROOF_TOKEN_EXPIRED,
                PluginErrorCode.PLUGIN_DB_BACKUP_PROOF_TOKEN_MISMATCH,
                PluginErrorCode.PLUGIN_DB_BACKUP_PROOF_TOKEN_INVALID,
                PluginErrorCode.PLUGIN_DB_BACKUP_PROOF_CHECKSUM_MISMATCH,
                PluginErrorCode.PLUGIN_DB_BACKUP_PROOF_UNVERIFIABLE,
                PluginErrorCode.PLUGIN_DB_BACKUP_PROOF_STALE,
                PluginErrorCode.PLUGIN_DB_BACKUP_PROOF_MISMATCH,
                PluginErrorCode.PLUGIN_DB_BACKUP_PROOF_EXPIRED,
                PluginErrorCode.PLUGIN_DB_BACKUP_PROOF_REQUIRED}) {
            if (message.contains(code)) {
                return code;
            }
        }
        return PluginErrorCode.PLUGIN_DB_BACKUP_PROOF_UNVERIFIABLE;
    }

    private ApiException proofException(String code) {
        int status = switch (code) {
            case PluginErrorCode.PLUGIN_DB_BACKUP_PROOF_CHECKSUM_MISMATCH,
                 PluginErrorCode.PLUGIN_DB_BACKUP_PROOF_UNVERIFIABLE -> 422;
            case PluginErrorCode.PLUGIN_DB_BACKUP_PROOF_REQUIRED -> 409;
            default -> 409;
        };
        return new ApiException(status, code, "Backup proof gate rejected the operation",
                Map.of("reason", code));
    }

    private boolean isTokenCode(String code) {
        return code.contains("_TOKEN_");
    }
}
