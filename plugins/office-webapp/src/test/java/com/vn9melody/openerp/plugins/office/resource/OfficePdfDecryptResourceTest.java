package com.vn9melody.openerp.plugins.office.resource;

import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.QuarkusTestProfile;
import io.quarkus.test.junit.TestProfile;
import io.restassured.response.Response;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.encryption.AccessPermission;
import org.apache.pdfbox.pdmodel.encryption.StandardProtectionPolicy;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.is;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Sprint 19 / BUG-307: real PDFBox fixtures through the HTTP endpoint.
 * The endpoint is exercised with the gateway-forwarded tenant/user headers, so
 * permission enforcement is part of the flow. Passwords appear only in the
 * multipart body of the request.
 */
@QuarkusTest
class OfficePdfDecryptResourceTest {

    static final String USER_PASSWORD = "secret";
    private static final String OWNER_PASSWORD = "owner-secret";
    private static final String ENDPOINT = "/api/v1/office/pdf/decrypt";

    private final Map<String, String> authHeaders = Map.of(
            "X-Tenant-Id", UUID.randomUUID().toString(),
            "X-User-Id", UUID.randomUUID().toString(),
            "X-User-Permissions", "office:document:read");

    @Test
    void unencryptedPdfIsReturnedUnchanged() throws IOException {
        byte[] original = unencryptedPdf();
        Response response = given().headers(authHeaders)
                .multiPart("file", "plain.pdf", original, "application/pdf")
                .when().post(ENDPOINT);

        assertEquals(200, response.statusCode());
        assertTrue(response.contentType().startsWith("application/pdf"), response.contentType());
        assertEquals("no-store", response.getHeader("Cache-Control"));
        assertEquals("nosniff", response.getHeader("X-Content-Type-Options"));
        byte[] body = response.asByteArray();
        assertArrayEquals(original, body);
        assertPdf(body, 1, false);
    }

    @Test
    void encryptedPdfIsDecryptedWithTheCorrectPassword() throws IOException {
        byte[] encrypted = encryptedPdf();
        assertTrue(encrypted.length > 0);

        Response response = given().headers(authHeaders)
                .multiPart("file", "locked.pdf", encrypted, "application/pdf")
                .formParam("password", USER_PASSWORD)
                .when().post(ENDPOINT);

        assertEquals(200, response.statusCode());
        assertTrue(response.contentType().startsWith("application/pdf"), response.contentType());
        assertEquals("no-store", response.getHeader("Cache-Control"));
        byte[] decrypted = response.asByteArray();
        assertTrue(decrypted.length > 5);
        assertEquals("%PDF-", new String(decrypted, 0, 5, StandardCharsets.ISO_8859_1));
        assertPdf(decrypted, 1, false);
    }

    @Test
    void committedAes128FixtureIsDecryptedWithTheKnownPassword() throws IOException {
        // The browser E2E opens the same fixture through the viewer. It is a
        // real AES-128 (V4/R4) PDF, not the synthetic /Encrypt marker.
        byte[] encrypted = Files.readAllBytes(committedFixture());

        Response response = given().headers(authHeaders)
                .multiPart("file", "pdf-qa-encrypted.pdf", encrypted, "application/pdf")
                .formParam("password", "secret")
                .when().post(ENDPOINT);

        assertEquals(200, response.statusCode());
        assertTrue(response.contentType().startsWith("application/pdf"), response.contentType());
        byte[] decrypted = response.asByteArray();
        assertPdf(decrypted, 1, false);
        try (PDDocument document = Loader.loadPDF(decrypted)) {
            String text = new PDFTextStripper().getText(document);
            assertTrue(text.contains("Open-ERP encrypted PDF QA fixture"), text);
        }
    }

