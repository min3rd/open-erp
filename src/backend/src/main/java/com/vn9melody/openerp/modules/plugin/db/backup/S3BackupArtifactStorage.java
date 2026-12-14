package com.vn9melody.openerp.modules.plugin.db.backup;

import com.vn9melody.openerp.modules.plugin.api.PluginErrorCode;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbApiException;
import jakarta.enterprise.context.ApplicationScoped;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.eclipse.microprofile.config.inject.ConfigProperty;

/**
 * MinIO / S3-compatible backup artifact storage adapter using JDK
 * {@link HttpClient} and AWS Signature Version 4 (DES-ARCH-S21-001 0.12
 * §3.1/§13.3, DES-DB-S21-001 0.12 §11.1, TASK-628).
 *
 * <p>Supports {@code s3://bucket/prefix/} and {@code minio://bucket/prefix/}
 * URIs with path-style addressing for MinIO. Verification always HEADs the
 * object and streams the actual ciphertext bytes to recompute SHA-256 and size;
 * metadata-only verification is never permitted. Credentials and signatures are
 * never logged or included in exception messages.</p>
 */
@ApplicationScoped
public class S3BackupArtifactStorage {

    private static final DateTimeFormatter AMZ_DATE =
            DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'").withZone(ZoneOffset.UTC);
    private static final String EMPTY_SHA256 =
            "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855";

    @ConfigProperty(name = "openerp.plugin.db.backup.s3.endpoint")
    Optional<String> endpoint;

    @ConfigProperty(name = "openerp.plugin.db.backup.s3.region", defaultValue = "us-east-1")
    String region;

    @ConfigProperty(name = "openerp.plugin.db.backup.s3.bucket", defaultValue = "openerp-plugin-backups")
    String bucket;

    @ConfigProperty(name = "openerp.plugin.db.backup.s3.access-key")
    Optional<String> accessKey;

    @ConfigProperty(name = "openerp.plugin.db.backup.s3.secret-key")
    Optional<String> secretKey;

    @ConfigProperty(name = "openerp.plugin.db.backup.s3.path-style", defaultValue = "true")
    boolean pathStyle;

    @ConfigProperty(name = "openerp.plugin.db.backup.s3.timeout-ms", defaultValue = "10000")
    long timeoutMs;

    private final HttpClient client = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();

    /** Metadata returned from an S3/MinIO HEAD request. */
    public record ObjectHead(long contentLength, String etag, String versionId) {}

    /** Result of uploading an object via {@link #putObject(String, String, byte[])}. */
    public record StoredArtifact(String bucket, String key, long sizeBytes, String sha256,
                                 String etag, String versionId) {}

    /** Parsed {@code s3://} or {@code minio://} location prefix. */
    public record ParsedLocation(String scheme, String bucket, String prefix) {
        public String resolveKey(String fileName) {
            return prefix.isEmpty() ? fileName : prefix + "/" + fileName;
        }
    }

    /** Non-CDI factory for standalone integration tests. */
    public static S3BackupArtifactStorage create(String endpoint, String region, String bucket,
                                                 String accessKey, String secretKey,
                                                 boolean pathStyle, long timeoutMs) {
        S3BackupArtifactStorage storage = new S3BackupArtifactStorage();
        storage.endpoint = (endpoint == null || endpoint.isBlank())
                ? Optional.empty() : Optional.of(endpoint.trim());
        storage.region = (region == null || region.isBlank()) ? "us-east-1" : region.trim();
        storage.bucket = (bucket == null || bucket.isBlank())
                ? "openerp-plugin-backups" : bucket.trim();
        storage.accessKey = Optional.ofNullable(accessKey);
        storage.secretKey = Optional.ofNullable(secretKey);
        storage.pathStyle = pathStyle;
        storage.timeoutMs = timeoutMs > 0 ? timeoutMs : 10000L;
        return storage;
    }

    public boolean isConfigured() {
        return endpoint != null && !endpoint.orElse("").isBlank()
                && accessKey != null && !accessKey.orElse("").isBlank()
                && secretKey != null && !secretKey.orElse("").isBlank();
    }

    public String defaultBucket() {
        return (bucket == null || bucket.isBlank()) ? "openerp-plugin-backups" : bucket.trim();
    }

