package com.vn9melody.openerp.modules.eventhub.crossplugin;

import static com.vn9melody.openerp.modules.eventhub.crossplugin.CrossPluginWriteTestSupport.PRODUCER_PLUGIN;
import static com.vn9melody.openerp.modules.eventhub.crossplugin.CrossPluginWriteTestSupport.TARGET_ENTITY;
import static com.vn9melody.openerp.modules.eventhub.crossplugin.CrossPluginWriteTestSupport.TARGET_PLUGIN;
import static com.vn9melody.openerp.modules.eventhub.crossplugin.CrossPluginWriteTestSupport.TENANT_A;
import static com.vn9melody.openerp.modules.eventhub.crossplugin.CrossPluginWriteTestSupport.TENANT_B;
import static io.restassured.RestAssured.given;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.notNullValue;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vn9melody.openerp.core.security.JwtTokenService;
import com.vn9melody.openerp.modules.eventhub.outbox.EventOutbox;
import com.vn9melody.openerp.modules.plugin.model.PluginOperationLog;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.QuarkusTestProfile;
import io.quarkus.test.junit.TestProfile;
import io.restassured.http.ContentType;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.transaction.Transactional;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * TASK-610 / BUG-326 internal command surface on real PostgreSQL: only a
 * PLUGIN_SERVICE JWT identifies the caller, the fanout token is rejected for
 * plugin-to-core, spoofed identity headers are 403 with a durable audit DENY,
 * and no outbox event is produced for a rejected caller.
 */
@QuarkusTest
@TestProfile(CrossPluginWriteInternalResourceTest.ResourceProfile.class)
class CrossPluginWriteInternalResourceTest {

    private static final String FANOUT_TOKEN = "test-fanout-token";
    private static final String SERVICE_TOKEN_HEADER = "X-Plugin-Service-Token";
    private static final String FANOUT_TOKEN_HEADER = "X-Plugin-Fanout-Token";
    private static final String PLUGIN_KEY_HEADER = "X-Plugin-Key";
    private static final String TENANT_HEADER = "X-Tenant-Id";
    private static final String BASE_PATH = "/api/v1/internal/cross-plugin-writes";
    private static final String OTHER_PLUGIN = "employee";

    @Inject
    EntityManager entityManager;

    @Inject
    ObjectMapper objectMapper;

    @Inject
    JwtTokenService jwtTokenService;

    @BeforeEach
    @Transactional
    void setUp() {
        CrossPluginWriteTestSupport.createTargetTable(entityManager);
        CrossPluginWriteTestSupport.cleanup(entityManager);
        CrossPluginWriteTestSupport.seedRegistry(entityManager, TARGET_ENTITY);
    }

    @Test
    @DisplayName("service JWT enqueues once, tenant comes from the token not the body")
    void serviceTokenEnqueuesOnce() {
        String key = "resource-" + UUID.randomUUID();
        Map<String, Object> body = body(TARGET_PLUGIN, TARGET_ENTITY, key);
        body.put("tenant_id", TENANT_B.toString()); // must be ignored

        String firstId = given().contentType(ContentType.JSON)
                .header(SERVICE_TOKEN_HEADER, serviceToken(TENANT_A, PRODUCER_PLUGIN))
                .body(body)
                .when().post(BASE_PATH)
                .then().statusCode(200)
                .body("success", equalTo(true))
                .body("code", equalTo(CrossPluginWriteCode.CROSS_PLUGIN_WRITE_ACCEPTED))
                .body("data.created", equalTo(true))
                .body("data.event_id", notNullValue())
                .extract().path("data.event_id");

        given().contentType(ContentType.JSON)
                .header(SERVICE_TOKEN_HEADER, serviceToken(TENANT_A, PRODUCER_PLUGIN))
                .body(body)
                .when().post(BASE_PATH)
                .then().statusCode(200)
                .body("code", equalTo(CrossPluginWriteCode.CROSS_PLUGIN_WRITE_DUPLICATE))
                .body("data.created", equalTo(false))
                .body("data.event_id", equalTo(firstId));

        EventOutbox event = QuarkusTransaction.requiringNew().call(() ->
                EventOutbox.findById(UUID.fromString(firstId)));
        assertNotNull(event);
        assertEquals(TENANT_A, event.tenantId, "Body tenant_id must never override the authenticated tenant");
        assertEquals(1L, outboxCount());
    }

