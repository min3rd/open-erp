package com.vn9melody.openerp.modules.plugin.db.proof;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vn9melody.openerp.core.api.ApiException;
import com.vn9melody.openerp.modules.plugin.api.PluginErrorCode;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbBackupStatus;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbCredentialAction;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbProofOperation;
import com.vn9melody.openerp.modules.plugin.db.backup.PluginDbBackupService;
import com.vn9melody.openerp.modules.plugin.db.dto.PluginDbBackupCompletion;
import com.vn9melody.openerp.modules.plugin.db.dto.PluginDbBackupProofRequest;
import com.vn9melody.openerp.modules.plugin.db.dto.PluginDbBackupProofToken;
import com.vn9melody.openerp.modules.plugin.db.dto.PluginDbBackupRunDescriptor;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * TASK-608/TASK-616 evidence on the real PostgreSQL 16.16 disposable database
 * {@code s21_dev_g}: backup issue/complete/fail, real artifact HEAD/checksum,
 * M-07 attestation token one-time/TTL/scope and the fail-closed matrix
 * (fake metadata, mutation, key revoke, fingerprint change, stale, retention).
 */
class PluginDbBackupProofPgTest {

    private S21gTestDatabase.Fixture scope;
    private PluginDbBackupService backup;
    private PluginDbBackupProofService proof;
    private PluginDbBackupRunDescriptor descriptor;
    private UUID backupId;
    private byte[] dump;

    @BeforeEach
    void setUp() throws Exception {
        S21gTestDatabase.assumeAvailable();
        S21gTestDatabase.ensure();
        scope = S21gTestDatabase.createFixture("gbackup");
        backup = S21gTestDatabase.services().backup();
        proof = S21gTestDatabase.services().proof();
        dump = S21gTestDatabase.dockerPgDump(S21gTestDatabase.DATABASE, scope.schema);
        descriptor = activateBackup();
    }

    @AfterEach
    void tearDown() {
        S21gTestDatabase.cleanup(scope);
    }

    @Test
    @DisplayName("Backup issue waits for DBA settings, then completes after real HEAD/checksum")
    void backupLifecycle() throws Exception {
        assertEquals(scope.tenantId, descriptor.tenantId());
        assertEquals("RUNNING", backupStatus(backupId));
        assertEquals("APPLIED", backupRoleSettings(backupId));
        // After the gate and activation the role can login for the run only.
        assertEquals(Boolean.TRUE, roleCanLogin(descriptor.role()));

        PluginDbBackupCompletion completion = complete(descriptor, dump);
        assertEquals(PluginDbBackupStatus.VERIFIED, completion.status());
        assertEquals("VERIFIED", completion.verification());
        assertEquals("VERIFIED", backupStatus(backupId));
        assertEquals(Boolean.FALSE, roleExists(descriptor.role()),
                "the pbk_* role must be dropped after the run");
        assertTrue(auditCount(PluginDbCredentialAction.BACKUP_VERIFIED) >= 1);
        assertTrue(auditCount(PluginDbCredentialAction.BACKUP_COMPLETED) >= 1);
        assertTrue(auditCount(PluginDbCredentialAction.BACKUP_ROLE_REVOKED) >= 1);

        UUID proven = proof.assertProof(scope.tenantId, scope.pluginKey, scope.schema,
                PluginDbProofOperation.DROP_SCHEMA, issueToken().token().value());
        assertEquals(backupId, proven);
    }

    @Test
    @DisplayName("Fake checksum never becomes VERIFIED and no attestation is issued")
    void fakeChecksumFailsClosed() throws Exception {
        Path artifact = artifactPath(descriptor);
        Files.write(artifact, "not-the-real-artifact".getBytes());
        PluginDbBackupProofRequest request = new PluginDbBackupProofRequest(
                S21gTestDatabase.sha256(dump), null, dump.length, Instant.now(),
                descriptor.schemaFingerprint(), 1, "pg_dump", "16.16", "16.16");
        ApiException error = assertThrows(ApiException.class, () -> backup.complete(
                scope.tenantId, scope.pluginKey, backupId, request, "plugin-service:test"));
        assertEquals(422, error.getStatusCode());
        assertEquals(PluginErrorCode.PLUGIN_DB_BACKUP_VERIFY_FAILED, error.getCode());
        assertEquals("FAILED", backupStatus(backupId));

        ApiException noProof = assertThrows(ApiException.class, () -> proof.issueProof(
                scope.tenantId, scope.pluginKey, scope.schema,
                PluginDbProofOperation.DROP_SCHEMA, "tester", "trace"));
        assertEquals(PluginErrorCode.PLUGIN_DB_BACKUP_PROOF_REQUIRED, noProof.getCode());
        assertFalse(roleExists(descriptor.role()), "failed run drops the role");
        assertTrue(auditCount(PluginDbCredentialAction.BACKUP_FAILED) >= 1);
    }