    /**
     * Parses {@code s3://bucket/prefix/} or {@code minio://bucket/prefix/}.
     * Rejects path traversal segments fail-closed.
     */
    public static ParsedLocation parseLocation(String locationUri) {
        if (locationUri == null || locationUri.isBlank()) {
            throw new PluginDbApiException(422, PluginErrorCode.PLUGIN_DB_BACKUP_VERIFY_FAILED,
                    "Backup artifact location is missing", Map.of("reason", "LOCATION_MISSING"));
        }
        String trimmed = locationUri.trim();
        String scheme;
        String rest;
        if (trimmed.startsWith("s3://")) {
            scheme = "s3";
            rest = trimmed.substring("s3://".length());
        } else if (trimmed.startsWith("minio://")) {
            scheme = "minio";
            rest = trimmed.substring("minio://".length());
        } else {
            throw new PluginDbApiException(422, PluginErrorCode.PLUGIN_DB_BACKUP_LOCATION_INVALID,
                    "Backup artifact location scheme is unsupported",
                    Map.of("location_uri", locationUri));
        }
        int slash = rest.indexOf('/');
        String targetBucket = slash >= 0 ? rest.substring(0, slash) : rest;
        String prefix = slash >= 0 ? rest.substring(slash + 1) : "";
        while (prefix.startsWith("/")) {
            prefix = prefix.substring(1);
        }
        while (prefix.endsWith("/")) {
            prefix = prefix.substring(0, prefix.length() - 1);
        }
        if (targetBucket.isBlank() || !targetBucket.matches("[a-z0-9][a-z0-9.-]{1,61}[a-z0-9]")) {
            throw new PluginDbApiException(422, PluginErrorCode.PLUGIN_DB_BACKUP_LOCATION_INVALID,
                    "Backup storage bucket name is invalid", Map.of("location_uri", locationUri));
        }
        for (String segment : prefix.split("/")) {
            if ("..".equals(segment) || ".".equals(segment)) {
                throw new PluginDbApiException(422, PluginErrorCode.PLUGIN_DB_BACKUP_LOCATION_INVALID,
                        "Backup storage key prefix contains an invalid segment",
                        Map.of("location_uri", locationUri));
            }
        }
        return new ParsedLocation(scheme, targetBucket, prefix);
    }

    /**
     * Verifies {@code backup.dump} (and {@code manifest.json} when declared) by
     * issuing a real HEAD + streaming GET and recomputing SHA-256 over the
     * actual bytes stored in MinIO/S3.
     */
    public PluginDbBackupArtifactVerifier.ArtifactInfo verify(String locationUri,
                                                              long expectedSizeBytes,
                                                              String expectedSha256,
                                                              String expectedManifestSha256) {
        requireConfigured();
        ParsedLocation location = parseLocation(locationUri);
        String artifactKey = location.resolveKey(FilesystemPluginDbBackupArtifactVerifier.ARTIFACT_FILE);

        ObjectHead head = headObject(location.bucket(), artifactKey)
                .orElseThrow(() -> verifyFailed("ARTIFACT_MISSING", locationUri));
        if (expectedSizeBytes >= 0 && head.contentLength() >= 0
                && head.contentLength() != expectedSizeBytes) {
            throw verifyFailed("SIZE_MISMATCH", locationUri);
        }

        StreamDigest observed = streamSha256(location.bucket(), artifactKey, locationUri, "ARTIFACT");
        if (expectedSizeBytes >= 0 && observed.sizeBytes() != expectedSizeBytes) {
            throw verifyFailed("SIZE_MISMATCH", locationUri);
        }
        if (expectedSha256 == null || !expectedSha256.equalsIgnoreCase(observed.sha256())) {
            throw checksumMismatch("CHECKSUM_MISMATCH", locationUri);
        }

        if (expectedManifestSha256 != null && !expectedManifestSha256.isBlank()) {
            String manifestKey = location.resolveKey(
                    FilesystemPluginDbBackupArtifactVerifier.MANIFEST_FILE);
            if (headObject(location.bucket(), manifestKey).isEmpty()) {
                throw verifyFailed("MANIFEST_MISSING", locationUri);
            }
            StreamDigest manifestDigest = streamSha256(location.bucket(), manifestKey,
                    locationUri, "MANIFEST");
            if (!expectedManifestSha256.equalsIgnoreCase(manifestDigest.sha256())) {
                throw checksumMismatch("MANIFEST_MISMATCH", locationUri);
            }
        }

        String etag = (head.etag() != null && !head.etag().isBlank())
                ? head.etag()
                : "sha256:" + observed.sha256();
        return new PluginDbBackupArtifactVerifier.ArtifactInfo(
                locationUri,
                observed.sizeBytes(),
                observed.sha256(),
                etag,
                head.versionId(),
                Instant.now());
    }

