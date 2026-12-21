package com.vn9melody.openerp.modules.iam.resource;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.vn9melody.openerp.core.enums.AccountStatus;
import com.vn9melody.openerp.core.security.JwtTokenService;
import com.vn9melody.openerp.modules.iam.model.User;
import com.vn9melody.openerp.modules.iam.service.EmailNotificationService;
import com.vn9melody.openerp.support.RedisTestSupport;
import com.vn9melody.openerp.support.ShortSessionRotationProfile;
import com.vn9melody.openerp.support.TestDbCleanup;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.redis.datasource.RedisDataSource;
import io.quarkus.test.InjectMock;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.TestProfile;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.transaction.Transactional;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.ArgumentMatchers;
import org.mockito.Mockito;

/**
 * ADR-S13-009 §5.1 — real PostgreSQL + Redis session rotation tests:
 * TTL config, sliding idle, rotation, grace replay, reuse detection, logout,
 * inactive user and legacy session migration.
 */
@QuarkusTest
@TestProfile(ShortSessionRotationProfile.class)
public class AuthSessionRotationTest {

    private static final String REGISTER_PATH = "/api/v1/auth/register/personal";
    private static final String VERIFY_PATH = "/api/v1/auth/verify-email";
    private static final String LOGIN_PATH = "/api/v1/auth/login";
    private static final String REFRESH_PATH = "/api/v1/auth/refresh";
    private static final String LOGOUT_PATH = "/api/v1/auth/logout";
    private static final String PASSWORD = "RotateP@ssw0rd123";
    private static final long ACCESS_TTL = 2;
    private static final long IDLE_TTL = 6;
    private static final long ABSOLUTE_TTL = 30;
    private static final long GRACE_SECONDS = 2;

    @Inject RedisDataSource redis;
    @Inject ObjectMapper objectMapper;
    @Inject JwtTokenService jwtTokenService;
    @Inject EntityManager entityManager;

    @InjectMock
    EmailNotificationService emailNotificationService;

    @BeforeEach
    @Transactional
    public void setup() {
        TestDbCleanup.cleanup(entityManager);
        RedisTestSupport.clearAll(redis);
    }

    private Map<String, Object> registerBody(String email) {
        return Map.of("email", email, "password", PASSWORD, "full_name", "Rotation Tester",
            "phone", "0901234567");
    }

    private void registerAndVerify(String email) {
        given().contentType(ContentType.JSON).body(registerBody(email))
            .when().post(REGISTER_PATH)
            .then().statusCode(201).body("success", equalTo(true));
        ArgumentCaptor<String> otp = ArgumentCaptor.forClass(String.class);
        Mockito.verify(emailNotificationService)
            .sendVerificationOtp(ArgumentMatchers.eq(email), otp.capture());
        given().contentType(ContentType.JSON)
            .body(Map.of("email", email, "otp_code", otp.getValue()))
            .when().post(VERIFY_PATH)
            .then().statusCode(200);
    }

    private Response loginRaw(String email) {
        return given().contentType(ContentType.JSON)
            .body(Map.of("email", email, "password", PASSWORD))
            .when().post(LOGIN_PATH);
    }

    private Response loginSuccess(String email) {
        return loginRaw(email).then().statusCode(200)
            .body("code", equalTo("AUTH_LOGIN_SUCCESS"))
            .extract().response();
    }

    private Response refresh(String refreshToken) {
        return given().contentType(ContentType.JSON)
            .body(Map.of("refresh_token", refreshToken))
            .when().post(REFRESH_PATH);
    }

    private JsonNode sessionJson(String sessionId) throws Exception {
        String raw = redis.value(String.class).get("session:" + sessionId);
        assertNotNull(raw, "session key must exist");
        return objectMapper.readTree(raw);
    }

    private void assertInvalidRefresh(Response response) {
        response.then().statusCode(401)
            .body("success", equalTo(false))
            .body("code", equalTo("AUTH_REFRESH_TOKEN_INVALID_OR_REVOKED"));
    }

