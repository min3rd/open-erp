package com.vn9melody.openerp.core.publicapi;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.emptyOrNullString;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vn9melody.openerp.core.module.ModuleKey;
import com.vn9melody.openerp.core.module.TenantModuleService;
import com.vn9melody.openerp.core.security.TenantGucTransaction;
import com.vn9melody.openerp.core.tenancy.TenantJpaContext;
import com.vn9melody.openerp.modules.iam.model.Tenant;
import com.vn9melody.openerp.support.S2IamFixtures;
import com.vn9melody.openerp.support.S2IamTestProfile;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.redis.datasource.RedisDataSource;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.TestProfile;
import io.restassured.http.ContentType;
import io.smallrye.jwt.build.Jwt;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.Base64;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Sprint 22 / W6 public surface flows on real PostgreSQL 16 + Redis
 * (DES-API-S22-001 §7.1–§7.3; AC-S22-05, AC-S22-09): PUBLIC_SURFACE session
 * issuance, scope_ref enforcement, module toggle fail-closed, kiosk, public
 * document verify and rate limit.
 */
@QuarkusTest
@TestProfile(S2IamTestProfile.class)
class PublicSurfaceFlowIntegrationTest {

    private static final String DOCTPL_VERIFY_SECRET = "openerp-doctpl-dev-qr-verify-secret";

    @Inject
    TenantGucTransaction tenantGucTransaction;

    @Inject
    TenantModuleService tenantModuleService;

    @Inject
    EntityManager entityManager;

    @Inject
    RedisDataSource redis;

    @ConfigProperty(name = "mp.jwt.verify.issuer")
    String issuer;

    private Tenant tenant;
    private String suffix;

    @BeforeEach
    void setUp() {
        suffix = UUID.randomUUID().toString().substring(0, 8);
        tenant = S2IamFixtures.createTenantTx("w6-public-" + suffix);
        S2IamFixtures.createUserTx(tenant.id, "w6-public-" + suffix + "@example.com", "S22 Public Admin");
        tenantModuleService.enableDefaults(tenant.id);
    }

    @AfterEach
    void cleanUp() {
        QuarkusTransaction.requiringNew().run(S2IamFixtures::cleanup);
    }

    @Test
    @DisplayName("form public session/view/submit + scope_ref + invalid/expired token + inactive module")
    void formPublicSessionScopeAndModuleGate() {
        String formSlug = "s22-public-" + suffix;
        String otherSlug = "s22-other-" + suffix;
        UUID formId = UUID.randomUUID();
        UUID otherFormId = UUID.randomUUID();
        inTenant(() -> {
            insertPublishedForm(formId, formSlug);
            insertPublishedForm(otherFormId, otherSlug);
            return null;
        });

        String token = issueFormToken(tenant.slug, formSlug);
        assertNotNull(token);

        given()
                .header("Authorization", "Bearer " + token)
                .when()
                .get("/api/v1/form/public/forms/" + formSlug)
                .then()
                .statusCode(200)
                .body("success", equalTo(true))
                .body("code", equalTo("FORM_PUBLIC_VIEW_SUCCESS"))
                .body("data.slug", equalTo(formSlug));

        // Token scoped to another form slug must be rejected.
        given()
                .header("Authorization", "Bearer " + token)
                .when()
                .get("/api/v1/form/public/forms/" + otherSlug)
                .then()
                .statusCode(403)
                .body("code", equalTo("PUBLIC_SURFACE_SCOPE_FORBIDDEN"));

        // Invalid token -> 401.
        given()
                .header("Authorization", "Bearer not-a-valid-jwt")
                .when()
                .get("/api/v1/form/public/forms/" + formSlug)
                .then()
                .statusCode(401);

        // Expired PUBLIC_SURFACE token -> 401.
        String expired = Jwt.issuer(issuer)
                .subject("public-session:expired-" + suffix)
                .claim("jti", UUID.randomUUID().toString())
                .claim("type", "PUBLIC_SURFACE")
                .claim("tenant_id", tenant.id.toString())
                .claim("module_key", "form")
                .claim("scope_ref", formSlug)
                .expiresIn(Duration.ofSeconds(1))
                .sign();
        sleep(2100);
        given()
                .header("Authorization", "Bearer " + expired)
                .when()
                .get("/api/v1/form/public/forms/" + formSlug)
                .then()
                .statusCode(401);

        // Submit using the public token (in-process response + event publish).
        given()
                .header("Authorization", "Bearer " + token)
                .contentType(ContentType.JSON)
                .body(Map.of("idempotency_key", "w6-submit-" + suffix,
                        "answers", Map.of("note", "public submit"),
                        "responder_email", "public-" + suffix + "@example.com"))
                .when()
                .post("/api/v1/form/public/forms/" + formSlug + "/responses")
                .then()
                .statusCode(200)
                .body("success", equalTo(true))
                .body("code", equalTo("FORM_PUBLIC_SUBMIT_SUCCESS"))
                .body("data.id", not(emptyOrNullString()));

        // Form module INACTIVE: new session -> 404 PUBLIC_MODULE_TARGET_NOT_AVAILABLE,
        // existing public token on module API -> 403 MODULE_DISABLED_FOR_TENANT.
        setModuleStatus("form", "INACTIVE");
        try {
            given()
                    .contentType(ContentType.JSON)
                    .body(Map.of("tenant_slug", tenant.slug, "form_slug", formSlug))
                    .when()
                    .post("/api/v1/public/session/form")
                    .then()
                    .statusCode(404)
                    .body("code", equalTo("PUBLIC_MODULE_TARGET_NOT_AVAILABLE"));

            given()
                    .header("Authorization", "Bearer " + token)
                    .when()
                    .get("/api/v1/form/public/forms/" + formSlug)
                    .then()
                    .statusCode(403)
                    .body("code", equalTo("MODULE_DISABLED_FOR_TENANT"));
        } finally {
            setModuleStatus("form", "ACTIVE");
        }
    }

