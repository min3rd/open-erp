package com.vn9melody.openerp.modules.plugin.db.backup;

import com.vn9melody.openerp.modules.plugin.api.PluginErrorCode;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbApiException;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Map;

/**
 * Multi-provider implementation of the M-07 artifact verifier supporting
 * {@code FILESYSTEM} ({@code file:}) as the default on-prem fallback (S-36)
 * and {@code S3}/{@code MINIO} ({@code s3://}, {@code minio://}) via
 * {@link S3BackupArtifactStorage} (TASK-628).
 *
 * <p>Convention: the backup prefix contains {@code backup.dump} (the encrypted
 * custom dump) and, when a manifest checksum is supplied,
 * {@code manifest.json}. The verifier reads the real bytes, computes SHA-256
 * and compares size/checksum; a missing or mutated artifact fails closed. No
 * metadata-only verification is ever permitted.</p>
 */
@ApplicationScoped
public class FilesystemPluginDbBackupArtifactVerifier implements PluginDbBackupArtifactVerifier {

    public static final String ARTIFACT_FILE = "backup.dump";
    public static final String MANIFEST_FILE = "manifest.json";

    @Inject
    S3BackupArtifactStorage s3Storage;

    public FilesystemPluginDbBackupArtifactVerifier() {
    }

    public FilesystemPluginDbBackupArtifactVerifier(S3BackupArtifactStorage s3Storage) {
        this.s3Storage = s3Storage;
    }

    @Override
    public ArtifactInfo verify(String locationUri, long expectedSizeBytes, String expectedSha256,
                               String expectedManifestSha256) {
        if (locationUri == null || locationUri.isBlank()) {
            throw verifyFailed("LOCATION_MISSING", locationUri);
        }
        String scheme = scheme(locationUri);
        if ("s3".equals(scheme) || "minio".equals(scheme)) {
            if (s3Storage == null || !s3Storage.isConfigured()) {
                throw new PluginDbApiException(503,
                        PluginErrorCode.PLUGIN_DB_BACKUP_STORAGE_UNAVAILABLE,
                        "Backup storage provider is not configured", Map.of(
                                "provider", scheme.toUpperCase()));
            }
            return s3Storage.verify(locationUri, expectedSizeBytes, expectedSha256,
                    expectedManifestSha256);
        }
        if (!"file".equals(scheme)) {
            throw new PluginDbApiException(503,
                    PluginErrorCode.PLUGIN_DB_BACKUP_STORAGE_UNAVAILABLE,
                    "Backup storage provider is not available", Map.of(
                            "provider", scheme == null ? "UNKNOWN" : scheme.toUpperCase()));
        }
        Path root = toPath(locationUri);
        Path artifact = root.resolve(ARTIFACT_FILE);
        if (!Files.isRegularFile(artifact)) {
            throw verifyFailed("ARTIFACT_MISSING", locationUri);
        }
        long size;
        String sha256;
        Instant modified;
        try (InputStream stream = Files.newInputStream(artifact)) {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] buffer = new byte[64 * 1024];
            long total = 0;
            int read;
            while ((read = stream.read(buffer)) >= 0) {
                digest.update(buffer, 0, read);
                total += read;
            }
            size = total;
            sha256 = HexFormat.of().formatHex(digest.digest());
            modified = Files.getLastModifiedTime(artifact).toInstant();
        } catch (IOException e) {
            throw verifyFailed("ARTIFACT_UNREADABLE", locationUri);
        } catch (Exception e) {
            throw new PluginDbApiException(500, PluginErrorCode.PLUGIN_DB_INTERNAL_ERROR,
                    "Backup artifact could not be verified", Map.of());
        }
        if (expectedSizeBytes >= 0 && size != expectedSizeBytes) {
            throw verifyFailed("SIZE_MISMATCH", locationUri);
        }
        if (expectedSha256 == null || !expectedSha256.equalsIgnoreCase(sha256)) {
            throw verifyFailed("CHECKSUM_MISMATCH", locationUri);
        }
        if (expectedManifestSha256 != null && !expectedManifestSha256.isBlank()) {
            Path manifest = root.resolve(MANIFEST_FILE);
            if (!Files.isRegularFile(manifest)) {
                throw verifyFailed("MANIFEST_MISSING", locationUri);
            }
            String manifestSha = sha256(manifest);
            if (!expectedManifestSha256.equalsIgnoreCase(manifestSha)) {
                throw verifyFailed("MANIFEST_MISMATCH", locationUri);
            }
        }
        return new ArtifactInfo(locationUri, size, sha256, "sha256:" + sha256,
                "fs:" + modified.toEpochMilli(), Instant.now());
    }

    private String sha256(Path file) {
        try (InputStream stream = Files.newInputStream(file)) {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] buffer = new byte[64 * 1024];
            int read;
            while ((read = stream.read(buffer)) >= 0) {
                digest.update(buffer, 0, read);
            }
            return HexFormat.of().formatHex(digest.digest());
        } catch (Exception e) {
            throw verifyFailed("MANIFEST_UNREADABLE", file.toString());
        }
    }

    private String scheme(String locationUri) {
        int separator = locationUri.indexOf(':');
        return separator > 0 ? locationUri.substring(0, separator).toLowerCase() : null;
    }

    private Path toPath(String locationUri) {
        String value = locationUri.substring("file:".length());
        if (value.startsWith("//")) {
            value = value.substring(2);
            if (value.startsWith("/") && value.length() > 3
                    && value.charAt(2) == ':') {
                value = value.substring(1);
            }
        }
        return Path.of(value);
    }

    private PluginDbApiException verifyFailed(String reason, String locationUri) {
        return new PluginDbApiException(422, PluginErrorCode.PLUGIN_DB_BACKUP_VERIFY_FAILED,
                "Backup artifact verification failed", Map.of(
                        "reason", reason,
                        "location_uri", locationUri == null ? "" : locationUri));
    }
}
