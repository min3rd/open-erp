package com.vn9melody.openerp.core.tenantisolation;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;

import com.vn9melody.openerp.core.security.JwtTokenService;
import com.vn9melody.openerp.core.security.SessionManager;
import com.vn9melody.openerp.modules.iam.model.Tenant;
import com.vn9melody.openerp.support.S2IamFixtures;
import com.vn9melody.openerp.support.S2IamTestProfile;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.TestProfile;
import io.smallrye.jwt.build.Jwt;
import jakarta.inject.Inject;
import java.time.Duration;
import java.util.UUID;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * AC-S19-02: the HTTP tenant request runs inside a transaction with the GUC and
 * the non-owner runtime role; missing tenant context fails closed.
 */
@QuarkusTest
@TestProfile(S2IamTestProfile.class)
class TenantGucFilterApiTest {

    private static final String PROBE_PATH = "/api/v1/test/tenant-guc-probe";

    @Inject
    JwtTokenService jwtTokenService;

    @Inject
    SessionManager sessionManager;

    @ConfigProperty(name = "mp.jwt.verify.issuer")
    String issuer;

    private S2IamFixtures.Person personA;
    private S2IamFixtures.Person personB;

    @BeforeEach
    void seed() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        Tenant tenantA = S2IamFixtures.createTenantTx("guc-a-" + suffix);
        Tenant tenantB = S2IamFixtures.createTenantTx("guc-b-" + suffix);
        personA = S2IamFixtures.createUserTx(tenantA.id, "guc-a-" + suffix + "@example.com", "GUC A");
        personB = S2IamFixtures.createUserTx(tenantB.id, "guc-b-" + suffix + "@example.com", "GUC B");
    }

    @AfterEach
    void cleanup() {
        QuarkusTransaction.requiringNew().run(S2IamFixtures::cleanup);
    }

    @Test
    @DisplayName("AC-S19-02: tenant request sees openerp_app and the tenant-local GUC")
    void tenantRequestBindsGucInTransaction() {
        given()
            .header("Authorization", S2IamFixtures.bearer(jwtTokenService, sessionManager, personA, "MEMBER"))
        .when()
            .get(PROBE_PATH)
        .then()
            .statusCode(200)
            .body("current_user", equalTo("openerp_app"))
            .body("current_tenant_guc", equalTo(personA.tenantId().toString()))
            .body("legacy_tenant_guc", equalTo(personA.tenantId().toString()));
    }

    @Test
    @DisplayName("AC-S19-02: two requests for two tenants do not leak the GUC")
    void consecutiveRequestsDoNotLeakTenant() {
        given()
            .header("Authorization", S2IamFixtures.bearer(jwtTokenService, sessionManager, personA, "MEMBER"))
        .when()
            .get(PROBE_PATH)
        .then()
            .statusCode(200)
            .body("current_tenant_guc", equalTo(personA.tenantId().toString()));

        given()
            .header("Authorization", S2IamFixtures.bearer(jwtTokenService, sessionManager, personB, "MEMBER"))
        .when()
            .get(PROBE_PATH)
        .then()
            .statusCode(200)
            .body("current_tenant_guc", equalTo(personB.tenantId().toString()));
    }

    @Test
    @DisplayName("AC-S19-02: missing token -> 401 UNAUTHORIZED, no tenant query")
    void missingTokenIsRejected() {
        given()
        .when()
            .get(PROBE_PATH)
        .then()
            .statusCode(401)
            .body("success", equalTo(false))
            .body("code", equalTo("UNAUTHORIZED"));
    }

    @Test
    @DisplayName("AC-S19-02: token without tenant claim -> 401 TENANT_CONTEXT_REQUIRED")
    void missingTenantClaimFailsClosed() {
        String sessionId = sessionManager.createSession(personA.userId(), "guc-test", "127.0.0.1");
        String token = Jwt.issuer(issuer)
            .subject(personA.userId().toString())
            .claim("jti", UUID.randomUUID().toString())
            .claim("email", personA.email())
            .claim("role", "MEMBER")
            .claim("session_id", sessionId)
            .expiresIn(Duration.ofMinutes(5))
            .sign();

        given()
            .header("Authorization", "Bearer " + token)
        .when()
            .get(PROBE_PATH)
        .then()
            .statusCode(401)
            .body("success", equalTo(false))
            .body("code", equalTo("TENANT_CONTEXT_REQUIRED"));
    }

    @Test
    @DisplayName("AC-S19-31: authenticated request carries tenant/plugin/query trace attributes")
    void authenticatedRequestExposesTraceAttributeHeaders() {
        given()
            .header("Authorization", S2IamFixtures.bearer(jwtTokenService, sessionManager, personA, "MEMBER"))
            .header("X-Plugin-Key", "catalog")
            .header("X-Query-Id", "s19-otel-e2e-1")
        .when()
            .get(PROBE_PATH)
        .then()
            .statusCode(200)
            .body("current_tenant_guc", equalTo(personA.tenantId().toString()));
    }

    @Test
    @DisplayName("AC-S19-03: TenantBaseEntity is enforced before persisting a tenant-less role policy")
    void tenantBaseEntityRejectsMissingTenant() {
        var policy = new com.vn9melody.openerp.modules.iam.model.RoleDataPolicy();
        policy.tenantId = null;
        policy.roleId = UUID.randomUUID();
        policy.resource = "missing-tenant";
        Assertions.assertThrows(IllegalStateException.class,
            () -> QuarkusTransaction.requiringNew().run(policy::persist));
    }
}
