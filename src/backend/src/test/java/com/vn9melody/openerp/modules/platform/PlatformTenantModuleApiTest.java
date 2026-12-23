package com.vn9melody.openerp.modules.platform;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasItems;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.vn9melody.openerp.core.enums.AccountStatus;
import com.vn9melody.openerp.core.enums.PlatformAdminRole;
import com.vn9melody.openerp.core.enums.PlatformAdminStatus;
import com.vn9melody.openerp.core.enums.TenantStatus;
import com.vn9melody.openerp.core.enums.UserRole;
import com.vn9melody.openerp.core.module.TenantModuleService;
import com.vn9melody.openerp.core.security.PasswordHashService;
import com.vn9melody.openerp.modules.iam.model.Tenant;
import com.vn9melody.openerp.modules.iam.model.User;
import com.vn9melody.openerp.modules.platform.api.PlatformErrorCode;
import com.vn9melody.openerp.support.AuditEnabledTestProfile;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.redis.datasource.RedisDataSource;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.TestProfile;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * BUG-713 regression: platform tenant-module endpoints
 * ({@code GET/PUT /api/v1/platform/tenants/{tenantId}/modules[/{moduleKey}]})
 * must be reachable on the real PostgreSQL 16 + Redis runtime. The routes used
 * to be declared on {@code PlatformModuleResource} ({@code /api/v1/platform})
 * and were shadowed by {@code PlatformTenantResource}'s longer
 * {@code /api/v1/platform/tenants} root path, returning 404 NOT_FOUND.
 */
@QuarkusTest
@TestProfile(AuditEnabledTestProfile.class)
public class PlatformTenantModuleApiTest {

    private static final String TENANTS_PATH = "/api/v1/platform/tenants";
    private static final String LOGIN_PATH = "/api/v1/auth/login";

    @Inject
    PasswordHashService passwordHashService;

    @Inject
    EntityManager entityManager;

    @Inject
    RedisDataSource redis;

    @Inject
    TenantModuleService tenantModuleService;

    private String platformToken;
    private UUID tenantId;
    private String tenantSlug;

    @BeforeEach
    public void setup() {
        tenantSlug = PlatformTestSupport.PREFIX + "tmod-" + UUID.randomUUID().toString().substring(0, 8);
        QuarkusTransaction.requiringNew().run(() -> {
            PlatformTestSupport.cleanup(entityManager);
            PlatformTestSupport.createPlatformAdmin(PlatformTestSupport.PREFIX + "tmod-admin@example.com",
                PlatformAdminRole.SUPER_ADMIN, PlatformAdminStatus.ACTIVE, passwordHashService);
            User owner = PlatformTestSupport.createUser(PlatformTestSupport.PREFIX + "tmod-owner@example.com",
                AccountStatus.ACTIVE, passwordHashService);
            Tenant tenant = PlatformTestSupport.createTenant(tenantSlug, TenantStatus.ACTIVE);
            PlatformTestSupport.addMembership(owner, tenant, UserRole.TENANT_ADMIN);
            tenantId = tenant.id;
        });
        PlatformTestSupport.clearRedis(redis);
        tenantModuleService.enableDefaults(tenantId);
        platformToken = login(PlatformTestSupport.PREFIX + "tmod-admin@example.com");
    }

    @AfterEach
    public void tearDown() {
        QuarkusTransaction.requiringNew().run(() -> {
            entityManager.createNativeQuery("DELETE FROM tenant_modules WHERE tenant_id = :tenantId")
                .setParameter("tenantId", tenantId)
                .executeUpdate();
            PlatformTestSupport.cleanup(entityManager);
        });
        PlatformTestSupport.clearRedis(redis);
    }

    private String login(String email) {
        return given().contentType(ContentType.JSON)
            .body(Map.of("email", email, "password", PlatformTestSupport.PASSWORD))
            .when().post(LOGIN_PATH)
            .then().statusCode(200).extract().path("data.access_token");
    }

    private Response withPlatform(String method, String path, Object body) {
        var request = given().header("Authorization", "Bearer " + platformToken)
            .contentType(ContentType.JSON);
        if (body != null) {
            request = request.body(body);
        }
        return request.when().request(method, path);
    }