    @Test
    @DisplayName("Token is one-time, scoped to the operation and consumed")
    void tokenOneTimeAndScoped() throws Exception {
        complete(descriptor, dump);
        ApiException missing = assertThrows(ApiException.class, () -> proof.assertProof(
                scope.tenantId, scope.pluginKey, scope.schema,
                PluginDbProofOperation.DROP_SCHEMA, null));
        assertEquals(PluginErrorCode.PLUGIN_DB_BACKUP_PROOF_TOKEN_REQUIRED, missing.getCode());
        PluginDbBackupProofToken token = issueToken();
        assertEquals(backupId, proof.assertProof(scope.tenantId, scope.pluginKey, scope.schema,
                PluginDbProofOperation.DROP_SCHEMA, token.token().value()));

        ApiException reused = assertThrows(ApiException.class, () -> proof.assertProof(
                scope.tenantId, scope.pluginKey, scope.schema,
                PluginDbProofOperation.DROP_SCHEMA, token.token().value()));
        assertEquals(PluginErrorCode.PLUGIN_DB_BACKUP_PROOF_TOKEN_CONSUMED, reused.getCode());

        PluginDbBackupProofToken scoped = issueToken();
        ApiException mismatch = assertThrows(ApiException.class, () -> proof.assertProof(
                scope.tenantId, scope.pluginKey, scope.schema,
                PluginDbProofOperation.ALTER_SCHEMA, scoped.token().value()));
        assertEquals(PluginErrorCode.PLUGIN_DB_BACKUP_PROOF_TOKEN_MISMATCH, mismatch.getCode());

        assertTrue(auditCount(PluginDbCredentialAction.BACKUP_PROOF_CHECK) >= 1);
        assertTrue(auditCount(PluginDbCredentialAction.BACKUP_PROOF_DENIED) >= 1);
        assertTrue(auditCount(PluginDbCredentialAction.BACKUP_PROOF_TOKEN_REJECTED) >= 1);
        assertTrue(auditCount(PluginDbCredentialAction.BACKUP_PROOF_ATTESTED) >= 1);
        assertTrue(auditCount(PluginDbCredentialAction.VERIFIER_ROLE_USED) >= 1);
    }

    @Test
    @DisplayName("Expired token is rejected without consuming DDL")
    void expiredTokenRejected() throws Exception {
        complete(descriptor, dump);
        PluginDbBackupProofToken token = issueToken();
        try (Connection admin = S21gTestDatabase.adminConnection();
             PreparedStatement statement = admin.prepareStatement(
                     "UPDATE core_meta.plugin_db_backup_attestation"
                             + " SET issued_at = now() - interval '10 minutes',"
                             + " expires_at = now() - interval '5 minutes' WHERE id = ?")) {
            statement.setObject(1, token.attestationId());
            assertEquals(1, statement.executeUpdate());
        }
        ApiException expired = assertThrows(ApiException.class, () -> proof.assertProof(
                scope.tenantId, scope.pluginKey, scope.schema,
                PluginDbProofOperation.DROP_SCHEMA, token.token().value()));
        assertEquals(PluginErrorCode.PLUGIN_DB_BACKUP_PROOF_TOKEN_EXPIRED, expired.getCode());
    }