    @Test
    @DisplayName("kiosk public session issues scoped token; kiosk API enforces scope and reads org directory port")
    void kioskPublicFlow() {
        String deviceCode = "KIOSK-S22-" + suffix;
        String deviceToken = "dev-token-" + suffix;
        String employeeCode = "KEMP-" + suffix;
        String employeeName = "Le Van Kiosk " + suffix;
        String departmentName = "Phòng Kiosk " + suffix;
        UUID branchId = UUID.randomUUID();
        UUID departmentId = UUID.randomUUID();
        UUID employeeId = UUID.randomUUID();
        UUID deviceId = UUID.randomUUID();
        String salt = "s22salt" + suffix;
        String secretHash = salt + "$" + sha256Hex(salt + ":" + deviceToken);

        inTenant(() -> {
            entityManager.createNativeQuery(
                    "INSERT INTO plg_organization_branches (id, tenant_id, code, name, is_default, status) "
                            + "VALUES (?1, ?2, ?3, ?4, TRUE, 'ACTIVE')")
                    .setParameter(1, branchId)
                    .setParameter(2, tenant.id)
                    .setParameter(3, "KBR-" + suffix)
                    .setParameter(4, "Chi nhánh Kiosk " + suffix)
                    .executeUpdate();
            entityManager.createNativeQuery(
                    "INSERT INTO plg_organization_departments (id, tenant_id, branch_id, code, name, status) "
                            + "VALUES (?1, ?2, ?3, ?4, ?5, 'ACTIVE')")
                    .setParameter(1, departmentId)
                    .setParameter(2, tenant.id)
                    .setParameter(3, branchId)
                    .setParameter(4, "KDP-" + suffix)
                    .setParameter(5, departmentName)
                    .executeUpdate();
            entityManager.createNativeQuery(
                    "INSERT INTO plg_employee_profiles (id, tenant_id, employee_code, status, employee_type, full_name) "
                            + "VALUES (?1, ?2, ?3, 'ACTIVE', 'EMPLOYEE', ?4)")
                    .setParameter(1, employeeId)
                    .setParameter(2, tenant.id)
                    .setParameter(3, employeeCode)
                    .setParameter(4, employeeName)
                    .executeUpdate();
            entityManager.createNativeQuery(
                    "INSERT INTO plg_employee_assignments (id, tenant_id, employee_id, branch_id, department_id, "
                            + "job_title, is_primary, valid_from, status) "
                            + "VALUES (?1, ?2, ?3, ?4, ?5, 'Staff', TRUE, CURRENT_DATE, 'ACTIVE')")
                    .setParameter(1, UUID.randomUUID())
                    .setParameter(2, tenant.id)
                    .setParameter(3, employeeId)
                    .setParameter(4, branchId)
                    .setParameter(5, departmentId)
                    .executeUpdate();
            entityManager.createNativeQuery(
                    "INSERT INTO plg_attendance_devices (id, tenant_id, name, device_type, branch_id, "
                            + "device_code, ingest_secret_hash, is_active) "
                            + "VALUES (?1, ?2, 'Kiosk S22', 'KIOSK', ?3, ?4, ?5, TRUE)")
                    .setParameter(1, deviceId)
                    .setParameter(2, tenant.id)
                    .setParameter(3, branchId)
                    .setParameter(4, deviceCode)
                    .setParameter(5, secretHash)
                    .executeUpdate();
            entityManager.createNativeQuery(
                    "INSERT INTO plg_attendance_employee_refs (id, tenant_id, employee_id, employee_code, "
                            + "full_name, primary_branch_id, primary_department_id, employment_status) "
                            + "VALUES (?1, ?2, ?3, ?4, ?5, ?6, ?7, 'ACTIVE')")
                    .setParameter(1, UUID.randomUUID())
                    .setParameter(2, tenant.id)
                    .setParameter(3, employeeId)
                    .setParameter(4, employeeCode)
                    .setParameter(5, employeeName)
                    .setParameter(6, branchId)
                    .setParameter(7, departmentId)
                    .executeUpdate();
            return null;
        });

        String kioskToken = given()
                .contentType(ContentType.JSON)
                .body(Map.of("tenant_slug", tenant.slug, "device_code", deviceCode,
                        "device_token", deviceToken))
                .when()
                .post("/api/v1/public/session/kiosk")
                .then()
                .statusCode(200)
                .body("code", equalTo("PUBLIC_SESSION_ISSUED"))
                .body("data.module_key", equalTo("attendance"))
                .body("data.scope_ref", equalTo(deviceCode))
                .extract().jsonPath().getString("data.token");
        assertNotNull(kioskToken);

        given()
                .header("Authorization", "Bearer " + kioskToken)
                .queryParam("token", deviceToken)
                .when()
                .get("/api/v1/attendance/kiosks/" + deviceCode + "/employees")
                .then()
                .statusCode(200)
                .body("success", equalTo(true))
                .body("data.items.code", hasItem(employeeCode))
                .body("data.items.department", hasItem(departmentName));

        given()
                .header("Authorization", "Bearer " + kioskToken)
                .queryParam("token", deviceToken)
                .when()
                .get("/api/v1/attendance/kiosks/OTHER-" + suffix + "/employees")
                .then()
                .statusCode(403)
                .body("code", equalTo("PUBLIC_SURFACE_SCOPE_FORBIDDEN"));

        // A form public token cannot call a kiosk endpoint.
        String formToken = given()
                .contentType(ContentType.JSON)
                .body(Map.of("tenant_slug", tenant.slug, "form_slug", "any-form"))
                .when()
                .post("/api/v1/public/session/form")
                .then()
                .statusCode(200)
                .extract().jsonPath().getString("data.token");
        given()
                .header("Authorization", "Bearer " + formToken)
                .queryParam("token", deviceToken)
                .when()
                .get("/api/v1/attendance/kiosks/" + deviceCode + "/employees")
                .then()
                .statusCode(403)
                .body("code", equalTo("PUBLIC_SURFACE_SCOPE_FORBIDDEN"));
    }

