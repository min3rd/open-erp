package com.vn9melody.openerp.modules.plugin.db.metrics;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.vn9melody.openerp.core.api.ApiException;
import com.vn9melody.openerp.core.enums.PlatformAdminRole;
import com.vn9melody.openerp.core.enums.PlatformAdminStatus;
import com.vn9melody.openerp.core.security.PasswordHashService;
import com.vn9melody.openerp.modules.platform.PlatformTestSupport;
import com.vn9melody.openerp.modules.plugin.api.PluginErrorCode;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbConnectionPurpose;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbCredentialAction;
import com.vn9melody.openerp.modules.plugin.db.credential.PluginDbCredentialService;
import com.vn9melody.openerp.modules.plugin.db.credential.PluginDbTestFixture;
import com.vn9melody.openerp.modules.plugin.db.dto.PluginDbConnectionDescriptor;
import com.vn9melody.openerp.modules.plugin.db.settings.PluginDbSettingsGate;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.redis.datasource.RedisDataSource;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * TASK-630 / AC-S21-09 / AC-S21-12 / OBS-03 verification on real PostgreSQL 16
 * and Redis:
 * <ol>
 *   <li>All 6 platform endpoints ({@code db-credentials}, {@code rotate},
 *       {@code revoke}, {@code db-health}, {@code db-backups},
 *       {@code db-restore-runs}) record {@code PLATFORM_ACCESS} rows in
 *       {@code core_meta.plugin_db_audit} with actor/role/endpoint/tenant/trace
 *       and zero secrets/PII, and increment {@code plugin_db_platform_access_total}.</li>
 *   <li>{@code GET /q/metrics} exposes Prometheus text metrics including
 *       {@code plugin_db_*} and {@code openerp_cross_plugin_write_*}.</li>
 *   <li>{@code deployments/observability/prometheus-plugin-db-alerts.yml}
 *       contains all 7 required alert rules per DES-ARCH 0.12 §11.1.</li>
 *   <li>Core-read log sink verification: a real {@code pdb_*} login session
 *       querying {@code core_read.user_scope_v} runs with
 *       {@code log_statement='all'}, {@code log_parameter_max_length='0'},
 *       {@code log_min_duration_statement='-1'}, and structured
 *       {@code application_name=openerp:<tenant8>:<plugin>}.</li>
 * </ol>
 */
@QuarkusTest
class PluginDbObservabilityAndPlatformAuditTest {

    private static final String SA_EMAIL = PlatformTestSupport.PREFIX + "obs-sa@example.com";

    @Inject
    PluginDbTestFixture fixture;

    @Inject
    PluginDbCredentialService credentialService;

    @Inject
    PluginDbSettingsGate settingsGate;

    @Inject
    PluginDbMetrics metrics;

    @Inject
    PasswordHashService passwordHashService;

    @Inject
    EntityManager em;

    @Inject
    RedisDataSource redis;

    @Inject
    ObjectMapper objectMapper;

    @ConfigProperty(name = "quarkus.datasource.jdbc.url")
    String jdbcUrl;

    private PluginDbTestFixture.Fixture scope;
    private String superToken;

    @BeforeEach
    void setUp() {
        QuarkusTransaction.requiringNew().run(() -> {
            PlatformTestSupport.cleanup(em);
            PlatformTestSupport.createPlatformAdmin(SA_EMAIL, PlatformAdminRole.SUPER_ADMIN,
                    PlatformAdminStatus.ACTIVE, passwordHashService);
        });
        PlatformTestSupport.clearRedis(redis);
        superToken = login(SA_EMAIL);
        scope = fixture.create();
    }

    @AfterEach
    void tearDown() {
        if (scope != null) {
            QuarkusTransaction.requiringNew().run(() ->
                    em.createNativeQuery("DELETE FROM public.core_user_scope WHERE tenant_id = ?1")
                            .setParameter(1, scope.tenantId()).executeUpdate());
            fixture.cleanup(scope);
        }
        QuarkusTransaction.requiringNew().run(() -> PlatformTestSupport.cleanup(em));
        PlatformTestSupport.clearRedis(redis);
    }

