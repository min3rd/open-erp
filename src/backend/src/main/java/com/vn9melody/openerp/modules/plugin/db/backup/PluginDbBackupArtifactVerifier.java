package com.vn9melody.openerp.modules.plugin.db.backup;

import java.time.Instant;

/**
 * Storage-side verification of a backup artifact (DES-DB-S21-001 0.8 section
 * 11.1, M-07). The verifier must HEAD the artifact/manifest, compare the
 * declared size and recompute the SHA-256 before Core marks a backup
 * {@code VERIFIED} or issues a proof attestation. Only real storage access is
 * allowed here; plugin supplied metadata is never trusted.
 */
public interface PluginDbBackupArtifactVerifier {

    /**
     * Evidence captured by the storage HEAD/checksum pass.
     *
     * @param locationUri artifact prefix that was checked
     * @param sizeBytes observed ciphertext size
     * @param sha256 observed SHA-256 hex of the ciphertext
     * @param etag storage etag/opaque version marker
     * @param versionId storage version id, when the backend exposes one
     * @param checkedAt instant of the check
     */
    record ArtifactInfo(String locationUri, long sizeBytes, String sha256, String etag,
                        String versionId, Instant checkedAt) {}

    /**
     * Verifies the artifact at {@code locationUri}.
     *
     * @throws com.vn9melody.openerp.modules.plugin.db.api.PluginDbApiException
     *         {@code 422 PLUGIN_DB_BACKUP_VERIFY_FAILED} when the artifact is
     *         missing, the size or checksum differs or the manifest is
     *         inconsistent; {@code 503 PLUGIN_DB_BACKUP_STORAGE_UNAVAILABLE}
     *         when the storage provider cannot be reached.
     */
    ArtifactInfo verify(String locationUri, long expectedSizeBytes, String expectedSha256,
                        String expectedManifestSha256);
}
