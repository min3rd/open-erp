package com.vn9melody.openerp.plugin.sdk.data;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import com.vn9melody.openerp.plugin.sdk.runtime.TenantContext;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.context.ContextNotActiveException;
import jakarta.inject.Inject;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;
import org.jboss.logging.Logger;

/**
 * Plugin-side DB health push client (DES-ARCH-S21-001 0.12 §9.1,
 * DES-API-S21-001 1.4 §12.1, AC-S21-11, TASK-629).
 *
 * <p>Probes the plugin's own direct DB pool ({@code SELECT 1}, latency ms,
 * active/idle/max pool counts, schema) and pushes the normalized
 * {@link PluginDbHealthReportRequest} to Core
 * {@code PUT /api/v1/internal/plugin-db/{pluginKey}/health} using the
 * {@code PLUGIN_SERVICE} JWT. Tenant identity is never placed in the body,
 * secrets/PII are never emitted, and scheduled reporting is non-blocking with
 * an explicit HTTP timeout.</p>
 */
@ApplicationScoped
public class PluginDbHealthReporter {

    private static final Logger LOG = Logger.getLogger(PluginDbHealthReporter.class);
    private static final Pattern PLUGIN_KEY = Pattern.compile("[a-z0-9_-]{1,100}");
    private static final String INTERNAL_DB_PATH = "/api/v1/internal/plugin-db/";

    private final PluginDataSettings settings;
    private final PluginDbConnectionManager connectionManager;
    private final TenantContext tenantContext;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;
    private final ConcurrentHashMap<ScopeKey, OperationalMetadata> operationalState = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<ScopeKey, PluginDbHealthSummary> lastSummaries = new ConcurrentHashMap<>();
    private volatile ScheduledExecutorService scheduler;

    private record ScopeKey(UUID tenantId, String pluginKey) {}

    private static final class OperationalMetadata {
        private volatile UUID lastBackupId;
        private volatile Instant lastBackupAt;
        private volatile PluginDbBackupStatus lastBackupStatus;
        private volatile Instant lastRestoreDrillAt;
        private volatile PluginDbRestoreTestStatus restoreDrillStatus;
        private volatile String schemaFingerprint;
    }

    /** Result of one health probe and push attempt. */
    public record ReportOutcome(
            PluginDbHealthReportRequest request,
            PluginDbHealthRecorded recorded,
            PluginDbHealthSummary summary,
            long latencyMs,
            int poolIdle,
            String schema) {}

    @Inject
    public PluginDbHealthReporter(PluginDataSettings settings,
                                  PluginDbConnectionManager connectionManager,
                                  TenantContext tenantContext) {
        this(settings, connectionManager, tenantContext, new ObjectMapper().findAndRegisterModules());
    }

    public PluginDbHealthReporter(PluginDataSettings settings,
                                  PluginDbConnectionManager connectionManager) {
        this(settings, connectionManager, null, new ObjectMapper().findAndRegisterModules());
    }

