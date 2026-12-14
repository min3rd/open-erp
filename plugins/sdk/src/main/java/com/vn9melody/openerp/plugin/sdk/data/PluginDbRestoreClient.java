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
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Properties;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.jboss.logging.Logger;

/**
 * Plugin-side restore/drill data-plane client (DES-ARCH-S21-001 0.12 §6.4,
 * DES-DB-S21-001 0.12 §11.3 + M-06/M-08/M-09/S-24 + D-19 TOC filter,
 * DES-API-S21-001 1.4 §11, AC-S21-06/14, TASK-629).
 *
 * <p>Uses the short-lived {@code prs_*} credential issued by Core, executes
 * fail-closed preflight (missing DB SQLSTATE {@code 3D000} ->
 * {@code PLUGIN_DB_RESTORE_DRILL_UNAVAILABLE}, pre-provisioned schema,
 * {@code <schema>_owner} ownership, {@code SET} membership, no {@code CREATE}
 * on database, empty drill schema), downloads and verifies SHA-256 checksums,
 * applies the D-19 TOC filter ({@code -L toc.filtered.list}, removing
 * {@code api_*_v} and top-level {@code SCHEMA}), runs {@code pg_restore}
 * with M-06 strategy flags, and notifies Core {@code complete} so Core
 * reprovisions contract views, re-grants ACLs and drops {@code prs_*}.</p>
 */
@ApplicationScoped
public class PluginDbRestoreClient {

    private static final Logger LOG = Logger.getLogger(PluginDbRestoreClient.class);
    private static final Pattern PLUGIN_KEY = Pattern.compile("[a-z0-9_-]{1,100}");
    private static final Pattern IDENTIFIER = Pattern.compile("[A-Za-z_][A-Za-z0-9_]{0,62}");
    private static final Pattern HOST = Pattern.compile("[A-Za-z0-9._-]{1,255}");
    private static final Set<String> SSL_MODES =
            Set.of("disable", "allow", "prefer", "require", "verify-ca", "verify-full");
    private static final String INTERNAL_DB_PATH = "/api/v1/internal/plugin-db/";

    private final PluginDataSettings settings;
    private final TenantContext tenantContext;
    private final PluginDbPgToolRunner toolRunner;
    private final PluginDbBackupArtifactStore artifactStore;
    private final PluginDbHealthReporter healthReporter;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    /** Result of executing the data-plane preflight, checksum verification, TOC filter and pg_restore. */
    public record RestoreExecutionResult(
            PluginDbRestoreResultRequest resultRequest,
            PluginDbPgToolRunner.FilteredToc filteredToc,
            String verifiedArtifactSha256,
            int restoredTableCount) {}

    /** End-to-end restore result combining Core descriptor, data-plane execution and Core verification. */
    public record RestoreRunResult(
            PluginDbRestoreRunDescriptor descriptor,
            RestoreExecutionResult execution,
            PluginDbRestoreVerification verification) {}

    @Inject
    public PluginDbRestoreClient(PluginDataSettings settings,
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

    public PluginDbRestoreClient(PluginDataSettings settings,
                                 PluginDbPgToolRunner toolRunner,
                                 PluginDbBackupArtifactStore artifactStore) {
        this(settings, null, toolRunner, artifactStore, null,
                new ObjectMapper().findAndRegisterModules()
                        .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS));
    }

