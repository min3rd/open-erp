package com.vn9melody.openerp.core.module;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.emptyOrNullString;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vn9melody.openerp.core.security.JwtTokenService;
import com.vn9melody.openerp.core.security.SessionManager;
import com.vn9melody.openerp.core.security.TenantGucTransaction;
import com.vn9melody.openerp.core.tenancy.TenantJpaContext;
import com.vn9melody.openerp.modules.iam.model.Tenant;
import com.vn9melody.openerp.support.S2IamFixtures;
import com.vn9melody.openerp.support.S2IamTestProfile;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.TestProfile;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Sprint 22 regression fixes for BUG-690 (form publish), BUG-691 (workflow
 * publish), BUG-692 (employee update), BUG-693 (catalog item versioned update)
 * and BUG-694..697 (employee list/config queries) on real PostgreSQL + Redis.
 */
@QuarkusTest
@TestProfile(S2IamTestProfile.class)
class S22BugFixIntegrationTest {

    @Inject
    TenantModuleService tenantModuleService;

    @Inject
    JwtTokenService jwtTokenService;

    @Inject
    SessionManager sessionManager;

    @Inject
    TenantGucTransaction tenantGucTransaction;

    @Inject
    EntityManager entityManager;

    private Tenant tenant;
    private S2IamFixtures.Person admin;
    private String adminToken;
    private String suffix;

    @BeforeEach
    void setUp() {
        suffix = UUID.randomUUID().toString().substring(0, 8);
        tenant = S2IamFixtures.createTenantTx("s22fix-" + suffix);
        admin = S2IamFixtures.createUserTx(
                tenant.id, "s22fix-" + suffix + "@example.com", "S22 Fix Admin");
        tenantModuleService.enableDefaults(tenant.id);
        adminToken = S2IamFixtures.bearer(jwtTokenService, sessionManager, admin, "TENANT_ADMIN");
    }

    @AfterEach
    void cleanUp() {
        QuarkusTransaction.requiringNew().run(S2IamFixtures::cleanup);
    }

    @Test
    @DisplayName("BUG-690: form publish persists PUBLISHED and public view returns 200")
    void formPublishPersists() {
        String slug = "s22fix-form-" + suffix;
        Map<String, Object> document = Map.of(
                "layout", Map.of("mode", "SECTION", "columns", 1),
                "items", List.of(
                        Map.of("type", "SHORT_TEXT", "ref", "note", "label", "Note",
                                "required", false)));

        Response created = given()
                .header("Authorization", adminToken)
                .contentType(ContentType.JSON)
                .body(Map.of(
                        "slug", slug,
                        "title", "S22 Fix Form",
                        "description", "Regression form",
                        "document", document))
                .when()
                .post("/api/v1/form/forms")
                .then()
                .statusCode(200)
                .body("code", equalTo("FORM_CREATED"))
                .body("data.publish_status", equalTo("DRAFT"))
                .extract().response();
        String formId = created.path("data.id");
        assertNotNull(formId);

        given()
                .header("Authorization", adminToken)
                .contentType(ContentType.JSON)
                .when()
                .post("/api/v1/form/forms/" + formId + "/publish")
                .then()
                .statusCode(200)
                .body("code", equalTo("FORM_PUBLISHED"))
                .body("data.publish_status", equalTo("PUBLISHED"));

        given()
                .header("Authorization", adminToken)
                .when()
                .get("/api/v1/form/forms/" + formId)
                .then()
                .statusCode(200)
                .body("data.publish_status", equalTo("PUBLISHED"));

        assertEquals("PUBLISHED", scalar(
                "SELECT publish_status FROM plg_form_definitions WHERE id = ?1 AND tenant_id = ?2",
                UUID.fromString(formId), tenant.id));

        String token = given()
                .contentType(ContentType.JSON)
                .body(Map.of("tenant_slug", tenant.slug, "form_slug", slug))
                .when()
                .post("/api/v1/public/session/form")
                .then()
                .statusCode(200)
                .body("code", equalTo("PUBLIC_SESSION_ISSUED"))
                .extract().jsonPath().getString("data.token");
        assertNotNull(token);

        given()
                .header("Authorization", "Bearer " + token)
                .when()
                .get("/api/v1/form/public/forms/" + slug)
                .then()
                .statusCode(200)
                .body("code", equalTo("FORM_PUBLIC_VIEW_SUCCESS"))
                .body("data.slug", equalTo(slug));
    }