    @Test
    void encryptedPdfWithWrongPasswordFailsWithInvalidPassword() throws IOException {
        given().headers(authHeaders)
                .multiPart("file", "locked.pdf", encryptedPdf(), "application/pdf")
                .formParam("password", "definitely-not-the-password")
                .when().post(ENDPOINT)
                .then().statusCode(400)
                .body("success", is(false))
                .body("code", is("OFFICE_PDF_INVALID_PASSWORD"));
    }

    @Test
    void encryptedPdfWithoutPasswordFailsWithPasswordRequired() throws IOException {
        given().headers(authHeaders)
                .multiPart("file", "locked.pdf", encryptedPdf(), "application/pdf")
                .when().post(ENDPOINT)
                .then().statusCode(400)
                .body("success", is(false))
                .body("code", is("OFFICE_PDF_PASSWORD_REQUIRED"));
    }

    @Test
    void nonPdfPayloadFailsWithInvalidMagicBytes() {
        given().headers(authHeaders)
                .multiPart("file", "fake.pdf", "this is not a pdf".getBytes(StandardCharsets.UTF_8), "application/pdf")
                .when().post(ENDPOINT)
                .then().statusCode(400)
                .body("success", is(false))
                .body("code", is("OFFICE_INVALID_MAGIC_BYTES"));
    }

    /** Locates the fixture whether Maven runs from the repo root or the module. */
    private static Path committedFixture() {
        String basedir = System.getProperty("basedir");
        String userDir = System.getProperty("user.dir");
        List<Path> candidates = new ArrayList<>();
        if (basedir != null && !basedir.isBlank()) {
            candidates.add(Path.of(basedir, "web", "samples", "pdf-qa-encrypted.pdf"));
        }
        if (userDir != null && !userDir.isBlank()) {
            candidates.add(Path.of(userDir, "web", "samples", "pdf-qa-encrypted.pdf"));
            candidates.add(Path.of(userDir, "plugins", "office-webapp", "web", "samples", "pdf-qa-encrypted.pdf"));
        }
        return candidates.stream()
                .filter(Files::exists)
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("pdf-qa-encrypted.pdf not found in " + candidates));
    }

    static byte[] unencryptedPdf() throws IOException {
        try (PDDocument document = new PDDocument()) {
            document.addPage(new PDPage());
            return save(document);
        }
    }

    static byte[] encryptedPdf() throws IOException {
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

    private static void assertPdf(byte[] bytes, int expectedPages, boolean expectedEncrypted) throws IOException {
        try (PDDocument document = Loader.loadPDF(bytes)) {
            assertEquals(expectedPages, document.getNumberOfPages());
            assertEquals(expectedEncrypted, document.isEncrypted());
        }
    }

    /** Quarkus test profile for the oversize case (1 KB decrypt limit). */
    public static class SmallLimitProfile implements QuarkusTestProfile {
        @Override
        public Map<String, String> getConfigOverrides() {
            Map<String, String> config = new HashMap<>();
            config.put("office.pdf.decrypt.max-bytes", "1024");
            return config;
        }
    }
}

/**
 * Separate Quarkus application instance (profile changes the injected limit),
 * so the other tests keep the production-sized limit.
 */
@QuarkusTest
@TestProfile(OfficePdfDecryptResourceTest.SmallLimitProfile.class)
class OfficePdfDecryptResourceOversizeTest {

    private final Map<String, String> authHeaders = Map.of(
            "X-Tenant-Id", UUID.randomUUID().toString(),
            "X-User-Id", UUID.randomUUID().toString(),
            "X-User-Permissions", "office:document:read");

    @Test
    void payloadAboveTheConfiguredLimitFailsWithFileTooLarge() {
        byte[] oversize = new byte[4096];
        System.arraycopy("%PDF-".getBytes(StandardCharsets.US_ASCII), 0, oversize, 0, 5);

        given().headers(authHeaders)
                .multiPart("file", "oversize.pdf", oversize, "application/pdf")
                .when().post("/api/v1/office/pdf/decrypt")
                .then().statusCode(400)
                .body("success", is(false))
                .body("code", is("OFFICE_FILE_TOO_LARGE"));
    }
}