    public PluginDbRestoreClient(PluginDataSettings settings,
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
     * Calls Core {@code POST /api/v1/internal/plugin-db/{pluginKey}/restore-runs}.
     * Retries on Core's two-phase DBA settings gate
     * ({@code 503 PLUGIN_DB_RESTORE_ROLE_UNAVAILABLE}) up to
     * {@link PluginDataSettings#roleReadyMaxAttempts()} times.
     */
    public PluginDbRestoreRunDescriptor startRestoreRun(String pluginKey, UUID backupId,
                                                        PluginDbRestoreMode mode, String reason,
                                                        String explicitServiceToken) {
        String key = requirePluginKey(pluginKey);
        Objects.requireNonNull(backupId, "backupId");
        Objects.requireNonNull(mode, "mode");
        int maxAttempts = Math.max(1, settings.roleReadyMaxAttempts());
        long backoffMs = Math.max(10L, settings.roleReadyBackoffMs());
        ApiException lastRolePending = null;

        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            try {
                String body = writeJson(new PluginDbRestoreRunRequest(
                        backupId, mode, (reason == null || reason.isBlank()) ? "MANUAL" : reason.trim()));
                HttpRequest request = requestBuilder(uri(INTERNAL_DB_PATH + key + "/restore-runs"),
                        explicitServiceToken)
                        .POST(HttpRequest.BodyPublishers.ofString(body))
                        .build();
                HttpResponse<String> response = send(request, key);
                JsonNode root = parseBody(response, key);
                requireSuccess(root, response.statusCode(), key);
                return parseData(root, PluginDbRestoreRunDescriptor.class, key, "restore run descriptor");
            } catch (ApiException e) {
                if (e.getStatusCode() == 503
                        && PluginDbErrorCode.PLUGIN_DB_RESTORE_ROLE_UNAVAILABLE.equals(e.getCode())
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
     * Fail-closed target preflight (M-06):
     * <ul>
     *   <li>Database missing (SQLSTATE {@code 3D000}) -> {@code 503 PLUGIN_DB_RESTORE_DRILL_UNAVAILABLE}.</li>
     *   <li>Target schema missing or drill schema non-empty -> {@code 503 PLUGIN_DB_RESTORE_SCHEMA_NOT_READY}.</li>
     *   <li>Target schema owner != {@code <schema>_owner} -> {@code 409 PLUGIN_DB_RESTORE_OWNER_NOT_MIGRATED}.</li>
     *   <li>{@code prs_*} missing {@code SET} membership on {@code <schema>_owner} -> {@code 503 PLUGIN_DB_RESTORE_ROLE_UNAVAILABLE}.</li>
     *   <li>{@code prs_*} holding {@code CREATE} on target database -> {@code 503 PLUGIN_DB_RESTORE_SCHEMA_NOT_READY}.</li>
     * </ul>
     */
    public void preflightTarget(PluginDbRestoreRunDescriptor descriptor) {
        Objects.requireNonNull(descriptor, "descriptor");
        validateDescriptor(descriptor);
        String targetSchema = descriptor.targetSchema();
        String expectedOwner = targetSchema + "_owner";
        PluginDbRestoreStrategy strategy = effectiveStrategy(descriptor);

        try (Connection connection = openRestoreConnection(descriptor.connection())) {
            // 1. Verify schema exists and is owned by <schema>_owner.
            String actualOwner = queryString(connection,
                    "SELECT pg_get_userbyid(nspowner) FROM pg_namespace WHERE nspname = ?",
                    targetSchema);
            if (actualOwner == null) {
                throw new ApiException(503, PluginDbErrorCode.PLUGIN_DB_RESTORE_SCHEMA_NOT_READY,
                        "Pre-provisioned target schema does not exist",
                        Map.of(PluginDataJson.TARGET_SCHEMA, targetSchema));
            }
            if (!expectedOwner.equals(actualOwner)) {
                throw new ApiException(409, PluginDbErrorCode.PLUGIN_DB_RESTORE_OWNER_NOT_MIGRATED,
                        "Target schema is not owned by the expected schema owner role",
                        Map.of(PluginDataJson.TARGET_SCHEMA, targetSchema));
            }

            // 2. Verify prs_* holds SET membership on <schema>_owner.
            boolean canSetOwner = queryBoolean(connection,
                    "SELECT pg_has_role(current_user, ?, 'SET')", expectedOwner);
            if (!canSetOwner) {
                throw new ApiException(503, PluginDbErrorCode.PLUGIN_DB_RESTORE_ROLE_UNAVAILABLE,
                        "Restore role lacks SET membership on schema owner",
                        Map.of(PluginDataJson.SCHEMA, targetSchema));
            }

            // 3. Verify prs_* cannot CREATE schemas/databases on target DB (M-06).
            boolean hasDbCreate = queryBoolean(connection,
                    "SELECT has_database_privilege(current_user, current_database(), 'CREATE')");
            if (hasDbCreate) {
                throw new ApiException(503, PluginDbErrorCode.PLUGIN_DB_RESTORE_SCHEMA_NOT_READY,
                        "Restore role must not hold CREATE privilege on target database",
                        Map.of(PluginDataJson.TARGET_DATABASE, descriptor.connection().database()));
            }

            // 4. For DRILL_EMPTY_SCHEMA, verify target schema is empty.
            if (strategy == PluginDbRestoreStrategy.DRILL_EMPTY_SCHEMA) {
                long existingObjects = queryLong(connection,
                        "SELECT count(*) FROM pg_class c JOIN pg_namespace n ON n.oid = c.relnamespace "
                                + "WHERE n.nspname = ? AND c.relkind IN ('r','p','v','m','S','f')",
                        targetSchema);
                if (existingObjects > 0L) {
                    throw new ApiException(503, PluginDbErrorCode.PLUGIN_DB_RESTORE_SCHEMA_NOT_READY,
                            "Drill target schema must be empty before restore",
                            Map.of(PluginDataJson.TARGET_SCHEMA, targetSchema));
                }
            }
        } catch (SQLException e) {
            if ("3D000".equals(e.getSQLState())) {
                throw new ApiException(503, PluginDbErrorCode.PLUGIN_DB_RESTORE_DRILL_UNAVAILABLE,
                        "Restore target database does not exist",
                        Map.of(PluginDataJson.TARGET_DATABASE, descriptor.connection().database()));
            }
            if ("28P01".equals(e.getSQLState()) || "28000".equals(e.getSQLState())
                    || "42501".equals(e.getSQLState())) {
                throw new ApiException(503, PluginDbErrorCode.PLUGIN_DB_RESTORE_ROLE_UNAVAILABLE,
                        "Restore role cannot authenticate or connect to target database",
                        Map.of(PluginDataJson.SCHEMA, targetSchema));
            }
            throw new ApiException(503, PluginDbErrorCode.PLUGIN_DB_CONNECTION_UNAVAILABLE,
                    "Cannot connect to restore target database during preflight",
                    Map.of(PluginDataJson.TARGET_DATABASE, descriptor.connection().database()));
        }
    }

    /**
     * Executes the data-plane restore:
     * preflight -> download + SHA-256 verification -> D-19 TOC filter ->
     * {@code pg_restore} (M-06 flags) -> post-restore table count & fingerprint.
     */
    public RestoreExecutionResult executeRestore(PluginDbRestoreRunDescriptor descriptor,
                                                 String expectedArtifactSha256) {
        Objects.requireNonNull(descriptor, "descriptor");
        toolRunner.requirePgRestoreVersion();
        preflightTarget(descriptor);

        Path tempDir = createEphemeralDir("openerp-restore-");
        try {
            Path dumpFile = tempDir.resolve(PluginDbBackupArtifactStore.ARTIFACT_FILE);
            PluginDbBackupArtifactStore.DownloadedObject downloaded = artifactStore.downloadFile(
                    descriptor.locationUri(), PluginDbBackupArtifactStore.ARTIFACT_FILE, dumpFile);

            // Verify SHA-256 against caller expectation AND manifest.json (if present) before touching DB.
            if (expectedArtifactSha256 != null && !expectedArtifactSha256.isBlank()
                    && !expectedArtifactSha256.equalsIgnoreCase(downloaded.sha256())) {
                throw new ApiException(422, PluginDbErrorCode.PLUGIN_DB_RESTORE_CHECKSUM_MISMATCH,
                        "Downloaded backup artifact SHA-256 does not match expected checksum",
                        Map.of(PluginDataJson.BACKUP_ID, String.valueOf(descriptor.backupId())));
            }
            Optional<byte[]> manifestBytes = artifactStore.downloadOptionalBytes(
                    descriptor.locationUri(), PluginDbBackupArtifactStore.MANIFEST_FILE);
            if (manifestBytes.isPresent()) {
                PluginDbBackupManifest manifest = parseManifest(manifestBytes.get(), descriptor.backupId());
                if (manifest.artifactSha256() != null && !manifest.artifactSha256().isBlank()
                        && !manifest.artifactSha256().equalsIgnoreCase(downloaded.sha256())) {
                    throw new ApiException(422, PluginDbErrorCode.PLUGIN_DB_RESTORE_CHECKSUM_MISMATCH,
                            "Downloaded backup artifact SHA-256 does not match manifest checksum",
                            Map.of(PluginDataJson.BACKUP_ID, String.valueOf(descriptor.backupId())));
                }
            }

            // D-19 TOC filter + M-06 pre-provisioned schema guard: strip api_*_v and top-level SCHEMA.
            var rawToc = toolRunner.listToc(dumpFile);
            PluginDbPgToolRunner.FilteredToc filteredToc = PluginDbPgToolRunner.filterToc(
                    rawToc, descriptor.targetSchema(), true);
            Path tocFile = tempDir.resolve(PluginDbBackupArtifactStore.FILTERED_TOC_FILE);
            Files.writeString(tocFile, filteredToc.asText(), StandardCharsets.UTF_8);

            PluginDbRestoreStrategy strategy = effectiveStrategy(descriptor);
            toolRunner.runPgRestore(descriptor.connection(), descriptor.targetSchema(), strategy,
                    dumpFile, tocFile);

            PostRestoreStats stats = countTablesAndMaybeFingerprint(descriptor);
            int tableCount = stats.tableCount();
            String fingerprintAfter = stats.fingerprint();
            Instant restoredAt = Instant.now().truncatedTo(ChronoUnit.SECONDS);

            PluginDbRestoreResultRequest resultRequest = new PluginDbRestoreResultRequest(
                    PluginDbRestoreStatus.SUCCEEDED,
                    restoredAt,
                    fingerprintAfter,
                    tableCount,
                    null);

            LOG.infof("Plugin DB restore succeeded plugin=%s restore_run_id=%s mode=%s tables=%d excluded_views=%d",
                    descriptor.pluginKey(), descriptor.restoreRunId(), descriptor.mode(),
                    tableCount, filteredToc.excludedContractViews().size());
            return new RestoreExecutionResult(resultRequest, filteredToc, downloaded.sha256(), tableCount);
        } catch (ApiException e) {
            throw e;
        } catch (IOException e) {
            throw new ApiException(500, PluginDbErrorCode.PLUGIN_DB_RESTORE_EXECUTION_FAILED,
                    "Failed to stage restore artifact or TOC file",
                    Map.of(PluginDataJson.RESTORE_RUN_ID, String.valueOf(descriptor.restoreRunId())));
        } finally {
            deleteQuietly(tempDir);
        }
    }

    /** Calls Core {@code POST /api/v1/internal/plugin-db/{pluginKey}/restore-runs/{restoreRunId}/complete}. */
    public PluginDbRestoreVerification completeRestoreRun(String pluginKey, UUID restoreRunId,
                                                          PluginDbRestoreResultRequest requestBody,
                                                          String explicitServiceToken) {
        String key = requirePluginKey(pluginKey);
        Objects.requireNonNull(restoreRunId, "restoreRunId");
        Objects.requireNonNull(requestBody, "requestBody");
        String body = writeJson(requestBody);
        HttpRequest request = requestBuilder(
                uri(INTERNAL_DB_PATH + key + "/restore-runs/" + restoreRunId + "/complete"),
                explicitServiceToken)
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();
        HttpResponse<String> response = send(request, key);
        JsonNode root = parseBody(response, key);
        requireSuccess(root, response.statusCode(), key);
        return parseData(root, PluginDbRestoreVerification.class, key, "restore verification");
    }

    /**
     * Full orchestration: start -> preflight + checksum + TOC filter + pg_restore -> complete.
     * On data-plane error, reports {@code FAILED} with normalized {@code error_code} to Core
     * so Core drops {@code prs_*} and skips contract view reprovision on partial schemas.
     */
    public RestoreRunResult runRestore(String pluginKey, UUID backupId, PluginDbRestoreMode mode,
                                       String reason, String expectedArtifactSha256,
                                       String explicitServiceToken) {
        PluginDbRestoreRunDescriptor descriptor = startRestoreRun(
                pluginKey, backupId, mode, reason, explicitServiceToken);
        RestoreExecutionResult execution;
        try {
            execution = executeRestore(descriptor, expectedArtifactSha256);
        } catch (RuntimeException e) {
            String code = e instanceof ApiException api ? api.getCode()
                    : PluginDbErrorCode.PLUGIN_DB_RESTORE_EXECUTION_FAILED;
            try {
                completeRestoreRun(pluginKey, descriptor.restoreRunId(),
                        new PluginDbRestoreResultRequest(
                                PluginDbRestoreStatus.FAILED,
                                Instant.now().truncatedTo(ChronoUnit.SECONDS),
                                null, 0, code),
                        explicitServiceToken);
            } catch (RuntimeException ignored) {
                LOG.warnf("Failed to report restore failure plugin=%s restore_run_id=%s code=%s",
                        pluginKey, descriptor.restoreRunId(), code);
            }
            if (healthReporter != null && mode == PluginDbRestoreMode.DRILL
                    && descriptor.tenantId() != null) {
                healthReporter.recordRestoreDrillOutcome(descriptor.tenantId(), descriptor.pluginKey(),
                        Instant.now(), PluginDbRestoreTestStatus.FAIL, null);
            }
            throw e;
        }
        PluginDbRestoreVerification verification = completeRestoreRun(
                pluginKey, descriptor.restoreRunId(), execution.resultRequest(), explicitServiceToken);
        if (healthReporter != null && mode == PluginDbRestoreMode.DRILL
                && descriptor.tenantId() != null) {
            PluginDbRestoreTestStatus drillStatus = verification.status() == PluginDbRestoreStatus.VERIFIED
                    ? PluginDbRestoreTestStatus.PASS : PluginDbRestoreTestStatus.FAIL;
            healthReporter.recordRestoreDrillOutcome(descriptor.tenantId(), descriptor.pluginKey(),
                    execution.resultRequest().restoredAt(), drillStatus,
                    execution.resultRequest().schemaFingerprintAfter());
        }
        return new RestoreRunResult(descriptor, execution, verification);
    }

    private record PostRestoreStats(int tableCount, String fingerprint) {}

    private PostRestoreStats countTablesAndMaybeFingerprint(PluginDbRestoreRunDescriptor descriptor) {
        int tables = 0;
        String fingerprint = descriptor.schemaFingerprintBefore();
        try (Connection connection = openRestoreConnection(descriptor.connection())) {
            tables = (int) queryLong(connection,
                    "SELECT count(*) FROM pg_class c JOIN pg_namespace n ON n.oid = c.relnamespace "
                            + "WHERE n.nspname = ? AND c.relkind IN ('r','p')",
                    descriptor.targetSchema());
            String computed = queryFingerprintOrNull(connection, descriptor.targetSchema());
            if (computed != null && !computed.isBlank()) {
                fingerprint = computed;
            }
        } catch (SQLException e) {
            LOG.debugf("Post-restore stat probe skipped target_schema=%s sqlstate=%s",
                    descriptor.targetSchema(), e.getSQLState());
        }
        return new PostRestoreStats(tables, fingerprint);
    }

    private String queryFingerprintOrNull(Connection connection, String schema) {
        try (PreparedStatement stmt = connection.prepareStatement(
                "SELECT core_meta.op_schema_fingerprint(?)")) {
            stmt.setString(1, schema);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() ? rs.getString(1) : null;
            }
        } catch (SQLException ignored) {
            return null;
        }
    }

    private PluginDbBackupManifest parseManifest(byte[] bytes, UUID backupId) {
        try {
            return objectMapper.readValue(bytes, PluginDbBackupManifest.class);
        } catch (IOException e) {
            throw new ApiException(422, PluginDbErrorCode.PLUGIN_DB_RESTORE_VERIFY_FAILED,
                    "Backup manifest JSON is malformed",
                    Map.of(PluginDataJson.BACKUP_ID, String.valueOf(backupId)));
        }
    }

    private void validateDescriptor(PluginDbRestoreRunDescriptor descriptor) {
        if (descriptor.connection() == null || descriptor.targetSchema() == null
                || !IDENTIFIER.matcher(descriptor.targetSchema()).matches()) {
            throw new ApiException(502, PluginDbErrorCode.PLUGIN_DB_INVALID_RESPONSE,
                    "Restore descriptor is missing valid connection or target_schema", Map.of());
        }
        if (!descriptor.targetPreprovisioned()) {
            throw new ApiException(503, PluginDbErrorCode.PLUGIN_DB_RESTORE_SCHEMA_NOT_READY,
                    "Restore target database/schema must be pre-provisioned (M-06)",
                    Map.of(PluginDataJson.TARGET_SCHEMA, descriptor.targetSchema()));
        }
        if (descriptor.locationUri() == null || descriptor.locationUri().isBlank()) {
            throw new ApiException(502, PluginDbErrorCode.PLUGIN_DB_INVALID_RESPONSE,
                    "Restore descriptor is missing artifact location_uri", Map.of());
        }
        if (descriptor.deadlineAt() != null && !descriptor.deadlineAt().isAfter(Instant.now())) {
            throw new ApiException(409, PluginDbErrorCode.PLUGIN_DB_BACKUP_DEADLINE_EXCEEDED,
                    "Restore run deadline has passed",
                    Map.of(PluginDataJson.DEADLINE_AT, descriptor.deadlineAt().toString()));
        }
    }

    private static PluginDbRestoreStrategy effectiveStrategy(PluginDbRestoreRunDescriptor descriptor) {
        if (descriptor.restoreStrategy() != null) {
            return descriptor.restoreStrategy();
        }
        return descriptor.mode() == PluginDbRestoreMode.DRILL
                ? PluginDbRestoreStrategy.DRILL_EMPTY_SCHEMA
                : PluginDbRestoreStrategy.RESTORE_IN_PLACE;
    }

    private Connection openRestoreConnection(PluginDbEndpoint endpoint) throws SQLException {
        if (endpoint == null || !HOST.matcher(endpoint.host()).matches()
                || !IDENTIFIER.matcher(endpoint.database()).matches()) {
            throw new ApiException(503, PluginDbErrorCode.PLUGIN_DB_CONNECTION_UNAVAILABLE,
                    "Restore connection endpoint is invalid", Map.of());
        }
        StringBuilder url = new StringBuilder("jdbc:postgresql://")
                .append(endpoint.host()).append(':').append(endpoint.port())
                .append('/').append(endpoint.database());
        String sslmode = endpoint.sslmode();
        if (sslmode != null && !sslmode.isBlank()) {
            String normalized = sslmode.trim().toLowerCase(Locale.ROOT);
            if (!SSL_MODES.contains(normalized)) {
                throw new ApiException(503, PluginDbErrorCode.PLUGIN_DB_CONNECTION_UNAVAILABLE,
                        "Restore endpoint sslmode is invalid", Map.of());
            }
            url.append("?sslmode=").append(normalized);
        }
        Properties props = new Properties();
        props.setProperty("user", endpoint.username());
        if (endpoint.password() != null && endpoint.password().value() != null) {
            props.setProperty("password", endpoint.password().value());
        }
        props.setProperty("connectTimeout", "5");
        return DriverManager.getConnection(url.toString(), props);
    }

    private static String queryString(Connection connection, String sql, String param) throws SQLException {
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setString(1, param);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() ? rs.getString(1) : null;
            }
        }
    }

    private static boolean queryBoolean(Connection connection, String sql, String... params)
            throws SQLException {
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                stmt.setString(i + 1, params[i]);
            }
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() && rs.getBoolean(1);
            }
        }
    }

    private static long queryLong(Connection connection, String sql, String param) throws SQLException {
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setString(1, param);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() ? rs.getLong(1) : 0L;
            }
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
                    "Plugin DB restore control request was interrupted",
                    Map.of(PluginDataJson.PLUGIN_KEY, pluginKey));
        } catch (IOException e) {
            LOG.warnf("Plugin DB restore control request failed plugin=%s", pluginKey);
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
                    "Plugin DB control plane returned an invalid restore response",
                    Map.of(PluginDataJson.PLUGIN_KEY, pluginKey));
        }
    }

    private void requireSuccess(JsonNode root, int status, String pluginKey) {
        if (root.path(PluginDataJson.SUCCESS).asBoolean(false)) {
            return;
        }
        String code = root.path(PluginDataJson.CODE).asText(PluginDbErrorCode.PLUGIN_DB_RESTORE_REQUEST_INVALID);
        String message = root.path(PluginDataJson.MESSAGE).asText("Plugin DB restore request failed");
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
            throw new ApiException(400, PluginDbErrorCode.PLUGIN_DB_RESTORE_REQUEST_INVALID,
                    "Plugin key is invalid", Map.of(PluginDataJson.PLUGIN_KEY, String.valueOf(pluginKey)));
        }
        return pluginKey;
    }

    private String writeJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (IOException e) {
            throw new ApiException(500, PluginDbErrorCode.PLUGIN_DB_RESTORE_REQUEST_INVALID,
                    "Cannot encode plugin DB restore request", Map.of());
        }
    }

    private static Path createEphemeralDir(String prefix) {
        try {
            return Files.createTempDirectory(prefix);
        } catch (IOException e) {
            throw new ApiException(500, PluginDbErrorCode.PLUGIN_DB_RESTORE_EXECUTION_FAILED,
                    "Cannot allocate ephemeral restore directory", Map.of());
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