    @Test
    @DisplayName("BUG-691: workflow publish persists PUBLISHED and republish is rejected")
    void workflowPublishPersists() {
        String key = "s22fix-flow-" + suffix;
        Map<String, Object> document = Map.of("nodes", List.of(
                Map.of("id", "start", "type", "START", "next", "end"),
                Map.of("id", "end", "type", "END", "outcome", "APPROVED")));

        Response created = given()
                .header("Authorization", adminToken)
                .contentType(ContentType.JSON)
                .body(Map.of("key", key, "document", document))
                .when()
                .post("/api/v1/workflow/definitions")
                .then()
                .statusCode(200)
                .body("code", equalTo("WORKFLOW_DEFINITION_CREATED"))
                .body("data.status", equalTo("DRAFT"))
                .extract().response();
        String definitionId = created.path("data.id");
        assertNotNull(definitionId);

        given()
                .header("Authorization", adminToken)
                .contentType(ContentType.JSON)
                .when()
                .post("/api/v1/workflow/definitions/" + definitionId + "/publish")
                .then()
                .statusCode(200)
                .body("code", equalTo("WORKFLOW_PUBLISHED"))
                .body("data.status", equalTo("PUBLISHED"))
                .body("data.published_at", not(emptyOrNullString()));

        given()
                .header("Authorization", adminToken)
                .when()
                .get("/api/v1/workflow/definitions/" + definitionId)
                .then()
                .statusCode(200)
                .body("data.status", equalTo("PUBLISHED"));

        assertEquals("PUBLISHED", scalar(
                "SELECT status FROM plg_workflow_definitions WHERE id = ?1 AND tenant_id = ?2",
                UUID.fromString(definitionId), tenant.id));
        assertNotNull(scalar(
                "SELECT published_at FROM plg_workflow_definitions WHERE id = ?1 AND tenant_id = ?2",
                UUID.fromString(definitionId), tenant.id));

        given()
                .header("Authorization", adminToken)
                .contentType(ContentType.JSON)
                .when()
                .post("/api/v1/workflow/definitions/" + definitionId + "/publish")
                .then()
                .statusCode(409)
                .body("success", equalTo(false))
                .body("code", equalTo("WORKFLOW_DEFINITION_INVALID"));

        assertEquals("PUBLISHED", scalar(
                "SELECT status FROM plg_workflow_definitions WHERE id = ?1 AND tenant_id = ?2",
                UUID.fromString(definitionId), tenant.id));
    }