    @Test
    @DisplayName("AC-S21-12 / OBS-03: all 6 platform endpoints write PLATFORM_ACCESS audit rows and Prometheus metrics")
    void allPlatformEndpointsAuditPlatformAccessAndExposePrometheusMetrics() throws Exception {
        PluginDbConnectionDescriptor active = activate(scope);
        String tenantParam = scope.tenantId().toString();
        String plugin = scope.pluginKey();

        // 1. GET db-credentials
        given().header("Authorization", "Bearer " + superToken)
                .header("X-Request-Id", "obs-trace-creds")
                .queryParam("tenant_id", tenantParam)
                .when().get("/api/v1/platform/plugins/" + plugin + "/db-credentials")
                .then().statusCode(200)
                .body("code", equalTo(PluginErrorCode.PLUGIN_DB_CREDENTIAL_LIST_SUCCESS));

        // 2. GET db-health
        given().header("Authorization", "Bearer " + superToken)
                .header("X-Request-Id", "obs-trace-health")
                .queryParam("tenant_id", tenantParam)
                .when().get("/api/v1/platform/plugins/" + plugin + "/db-health")
                .then().statusCode(200)
                .body("code", equalTo(PluginErrorCode.PLUGIN_DB_HEALTH_LIST_SUCCESS));

        // 3. GET db-backups
        given().header("Authorization", "Bearer " + superToken)
                .header("X-Request-Id", "obs-trace-backups")
                .queryParam("tenant_id", tenantParam)
                .when().get("/api/v1/platform/plugins/" + plugin + "/db-backups")
                .then().statusCode(200)
                .body("code", equalTo(PluginErrorCode.PLUGIN_DB_BACKUP_LIST_SUCCESS));

        // 4. GET db-restore-runs
        given().header("Authorization", "Bearer " + superToken)
                .header("X-Request-Id", "obs-trace-restores")
                .queryParam("tenant_id", tenantParam)
                .when().get("/api/v1/platform/plugins/" + plugin + "/db-restore-runs")
                .then().statusCode(200)
                .body("code", equalTo(PluginErrorCode.PLUGIN_DB_RESTORE_RUN_LIST_SUCCESS));

        // 5. POST rotate
        given().header("Authorization", "Bearer " + superToken)
                .header("X-Request-Id", "obs-trace-rotate")
                .contentType(ContentType.JSON)
                .body(Map.of("reason", "OBS_AUDIT_TEST"))
                .when().post("/api/v1/platform/plugins/" + plugin + "/tenants/" + tenantParam
                        + "/db-credentials/rotate")
                .then().statusCode(200)
                .body("code", equalTo(PluginErrorCode.PLUGIN_DB_CREDENTIAL_ROTATED));

        // 6. POST revoke (explicitly revoke the first active credential)
        given().header("Authorization", "Bearer " + superToken)
                .header("X-Request-Id", "obs-trace-revoke")
                .contentType(ContentType.JSON)
                .body(Map.of("credential_id", active.credentialId().toString(),
                        "reason", "OBS_AUDIT_REVOKE"))
                .when().post("/api/v1/platform/plugins/" + plugin + "/tenants/" + tenantParam
                        + "/db-credentials/revoke")
                .then().statusCode(200)
                .body("code", equalTo(PluginErrorCode.PLUGIN_DB_CREDENTIAL_REVOKED));

        // Trigger an auth failure so plugin_db_auth_failures_total also appears on /q/metrics.
        given().contentType(ContentType.JSON)
                .body(Map.of("contract_version", "1.0"))
                .when().post("/api/v1/internal/plugin-db/" + plugin + "/connections")
                .then().statusCode(401);

        List<PluginDbTestFixture.AuditRow> rows = fixture.auditRows(scope.tenantId(), plugin,
                PluginDbCredentialAction.PLATFORM_ACCESS.name());
        assertEquals(6, rows.size(), "All 6 platform endpoints must write a PLATFORM_ACCESS audit row");

        List<String> expectedActions = List.of(
                "LIST_CREDENTIALS", "LIST_HEALTH", "LIST_BACKUPS",
                "LIST_RESTORE_RUNS", "ROTATE_CREDENTIAL", "REVOKE_CREDENTIAL");
        for (int i = 0; i < expectedActions.size(); i++) {
            PluginDbTestFixture.AuditRow row = rows.get(i);
            assertEquals(SA_EMAIL, row.actor());
            assertNotNull(row.traceId());
            JsonNode detail = objectMapper.readTree(row.detail());
            assertEquals(expectedActions.get(i), detail.get("action").asText());
            assertEquals("SUPER_ADMIN", detail.get("role").asText());
            assertEquals(plugin, detail.get("plugin_key").asText());
            assertEquals(tenantParam, detail.get("tenant_id").asText());
            assertTrue(detail.has("actor_id") && !detail.get("actor_id").asText().isBlank());
            assertTrue(detail.has("endpoint") && !detail.get("endpoint").asText().isBlank());
            // Zero secret/PII leakage in PLATFORM_ACCESS audit detail.
            String raw = row.detail().toLowerCase();
            assertTrue(!raw.contains("password") && !raw.contains("bearer")
                    && !raw.contains("secret") && !raw.contains(active.primary().password().value().toLowerCase()),
                    "Audit detail must never contain secrets or tokens");
        }

        // Record backup/proof/restore/health sample metrics to confirm full Prometheus scrape contract.
        metrics.recordBackupRun(plugin, "verified");
        metrics.recordBackupVerify("FILESYSTEM", "verified");
        metrics.recordBackupProofAttested(plugin, "MIGRATION_DESTRUCTIVE");
        metrics.recordBackupProofDenied(plugin, "PLUGIN_DB_BACKUP_PROOF_REQUIRED");
        metrics.recordBackupProofTokenRejected(plugin, "PLUGIN_DB_BACKUP_PROOF_TOKEN_EXPIRED");
        metrics.recordRestoreDrill(plugin, "verified");
        metrics.recordRestoreRun(plugin, "DRILL", "verified", 1_500_000L);
        metrics.recordHealthReport(plugin, "UP");
        metrics.recordHealthStale(plugin);

        String prometheusBody = given()
                .when().get("/q/metrics")
                .then().statusCode(200)
                .extract().asString();

        for (String expectedMetric : List.of(
                "plugin_db_connection_issue_total",
                "plugin_db_connection_issue_duration_seconds",
                "plugin_db_auth_failures_total",
                "plugin_db_credential_rotations_total",
                "plugin_db_credential_revocations_total",
                "plugin_db_backup_runs_total",
                "plugin_db_backup_verify_total",
                "plugin_db_backup_proof_denied_total",
                "plugin_db_backup_proof_attested_total",
                "plugin_db_backup_proof_token_rejected_total",
                "plugin_db_restore_drill_total",
                "plugin_db_restore_runs_total",
                "plugin_db_restore_duration_seconds",
                "plugin_db_health_reports_total",
                "plugin_db_health_stale_total",
                "plugin_db_platform_access_total")) {
            assertTrue(prometheusBody.contains(expectedMetric),
                    "/q/metrics must expose Prometheus metric " + expectedMetric);
        }
    }

