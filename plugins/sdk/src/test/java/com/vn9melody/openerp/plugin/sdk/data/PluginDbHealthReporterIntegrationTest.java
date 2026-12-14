package com.vn9melody.openerp.plugin.sdk.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Integration tests for {@link PluginDbHealthReporter} running against real
 * PostgreSQL 16 ({@link SdkTestDatabase}) and a local HTTP Core health
 * endpoint (AC-S21-11, TASK-629).
 */
class PluginDbHealthReporterIntegrationTest {

    private static final ObjectMapper MAPPER = new ObjectMapper().findAndRegisterModules();

    private static SdkTestDatabase db;
    private static HttpServer server;
    private static String baseUrl;
    private static final CopyOnWriteArrayList<CapturedRequest> captured = new CopyOnWriteArrayList<>();
    private static final AtomicReference<CountDownLatch> requestLatch = new AtomicReference<>();

    private PluginDbConnectionManager manager;
    private PluginDbHealthReporter reporter;

    private record CapturedRequest(String method, String path, String authHeader,
                                   String serviceTokenHeader, String rawBody, JsonNode json) {}

    @BeforeAll
    static void startInfra() throws IOException {
        db = SdkTestDatabase.create();
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/api/v1/internal/plugin-db/", exchange -> {
            String rawBody = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            JsonNode json = MAPPER.readTree(rawBody);
            captured.add(new CapturedRequest(
                    exchange.getRequestMethod(),
                    exchange.getRequestURI().getPath(),
                    exchange.getRequestHeaders().getFirst("Authorization"),
                    exchange.getRequestHeaders().getFirst("X-Plugin-Service-Token"),
                    rawBody,
                    json));
            Instant now = Instant.now();
            String status = json.path("status").asText("UNKNOWN");
            Map<String, Object> response = Map.of(
                    "success", true,
                    "code", "PLUGIN_DB_HEALTH_RECORDED",
                    "message", "Health recorded.",
                    "params", Map.of(),
                    "data", Map.of(
                            "tenant_id", db.tenantA.toString(),
                            "plugin_key", db.pluginKey,
                            "status", status,
                            "reported_at", now.toString(),
                            "stale_after", now.plusSeconds(180).toString()));
            byte[] payload = MAPPER.writeValueAsBytes(response);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, payload.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(payload);
            }
            CountDownLatch latch = requestLatch.get();
            if (latch != null) {
                latch.countDown();
            }
        });
        server.start();
        baseUrl = "http://127.0.0.1:" + server.getAddress().getPort();
    }

    @AfterAll
    static void stopInfra() {
        if (server != null) {
            server.stop(0);
        }
        if (db != null) {
            db.close();
        }
    }

    @BeforeEach
    void setUp() {
        captured.clear();
        requestLatch.set(null);
        db.resetBindings();
        db.resetPrimaryItems();

        PluginDataSettings settings = PluginDataSettings.defaults()
                .mode(PluginDataAccessMode.DIRECT)
                .directEnabled(true)
                .pluginKey(db.pluginKey)
                .controlUrl(baseUrl)
                .serviceToken("svc-jwt-test-token")
                .healthReportEnabled(false)
                .healthReportIntervalSeconds(1)
                .healthReportTimeoutMs(2000);

        PluginDbCredentialProvider provider = new PluginDbCredentialProvider() {
            @Override
            public PluginDbConnectionDescriptor issue(UUID tenantId, String pluginKey,
                                                      PluginDbCredentialPurpose purpose) {
                return db.descriptorA(new PluginDbLimits(4, 1000, 2000), false);
            }

            @Override
            public void revoke(UUID tenantId, String pluginKey, UUID credentialId, String reason) {
                // no-op
            }
        };
        manager = new PluginDbConnectionManager(settings, provider);
        reporter = new PluginDbHealthReporter(settings, manager);
    }

    @AfterEach
    void tearDown() {
        if (reporter != null) {
            reporter.stopScheduler();
        }
        if (manager != null) {
            manager.close();
        }
    }

    @Test
    void reportOnce_probesRealPostgresAndPushesUpWithMetricsAndBackupStatus() throws Exception {
        // Warm real direct pool via a real PostgreSQL query.
        try (var conn = manager.openReadConnection(db.tenantA, db.pluginKey);
             var stmt = conn.createStatement();
             var rs = stmt.executeQuery("SELECT count(*) FROM items")) {
            assertTrue(rs.next());
            assertEquals(1L, rs.getLong(1));
        }
        manager.recordQuery(db.tenantA, db.pluginKey, null);

        UUID backupId = UUID.randomUUID();
        Instant backupAt = Instant.now().minusSeconds(1800);
        Instant drillAt = Instant.now().minusSeconds(300);
        reporter.recordBackupOutcome(db.tenantA, db.pluginKey, backupId, backupAt,
                PluginDbBackupStatus.VERIFIED, "a".repeat(64));
        reporter.recordRestoreDrillOutcome(db.tenantA, db.pluginKey, drillAt,
                PluginDbRestoreTestStatus.PASS, "a".repeat(64));

        PluginDbHealthReporter.ReportOutcome outcome = reporter.reportOnce(db.tenantA, db.pluginKey);

        assertEquals(PluginDbHealthStatus.UP, outcome.request().status());
        assertEquals(Boolean.TRUE, outcome.request().dbReachable());
        assertTrue(outcome.request().poolMax() > 0);
        assertTrue(outcome.latencyMs() >= 0L);
        assertEquals(db.schemaA, outcome.schema());
        assertEquals(PluginDbHealthStatus.UP, outcome.recorded().status());
        assertFalse(outcome.summary().stale());
        assertEquals(PluginDbHealthStatus.UP, reporter.lastSummary(db.tenantA, db.pluginKey).status());

        assertEquals(1, captured.size());
        CapturedRequest req = captured.get(0);
        assertEquals("PUT", req.method());
        assertEquals("/api/v1/internal/plugin-db/" + db.pluginKey + "/health", req.path());
        assertEquals("Bearer svc-jwt-test-token", req.authHeader());
        assertEquals("svc-jwt-test-token", req.serviceTokenHeader());
        // Tenant must never be in body; password/secret must never be leaked.
        assertNull(req.json().get("tenant_id"));
        assertFalse(req.rawBody().contains(db.password));
        assertFalse(req.rawBody().contains("svc-jwt-test-token"));
        assertEquals("UP", req.json().path("status").asText());
        assertEquals("DIRECT", req.json().path("mode").asText());
        assertTrue(req.json().path("db_reachable").asBoolean());
        assertEquals("VERIFIED", req.json().path("last_backup_status").asText());
        assertEquals("PASS", req.json().path("restore_drill_status").asText());
        assertEquals("a".repeat(64), req.json().path("schema_fingerprint").asText());
        assertNotNull(req.json().get("backup_age_hours"));
    }

    @Test
    void reportOnce_withoutActivePool_reportsUnknownAndDoesNotIssueCredential() {
        PluginDbHealthReporter.ReportOutcome outcome = reporter.reportOnce(db.tenantA, db.pluginKey);

        assertEquals(PluginDbHealthStatus.UNKNOWN, outcome.request().status());
        assertEquals(Boolean.FALSE, outcome.request().dbReachable());
        assertEquals(0, manager.poolCount());
        assertEquals(1, captured.size());
        assertEquals("UNKNOWN", captured.get(0).json().path("status").asText());
    }

    @Test
    void reportOnce_whenPluginRoleDisabled_reportsDown() throws Exception {
        try (var conn = manager.openReadConnection(db.tenantA, db.pluginKey)) {
            assertNotNull(conn);
        }
        // Disable login role and terminate existing PostgreSQL connections.
        db.disableRole(db.loginRoleA);

        PluginDbHealthReporter.ReportOutcome outcome = reporter.reportOnce(db.tenantA, db.pluginKey);
        assertEquals(PluginDbHealthStatus.DOWN, outcome.request().status());
        assertEquals(Boolean.FALSE, outcome.request().dbReachable());
        assertEquals("DOWN", captured.get(0).json().path("status").asText());
    }

    @Test
    void reportOnce_withoutServiceToken_failsClosed401() {
        PluginDataSettings noTokenSettings = PluginDataSettings.defaults()
                .mode(PluginDataAccessMode.DIRECT)
                .directEnabled(true)
                .pluginKey(db.pluginKey)
                .controlUrl(baseUrl);
        PluginDbHealthReporter noTokenReporter = new PluginDbHealthReporter(noTokenSettings, manager);

        ApiException ex = assertThrows(ApiException.class,
                () -> noTokenReporter.reportOnce(db.tenantA, db.pluginKey));
        assertEquals(401, ex.getStatusCode());
        assertEquals(PluginDbErrorCode.PLUGIN_DB_SERVICE_TOKEN_REQUIRED, ex.getCode());
        assertTrue(captured.isEmpty());
    }

    @Test
    void scheduler_pushesPeriodicallyAndStopsCleanly() throws Exception {
        try (var conn = manager.openReadConnection(db.tenantA, db.pluginKey)) {
            assertNotNull(conn);
        }
        CountDownLatch latch = new CountDownLatch(1);
        requestLatch.set(latch);

        reporter.startScheduler();
        assertTrue(reporter.isSchedulerRunning());
        assertTrue(latch.await(5, TimeUnit.SECONDS), "Scheduled health push should fire within 5s");
        reporter.stopScheduler();
        assertFalse(reporter.isSchedulerRunning());
        assertFalse(captured.isEmpty());
        assertEquals("UP", captured.get(0).json().path("status").asText());
    }
}
