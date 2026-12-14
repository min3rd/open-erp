package com.vn9melody.openerp.plugin.sdk.data;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import com.vn9melody.openerp.plugin.sdk.runtime.TenantContext;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.context.ContextNotActiveException;
import jakarta.enterprise.inject.Instance;
import jakarta.inject.Inject;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.jboss.logging.Logger;

/**
 * Plugin-side backup data-plane client (DES-ARCH-S21-001 0.12 §6.4,
 * DES-DB-S21-001 0.12 §11.1–§11.2 + D-19 TOC filter, DES-API-S21-001 1.4 §10,
 * AC-S21-06/14, TASK-629).
 *
 * <p>Uses the short-lived {@code pbk_*} credential issued by Core to run
 * {@code pg_dump --format=custom --schema=<schema> --no-owner --no-privileges},
 * inspects and filters the archive TOC (D-19: strips every {@code api_*_v}
 * contract view entry), computes SHA-256 digests, builds {@code manifest.json},
 * uploads to MinIO/S3 or {@code FILESYSTEM}, and notifies Core {@code complete}
 * for real M-07 storage verification. Secrets/passwords are never logged and
 * ephemeral temp directories are always deleted in {@code finally}.</p>
 */
@ApplicationScoped
public class PluginDbBackupClient {

    private static final Logger LOG = Logger.getLogger(PluginDbBackupClient.class);
    private static final Pattern PLUGIN_KEY = Pattern.compile("[a-z0-9_-]{1,100}");
    private static final String INTERNAL_DB_PATH = "/api/v1/internal/plugin-db/";

    private final PluginDataSettings settings;
    private final TenantContext tenantContext;
    private final PluginDbPgToolRunner toolRunner;
    private final PluginDbBackupArtifactStore artifactStore;
    private final PluginDbHealthReporter healthReporter;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    /** Result of executing the data-plane dump, D-19 TOC filter, manifest and upload. */
    public record BackupExecutionResult(
            PluginDbBackupProofRequest proof,
            PluginDbBackupManifest manifest,
            PluginDbPgToolRunner.FilteredToc filteredToc,
            PluginDbBackupArtifactStore.StoredObject artifactObject,
            PluginDbBackupArtifactStore.StoredObject manifestObject) {}

    /** End-to-end backup result combining Core descriptor, data-plane execution and verification. */
    public record BackupRunResult(
            PluginDbBackupRunDescriptor descriptor,
            BackupExecutionResult execution,
            PluginDbBackupCompletion completion) {}