    @Test
    @DisplayName("Metadata mutation after issuance -> checksum mismatch; key revoke -> unverifiable")
    void metadataMutationAndKeyRevoke() throws Exception {
        complete(descriptor, dump);
        PluginDbBackupProofToken mutationToken = issueToken();
        try (Connection admin = S21gTestDatabase.adminConnection();
             PreparedStatement statement = admin.prepareStatement(
                     "UPDATE core_meta.plugin_db_backup SET artifact_sha256 = ? WHERE id = ?")) {
            statement.setString(1, "f".repeat(64));
            statement.setObject(2, backupId);
            assertEquals(1, statement.executeUpdate());
        }
        ApiException mutation = assertThrows(ApiException.class, () -> proof.assertProof(
                scope.tenantId, scope.pluginKey, scope.schema,
                PluginDbProofOperation.DROP_SCHEMA, mutationToken.token().value()));
        assertEquals(PluginErrorCode.PLUGIN_DB_BACKUP_PROOF_CHECKSUM_MISMATCH,
                mutation.getCode());
        restoreArtifactChecksum();

        PluginDbBackupProofToken keyToken = issueToken();
        try (Connection admin = S21gTestDatabase.adminConnection();
             PreparedStatement statement = admin.prepareStatement(
                     "UPDATE core_meta.plugin_db_backup_key SET status = 'REVOKED'"
                             + " WHERE key_id = ?")) {
            statement.setString(1, scope.keyId);
            assertEquals(1, statement.executeUpdate());
        }
        ApiException keyRevoked = assertThrows(ApiException.class, () -> proof.assertProof(
                scope.tenantId, scope.pluginKey, scope.schema,
                PluginDbProofOperation.DROP_SCHEMA, keyToken.token().value()));
        assertEquals(PluginErrorCode.PLUGIN_DB_BACKUP_PROOF_UNVERIFIABLE, keyRevoked.getCode());

        ApiException issuance = assertThrows(ApiException.class, () -> proof.issueProof(
                scope.tenantId, scope.pluginKey, scope.schema,
                PluginDbProofOperation.DROP_SCHEMA, "tester", "trace"));
        assertEquals(PluginErrorCode.PLUGIN_DB_BACKUP_PROOF_UNVERIFIABLE, issuance.getCode());
    }

    @Test
    @DisplayName("Fingerprint change after issuance -> mismatch")
    void fingerprintMismatch() throws Exception {
        complete(descriptor, dump);
        PluginDbBackupProofToken token = issueToken();
        try (Connection admin = S21gTestDatabase.adminConnection()) {
            S21gTestDatabase.execute(admin, "SET ROLE " + quote(scope.ownerRole));
            S21gTestDatabase.execute(admin, "ALTER TABLE " + quote(scope.schema)
                    + ".plg_backup_probe ADD COLUMN changed_at timestamptz");
            S21gTestDatabase.execute(admin, "RESET ROLE");
        }
        ApiException mismatch = assertThrows(ApiException.class, () -> proof.assertProof(
                scope.tenantId, scope.pluginKey, scope.schema,
                PluginDbProofOperation.DROP_SCHEMA, token.token().value()));
        assertEquals(PluginErrorCode.PLUGIN_DB_BACKUP_PROOF_MISMATCH, mismatch.getCode());
    }