    @Test
    @DisplayName("public document verify returns valid result; invalid token 404; inactive module 404 PUBLIC_MODULE_TARGET_NOT_AVAILABLE")
    void publicDocumentVerify() {
        UUID snapshotId = UUID.randomUUID();
        String fingerprint = "fp-" + suffix;
        String docCode = "DOC-S22-" + suffix;
        UUID templateId = UUID.randomUUID();
        inTenant(() -> {
            entityManager.createNativeQuery(
                    "INSERT INTO plg_doctpl_output_snapshots (id, tenant_id, source_plugin_key, "
                            + "source_entity_type, source_record_id, source_doc_code, source_status, "
                            + "source_fingerprint_sha256, template_id, template_version_id, "
                            + "template_version_number, output_format, action_mode, sha256_hash, "
                            + "storage_key, execution_plan_hash, created_by) "
                            + "VALUES (?1, ?2, 'employee', 'Employee', ?3, ?4, 'ACTIVE', ?5, ?6, ?6, "
                            + "1, 'PDF', 'EXPORT', ?7, ?8, ?9, ?10)")
                    .setParameter(1, snapshotId)
                    .setParameter(2, tenant.id)
                    .setParameter(3, UUID.randomUUID())
                    .setParameter(4, docCode)
                    .setParameter(5, fingerprint)
                    .setParameter(6, templateId)
                    .setParameter(7, sha256Hex("doc-" + suffix))
                    .setParameter(8, "s22/" + suffix + "/doc.pdf")
                    .setParameter(9, "plan-" + suffix)
                    .setParameter(10, UUID.randomUUID())
                    .executeUpdate();
            return null;
        });

        String token = verifyToken(snapshotId, tenant.id, fingerprint);
        given()
                .when()
                .get("/api/v1/public/document-verify/" + token)
                .then()
                .statusCode(200)
                .body("valid", equalTo(true))
                .body("document_id", equalTo(docCode))
                .body("status", equalTo("VALID"))
                .body("code", equalTo("DOCTPL_QR_VERIFY_SUCCESS"));

        given()
                .when()
                .get("/api/v1/public/document-verify/dtv1.invalid.signature")
                .then()
                .statusCode(404)
                .body("code", equalTo("DOCTPL_QR_TOKEN_INVALID"));

        setModuleStatus("document-template", "INACTIVE");
        try {
            given()
                    .when()
                    .get("/api/v1/public/document-verify/" + token)
                    .then()
                    .statusCode(404)
                    .body("code", equalTo("PUBLIC_MODULE_TARGET_NOT_AVAILABLE"));
        } finally {
            setModuleStatus("document-template", "ACTIVE");
        }
    }