    /** Ensures the bucket exists (HEAD, then PUT if 404). */
    public void ensureBucket(String targetBucket) {
        requireConfigured();
        HttpRequest head = signedRequest("HEAD", targetBucket, "", EMPTY_SHA256, null);
        HttpResponse<Void> headResp = send(head, HttpResponse.BodyHandlers.discarding());
        if (headResp.statusCode() >= 200 && headResp.statusCode() < 300) {
            return;
        }
        if (headResp.statusCode() != 404) {
            throw storageUnavailable("BUCKET_HEAD_FAILED", headResp.statusCode());
        }
        HttpRequest create = signedRequest("PUT", targetBucket, "", EMPTY_SHA256,
                HttpRequest.BodyPublishers.noBody());
        HttpResponse<Void> createResp = send(create, HttpResponse.BodyHandlers.discarding());
        if (createResp.statusCode() >= 200 && createResp.statusCode() < 300) {
            return;
        }
        if (createResp.statusCode() == 409) {
            // BucketAlreadyOwnedByYou / concurrent creation race
            return;
        }
        throw storageUnavailable("BUCKET_CREATE_FAILED", createResp.statusCode());
    }

    /** Uploads an object to MinIO/S3 using AWS SigV4. */
    public StoredArtifact putObject(String targetBucket, String key, byte[] payload) {
        requireConfigured();
        byte[] content = payload == null ? new byte[0] : payload;
        String payloadHash = sha256Hex(content);
        HttpRequest request = signedRequest("PUT", targetBucket, key, payloadHash,
                HttpRequest.BodyPublishers.ofByteArray(content));
        HttpResponse<Void> response = send(request, HttpResponse.BodyHandlers.discarding());
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw storageUnavailable("PUT_FAILED", response.statusCode());
        }
        String etag = stripQuotes(response.headers().firstValue("etag").orElse(""));
        String versionId = response.headers().firstValue("x-amz-version-id").orElse(null);
        return new StoredArtifact(targetBucket, key, content.length, payloadHash, etag, versionId);
    }

    /** Deletes an object from MinIO/S3; 404 is treated as idempotent. */
    public void deleteObject(String targetBucket, String key) {
        requireConfigured();
        HttpRequest request = signedRequest("DELETE", targetBucket, key, EMPTY_SHA256, null);
        HttpResponse<Void> response = send(request, HttpResponse.BodyHandlers.discarding());
        if (response.statusCode() == 404) {
            return;
        }
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw storageUnavailable("DELETE_FAILED", response.statusCode());
        }
    }

    /** HEADs an object and returns its size, ETag and optional version ID. */
    public Optional<ObjectHead> headObject(String targetBucket, String key) {
        requireConfigured();
        HttpRequest request = signedRequest("HEAD", targetBucket, key, EMPTY_SHA256, null);
        HttpResponse<Void> response = send(request, HttpResponse.BodyHandlers.discarding());
        if (response.statusCode() == 404) {
            return Optional.empty();
        }
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw storageUnavailable("HEAD_FAILED", response.statusCode());
        }
        long length = response.headers().firstValue("content-length")
                .map(S3BackupArtifactStorage::parseLongSafe).orElse(-1L);
        String etag = stripQuotes(response.headers().firstValue("etag").orElse(""));
        String versionId = response.headers().firstValue("x-amz-version-id").orElse(null);
        return Optional.of(new ObjectHead(length, etag, versionId));
    }

    private record StreamDigest(long sizeBytes, String sha256) {}

    private StreamDigest streamSha256(String targetBucket, String key, String locationUri,
                                      String kind) {
        HttpRequest request = signedRequest("GET", targetBucket, key, EMPTY_SHA256, null);
        HttpResponse<InputStream> response = send(request, HttpResponse.BodyHandlers.ofInputStream());
        if (response.statusCode() == 404) {
            closeQuietly(response.body());
            throw verifyFailed(kind + "_MISSING", locationUri);
        }
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            closeQuietly(response.body());
            throw storageUnavailable("GET_FAILED", response.statusCode());
        }
        try (InputStream stream = response.body()) {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] buffer = new byte[64 * 1024];
            long total = 0L;
            int read;
            while ((read = stream.read(buffer)) >= 0) {
                digest.update(buffer, 0, read);
                total += read;
            }
            return new StreamDigest(total, HexFormat.of().formatHex(digest.digest()));
        } catch (IOException e) {
            throw storageUnavailable("STREAM_READ_FAILED", 0);
        } catch (Exception e) {
            throw new PluginDbApiException(500, PluginErrorCode.PLUGIN_DB_INTERNAL_ERROR,
                    "Backup artifact could not be hashed", Map.of());
        }
    }

    private HttpRequest signedRequest(String method, String targetBucket, String key,
                                      String payloadHash, HttpRequest.BodyPublisher bodyPublisher) {
        String baseEndpoint = trimTrailingSlash(endpoint.orElse(""));
        URI base = URI.create(baseEndpoint);
        String canonicalUri;
        URI targetUri;
        String hostHeader;
        if (pathStyle) {
            canonicalUri = buildPathStyleUri(targetBucket, key);
            targetUri = URI.create(baseEndpoint + canonicalUri);
            hostHeader = hostHeader(base);
        } else {
            canonicalUri = buildVirtualHostUri(key);
            String virtualHost = targetBucket + "." + base.getHost();
            String portPart = hasExplicitPort(base) ? ":" + base.getPort() : "";
            targetUri = URI.create(base.getScheme() + "://" + virtualHost + portPart + canonicalUri);
            hostHeader = virtualHost + portPart;
        }

        String amzDate = AMZ_DATE.format(Instant.now());
        String dateStamp = amzDate.substring(0, 8);
        String effectiveRegion = (region == null || region.isBlank()) ? "us-east-1" : region.trim();
        String authorization = authorization(method, canonicalUri, hostHeader, amzDate, dateStamp,
                effectiveRegion, payloadHash);

        HttpRequest.Builder builder = HttpRequest.newBuilder(targetUri)
                .timeout(Duration.ofMillis(Math.max(500L, timeoutMs)))
                .header("x-amz-date", amzDate)
                .header("x-amz-content-sha256", payloadHash)
                .header("Authorization", authorization);

        if ("PUT".equals(method) && bodyPublisher != null) {
            if (key != null && !key.isBlank()) {
                builder.header("Content-Type", "application/octet-stream");
            }
            builder.PUT(bodyPublisher);
        } else if ("HEAD".equals(method)) {
            builder.method("HEAD", HttpRequest.BodyPublishers.noBody());
        } else if ("DELETE".equals(method)) {
            builder.DELETE();
        } else {
            builder.GET();
        }
        return builder.build();
    }

    private <T> HttpResponse<T> send(HttpRequest request, HttpResponse.BodyHandler<T> handler) {
        try {
            return client.send(request, handler);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw storageUnavailable("INTERRUPTED", 0);
        } catch (IOException | RuntimeException e) {
            throw storageUnavailable("UNREACHABLE", 0);
        }
    }

    private String authorization(String method, String canonicalUri, String hostHeader,
                                 String amzDate, String dateStamp, String effectiveRegion,
                                 String payloadHash) {
        String canonicalHeaders = "host:" + hostHeader + "\n"
                + "x-amz-content-sha256:" + payloadHash + "\n"
                + "x-amz-date:" + amzDate + "\n";
        String signedHeaders = "host;x-amz-content-sha256;x-amz-date";
        String canonicalRequest = method + "\n"
                + canonicalUri + "\n"
                + "\n"
                + canonicalHeaders + "\n"
                + signedHeaders + "\n"
                + payloadHash;
        String scope = dateStamp + "/" + effectiveRegion + "/s3/aws4_request";
        String stringToSign = "AWS4-HMAC-SHA256\n"
                + amzDate + "\n"
                + scope + "\n"
                + sha256Hex(canonicalRequest.getBytes(StandardCharsets.UTF_8));
        byte[] signingKey = hmacChain(
                ("AWS4" + secretKey.orElse("")).getBytes(StandardCharsets.UTF_8),
                dateStamp, effectiveRegion, "s3", "aws4_request");
        String signature = HexFormat.of().formatHex(
                hmac(signingKey, stringToSign.getBytes(StandardCharsets.UTF_8)));
        return "AWS4-HMAC-SHA256 Credential=" + accessKey.orElse("") + "/" + scope
                + ", SignedHeaders=" + signedHeaders
                + ", Signature=" + signature;
    }

    private void requireConfigured() {
        if (!isConfigured()) {
            throw new PluginDbApiException(503,
                    PluginErrorCode.PLUGIN_DB_BACKUP_STORAGE_UNAVAILABLE,
                    "S3/MinIO backup storage is not configured",
                    Map.of("provider", "S3"));
        }
    }

    private PluginDbApiException verifyFailed(String reason, String locationUri) {
        return new PluginDbApiException(422, PluginErrorCode.PLUGIN_DB_BACKUP_VERIFY_FAILED,
                "Backup artifact verification failed", Map.of(
                        "reason", reason,
                        "location_uri", locationUri == null ? "" : locationUri));
    }

    private PluginDbApiException checksumMismatch(String reason, String locationUri) {
        return new PluginDbApiException(422,
                PluginErrorCode.PLUGIN_DB_BACKUP_PROOF_CHECKSUM_MISMATCH,
                "Backup artifact checksum does not match declared digest", Map.of(
                        "reason", reason,
                        "location_uri", locationUri == null ? "" : locationUri));
    }

    private PluginDbApiException storageUnavailable(String reason, int httpStatus) {
        Map<String, Object> params = httpStatus > 0
                ? Map.of("provider", "S3", "reason", reason, "status", httpStatus)
                : Map.of("provider", "S3", "reason", reason);
        return new PluginDbApiException(503,
                PluginErrorCode.PLUGIN_DB_BACKUP_STORAGE_UNAVAILABLE,
                "Backup storage provider is unavailable", params);
    }

    private static String buildPathStyleUri(String targetBucket, String key) {
        if (key == null || key.isBlank()) {
            return "/" + awsEncodeSegment(targetBucket);
        }
        return "/" + awsEncodeSegment(targetBucket) + "/" + encodeKey(key);
    }

    private static String buildVirtualHostUri(String key) {
        if (key == null || key.isBlank()) {
            return "/";
        }
        return "/" + encodeKey(key);
    }

    private static String encodeKey(String key) {
        String normalized = key;
        while (normalized.startsWith("/")) {
            normalized = normalized.substring(1);
        }
        StringBuilder encoded = new StringBuilder();
        String[] segments = normalized.split("/", -1);
        for (int i = 0; i < segments.length; i++) {
            if (i > 0) {
                encoded.append('/');
            }
            encoded.append(awsEncodeSegment(segments[i]));
        }
        return encoded.toString();
    }

    private static String awsEncodeSegment(String segment) {
        return URLEncoder.encode(segment, StandardCharsets.UTF_8)
                .replace("+", "%20")
                .replace("*", "%2A")
                .replace("%7E", "~");
    }

    private static String hostHeader(URI uri) {
        String host = uri.getHost().toLowerCase(Locale.ROOT);
        return hasExplicitPort(uri) ? host + ":" + uri.getPort() : host;
    }

    private static boolean hasExplicitPort(URI uri) {
        int port = uri.getPort();
        if (port <= 0) {
            return false;
        }
        if ("http".equalsIgnoreCase(uri.getScheme()) && port == 80) {
            return false;
        }
        return !("https".equalsIgnoreCase(uri.getScheme()) && port == 443);
    }

    private static String trimTrailingSlash(String value) {
        String result = value.trim();
        while (result.endsWith("/")) {
            result = result.substring(0, result.length() - 1);
        }
        return result;
    }

    private static String stripQuotes(String value) {
        if (value == null) {
            return "";
        }
        String trimmed = value.trim();
        if (trimmed.length() >= 2 && trimmed.startsWith("\"") && trimmed.endsWith("\"")) {
            return trimmed.substring(1, trimmed.length() - 1);
        }
        return trimmed;
    }

    private static long parseLongSafe(String value) {
        try {
            return Long.parseLong(value.trim());
        } catch (NumberFormatException e) {
            return -1L;
        }
    }

    private static void closeQuietly(InputStream stream) {
        if (stream != null) {
            try {
                stream.close();
            } catch (IOException ignored) {
                // best effort
            }
        }
    }

    private static byte[] hmacChain(byte[] key, String... values) {
        byte[] current = key;
        for (String value : values) {
            current = hmac(current, value.getBytes(StandardCharsets.UTF_8));
        }
        return current;
    }

    private static byte[] hmac(byte[] key, byte[] value) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(key, "HmacSHA256"));
            return mac.doFinal(value);
        } catch (Exception e) {
            throw new IllegalStateException("HMAC-SHA256 failure", e);
        }
    }

    private static String sha256Hex(byte[] payload) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(payload));
        } catch (Exception e) {
            throw new IllegalStateException("SHA-256 failure", e);
        }
    }
}
