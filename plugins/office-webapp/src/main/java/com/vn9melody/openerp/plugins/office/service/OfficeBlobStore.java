package com.vn9melody.openerp.plugins.office.service;

import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import com.vn9melody.openerp.plugins.office.api.OfficeErrorCode;
import com.vn9melody.openerp.plugins.office.api.OfficeResponseKey;
import jakarta.enterprise.context.ApplicationScoped;
import org.eclipse.microprofile.config.inject.ConfigProperty;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HexFormat;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Tenant-scoped blob storage for office binaries. Uses local disk by default and
 * MinIO (S3 path-style + SigV4) when {@code office.document.minio-endpoint} is set.
 */
@ApplicationScoped
public class OfficeBlobStore {

    private static final DateTimeFormatter AMZ_DATE = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'");
    private static final DateTimeFormatter DATE_STAMP = DateTimeFormatter.ofPattern("yyyyMMdd");
    private static final int MAX_SAFE_FILENAME_LEN = 140;
    private static final SecureRandom RANDOM = new SecureRandom();

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .followRedirects(HttpClient.Redirect.NEVER)
            .build();

    @ConfigProperty(name = "office.document.storage-dir")
    Optional<String> storageDir;

    @ConfigProperty(name = "office.document.minio-endpoint")
    Optional<String> minioEndpoint;

    @ConfigProperty(name = "office.document.minio-access-key")
    Optional<String> minioAccessKey;

    @ConfigProperty(name = "office.document.minio-secret-key")
    Optional<String> minioSecretKey;

    @ConfigProperty(name = "office.document.minio-bucket", defaultValue = "tenant-files")
    String minioBucket;

    @ConfigProperty(name = "office.document.minio-region", defaultValue = "us-east-1")
    String minioRegion;

    public record StoredBinary(String storageKey, long sizeBytes, String checksumSha256) {}

    public StoredBinary put(UUID tenantId, UUID documentId, int version, String fileName, byte[] data) {
        String key = uniqueKeyFor(tenantId, documentId, version, fileName);
        String checksum = sha256Hex(data);
        try {
            if (minioEnabled()) {
                s3Request("PUT", key, data);
            } else {
                Path target = localPath(key);
                Files.createDirectories(target.getParent());
                Files.write(target, data);
            }
        } catch (IOException e) {
            throw new ApiException(500, OfficeErrorCode.OFFICE_BLOB_WRITE_FAILED,
                    "Cannot store office binary", Map.of(OfficeResponseKey.DOCUMENT_ID.key(), documentId.toString()));
        }
        return new StoredBinary(key, data.length, checksum);
    }

    public byte[] get(String storageKey) {
        return get(storageKey, null);
    }

    public byte[] get(String storageKey, UUID tenantId) {
        validateStorageKey(storageKey, tenantId);
        try {
            if (minioEnabled()) {
                return s3Request("GET", storageKey, new byte[0]);
            }
            Path source = localPath(storageKey);
            if (!Files.isRegularFile(source)) {
                throw new ApiException(404, OfficeErrorCode.OFFICE_BLOB_NOT_FOUND, "Office binary not found");
            }
            return Files.readAllBytes(source);
        } catch (IOException e) {
            throw new ApiException(500, OfficeErrorCode.OFFICE_BLOB_READ_FAILED, "Cannot read office binary");
        }
    }

    public void delete(String storageKey) {
        if (storageKey == null || storageKey.isBlank()) return;
        try {
            validateStorageKey(storageKey, null);
            if (minioEnabled()) {
                s3Request("DELETE", storageKey, new byte[0]);
            } else {
                Files.deleteIfExists(localPath(storageKey));
            }
        } catch (RuntimeException | IOException ignored) {
            // Best-effort cleanup of orphan blobs after a failed DB transaction
        }
    }

    public String keyFor(UUID tenantId, UUID documentId, int version, String fileName) {
        String safeName = sanitizeFileName(fileName);
        return tenantId + "/office/" + documentId + "/v" + version + "_" + safeName;
    }

    public String uniqueKeyFor(UUID tenantId, UUID documentId, int version, String fileName) {
        byte[] nonce = new byte[4];
        RANDOM.nextBytes(nonce);
        String safeName = sanitizeFileName(fileName);
        return tenantId + "/office/" + documentId + "/v" + version + "_" + HexFormat.of().formatHex(nonce) + "_" + safeName;
    }

    private static String sanitizeFileName(String fileName) {
        String safeName = fileName == null || fileName.isBlank() ? "document.bin" : fileName;
        safeName = safeName.replaceAll("[^A-Za-z0-9._-]", "_");
        while (safeName.contains("..")) {
            safeName = safeName.replace("..", "_");
        }
        if (safeName.isBlank() || ".".equals(safeName) || "_".equals(safeName)) {
            safeName = "document.bin";
        }
        if (safeName.length() > MAX_SAFE_FILENAME_LEN) {
            int dot = safeName.lastIndexOf('.');
            if (dot > 0 && safeName.length() - dot <= 16) {
                String ext = safeName.substring(dot);
                safeName = safeName.substring(0, MAX_SAFE_FILENAME_LEN - ext.length()) + ext;
            } else {
                safeName = safeName.substring(0, MAX_SAFE_FILENAME_LEN);
            }
        }
        return safeName;
    }

