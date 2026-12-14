package com.vn9melody.openerp.modules.plugin.db.mode;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.notNullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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
import com.vn9melody.openerp.modules.platform.api.PlatformErrorCode;
import com.vn9melody.openerp.modules.plugin.api.PluginErrorCode;
import com.vn9melody.openerp.modules.plugin.data.PluginServiceIdentity;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDataAccessMode;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbConnectionPurpose;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbCredentialAction;
import com.vn9melody.openerp.modules.plugin.db.credential.PluginDbCredentialService;
import com.vn9melody.openerp.modules.plugin.db.credential.PluginDbTestFixture;
import com.vn9melody.openerp.modules.plugin.db.dto.PluginDbConnectionDescriptor;
import com.vn9melody.openerp.modules.plugin.db.settings.PluginDbSettingsGate;
import com.vn9melody.openerp.modules.plugin.gateway.PluginDataProtocolRetirement;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.redis.datasource.RedisDataSource;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.QuarkusTestProfile;
import io.quarkus.test.junit.TestProfile;
import io.restassured.http.ContentType;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * TASK-611 / DES-API-S21-001 section 8 evidence on the real PostgreSQL and
 * Redis test instances: platform guard, mode transitions, idempotency, audit
 * rows, tenant isolation and the DIRECT fail-closed prerequisite. The profile
 * enables the global direct switch so the legacy retirement gate can be
 * asserted against the mode written by the API (rollback must clear it).
 */
@QuarkusTest
@TestProfile(PluginDbDataAccessModeApiTest.DirectEnabledProfile.class)
class PluginDbDataAccessModeApiTest {

    private static final String SA_EMAIL = PlatformTestSupport.PREFIX + "mode-sa@example.com";
    private static final String SUPPORT_EMAIL =
            PlatformTestSupport.PREFIX + "mode-support@example.com";

    @Inject
    PluginDbTestFixture fixture;

    @Inject
    PluginDbCredentialService credentialService;

    @Inject
    PluginDbSettingsGate settingsGate;

    @Inject
    PluginDataProtocolRetirement retirement;

    @Inject
    PasswordHashService passwordHashService;

    @Inject
    EntityManager em;

    @Inject
    RedisDataSource redis;

    @Inject
    ObjectMapper objectMapper;

    private PluginDbTestFixture.Fixture scope;
    private PluginDbTestFixture.Fixture otherScope;
    private String superToken;
    private String supportToken;

    @BeforeEach
    void setUp() {
        QuarkusTransaction.requiringNew().run(() -> {
            PlatformTestSupport.cleanup(em);
            PlatformTestSupport.createPlatformAdmin(SA_EMAIL, PlatformAdminRole.SUPER_ADMIN,
                    PlatformAdminStatus.ACTIVE, passwordHashService);
            PlatformTestSupport.createPlatformAdmin(SUPPORT_EMAIL,
                    PlatformAdminRole.SUPPORT_ENGINEER, PlatformAdminStatus.ACTIVE,
                    passwordHashService);
        });
        PlatformTestSupport.clearRedis(redis);
        superToken = login(SA_EMAIL);
        supportToken = login(SUPPORT_EMAIL);
        scope = fixture.create();
        otherScope = fixture.create();
    }

    @AfterEach
    void tearDown() {
        fixture.cleanup(scope);
        fixture.cleanup(otherScope);
        QuarkusTransaction.requiringNew().run(() -> PlatformTestSupport.cleanup(em));
        PlatformTestSupport.clearRedis(redis);
    }

    @Test
    @DisplayName("Platform guard: SUPPORT_ENGINEER bị 403, thiếu mode 400, plugin lạ 404")
    void platformGuardAndValidation() {
        given().header("Authorization", "Bearer " + supportToken)
                .contentType(ContentType.JSON)
                .body(Map.of("mode", "DIRECT", "reason", "NOT_ALLOWED"))
                .when().post(modePath(scope))
                .then().statusCode(403)
                .body("success", equalTo(false))
                .body("code", equalTo(PlatformErrorCode.PLATFORM_ACCESS_DENIED))
                .body("timestamp", notNullValue());

        given().header("Authorization", "Bearer " + superToken)
                .contentType(ContentType.JSON)
                .body(Map.of("reason", "MISSING_MODE"))
                .when().post(modePath(scope))
                .then().statusCode(400)
                .body("success", equalTo(false))
                .body("code", equalTo(PluginErrorCode.PLUGIN_DB_MODE_INVALID))
                .body("params.mode", equalTo("null"));

        given().header("Authorization", "Bearer " + superToken)
                .contentType(ContentType.JSON)
                .body(Map.of("mode", "BOGUS", "reason", "INVALID_MODE"))
                .when().post(modePath(scope))
                .then().statusCode(400)
                .body("success", equalTo(false))
                .body("code", equalTo(PluginErrorCode.PLUGIN_DB_MODE_INVALID))
                .body("params.mode", equalTo("null"));

        given().header("Authorization", "Bearer " + superToken)
                .contentType(ContentType.JSON)
                .body(Map.of("mode", "GATEWAY", "reason", "UNKNOWN_PLUGIN"))
                .when().post("/api/v1/platform/plugins/s21-missing-plugin/tenants/"
                        + scope.tenantId() + "/data-access-mode")
                .then().statusCode(404)
                .body("success", equalTo(false))
                .body("code", equalTo(PluginErrorCode.PLUGIN_NOT_FOUND))
                .body("timestamp", notNullValue());
    }

