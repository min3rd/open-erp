package com.vn9melody.openerp.modules.iam.resource;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vn9melody.openerp.modules.iam.service.EmailNotificationService;
import com.vn9melody.openerp.support.AbsoluteShortSessionProfile;
import com.vn9melody.openerp.support.RedisTestSupport;
import com.vn9melody.openerp.support.TestDbCleanup;
import io.quarkus.redis.datasource.RedisDataSource;
import io.quarkus.test.InjectMock;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.TestProfile;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.transaction.Transactional;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.ArgumentMatchers;
import org.mockito.Mockito;

/**
 * ADR-S13-009 §5.1 — absolute deadline (3s) expires the session even while the
 * sliding idle TTL (10s) would still be valid.
 */
@QuarkusTest
@TestProfile(AbsoluteShortSessionProfile.class)
public class AuthSessionAbsoluteExpiryTest {

    private static final String PASSWORD = "AbsP@ssw0rd123";

    @Inject RedisDataSource redis;
    @Inject EntityManager entityManager;

    @InjectMock
    EmailNotificationService emailNotificationService;

    @BeforeEach
    @Transactional
    public void setup() {
        TestDbCleanup.cleanup(entityManager);
        RedisTestSupport.clearAll(redis);
    }

    private Response refresh(String token) {
        return given().contentType(ContentType.JSON)
            .body(Map.of("refresh_token", token))
            .when().post("/api/v1/auth/refresh");
    }

    @Test
    void absoluteDeadlineExpiresSessionEvenWhenIdleRemains() throws Exception {
        String email = "absolute.expiry@example.com";
        given().contentType(ContentType.JSON)
            .body(Map.of("email", email, "password", PASSWORD, "full_name", "Absolute Tester",
                "phone", "0901234567"))
            .when().post("/api/v1/auth/register/personal")
            .then().statusCode(201);
        ArgumentCaptor<String> otp = ArgumentCaptor.forClass(String.class);
        Mockito.verify(emailNotificationService)
            .sendVerificationOtp(ArgumentMatchers.eq(email), otp.capture());
        given().contentType(ContentType.JSON)
            .body(Map.of("email", email, "otp_code", otp.getValue()))
            .when().post("/api/v1/auth/verify-email")
            .then().statusCode(200);

        Response login = given().contentType(ContentType.JSON)
            .body(Map.of("email", email, "password", PASSWORD))
            .when().post("/api/v1/auth/login")
            .then().statusCode(200).extract().response();
        String refresh1 = login.path("data.refresh_token");
        String sessionId = login.path("data.session_id");
        assertNotNull(refresh1);
        String key = "session:" + sessionId;
        long ttlAtLogin = redis.key(String.class).ttl(key);
        assertTrue(ttlAtLogin >= 1 && ttlAtLogin <= 3,
            "session TTL must be capped by the 3s absolute deadline: " + ttlAtLogin);

        // Refresh inside the absolute window succeeds
        Response rotated = refresh(refresh1);
        rotated.then().statusCode(200)
            .body("code", equalTo("AUTH_TOKEN_REFRESH_SUCCESS"));
        String refresh2 = rotated.path("data.refresh_token");
        int refreshExpiresIn = rotated.path("data.refresh_expires_in");
        assertTrue(refreshExpiresIn >= 0 && refreshExpiresIn <= 3,
            "refresh_expires_in must reflect remaining absolute seconds: " + refreshExpiresIn);

        // Wait until the absolute deadline has passed; idle TTL (10s) is still valid.
        Thread.sleep(3300);
        refresh(refresh2).then().statusCode(401)
            .body("success", equalTo(false))
            .body("code", equalTo("AUTH_REFRESH_TOKEN_INVALID_OR_REVOKED"));
        assertFalse(redis.key(String.class).exists(key),
            "absolute expiry must delete the Redis session");
        assertEquals(401, refresh(refresh1).statusCode());
    }
}