    private static void validateStorageKey(String storageKey, UUID tenantId) {
        if (storageKey == null || storageKey.isBlank() || storageKey.contains("\\") || storageKey.contains("\0")) {
            throw new ApiException(400, OfficeErrorCode.OFFICE_BLOB_UNSAFE_PATH, "Unsafe storage key");
        }
        String[] segments = storageKey.split("/");
        for (String segment : segments) {
            if (segment.isEmpty() || ".".equals(segment) || "..".equals(segment)) {
                throw new ApiException(400, OfficeErrorCode.OFFICE_BLOB_UNSAFE_PATH, "Unsafe storage key");
            }
        }
        if (tenantId != null && !storageKey.startsWith(tenantId + "/office/")) {
            throw new ApiException(400, OfficeErrorCode.OFFICE_BLOB_UNSAFE_PATH, "Unsafe storage key");
        }
    }

    private static String value(Optional<String> option) {
        return option == null ? "" : option.orElse("");
    }

    private boolean minioEnabled() {
        return value(minioEndpoint).isBlank() == false;
    }

    private Path localPath(String key) {
        String configuredStorageDir = value(storageDir);
        String base = configuredStorageDir.isBlank()
                ? Path.of(System.getProperty("java.io.tmpdir"), "open-erp-office").toString()
                : configuredStorageDir;
        Path root = Path.of(base).toAbsolutePath().normalize();
        Path target = root.resolve(key).normalize();
        if (!target.startsWith(root)) {
            throw new ApiException(400, OfficeErrorCode.OFFICE_BLOB_UNSAFE_PATH, "Unsafe storage key");
        }
        return target;
    }

    private byte[] s3Request(String method, String key, byte[] body) throws IOException {
        String accessKey = value(minioAccessKey);
        String secretKey = value(minioSecretKey);
        String endpointValue = value(minioEndpoint);
        if (accessKey.isBlank() || secretKey.isBlank()) {
            throw new ApiException(500, OfficeErrorCode.OFFICE_BLOB_STORAGE_FAILED,
                    "Object storage credentials are not configured");
        }
        URI endpoint = URI.create(endpointValue);
        String host = endpoint.getPort() > 0 ? endpoint.getHost() + ":" + endpoint.getPort() : endpoint.getHost();
        String path = "/" + minioBucket + "/" + encodePath(key);
        ZonedDateTime now = ZonedDateTime.now(ZoneOffset.UTC);
        String amzDate = now.format(AMZ_DATE);
        String dateStamp = now.format(DATE_STAMP);
        String payloadHash = sha256Hex(body);

        String canonicalHeaders = "host:" + host + "\n"
                + "x-amz-content-sha256:" + payloadHash + "\n"
                + "x-amz-date:" + amzDate + "\n";
        String signedHeaders = "host;x-amz-content-sha256;x-amz-date";
        String canonicalRequest = method + "\n" + path + "\n\n" + canonicalHeaders + "\n"
                + signedHeaders + "\n" + payloadHash;
        String scope = dateStamp + "/" + minioRegion + "/s3/aws4_request";
        String stringToSign = "AWS4-HMAC-SHA256\n" + amzDate + "\n" + scope + "\n"
                + sha256Hex(canonicalRequest.getBytes(StandardCharsets.UTF_8));
        byte[] signingKey = signingKey(dateStamp);
        String signature = HexFormat.of().formatHex(hmac(signingKey, stringToSign));
        String authorization = "AWS4-HMAC-SHA256 Credential=" + accessKey + "/" + scope
                + ", SignedHeaders=" + signedHeaders + ", Signature=" + signature;

        URI uri = URI.create(endpoint.getScheme() + "://" + host + path);
        HttpRequest.Builder builder = HttpRequest.newBuilder(uri)
                .timeout(Duration.ofSeconds(30))
                .header("x-amz-content-sha256", payloadHash)
                .header("x-amz-date", amzDate)
                .header("Authorization", authorization);
        if ("PUT".equals(method)) {
            builder.PUT(HttpRequest.BodyPublishers.ofByteArray(body));
        } else if ("DELETE".equals(method)) {
            builder.DELETE();
        } else {
            builder.GET();
        }
        HttpResponse<byte[]> response;
        try {
            response = httpClient.send(builder.build(), HttpResponse.BodyHandlers.ofByteArray());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Object storage request interrupted", e);
        }
        if ("GET".equals(method) && response.statusCode() == 404) {
            throw new ApiException(404, OfficeErrorCode.OFFICE_BLOB_NOT_FOUND, "Office binary not found");
        }
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new ApiException(500, OfficeErrorCode.OFFICE_BLOB_STORAGE_FAILED,
                    "Object storage returned " + response.statusCode());
        }
        return response.body();
    }

    private byte[] signingKey(String dateStamp) {
        byte[] date = hmac(("AWS4" + value(minioSecretKey)).getBytes(StandardCharsets.UTF_8), dateStamp);
        byte[] region = hmac(date, minioRegion);
        byte[] service = hmac(region, "s3");
        return hmac(service, "aws4_request");
    }

    private static byte[] hmac(byte[] key, String value) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(key, "HmacSHA256"));
            return mac.doFinal(value.getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) {
            throw new IllegalStateException("HMAC failure", e);
        }
    }

    private static String sha256Hex(byte[] bytes) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (Exception e) {
            throw new IllegalStateException("SHA-256 failure", e);
        }
    }

    private static String encodePath(String key) {
        String[] segments = key.split("/");
        StringBuilder encoded = new StringBuilder();
        for (String segment : segments) {
            if (encoded.length() > 0) encoded.append('/');
            encoded.append(URLEncoder.encode(segment, StandardCharsets.UTF_8).replace("+", "%20"));
        }
        return encoded.toString();
    }
}
