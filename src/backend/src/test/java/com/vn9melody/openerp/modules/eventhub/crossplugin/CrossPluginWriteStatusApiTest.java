package com.vn9melody.openerp.modules.eventhub.crossplugin;

import static com.vn9melody.openerp.modules.eventhub.crossplugin.CrossPluginWriteTestSupport.PRODUCER_PLUGIN;
import static com.vn9melody.openerp.modules.eventhub.crossplugin.CrossPluginWriteTestSupport.TARGET_ENTITY;
import static com.vn9melody.openerp.modules.eventhub.crossplugin.CrossPluginWriteTestSupport.TARGET_PLUGIN;
import static com.vn9melody.openerp.modules.eventhub.crossplugin.CrossPluginWriteTestSupport.TENANT_A;
import static com.vn9melody.openerp.modules.eventhub.crossplugin.CrossPluginWriteTestSupport.TENANT_B;
import static io.restassured.RestAssured.given;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vn9melody.openerp.core.security.JwtTokenService;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.QuarkusTestProfile;
import io.quarkus.test.junit.TestProfile;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.transaction.Transactional;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * TASK-622 / V-API-35: producer status API on real PostgreSQL. Covers the four
 * contract statuses, request order/deduplication, tenant/plugin isolation,
 * validation and the no-record guarantee.
 */
@QuarkusTest
@TestProfile(CrossPluginWriteStatusApiTest.StatusProfile.class)
class CrossPluginWriteStatusApiTest {

    private static final String SERVICE_TOKEN_HEADER = "X-Plugin-Service-Token";
    private static final String STATUS_PATH = "/api/v1/internal/cross-plugin-writes/status";

    @Inject
    EntityManager entityManager;

    @Inject
    ObjectMapper objectMapper;

    @Inject
    JwtTokenService jwtTokenService;

    @Inject
    CrossPluginWriteService writeService;

    @BeforeEach
    @Transactional
    void setUp() {
        CrossPluginWriteTestSupport.createTargetTable(entityManager);
        CrossPluginWriteTestSupport.cleanup(entityManager);
        CrossPluginWriteTestSupport.seedRegistry(entityManager, TARGET_ENTITY);
    }

    @Test
    @DisplayName("returns PENDING, APPLIED, FAILED and NOT_FOUND in request order without leaking the record")
    void fourStatusesInRequestOrder() {
        Created pending = createRequest("status-pending-" + UUID.randomUUID());
        Created applied = createRequest("status-applied-" + UUID.randomUUID());
        Created failed = createRequest("status-failed-" + UUID.randomUUID());
        settleApplied(applied.eventId(), "employee-1001");
        settleFailed(failed.eventId(), "CROSS_PLUGIN_WRITE_TARGET_APPLY_FAILED");
        String missing = "status-missing-" + UUID.randomUUID();

        Response response = given().contentType(ContentType.JSON)
                .header(SERVICE_TOKEN_HEADER, serviceToken(TENANT_A, PRODUCER_PLUGIN))
                .body(Map.of("idempotency_keys",
                        List.of(failed.key(), applied.key(), pending.key(), missing)))
                .when().post(STATUS_PATH);

        response.then().statusCode(200)
                .body("success", equalTo(true))
                .body("code", equalTo(CrossPluginWriteCode.CROSS_PLUGIN_WRITE_STATUS_SUCCESS))
                .body("params", notNullValue())
                .body("data.items", hasSize(4))
                .body("data.items[0].idempotency_key", equalTo(failed.key()))
                .body("data.items[0].status", equalTo("FAILED"))
                .body("data.items[0].error_code",
                        equalTo("CROSS_PLUGIN_WRITE_TARGET_APPLY_FAILED"))
                .body("data.items[0].aggregate_id", nullValue())
                .body("data.items[0].settled_at", notNullValue())
                .body("data.items[1].idempotency_key", equalTo(applied.key()))
                .body("data.items[1].status", equalTo("APPLIED"))
                .body("data.items[1].aggregate_id", equalTo("employee-1001"))
                .body("data.items[2].idempotency_key", equalTo(pending.key()))
                .body("data.items[2].status", equalTo("PENDING"))
                .body("data.items[2].event_id", equalTo(pending.eventId().toString()))
                .body("data.items[2].settled_at", nullValue())
                .body("data.items[3].status", equalTo("NOT_FOUND"))
                .body("data.items[3].event_id", nullValue())
                .body("data.items[3].target_plugin", nullValue());

        String body = response.asString();
        assertTrue(body.contains("\"idempotency_key\""));
        assertFalse(body.contains("\"record\""), "Status response must not expose the record");
        assertFalse(body.contains("S21-STATUS-PII"), "Mapped values must not leak");
        assertFalse(body.contains("answers"), "Form answers are not part of the status contract");
    }