    @Test
    @DisplayName("identity headers that match the service token are accepted, not trusted")
    void matchingIdentityHeadersAccepted() {
        given().contentType(ContentType.JSON)
                .header(SERVICE_TOKEN_HEADER, serviceToken(TENANT_A, PRODUCER_PLUGIN))
                .header(TENANT_HEADER, TENANT_A.toString())
                .header(PLUGIN_KEY_HEADER, PRODUCER_PLUGIN)
                .body(body(TARGET_PLUGIN, TARGET_ENTITY, "match-" + UUID.randomUUID()))
                .when().post(BASE_PATH)
                .then().statusCode(200)
                .body("code", equalTo(CrossPluginWriteCode.CROSS_PLUGIN_WRITE_ACCEPTED));
    }

    @Test
    @DisplayName("missing service identity is rejected")
    void missingTokenRejected() {
        given().contentType(ContentType.JSON)
                .header(TENANT_HEADER, TENANT_A.toString())
                .body(body(TARGET_PLUGIN, TARGET_ENTITY, "no-token-" + UUID.randomUUID()))
                .when().post(BASE_PATH)
                .then().statusCode(401)
                .body("success", equalTo(false))
                .body("code", equalTo("UNAUTHORIZED"));
    }

    @Test
    @DisplayName("fanout token without a service identity is rejected and audited as unauthenticated")
    void fanoutTokenRejected() {
        given().contentType(ContentType.JSON)
                .header(FANOUT_TOKEN_HEADER, FANOUT_TOKEN)
                .header(TENANT_HEADER, TENANT_B.toString())
                .header(PLUGIN_KEY_HEADER, PRODUCER_PLUGIN)
                .body(body(TARGET_PLUGIN, TARGET_ENTITY, "fanout-" + UUID.randomUUID()))
                .when().post(BASE_PATH)
                .then().statusCode(403)
                .body("success", equalTo(false))
                .body("code", equalTo(CrossPluginWriteCode.CROSS_PLUGIN_WRITE_FANOUT_FORBIDDEN))
                .body("message", notNullValue())
                .body("params", notNullValue())
                .body("errors", notNullValue())
                .body("timestamp", notNullValue());

        assertNoEnqueue(TENANT_B);
        PluginOperationLog audit = singleDeniedAudit();
        assertNull(audit.tenantId, "A fanout-only caller has no authenticated tenant");
        assertEquals(CrossPluginWriteService.PLUGIN_KEY_UNAUTHENTICATED, audit.pluginKey,
                "The spoofed X-Plugin-Key must never become audit identity");
        assertDenyDetail(audit, CrossPluginWriteService.DENY_REASON_FANOUT_TOKEN,
                CrossPluginWriteCode.CROSS_PLUGIN_WRITE_FANOUT_FORBIDDEN);
    }

    @Test
    @DisplayName("fanout token is rejected even with a valid service JWT and audited with real identity")
    void fanoutTokenRejectedWithServiceJwt() {
        given().contentType(ContentType.JSON)
                .header(SERVICE_TOKEN_HEADER, serviceToken(TENANT_A, PRODUCER_PLUGIN))
                .header(FANOUT_TOKEN_HEADER, FANOUT_TOKEN)
                .header(TENANT_HEADER, TENANT_B.toString())
                .header(PLUGIN_KEY_HEADER, OTHER_PLUGIN)
                .body(body(TARGET_PLUGIN, TARGET_ENTITY, "fanout-jwt-" + UUID.randomUUID()))
                .when().post(BASE_PATH)
                .then().statusCode(403)
                .body("code", equalTo(CrossPluginWriteCode.CROSS_PLUGIN_WRITE_FANOUT_FORBIDDEN));

        assertNoEnqueue(TENANT_B);
        PluginOperationLog audit = singleDeniedAudit();
        assertEquals(TENANT_A, audit.tenantId, "Audit must use the JWT tenant, never the header");
        assertEquals(PRODUCER_PLUGIN, audit.pluginKey, "Audit must use the JWT plugin, never the header");
        assertDenyDetail(audit, CrossPluginWriteService.DENY_REASON_FANOUT_TOKEN,
                CrossPluginWriteCode.CROSS_PLUGIN_WRITE_FANOUT_FORBIDDEN);
    }