    @Test
    void loginSessionTtlRotationAdditiveResponseAndChain() throws Exception {
        String email = "rotate.login@example.com";
        registerAndVerify(email);
        Response login = loginSuccess(email);
        String accessToken = login.path("data.access_token");
        String refresh1 = login.path("data.refresh_token");
        String sessionId = login.path("data.session_id");
        assertNotNull(accessToken);
        assertNotNull(refresh1);
        assertNotNull(sessionId);
        assertEquals((int) ACCESS_TTL, ((Number) login.path("data.expires_in")).intValue());

        String sessionKey = "session:" + sessionId;
        long ttl = redis.key(String.class).ttl(sessionKey);
        assertTrue(ttl >= 1 && ttl <= IDLE_TTL, "session TTL must be bounded by idle TTL: " + ttl);
        JsonNode session = sessionJson(sessionId);
        Instant createdAt = Instant.parse(session.get("createdAt").asText());
        Instant absolute = Instant.parse(session.get("absoluteExpiresAt").asText());
        long absoluteSeconds = Duration.between(createdAt, absolute).getSeconds();
        assertTrue(absoluteSeconds >= ABSOLUTE_TTL - 1 && absoluteSeconds <= ABSOLUTE_TTL,
            "absolute deadline must be ~createdAt + absolute TTL: " + absoluteSeconds);
        String jti1 = jwtTokenService.parseToken(refresh1).getTokenID();
        assertEquals(jti1, session.get("currentRefreshJti").asText());
        assertEquals(refresh1, session.get("currentRefreshToken").asText());
        assertEquals(1, session.get("generation").asInt());

        Response refreshed = refresh(refresh1);
        refreshed.then().statusCode(200)
            .body("success", equalTo(true))
            .body("code", equalTo("AUTH_TOKEN_REFRESH_SUCCESS"));
        String access2 = refreshed.path("data.access_token");
        String refresh2 = refreshed.path("data.refresh_token");
        String sessionId2 = refreshed.path("data.session_id");
        assertNotEquals(accessToken, access2);
        assertNotNull(refresh2);
        assertNotEquals(refresh1, refresh2);
        assertEquals(sessionId, sessionId2);
        assertEquals((int) ACCESS_TTL, ((Number) refreshed.path("data.expires_in")).intValue());
        int refreshExpiresIn = refreshed.path("data.refresh_expires_in");
        assertTrue(refreshExpiresIn > 0 && refreshExpiresIn <= ABSOLUTE_TTL,
            "refresh_expires_in must be the remaining absolute seconds: " + refreshExpiresIn);

        String jti2 = jwtTokenService.parseToken(refresh2).getTokenID();
        assertNotEquals(jti1, jti2);
        JsonNode rotated = sessionJson(sessionId);
        assertEquals(jti2, rotated.get("currentRefreshJti").asText());
        assertEquals(refresh2, rotated.get("currentRefreshToken").asText());
        assertEquals(jti1, rotated.get("previousRefreshJti").asText());
        assertNotNull(rotated.get("rotatedAt").asText());
        assertEquals(2, rotated.get("generation").asInt());

        // Second rotation with the new token succeeds (chain continues)
        Response second = refresh(refresh2);
        second.then().statusCode(200)
            .body("code", equalTo("AUTH_TOKEN_REFRESH_SUCCESS"));
        String refresh3 = second.path("data.refresh_token");
        assertNotNull(refresh3);
        assertNotEquals(refresh2, refresh3);
        JsonNode rotatedAgain = sessionJson(sessionId);
        assertEquals(3, rotatedAgain.get("generation").asInt());
        assertEquals(jti2, rotatedAgain.get("previousRefreshJti").asText());
    }

    @Test
    void slidingIdleTtlExtendsOnRefreshAndKeepsAbsoluteDeadline() throws Exception {
        String email = "rotate.sliding@example.com";
        registerAndVerify(email);
        Response login = loginSuccess(email);
        String refresh1 = login.path("data.refresh_token");
        String sessionId = login.path("data.session_id");
        String key = "session:" + sessionId;
        JsonNode before = sessionJson(sessionId);
        String absoluteBefore = before.get("absoluteExpiresAt").asText();
        String lastActiveBefore = before.get("lastActiveAt").asText();

        Thread.sleep(1200);
        long ttlBeforeRefresh = redis.key(String.class).ttl(key);
        assertTrue(ttlBeforeRefresh <= IDLE_TTL - 1,
            "TTL should have decreased before refresh: " + ttlBeforeRefresh);

        Response refreshed = refresh(refresh1);
        refreshed.then().statusCode(200);
        long ttlAfterRefresh = redis.key(String.class).ttl(key);
        assertTrue(ttlAfterRefresh > ttlBeforeRefresh,
            "sliding refresh must extend the session TTL (" + ttlBeforeRefresh + " -> "
                + ttlAfterRefresh + ")");
        assertTrue(ttlAfterRefresh <= IDLE_TTL, "TTL must stay capped by idle TTL");
        JsonNode after = sessionJson(sessionId);
        assertEquals(absoluteBefore, after.get("absoluteExpiresAt").asText(),
            "refresh must not extend the absolute deadline");
        assertNotEquals(lastActiveBefore, after.get("lastActiveAt").asText());
    }

    @Test
    void graceReplayReturnsCurrentTokenWithoutExtraRotation() throws Exception {
        String email = "rotate.grace@example.com";
        registerAndVerify(email);
        Response login = loginSuccess(email);
        String refresh1 = login.path("data.refresh_token");
        String sessionId = login.path("data.session_id");

        Response first = refresh(refresh1);
        first.then().statusCode(200);
        String refresh2 = first.path("data.refresh_token");
        JsonNode afterFirst = sessionJson(sessionId);
        String currentJti = afterFirst.get("currentRefreshJti").asText();
        int generation = afterFirst.get("generation").asInt();

        // Old token inside the grace window replays the current pair (no extra rotation)
        Response replay = refresh(refresh1);
        replay.then().statusCode(200)
            .body("code", equalTo("AUTH_TOKEN_REFRESH_SUCCESS"));
        assertEquals(refresh2, replay.path("data.refresh_token"));
        assertNotNull(replay.path("data.access_token"));
        assertEquals(sessionId, replay.path("data.session_id"));
        JsonNode afterReplay = sessionJson(sessionId);
        assertEquals(currentJti, afterReplay.get("currentRefreshJti").asText());
        assertEquals(generation, afterReplay.get("generation").asInt());
        assertTrue(GRACE_SECONDS > 0);
    }

