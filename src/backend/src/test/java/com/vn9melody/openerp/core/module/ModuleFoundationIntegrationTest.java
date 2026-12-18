package com.vn9melody.openerp.core.module;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.emptyOrNullString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasItems;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vn9melody.openerp.core.registry.EntityRegistryService;
import com.vn9melody.openerp.core.security.JwtTokenService;
import com.vn9melody.openerp.core.security.SessionManager;
import com.vn9melody.openerp.modules.iam.model.Tenant;
import com.vn9melody.openerp.support.S2IamFixtures;
import com.vn9melody.openerp.support.S2IamTestProfile;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.TestProfile;
import io.restassured.http.ContentType;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Sprint 22 / W4-base integration proof on real PostgreSQL 16 + Redis:
 * the single Quarkus artifact boots all 10 persistence units, the unified
 * entity registry exposes module entities in schema {@code public}, the
 * module permission catalog is seeded, module APIs obey the
 * {@code tenant_modules} gate and public surface sessions issue
 * PUBLIC_SURFACE tokens.
 */
@QuarkusTest
@TestProfile(S2IamTestProfile.class)
class ModuleFoundationIntegrationTest {

    @Inject
    TenantModuleService tenantModuleService;

    @Inject
    EntityRegistryService entityRegistryService;

    @Inject
    JwtTokenService jwtTokenService;

    @Inject
    SessionManager sessionManager;

    @Inject
    EntityManager entityManager;

    private Tenant tenant;
    private S2IamFixtures.Person admin;
    private String adminToken;

