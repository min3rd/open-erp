package com.vn9melody.openerp.modules.plugin.runtime;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;

import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.QuarkusTestProfile;
import io.quarkus.test.junit.TestProfile;
import io.restassured.http.ContentType;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * HANDOFF-S21-026 M-10: the public runtime gateway rejects the dispatch-only
 * command path before auth/ledger/forward. No plugin token is sent, so a 403
 * (not 401) proves the path check runs first.
 */
@QuarkusTest
@TestProfile(PluginRuntimeDispatchOnlyHttpTest.ContainerProfile.class)
class PluginRuntimeDispatchOnlyHttpTest {

    private static final String RUNTIME = "/api/v1/plugins/runtime/employee/";

    @Test
    @DisplayName("direct internal-entity-write path is 403 PLUGIN_RUNTIME_PATH_FORBIDDEN")
    void directCommandPathForbidden() {
        given().contentType(ContentType.JSON).body("{}")
                .when().post(RUNTIME + "internal-entity-write")
                .then().statusCode(403)
                .body("success", equalTo(false))
                .body("code", equalTo("PLUGIN_RUNTIME_PATH_FORBIDDEN"));
    }

    @Test
    @DisplayName("percent-encoded and plugin-prefixed variants are also 403")
    void encodedCommandPathForbidden() {
        given().contentType(ContentType.JSON).body("{}")
                .when().post(RUNTIME + "api/v1/employee/internal%2Dentity-write")
                .then().statusCode(403)
                .body("code", equalTo("PLUGIN_RUNTIME_PATH_FORBIDDEN"));

        given().contentType(ContentType.JSON).body("{}")
                .when().post(RUNTIME + "api/v1/internal/entity-write")
                .then().statusCode(403)
                .body("code", equalTo("PLUGIN_RUNTIME_PATH_FORBIDDEN"));

        // D-20: the plugin-scoped legacy target is dispatch-only too.
        given().contentType(ContentType.JSON).body("{}")
                .when().post(RUNTIME + "api/v1/employee/internal/entity-write")
                .then().statusCode(403)
                .body("code", equalTo("PLUGIN_RUNTIME_PATH_FORBIDDEN"));
    }

    public static class ContainerProfile implements QuarkusTestProfile {
        @Override
        public Map<String, String> getConfigOverrides() {
            // Explicit: an earlier in-process profile must never leak into this
            // class and make the on-prem catalog seeder expect a bundle.
            return Map.of("openerp.plugin.runtime.mode", "container");
        }
    }
}