    @Test
    @DisplayName("BUG-713/TASK-804: platform GET tenant modules trả đủ 11 module và PUT bật/tắt CRM có audit + persistence")
    public void platformListAndToggleTenantModule() {
        withPlatform("GET", TENANTS_PATH + "/" + tenantId + "/modules", null)
            .then()
            .statusCode(200)
            .body("success", equalTo(true))
            .body("code", equalTo("PLATFORM_TENANT_MODULE_LIST_SUCCESS"))
            .body("data.items.size()", equalTo(11))
            .body("data.items.module_key", hasItems("catalog", "org-structure", "employee", "form",
                "workflow", "attendance", "document-template", "in-app-notification",
                "office-webapp", "inventory", "crm"))
            .body("data.items.find { it.module_key == 'inventory' }.status", equalTo("ACTIVE"))
            .body("data.items.find { it.module_key == 'inventory' }.enabled", equalTo(true))
            .body("data.items.find { it.module_key == 'inventory' }.row_version", equalTo(0))
            .body("data.items.find { it.module_key == 'crm' }.status", equalTo("ACTIVE"))
            .body("data.items.find { it.module_key == 'crm' }.enabled", equalTo(true))
            .body("data.items.find { it.module_key == 'crm' }.row_version", equalTo(0));

        withPlatform("PUT", TENANTS_PATH + "/" + tenantId + "/modules/crm",
                Map.of("status", "INACTIVE", "expected_version", 0))
            .then()
            .statusCode(200)
            .body("success", equalTo(true))
            .body("code", equalTo("PLATFORM_MODULE_UPDATED_SUCCESS"))
            .body("data.module_key", equalTo("crm"))
            .body("data.previous_status", equalTo("ACTIVE"))
            .body("data.status", equalTo("INACTIVE"))
            .body("data.row_version", equalTo(1));

        assertEquals(1L, PlatformTestSupport.countAudit(entityManager, "PLATFORM_MODULE_DISABLE"));

        withPlatform("GET", TENANTS_PATH + "/" + tenantId + "/modules", null)
            .then()
            .statusCode(200)
            .body("data.items.find { it.module_key == 'crm' }.status", equalTo("INACTIVE"))
            .body("data.items.find { it.module_key == 'crm' }.enabled", equalTo(false))
            .body("data.items.find { it.module_key == 'crm' }.row_version", equalTo(1));

        Object[] persisted = QuarkusTransaction.requiringNew().call(() -> (Object[]) entityManager
            .createNativeQuery("SELECT status, source FROM tenant_modules "
                + "WHERE tenant_id = :tenantId AND module_key = 'crm'")
            .setParameter("tenantId", tenantId)
            .getSingleResult());
        assertEquals("INACTIVE", persisted[0].toString());
        assertEquals("PLATFORM", persisted[1].toString());

        withPlatform("PUT", TENANTS_PATH + "/" + tenantId + "/modules/crm",
                Map.of("status", "ACTIVE", "expected_version", 1))
            .then()
            .statusCode(200)
            .body("code", equalTo("PLATFORM_MODULE_UPDATED_SUCCESS"))
            .body("data.previous_status", equalTo("INACTIVE"))
            .body("data.status", equalTo("ACTIVE"))
            .body("data.row_version", equalTo(2));

        assertEquals(1L, PlatformTestSupport.countAudit(entityManager, "PLATFORM_MODULE_ENABLE"));
    }

    @Test
    @DisplayName("BUG-713/TASK-804: platform PUT kiểm dependency (gồm CRM), expected_version, moduleKey và status hợp lệ")
    public void platformToggleValidationAndConflicts() {
        withPlatform("PUT", TENANTS_PATH + "/" + tenantId + "/modules/catalog",
                Map.of("status", "INACTIVE"))
            .then()
            .statusCode(409)
            .body("success", equalTo(false))
            .body("code", equalTo("MODULE_DEPENDENCY_CONFLICT"))
            .body("params.module", equalTo("catalog"))
            .body("params.dependents", hasItems("employee", "form", "attendance",
                "document-template", "crm"));

        withPlatform("PUT", TENANTS_PATH + "/" + tenantId + "/modules/inventory",
                Map.of("status", "INACTIVE", "expected_version", 99))
            .then()
            .statusCode(409)
            .body("code", equalTo("MODULE_STATUS_CONFLICT"))
            .body("params.module", equalTo("inventory"))
            .body("params.expected_version", equalTo(99))
            .body("params.current_version", equalTo(0));

        withPlatform("PUT", TENANTS_PATH + "/" + tenantId + "/modules/no-such-module",
                Map.of("status", "INACTIVE"))
            .then()
            .statusCode(404)
            .body("code", equalTo("MODULE_NOT_FOUND"))
            .body("params.module", equalTo("no-such-module"));

        withPlatform("PUT", TENANTS_PATH + "/" + tenantId + "/modules/inventory",
                Map.of("status", "BOGUS"))
            .then()
            .statusCode(400)
            .body("code", equalTo("VALIDATION_FAILED"))
            .body("errors[0].field", equalTo("status"))
            .body("errors[0].code", equalTo("VALIDATION_INVALID_ENUM"));

        // Idempotent no-op: current status already ACTIVE.
        withPlatform("PUT", TENANTS_PATH + "/" + tenantId + "/modules/inventory",
                Map.of("status", "ACTIVE"))
            .then()
            .statusCode(200)
            .body("code", equalTo("PLATFORM_MODULE_UPDATED_SUCCESS"))
            .body("data.previous_status", equalTo("ACTIVE"))
            .body("data.status", equalTo("ACTIVE"))
            .body("data.row_version", equalTo(0));

        // CRM depends on inventory: inventory cannot be disabled while CRM is ACTIVE.
        withPlatform("PUT", TENANTS_PATH + "/" + tenantId + "/modules/inventory",
                Map.of("status", "INACTIVE"))
            .then()
            .statusCode(409)
            .body("code", equalTo("MODULE_DEPENDENCY_CONFLICT"))
            .body("params.module", equalTo("inventory"))
            .body("params.dependents", hasItems("crm"));

        // Disable CRM first, then inventory; CRM cannot be re-enabled without inventory.
        withPlatform("PUT", TENANTS_PATH + "/" + tenantId + "/modules/crm",
                Map.of("status", "INACTIVE"))
            .then()
            .statusCode(200)
            .body("data.status", equalTo("INACTIVE"));
        withPlatform("PUT", TENANTS_PATH + "/" + tenantId + "/modules/inventory",
                Map.of("status", "INACTIVE"))
            .then()
            .statusCode(200)
            .body("data.status", equalTo("INACTIVE"));
        withPlatform("PUT", TENANTS_PATH + "/" + tenantId + "/modules/crm",
                Map.of("status", "ACTIVE"))
            .then()
            .statusCode(409)
            .body("code", equalTo("MODULE_DEPENDENCY_NOT_ENABLED"))
            .body("params.module", equalTo("crm"))
            .body("params.missing", hasItem("inventory"));
        withPlatform("PUT", TENANTS_PATH + "/" + tenantId + "/modules/inventory",
                Map.of("status", "ACTIVE"))
            .then()
            .statusCode(200);
        withPlatform("PUT", TENANTS_PATH + "/" + tenantId + "/modules/crm",
                Map.of("status", "ACTIVE"))
            .then()
            .statusCode(200)
            .body("data.status", equalTo("ACTIVE"));
    }