    @Test
    @DisplayName("X-Tenant-Id that differs from the JWT tenant is 403 and never enqueues")
    void tenantHeaderSpoofRejected() {
        given().contentType(ContentType.JSON)
                .header(SERVICE_TOKEN_HEADER, serviceToken(TENANT_A, PRODUCER_PLUGIN))
                .header(TENANT_HEADER, TENANT_B.toString())
                .header(PLUGIN_KEY_HEADER, PRODUCER_PLUGIN)
                .body(body(TARGET_PLUGIN, TARGET_ENTITY, "tenant-spoof-" + UUID.randomUUID()))
                .when().post(BASE_PATH)
                .then().statusCode(403)
                .body("success", equalTo(false))
                .body("code", equalTo(CrossPluginWriteCode.CROSS_PLUGIN_WRITE_TENANT_MISMATCH));

        assertNoEnqueue(TENANT_B);
        PluginOperationLog audit = singleDeniedAudit();
        assertEquals(TENANT_A, audit.tenantId);
        assertEquals(PRODUCER_PLUGIN, audit.pluginKey);
        assertDenyDetail(audit, CrossPluginWriteService.DENY_REASON_TENANT_HEADER_MISMATCH,
                CrossPluginWriteCode.CROSS_PLUGIN_WRITE_TENANT_MISMATCH);
    }

    @Test
    @DisplayName("X-Plugin-Key that differs from the JWT plugin is 403 and never enqueues")
    void sourceHeaderSpoofRejected() {
        given().contentType(ContentType.JSON)
                .header(SERVICE_TOKEN_HEADER, serviceToken(TENANT_A, PRODUCER_PLUGIN))
                .header(TENANT_HEADER, TENANT_A.toString())
                .header(PLUGIN_KEY_HEADER, OTHER_PLUGIN)
                .body(body(TARGET_PLUGIN, TARGET_ENTITY, "source-spoof-" + UUID.randomUUID()))
                .when().post(BASE_PATH)
                .then().statusCode(403)
                .body("success", equalTo(false))
                .body("code", equalTo(CrossPluginWriteCode.CROSS_PLUGIN_WRITE_SOURCE_MISMATCH));

        assertNoEnqueue(TENANT_A);
        PluginOperationLog audit = singleDeniedAudit();
        assertEquals(TENANT_A, audit.tenantId);
        assertEquals(PRODUCER_PLUGIN, audit.pluginKey);
        assertDenyDetail(audit, CrossPluginWriteService.DENY_REASON_SOURCE_HEADER_MISMATCH,
                CrossPluginWriteCode.CROSS_PLUGIN_WRITE_SOURCE_MISMATCH);
    }

    @Test
    @DisplayName("same producer/target plugin is rejected")
    void samePluginRejected() {
        given().contentType(ContentType.JSON)
                .header(SERVICE_TOKEN_HEADER, serviceToken(TENANT_A, TARGET_PLUGIN))
                .body(body(TARGET_PLUGIN, TARGET_ENTITY, "same-" + UUID.randomUUID()))
                .when().post(BASE_PATH)
                .then().statusCode(400)
                .body("code", equalTo(CrossPluginWriteCode.CROSS_PLUGIN_WRITE_SAME_PLUGIN));
    }

    @Test
    @DisplayName("unregistered target entity is rejected")
    void unknownTargetRejected() {
        given().contentType(ContentType.JSON)
                .header(SERVICE_TOKEN_HEADER, serviceToken(TENANT_A, PRODUCER_PLUGIN))
                .body(body(TARGET_PLUGIN, "MissingEntity", "missing-" + UUID.randomUUID()))
                .when().post(BASE_PATH)
                .then().statusCode(404)
                .body("code", equalTo(CrossPluginWriteCode.CROSS_PLUGIN_WRITE_TARGET_NOT_FOUND));
    }

