package com.vn9melody.openerp.modules.eventhub.grpc;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;

import com.vn9melody.openerp.modules.plugin.gateway.PluginDataProtocolRetirement;
import io.quarkus.test.junit.QuarkusTest;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * TASK-631 negative acceptance: every Core REST data-plane endpoint in the
 * deletion list must be gone (HTTP 404/410). Runs on the real PostgreSQL test
 * profile; no H2, no mocked servlet layer. The typed replacements are covered
 * by {@link CrossPluginCommandGrpcAdapterTest} and the Kafka/outbox tests.
 */
@QuarkusTest
class RemovedRestDataEndpointsTest {

    @ParameterizedTest
    @ValueSource(strings = {
            "/api/v1/internal/entity-write",
            "/api/v1/internal/entity-write/target-plugin",
            "/api/v1/internal/cross-plugin-writes",
            "/api/v1/internal/cross-plugin-writes/status",
            "/api/v1/internal/workflow/instances",
            "/api/v1/internal/workflow/tasks/00000000-0000-0000-0000-000000000001/actions",
            "/api/v1/internal/tenants",
            "/api/v1/internal/plugin-events",
            "/api/v1/internal/tenant-admins",
            "/internal/system-catalog/snapshot",
            "/internal/system-catalog/sync",
            "/internal/system-catalog/tenant-sync"
    })
    @DisplayName("removed REST POST data path returns 404/410")
    void removedPostPaths(String path) {
        given().contentType("application/json").body("{}")
                .when().post(path)
                .then().statusCode(org.hamcrest.Matchers.anyOf(
                        org.hamcrest.Matchers.is(404), org.hamcrest.Matchers.is(410)));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "/api/v1/internal/workflow/instances/00000000-0000-0000-0000-000000000001",
            "/api/v1/internal/tenants",
            "/api/v1/internal/employees/00000000-0000-0000-0000-000000000001/offboarding-check",
            "/api/v1/internal/tenant-admins"
    })
    @DisplayName("removed REST GET data path returns 404/410")
    void removedGetPaths(String path) {
        given().when().get(path)
                .then().statusCode(org.hamcrest.Matchers.anyOf(
                        org.hamcrest.Matchers.is(404), org.hamcrest.Matchers.is(410)));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "/api/v1/internal/scope-projections/aaaaaaaa-1111-4111-8111-111111111111/"
                    + "bbbbbbbb-2222-4222-8222-222222222222",
            "/api/v1/internal/department-closure/aaaaaaaa-1111-4111-8111-111111111111"
    })
    @DisplayName("removed REST PUT data path returns 404/410")
    void removedPutPaths(String path) {
        given().contentType("application/json").body("{}")
                .when().put(path)
                .then().statusCode(org.hamcrest.Matchers.anyOf(
                        org.hamcrest.Matchers.is(404), org.hamcrest.Matchers.is(410)));
    }

    @Test
    @DisplayName("removed platform replay trigger returns 404/410")
    void removedReplayTrigger() {
        given().contentType("application/json").body("{}")
                .when().post("/api/v1/platform/cross-plugin-writes/"
                        + UUID.randomUUID() + "/replay")
                .then().statusCode(org.hamcrest.Matchers.anyOf(
                        org.hamcrest.Matchers.is(404), org.hamcrest.Matchers.is(410)));
    }

    @Test
    @DisplayName("removed catalog platform triggers return 404/410")
    void removedCatalogTriggers() {
        given().contentType("application/json").body("{}")
                .when().post("/api/v1/platform/plugins/catalog/fanout")
                .then().statusCode(org.hamcrest.Matchers.anyOf(
                        org.hamcrest.Matchers.is(404), org.hamcrest.Matchers.is(410)));
        given().contentType("application/json").body("{}")
                .when().post("/api/v1/platform/plugins/catalog/tenants/"
                        + UUID.randomUUID() + "/sync")
                .then().statusCode(org.hamcrest.Matchers.anyOf(
                        org.hamcrest.Matchers.is(404), org.hamcrest.Matchers.is(410)));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "/api/v1/internal/entity-write",
            "/api/v1/internal/entity-write/target-plugin",
            "/api/v1/employee/internal/entity-write",
            "/api/v1/catalog/internal/entity-write",
            "/api/v1/internal/cross-plugin-writes",
            "/api/v1/internal/cross-plugin-writes/status",
            "/api/v1/internal/cross-plugin-writes/applied",
            "/api/v1/internal/cross-plugin-writes/failed",
            "/api/v1/internal/cross-plugin-writes/replay"
    })
    @DisplayName("retired entity-write/cross-plugin-writes proxy answers 410 ENTITY_WRITE_PROXY_RETIRED, not 405")
    void retiredProxyPaths(String path) {
        given().contentType("application/json").body("{}")
                .when().post(path)
                .then().statusCode(410)
                .body("code", is(PluginDataProtocolRetirement.ENTITY_WRITE_PROXY_RETIRED))
                .body("success", is(false));
    }

    @Test
    @DisplayName("a removed data path does not fall back to a 2xx success envelope")
    void noSuccessFallback() {
        given().contentType("application/json").body("{}")
                .when().post("/api/v1/internal/cross-plugin-writes")
                .then().statusCode(not(200));
    }
}