    @Test
    @DisplayName("BUG-713/TASK-804: các API platform khác không hồi quy (/platform/modules 11 module, /platform/tenants, detail)")
    public void otherPlatformRoutesDoNotRegress() {
        withPlatform("GET", "/api/v1/platform/modules", null)
            .then()
            .statusCode(200)
            .body("code", equalTo("PLATFORM_MODULE_LIST_SUCCESS"))
            .body("data.items.size()", equalTo(11))
            .body("data.items.module_key", hasItems("inventory", "crm"));

        withPlatform("GET", TENANTS_PATH + "?keyword=" + tenantSlug, null)
            .then()
            .statusCode(200)
            .body("code", equalTo(PlatformErrorCode.PLATFORM_TENANT_LIST_SUCCESS))
            .body("data.items[0].tenant_id", equalTo(tenantId.toString()))
            .body("data.items[0].slug", equalTo(tenantSlug));

        withPlatform("GET", TENANTS_PATH + "/" + tenantId, null)
            .then()
            .statusCode(200)
            .body("code", equalTo(PlatformErrorCode.PLATFORM_TENANT_DETAIL_SUCCESS))
            .body("data.slug", equalTo(tenantSlug));
    }

    @Test
    @DisplayName("BUG-713: tenant token/no token bị chặn 403/401 và tenant không tồn tại trả 404")
    public void tenantModulesRejectTenantTokensAndUnknownTenants() {
        given()
        .when()
            .get(TENANTS_PATH + "/" + tenantId + "/modules")
        .then()
            .statusCode(401)
            .body("code", equalTo("UNAUTHORIZED"));

        String tenantToken = login(PlatformTestSupport.PREFIX + "tmod-owner@example.com");

        given().header("Authorization", "Bearer " + tenantToken)
        .when()
            .get(TENANTS_PATH + "/" + tenantId + "/modules")
        .then()
            .statusCode(403)
            .body("success", equalTo(false))
            .body("code", equalTo(PlatformErrorCode.PLATFORM_ACCESS_DENIED));

        given().header("Authorization", "Bearer " + tenantToken)
            .contentType(ContentType.JSON)
            .body(Map.of("status", "INACTIVE"))
        .when()
            .put(TENANTS_PATH + "/" + tenantId + "/modules/inventory")
        .then()
            .statusCode(403)
            .body("code", equalTo(PlatformErrorCode.PLATFORM_ACCESS_DENIED));

        UUID unknownTenant = UUID.randomUUID();
        withPlatform("GET", TENANTS_PATH + "/" + unknownTenant + "/modules", null)
            .then()
            .statusCode(404)
            .body("code", equalTo(PlatformErrorCode.PLATFORM_TENANT_NOT_FOUND));

        withPlatform("PUT", TENANTS_PATH + "/" + unknownTenant + "/modules/inventory",
                Map.of("status", "INACTIVE"))
            .then()
            .statusCode(404)
            .body("code", equalTo(PlatformErrorCode.PLATFORM_TENANT_NOT_FOUND));

        // Rejected calls must not mutate the target tenant's module row.
        withPlatform("GET", TENANTS_PATH + "/" + tenantId + "/modules", null)
            .then()
            .statusCode(200)
            .body("data.items.find { it.module_key == 'inventory' }.status", equalTo("ACTIVE"))
            .body("data.items.find { it.module_key == 'inventory' }.row_version", equalTo(0));
    }
}