    @Test
    void reuseOutsideGraceRevokesSessionAndTokens() throws Exception {
        String email = "rotate.reuse@example.com";
        registerAndVerify(email);
        Response login = loginSuccess(email);
        String refresh1 = login.path("data.refresh_token");
        String sessionId = login.path("data.session_id");
        Response first = refresh(refresh1);
        first.then().statusCode(200);
        String refresh2 = first.path("data.refresh_token");

        Thread.sleep((GRACE_SECONDS * 1000L) + 300L);
        assertInvalidRefresh(refresh(refresh1));
        assertFalse(redis.key(String.class).exists("session:" + sessionId),
            "reuse detection must revoke the session");
        assertInvalidRefresh(refresh(refresh2));
        assertInvalidRefresh(refresh(refresh1));
    }

    @Test
    void logoutRevokesSessionSoRefreshTokensStopWorking() {
        String email = "rotate.logout@example.com";
        registerAndVerify(email);
        Response login = loginSuccess(email);
        String accessToken = login.path("data.access_token");
        String refresh1 = login.path("data.refresh_token");
        String sessionId = login.path("data.session_id");

        given().contentType(ContentType.JSON)
            .header("Authorization", "Bearer " + accessToken)
            .when().post(LOGOUT_PATH)
            .then().statusCode(200)
            .body("code", equalTo("AUTH_LOGOUT_SUCCESS"));
        assertFalse(redis.key(String.class).exists("session:" + sessionId));
        assertInvalidRefresh(refresh(refresh1));
    }

    @Test
    void inactiveUserCannotRefreshAndMismatchedSessionIsRejected() {
        String email = "rotate.inactive@example.com";
        registerAndVerify(email);
        Response login = loginSuccess(email);
        String refresh1 = login.path("data.refresh_token");
        String sessionId = login.path("data.session_id");

        // Token minted for another user id but pointing at this active session -> 401
        UUID otherUserId = UUID.randomUUID();
        JwtTokenService.IssuedRefreshToken foreign = jwtTokenService.issueRefreshToken(
            otherUserId, otherUserId, "MEMBER", sessionId, Instant.now().plusSeconds(30), 1);
        assertInvalidRefresh(refresh(foreign.token()));

        // Lock the account -> refresh must fail (token is still cryptographically valid)
        QuarkusTransaction.requiringNew().run(() -> {
            User user = User.findByEmail(email);
            user.status = AccountStatus.LOCKED;
            user.persist();
        });
        assertInvalidRefresh(refresh(refresh1));
    }

    @Test
    void legacySessionWithoutRotationStateAdoptsTokenThenRotates() throws Exception {
        String email = "rotate.legacy@example.com";
        registerAndVerify(email);
        Response login = loginSuccess(email);
        String refresh1 = login.path("data.refresh_token");
        String sessionId = login.path("data.session_id");
        String jti1 = jwtTokenService.parseToken(refresh1).getTokenID();

        String key = "session:" + sessionId;
        JsonNode raw = sessionJson(sessionId);
        ObjectNode legacy = (ObjectNode) raw;
        legacy.putNull("currentRefreshJti");
        legacy.putNull("currentRefreshToken");
        legacy.putNull("previousRefreshJti");
        legacy.putNull("rotatedAt");
        legacy.put("generation", 0);
        redis.value(String.class).setex(key, 20, objectMapper.writeValueAsString(legacy));

        // Transitional acceptance: token valid, session active, no rotation state yet
        Response upgraded = refresh(refresh1);
        upgraded.then().statusCode(200);
        assertEquals(refresh1, upgraded.path("data.refresh_token"));
        JsonNode migrated = sessionJson(sessionId);
        assertEquals(jti1, migrated.get("currentRefreshJti").asText());
        assertEquals(refresh1, migrated.get("currentRefreshToken").asText());

        // Next refresh rotates normally
        Response rotated = refresh(refresh1);
        rotated.then().statusCode(200);
        String refresh2 = rotated.path("data.refresh_token");
        assertNotEquals(refresh1, refresh2);
        assertEquals(2, sessionJson(sessionId).get("generation").asInt());
    }

    @Test
    void malformedRefreshTokenIsRejected() {
        assertInvalidRefresh(refresh("not-a-jwt"));
        assertInvalidRefresh(refresh("a.b.c"));
        // Blank token keeps the existing bean-validation contract (400 VALIDATION_REQUIRED).
        given().contentType(ContentType.JSON)
            .body(Map.of("refresh_token", "")).when().post(REFRESH_PATH)
            .then().statusCode(400)
            .body("success", equalTo(false))
            .body("code", equalTo("VALIDATION_FAILED"))
            .body("errors[0].field", equalTo("refresh_token"))
            .body("errors[0].code", equalTo("VALIDATION_REQUIRED"));
    }
}