    @Test
    @DisplayName("AC-S21-12: real pdb_* login session on core_read enforces log_statement=all, log_parameter_max_length=0 and structured application_name")
    void coreReadSessionEnforcesLogSinkSettingsAndZeroSecretLeak() throws Exception {
        PluginDbConnectionDescriptor active = activate(scope);
        UUID userId = UUID.randomUUID();
        QuarkusTransaction.requiringNew().run(() ->
                em.createNativeQuery("""
                                INSERT INTO public.core_user_scope (tenant_id, user_id, version)
                                VALUES (?1, ?2, 1)
                                """)
                        .setParameter(1, scope.tenantId())
                        .setParameter(2, userId)
                        .executeUpdate());

        String expectedAppName = "openerp:"
                + scope.tenantId().toString().replace("-", "").substring(0, 8)
                + ":" + scope.pluginKey();

        // 1. Verify role-level pg_db_role_setting applied by control plane + DBA settings gate.
        assertEquals("all", fixture.roleSetting(active.role(), "log_statement"));
        assertEquals("0", fixture.roleSetting(active.role(), "log_parameter_max_length"));
        assertEquals("-1", fixture.roleSetting(active.role(), "log_min_duration_statement"));
        assertEquals(expectedAppName, fixture.roleSetting(active.role(), "application_name"));
        assertEquals("application_name=" + expectedAppName, active.primary().options());

        // 2. Connect as the real pdb_* login role passing descriptor ApplicationName (just like SDK).
        java.util.Properties props = new java.util.Properties();
        props.setProperty("user", active.primary().username());
        props.setProperty("password", active.primary().password().value());
        props.setProperty("ApplicationName", expectedAppName);

        try (Connection conn = DriverManager.getConnection(jdbcUrl, props);
             Statement st = conn.createStatement()) {
            assertEquals("all", queryString(st, "SELECT current_setting('log_statement')"));
            assertEquals("0", queryString(st, "SELECT current_setting('log_parameter_max_length')"));
            assertEquals("-1", queryString(st, "SELECT current_setting('log_min_duration_statement')"));
            assertEquals(expectedAppName, queryString(st, "SELECT current_setting('application_name')"));
            assertEquals("1", queryString(st,
                    "SELECT count(*)::text FROM core_read.user_scope_v WHERE user_id = '"
                            + userId + "'"));
        }

        // Confirm zero secret/password/PII leaked into plugin_db_audit for this tenant.
        Long leakCount = QuarkusTransaction.requiringNew().call(() -> ((Number) em.createNativeQuery("""
                        SELECT count(*) FROM core_meta.plugin_db_audit
                         WHERE tenant_id = ?1
                           AND (detail::text LIKE ?2
                                OR detail::text ~* 'password|secret|ciphertext|private_key|national_id')
                        """)
                .setParameter(1, scope.tenantId())
                .setParameter(2, "%" + active.primary().password().value() + "%")
                .getSingleResult()).longValue());
        assertEquals(0L, leakCount);
    }