    @Test
    @DisplayName("target plugin settles once; non-target and unknown events are rejected")
    void settlesAppliedOnce() {
        UUID eventId = createRequest("settle-" + UUID.randomUUID());
        String url = BASE_PATH + "/" + eventId + "/applied";

        given().contentType(ContentType.JSON)
                .header(SERVICE_TOKEN_HEADER, serviceToken(TENANT_A, TARGET_PLUGIN))
                .body(Map.of("aggregate_id", "target-1"))
                .when().post(url)
                .then().statusCode(200)
                .body("code", equalTo(CrossPluginWriteCode.CROSS_PLUGIN_WRITE_APPLIED))
                .body("data.created", equalTo(true));

        given().contentType(ContentType.JSON)
                .header(SERVICE_TOKEN_HEADER, serviceToken(TENANT_A, TARGET_PLUGIN))
                .body(Map.of("aggregate_id", "target-1"))
                .when().post(url)
                .then().statusCode(200)
                .body("code", equalTo(CrossPluginWriteCode.CROSS_PLUGIN_WRITE_DUPLICATE));

        assertEquals(1L, ackCount(eventId, "form.entity.write.applied"));
    }

    @Test
    @DisplayName("non-target plugin cannot settle another plugin's request")
    void nonTargetCannotSettle() {
        UUID eventId = createRequest("non-target-" + UUID.randomUUID());
        given().contentType(ContentType.JSON)
                .header(SERVICE_TOKEN_HEADER, serviceToken(TENANT_A, PRODUCER_PLUGIN))
                .body(Map.of())
                .when().post(BASE_PATH + "/" + eventId + "/applied")
                .then().statusCode(403)
                .body("code", equalTo(CrossPluginWriteCode.CROSS_PLUGIN_WRITE_NOT_TARGET));
    }

    @Test
    @DisplayName("unknown request event and wrong tenant return 404 without leaking existence")
    void unknownEventAndCrossTenantRejected() {
        given().contentType(ContentType.JSON)
                .header(SERVICE_TOKEN_HEADER, serviceToken(TENANT_A, TARGET_PLUGIN))
                .body(Map.of())
                .when().post(BASE_PATH + "/" + UUID.randomUUID() + "/applied")
                .then().statusCode(404)
                .body("code", equalTo(CrossPluginWriteCode.CROSS_PLUGIN_WRITE_EVENT_NOT_FOUND));

        UUID eventId = createRequest("cross-tenant-" + UUID.randomUUID());
        given().contentType(ContentType.JSON)
                .header(SERVICE_TOKEN_HEADER, serviceToken(TENANT_B, TARGET_PLUGIN))
                .body(Map.of())
                .when().post(BASE_PATH + "/" + eventId + "/applied")
                .then().statusCode(404)
                .body("code", equalTo(CrossPluginWriteCode.CROSS_PLUGIN_WRITE_EVENT_NOT_FOUND));
    }

    @Test
    @DisplayName("failed settlement emits form.entity.write.failed with the error code")
    void failureSettlement() {
        UUID eventId = createRequest("fail-" + UUID.randomUUID());
        given().contentType(ContentType.JSON)
                .header(SERVICE_TOKEN_HEADER, serviceToken(TENANT_A, TARGET_PLUGIN))
                .body(Map.of("error_code", "TARGET_VALIDATION_FAILED"))
                .when().post(BASE_PATH + "/" + eventId + "/failed")
                .then().statusCode(200)
                .body("code", equalTo(CrossPluginWriteCode.CROSS_PLUGIN_WRITE_FAILED_REPORTED));

        assertEquals(1L, ackCount(eventId, "form.entity.write.failed"));
    }

