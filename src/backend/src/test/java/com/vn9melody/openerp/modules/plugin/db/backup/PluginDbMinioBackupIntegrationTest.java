package com.vn9melody.openerp.modules.plugin.db.backup;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vn9melody.openerp.core.api.ApiException;
import com.vn9melody.openerp.modules.plugin.api.PluginErrorCode;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbBackupStatus;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbProofOperation;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbStorageProvider;
import com.vn9melody.openerp.modules.plugin.db.dto.PluginDbBackupCompletion;
import com.vn9melody.openerp.modules.plugin.db.dto.PluginDbBackupProofRequest;
import com.vn9melody.openerp.modules.plugin.db.dto.PluginDbBackupProofToken;
import com.vn9melody.openerp.modules.plugin.db.dto.PluginDbBackupRunDescriptor;
import com.vn9melody.openerp.modules.plugin.db.proof.PluginDbBackupProofService;
import com.vn9melody.openerp.modules.plugin.db.proof.S21gTestDatabase;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * TASK-628 / AC-S21-14 / S-36 integration evidence on real {@code openerp-minio}
 * ({@code http://localhost:9000}) and real PostgreSQL 16 ({@code s21_dev_g}):
 *
 * <ul>
 *   <li>Upload real {@code pg_dump} + {@code manifest.json} to MinIO, verify
 *       streaming SHA-256 + size + ETag, mark {@code VERIFIED} and issue an
 *       M-07 attestation token.</li>
 *   <li>Tamper object bytes (same length, flipped byte) → fail-closed
 *       {@code PLUGIN_DB_BACKUP_PROOF_CHECKSUM_MISMATCH} (verifier) and
 *       no attestation token issued.</li>
 *   <li>Delete object from MinIO → fail-closed {@code ARTIFACT_MISSING} /
 *       {@code PLUGIN_DB_BACKUP_PROOF_UNVERIFIABLE} (no attestation token).</li>
 *   <li>Supports both {@code minio://} and {@code s3://} schemes, fails closed
 *       {@code 503 PLUGIN_DB_BACKUP_STORAGE_UNAVAILABLE} when MinIO is down or
 *       unconfigured, and preserves {@code PluginDbStorageProvider.FILESYSTEM}
 *       fallback (S-36).</li>
 * </ul>
 */
class PluginDbMinioBackupIntegrationTest {

    private static final String MINIO_ENDPOINT =
            System.getProperty("s21.minio.endpoint", "http://localhost:9000");
    private static final String MINIO_ACCESS_KEY =
            System.getProperty("s21.minio.accessKey", "openerp_minio_admin");
    private static final String MINIO_SECRET_KEY =
            System.getProperty("s21.minio.secretKey", "openerp_minio_password");
    private static final String MINIO_BUCKET =
            System.getProperty("s21.minio.bucket", "openerp-plugin-backups");

    private S3BackupArtifactStorage s3Storage;
    private FilesystemPluginDbBackupArtifactVerifier multiVerifier;
    private S21gTestDatabase.Fixture scope;
    private final List<String> uploadedKeys = new ArrayList<>();

    @BeforeAll
    static void assumeInfraAvailable() {
        S21gTestDatabase.assumeAvailable();
        try {
            java.net.URI uri = java.net.URI.create(MINIO_ENDPOINT);
            try (java.net.Socket socket = new java.net.Socket()) {
                socket.connect(new java.net.InetSocketAddress(uri.getHost(),
                        uri.getPort() > 0 ? uri.getPort() : 9000), 2000);
            }
        } catch (Exception e) {
            Assumptions.assumeTrue(false, "MinIO container is not reachable at " + MINIO_ENDPOINT);
        }
    }

    @BeforeEach
    void setUp() throws Exception {
        S21gTestDatabase.ensure();
        s3Storage = S3BackupArtifactStorage.create(MINIO_ENDPOINT, "us-east-1", MINIO_BUCKET,
                MINIO_ACCESS_KEY, MINIO_SECRET_KEY, true, 10000L);
        s3Storage.ensureBucket(MINIO_BUCKET);
        multiVerifier = new FilesystemPluginDbBackupArtifactVerifier(s3Storage);
    }

    @AfterEach
    void tearDown() {
        for (String key : uploadedKeys) {
            try {
                s3Storage.deleteObject(MINIO_BUCKET, key);
            } catch (RuntimeException ignored) {
                // best effort cleanup
            }
        }
        uploadedKeys.clear();
        if (scope != null) {
            try (Connection admin = S21gTestDatabase.adminConnection();
                 PreparedStatement ps = admin.prepareStatement(
                         "DELETE FROM core_meta.plugin_db_policy WHERE tenant_id = ?")) {
                ps.setObject(1, scope.tenantId);
                ps.executeUpdate();
            } catch (Exception ignored) {
                // best effort
            }
            S21gTestDatabase.cleanup(scope);
            scope = null;
        }
    }

    @Test
    @DisplayName("Upload, verify, attest on real MinIO; tamper -> _CHECKSUM_MISMATCH; delete -> no attestation")
    void uploadVerifyTamperAndDeleteOnRealMinio() throws Exception {
        scope = S21gTestDatabase.createFixture("minio");
        try (Connection admin = S21gTestDatabase.adminConnection();
             PreparedStatement ps = admin.prepareStatement("""
                     INSERT INTO core_meta.plugin_db_policy
                         (tenant_id, plugin_key, backup_provider)
                     VALUES (?, ?, 'MINIO')
                     """)) {
            ps.setObject(1, scope.tenantId);
            ps.setString(2, scope.pluginKey);
            ps.executeUpdate();
        }

        S21gTestDatabase.Services services = S21gTestDatabase.services();
        PluginDbBackupService backup = new PluginDbBackupService();
        set(backup, "support", services.control());
        set(backup, "artifactVerifier", multiVerifier);

        PluginDbBackupProofService proof = new PluginDbBackupProofService();
        set(proof, "support", services.control());
        set(proof, "artifactVerifier", multiVerifier);
        set(proof, "proofTokenTtlSeconds", 300);

        // Two-phase backup run issue (DBA settings gate).
        try {
            backup.issue(scope.tenantId, scope.pluginKey, "plugin-service:minio", "1.0", "SCHEDULED");
            throw new AssertionError("first issue must wait for DBA settings");
        } catch (ApiException e) {
            assertEquals(503, e.getStatusCode());
            assertEquals(PluginErrorCode.PLUGIN_DB_BACKUP_ROLE_UNAVAILABLE, e.getCode());
            services.settingsGate().applyPendingSettings((String) e.getParams().get("role"));
        }
        PluginDbBackupRunDescriptor descriptor = backup.issue(scope.tenantId, scope.pluginKey,
                "plugin-service:minio", "1.0", "SCHEDULED");
        assertEquals(PluginDbStorageProvider.MINIO, descriptor.storage().provider());
        assertTrue(descriptor.storage().locationUri().startsWith("minio://" + MINIO_BUCKET + "/"),
                "locationUri must use minio:// scheme, was: " + descriptor.storage().locationUri());

        // Real pg_dump + manifest uploaded to MinIO.
        byte[] dump = S21gTestDatabase.dockerPgDump(S21gTestDatabase.DATABASE, scope.schema);
        byte[] manifest = ("{\"backup_id\":\"" + descriptor.backupId() + "\",\"provider\":\"MINIO\"}")
                .getBytes(StandardCharsets.UTF_8);
        String dumpSha = S21gTestDatabase.sha256(dump);
        String manifestSha = S21gTestDatabase.sha256(manifest);

        S3BackupArtifactStorage.ParsedLocation loc =
                S3BackupArtifactStorage.parseLocation(descriptor.storage().locationUri());
        String dumpKey = loc.resolveKey(FilesystemPluginDbBackupArtifactVerifier.ARTIFACT_FILE);
        String manifestKey = loc.resolveKey(FilesystemPluginDbBackupArtifactVerifier.MANIFEST_FILE);
        uploadedKeys.add(dumpKey);
        uploadedKeys.add(manifestKey);

        S3BackupArtifactStorage.StoredArtifact storedDump =
                s3Storage.putObject(loc.bucket(), dumpKey, dump);
        s3Storage.putObject(loc.bucket(), manifestKey, manifest);
        assertEquals(dump.length, storedDump.sizeBytes());
        assertEquals(dumpSha, storedDump.sha256());

        // Complete backup run -> verified from real MinIO bytes.
        PluginDbBackupProofRequest proofReq = new PluginDbBackupProofRequest(
                dumpSha, manifestSha, dump.length, Instant.now(),
                descriptor.schemaFingerprint(), 1, "pg_dump", "16.16", "16.16");
        PluginDbBackupCompletion completion = backup.complete(scope.tenantId, scope.pluginKey,
                descriptor.backupId(), proofReq, "plugin-service:minio");
        assertEquals(PluginDbBackupStatus.VERIFIED, completion.status());
        assertNotNull(storedEtag(descriptor.backupId()));
        assertFalse(storedEtag(descriptor.backupId()).isBlank());

        // Valid M-07 proof attestation succeeds on real MinIO artifact.
        PluginDbBackupProofToken token = proof.issueProof(scope.tenantId, scope.pluginKey,
                scope.schema, PluginDbProofOperation.DROP_SCHEMA, "openerp_migrator", "minio-ok");
        assertEquals(descriptor.backupId(), proof.assertProof(scope.tenantId, scope.pluginKey,
                scope.schema, PluginDbProofOperation.DROP_SCHEMA, token.token().value()));

        // Same artifact via s3:// scheme also verifies cleanly.
        String s3Uri = "s3://" + loc.bucket() + "/" + loc.prefix() + "/";
        PluginDbBackupArtifactVerifier.ArtifactInfo s3Verified =
                multiVerifier.verify(s3Uri, dump.length, dumpSha, manifestSha);
        assertEquals(dumpSha, s3Verified.sha256());
        assertEquals(dump.length, s3Verified.sizeBytes());

        // Tamper object (same size, 1 byte flipped) -> fail-closed _CHECKSUM_MISMATCH.
        byte[] tampered = dump.clone();
        tampered[0] = (byte) (tampered[0] ^ 0xFF);
        s3Storage.putObject(loc.bucket(), dumpKey, tampered);
        ApiException mismatch = assertThrows(ApiException.class, () -> multiVerifier.verify(
                descriptor.storage().locationUri(), dump.length, dumpSha, manifestSha));
        assertEquals(422, mismatch.getStatusCode());
        assertEquals(PluginErrorCode.PLUGIN_DB_BACKUP_PROOF_CHECKSUM_MISMATCH, mismatch.getCode());

        long attestationsBeforeTamper = attestationCount(descriptor.backupId());
        ApiException tamperProof = assertThrows(ApiException.class, () -> proof.issueProof(
                scope.tenantId, scope.pluginKey, scope.schema,
                PluginDbProofOperation.DROP_SCHEMA, "openerp_migrator", "minio-tamper"));
        assertEquals(422, tamperProof.getStatusCode());
        assertEquals(PluginErrorCode.PLUGIN_DB_BACKUP_PROOF_UNVERIFIABLE, tamperProof.getCode());
        assertEquals(attestationsBeforeTamper, attestationCount(descriptor.backupId()),
                "tampered artifact must not issue an attestation token");

        // Delete object -> fail-closed ARTIFACT_MISSING and 0 new attestations.
        s3Storage.deleteObject(loc.bucket(), dumpKey);
        ApiException missing = assertThrows(ApiException.class, () -> multiVerifier.verify(
                descriptor.storage().locationUri(), dump.length, dumpSha, manifestSha));
        assertEquals(422, missing.getStatusCode());
        assertEquals(PluginErrorCode.PLUGIN_DB_BACKUP_VERIFY_FAILED, missing.getCode());
        assertEquals("ARTIFACT_MISSING", missing.getParams().get("reason"));

        ApiException missingProof = assertThrows(ApiException.class, () -> proof.issueProof(
                scope.tenantId, scope.pluginKey, scope.schema,
                PluginDbProofOperation.DROP_SCHEMA, "openerp_migrator", "minio-missing"));
        assertEquals(PluginErrorCode.PLUGIN_DB_BACKUP_PROOF_UNVERIFIABLE, missingProof.getCode());
        assertEquals(attestationsBeforeTamper, attestationCount(descriptor.backupId()));
    }

    @Test
    @DisplayName("Unreachable or unconfigured MinIO fails closed with 503 _STORAGE_UNAVAILABLE")
    void unreachableOrUnconfiguredMinioFailsClosed() {
        S3BackupArtifactStorage dead = S3BackupArtifactStorage.create(
                "http://127.0.0.1:19999", "us-east-1", MINIO_BUCKET,
                MINIO_ACCESS_KEY, MINIO_SECRET_KEY, true, 1000L);
        FilesystemPluginDbBackupArtifactVerifier deadVerifier =
                new FilesystemPluginDbBackupArtifactVerifier(dead);
        ApiException unreachable = assertThrows(ApiException.class, () -> deadVerifier.verify(
                "s3://" + MINIO_BUCKET + "/t/p/b/", 10, "a".repeat(64), null));
        assertEquals(503, unreachable.getStatusCode());
        assertEquals(PluginErrorCode.PLUGIN_DB_BACKUP_STORAGE_UNAVAILABLE, unreachable.getCode());

        FilesystemPluginDbBackupArtifactVerifier unconfigured =
                new FilesystemPluginDbBackupArtifactVerifier();
        ApiException missingCfg = assertThrows(ApiException.class, () -> unconfigured.verify(
                "minio://" + MINIO_BUCKET + "/t/p/b/", 10, "a".repeat(64), null));
        assertEquals(503, missingCfg.getStatusCode());
        assertEquals(PluginErrorCode.PLUGIN_DB_BACKUP_STORAGE_UNAVAILABLE, missingCfg.getCode());
    }

    @Test
    @DisplayName("S-36: FILESYSTEM fallback remains functional alongside S3/MinIO adapter")
    void filesystemFallbackRemainsFunctionalPerS36() throws Exception {
        assertEquals("FILESYSTEM", PluginDbStorageProvider.FILESYSTEM.name());
        Path tempDir = Files.createTempDirectory("s21-fs-fallback-");
        try {
            byte[] payload = "s21-filesystem-backup-bytes".getBytes(StandardCharsets.UTF_8);
            Files.write(tempDir.resolve("backup.dump"), payload);
            String sha = S21gTestDatabase.sha256(payload);
            String uri = "file:" + tempDir.toAbsolutePath() + "/";

            PluginDbBackupArtifactVerifier.ArtifactInfo info =
                    multiVerifier.verify(uri, payload.length, sha, null);
            assertEquals(payload.length, info.sizeBytes());
            assertEquals(sha, info.sha256());

            // Tampered local file still fails closed.
            ApiException mismatch = assertThrows(ApiException.class,
                    () -> multiVerifier.verify(uri, payload.length, "0".repeat(64), null));
            assertEquals(422, mismatch.getStatusCode());
            assertEquals(PluginErrorCode.PLUGIN_DB_BACKUP_VERIFY_FAILED, mismatch.getCode());
        } finally {
            Files.deleteIfExists(tempDir.resolve("backup.dump"));
            Files.deleteIfExists(tempDir);
        }
    }

    private String storedEtag(UUID backupId) throws Exception {
        try (Connection admin = S21gTestDatabase.adminConnection();
             PreparedStatement ps = admin.prepareStatement(
                     "SELECT storage_etag FROM core_meta.plugin_db_backup WHERE id = ?")) {
            ps.setObject(1, backupId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString(1) : null;
            }
        }
    }

    private long attestationCount(UUID backupId) throws Exception {
        try (Connection admin = S21gTestDatabase.adminConnection();
             PreparedStatement ps = admin.prepareStatement(
                     "SELECT count(*) FROM core_meta.plugin_db_backup_attestation WHERE backup_id = ?")) {
            ps.setObject(1, backupId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getLong(1);
            }
        }
    }

    private static void set(Object target, String fieldName, Object value) throws Exception {
        Field field = target.getClass().getDeclaredField(fieldName);
        field.setAccessible(true);
        field.set(target, value);
    }
}