    @Test
    @DisplayName("DIRECT/SHADOW_READ fail-closed khi chưa có credential; "
            + "GATEWAY→SHADOW_READ→DIRECT có audit, idempotent và rollback xóa retirement")
    void modeTransitionsRequireAppliedCredential() {
        given().header("Authorization", "Bearer " + superToken)
                .contentType(ContentType.JSON)
                .body(Map.of("mode", "DIRECT", "reason", "ROLLOUT_PHASE_3"))
                .when().post(modePath(scope))
                .then().statusCode(409)
                .body("success", equalTo(false))
                .body("code", equalTo(PluginErrorCode.PLUGIN_DB_PREFLIGHT_FAILED))
                .body("params.check", equalTo("CREDENTIAL_BINDING_APPLIED"));
        assertEquals("GATEWAY", fixture.dataAccessMode(scope.tenantId(), scope.pluginKey()));
        assertEquals(0L, fixture.auditCount(scope.tenantId(), scope.pluginKey(),
                PluginDbCredentialAction.MODE_CHANGE.name()));

        activate(scope);

        given().header("Authorization", "Bearer " + superToken)
                .header("X-Request-Id", "mode-shadow-1")
                .contentType(ContentType.JSON)
                .body(Map.of("mode", "SHADOW_READ", "reason", "SHADOW_CANARY"))
                .when().post(modePath(scope))
                .then().statusCode(200)
                .body("success", equalTo(true))
                .body("code", equalTo(PluginErrorCode.PLUGIN_DB_MODE_UPDATED))
                .body("data.tenant_id", equalTo(scope.tenantId().toString()))
                .body("data.plugin_key", equalTo(scope.pluginKey()))
                .body("data.mode", equalTo("SHADOW_READ"))
                .body("data.previous_mode", equalTo("GATEWAY"))
                .body("data.updated_by", equalTo(SA_EMAIL))
                .body("data.updated_at", notNullValue());
        assertEquals("SHADOW_READ", fixture.dataAccessMode(scope.tenantId(), scope.pluginKey()));

        given().header("Authorization", "Bearer " + superToken)
                .header("X-Request-Id", "mode-direct-1")
                .contentType(ContentType.JSON)
                .body(Map.of("mode", "DIRECT", "reason", "ROLLOUT_PHASE_3"))
                .when().post(modePath(scope))
                .then().statusCode(200)
                .body("data.mode", equalTo("DIRECT"))
                .body("data.previous_mode", equalTo("SHADOW_READ"));

        List<PluginDbTestFixture.AuditRow> audits = fixture.auditRows(scope.tenantId(),
                scope.pluginKey(), PluginDbCredentialAction.MODE_CHANGE.name());
        assertEquals(2, audits.size());
        assertEquals(SA_EMAIL, audits.get(0).actor());
        assertEquals("mode-shadow-1", audits.get(0).traceId());
        JsonNode shadowDetail = readDetail(audits.get(0));
        assertEquals("GATEWAY", shadowDetail.get("previous_mode").asText());
        assertEquals("SHADOW_READ", shadowDetail.get("mode").asText());
        assertEquals("SHADOW_CANARY", shadowDetail.get("reason").asText());
        assertEquals("mode-shadow-1", shadowDetail.get("trace").asText());

        PluginServiceIdentity identity = new PluginServiceIdentity(scope.pluginKey(),
                scope.tenantId(), PluginServiceIdentity.Scope.TENANT);
        assertTrue(retirement.protocolRetiredFor(identity),
                "DIRECT phải bị chặn trên route legacy khi direct-enabled=true");
        assertTrue(retirement.entityWriteProxyRetiredFor(scope.tenantId(), scope.pluginKey()));

        given().header("Authorization", "Bearer " + superToken)
                .header("X-Request-Id", "mode-idempotent-1")
                .contentType(ContentType.JSON)
                .body(Map.of("mode", "DIRECT", "reason", "IDEMPOTENT_RETRY"))
                .when().post(modePath(scope))
                .then().statusCode(200)
                .body("data.mode", equalTo("DIRECT"))
                .body("data.previous_mode", equalTo("DIRECT"));
        assertEquals(2L, fixture.auditCount(scope.tenantId(), scope.pluginKey(),
                PluginDbCredentialAction.MODE_CHANGE.name()),
                "idempotent request must not append a second MODE_CHANGE audit row");

        given().header("Authorization", "Bearer " + superToken)
                .header("X-Request-Id", "mode-rollback-1")
                .contentType(ContentType.JSON)
                .body(Map.of("mode", "GATEWAY", "reason", "ROLLBACK"))
                .when().post(modePath(scope))
                .then().statusCode(200)
                .body("data.mode", equalTo("GATEWAY"))
                .body("data.previous_mode", equalTo("DIRECT"));
        assertEquals("GATEWAY", fixture.dataAccessMode(scope.tenantId(), scope.pluginKey()));
        assertFalse(retirement.protocolRetiredFor(identity), "rollback GATEWAY phải mở lại legacy");
        assertFalse(retirement.entityWriteProxyRetiredFor(scope.tenantId(), scope.pluginKey()));
        assertEquals(3L, fixture.auditCount(scope.tenantId(), scope.pluginKey(),
                PluginDbCredentialAction.MODE_CHANGE.name()));
    }

