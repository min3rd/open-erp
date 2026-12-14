package com.vn9melody.openerp.plugin.sdk.data;

import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/**
 * Plugin-side backup artifact storage client supporting MinIO/S3
 * ({@code minio://} and {@code s3://} with AWS Signature Version 4 path-style
 * addressing, matching Core's {@code S3BackupArtifactStorage}) and
 * {@code FILESYSTEM} ({@code file://} / {@code file:/}) fallback
 * (DES-DB-S21-001 0.12 §11.1, TASK-629).
 *
 * <p>Credentials and signatures are never logged or included in exception
 * messages.</p>
 */
public class PluginDbBackupArtifactStore {

    public static final String ARTIFACT_FILE = "backup.dump";
    public static final String MANIFEST_FILE = "manifest.json";
    public static final String FILTERED_TOC_FILE = "toc.filtered.list";

    private static final DateTimeFormatter AMZ_DATE =
            DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'").withZone(ZoneOffset.UTC);
    private static final String EMPTY_SHA256 =
            "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855";

    private final String endpoint;
    private final String region;
    private final String defaultBucket;
    private final String accessKey;
    private final String secretKey;
    private final boolean pathStyle;
    private final long timeoutMs;
    private final HttpClient httpClient;

    public record ParsedS3Location(String scheme, String bucket, String prefix) {
        public String resolveKey(String fileName) {
            return prefix.isEmpty() ? fileName : prefix + "/" + fileName;
        }
    }

    public record StoredObject(String locationUri, String fileName, long sizeBytes, String sha256,
                               String etag, String versionId) {}

    public record DownloadedObject(Path file, long sizeBytes, String sha256) {}

    public PluginDbBackupArtifactStore(PluginDataSettings settings) {
        this(
                settings.backupS3Endpoint(),
                settings.backupS3Region(),
                settings.backupS3Bucket(),
                settings.backupS3AccessKey(),
                settings.backupS3SecretKey(),
                settings.backupS3PathStyle(),
                settings.backupS3TimeoutMs());
    }