    @Test
    @DisplayName("public rate limit returns 429 PUBLIC_RATE_LIMITED with retry_after")
    void publicRateLimit() {
        String clientIp = "198.51.100.10";
        String key = "public:ratelimit:" + clientIp;
        redis.value(String.class).set(key, "10000");
        try {
            given()
                    .header("X-Forwarded-For", clientIp)
                    .contentType(ContentType.JSON)
                    .body(Map.of("tenant_slug", tenant.slug, "form_slug", "s22-rate-" + suffix))
                    .when()
                    .post("/api/v1/public/session/form")
                    .then()
                    .statusCode(429)
                    .body("code", equalTo("PUBLIC_RATE_LIMITED"))
                    .body("params.retry_after", equalTo(60));
        } finally {
            redis.key(String.class).del(key);
        }
    }

    private String issueFormToken(String tenantSlug, String formSlug) {
        return given()
                .contentType(ContentType.JSON)
                .body(Map.of("tenant_slug", tenantSlug, "form_slug", formSlug))
                .when()
                .post("/api/v1/public/session/form")
                .then()
                .statusCode(200)
                .body("code", equalTo("PUBLIC_SESSION_ISSUED"))
                .extract().jsonPath().getString("data.token");
    }

    private void insertPublishedForm(UUID id, String slug) {
        entityManager.createNativeQuery(
                "INSERT INTO plg_form_definitions (id, tenant_id, slug, title_text, document, "
                        + "publish_status, captcha, accept_responses, latest_version, updated_at) "
                        + "VALUES (?1, ?2, ?3, ?4, CAST('{\"items\":[]}' AS jsonb), 'PUBLISHED', 'none', TRUE, 1, NOW())")
                .setParameter(1, id)
                .setParameter(2, tenant.id)
                .setParameter(3, slug)
                .setParameter(4, "S22 Public " + slug)
                .executeUpdate();
    }

    private void setModuleStatus(String moduleKey, String status) {
        inTenant(() -> entityManager.createNativeQuery(
                "UPDATE tenant_modules SET status = ?1, updated_at = NOW() "
                        + "WHERE tenant_id = ?2 AND module_key = ?3")
                .setParameter(1, status)
                .setParameter(2, tenant.id)
                .setParameter(3, moduleKey)
                .executeUpdate());
    }

    private String verifyToken(UUID snapshotId, UUID tenantId, String fingerprint) {
        try {
            String payloadJson = "{\"snapshot\":\"" + snapshotId + "\",\"tenant\":\"" + tenantId
                    + "\",\"fingerprint\":\"" + fingerprint + "\",\"issued\":\"2026-12-17T00:00:00Z\"}";
            byte[] payload = payloadJson.getBytes(StandardCharsets.UTF_8);
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(DOCTPL_VERIFY_SECRET.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] full = mac.doFinal(payload);
            byte[] truncated = new byte[16];
            System.arraycopy(full, 0, truncated, 0, 16);
            Base64.Encoder encoder = Base64.getUrlEncoder().withoutPadding();
            return "dtv1." + encoder.encodeToString(payload) + "." + encoder.encodeToString(truncated);
        } catch (Exception e) {
            throw new IllegalStateException("Cannot mint test verify token", e);
        }
    }

    private static String sha256Hex(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private static void sleep(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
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
