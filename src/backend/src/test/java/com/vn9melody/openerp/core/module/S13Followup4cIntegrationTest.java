package com.vn9melody.openerp.core.module;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vn9melody.openerp.core.security.JwtTokenService;
import com.vn9melody.openerp.core.security.SessionManager;
import com.vn9melody.openerp.modules.iam.model.Tenant;
import com.vn9melody.openerp.support.S2IamFixtures;
import com.vn9melody.openerp.support.S2IamTestProfile;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.TestProfile;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import jakarta.inject.Inject;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Sprint 13 follow-up 4C integration proof on real PostgreSQL 16 + Redis:
 * BUG-795 (document-template API snake_case contract, row ids and data-source
 * path) and BUG-797 (employee documents list returns 200 with mapped
 * created_at instead of failing JPQL property resolution).
 */
@QuarkusTest
@TestProfile(S2IamTestProfile.class)
class S13Followup4cIntegrationTest {

    @Inject
    TenantModuleService tenantModuleService;

    @Inject
    JwtTokenService jwtTokenService;

    @Inject
    SessionManager sessionManager;

    private Tenant tenant;
    private String adminToken;
    private String suffix;

    @BeforeEach
    void setUp() {
        suffix = UUID.randomUUID().toString().substring(0, 8);
        tenant = S2IamFixtures.createTenantTx("s13fix-" + suffix);
        S2IamFixtures.Person admin = S2IamFixtures.createUserTx(
                tenant.id, "s13fix-" + suffix + "@example.com", "S13 Fix Admin");
        tenantModuleService.enableDefaults(tenant.id);
        adminToken = S2IamFixtures.bearer(jwtTokenService, sessionManager, admin, "TENANT_ADMIN");
    }

    @AfterEach
    void cleanUp() {
        QuarkusTransaction.requiringNew().run(S2IamFixtures::cleanup);
    }

    @Test
    @DisplayName("BUG-795: doctpl templates use snake_case, expose template/version ids and data-sources return 200")
    void doctplTemplatesUseSnakeCaseContract() {
        String code = ("S13TPL" + suffix).toUpperCase(Locale.ROOT);
        Response created = given()
                .header("Authorization", adminToken)
                .contentType(ContentType.JSON)
                .body(Map.of(
                        "template_code", code,
                        "name", "S13 Template " + suffix,
                        "module_code", "custom",
                        "entity_type", "custom_record",
                        "scope_level", "TENANT",
                        "designer_mode", "VISUAL_PRINT",
                        "paper_preset", "A4",
                        "lang", "vi"))
                .when()
                .post("/api/v1/doctpl/templates")
                .then()
                .statusCode(201)
                .body("success", equalTo(true))
                .body("code", equalTo("DOCTPL_TEMPLATE_CREATED"))
                .body("data.summary.template_id", notNullValue())
                .body("data.summary.template_code", equalTo(code))
                .body("data.summary.active_version_id", notNullValue())
                .body("data.versions[0].version_id", notNullValue())
                .extract().response();

        String createdBody = created.asString();
        assertTrue(createdBody.contains("\"template_id\""), "snake_case template_id expected");
        assertFalse(createdBody.contains("\"templateId\""), "camelCase templateId must not be exposed");

        String templateId = created.path("data.summary.template_id");
        String versionId = created.path("data.summary.active_version_id");
        assertNotNull(templateId);
        assertNotNull(versionId);

        Response list = given()
                .header("Authorization", adminToken)
                .queryParam("size", 5)
                .when()
                .get("/api/v1/doctpl/templates")
                .then()
                .statusCode(200)
                .body("success", equalTo(true))
                .body("code", equalTo("DOCTPL_TEMPLATE_LIST_SUCCESS"))
                .body("data.items.find { it.template_id == '" + templateId + "' }.template_code",
                        equalTo(code))
                .body("data.items.find { it.template_id == '" + templateId + "' }.active_version_id",
                        equalTo(versionId))
                .body("data.items.find { it.template_id == '" + templateId + "' }.templateId", nullValue())
                .extract().response();
        String listBody = list.asString();
        assertTrue(listBody.contains("\"template_id\""));
        assertFalse(listBody.contains("\"templateId\""));

        given()
                .header("Authorization", adminToken)
                .when()
                .get("/api/v1/doctpl/templates/" + templateId)
                .then()
                .statusCode(200)
                .body("data.summary.template_id", equalTo(templateId))
                .body("data.versions[0].version_id", equalTo(versionId))
                .body("data.versions[0].version_status", equalTo("DRAFT"));

        given()
                .header("Authorization", adminToken)
                .queryParam("size", 200)
                .when()
                .get("/api/v1/doctpl/templates/" + templateId + "/versions/" + versionId + "/data-sources")
                .then()
                .statusCode(200)
                .body("success", equalTo(true))
                .body("code", equalTo("DOCTPL_DATA_SOURCE_LIST_SUCCESS"))
                .body("data.items.size()", equalTo(0));
    }

    @Test
    @DisplayName("BUG-797: employee documents list returns 200 (empty before upload, persisted row after create)")
    void employeeDocumentsListReturns200() {
        String code = "S13DOC-" + suffix.toUpperCase(Locale.ROOT);
        Response createdEmployee = given()
                .header("Authorization", adminToken)
                .contentType(ContentType.JSON)
                .body(Map.of(
                        "employee_code", code,
                        "full_name", "S13 Documents Employee",
                        "status", "ACTIVE",
                        "employee_type", "EMPLOYEE",
                        "work_email", "s13doc-" + suffix + "@example.com",
                        "phone", "0900000000"))
                .when()
                .post("/api/v1/employee/employees")
                .then()
                .statusCode(200)
                .body("code", equalTo("EMPLOYEE_CREATED"))
                .extract().response();
        String employeeId = createdEmployee.path("data.id");
        assertNotNull(employeeId);

        given()
                .header("Authorization", adminToken)
                .when()
                .get("/api/v1/employee/employees/" + employeeId + "/documents")
                .then()
                .statusCode(200)
                .body("success", equalTo(true))
                .body("code", equalTo("EMPLOYEE_DOCUMENT_LIST_SUCCESS"))
                .body("data.items.size()", equalTo(0));

        Response createdDocument = given()
                .header("Authorization", adminToken)
                .contentType(ContentType.JSON)
                .body(Map.of(
                        "document_type", "CONTRACT",
                        "file_name", "s13-contract.pdf",
                        "mime_type", "application/pdf",
                        "size_bytes", 1024,
                        "checksum", "a".repeat(64),
                        "storage_key", "s13/" + suffix + "/s13-contract.pdf"))
                .when()
                .post("/api/v1/employee/employees/" + employeeId + "/documents")
                .then()
                .statusCode(200)
                .body("code", equalTo("EMPLOYEE_DOCUMENT_CREATED"))
                .body("data.document_type", equalTo("CONTRACT"))
                .body("data.employee_id", equalTo(employeeId))
                .extract().response();
        String documentId = createdDocument.path("data.id");
        assertNotNull(documentId);

        given()
                .header("Authorization", adminToken)
                .when()
                .get("/api/v1/employee/employees/" + employeeId + "/documents")
                .then()
                .statusCode(200)
                .body("code", equalTo("EMPLOYEE_DOCUMENT_LIST_SUCCESS"))
                .body("data.items.size()", equalTo(1))
                .body("data.items[0].id", equalTo(documentId))
                .body("data.items[0].document_type", equalTo("CONTRACT"))
                .body("data.items[0].created_at", notNullValue());
    }
}
