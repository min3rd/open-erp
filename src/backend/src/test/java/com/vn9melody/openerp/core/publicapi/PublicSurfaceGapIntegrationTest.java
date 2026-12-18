package com.vn9melody.openerp.core.publicapi;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vn9melody.openerp.core.module.TenantModuleService;
import com.vn9melody.openerp.core.security.JwtTokenService;
import com.vn9melody.openerp.core.security.SessionManager;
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
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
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
 * Sprint 22 / W10 gap coverage for W6 (TASK-693 §3.2) on real PostgreSQL 16 +
 * Redis:
 * <ul>
 *   <li>signed-document download with a valid signed URL, expired signed URL
 *       (410 DOCTPL_SIGNED_URL_EXPIRED), and PUBLIC_SURFACE scope_ref
 *       enforcement (403/200);</li>
 *   <li>429 PUBLIC_RATE_LIMITED on kiosk session and document-verify edges.</li>
 * </ul>
 */
@QuarkusTest
@TestProfile(S2IamTestProfile.class)
class PublicSurfaceGapIntegrationTest {

    private static final String SIGNED_SECRET = "openerp-doctpl-dev-signed-url-secret";
    private static final String SIGNED_PATH = "/api/v1/doctpl/signed-documents";

    @Inject
    TenantGucTransaction tenantGucTransaction;

    @Inject
    TenantModuleService tenantModuleService;

    @Inject
    EntityManager entityManager;

    @Inject
    RedisDataSource redis;

    @Inject
    JwtTokenService jwtTokenService;

    @Inject
    SessionManager sessionManager;

    @ConfigProperty(name = "mp.jwt.verify.issuer")
    String issuer;

    @ConfigProperty(name = "doctpl.files.storage-dir", defaultValue = "data/document-template-files")
    String storageDir;

    private Tenant tenant;
    private String suffix;
    private String adminToken;
    private Path createdBlob;

    @BeforeEach
    void setUp() {
        suffix = UUID.randomUUID().toString().substring(0, 8);
        tenant = S2IamFixtures.createTenantTx("w10-public-" + suffix);
        S2IamFixtures.Person admin = S2IamFixtures.createUserTx(
                tenant.id, "w10-public-" + suffix + "@example.com", "S22 W10 Public Admin");
        tenantModuleService.enableDefaults(tenant.id);
        adminToken = S2IamFixtures.bearer(jwtTokenService, sessionManager, admin, "TENANT_ADMIN");
    }

    @AfterEach
    void cleanUp() {
        if (createdBlob != null) {
            try {
                Files.deleteIfExists(createdBlob);
            } catch (Exception ignored) {
                // best effort cleanup of test blob
            }
            createdBlob = null;
        }
        QuarkusTransaction.requiringNew().run(S2IamFixtures::cleanup);
    }

    @Test
    @DisplayName("signed document download: valid 200, expired 410, PUBLIC_SURFACE scope mismatch 403 / match 200")
    void signedDocumentDownloadExpiryAndPublicScope() throws Exception {
        UUID snapshotId = UUID.randomUUID();
        String storageKey = tenant.id + "/document-template/s22-signed-" + suffix + ".pdf";
        byte[] content = ("signed-document-content-" + suffix).getBytes(StandardCharsets.UTF_8);
        Path blob = Path.of(storageDir).toAbsolutePath().normalize().resolve(storageKey);
        Files.createDirectories(blob.getParent());
        Files.write(blob, content);
        createdBlob = blob;

        seedSnapshot(snapshotId, storageKey, sha256Hex(content));

        long futureExp = Instant.now().getEpochSecond() + 300;
        String token = signedTokenPayload(snapshotId, storageKey, futureExp);
        String signature = signedSignature(tenant.id.toString(), token, futureExp);

        given()
                .header("Authorization", adminToken)
                .queryParam("sig", signature)
                .queryParam("exp", futureExp)
                .when()
                .get(SIGNED_PATH + "/" + token)
                .then()
                .statusCode(200)
                .header("Cache-Control", containsString("private, no-store"))
                .header("X-Content-Type-Options", equalTo("nosniff"));

        byte[] downloaded = given()
                .header("Authorization", adminToken)
                .queryParam("sig", signature)
                .queryParam("exp", futureExp)
                .when()
                .get(SIGNED_PATH + "/" + token)
                .then()
                .statusCode(200)
                .extract().asByteArray();
        assertArrayEquals(content, downloaded, "signed download must stream the stored blob");

        long pastExp = Instant.now().getEpochSecond() - 60;
        String expiredToken = signedTokenPayload(snapshotId, storageKey, pastExp);
        String expiredSignature = signedSignature(tenant.id.toString(), expiredToken, pastExp);
        given()
                .header("Authorization", adminToken)
                .queryParam("sig", expiredSignature)
                .queryParam("exp", pastExp)
                .when()
                .get(SIGNED_PATH + "/" + expiredToken)
                .then()
                .statusCode(410)
                .body("code", equalTo("DOCTPL_SIGNED_URL_EXPIRED"));

        // PUBLIC_SURFACE token scoped to a different token -> 403 scope forbidden.
        String wrongScopeToken = publicSurfaceToken("other-signed-token");
        given()
                .header("Authorization", "Bearer " + wrongScopeToken)
                .queryParam("sig", signature)
                .queryParam("exp", futureExp)
                .when()
                .get(SIGNED_PATH + "/" + token)
                .then()
                .statusCode(403)
                .body("code", equalTo("PUBLIC_SURFACE_SCOPE_FORBIDDEN"));

        // PUBLIC_SURFACE token whose scope_ref equals the signed path token -> 200.
        String matchingScopeToken = publicSurfaceToken(token);
        byte[] publicDownloaded = given()
                .header("Authorization", "Bearer " + matchingScopeToken)
                .queryParam("sig", signature)
                .queryParam("exp", futureExp)
                .when()
                .get(SIGNED_PATH + "/" + token)
                .then()
                .statusCode(200)
                .extract().asByteArray();
        assertArrayEquals(content, publicDownloaded);
    }