    @Test
    @DisplayName("settlement endpoints reject the fanout token and produce no acknowledgement")
    void settlementRejectsFanoutToken() {
        UUID eventId = createRequest("settle-fanout-" + UUID.randomUUID());

        given().contentType(ContentType.JSON)
                .header(FANOUT_TOKEN_HEADER, FANOUT_TOKEN)
                .header(TENANT_HEADER, TENANT_A.toString())
                .header(PLUGIN_KEY_HEADER, TARGET_PLUGIN)
                .body(Map.of("aggregate_id", "target-1"))
                .when().post(BASE_PATH + "/" + eventId + "/applied")
                .then().statusCode(403)
                .body("code", equalTo(CrossPluginWriteCode.CROSS_PLUGIN_WRITE_FANOUT_FORBIDDEN));

        given().contentType(ContentType.JSON)
                .header(FANOUT_TOKEN_HEADER, FANOUT_TOKEN)
                .header(TENANT_HEADER, TENANT_A.toString())
                .header(PLUGIN_KEY_HEADER, TARGET_PLUGIN)
                .body(Map.of("error_code", "TARGET_VALIDATION_FAILED"))
                .when().post(BASE_PATH + "/" + eventId + "/failed")
                .then().statusCode(403)
                .body("code", equalTo(CrossPluginWriteCode.CROSS_PLUGIN_WRITE_FANOUT_FORBIDDEN));

        assertEquals(0L, ackCount(eventId, "form.entity.write.applied"));
        assertEquals(0L, ackCount(eventId, "form.entity.write.failed"));
        assertEquals(2, deniedAudits().size());
    }

    @Test
    @DisplayName("M-11: a producer without a manifest grant is 403 with a DENY audit and no event")
    void producerWithoutManifestGrantRejected() {
        given().contentType(ContentType.JSON)
                .header(SERVICE_TOKEN_HEADER, serviceToken(TENANT_A, OTHER_PLUGIN))
                .body(body(TARGET_PLUGIN, TARGET_ENTITY, "producer-deny-" + UUID.randomUUID()))
                .when().post(BASE_PATH)
                .then().statusCode(403)
                .body("success", equalTo(false))
                .body("code", equalTo(
                        CrossPluginWriteCode.CROSS_PLUGIN_WRITE_PRODUCER_FORBIDDEN));

        assertNoEnqueue(TENANT_A);
        PluginOperationLog audit = singleDeniedAudit();
        assertEquals(TENANT_A, audit.tenantId);
        assertEquals(OTHER_PLUGIN, audit.pluginKey);
        assertDenyDetail(audit, CrossPluginWriteAuthorizationService.DENY_REASON_PRODUCER_NOT_ALLOWED,
                CrossPluginWriteCode.CROSS_PLUGIN_WRITE_PRODUCER_FORBIDDEN);
    }

    @Test
    @DisplayName("M-11: a field outside the manifest allowlist is 403 and never written")
    void fieldOutsideManifestAllowlistRejected() {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("target_plugin", TARGET_PLUGIN);
        body.put("target_entity", TARGET_ENTITY);
        body.put("record", Map.of("code", "S21-001", "national_id", "012345678901"));
        body.put("idempotency_key", "field-deny-" + UUID.randomUUID());

        given().contentType(ContentType.JSON)
                .header(SERVICE_TOKEN_HEADER, serviceToken(TENANT_A, PRODUCER_PLUGIN))
                .body(body)
                .when().post(BASE_PATH)
                .then().statusCode(403)
                .body("success", equalTo(false))
                .body("code", equalTo(CrossPluginWriteCode.CROSS_PLUGIN_WRITE_FIELD_FORBIDDEN))
                .body("params.field", equalTo("national_id"));

        assertNoEnqueue(TENANT_A);
        PluginOperationLog audit = singleDeniedAudit();
        assertDenyDetail(audit, CrossPluginWriteAuthorizationService.DENY_REASON_FIELD_NOT_ALLOWED,
                CrossPluginWriteCode.CROSS_PLUGIN_WRITE_FIELD_FORBIDDEN);
        assertTrue(audit.detail.path("fields").toString().contains("national_id"),
                "DENY audit must record the field name");
        assertTrue(!audit.detail.toString().contains("012345678901"),
                "DENY audit must never record the field value");
    }

    private String serviceToken(UUID tenantId, String pluginKey) {
        return jwtTokenService.generatePluginServiceToken(tenantId, pluginKey, "TENANT",
                Duration.ofMinutes(5));
    }

