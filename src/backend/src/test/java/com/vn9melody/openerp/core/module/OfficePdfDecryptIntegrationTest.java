package com.vn9melody.openerp.core.module;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vn9melody.openerp.core.module.TenantModuleService;
import com.vn9melody.openerp.core.security.JwtTokenService;
import com.vn9melody.openerp.core.security.SessionManager;
import com.vn9melody.openerp.modules.iam.model.Tenant;
import com.vn9melody.openerp.support.S2IamFixtures;
import com.vn9melody.openerp.support.S2IamTestProfile;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.TestProfile;
import io.restassured.response.Response;
import jakarta.inject.Inject;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.encryption.AccessPermission;
import org.apache.pdfbox.pdmodel.encryption.StandardProtectionPolicy;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Sprint 22 / W10 migration of the legacy plugin standalone
 * {@code OfficePdfDecryptResourceTest} (which used gateway-forwarded headers)
 * to the modular monolith: real JWT authentication + module permission
 * enforcement through Core, then real PDFBox decrypt through
 * {@code POST /api/v1/office/pdf/decrypt}.
 */
@QuarkusTest
@TestProfile(S2IamTestProfile.class)
class OfficePdfDecryptIntegrationTest {

    private static final String USER_PASSWORD = "secret";
    private static final String OWNER_PASSWORD = "owner-secret";
    private static final String ENDPOINT = "/api/v1/office/pdf/decrypt";

    @Inject
    TenantModuleService tenantModuleService;

    @Inject
    JwtTokenService jwtTokenService;

    @Inject
    SessionManager sessionManager;

    private Tenant tenant;
    private String suffix;
    private String adminToken;

    @BeforeEach
    void setUp() {
        suffix = UUID.randomUUID().toString().substring(0, 8);
        tenant = S2IamFixtures.createTenantTx("w10-officepdf-" + suffix);
        S2IamFixtures.Person admin = S2IamFixtures.createUserTx(
                tenant.id, "w10-officepdf-" + suffix + "@example.com", "S22 W10 Office PDF Admin");
        tenantModuleService.enableDefaults(tenant.id);
        adminToken = S2IamFixtures.bearer(jwtTokenService, sessionManager, admin, "TENANT_ADMIN");
    }

    @AfterEach
    void cleanUp() {
        QuarkusTransaction.requiringNew().run(S2IamFixtures::cleanup);
    }

    @Test
    @DisplayName("unauthenticated request is rejected by monolith security")
    void unauthenticatedRequestRejected() throws IOException {
        given()
                .multiPart("file", "plain.pdf", unencryptedPdf(), "application/pdf")
                .when()
                .post(ENDPOINT)
                .then()
                .statusCode(401);
    }

    @Test
    @DisplayName("unencrypted PDF is returned unchanged with no-store/nosniff headers")
    void unencryptedPdfIsReturnedUnchanged() throws IOException {
        byte[] original = unencryptedPdf();
        Response response = given()
                .header("Authorization", adminToken)
                .multiPart("file", "plain.pdf", original, "application/pdf")
                .when()
                .post(ENDPOINT);

        assertEquals(200, response.statusCode());
        assertTrue(response.contentType().startsWith("application/pdf"), response.contentType());
        assertEquals("no-store", response.getHeader("Cache-Control"));
        assertEquals("nosniff", response.getHeader("X-Content-Type-Options"));
        assertArrayEquals(original, response.asByteArray());
        assertPdf(response.asByteArray(), 1);
    }

    @Test
    @DisplayName("encrypted PDF is decrypted with the correct password")
    void encryptedPdfIsDecryptedWithTheCorrectPassword() throws IOException {
        byte[] encrypted = encryptedPdf();
        Response response = given()
                .header("Authorization", adminToken)
                .multiPart("file", "locked.pdf", encrypted, "application/pdf")
                .formParam("password", USER_PASSWORD)
                .when()
                .post(ENDPOINT);

        assertEquals(200, response.statusCode());
        assertTrue(response.contentType().startsWith("application/pdf"), response.contentType());
        byte[] decrypted = response.asByteArray();
        assertTrue(decrypted.length > 5);
        assertEquals("%PDF-", new String(decrypted, 0, 5, StandardCharsets.ISO_8859_1));
        assertPdf(decrypted, 1);
    }