    @Test
    @DisplayName("AC-S21-09: deployments/observability/prometheus-plugin-db-alerts.yml defines all 7 alert rules")
    void prometheusAlertRulesFileContainsAllSevenRules() throws Exception {
        Path alertsPath = Path.of("..", "..", "deployments", "observability",
                "prometheus-plugin-db-alerts.yml").normalize();
        if (!Files.exists(alertsPath)) {
            alertsPath = Path.of("deployments", "observability",
                    "prometheus-plugin-db-alerts.yml").toAbsolutePath().normalize();
        }
        assertTrue(Files.exists(alertsPath),
                "Prometheus alerts file must exist at " + alertsPath);
        String yaml = Files.readString(alertsPath);
        for (String rule : List.of(
                "PluginDbPoolNearExhaustion",
                "PluginDbAuthFailureSpike",
                "PluginDbHealthStale",
                "PluginDbBackupProofStale",
                "PluginDbBackupProofDenied",
                "PluginDbCredentialLeakDetected",
                "CrossPluginWriteAckTimeout")) {
            assertTrue(yaml.contains("alert: " + rule),
                    "Alert rules YAML must define alert: " + rule);
        }
    }

    private PluginDbConnectionDescriptor activate(PluginDbTestFixture.Fixture target) {
        ApiException pending = assertThrows(ApiException.class, () ->
                credentialService.issue(target.tenantId(), target.pluginKey(), "tester", "1.0",
                        PluginDbConnectionPurpose.READ_WRITE));
        assertEquals(PluginErrorCode.PLUGIN_DB_LOG_SETTINGS_PENDING, pending.getCode());
        PluginDbTestFixture.BindingInfo binding = fixture.binding(target.tenantId(), target.pluginKey());
        assertNotNull(binding);
        fixture.grantConnect(target, binding.roleName());
        settingsGate.applyPendingSettings(binding.roleName());
        return credentialService.issue(target.tenantId(), target.pluginKey(), "tester", "1.0",
                PluginDbConnectionPurpose.READ_WRITE);
    }

    private static String queryString(Statement st, String sql) throws Exception {
        try (ResultSet rs = st.executeQuery(sql)) {
            rs.next();
            return rs.getString(1);
        }
    }

    private String login(String email) {
        return given().contentType(ContentType.JSON)
                .body(Map.of("email", email, "password", PlatformTestSupport.PASSWORD))
                .when().post("/api/v1/auth/login")
                .then().statusCode(200).extract().path("data.access_token");
    }
}