    private UUID createRequest(String idempotencyKey) {
        String id = given().contentType(ContentType.JSON)
                .header(SERVICE_TOKEN_HEADER, serviceToken(TENANT_A, PRODUCER_PLUGIN))
                .body(body(TARGET_PLUGIN, TARGET_ENTITY, idempotencyKey))
                .when().post(BASE_PATH)
                .then().statusCode(200)
                .extract().path("data.event_id");
        return UUID.fromString(id);
    }

    private Map<String, Object> body(String targetPlugin, String targetEntity, String idempotencyKey) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("target_plugin", targetPlugin);
        body.put("target_entity", targetEntity);
        body.put("record", Map.of("code", "S21-001", "name", "Cross plugin write"));
        body.put("idempotency_key", idempotencyKey);
        return body;
    }

    private void assertNoEnqueue(UUID spoofedTenant) {
        assertEquals(0L, outboxCount(), "A denied request must not enqueue an outbox event");
        assertEquals(0L, outboxCountForTenant(spoofedTenant),
                "No outbox event may be written for the spoofed tenant");
    }

    private PluginOperationLog singleDeniedAudit() {
        List<PluginOperationLog> rows = deniedAudits();
        assertEquals(1, rows.size(), "Exactly one audit DENY row is expected");
        PluginOperationLog audit = rows.get(0);
        assertEquals(CrossPluginWriteService.OPERATION, audit.operation);
        assertEquals(CrossPluginWriteService.STEP_REQUEST_DENIED, audit.step);
        assertEquals(CrossPluginWriteService.RESULT_FAILED, audit.result);
        assertNotNull(audit.createdAt);
        assertNotNull(audit.detail);
        assertEquals(CrossPluginWriteService.AUDIT_DECISION_DENY,
                audit.detail.get(CrossPluginWriteService.AUDIT_DECISION_KEY).asText());
        assertTrue(audit.detail.has(CrossPluginWriteService.AUDIT_TRACE_KEY),
                "Deny detail must carry a trace field");
        return audit;
    }

    private void assertDenyDetail(PluginOperationLog audit, String reason, String code) {
        assertEquals(reason, audit.detail.get(CrossPluginWriteService.AUDIT_REASON_KEY).asText());
        assertEquals(code, audit.detail.get(CrossPluginWriteService.AUDIT_CODE_KEY).asText());
    }

    private List<PluginOperationLog> deniedAudits() {
        return QuarkusTransaction.requiringNew().call(() ->
                PluginOperationLog.<PluginOperationLog>find(
                        "operation = ?1 and step = ?2 order by id asc",
                        CrossPluginWriteService.OPERATION,
                        CrossPluginWriteService.STEP_REQUEST_DENIED).list());
    }

    private long outboxCount() {
        return QuarkusTransaction.requiringNew().call(() -> EventOutbox.count());
    }

    private long outboxCountForTenant(UUID tenantId) {
        return QuarkusTransaction.requiringNew().call(() ->
                EventOutbox.count("tenantId = ?1", tenantId));
    }

    private long ackCount(UUID requestEventId, String type) {
        return QuarkusTransaction.requiringNew().call(() ->
                EventOutbox.<EventOutbox>find("eventType", type).list().stream()
                        .filter(event -> CrossPluginWriteEvent.parseApplied(objectMapper, event.payload)
                                .map(applied -> requestEventId.equals(applied.requestEventId()))
                                .orElseGet(() -> CrossPluginWriteEvent.parseFailed(objectMapper, event.payload)
                                        .map(failed -> requestEventId.equals(failed.requestEventId()))
                                        .orElse(false)))
                        .count());
    }

    public static class ResourceProfile implements QuarkusTestProfile {
        @Override
        public Map<String, String> getConfigOverrides() {
            return Map.of(
                    "openerp.outbox.enabled", "true",
                    "openerp.outbox.transport", "noop",
                    "openerp.outbox.relay-interval-seconds", "3600",
                    "openerp.cross-plugin-write.retry.enabled", "false",
                    "openerp.cross-plugin-write.kafka-consumer.enabled", "false");
        }
    }
}