    @Test
    @DisplayName("committed AES-128 fixture decrypts with the known password")
    void committedAes128FixtureIsDecryptedWithTheKnownPassword() throws IOException {
        byte[] encrypted = Files.readAllBytes(committedFixture());

        Response response = given()
                .header("Authorization", adminToken)
                .multiPart("file", "pdf-qa-encrypted.pdf", encrypted, "application/pdf")
                .formParam("password", "secret")
                .when()
                .post(ENDPOINT);

        assertEquals(200, response.statusCode());
        assertPdf(response.asByteArray(), 1);
        try (PDDocument document = Loader.loadPDF(response.asByteArray())) {
            String text = new PDFTextStripper().getText(document);
            assertTrue(text.contains("Open-ERP encrypted PDF QA fixture"), text);
        }
    }

    @Test
    @DisplayName("wrong password, missing password and non-PDF map to standard error codes")
    void errorCasesReturnStandardCodes() throws IOException {
        given()
                .header("Authorization", adminToken)
                .multiPart("file", "locked.pdf", encryptedPdf(), "application/pdf")
                .formParam("password", "definitely-not-the-password")
                .when()
                .post(ENDPOINT)
                .then()
                .statusCode(400)
                .body("success", equalTo(false))
                .body("code", equalTo("OFFICE_PDF_INVALID_PASSWORD"));

        given()
                .header("Authorization", adminToken)
                .multiPart("file", "locked.pdf", encryptedPdf(), "application/pdf")
                .when()
                .post(ENDPOINT)
                .then()
                .statusCode(400)
                .body("success", equalTo(false))
                .body("code", equalTo("OFFICE_PDF_PASSWORD_REQUIRED"));

        given()
                .header("Authorization", adminToken)
                .multiPart("file", "fake.pdf", "this is not a pdf".getBytes(StandardCharsets.UTF_8),
                        "application/pdf")
                .when()
                .post(ENDPOINT)
                .then()
                .statusCode(400)
                .body("success", equalTo(false))
                .body("code", equalTo("OFFICE_INVALID_MAGIC_BYTES"));
    }

    private static Path committedFixture() {
        List<Path> candidates = new ArrayList<>();
        candidates.add(Path.of("plugins", "office-webapp", "web", "samples", "pdf-qa-encrypted.pdf"));
        candidates.add(Path.of("..", "..", "plugins", "office-webapp", "web", "samples",
                "pdf-qa-encrypted.pdf"));
        candidates.add(Path.of("..", "..", "..", "plugins", "office-webapp", "web", "samples",
                "pdf-qa-encrypted.pdf"));
        return candidates.stream()
                .filter(Files::exists)
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("pdf-qa-encrypted.pdf not found in " + candidates));
    }

    private static byte[] unencryptedPdf() throws IOException {
        try (PDDocument document = new PDDocument()) {
            document.addPage(new PDPage());
            return save(document);
        }
    }

    private static byte[] encryptedPdf() throws IOException {
        try (PDDocument document = new PDDocument()) {
            document.addPage(new PDPage());
            AccessPermission permissions = new AccessPermission();
            StandardProtectionPolicy policy = new StandardProtectionPolicy(OWNER_PASSWORD, USER_PASSWORD, permissions);
            policy.setEncryptionKeyLength(128);
            policy.setPermissions(permissions);
            document.protect(policy);
            return save(document);
        }
    }

    private static byte[] save(PDDocument document) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        document.save(out);
        return out.toByteArray();
    }

    private static void assertPdf(byte[] bytes, int expectedPages) throws IOException {
        try (PDDocument document = Loader.loadPDF(bytes)) {
            assertEquals(expectedPages, document.getNumberOfPages());
            assertTrue(!document.isEncrypted());
        }
    }
}
