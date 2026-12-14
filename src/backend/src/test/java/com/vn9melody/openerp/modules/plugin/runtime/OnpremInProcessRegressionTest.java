package com.vn9melody.openerp.modules.plugin.runtime;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;

import com.vn9melody.openerp.core.security.JwtTokenService;
import com.vn9melody.openerp.modules.plugin.api.PluginErrorCode;
import com.vn9melody.openerp.support.S2EngineFixtures;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.QuarkusTestProfile;
import io.quarkus.test.junit.TestProfile;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.transaction.Transactional;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * TASK-612 regression: the SINGLE_COMPANY on-premise runtime serves plugin
 * requests in-process through the same tenant ledger as SaaS. This class proves
 * the gate uses the authenticated token tenant (never the client header) and
 * keeps tenants isolated on the real PostgreSQL test database.
 *
 * <p>The in-process runtime mode is the deployment shape used by
 * {@code SINGLE_COMPANY}; the shared test database keeps the default
 * {@code SAAS} deployment row so this regression does not mutate global state.</p>
 */
@QuarkusTest
@TestProfile(OnpremInProcessRegressionTest.InProcessProfile.class)
class OnpremInProcessRegressionTest {

    @Inject
    EntityManager em;

    @Inject
    JwtTokenService jwtTokenService;

    private UUID tenantA;
    private UUID tenantB;
    private UUID catalogId;
    private String pluginKey;

    @BeforeEach
    @Transactional
    void setUp() {
        String suffix = S2EngineFixtures.suffix();
        tenantA = S2EngineFixtures.insertTenant(em, suffix + "-a");
        tenantB = S2EngineFixtures.insertTenant(em, suffix + "-b");
        pluginKey = "inproc-" + suffix;
        catalogId = UUID.randomUUID();
        em.createNativeQuery("""
                        INSERT INTO plugin_catalog (id, plugin_key, name_key, description_key, visibility)
                        VALUES (?1, ?2, 'INPROC_NAME', 'INPROC_DESCRIPTION', 'PLATFORM')
                        """)
                .setParameter(1, catalogId)
                .setParameter(2, pluginKey)
                .executeUpdate();
        em.createNativeQuery("""
                        INSERT INTO tenant_plugins
                            (id, tenant_id, catalog_id, plugin_key, status, storage_model)
                        VALUES (gen_random_uuid(), ?1, ?2, ?3, 'ACTIVE', 'DEDICATED_SCHEMA')
                        """)
                .setParameter(1, tenantA)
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
        em.createNativeQuery("DELETE FROM tenants WHERE id IN (?1, ?2)")
                .setParameter(1, tenantA).setParameter(2, tenantB).executeUpdate();
    }

    @Test
    @DisplayName("in-process gate dispatches an ACTIVE tenant plugin and ignores a spoofed tenant header")
    void dispatchUsesTokenTenant() {
        given().header("X-Plugin-Service-Token", token(tenantA))
                .header("X-Tenant-Id", tenantB.toString())
                .when().get(probePath())
                .then().statusCode(200)
                .body("dispatch", equalTo(true))
                .body("plugin", equalTo(pluginKey))
                .body("tenant", equalTo(tenantA.toString()));
    }

    @Test
    @DisplayName("a plugin ledger from tenant A does not authorize tenant B (SaaS isolation)")
    void tenantBLedgerMissingIsDenied() {
        given().header("X-Plugin-Service-Token", token(tenantB))
                .when().get(probePath())
                .then().statusCode(403)
                .body("success", equalTo(false))
                .body("code", equalTo(PluginErrorCode.PLUGIN_DISABLED_FOR_TENANT));
    }

    @Test
    @DisplayName("in-process API requires an authenticated identity")
    void missingTokenIsDenied() {
        given().when().get(probePath())
                .then().statusCode(401);
    }

    private String probePath() {
        return "/api/v1/plugins/runtime/" + pluginKey + "/api/v1/test/inprocess-probe";
    }

    private String token(UUID tenant) {
        return jwtTokenService.generatePluginServiceToken(tenant, pluginKey, "TENANT",
                Duration.ofMinutes(5));
    }

    public static class InProcessProfile implements QuarkusTestProfile {
        @Override
        public Map<String, String> getConfigOverrides() {
            try {
                Path directory = Files.createTempDirectory("s21-inproc-bundle");
                Path manifest = directory.resolve("s21-inproc-probe.json");
                Files.writeString(manifest, """
                        {"schema_version":"2.1","version":"1.0.0",
                         "core_version_compatibility":">=1.0.0 <2.0.0"}
                        """);
                Path bundle = directory.resolve("onprem-bundle.json");
                Files.writeString(bundle, """
                        {"bundle_version":"test","app_version":"1.0.0","plugins":[
                          {"key":"s21-inproc-probe","version":"1.0.0",
                           "manifest_path":"%s","default":false,"locked":false}
                        ]}
                        """.formatted(manifest.toAbsolutePath().toString().replace('\\', '/')));
                return Map.of(
                        "openerp.plugin.runtime.mode", "inprocess",
                        "openerp.plugin.bundle-manifest", bundle.toAbsolutePath().toString(),
                        "openerp.plugin.manifests.dir", directory.toAbsolutePath().toString());
            } catch (IOException e) {
                throw new IllegalStateException("Cannot prepare the in-process bundle fixture", e);
            }
        }
    }
}