    @Test
    @DisplayName("duplicate keys in one request are answered once, preserving first-seen order")
    void duplicateKeysAreDeduplicated() {
        Created created = createRequest("status-dedupe-" + UUID.randomUUID());

        given().contentType(ContentType.JSON)
                .header(SERVICE_TOKEN_HEADER, serviceToken(TENANT_A, PRODUCER_PLUGIN))
                .body(Map.of("idempotency_keys", List.of(created.key(), created.key())))
                .when().post(STATUS_PATH)
                .then().statusCode(200)
                .body("data.items", hasSize(1))
                .body("data.items[0].idempotency_key", equalTo(created.key()));
    }

    @Test
    @DisplayName("a request the relay could not publish is reported FAILED with OUTBOX_DLQ")
    void outboxDlqIsReportedAsFailed() {
        Created created = createRequest("status-dlq-" + UUID.randomUUID());
        QuarkusTransaction.requiringNew().run(() ->
                entityManager.createNativeQuery(
                                "UPDATE event_outbox SET status = 'DLQ' WHERE id = ?1")
                        .setParameter(1, created.eventId())
                        .executeUpdate());

        given().contentType(ContentType.JSON)
                .header(SERVICE_TOKEN_HEADER, serviceToken(TENANT_A, PRODUCER_PLUGIN))
                .body(Map.of("idempotency_keys", List.of(created.key())))
                .when().post(STATUS_PATH)
                .then().statusCode(200)
                .body("data.items[0].status", equalTo("FAILED"))
                .body("data.items[0].error_code",
                        equalTo(CrossPluginWriteCode.CROSS_PLUGIN_WRITE_OUTBOX_DLQ))
                .body("data.items[0].settled_at", nullValue());
    }

    @Test
    @DisplayName("tenant B cannot see tenant A's key and another plugin cannot see the form's key")
    void tenantAndProducerIsolation() {
        Created created = createRequest("status-isolation-" + UUID.randomUUID());

        given().contentType(ContentType.JSON)
                .header(SERVICE_TOKEN_HEADER, serviceToken(TENANT_A, PRODUCER_PLUGIN))
                .body(Map.of("idempotency_keys", List.of(created.key())))
                .when().post(STATUS_PATH)
                .then().statusCode(200)
                .body("data.items[0].status", equalTo("PENDING"));

        given().contentType(ContentType.JSON)
                .header(SERVICE_TOKEN_HEADER, serviceToken(TENANT_B, PRODUCER_PLUGIN))
                .body(Map.of("idempotency_keys", List.of(created.key())))
                .when().post(STATUS_PATH)
                .then().statusCode(200)
                .body("data.items[0].status", equalTo("NOT_FOUND"));

        given().contentType(ContentType.JSON)
                .header(SERVICE_TOKEN_HEADER, serviceToken(TENANT_A, "employee"))
                .body(Map.of("idempotency_keys", List.of(created.key())))
                .when().post(STATUS_PATH)
                .then().statusCode(200)
                .body("data.items[0].status", equalTo("NOT_FOUND"));
    }