    @Test
    @DisplayName("BUG-692/694/695/696/697: employee update persists, lists/config return 200 and field config saves")
    void employeeUpdateAndListsPersist() {
        String code = "S22FIX-" + suffix.toUpperCase(Locale.ROOT);
        Response created = given()
                .header("Authorization", adminToken)
                .contentType(ContentType.JSON)
                .body(Map.of(
                        "employee_code", code,
                        "full_name", "S22 Fix Employee",
                        "status", "ACTIVE",
                        "employee_type", "EMPLOYEE",
                        "work_email", "s22fix-" + suffix + "@example.com",
                        "phone", "0900000000"))
                .when()
                .post("/api/v1/employee/employees")
                .then()
                .statusCode(200)
                .body("code", equalTo("EMPLOYEE_CREATED"))
                .extract().response();
        String employeeId = created.path("data.id");
        assertNotNull(employeeId);

        given()
                .header("Authorization", adminToken)
                .contentType(ContentType.JSON)
                .body(Map.of("full_name", "S22 Fix Employee Updated"))
                .when()
                .put("/api/v1/employee/employees/" + employeeId)
                .then()
                .statusCode(200)
                .body("code", equalTo("EMPLOYEE_UPDATED"))
                .body("data.full_name", equalTo("S22 Fix Employee Updated"));

        given()
                .header("Authorization", adminToken)
                .when()
                .get("/api/v1/employee/employees/" + employeeId)
                .then()
                .statusCode(200)
                .body("data.full_name", equalTo("S22 Fix Employee Updated"));

        assertEquals("S22 Fix Employee Updated", scalar(
                "SELECT full_name FROM plg_employee_profiles WHERE id = ?1 AND tenant_id = ?2",
                UUID.fromString(employeeId), tenant.id));

        // BUG-694: campaigns list (create one row so created_at ordering is exercised).
        given()
                .header("Authorization", adminToken)
                .contentType(ContentType.JSON)
                .body(Map.of("name", "S22 Fix Campaign", "filter", Map.of(), "status", "DRAFT"))
                .when()
                .post("/api/v1/employee/campaigns")
                .then()
                .statusCode(200)
                .body("code", equalTo("EMPLOYEE_CAMPAIGN_CREATED"));
        given()
                .header("Authorization", adminToken)
                .queryParam("page", 0).queryParam("size", 10)
                .when()
                .get("/api/v1/employee/campaigns")
                .then()
                .statusCode(200)
                .body("success", equalTo(true))
                .body("code", equalTo("EMPLOYEE_CAMPAIGN_LIST_SUCCESS"))
                .body("data.items.name", hasItem("S22 Fix Campaign"))
                .body("data.items.created_at", hasItem(not(emptyOrNullString())));

        // BUG-695: onboarding invites list.
        given()
                .header("Authorization", adminToken)
                .queryParam("page", 0).queryParam("size", 10)
                .when()
                .get("/api/v1/employee/onboarding-invites")
                .then()
                .statusCode(200)
                .body("success", equalTo(true))
                .body("code", equalTo("EMPLOYEE_ONBOARDING_INVITE_LIST_SUCCESS"));

        // BUG-696: privacy requests list (create one row through the API).
        given()
                .header("Authorization", adminToken)
                .contentType(ContentType.JSON)
                .body(Map.of(
                        "employee_id", employeeId,
                        "request_type", "ACCESS",
                        "payload", Map.of()))
                .when()
                .post("/api/v1/employee/privacy/requests")
                .then()
                .statusCode(200)
                .body("code", equalTo("EMPLOYEE_PRIVACY_REQUEST_CREATED"));
        given()
                .header("Authorization", adminToken)
                .queryParam("page", 0).queryParam("size", 10)
                .when()
                .get("/api/v1/employee/privacy/requests")
                .then()
                .statusCode(200)
                .body("success", equalTo(true))
                .body("code", equalTo("EMPLOYEE_PRIVACY_REQUEST_LIST_SUCCESS"))
                .body("data.items.created_at", hasItem(not(emptyOrNullString())));

        // BUG-697: field config list + composite-key insert/update (no surrogate id column).
        given()
                .header("Authorization", adminToken)
                .when()
                .get("/api/v1/employee/config/fields")
                .then()
                .statusCode(200)
                .body("success", equalTo(true))
                .body("code", equalTo("EMPLOYEE_FIELD_CONFIG_LIST_SUCCESS"));

        given()
                .header("Authorization", adminToken)
                .contentType(ContentType.JSON)
                .body(List.of(Map.of(
                        "field_key", "phone",
                        "editable_by_employee", true,
                        "requires_approval", false,
                        "sort_order", 7)))
                .when()
                .put("/api/v1/employee/config/fields")
                .then()
                .statusCode(200)
                .body("code", equalTo("EMPLOYEE_FIELD_CONFIG_UPDATED"))
                .body("data.items.find { it.field_key == 'phone' }.sort_order", equalTo(7))
                .body("data.items.find { it.field_key == 'phone' }.editable_by_employee",
                        equalTo(true));

        Response updated = given()
                .header("Authorization", adminToken)
                .contentType(ContentType.JSON)
                .body(List.of(Map.of(
                        "field_key", "phone",
                        "editable_by_employee", false,
                        "requires_approval", true,
                        "sort_order", 9)))
                .when()
                .put("/api/v1/employee/config/fields")
                .then()
                .statusCode(200)
                .body("code", equalTo("EMPLOYEE_FIELD_CONFIG_UPDATED"))
                .body("data.items.find { it.field_key == 'phone' }.sort_order", equalTo(9))
                .body("data.items.find { it.field_key == 'phone' }.requires_approval", equalTo(true))
                .extract().response();
        assertNotNull(updated.path("data.items"));

        assertEquals(1L, longScalar(
                "SELECT count(*) FROM plg_employee_field_config WHERE tenant_id = ?1 AND field_key = 'phone'",
                tenant.id));
        assertEquals(9, ((Number) scalar(
                "SELECT sort_order FROM plg_employee_field_config WHERE tenant_id = ?1 AND field_key = 'phone'",
                tenant.id)).intValue());
        assertEquals(Boolean.TRUE, scalar(
                "SELECT requires_approval FROM plg_employee_field_config WHERE tenant_id = ?1 AND field_key = 'phone'",
                tenant.id));
    }