    @Inject
    public PluginDbBackupClient(PluginDataSettings settings,
                                TenantContext tenantContext,
                                Instance<PluginDbHealthReporter> healthReporter) {
        this(
                settings,
                tenantContext,
                new PluginDbPgToolRunner(settings),
                new PluginDbBackupArtifactStore(settings),
                healthReporter != null && !healthReporter.isUnsatisfied() ? healthReporter.get() : null,
                new ObjectMapper().findAndRegisterModules()
                        .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS));
    }

    public PluginDbBackupClient(PluginDataSettings settings,
                                PluginDbPgToolRunner toolRunner,
                                PluginDbBackupArtifactStore artifactStore) {
        this(settings, null, toolRunner, artifactStore, null,
                new ObjectMapper().findAndRegisterModules()
                        .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS));
    }

    public PluginDbBackupClient(PluginDataSettings settings,
                                TenantContext tenantContext,
                                PluginDbPgToolRunner toolRunner,
                                PluginDbBackupArtifactStore artifactStore,
                                PluginDbHealthReporter healthReporter,
                                ObjectMapper objectMapper) {
        this.settings = Objects.requireNonNull(settings, "settings");
        this.tenantContext = tenantContext;
        this.toolRunner = Objects.requireNonNull(toolRunner, "toolRunner");
        this.artifactStore = Objects.requireNonNull(artifactStore, "artifactStore");
        this.healthReporter = healthReporter;
        this.objectMapper = Objects.requireNonNull(objectMapper, "objectMapper");
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofMillis(Math.max(500, settings.requestTimeoutMs())))
                .build();
    }

    /**
     * Calls Core {@code POST /api/v1/internal/plugin-db/{pluginKey}/backup-runs}.
     * When Core enforces the two-phase DBA gate ({@code 503 PLUGIN_DB_BACKUP_ROLE_UNAVAILABLE}),
     * retries up to {@link PluginDataSettings#roleReadyMaxAttempts()} times.
     */
    public PluginDbBackupRunDescriptor startBackupRun(String pluginKey, String reason,
                                                      String explicitServiceToken) {
        String key = requirePluginKey(pluginKey);
        int maxAttempts = Math.max(1, settings.roleReadyMaxAttempts());
        long backoffMs = Math.max(10L, settings.roleReadyBackoffMs());
        ApiException lastRolePending = null;

        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            try {
                String body = writeJson(new PluginDbBackupRunRequest(
                        settings.contractVersion(),
                        (reason == null || reason.isBlank()) ? "SCHEDULED" : reason.trim()));
                HttpRequest request = requestBuilder(uri(INTERNAL_DB_PATH + key + "/backup-runs"),
                        explicitServiceToken)
                        .POST(HttpRequest.BodyPublishers.ofString(body))
                        .build();
                HttpResponse<String> response = send(request, key);
                JsonNode root = parseBody(response, key);
                requireSuccess(root, response.statusCode(), key);
                return parseData(root, PluginDbBackupRunDescriptor.class, key, "backup run descriptor");
            } catch (ApiException e) {
                if (e.getStatusCode() == 503
                        && PluginDbErrorCode.PLUGIN_DB_BACKUP_ROLE_UNAVAILABLE.equals(e.getCode())
                        && attempt < maxAttempts) {
                    lastRolePending = e;
                    sleepQuietly(backoffMs);
                    continue;
                }
                throw e;
            }
        }
        throw lastRolePending;
    }

    /**
     * Executes the plugin data-plane backup using the {@code pbk_*} descriptor:
     * runs {@code pg_dump}, applies the D-19 TOC filter, builds {@code manifest.json},
     * computes SHA-256 checksums, and uploads to MinIO/S3 or {@code FILESYSTEM}.
     */
    public BackupExecutionResult executeBackup(PluginDbBackupRunDescriptor descriptor) {
        return executeBackup(descriptor, true);
    }

    /**
     * Executes the data-plane backup; {@code excludeContractViewsAtDump=false}
     * allows integration tests to prove that D-19 TOC filtering strips
     * {@code api_*_v} entries even when {@code pg_dump} includes them.
     */
    public BackupExecutionResult executeBackup(PluginDbBackupRunDescriptor descriptor,
                                               boolean excludeContractViewsAtDump) {
        Objects.requireNonNull(descriptor, "descriptor");
        validateDescriptor(descriptor);

        PluginDbPgToolRunner.ToolVersion dumpVersion = toolRunner.requirePgDumpVersion();
        toolRunner.requirePgRestoreVersion();

        Path tempDir = createEphemeralDir("openerp-backup-");
        try {
            Path dumpFile = tempDir.resolve(PluginDbBackupArtifactStore.ARTIFACT_FILE);
            PluginDbBackupCompression compression = descriptor.compression() == null
                    ? PluginDbBackupCompression.ZSTD : descriptor.compression();

            toolRunner.runPgDump(descriptor.connection(), descriptor.schema(), compression,
                    excludeContractViewsAtDump, dumpFile);

            // D-19 TOC inspection & filter: strip any api_*_v contract view entries.
            var rawToc = toolRunner.listToc(dumpFile);
            PluginDbPgToolRunner.FilteredToc filteredToc =
                    PluginDbPgToolRunner.filterToc(rawToc, descriptor.schema(), false);
            byte[] filteredTocBytes = filteredToc.asText().getBytes(StandardCharsets.UTF_8);

            long artifactSize = Files.size(dumpFile);
            String artifactSha256 = PluginDbBackupArtifactStore.sha256File(dumpFile);
            Instant takenAt = Instant.now().truncatedTo(ChronoUnit.SECONDS);

            PluginDbBackupManifest manifest = new PluginDbBackupManifest(
                    settings.contractVersion(),
                    descriptor.backupId(),
                    descriptor.tenantId(),
                    descriptor.pluginKey(),
                    descriptor.schema(),
                    descriptor.format() == null ? PluginDbBackupFormat.PG_DUMP_CUSTOM : descriptor.format(),
                    compression,
                    descriptor.encryption() == null ? PluginDbBackupEncryption.AGE_X25519 : descriptor.encryption(),
                    descriptor.keyId(),
                    takenAt,
                    descriptor.schemaFingerprint(),
                    artifactSha256,
                    artifactSize,
                    filteredToc.tableCount(),
                    "pg_dump",
                    dumpVersion.rawVersion(),
                    dumpVersion.rawVersion(),
                    true,
                    filteredToc.excludedContractViews());

            byte[] manifestBytes = objectMapper.writerWithDefaultPrettyPrinter().writeValueAsBytes(manifest);
            String manifestSha256 = PluginDbBackupArtifactStore.sha256Hex(manifestBytes);

            String locationUri = descriptor.storage().locationUri();
            PluginDbBackupArtifactStore.StoredObject artifactObject = artifactStore.uploadFile(
                    locationUri, PluginDbBackupArtifactStore.ARTIFACT_FILE, dumpFile);
            PluginDbBackupArtifactStore.StoredObject manifestObject = artifactStore.uploadBytes(
                    locationUri, PluginDbBackupArtifactStore.MANIFEST_FILE, manifestBytes);
            artifactStore.uploadBytes(
                    locationUri, PluginDbBackupArtifactStore.FILTERED_TOC_FILE, filteredTocBytes);

            PluginDbBackupProofRequest proof = new PluginDbBackupProofRequest(
                    artifactSha256,
                    manifestSha256,
                    artifactSize,
                    takenAt,
                    descriptor.schemaFingerprint(),
                    filteredToc.tableCount(),
                    "pg_dump",
                    dumpVersion.rawVersion(),
                    dumpVersion.rawVersion());

            LOG.infof("Plugin DB backup artifact uploaded plugin=%s backup_id=%s size_bytes=%d tables=%d excluded_views=%d",
                    descriptor.pluginKey(), descriptor.backupId(), artifactSize,
                    filteredToc.tableCount(), filteredToc.excludedContractViews().size());
            return new BackupExecutionResult(proof, manifest, filteredToc, artifactObject, manifestObject);
        } catch (ApiException e) {
            throw e;
        } catch (IOException e) {
            throw new ApiException(500, PluginDbErrorCode.PLUGIN_DB_BACKUP_DUMP_FAILED,
                    "Failed to prepare backup artifact or manifest",
                    Map.of(PluginDataJson.BACKUP_ID, String.valueOf(descriptor.backupId())));
        } finally {
            deleteQuietly(tempDir);
        }
    }

    /** Calls Core {@code POST /api/v1/internal/plugin-db/{pluginKey}/backup-runs/{backupRunId}/complete}. */
    public PluginDbBackupCompletion completeBackupRun(String pluginKey, UUID backupRunId,
                                                      PluginDbBackupProofRequest proof,
                                                      String explicitServiceToken) {
        String key = requirePluginKey(pluginKey);
        Objects.requireNonNull(backupRunId, "backupRunId");
        Objects.requireNonNull(proof, "proof");
        String body = writeJson(proof);
        HttpRequest request = requestBuilder(
                uri(INTERNAL_DB_PATH + key + "/backup-runs/" + backupRunId + "/complete"),
                explicitServiceToken)
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();
        HttpResponse<String> response = send(request, key);
        JsonNode root = parseBody(response, key);
        requireSuccess(root, response.statusCode(), key);
        return parseData(root, PluginDbBackupCompletion.class, key, "backup completion");
    }

    /** Calls Core {@code POST /api/v1/internal/plugin-db/{pluginKey}/backup-runs/{backupRunId}/fail}. */
    public PluginDbBackupFailure failBackupRun(String pluginKey, UUID backupRunId,
                                               String errorCode, boolean retryable,
                                               String explicitServiceToken) {
        String key = requirePluginKey(pluginKey);
        Objects.requireNonNull(backupRunId, "backupRunId");
        String normalizedCode = (errorCode == null || errorCode.isBlank())
                ? PluginDbErrorCode.PLUGIN_DB_BACKUP_DUMP_FAILED : errorCode.trim();
        String body = writeJson(new PluginDbBackupFailRequest(normalizedCode, retryable));
        HttpRequest request = requestBuilder(
                uri(INTERNAL_DB_PATH + key + "/backup-runs/" + backupRunId + "/fail"),
                explicitServiceToken)
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();
        HttpResponse<String> response = send(request, key);
        JsonNode root = parseBody(response, key);
        requireSuccess(root, response.statusCode(), key);
        return parseData(root, PluginDbBackupFailure.class, key, "backup failure");
    }

    /** Full orchestration: start -> pg_dump + TOC filter + upload -> complete/verify (or fail). */
    public BackupRunResult runBackup(String pluginKey, String reason, String explicitServiceToken) {
        PluginDbBackupRunDescriptor descriptor = startBackupRun(pluginKey, reason, explicitServiceToken);
        BackupExecutionResult execution;
        try {
            execution = executeBackup(descriptor);
        } catch (RuntimeException e) {
            String code = e instanceof ApiException api ? api.getCode()
                    : PluginDbErrorCode.PLUGIN_DB_BACKUP_DUMP_FAILED;
            boolean retryable = e instanceof ApiException api && api.getStatusCode() >= 500;
            try {
                failBackupRun(pluginKey, descriptor.backupRunId(), code, retryable, explicitServiceToken);
            } catch (RuntimeException ignored) {
                LOG.warnf("Failed to report backup run failure plugin=%s backup_run_id=%s code=%s",
                        pluginKey, descriptor.backupRunId(), code);
            }
            if (healthReporter != null && descriptor.tenantId() != null) {
                healthReporter.recordBackupOutcome(descriptor.tenantId(), descriptor.pluginKey(),
                        descriptor.backupId(), Instant.now(), PluginDbBackupStatus.FAILED,
                        descriptor.schemaFingerprint());
            }
            throw e;
        }
        PluginDbBackupCompletion completion = completeBackupRun(
                pluginKey, descriptor.backupRunId(), execution.proof(), explicitServiceToken);
        if (healthReporter != null && descriptor.tenantId() != null) {
            healthReporter.recordBackupOutcome(descriptor.tenantId(), descriptor.pluginKey(),
                    descriptor.backupId(), execution.proof().takenAt(), completion.status(),
                    descriptor.schemaFingerprint());
        }
        return new BackupRunResult(descriptor, execution, completion);
    }

    private void validateDescriptor(PluginDbBackupRunDescriptor descriptor) {
        if (descriptor.connection() == null || descriptor.storage() == null
                || descriptor.storage().locationUri() == null
                || descriptor.storage().locationUri().isBlank()) {
            throw new ApiException(502, PluginDbErrorCode.PLUGIN_DB_INVALID_RESPONSE,
                    "Backup descriptor is missing connection or storage location", Map.of());
        }
        if (descriptor.deadlineAt() != null && !descriptor.deadlineAt().isAfter(Instant.now())) {
            throw new ApiException(409, PluginDbErrorCode.PLUGIN_DB_BACKUP_DEADLINE_EXCEEDED,
                    "Backup run deadline has already passed",
                    Map.of(PluginDataJson.DEADLINE_AT, descriptor.deadlineAt().toString()));
        }
    }

    private HttpRequest.Builder requestBuilder(URI uri, String explicitServiceToken) {
        String token = resolveToken(explicitServiceToken);
        if (token == null || token.isBlank()) {
            throw new ApiException(401, PluginDbErrorCode.PLUGIN_DB_SERVICE_TOKEN_REQUIRED,
                    "Plugin DB service token is required", Map.of());
        }
        return HttpRequest.newBuilder(uri)
                .timeout(Duration.ofMillis(Math.max(500, settings.requestTimeoutMs())))
                .header("Authorization", "Bearer " + token)
                .header("X-Plugin-Service-Token", token)
                .header("Content-Type", "application/json")
                .header("Accept", "application/json")
                .header("X-Plugin-DB-Contract", settings.contractVersion());
    }

    private HttpResponse<String> send(HttpRequest request, String pluginKey) {
        try {
            return httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ApiException(503, PluginDbErrorCode.PLUGIN_DB_CONNECTION_UNAVAILABLE,
                    "Plugin DB backup control request was interrupted",
                    Map.of(PluginDataJson.PLUGIN_KEY, pluginKey));
        } catch (IOException e) {
            LOG.warnf("Plugin DB backup control request failed plugin=%s", pluginKey);
            throw new ApiException(503, PluginDbErrorCode.PLUGIN_DB_CONNECTION_UNAVAILABLE,
                    "Plugin DB control plane is unavailable",
                    Map.of(PluginDataJson.PLUGIN_KEY, pluginKey));
        }
    }

    private JsonNode parseBody(HttpResponse<String> response, String pluginKey) {
        try {
            return objectMapper.readTree(response.body());
        } catch (IOException e) {
            int status = response.statusCode();
            String code = status >= 500
                    ? PluginDbErrorCode.PLUGIN_DB_CONNECTION_UNAVAILABLE
                    : PluginDbErrorCode.PLUGIN_DB_INVALID_RESPONSE;
            throw new ApiException(status >= 400 ? status : 502, code,
                    "Plugin DB control plane returned an invalid backup response",
                    Map.of(PluginDataJson.PLUGIN_KEY, pluginKey));
        }
    }

    private void requireSuccess(JsonNode root, int status, String pluginKey) {
        if (root.path(PluginDataJson.SUCCESS).asBoolean(false)) {
            return;
        }
        String code = root.path(PluginDataJson.CODE).asText(PluginDbErrorCode.PLUGIN_DB_BACKUP_REQUEST_INVALID);
        String message = root.path(PluginDataJson.MESSAGE).asText("Plugin DB backup request failed");
        Map<String, Object> params = Map.of(PluginDataJson.PLUGIN_KEY, pluginKey);
        JsonNode remoteParams = root.get(PluginDataJson.PARAMS);
        if (remoteParams != null && remoteParams.isObject()) {
            params = objectMapper.convertValue(remoteParams, new TypeReference<Map<String, Object>>() {});
        }
        int httpStatus = status >= 400 && status <= 599 ? status : 502;
        throw new ApiException(httpStatus, code, message, params);
    }

    private <T> T parseData(JsonNode root, Class<T> type, String pluginKey, String label) {
        JsonNode data = root.get(PluginDataJson.DATA);
        if (data == null || data.isNull()) {
            throw new ApiException(502, PluginDbErrorCode.PLUGIN_DB_INVALID_RESPONSE,
                    "Missing " + label, Map.of(PluginDataJson.PLUGIN_KEY, pluginKey));
        }
        try {
            return objectMapper.treeToValue(data, type);
        } catch (IOException e) {
            throw new ApiException(502, PluginDbErrorCode.PLUGIN_DB_INVALID_RESPONSE,
                    "Invalid " + label, Map.of(PluginDataJson.PLUGIN_KEY, pluginKey));
        }
    }

    private String resolveToken(String explicitServiceToken) {
        if (explicitServiceToken != null && !explicitServiceToken.isBlank()) {
            return explicitServiceToken.trim();
        }
        if (tenantContext != null) {
            try {
                String token = tenantContext.serviceToken();
                if (token != null && !token.isBlank()) {
                    return token;
                }
            } catch (ContextNotActiveException ignored) {
                // fall back to settings
            }
        }
        return settings.serviceToken();
    }

    private URI uri(String path) {
        String base = settings.controlUrl();
        if (base == null || base.isBlank()) {
            throw new ApiException(503, PluginDbErrorCode.PLUGIN_DB_CONNECTION_UNAVAILABLE,
                    "Plugin DB control URL is not configured", Map.of());
        }
        base = base.trim();
        while (base.endsWith("/")) {
            base = base.substring(0, base.length() - 1);
        }
        URI uri = URI.create(base + path);
        String scheme = uri.getScheme();
        if (!"http".equalsIgnoreCase(scheme) && !"https".equalsIgnoreCase(scheme)) {
            throw new ApiException(503, PluginDbErrorCode.PLUGIN_DB_CONNECTION_UNAVAILABLE,
                    "Plugin DB control URL is invalid", Map.of());
        }
        return uri;
    }

    private String requirePluginKey(String pluginKey) {
        if (pluginKey == null || !PLUGIN_KEY.matcher(pluginKey).matches()) {
            throw new ApiException(400, PluginDbErrorCode.PLUGIN_DB_BACKUP_REQUEST_INVALID,
                    "Plugin key is invalid", Map.of(PluginDataJson.PLUGIN_KEY, String.valueOf(pluginKey)));
        }
        return pluginKey;
    }

    private String writeJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (IOException e) {
            throw new ApiException(500, PluginDbErrorCode.PLUGIN_DB_BACKUP_REQUEST_INVALID,
                    "Cannot encode plugin DB backup request", Map.of());
        }
    }

    private static Path createEphemeralDir(String prefix) {
        try {
            return Files.createTempDirectory(prefix);
        } catch (IOException e) {
            throw new ApiException(500, PluginDbErrorCode.PLUGIN_DB_BACKUP_DUMP_FAILED,
                    "Cannot allocate ephemeral backup directory", Map.of());
        }
    }

    private static void deleteQuietly(Path dir) {
        if (dir == null || !Files.exists(dir)) {
            return;
        }
        try (Stream<Path> walk = Files.walk(dir)) {
            walk.sorted(Comparator.reverseOrder()).forEach(path -> {
                try {
                    Files.deleteIfExists(path);
                } catch (IOException ignored) {
                    // best effort
                }
            });
        } catch (IOException ignored) {
            // best effort
        }
    }

    private static void sleepQuietly(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