    @Test
    @DisplayName("public rate limit returns 429 PUBLIC_RATE_LIMITED on kiosk session and document verify")
    void publicKioskAndVerifyRateLimit() {
        String kioskIp = "198.51.100.21";
        String verifyIp = "198.51.100.22";
        String kioskKey = "public:ratelimit:" + kioskIp;
        String verifyKey = "public:ratelimit:" + verifyIp;
        redis.value(String.class).set(kioskKey, "10000");
        redis.value(String.class).set(verifyKey, "10000");
        try {
            given()
                    .header("X-Forwarded-For", kioskIp)
                    .contentType(ContentType.JSON)
                    .body(Map.of("tenant_slug", tenant.slug,
                            "device_code", "KIOSK-RL-" + suffix,
                            "device_token", "device-token-rl-" + suffix))
                    .when()
                    .post("/api/v1/public/session/kiosk")
                    .then()
                    .statusCode(429)
                    .body("code", equalTo("PUBLIC_RATE_LIMITED"))
                    .body("params.retry_after", equalTo(60));

            given()
                    .header("X-Forwarded-For", verifyIp)
                    .when()
                    .get("/api/v1/public/document-verify/dtv1.invalid.signature")
                    .then()
                    .statusCode(429)
                    .body("code", equalTo("PUBLIC_RATE_LIMITED"))
                    .body("params.retry_after", equalTo(60));
        } finally {
            redis.key(String.class).del(kioskKey);
            redis.key(String.class).del(verifyKey);
        }
    }

    private void seedSnapshot(UUID snapshotId, String storageKey, String sha256) {
        inTenant(() -> entityManager.createNativeQuery(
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
                .setParameter(4, "DOC-S22-" + suffix)
                .setParameter(5, sha256)
                .setParameter(6, UUID.randomUUID())
                .setParameter(7, sha256)
                .setParameter(8, storageKey)
                .setParameter(9, "plan-" + suffix)
                .setParameter(10, UUID.randomUUID())
                .executeUpdate());
    }

    private String signedTokenPayload(UUID snapshotId, String storageKey, long expires) {
        String json = "{\"tenant\":\"" + tenant.id + "\",\"snapshot\":\"" + snapshotId
                + "\",\"key\":\"" + storageKey + "\",\"exp\":\"" + expires + "\"}";
        return Base64.getUrlEncoder().withoutPadding()
                .encodeToString(json.getBytes(StandardCharsets.UTF_8));
    }

    private String signedSignature(String tenantId, String token, long expires) {
        String canonical = "dtv-signed-v1\n" + SIGNED_PATH + "\n" + tenantId + "\n" + token
                + "\n" + expires;
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(SIGNED_SECRET.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return Base64.getUrlEncoder().withoutPadding()
                    .encodeToString(mac.doFinal(canonical.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException("Cannot sign test URL", e);
        }
    }

    private String publicSurfaceToken(String scopeRef) {
        return Jwt.issuer(issuer)
                .subject("public-session:" + UUID.randomUUID())
                .claim("jti", UUID.randomUUID().toString())
                .claim("type", "PUBLIC_SURFACE")
                .claim("tenant_id", tenant.id.toString())
                .claim("module_key", "document-template")
                .claim("scope_ref", scopeRef)
                .expiresIn(Duration.ofSeconds(300))
                .sign();
    }

    private static String sha256Hex(byte[] value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(value));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private void inTenant(Runnable action) {
        TenantJpaContext.withTenant(tenant.id, () -> {
            try {
                return tenantGucTransaction.execute(tenant.id, () -> {
                    action.run();
                    return null;
                });
            } catch (RuntimeException e) {
                throw e;
            } catch (Exception e) {
                throw new IllegalStateException(e);
            }
        });
    }
}