    @Test
    @DisplayName("Tenant A đổi DIRECT không ảnh hưởng tenant B; B thiếu credential vẫn 409")
    void modeChangeIsTenantScoped() {
        activate(scope);

        given().header("Authorization", "Bearer " + superToken)
                .contentType(ContentType.JSON)
                .body(Map.of("mode", "DIRECT", "reason", "CANARY_TENANT_A"))
                .when().post(modePath(scope))
                .then().statusCode(200)
                .body("data.mode", equalTo("DIRECT"));

        assertEquals(PluginDataAccessMode.GATEWAY,
                credentialService.status(otherScope.tenantId(), otherScope.pluginKey()).mode());
        assertEquals("GATEWAY", fixture.dataAccessMode(otherScope.tenantId(),
                otherScope.pluginKey()));

        given().header("Authorization", "Bearer " + superToken)
                .contentType(ContentType.JSON)
                .body(Map.of("mode", "DIRECT", "reason", "MISSING_CREDENTIAL_TENANT_B"))
                .when().post(modePath(otherScope))
                .then().statusCode(409)
                .body("code", equalTo(PluginErrorCode.PLUGIN_DB_PREFLIGHT_FAILED))
                .body("params.check", equalTo("CREDENTIAL_BINDING_APPLIED"));
        assertEquals("DIRECT", fixture.dataAccessMode(scope.tenantId(), scope.pluginKey()));
        assertEquals("GATEWAY", fixture.dataAccessMode(otherScope.tenantId(),
                otherScope.pluginKey()));
    }

    @Test
    @DisplayName("DIRECT fail-closed khi thiếu contract grant; grant ACTIVE theo view thì đổi được")
    void directRequiresContractGrants() {
        activate(scope);
        String manifest = """
                {"id":"%s","version":"1.0.0","schema_version":"2.1",
                 "database":{"access":"DIRECT"},
                 "cross_plugin_reads":[{"producer":"catalog","contract":"catalog_type",
                   "view":"api_catalog_type_v","version":"1.0"}]}
                """.formatted(scope.pluginKey());
        fixture.setManifest(scope, manifest);

        given().header("Authorization", "Bearer " + superToken)
                .contentType(ContentType.JSON)
                .body(Map.of("mode", "DIRECT", "reason", "MISSING_CONTRACT_GRANT"))
                .when().post(modePath(scope))
                .then().statusCode(409)
                .body("code", equalTo(PluginErrorCode.PLUGIN_DB_PREFLIGHT_FAILED))
                .body("params.check", equalTo("CONTRACT_VIEWS"));
        assertEquals("GATEWAY", fixture.dataAccessMode(scope.tenantId(), scope.pluginKey()));

        fixture.grantContract(scope, "catalog", "catalog.type", "api_catalog_type_v");

        given().header("Authorization", "Bearer " + superToken)
                .contentType(ContentType.JSON)
                .body(Map.of("mode", "DIRECT", "reason", "CONTRACT_GRANT_READY"))
                .when().post(modePath(scope))
                .then().statusCode(200)
                .body("data.mode", equalTo("DIRECT"))
                .body("data.previous_mode", equalTo("GATEWAY"));
        assertEquals(1L, fixture.auditCount(scope.tenantId(), scope.pluginKey(),
                PluginDbCredentialAction.MODE_CHANGE.name()));
    }