    public PluginDbHealthReporter(PluginDataSettings settings,
                                  PluginDbConnectionManager connectionManager,
                                  TenantContext tenantContext,
                                  ObjectMapper objectMapper) {
        this.settings = Objects.requireNonNull(settings, "settings");
        this.connectionManager = Objects.requireNonNull(connectionManager, "connectionManager");
        this.tenantContext = tenantContext;
        this.objectMapper = Objects.requireNonNull(objectMapper, "objectMapper");
        int timeoutMs = Math.max(250, settings.healthReportTimeoutMs());
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofMillis(timeoutMs))
                .build();
    }

    @PostConstruct
    void init() {
        if (settings.healthReportEnabled()) {
            startScheduler();
        }
    }

    /** Starts the periodic background health reporter (default every 60s). */
    public synchronized void startScheduler() {
        if (scheduler != null && !scheduler.isShutdown()) {
            return;
        }
        int intervalSeconds = Math.max(1, settings.healthReportIntervalSeconds());
        scheduler = Executors.newSingleThreadScheduledExecutor(runnable -> {
            Thread thread = new Thread(runnable, "openerp-plugin-db-health-reporter");
            thread.setDaemon(true);
            return thread;
        });
        scheduler.scheduleAtFixedRate(
                this::reportActivePoolsSafely,
                intervalSeconds,
                intervalSeconds,
                TimeUnit.SECONDS);
        LOG.infof("Plugin DB health reporter started plugin=%s interval_s=%d",
                settings.pluginKey(), intervalSeconds);
    }

    /** Stops the periodic background health reporter if running. */
    @PreDestroy
    public synchronized void stopScheduler() {
        if (scheduler != null) {
            scheduler.shutdownNow();
            scheduler = null;
        }
    }

    public boolean isSchedulerRunning() {
        ScheduledExecutorService current = scheduler;
        return current != null && !current.isShutdown();
    }

    /** Records the latest backup outcome so subsequent health pushes include it. */
    public void recordBackupOutcome(UUID tenantId, String pluginKey, UUID backupId,
                                    Instant takenAt, PluginDbBackupStatus status,
                                    String schemaFingerprint) {
        if (tenantId == null || pluginKey == null || pluginKey.isBlank()) {
            return;
        }
        OperationalMetadata meta = operationalState.computeIfAbsent(
                new ScopeKey(tenantId, pluginKey), ignored -> new OperationalMetadata());
        meta.lastBackupId = backupId;
        meta.lastBackupAt = takenAt;
        meta.lastBackupStatus = status;
        if (schemaFingerprint != null && !schemaFingerprint.isBlank()) {
            meta.schemaFingerprint = schemaFingerprint;
        }
    }

    /** Records the latest restore drill outcome so subsequent health pushes include it. */
    public void recordRestoreDrillOutcome(UUID tenantId, String pluginKey, Instant drillAt,
                                          PluginDbRestoreTestStatus status,
                                          String schemaFingerprint) {
        if (tenantId == null || pluginKey == null || pluginKey.isBlank()) {
            return;
        }
        OperationalMetadata meta = operationalState.computeIfAbsent(
                new ScopeKey(tenantId, pluginKey), ignored -> new OperationalMetadata());
        meta.lastRestoreDrillAt = drillAt;
        meta.restoreDrillStatus = status;
        if (schemaFingerprint != null && !schemaFingerprint.isBlank()) {
            meta.schemaFingerprint = schemaFingerprint;
        }
    }

    /** Returns the last recorded health summary for a {@code (tenant, plugin)}, or UNKNOWN. */
    public PluginDbHealthSummary lastSummary(UUID tenantId, String pluginKey) {
        if (tenantId == null || pluginKey == null) {
            return PluginDbHealthSummary.unknown(settings.staleAfterSeconds());
        }
        PluginDbHealthSummary summary = lastSummaries.get(new ScopeKey(tenantId, pluginKey));
        return summary == null ? PluginDbHealthSummary.unknown(settings.staleAfterSeconds()) : summary;
    }

    /**
     * Probes the plugin DB pool for {@code (tenantId, pluginKey)} and builds the
     * health payload without sending an HTTP request.
     */
    public ReportOutcome probeOnly(UUID tenantId, String pluginKey) {
        Objects.requireNonNull(tenantId, "tenantId");
        String key = requirePluginKey(pluginKey);
        PluginDbConnectionManager.HealthProbeResult probe = connectionManager.probeHealth(tenantId, key);
        PluginDbHealth health = probe.health();
        OperationalMetadata meta = operationalState.get(new ScopeKey(tenantId, key));
        BigDecimal backupAgeHours = computeBackupAgeHours(meta == null ? null : meta.lastBackupAt, health.checkedAt());

        PluginDbHealthReportRequest request = new PluginDbHealthReportRequest(
                health.status(),
                settings.mode(),
                health.dbReachable(),
                health.poolActive(),
                health.poolMax(),
                health.lastQueryAt(),
                health.lastErrorCode(),
                meta == null ? null : meta.lastBackupId,
                meta == null ? null : meta.lastBackupAt,
                meta == null ? null : meta.lastBackupStatus,
                backupAgeHours,
                meta == null ? null : meta.lastRestoreDrillAt,
                meta == null ? null : meta.restoreDrillStatus,
                meta == null ? null : meta.schemaFingerprint,
                health.checkedAt());
        PluginDbHealthSummary summary = health.summary(settings.staleAfterSeconds());
        return new ReportOutcome(request, null, summary, probe.latencyMs(), probe.poolIdle(), probe.schema());
    }

    /** Probes the plugin DB and pushes the report synchronously to Core. */
    public ReportOutcome reportOnce(UUID tenantId, String pluginKey) {
        return reportOnce(tenantId, pluginKey, null);
    }

    /** Probes the plugin DB and pushes the report using an explicit or contextual service JWT. */
    public ReportOutcome reportOnce(UUID tenantId, String pluginKey, String explicitServiceToken) {
        ReportOutcome probed = probeOnly(tenantId, pluginKey);
        PluginDbHealthRecorded recorded = push(pluginKey, probed.request(), explicitServiceToken);
        PluginDbHealthSummary summary = recorded.toSummary();
        lastSummaries.put(new ScopeKey(tenantId, pluginKey), summary);
        return new ReportOutcome(probed.request(), recorded, summary,
                probed.latencyMs(), probed.poolIdle(), probed.schema());
    }

    /** Non-blocking asynchronous health probe and push. */
    public CompletableFuture<ReportOutcome> reportAsync(UUID tenantId, String pluginKey,
                                                        String explicitServiceToken) {
        return CompletableFuture.supplyAsync(() -> reportOnce(tenantId, pluginKey, explicitServiceToken));
    }

    /** Pushes a pre-built health report to Core {@code PUT /api/v1/internal/plugin-db/{pluginKey}/health}. */
    public PluginDbHealthRecorded push(String pluginKey, PluginDbHealthReportRequest request,
                                       String explicitServiceToken) {
        String key = requirePluginKey(pluginKey);
        Objects.requireNonNull(request, "request");
        String token = resolveToken(explicitServiceToken);
        if (token == null || token.isBlank()) {
            throw new ApiException(401, PluginDbErrorCode.PLUGIN_DB_SERVICE_TOKEN_REQUIRED,
                    "Plugin DB service token is required for health push", Map.of());
        }
        String body = writeJson(request);
        HttpRequest httpRequest = HttpRequest.newBuilder(healthUri(key))
                .timeout(Duration.ofMillis(Math.max(250, settings.healthReportTimeoutMs())))
                .header("Authorization", "Bearer " + token)
                .header("X-Plugin-Service-Token", token)
                .header("Content-Type", "application/json")
                .header("Accept", "application/json")
                .header("X-Plugin-DB-Contract", settings.contractVersion())
                .PUT(HttpRequest.BodyPublishers.ofString(body))
                .build();
        HttpResponse<String> response = send(httpRequest, key);
        JsonNode root = parseBody(response, key);
        requireSuccess(root, response.statusCode(), key);
        JsonNode data = root.get(PluginDataJson.DATA);
        if (data == null || data.isNull()) {
            throw new ApiException(502, PluginDbErrorCode.PLUGIN_DB_INVALID_RESPONSE,
                    "Health push acknowledgement is missing", Map.of(PluginDataJson.PLUGIN_KEY, key));
        }
        try {
            return objectMapper.treeToValue(data, PluginDbHealthRecorded.class);
        } catch (IOException e) {
            throw new ApiException(502, PluginDbErrorCode.PLUGIN_DB_INVALID_RESPONSE,
                    "Health push acknowledgement is invalid", Map.of(PluginDataJson.PLUGIN_KEY, key));
        }
    }

    private void reportActivePoolsSafely() {
        String key = settings.pluginKey();
        if (key == null || key.isBlank()) {
            return;
        }
        Set<UUID> tenants = connectionManager.activeTenants(key);
        if (tenants.isEmpty() && settings.tenantId() != null) {
            tenants = Set.of(settings.tenantId());
        }
        for (UUID tenantId : tenants) {
            try {
                reportOnce(tenantId, key, null);
            } catch (RuntimeException e) {
                String code = e instanceof ApiException api ? api.getCode()
                        : PluginDbErrorCode.PLUGIN_DB_CONNECTION_UNAVAILABLE;
                LOG.warnf("Scheduled plugin DB health push failed tenant=%s plugin=%s code=%s",
                        tenantId, key, code);
            }
        }
    }

    private static BigDecimal computeBackupAgeHours(Instant lastBackupAt, Instant now) {
        if (lastBackupAt == null || now == null) {
            return null;
        }
        long seconds = Math.max(0L, Duration.between(lastBackupAt, now).getSeconds());
        return BigDecimal.valueOf(seconds)
                .divide(BigDecimal.valueOf(3600L), 2, RoundingMode.HALF_UP);
    }

    private HttpResponse<String> send(HttpRequest request, String pluginKey) {
        try {
            return httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ApiException(503, PluginDbErrorCode.PLUGIN_DB_CONNECTION_UNAVAILABLE,
                    "Plugin DB health push was interrupted", Map.of(PluginDataJson.PLUGIN_KEY, pluginKey));
        } catch (IOException e) {
            LOG.warnf("Plugin DB health push failed plugin=%s", pluginKey);
            throw new ApiException(503, PluginDbErrorCode.PLUGIN_DB_CONNECTION_UNAVAILABLE,
                    "Plugin DB control plane is unavailable for health push",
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
                    "Plugin DB control plane returned an invalid health response",
                    Map.of(PluginDataJson.PLUGIN_KEY, pluginKey));
        }
    }

    private void requireSuccess(JsonNode root, int status, String pluginKey) {
        if (root.path(PluginDataJson.SUCCESS).asBoolean(false)) {
            return;
        }
        String code = root.path(PluginDataJson.CODE).asText(PluginDbErrorCode.PLUGIN_DB_HEALTH_REQUEST_INVALID);
        String message = root.path(PluginDataJson.MESSAGE).asText("Plugin DB health push failed");
        Map<String, Object> params = Map.of(PluginDataJson.PLUGIN_KEY, pluginKey);
        JsonNode remoteParams = root.get(PluginDataJson.PARAMS);
        if (remoteParams != null && remoteParams.isObject()) {
            params = objectMapper.convertValue(remoteParams, new TypeReference<Map<String, Object>>() {});
        }
        int httpStatus = status >= 400 && status <= 599 ? status : 502;
        throw new ApiException(httpStatus, code, message, params);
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
                // Background threads fall back to settings.serviceToken().
            }
        }
        return settings.serviceToken();
    }

    private URI healthUri(String pluginKey) {
        String base = settings.controlUrl();
        if (base == null || base.isBlank()) {
            throw new ApiException(503, PluginDbErrorCode.PLUGIN_DB_CONNECTION_UNAVAILABLE,
                    "Plugin DB control URL is not configured", Map.of());
        }
        base = base.trim();
        while (base.endsWith("/")) {
            base = base.substring(0, base.length() - 1);
        }
        URI uri = URI.create(base + INTERNAL_DB_PATH + pluginKey + "/health");
        String scheme = uri.getScheme();
        if (!"http".equalsIgnoreCase(scheme) && !"https".equalsIgnoreCase(scheme)) {
            throw new ApiException(503, PluginDbErrorCode.PLUGIN_DB_CONNECTION_UNAVAILABLE,
                    "Plugin DB control URL is invalid", Map.of());
        }
        return uri;
    }

    private String requirePluginKey(String pluginKey) {
        if (pluginKey == null || !PLUGIN_KEY.matcher(pluginKey).matches()) {
            throw new ApiException(400, PluginDbErrorCode.PLUGIN_DB_HEALTH_REQUEST_INVALID,
                    "Plugin key is invalid", Map.of(PluginDataJson.PLUGIN_KEY, String.valueOf(pluginKey)));
        }
        return pluginKey;
    }

    private String writeJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (IOException e) {
            throw new ApiException(500, PluginDbErrorCode.PLUGIN_DB_HEALTH_REQUEST_INVALID,
                    "Cannot encode plugin DB health report", Map.of());
        }
    }
}
