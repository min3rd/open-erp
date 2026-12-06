package com.vn9melody.openerp.plugins.doctpl.service;

import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import com.vn9melody.openerp.plugin.sdk.runtime.TenantContext;
import com.vn9melody.openerp.plugins.doctpl.api.DocumentTemplateErrorCode;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.eclipse.microprofile.config.inject.ConfigProperty;

/**
 * Tenant-prefixed blob storage with local filesystem fallback (dev) and a
 * signed-download token using the canonical Core passthrough contract.
 */
@ApplicationScoped
public class BlobStore {

    private static final String SIGNED_PATH = "/api/v1/plugins/runtime/document-template";
    private static final String SIGNED_URL_BASE =
            "/api/v1/plugins/runtime/document-template/api/v1/doctpl/signed-documents/";
    private static final String CANONICAL_PREFIX = "dtv-signed-v1";

    @ConfigProperty(name = "doctpl.files.storage-dir", defaultValue = "data/document-template-files")
    String storageDir;

    @ConfigProperty(name = "doctpl.signed.hmac-secret", defaultValue = "openerp-doctpl-dev-signed-url-secret")
    String signingSecret;

    @ConfigProperty(name = "doctpl.signed.ttl-seconds", defaultValue = "300")
    long ttlSeconds;

    @ConfigProperty(name = "doctpl.signed.batch-ttl-seconds", defaultValue = "86400")
    long batchTtlSeconds;

    @Inject
    TenantContext tenantContext;

    public record StoredBlob(String storageKey, String sha256, long size) {}

    public record SignedDownload(String url, Instant expiresAt, long expiresInSeconds) {}

    public StoredBlob store(byte[] bytes, String extension) {
        UUID tenantId = requireTenant();
        String safeExtension = extension == null || extension.isBlank() ? "bin"
                : extension.replaceAll("[^a-zA-Z0-9]", "").toLowerCase();
        String storageKey = tenantId + "/document-template/" + UUID.randomUUID() + "." + safeExtension;
        try {
            Path target = resolve(storageKey);
            Files.createDirectories(target.getParent());
            Files.write(target, bytes);
        } catch (IOException e) {
            throw new ApiException(500, DocumentTemplateErrorCode.STORAGE_FAILED,
                    "Cannot write document blob");
        }
        return new StoredBlob(storageKey, Json.sha256(bytes), bytes.length);
    }

    public byte[] read(String storageKey) {
        UUID tenantId = requireTenant();
        if (storageKey == null || !storageKey.startsWith(tenantId + "/")) {
            throw new ApiException(403, DocumentTemplateErrorCode.SIGNED_URL_INVALID,
                    "Blob does not belong to the current tenant");
        }
        try {
            return Files.readAllBytes(resolve(storageKey));
        } catch (IOException e) {
            throw new ApiException(404, DocumentTemplateErrorCode.SNAPSHOT_NOT_FOUND,
                    "Document blob was not found");
        }
    }

    public byte[] readForSignedTenant(UUID tenantId, String storageKey) {
        if (tenantId == null || storageKey == null || !storageKey.startsWith(tenantId + "/")) {
            throw new ApiException(403, DocumentTemplateErrorCode.SIGNED_URL_INVALID,
                    "Signed URL tenant does not match the blob");
        }
        try {
            return Files.readAllBytes(resolve(storageKey));
        } catch (IOException e) {
            throw new ApiException(404, DocumentTemplateErrorCode.SNAPSHOT_NOT_FOUND,
                    "Document blob was not found");
        }
    }

    public SignedDownload signedUrl(UUID snapshotId, String storageKey, boolean batch) {
        UUID tenantId = requireTenant();
        long ttl = batch ? batchTtlSeconds : ttlSeconds;
        long expires = Instant.now().getEpochSecond() + ttl;
        Map<String, String> payload = new LinkedHashMap<>();
        payload.put("tenant", tenantId.toString());
        payload.put("snapshot", snapshotId == null ? "" : snapshotId.toString());
        payload.put("key", storageKey);
        payload.put("exp", String.valueOf(expires));
        String token = base64Url(Json.write(payload).getBytes(StandardCharsets.UTF_8));
        String signature = sign(tenantId.toString(), token, expires);
        String url = SIGNED_URL_BASE + token
                + "?tenant_id=" + tenantId + "&sig=" + signature + "&exp=" + expires;
        return new SignedDownload(url, Instant.ofEpochSecond(expires), ttl);
    }

