package com.vn9melody.openerp.modules.plugin.runtime;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;

import com.vn9melody.openerp.core.security.JwtTokenService;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.QuarkusTestProfile;
import io.quarkus.test.junit.TestProfile;
import io.restassured.http.ContentType;
import jakarta.inject.Inject;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * HANDOFF-S21-026 M-10/S-35: the in-process gate blocks the dispatch-only path
 * before the public-asset shortcut/auth, and a dispatch token cannot be replayed
 * against another internal path.
 */
@QuarkusTest
@TestProfile(PluginInProcessDispatchOnlyHttpTest.InProcessProfile.class)
class PluginInProcessDispatchOnlyHttpTest {

    private static final String RUNTIME = "/api/v1/plugins/runtime/employee/";

    @Inject
    JwtTokenService jwtTokenService;

    @Test
    @DisplayName("dispatch-only path is 403 before auth, even without any identity")
    void commandPathForbiddenBeforeAuth() {
        given().contentType(ContentType.JSON).body("{}")
                .when().post(RUNTIME + "internal-entity-write")
                .then().statusCode(403)
                .body("success", equalTo(false))
                .body("code", equalTo("PLUGIN_RUNTIME_PATH_FORBIDDEN"));
    }

    @Test
    @DisplayName("D-20 plugin-scoped legacy path is 403 before auth in-process")
    void pluginScopedLegacyPathForbiddenBeforeAuth() {
        given().contentType(ContentType.JSON).body("{}")
                .when().post(RUNTIME + "api/v1/employee/internal/entity-write")
                .then().statusCode(403)
                .body("success", equalTo(false))
                .body("code", equalTo("PLUGIN_RUNTIME_PATH_FORBIDDEN"));
    }

    @Test
    @DisplayName("a dispatch token is rejected on a non-dispatch internal path")
    void dispatchTokenRejectedOutsideDispatchPath() {
        String dispatchToken = jwtTokenService.generatePluginDispatchToken(
                UUID.randomUUID(), "employee", UUID.randomUUID(), Duration.ofSeconds(30));

        given().contentType(ContentType.JSON).body("{}")
                .header("X-Plugin-Service-Token", dispatchToken)
                .when().post(RUNTIME + "internal/tenant/bootstrap")
                .then().statusCode(401)
                .body("code", equalTo("UNAUTHORIZED"));
    }

    public static class InProcessProfile implements QuarkusTestProfile {
        @Override
        public Map<String, String> getConfigOverrides() {
            try {
                Path directory = Files.createTempDirectory("s21-gate-bundle");
                Path manifest = directory.resolve("s21-gate-probe.json");
                Files.writeString(manifest, """
                        {"schema_version":"2.1","version":"1.0.0",
                         "core_version_compatibility":">=1.0.0 <2.0.0"}
                        """);
                Path bundle = directory.resolve("onprem-bundle.json");
                Files.writeString(bundle, """
                        {"bundle_version":"test","app_version":"1.0.0","plugins":[
                          {"key":"s21-gate-probe","version":"1.0.0",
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