    @Test
    @DisplayName("Producer plugin với self-export trong cross_plugin_reads không bị tự chặn khi bật SHADOW_READ/DIRECT")
    void producerSelfExportEntryDoesNotBlockDirectOrShadow() {
        activate(scope);
        String manifest = """
                {"id":"%s","version":"1.0.0","schema_version":"2.1",
                 "database":{"access":"DIRECT"},
                 "cross_plugin_reads":[{"producer":"%s","contract":"self_export",
                   "view":"api_self_export_v","version":"1.0"}]}
                """.formatted(scope.pluginKey(), scope.pluginKey());
        fixture.setManifest(scope, manifest);

        given().header("Authorization", "Bearer " + superToken)
                .contentType(ContentType.JSON)
                .body(Map.of("mode", "SHADOW_READ", "reason", "SELF_EXPORT_SHADOW"))
                .when().post(modePath(scope))
                .then().statusCode(200)
                .body("data.mode", equalTo("SHADOW_READ"))
                .body("data.previous_mode", equalTo("GATEWAY"));

        given().header("Authorization", "Bearer " + superToken)
                .contentType(ContentType.JSON)
                .body(Map.of("mode", "DIRECT", "reason", "SELF_EXPORT_DIRECT"))
                .when().post(modePath(scope))
                .then().statusCode(200)
                .body("data.mode", equalTo("DIRECT"))
                .body("data.previous_mode", equalTo("SHADOW_READ"));
    }

    @Test
    @DisplayName("Plugin không ACTIVE không bật được DIRECT (403 PLUGIN_DB_PLUGIN_NOT_ACTIVE)")
    void inactivePluginCannotEnableDirect() {
        fixture.setStatus(scope, "INACTIVE");
        given().header("Authorization", "Bearer " + superToken)
                .contentType(ContentType.JSON)
                .body(Map.of("mode", "DIRECT", "reason", "INACTIVE_PLUGIN"))
                .when().post(modePath(scope))
                .then().statusCode(403)
                .body("success", equalTo(false))
                .body("code", equalTo(PluginErrorCode.PLUGIN_DB_PLUGIN_NOT_ACTIVE))
                .body("params.status", equalTo("INACTIVE"));
        assertEquals("GATEWAY", fixture.dataAccessMode(scope.tenantId(), scope.pluginKey()));
    }

    private PluginDbConnectionDescriptor activate(PluginDbTestFixture.Fixture target) {
        ApiException pending = assertThrows(ApiException.class, () -> issue(target));
        assertEquals(PluginErrorCode.PLUGIN_DB_LOG_SETTINGS_PENDING, pending.getCode());
        PluginDbTestFixture.BindingInfo binding = fixture.binding(target.tenantId(),
                target.pluginKey());
        assertNotNull(binding);
        fixture.grantConnect(target, binding.roleName());
        settingsGate.applyPendingSettings(binding.roleName());
        PluginDbConnectionDescriptor descriptor = issue(target);
        assertEquals(PluginDataAccessMode.GATEWAY,
                credentialService.status(target.tenantId(), target.pluginKey()).mode());
        return descriptor;
    }

    private PluginDbConnectionDescriptor issue(PluginDbTestFixture.Fixture target) {
        return credentialService.issue(target.tenantId(), target.pluginKey(), "tester", "1.0",
                PluginDbConnectionPurpose.READ_WRITE);
    }

    private String modePath(PluginDbTestFixture.Fixture target) {
        return "/api/v1/platform/plugins/" + target.pluginKey() + "/tenants/"
                + target.tenantId() + "/data-access-mode";
    }

    private JsonNode readDetail(PluginDbTestFixture.AuditRow row) {
        try {
            return objectMapper.readTree(row.detail());
        } catch (Exception e) {
            throw new AssertionError("Audit detail is not valid JSON", e);
        }
    }

    private String login(String email) {
        return given().contentType(ContentType.JSON)
                .body(Map.of("email", email, "password", PlatformTestSupport.PASSWORD))
                .when().post("/api/v1/auth/login")
                .then().statusCode(200).extract().path("data.access_token");
    }

    public static class DirectEnabledProfile implements QuarkusTestProfile {
        @Override
        public Map<String, String> getConfigOverrides() {
            return Map.of("openerp.plugin.db.direct-enabled", "true");
        }
    }
}