    public SignedPayload verifySigned(String tenantIdValue, String token, String signature, String expValue) {
        UUID tenantId;
        long expires;
        try {
            tenantId = UUID.fromString(tenantIdValue);
            expires = Long.parseLong(expValue);
        } catch (Exception e) {
            throw new ApiException(401, DocumentTemplateErrorCode.SIGNED_URL_INVALID,
                    "Signed URL is malformed");
        }
        if (expires < Instant.now().getEpochSecond()) {
            throw new ApiException(410, DocumentTemplateErrorCode.SIGNED_URL_EXPIRED,
                    "Signed URL has expired");
        }
        String expected = sign(tenantId.toString(), token, expires);
        if (signature == null || !constantTimeEquals(expected, signature)) {
            throw new ApiException(401, DocumentTemplateErrorCode.SIGNED_URL_INVALID,
                    "Signed URL signature is invalid");
        }
        byte[] decoded;
        try {
            decoded = Base64.getUrlDecoder().decode(token);
        } catch (IllegalArgumentException e) {
            throw new ApiException(401, DocumentTemplateErrorCode.SIGNED_URL_INVALID,
                    "Signed URL token is invalid");
        }
        JsonNodePayload payload = JsonNodePayload.parse(new String(decoded, StandardCharsets.UTF_8));
        if (!tenantId.toString().equals(payload.tenant())) {
            throw new ApiException(401, DocumentTemplateErrorCode.SIGNED_URL_INVALID,
                    "Signed URL tenant mismatch");
        }
        return new SignedPayload(tenantId, payload.snapshotId(), payload.key(), Instant.ofEpochSecond(expires));
    }

    public record SignedPayload(UUID tenantId, UUID snapshotId, String storageKey, Instant expiresAt) {}

    private record JsonNodePayload(String tenant, String snapshot, String key) {
        static JsonNodePayload parse(String json) {
            var node = Json.parseOrObject(json);
            return new JsonNodePayload(node.path("tenant").asText(null),
                    node.path("snapshot").asText(null), node.path("key").asText(null));
        }

        UUID snapshotId() {
            try {
                return snapshot == null || snapshot.isBlank() ? null : UUID.fromString(snapshot);
            } catch (IllegalArgumentException e) {
                return null;
            }
        }
    }

    private Path resolve(String storageKey) {
        Path root = Path.of(storageDir).toAbsolutePath().normalize();
        Path target = root.resolve(storageKey).normalize();
        if (!target.startsWith(root)) {
            throw new ApiException(403, DocumentTemplateErrorCode.STORAGE_FAILED,
                    "Blob path escapes the storage root");
        }
        return target;
    }

    private String sign(String tenantId, String token, long expires) {
        String canonical = CANONICAL_PREFIX + "\n" + SIGNED_PATH + "\n" + tenantId + "\n" + token + "\n" + expires;
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(signingSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return base64Url(mac.doFinal(canonical.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException("HMAC unavailable", e);
        }
    }

    private static String base64Url(byte[] bytes) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private static boolean constantTimeEquals(String left, String right) {
        return java.security.MessageDigest.isEqual(
                left.getBytes(StandardCharsets.UTF_8), right.getBytes(StandardCharsets.UTF_8));
    }

    private UUID requireTenant() {
        UUID tenantId = tenantContext.tenantId();
        if (tenantId == null) {
            throw new ApiException(401, DocumentTemplateErrorCode.SIGNED_URL_INVALID,
                    "A tenant context is required");
        }
        return tenantId;
    }

    public static String hex(byte[] bytes) {
        return HexFormat.of().formatHex(bytes);
    }
}
