package com.vn9melody.openerp.modules.plugin.data;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import com.vn9melody.openerp.core.security.JwtTokenService;
import com.vn9melody.openerp.modules.plugin.gateway.PluginDataProtocolRetirement;
import com.vn9melody.openerp.plugin.data.v1.ExecuteBatchRequest;
import com.vn9melody.openerp.plugin.data.v1.ExecuteBatchResponse;
import com.vn9melody.openerp.plugin.data.v1.ExecuteRequest;
import com.vn9melody.openerp.plugin.data.v1.ExecuteResponse;
import io.grpc.Context;
import io.grpc.Metadata;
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
 * TASK-609: the global retirement switches cut both legacy data routes over
 * without deleting code, which keeps rollback available while the nine-plugin
 * runtime rollout is still pending. Runs on the real PostgreSQL test profile.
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
    @DisplayName("protocol-retired=true rejects gRPC execute with PLUGIN_DATA_PROTOCOL_RETIRED")
    void grpcExecuteRetired() {
        Capture<ExecuteResponse> capture = new Capture<>();
        Context context = Context.current().withValue(PluginDataMetadataInterceptor.METADATA,
                serviceMetadata());
        context.run(() -> grpcService.execute(ExecuteRequest.newBuilder()
                .setQueryId("legacy.query")
                .setRequestId("retired-switch-1")
                .build(), capture));

        assertNotNull(capture.error);
        assertEquals(io.grpc.Status.Code.FAILED_PRECONDITION,
                io.grpc.Status.fromThrowable(capture.error).getCode());
        assertEquals(PluginDataProtocolRetirement.DATA_PROTOCOL_RETIRED,
                io.grpc.Status.fromThrowable(capture.error).getDescription());
    }

    @Test
    @DisplayName("protocol-retired=true rejects gRPC executeBatch")
    void grpcBatchRetired() {
        Capture<ExecuteBatchResponse> capture = new Capture<>();
        Context context = Context.current().withValue(PluginDataMetadataInterceptor.METADATA,
                serviceMetadata());
        context.run(() -> grpcService.executeBatch(ExecuteBatchRequest.newBuilder()
                .setRequestId("retired-switch-2")
                .build(), capture));

        assertNotNull(capture.error);
        assertEquals(PluginDataProtocolRetirement.DATA_PROTOCOL_RETIRED,
                io.grpc.Status.fromThrowable(capture.error).getDescription());
    }

    @Test
    @DisplayName("entity-write-proxy-retired=true returns HTTP 410 with the standard error envelope")
    void proxyRetired() {
        String token = jwtTokenService.generatePluginServiceToken(UUID.randomUUID(), "form", "TENANT",
                Duration.ofMinutes(5));
        given().contentType(ContentType.JSON)
                .header("X-Plugin-Service-Token", token)
                .body(Map.of(
                        "entity_name", "Thing",
                        "record", Map.of("code", "X"),
                        "idempotency_key", "retired-switch-3"))
                .when().post("/api/v1/internal/entity-write/target-plugin")
                .then().statusCode(410)
                .body("success", equalTo(false))
                .body("code", equalTo(PluginDataProtocolRetirement.ENTITY_WRITE_PROXY_RETIRED))
                .body("errors", org.hamcrest.Matchers.notNullValue())
                .body("timestamp", org.hamcrest.Matchers.notNullValue());
    }

    private Metadata serviceMetadata() {
        String token = jwtTokenService.generatePluginServiceToken(UUID.randomUUID(), "form", "TENANT",
                Duration.ofMinutes(5));
        Metadata metadata = new Metadata();
        metadata.put(PluginServiceIdentityResolver.SERVICE_TOKEN, token);
        return metadata;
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
