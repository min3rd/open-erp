package com.vn9melody.openerp.modules.plugin.data;

import static io.restassured.RestAssured.given;

import com.vn9melody.openerp.support.S2EngineFixtures;
import io.quarkus.narayana.jta.QuarkusTransaction;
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
 * TASK-640: with the descriptor gRPC data plane deleted (one canonical
 * {@code openerp.crossplugin.v1} proto only), the rollback checks stay on the
 * REST-proxy-removal contract. Runs on the real PostgreSQL test database
 * (no H2, no mocked DataSource).
 */
@QuarkusTest
@TestProfile(PluginDataProtocolRetirementTest.DirectModeProfile.class)
class PluginDataProtocolRetirementTest {

    @Inject
    EntityManager em;

    @Inject
    com.vn9melody.openerp.core.security.JwtTokenService jwtTokenService;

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
    @DisplayName("TASK-631: the internal entity-write proxy route no longer exists for DIRECT plugins")
    void proxyRouteRemovedForDirectPlugin() {
        String token = jwtTokenService.generatePluginServiceToken(tenantId, pluginKey, "TENANT",
                Duration.ofMinutes(5));
        given().contentType(ContentType.JSON)
                .header("X-Plugin-Service-Token", token)
                .body(Map.of(
                        "entity_name", "Thing",
                        "record", Map.of("code", "X"),
                        "idempotency_key", "retire-proxy-1"))
                .when().post("/api/v1/internal/entity-write/target-plugin")
                .then().statusCode(404);
    }

    @Test
    @DisplayName("TASK-631: GATEWAY rollback uses gRPC, not a revived REST proxy route")
    void gatewayRollbackHasNoRestProxy() {
        QuarkusTransaction.requiringNew().run(() ->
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
                .then().statusCode(404);
    }

    public static class DirectModeProfile implements QuarkusTestProfile {
        @Override
        public Map<String, String> getConfigOverrides() {
            return Map.of("openerp.plugin.db.direct-enabled", "true");
        }
    }
}