    @Test
    @DisplayName("empty, blank and oversized batches are rejected with the error envelope")
    void validationFailures() {
        given().contentType(ContentType.JSON)
                .header(SERVICE_TOKEN_HEADER, serviceToken(TENANT_A, PRODUCER_PLUGIN))
                .body(Map.of("idempotency_keys", List.of()))
                .when().post(STATUS_PATH)
                .then().statusCode(400)
                .body("success", equalTo(false))
                .body("code", equalTo(CrossPluginWriteCode.CROSS_PLUGIN_WRITE_STATUS_INVALID))
                .body("params.field", equalTo("idempotency_keys"))
                .body("errors", notNullValue())
                .body("timestamp", notNullValue());

        given().contentType(ContentType.JSON)
                .header(SERVICE_TOKEN_HEADER, serviceToken(TENANT_A, PRODUCER_PLUGIN))
                .body(Map.of("idempotency_keys", List.of(" ")))
                .when().post(STATUS_PATH)
                .then().statusCode(400)
                .body("code", equalTo(CrossPluginWriteCode.CROSS_PLUGIN_WRITE_STATUS_INVALID));

        List<String> tooMany = new ArrayList<>();
        for (int i = 0; i < 11; i++) {
            tooMany.add("status-" + i + "-" + UUID.randomUUID());
        }
        given().contentType(ContentType.JSON)
                .header(SERVICE_TOKEN_HEADER, serviceToken(TENANT_A, PRODUCER_PLUGIN))
                .body(Map.of("idempotency_keys", tooMany))
                .when().post(STATUS_PATH)
                .then().statusCode(400)
                .body("code", equalTo(CrossPluginWriteCode.CROSS_PLUGIN_WRITE_STATUS_TOO_MANY))
                .body("params.max_keys", equalTo(10))
                .body("params.received", equalTo(11));
    }

    @Test
    @DisplayName("the status endpoint requires a service token and rejects the fanout token")
    void authenticationRequired() {
        given().contentType(ContentType.JSON)
                .body(Map.of("idempotency_keys", List.of("status-" + UUID.randomUUID())))
                .when().post(STATUS_PATH)
                .then().statusCode(401)
                .body("code", equalTo("UNAUTHORIZED"));

        given().contentType(ContentType.JSON)
                .header("X-Plugin-Fanout-Token", "test-fanout-token")
                .header("X-Plugin-Key", PRODUCER_PLUGIN)
                .body(Map.of("idempotency_keys", List.of("status-" + UUID.randomUUID())))
                .when().post(STATUS_PATH)
                .then().statusCode(403)
                .body("code", equalTo(CrossPluginWriteCode.CROSS_PLUGIN_WRITE_FANOUT_FORBIDDEN));
    }

    private String serviceToken(UUID tenantId, String pluginKey) {
        return jwtTokenService.generatePluginServiceToken(tenantId, pluginKey, "TENANT",
                Duration.ofMinutes(5));
    }

    private record Created(UUID eventId, String key) {
    }

    private Created createRequest(String idempotencyKey) {
        com.fasterxml.jackson.databind.node.ObjectNode mapped = objectMapper.createObjectNode();
        mapped.put("code", "S21-001");
        mapped.put("note", "S21-STATUS-PII");
        UUID eventId = QuarkusTransaction.requiringNew().call(() ->
                writeService.request(TENANT_A, PRODUCER_PLUGIN, TARGET_PLUGIN, TARGET_ENTITY,
                        mapped, idempotencyKey).eventId());
        return new Created(eventId, idempotencyKey);
    }

    private void settleApplied(UUID eventId, String aggregateId) {
        QuarkusTransaction.requiringNew().run(() ->
                writeService.applied(TENANT_A, TARGET_PLUGIN, eventId, aggregateId));
    }

    private void settleFailed(UUID eventId, String errorCode) {
        QuarkusTransaction.requiringNew().run(() ->
                writeService.failed(TENANT_A, TARGET_PLUGIN, eventId, errorCode));
    }

    public static class StatusProfile implements QuarkusTestProfile {
        @Override
        public Map<String, String> getConfigOverrides() {
            return Map.of(
                    "openerp.outbox.enabled", "true",
                    "openerp.outbox.transport", "noop",
                    "openerp.outbox.relay-interval-seconds", "3600",
                    "openerp.cross-plugin-write.retry.enabled", "false",
                    "openerp.cross-plugin-write.kafka-consumer.enabled", "false",
                    "openerp.cross-plugin-write.ack-timeout.enabled", "false",
                    "openerp.cross-plugin-write.status.max-keys", "10");
        }
    }
}