    @Test
    @DisplayName("BUG-693: catalog item PUT closes old version and creates active version 2")
    void catalogItemUpdateVersioned() {
        String typeCode = "S22FIX_" + suffix.toUpperCase(Locale.ROOT);
        String itemCode = "ITEM-" + suffix.toUpperCase(Locale.ROOT);
        Map<String, Object> typeBody = new LinkedHashMap<>();
        typeBody.put("code", typeCode);
        typeBody.put("name_key", "S22FIX_TYPE_NAME");
        typeBody.put("description_key", "S22FIX_TYPE_DESC");
        typeBody.put("hierarchy_mode", "FLAT");
        typeBody.put("allowed_relations", List.of());
        typeBody.put("allowed_parent_types", List.of());
        typeBody.put("max_depth", 1);
        typeBody.put("min_parents", 0);
        typeBody.put("allow_free_text", true);
        typeBody.put("versioned", false);
        typeBody.put("effective_dated", false);
        typeBody.put("attributes_schema", Map.of());
        typeBody.put("status", "ACTIVE");

        Response typeCreated = given()
                .header("Authorization", adminToken)
                .contentType(ContentType.JSON)
                .body(typeBody)
                .when()
                .post("/api/v1/catalog/types")
                .then()
                .statusCode(201)
                .body("code", equalTo("CATALOG_TYPE_CREATED_SUCCESS"))
                .extract().response();
        assertNotNull(typeCreated.path("data.id"));

        Map<String, Object> itemBody = new LinkedHashMap<>();
        itemBody.put("code", itemCode);
        itemBody.put("name", "Old catalog name");
        itemBody.put("description", "Regression item");
        itemBody.put("attributes", Map.of());
        itemBody.put("sort_order", 1);
        itemBody.put("status", "ACTIVE");

        Response itemCreated = given()
                .header("Authorization", adminToken)
                .contentType(ContentType.JSON)
                .body(itemBody)
                .when()
                .post("/api/v1/catalog/types/" + typeCode + "/items")
                .then()
                .statusCode(201)
                .body("code", equalTo("CATALOG_ITEM_CREATED_SUCCESS"))
                .body("data.version", equalTo(1))
                .body("data.status", equalTo("ACTIVE"))
                .extract().response();
        String oldId = itemCreated.path("data.id");
        assertNotNull(oldId);

        Response updated = given()
                .header("Authorization", adminToken)
                .contentType(ContentType.JSON)
                .body(Map.of("name", "Updated catalog name"))
                .when()
                .put("/api/v1/catalog/items/" + oldId)
                .then()
                .statusCode(200)
                .body("code", equalTo("CATALOG_ITEM_UPDATED_SUCCESS"))
                .body("data.name", equalTo("Updated catalog name"))
                .body("data.version", equalTo(2))
                .body("data.status", equalTo("ACTIVE"))
                .extract().response();
        String newId = updated.path("data.id");
        assertNotNull(newId);
        assertNotEquals(oldId, newId);

        given()
                .header("Authorization", adminToken)
                .when()
                .get("/api/v1/catalog/items/" + newId)
                .then()
                .statusCode(200)
                .body("data.name", equalTo("Updated catalog name"))
                .body("data.version", equalTo(2));

        // Old version closed (valid_to set), new version active/open.
        assertNotNull(scalar(
                "SELECT valid_to FROM catalog_items WHERE id = ?1 AND tenant_id = ?2",
                UUID.fromString(oldId), tenant.id));
        assertEquals(Boolean.TRUE, scalar(
                "SELECT valid_to IS NULL FROM catalog_items WHERE id = ?1 AND tenant_id = ?2",
                UUID.fromString(newId), tenant.id));
        assertEquals("Updated catalog name", scalar(
                "SELECT name FROM catalog_items WHERE id = ?1 AND tenant_id = ?2",
                UUID.fromString(newId), tenant.id));
        assertEquals(2L, longScalar(
                "SELECT count(*) FROM catalog_items WHERE tenant_id = ?1 AND type_id = ?2 AND code = ?3",
                tenant.id, UUID.fromString(typeCreated.path("data.id")), itemCode));
    }

    private Object scalar(String sql, Object... params) {
        return inTenant(() -> {
            var query = entityManager.createNativeQuery(sql);
            for (int i = 0; i < params.length; i++) {
                query.setParameter(i + 1, params[i]);
            }
            return query.getSingleResult();
        });
    }

    private long longScalar(String sql, Object... params) {
        Object value = scalar(sql, params);
        return value instanceof Number number ? number.longValue() : 0L;
    }

    private <T> T inTenant(TenantGucTransaction.TenantAction<T> action) {
        return TenantJpaContext.withTenant(tenant.id, () -> {
            try {
                return tenantGucTransaction.execute(tenant.id, action);
            } catch (RuntimeException e) {
                throw e;
            } catch (Exception e) {
                throw new IllegalStateException(e);
            }
        });
    }
}
