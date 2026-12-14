package com.vn9melody.openerp.modules.plugin.data;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import com.google.protobuf.Value;
import com.vn9melody.openerp.core.security.JwtTokenService;
import com.vn9melody.openerp.modules.plugin.gateway.PluginDataProtocolRetirement;
import com.vn9melody.openerp.plugin.data.v1.ExecuteRequest;
import com.vn9melody.openerp.plugin.data.v1.ExecuteResponse;
import com.vn9melody.openerp.support.S2EngineFixtures;
import io.grpc.Context;
import io.grpc.Metadata;
import io.grpc.stub.StreamObserver;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.QuarkusTestProfile;
import io.quarkus.test.junit.TestProfile;
import io.restassured.http.ContentType;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.transaction.Transactional;
import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * TASK-609: while direct mode is enabled, a plugin whose ledger mode is DIRECT
 * is refused on both legacy data routes even while the global retirement
 * switches stay off. Runs on the real PostgreSQL test database (no H2, no
 * mocked DataSource).
 */
@QuarkusTest
@TestProfile(PluginDataProtocolRetirementTest.DirectModeProfile.class)
class PluginDataProtocolRetirementTest {

    @Inject
    EntityManager em;

    @Inject
    JwtTokenService jwtTokenService;

    @Inject
    @io.quarkus.grpc.GrpcService
    PluginDataGrpcService grpcService;

    private UUID tenantId;
    private UUID catalogId;
    private String pluginKey;

    @BeforeEach
    @Transactional
    void setUp() {
        String suffix = S2EngineFixtures.suffix();
        tenantId = S2EngineFixtures.insertTenant(em, suffix);
        pluginKey = "retire-" + suffix;
        catalogId = UUID.randomUUID();
        em.createNativeQuery("""
                        INSERT INTO plugin_catalog (id, plugin_key, name_key, description_key, visibility)
                        VALUES (?1, ?2, 'RETIRE_NAME', 'RETIRE_DESCRIPTION', 'PLATFORM')
                        """)
                .setParameter(1, catalogId)
                .setParameter(2, pluginKey)
                .executeUpdate();
        em.createNativeQuery("""
                        INSERT INTO tenant_plugins
                            (id, tenant_id, catalog_id, plugin_key, status, storage_model, data_access_mode)
                        VALUES (gen_random_uuid(), ?1, ?2, ?3, 'ACTIVE', 'DEDICATED_SCHEMA', 'DIRECT')
                        """)
                .setParameter(1, tenantId)
                .setParameter(2, catalogId)
                .setParameter(3, pluginKey)
                .executeUpdate();
    }

    @AfterEach
    @Transactional
    void tearDown() {
        em.createNativeQuery("DELETE FROM tenant_plugins WHERE plugin_key = ?1")
                .setParameter(1, pluginKey).executeUpdate();
        em.createNativeQuery("DELETE FROM plugin_catalog WHERE id = ?1")
                .setParameter(1, catalogId).executeUpdate();
        em.createNativeQuery("DELETE FROM tenants WHERE id = ?1")
                .setParameter(1, tenantId).executeUpdate();
    }

    @Test
    @DisplayName("DIRECT plugin calling the gRPC data service gets PLUGIN_DATA_PROTOCOL_RETIRED")
    void grpcRetiresDirectPlugin() {
        Metadata metadata = serviceMetadata(tenantId, pluginKey);
        ExecuteRequest request = ExecuteRequest.newBuilder()
                .setQueryId("legacy.query")
                .setRequestId("retire-grpc-1")
                .putParams("id", Value.newBuilder().setStringValue("x").build())
                .build();
        Capture<ExecuteResponse> capture = new Capture<>();
        Context context = Context.current().withValue(PluginDataMetadataInterceptor.METADATA, metadata);
        context.run(() -> grpcService.execute(request, capture));

        assertNotNull(capture.error);
        assertEquals(io.grpc.Status.Code.FAILED_PRECONDITION,
                io.grpc.Status.fromThrowable(capture.error).getCode());
        assertEquals(PluginDataProtocolRetirement.DATA_PROTOCOL_RETIRED,
                io.grpc.Status.fromThrowable(capture.error).getDescription());
    }

    @Test
    @DisplayName("DIRECT plugin calling the internal write proxy gets HTTP 410 ENTITY_WRITE_PROXY_RETIRED")
    void proxyRetiresDirectPlugin() {
        String token = jwtTokenService.generatePluginServiceToken(tenantId, pluginKey, "TENANT",
                Duration.ofMinutes(5));
        given().contentType(ContentType.JSON)
                .header("X-Plugin-Service-Token", token)
                .body(Map.of(
                        "entity_name", "Thing",
                        "record", Map.of("code", "X"),
                        "idempotency_key", "retire-proxy-1"))
                .when().post("/api/v1/internal/entity-write/target-plugin")
                .then().statusCode(410)
                .body("success", equalTo(false))
                .body("code", equalTo(PluginDataProtocolRetirement.ENTITY_WRITE_PROXY_RETIRED))
                .body("timestamp", org.hamcrest.Matchers.notNullValue());
    }

    @Test
    @DisplayName("GATEWAY mode keeps the proxy route available (no false retirement)")
    void gatewayModeIsNotRetired() {
        io.quarkus.narayana.jta.QuarkusTransaction.requiringNew().run(() ->
                em.createNativeQuery("UPDATE tenant_plugins SET data_access_mode = 'GATEWAY'"
                                + " WHERE plugin_key = ?1")
                        .setParameter(1, pluginKey).executeUpdate());
        String token = jwtTokenService.generatePluginServiceToken(tenantId, pluginKey, "TENANT",
                Duration.ofMinutes(5));
        given().contentType(ContentType.JSON)
                .header("X-Plugin-Service-Token", token)
                .body(Map.of(
                        "entity_name", "Thing",
                        "record", Map.of("code", "X"),
                        "idempotency_key", "retire-proxy-2"))
                .when().post("/api/v1/internal/entity-write/target-plugin")
                .then().statusCode(404)
                .body("code", equalTo("PLUGIN_ENTITY_TARGET_NOT_FOUND"));
    }

    private Metadata serviceMetadata(UUID tenant, String plugin) {
        String token = jwtTokenService.generatePluginServiceToken(tenant, plugin, "TENANT",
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

    public static class DirectModeProfile implements QuarkusTestProfile {
        @Override
        public Map<String, String> getConfigOverrides() {
            return Map.of("openerp.plugin.db.direct-enabled", "true");
        }
    }
}