    public PluginDbBackupArtifactStore(String endpoint, String region, String defaultBucket,
                                       String accessKey, String secretKey, boolean pathStyle,
                                       long timeoutMs) {
        this.endpoint = (endpoint == null || endpoint.isBlank()) ? null : trimTrailingSlash(endpoint);
        this.region = (region == null || region.isBlank()) ? "us-east-1" : region.trim();
        this.defaultBucket = (defaultBucket == null || defaultBucket.isBlank())
                ? "openerp-plugin-backups" : defaultBucket.trim();
        this.accessKey = (accessKey == null || accessKey.isBlank()) ? null : accessKey;
        this.secretKey = (secretKey == null || secretKey.isBlank()) ? null : secretKey;
        this.pathStyle = pathStyle;
        this.timeoutMs = timeoutMs > 0 ? timeoutMs : 10_000L;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofMillis(Math.min(5_000L, Math.max(500L, this.timeoutMs))))
                .build();
    }

    public boolean isS3Configured() {
        return endpoint != null && !endpoint.isBlank()
                && accessKey != null && !accessKey.isBlank()
                && secretKey != null && !secretKey.isBlank();
    }

    public String defaultBucket() {
        return defaultBucket;
    }

    public static ParsedS3Location parseS3Location(String locationUri) {
        if (locationUri == null || locationUri.isBlank()) {
            throw new ApiException(400, PluginDbErrorCode.PLUGIN_DB_BACKUP_LOCATION_INVALID,
                    "Backup artifact location is missing", Map.of());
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
            throw new ApiException(400, PluginDbErrorCode.PLUGIN_DB_BACKUP_LOCATION_INVALID,
                    "Backup artifact location scheme is unsupported",
                    Map.of(PluginDataJson.LOCATION_URI, locationUri));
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
            throw new ApiException(400, PluginDbErrorCode.PLUGIN_DB_BACKUP_LOCATION_INVALID,
                    "Backup storage bucket name is invalid",
                    Map.of(PluginDataJson.LOCATION_URI, locationUri));
        }
        for (String segment : prefix.split("/")) {
            if ("..".equals(segment) || ".".equals(segment)) {
                throw new ApiException(400, PluginDbErrorCode.PLUGIN_DB_BACKUP_LOCATION_INVALID,
                        "Backup storage key prefix contains an invalid segment",
                        Map.of(PluginDataJson.LOCATION_URI, locationUri));
            }
        }
        return new ParsedS3Location(scheme, targetBucket, prefix);
    }

    /** Ensures an S3/MinIO bucket exists (HEAD, then PUT if 404). */
    public void ensureBucket(String targetBucket) {
        requireS3Configured();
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
        if ((createResp.statusCode() >= 200 && createResp.statusCode() < 300)
                || createResp.statusCode() == 409) {
            return;
        }
        throw storageUnavailable("BUCKET_CREATE_FAILED", createResp.statusCode());
    }

    /** Uploads a local file as {@code fileName} under {@code locationUri} (S3/MinIO or FILESYSTEM). */
    public StoredObject uploadFile(String locationUri, String fileName, Path sourceFile) {
        Objects.requireNonNull(sourceFile, "sourceFile");
        byte[] bytes;
        try {
            bytes = Files.readAllBytes(sourceFile);
        } catch (IOException e) {
            throw new ApiException(500, PluginDbErrorCode.PLUGIN_DB_BACKUP_UPLOAD_FAILED,
                    "Cannot read local backup artifact before upload",
                    Map.of("file", fileName));
        }
        return uploadBytes(locationUri, fileName, bytes);
    }

    /** Uploads raw bytes as {@code fileName} under {@code locationUri} (S3/MinIO or FILESYSTEM). */
    public StoredObject uploadBytes(String locationUri, String fileName, byte[] payload) {
        String safeFile = requireSafeFileName(fileName);
        byte[] content = payload == null ? new byte[0] : payload;
        String scheme = scheme(locationUri);
        if ("s3".equals(scheme) || "minio".equals(scheme)) {
            requireS3Configured();
            ParsedS3Location loc = parseS3Location(locationUri);
            ensureBucket(loc.bucket());
            String key = loc.resolveKey(safeFile);
            String payloadHash = sha256Hex(content);
            HttpRequest request = signedRequest("PUT", loc.bucket(), key, payloadHash,
                    HttpRequest.BodyPublishers.ofByteArray(content));
            HttpResponse<Void> response = send(request, HttpResponse.BodyHandlers.discarding());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw storageUnavailable("PUT_FAILED", response.statusCode());
            }
            String etag = stripQuotes(response.headers().firstValue("etag").orElse(""));
            String versionId = response.headers().firstValue("x-amz-version-id").orElse(null);
            return new StoredObject(locationUri, safeFile, content.length, payloadHash, etag, versionId);
        }
        if ("file".equals(scheme)) {
            Path root = toLocalPath(locationUri);
            try {
                Files.createDirectories(root);
                Path target = root.resolve(safeFile).normalize();
                if (!target.startsWith(root.normalize())) {
                    throw new ApiException(400, PluginDbErrorCode.PLUGIN_DB_BACKUP_LOCATION_INVALID,
                            "Resolved artifact path escapes backup root",
                            Map.of(PluginDataJson.LOCATION_URI, locationUri));
                }
                Files.write(target, content);
                String sha = sha256Hex(content);
                return new StoredObject(locationUri, safeFile, content.length, sha,
                        "sha256:" + sha, "fs:" + Files.getLastModifiedTime(target).toMillis());
            } catch (IOException e) {
                throw new ApiException(503, PluginDbErrorCode.PLUGIN_DB_BACKUP_STORAGE_UNAVAILABLE,
                        "Cannot write backup artifact to filesystem storage",
                        Map.of(PluginDataJson.PROVIDER, "FILESYSTEM"));
            }
        }
        throw new ApiException(503, PluginDbErrorCode.PLUGIN_DB_BACKUP_STORAGE_UNAVAILABLE,
                "Backup storage scheme is unsupported",
                Map.of(PluginDataJson.PROVIDER, scheme == null ? "UNKNOWN" : scheme.toUpperCase(Locale.ROOT)));
    }

    /** Downloads {@code fileName} from {@code locationUri} to {@code destination} and computes SHA-256. */
    public DownloadedObject downloadFile(String locationUri, String fileName, Path destination) {
        String safeFile = requireSafeFileName(fileName);
        Objects.requireNonNull(destination, "destination");
        String scheme = scheme(locationUri);
        if ("s3".equals(scheme) || "minio".equals(scheme)) {
            requireS3Configured();
            ParsedS3Location loc = parseS3Location(locationUri);
            String key = loc.resolveKey(safeFile);
            HttpRequest request = signedRequest("GET", loc.bucket(), key, EMPTY_SHA256, null);
            HttpResponse<InputStream> response = send(request, HttpResponse.BodyHandlers.ofInputStream());
            if (response.statusCode() == 404) {
                closeQuietly(response.body());
                throw new ApiException(404, PluginDbErrorCode.PLUGIN_DB_RESTORE_ARTIFACT_UNAVAILABLE,
                        "Backup artifact was not found in storage",
                        Map.of("file", safeFile));
            }
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                closeQuietly(response.body());
                throw storageUnavailable("GET_FAILED", response.statusCode());
            }
            return streamToFile(response.body(), destination);
        }
        if ("file".equals(scheme)) {
            Path root = toLocalPath(locationUri);
            Path source = root.resolve(safeFile).normalize();
            if (!source.startsWith(root.normalize())) {
                throw new ApiException(400, PluginDbErrorCode.PLUGIN_DB_BACKUP_LOCATION_INVALID,
                        "Resolved artifact path escapes backup root",
                        Map.of(PluginDataJson.LOCATION_URI, locationUri));
            }
            if (!Files.isRegularFile(source)) {
                throw new ApiException(404, PluginDbErrorCode.PLUGIN_DB_RESTORE_ARTIFACT_UNAVAILABLE,
                        "Backup artifact was not found in filesystem storage",
                        Map.of("file", safeFile));
            }
            try (InputStream in = Files.newInputStream(source)) {
                return streamToFile(in, destination);
            } catch (IOException e) {
                throw new ApiException(503, PluginDbErrorCode.PLUGIN_DB_RESTORE_ARTIFACT_UNAVAILABLE,
                        "Cannot read backup artifact from filesystem storage",
                        Map.of("file", safeFile));
            }
        }
        throw new ApiException(503, PluginDbErrorCode.PLUGIN_DB_BACKUP_STORAGE_UNAVAILABLE,
                "Backup storage scheme is unsupported",
                Map.of(PluginDataJson.PROVIDER, scheme == null ? "UNKNOWN" : scheme.toUpperCase(Locale.ROOT)));
    }

    /** Downloads optional bytes (returns empty when object does not exist). */
    public Optional<byte[]> downloadOptionalBytes(String locationUri, String fileName) {
        String safeFile = requireSafeFileName(fileName);
        String scheme = scheme(locationUri);
        if ("s3".equals(scheme) || "minio".equals(scheme)) {
            requireS3Configured();
            ParsedS3Location loc = parseS3Location(locationUri);
            String key = loc.resolveKey(safeFile);
            HttpRequest request = signedRequest("GET", loc.bucket(), key, EMPTY_SHA256, null);
            HttpResponse<byte[]> response = send(request, HttpResponse.BodyHandlers.ofByteArray());
            if (response.statusCode() == 404) {
                return Optional.empty();
            }
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw storageUnavailable("GET_FAILED", response.statusCode());
            }
            return Optional.ofNullable(response.body());
        }
        if ("file".equals(scheme)) {
            Path root = toLocalPath(locationUri);
            Path source = root.resolve(safeFile).normalize();
            if (!source.startsWith(root.normalize()) || !Files.isRegularFile(source)) {
                return Optional.empty();
            }
            try {
                return Optional.of(Files.readAllBytes(source));
            } catch (IOException e) {
                return Optional.empty();
            }
        }
        return Optional.empty();
    }

    /** Deletes an object from S3/MinIO (404 treated as idempotent); useful for test cleanup. */
    public void deleteS3Object(String locationUri, String fileName) {
        String safeFile = requireSafeFileName(fileName);
        requireS3Configured();
        ParsedS3Location loc = parseS3Location(locationUri);
        String key = loc.resolveKey(safeFile);
        HttpRequest request = signedRequest("DELETE", loc.bucket(), key, EMPTY_SHA256, null);
        HttpResponse<Void> response = send(request, HttpResponse.BodyHandlers.discarding());
        if (response.statusCode() == 404) {
            return;
        }
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw storageUnavailable("DELETE_FAILED", response.statusCode());
        }
    }

    /** Computes lowercase hex SHA-256 of a local file by streaming. */
    public static String sha256File(Path file) {
        try (InputStream stream = Files.newInputStream(file)) {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] buffer = new byte[64 * 1024];
            int read;
            while ((read = stream.read(buffer)) >= 0) {
                digest.update(buffer, 0, read);
            }
            return HexFormat.of().formatHex(digest.digest());
        } catch (Exception e) {
            throw new ApiException(500, PluginDbErrorCode.PLUGIN_DB_BACKUP_DUMP_FAILED,
                    "Failed to compute SHA-256 for backup artifact", Map.of());
        }
    }

    public static String sha256Hex(byte[] payload) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(payload));
        } catch (Exception e) {
            throw new IllegalStateException("SHA-256 failure", e);
        }
    }

    private DownloadedObject streamToFile(InputStream input, Path destination) {
        try (InputStream stream = input) {
            if (destination.getParent() != null) {
                Files.createDirectories(destination.getParent());
            }
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            long total = 0L;
            byte[] buffer = new byte[64 * 1024];
            try (OutputStream out = Files.newOutputStream(destination)) {
                int read;
                while ((read = stream.read(buffer)) >= 0) {
                    out.write(buffer, 0, read);
                    digest.update(buffer, 0, read);
                    total += read;
                }
            }
            return new DownloadedObject(destination, total, HexFormat.of().formatHex(digest.digest()));
        } catch (IOException e) {
            throw new ApiException(503, PluginDbErrorCode.PLUGIN_DB_RESTORE_ARTIFACT_UNAVAILABLE,
                    "Failed to stream backup artifact from storage", Map.of());
        } catch (Exception e) {
            throw new ApiException(500, PluginDbErrorCode.PLUGIN_DB_RESTORE_ARTIFACT_UNAVAILABLE,
                    "Failed to hash downloaded backup artifact", Map.of());
        }
    }

    private HttpRequest signedRequest(String method, String targetBucket, String key,
                                      String payloadHash, HttpRequest.BodyPublisher bodyPublisher) {
        URI base = URI.create(endpoint);
        String canonicalUri;
        URI targetUri;
        String hostHeader;
        if (pathStyle) {
            canonicalUri = buildPathStyleUri(targetBucket, key);
            targetUri = URI.create(endpoint + canonicalUri);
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
        String authorization = authorization(method, canonicalUri, hostHeader, amzDate, dateStamp,
                region, payloadHash);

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
            return httpClient.send(request, handler);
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
                ("AWS4" + secretKey).getBytes(StandardCharsets.UTF_8),
                dateStamp, effectiveRegion, "s3", "aws4_request");
        String signature = HexFormat.of().formatHex(
                hmac(signingKey, stringToSign.getBytes(StandardCharsets.UTF_8)));
        return "AWS4-HMAC-SHA256 Credential=" + accessKey + "/" + scope
                + ", SignedHeaders=" + signedHeaders
                + ", Signature=" + signature;
    }

    private void requireS3Configured() {
        if (!isS3Configured()) {
            throw new ApiException(503, PluginDbErrorCode.PLUGIN_DB_BACKUP_STORAGE_UNAVAILABLE,
                    "S3/MinIO backup storage is not configured",
                    Map.of(PluginDataJson.PROVIDER, "S3"));
        }
    }

    private ApiException storageUnavailable(String reason, int httpStatus) {
        Map<String, Object> params = httpStatus > 0
                ? Map.of(PluginDataJson.PROVIDER, "S3", "reason", reason, "status", httpStatus)
                : Map.of(PluginDataJson.PROVIDER, "S3", "reason", reason);
        return new ApiException(503, PluginDbErrorCode.PLUGIN_DB_BACKUP_STORAGE_UNAVAILABLE,
                "Backup storage provider is unavailable", params);
    }

    private static String requireSafeFileName(String fileName) {
        if (fileName == null || fileName.isBlank() || fileName.contains("/")
                || fileName.contains("\\") || fileName.contains("..")) {
            throw new ApiException(400, PluginDbErrorCode.PLUGIN_DB_BACKUP_LOCATION_INVALID,
                    "Backup file name is invalid", Map.of());
        }
        return fileName.trim();
    }

    private static String scheme(String locationUri) {
        if (locationUri == null) {
            return null;
        }
        int separator = locationUri.indexOf(':');
        return separator > 0 ? locationUri.substring(0, separator).toLowerCase(Locale.ROOT) : null;
    }

    static Path toLocalPath(String locationUri) {
        String value = locationUri.substring("file:".length());
        if (value.startsWith("//")) {
            value = value.substring(2);
            if (value.startsWith("/") && value.length() > 3 && value.charAt(2) == ':') {
                value = value.substring(1);
            }
        }
        return Path.of(value);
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
}
