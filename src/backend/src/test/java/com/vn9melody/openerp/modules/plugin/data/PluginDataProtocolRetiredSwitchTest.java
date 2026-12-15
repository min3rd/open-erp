package com.vn9melody.openerp.modules.plugin.data;

import static io.restassured.RestAssured.given;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vn9melody.openerp.core.security.JwtTokenService;
import com.vn9melody.openerp.plugin.sdk.crossplugin.v1.PingReply;
import com.vn9melody.openerp.plugin.sdk.crossplugin.v1.PingRequest;
import io.grpc.stub.StreamObserver;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.QuarkusTestProfile;
import io.quarkus.test.junit.TestProfile;
import io.restassured.http.ContentType;
import jakarta.inject.Inject;
import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * TASK-640: the legacy string-id/batch descriptor gRPC data plane is gone with
 * the duplicate proto. Only the canonical
 * {@code openerp.crossplugin.v1} health service remains on this endpoint;
 * the retired REST proxy route must stay 404 with no REST fallback.
 */
@QuarkusTest
@TestProfile(PluginDataProtocolRetiredSwitchTest.RetiredProfile.class)
class PluginDataProtocolRetiredSwitchTest {

    @Inject
    JwtTokenService jwtTokenService;

    @Inject
    @io.quarkus.grpc.GrpcService
    PluginDataGrpcService grpcService;

    @Test
    @DisplayName("canonical PluginHealthService.Ping answers with the stable health code")
    void canonicalPingWorks() {
        Capture<PingReply> capture = new Capture<>();
        grpcService.ping(PingRequest.newBuilder().setService("openerp-plugin-data").build(), capture);
        assertNotNull(capture.value);
        assertEquals(PluginDataGrpcService.HEALTHY_CODE, capture.value.getCode());
        assertTrue(capture.value.getOk());
    }

    @Test
    @DisplayName("TASK-631: the entity-write REST proxy route is removed (HTTP 404), no REST fallback")
    void proxyRouteRemoved() {
        String token = jwtTokenService.generatePluginServiceToken(UUID.randomUUID(), "form", "TENANT",
                Duration.ofMinutes(5));
        given().contentType(ContentType.JSON)
                .header("X-Plugin-Service-Token", token)
                .body(Map.of(
                        "entity_name", "Thing",
                        "record", Map.of("code", "X"),
                        "idempotency_key", "retired-switch-3"))
                .when().post("/api/v1/internal/entity-write/target-plugin")
                .then().statusCode(404);
    }

    private static final class Capture<T> implements StreamObserver<T> {
        private T value;
        private Throwable error;

        @Override
        public void onNext(T item) {
            this.value = item;
        }

        @Override
        public void onError(Throwable throwable) {
            this.error = throwable;
        }

        @Override
        public void onCompleted() {
        }
    }

    public static class RetiredProfile implements QuarkusTestProfile {
        @Override
        public Map<String, String> getConfigOverrides() {
            return Map.of(
                    "openerp.plugin.data.protocol-retired", "true",
                    "openerp.plugin.data.entity-write-proxy-retired", "true");
        }
    }
}