    @Test
    @DisplayName("Stale and past-retention backups cannot issue a token")
    void staleAndExpiredRetention() throws Exception {
        complete(descriptor, dump);
        try (Connection admin = S21gTestDatabase.adminConnection();
             PreparedStatement statement = admin.prepareStatement(
                     "UPDATE core_meta.plugin_db_backup SET taken_at = now() - interval '25 hours'"
                             + " WHERE id = ?")) {
            statement.setObject(1, backupId);
            statement.executeUpdate();
        }
        ApiException stale = assertThrows(ApiException.class, () -> proof.issueProof(
                scope.tenantId, scope.pluginKey, scope.schema,
                PluginDbProofOperation.DROP_SCHEMA, "tester", "trace"));
        assertEquals(PluginErrorCode.PLUGIN_DB_BACKUP_PROOF_STALE, stale.getCode());

        try (Connection admin = S21gTestDatabase.adminConnection();
             PreparedStatement statement = admin.prepareStatement(
                     "UPDATE core_meta.plugin_db_backup"
                             + " SET taken_at = now(), retention_until = now() + interval '1 day'"
                             + " WHERE id = ?")) {
            statement.setObject(1, backupId);
            statement.executeUpdate();
        }
        ApiException expired = assertThrows(ApiException.class, () -> proof.issueProof(
                scope.tenantId, scope.pluginKey, scope.schema,
                PluginDbProofOperation.DROP_SCHEMA, "tester", "trace"));
        assertEquals(PluginErrorCode.PLUGIN_DB_BACKUP_PROOF_EXPIRED, expired.getCode());
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private PluginDbBackupRunDescriptor activateBackup() throws Exception {
        PluginDbBackupRunDescriptor first;
        try {
            first = backup.issue(scope.tenantId, scope.pluginKey, "plugin-service:test", "1.0",
                    "SCHEDULED");
            throw new AssertionError("first issue must wait for the DBA settings gate");
        } catch (ApiException e) {
            assertEquals(503, e.getStatusCode());
            assertEquals(PluginErrorCode.PLUGIN_DB_BACKUP_ROLE_UNAVAILABLE, e.getCode());
            String role = (String) e.getParams().get("role");
            assertNotNull(role);
            S21gTestDatabase.services().settingsGate().applyPendingSettings(role);
        }
        PluginDbBackupRunDescriptor descriptor = backup.issue(scope.tenantId, scope.pluginKey,
                "plugin-service:test", "1.0", "SCHEDULED");
        backupId = descriptor.backupId();
        Path artifact = artifactPath(descriptor);
        Files.createDirectories(artifact.getParent());
        Files.write(artifact, dump);
        return descriptor;
    }

    private PluginDbBackupCompletion complete(PluginDbBackupRunDescriptor descriptor,
                                              byte[] artifactBytes) throws Exception {
        Path artifact = artifactPath(descriptor);
        Files.createDirectories(artifact.getParent());
        Files.write(artifact, artifactBytes);
        PluginDbBackupProofRequest request = new PluginDbBackupProofRequest(
                S21gTestDatabase.sha256(artifactBytes), null, artifactBytes.length, Instant.now(),
                descriptor.schemaFingerprint(), 1, "pg_dump", "16.16", "16.16");
        return backup.complete(scope.tenantId, scope.pluginKey, descriptor.backupId(), request,
                "plugin-service:test");
    }

    private PluginDbBackupProofToken issueToken() {
        return proof.issueProof(scope.tenantId, scope.pluginKey, scope.schema,
                PluginDbProofOperation.DROP_SCHEMA, "openerp_migrator", "trace-test");
    }

    private void restoreArtifactChecksum() throws Exception {
        try (Connection admin = S21gTestDatabase.adminConnection();
             PreparedStatement statement = admin.prepareStatement(
                     "UPDATE core_meta.plugin_db_backup SET artifact_sha256 = ? WHERE id = ?")) {
            statement.setString(1, S21gTestDatabase.sha256(dump));
            statement.setObject(2, backupId);
            statement.executeUpdate();
        }
    }

    private Path artifactPath(PluginDbBackupRunDescriptor descriptor) {
        String uri = descriptor.storage().locationUri();
        return Path.of(uri.substring("file:".length())).resolve("backup.dump");
    }

    private String backupStatus(UUID id) throws Exception {
        try (Connection admin = S21gTestDatabase.adminConnection();
             PreparedStatement statement = admin.prepareStatement(
                     "SELECT status FROM core_meta.plugin_db_backup WHERE id = ?")) {
            statement.setObject(1, id);
            try (ResultSet rows = statement.executeQuery()) {
                rows.next();
                return rows.getString(1);
            }
        }
    }

    private String backupRoleSettings(UUID id) throws Exception {
        try (Connection admin = S21gTestDatabase.adminConnection();
             PreparedStatement statement = admin.prepareStatement(
                     "SELECT role_settings_status FROM core_meta.plugin_db_backup WHERE id = ?")) {
            statement.setObject(1, id);
            try (ResultSet rows = statement.executeQuery()) {
                rows.next();
                return rows.getString(1);
            }
        }
    }

    private Boolean roleCanLogin(String role) throws Exception {
        try (Connection admin = S21gTestDatabase.adminConnection();
             PreparedStatement statement = admin.prepareStatement(
                     "SELECT rolcanlogin FROM pg_roles WHERE rolname = ?")) {
            statement.setString(1, role);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next() ? rows.getBoolean(1) : null;
            }
        }
    }

    private boolean roleExists(String role) throws Exception {
        try (Connection admin = S21gTestDatabase.adminConnection();
             PreparedStatement statement = admin.prepareStatement(
                     "SELECT 1 FROM pg_roles WHERE rolname = ?")) {
            statement.setString(1, role);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next();
            }
        }
    }

    private long auditCount(PluginDbCredentialAction action) throws Exception {
        try (Connection admin = S21gTestDatabase.adminConnection();
             PreparedStatement statement = admin.prepareStatement(
                     "SELECT count(*) FROM core_meta.plugin_db_audit"
                             + " WHERE tenant_id = ? AND plugin_key = ? AND action = ?")) {
            statement.setObject(1, scope.tenantId);
            statement.setString(2, scope.pluginKey);
            statement.setString(3, action.name());
            try (ResultSet rows = statement.executeQuery()) {
                rows.next();
                return rows.getLong(1);
            }
        }
    }

    private String quote(String identifier) {
        return "\"" + identifier.replace("\"", "\"\"") + "\"";
    }
}
