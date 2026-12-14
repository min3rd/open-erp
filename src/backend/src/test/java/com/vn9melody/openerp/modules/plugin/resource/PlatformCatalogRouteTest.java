package com.vn9melody.openerp.modules.plugin.resource;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.notNullValue;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import com.vn9melody.openerp.core.enums.PlatformAdminRole;
import com.vn9melody.openerp.core.enums.PlatformAdminStatus;
import com.vn9melody.openerp.core.enums.TenantStatus;
import com.vn9melody.openerp.core.security.PasswordHashService;
import com.vn9melody.openerp.modules.platform.PlatformTestSupport;
import com.vn9melody.openerp.modules.plugin.api.PluginErrorCode;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.redis.datasource.RedisDataSource;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * BUG-327 regression: the former literal
 * {@code /api/v1/platform/plugins/catalog} fan-out resource shadowed the
 * template {@code /api/v1/platform/plugins/{pluginKey}} subtree. Catalog mode,
 * credential and installation endpoints must route exactly like every other
 * plugin key.
 */
@QuarkusTest
class PlatformCatalogRouteTest {

    private static final String SA_EMAIL = PlatformTestSupport.PREFIX + "catalog-route-sa@example.com";

    @Inject
    EntityManager entityManager;

    @Inject
    PasswordHashService passwordHashService;

    @Inject
    RedisDataSource redis;

    private String superToken;
    private UUID tenantId;

    @BeforeEach
    void setUp() {
        QuarkusTransaction.requiringNew().run(() -> {
            PlatformTestSupport.cleanup(entityManager);
            PlatformTestSupport.createPlatformAdmin(SA_EMAIL, PlatformAdminRole.SUPER_ADMIN,
                    PlatformAdminStatus.ACTIVE, passwordHashService);
        });
        PlatformTestSupport.clearRedis(redis);
        superToken = given().contentType(ContentType.JSON)
                .body(Map.of("email", SA_EMAIL, "password", PlatformTestSupport.PASSWORD))
                .when().post("/api/v1/auth/login")
                .then().statusCode(200).extract().path("data.access_token");
        assertNotNull(superToken);
        tenantId = QuarkusTransaction.requiringNew().call(() -> {
            var tenant = PlatformTestSupport.createTenant(
                    "s21-catalog-route-" + UUID.randomUUID().toString().substring(0, 8),
                    TenantStatus.ACTIVE);
            seedPlugin("catalog", tenant.id);
            seedPlugin("employee", tenant.id);
            return tenant.id;
        });
    }

    @Test
    @DisplayName("catalog data-access-mode routes to the template resource, not a shadowing literal")
    void catalogModeApiMatches() {
        given().header("Authorization", "Bearer " + superToken)
                .contentType(ContentType.JSON)
                .body(Map.of("mode", "GATEWAY", "reason", "BUG327_REGRESSION"))
                .when().post("/api/v1/platform/plugins/catalog/tenants/" + tenantId
                        + "/data-access-mode")
                .then().statusCode(200)
                .body("success", equalTo(true))
                .body("data.mode", equalTo("GATEWAY"));
    }

    @Test
    @DisplayName("employee data-access-mode keeps working (no regression)")
    void employeeModeApiMatches() {
        given().header("Authorization", "Bearer " + superToken)
                .contentType(ContentType.JSON)
                .body(Map.of("mode", "GATEWAY", "reason", "BUG327_REGRESSION"))
                .when().post("/api/v1/platform/plugins/employee/tenants/" + tenantId
                        + "/data-access-mode")
                .then().statusCode(200)
                .body("data.mode", equalTo("GATEWAY"));
    }

    @Test
    @DisplayName("catalog detail and installations endpoints are reachable")
    void catalogReadEndpointsMatch() {
        given().header("Authorization", "Bearer " + superToken)
                .when().get("/api/v1/platform/plugins/catalog")
                .then().statusCode(200)
                .body("success", equalTo(true))
                .body("data.plugin_key", equalTo("catalog"));

        given().header("Authorization", "Bearer " + superToken)
                .when().get("/api/v1/platform/plugins/catalog/installations")
                .then().statusCode(200)
                .body("success", equalTo(true))
                .body("data.items", notNullValue());
    }

    @Test
    @DisplayName("catalog fan-out endpoint keeps its URL and reaches the service")
    void catalogFanoutEndpointKeepsUrl() {
        // A routing 404 (BUG-327) has no business code. Reaching the service
        // proves the route; the service itself returns PLUGIN_NOT_INSTALLED
        // because this fixture does not install catalog on the system tenant.
        given().header("Authorization", "Bearer " + superToken)
                .contentType(ContentType.JSON).body("{}")
                .when().post("/api/v1/platform/plugins/catalog/fanout")
                .then().statusCode(404)
                .body("code", equalTo(PluginErrorCode.PLUGIN_NOT_INSTALLED));
    }

    private void seedPlugin(String pluginKey, UUID tenant) {
        Object catalogIdRow = entityManager.createNativeQuery("""
                        INSERT INTO plugin_catalog
                            (id, plugin_key, name_key, description_key, visibility, catalog_status)
                        VALUES (gen_random_uuid(), ?1, ?2, ?2, 'PLATFORM', 'ACTIVE')
                        ON CONFLICT (plugin_key) DO UPDATE SET catalog_status = 'ACTIVE'
                        RETURNING id
                        """)
                .setParameter(1, pluginKey)
                .setParameter(2, "S21_" + pluginKey.toUpperCase() + "_NAME")
                .getSingleResult();
        UUID catalogId = catalogIdRow instanceof UUID uuid ? uuid
                : UUID.fromString(String.valueOf(catalogIdRow));
        entityManager.createNativeQuery("""
                        INSERT INTO tenant_plugins
                            (id, tenant_id, catalog_id, plugin_key, status, installed_version)
                        VALUES (gen_random_uuid(), ?1, ?2, ?3, 'ACTIVE', '1.0.0')
                        ON CONFLICT (tenant_id, plugin_key) DO UPDATE
                            SET status = 'ACTIVE', installed_version = '1.0.0'
                        """)
                .setParameter(1, tenant)
                .setParameter(2, catalogId)
                .setParameter(3, pluginKey)
                .executeUpdate();
    }
}