    @BeforeEach
    void setUp() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        tenant = S2IamFixtures.createTenantTx("mod-" + suffix);
        admin = S2IamFixtures.createUserTx(tenant.id, "mod-" + suffix + "@example.com", "Module Admin");
        tenantModuleService.enableDefaults(tenant.id);
        adminToken = S2IamFixtures.bearer(jwtTokenService, sessionManager, admin, "TENANT_ADMIN");
    }

    @AfterEach
    void cleanUp() {
        QuarkusTransaction.requiringNew().run(S2IamFixtures::cleanup);
    }

    @Test
    @DisplayName("Boot: 10 module PUs, unified Entity Registry entries and 96 seeded module permissions")
    void bootsAllModulesAndSeedsRegistryAndPermissions() {
        long tenantModuleCount = QuarkusTransaction.requiringNew().call(() ->
                ((Number) entityManager.createNativeQuery(
                        "SELECT count(*) FROM tenant_modules WHERE tenant_id = ?1 AND status = 'ACTIVE'")
                        .setParameter(1, tenant.id)
                        .getSingleResult()).longValue());
        assertEquals(10L, tenantModuleCount);

        int seededPermissions = QuarkusTransaction.requiringNew().call(() ->
                ((Number) entityManager.createNativeQuery(
                        "SELECT count(*) FROM permissions WHERE code = ANY(?1)")
                        .setParameter(1, new ModuleRegistry().allPermissions().toArray(String[]::new))
                        .getSingleResult()).intValue());
        assertEquals(96, seededPermissions);

        List<EntityRegistryService.Lookup> all = QuarkusTransaction.requiringNew().call(
                entityRegistryService::listAll);
        EntityRegistryService.Lookup catalogItem = QuarkusTransaction.requiringNew().call(() ->
                entityRegistryService.lookup("module:catalog.CatalogItem").orElseThrow());
        assertEquals("catalog", catalogItem.moduleKey());
        assertEquals("catalog_items", catalogItem.table());
        assertEquals("public", catalogItem.schemaDefinition().path("schema").asText());
        assertTrue(all.stream().anyMatch(entry -> "inventory".equals(entry.moduleKey())));
        assertTrue(all.stream().anyMatch(entry -> "workflow".equals(entry.moduleKey())));
        assertTrue(all.stream().anyMatch(entry -> "TenantModule".equals(entry.entityName())));
    }

    @Test
    @DisplayName("GET /api/v1/modules and ui-manifest expose only ACTIVE modules with static entries")
    void tenantModuleDiscoveryAndUiManifest() {
        given()
            .header("Authorization", adminToken)
        .when()
            .get("/api/v1/modules")
        .then()
            .statusCode(200)
            .body("success", equalTo(true))
            .body("code", equalTo("MODULE_LIST_SUCCESS"))
            .body("data.items.size()", equalTo(10))
            .body("data.items.module_key", hasItems("catalog", "org-structure", "employee", "form",
                    "workflow", "attendance", "document-template", "in-app-notification",
                    "office-webapp", "inventory"))
            .body("data.items.find { it.module_key == 'inventory' }.enabled", equalTo(true));

        given()
            .header("Authorization", adminToken)
            .queryParam("platform", "desktop")
        .when()
            .get("/api/v1/modules/ui-manifest")
        .then()
            .statusCode(200)
            .body("code", equalTo("MODULE_UI_MANIFEST_SUCCESS"))
            .body("data.contract_version", equalTo("1.0"))
            .body("data.modules.size()", equalTo(10))
            .body("data.modules.find { it.module_key == 'catalog' }.entry", equalTo("/modules/catalog/main.js"))
            .body("data.screens.size()", greaterThanOrEqualTo(10))
            .body("data.screens.route", hasItem("/apps/inventory"))
            .body("data.screens.find { it.module_key == 'org-structure' }.route",
                    equalTo("/apps/org-structure"))
            .body("data.screens.find { it.module_key == 'office-webapp' }.route",
                    equalTo("/apps/office-webapp"))
            .body("data.slots.slot_code", hasItems("core.layout.header.actions",
                    "core.layout.user-menu.items"))
            .body("data.slots.find { it.slot_code == 'core.layout.header.actions' }.contributions"
                    + ".contribution_id", hasItem("notification-bell"))
            .header("Cache-Control", not(emptyOrNullString()));
    }

    @Test
    @DisplayName("Module toggle validates dependencies and gates module endpoints fail-closed")
    void moduleToggleAndAccessGate() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        Tenant bare = S2IamFixtures.createTenantTx("mod-bare-" + suffix);
        S2IamFixtures.Person bareAdmin = S2IamFixtures.createUserTx(
                bare.id, "mod-bare-" + suffix + "@example.com", "Bare Admin");
        String bareToken = S2IamFixtures.bearer(jwtTokenService, sessionManager, bareAdmin, "TENANT_ADMIN");

        given()
            .header("Authorization", bareToken)
            .contentType(ContentType.JSON)
            .body(Map.of("status", "ACTIVE"))
        .when()
            .put("/api/v1/tenant/modules/employee")
        .then()
            .statusCode(409)
            .body("code", equalTo("MODULE_DEPENDENCY_NOT_ENABLED"))
            .body("params.module", equalTo("employee"))
            .body("params.missing", hasItems("catalog", "org-structure", "workflow"))
            .body("errors[0].params.module", equalTo("employee"));

        given()
            .header("Authorization", bareToken)
            .contentType(ContentType.JSON)
            .body(Map.of("status", "ACTIVE"))
        .when()
            .put("/api/v1/tenant/modules/catalog")
        .then()
            .statusCode(200)
            .body("code", equalTo("MODULE_ENABLED_SUCCESS"))
            .body("data.status", equalTo("ACTIVE"));

        given()
            .header("Authorization", adminToken)
            .contentType(ContentType.JSON)
            .body(Map.of("status", "INACTIVE"))
        .when()
            .put("/api/v1/tenant/modules/inventory")
        .then()
            .statusCode(200)
            .body("code", equalTo("MODULE_DISABLED_SUCCESS"))
            .body("data.previous_status", equalTo("ACTIVE"))
            .body("data.status", equalTo("INACTIVE"));

        given()
            .header("Authorization", adminToken)
            .contentType(ContentType.JSON)
            .body(Map.of("status", "INACTIVE"))
        .when()
            .put("/api/v1/tenant/modules/catalog")
        .then()
            .statusCode(409)
            .body("code", equalTo("MODULE_DEPENDENCY_CONFLICT"))
            .body("params.module", equalTo("catalog"))
            .body("params.dependents", hasItems("employee", "form", "attendance", "document-template"))
            .body("errors[0].params.module", equalTo("catalog"));

        given()
            .header("Authorization", adminToken)
        .when()
            .get("/api/v1/inventory/warehouses")
        .then()
            .statusCode(403)
            .body("success", equalTo(false))
            .body("code", equalTo("MODULE_DISABLED_FOR_TENANT"))
            .body("params.module", equalTo("inventory"))
            .body("errors[0].params.module", equalTo("inventory"));

        given()
            .header("Authorization", adminToken)
            .contentType(ContentType.JSON)
            .body(Map.of("status", "ACTIVE"))
        .when()
            .put("/api/v1/tenant/modules/inventory")
        .then()
            .statusCode(200)
            .body("code", equalTo("MODULE_ENABLED_SUCCESS"));

        given()
            .header("Authorization", adminToken)
        .when()
            .get("/api/v1/inventory/warehouses")
        .then()
            .statusCode(200)
            .body("code", equalTo("INV_WAREHOUSE_LIST_SUCCESS"));
    }

    @Test
    @DisplayName("POST /api/v1/public/session/form issues a 15-minute PUBLIC_SURFACE token for active tenant+module")
    void publicFormSessionIssued() {
        given()
            .contentType(ContentType.JSON)
            .body(Map.of("tenant_slug", tenant.slug, "form_slug", "survey"))
        .when()
            .post("/api/v1/public/session/form")
        .then()
            .statusCode(200)
            .body("code", equalTo("PUBLIC_SESSION_ISSUED"))
            .body("params.expires_in_seconds", equalTo(900))
            .body("data.token", not(emptyOrNullString()))
            .body("data.token_type", equalTo("Bearer"))
            .body("data.expires_in_seconds", equalTo(900))
            .body("data.module_key", equalTo("form"))
            .body("data.scope_ref", equalTo("survey"));
    }
}
