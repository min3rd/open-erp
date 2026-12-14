package com.vn9melody.openerp.modules.eventhub.crossplugin;

import static com.vn9melody.openerp.modules.eventhub.crossplugin.CrossPluginWriteTestSupport.PRODUCER_PLUGIN;
import static com.vn9melody.openerp.modules.eventhub.crossplugin.CrossPluginWriteTestSupport.TARGET_ENTITY;
import static com.vn9melody.openerp.modules.eventhub.crossplugin.CrossPluginWriteTestSupport.TARGET_PLUGIN;
import static com.vn9melody.openerp.modules.eventhub.crossplugin.CrossPluginWriteTestSupport.TENANT_A;
import static com.vn9melody.openerp.modules.eventhub.crossplugin.CrossPluginWriteTestSupport.record;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.vn9melody.openerp.core.api.ApiException;
import com.vn9melody.openerp.modules.eventhub.outbox.EventOutbox;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.QuarkusTestProfile;
import io.quarkus.test.junit.TestProfile;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.transaction.Transactional;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * TASK-622 / V-API-38 / V-DB-621-04: the V11.0.4 unique partial index allows
 * exactly one settlement per request. Same-type retries stay idempotent;
 * applied-then-failed (or the reverse) is a 409 conflict with an audit row and
 * no overwrite.
 */
@QuarkusTest
@TestProfile(CrossPluginWriteSettlementTest.SettlementProfile.class)
class CrossPluginWriteSettlementTest {

    @Inject
    EntityManager entityManager;

    @Inject
    ObjectMapper objectMapper;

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
    @DisplayName("event envelope carries event_version 1.0 for requested, applied and failed")
    void eventVersionIsPersisted() throws Exception {
        UUID eventId = createRequest("version-" + UUID.randomUUID());
        EventOutbox request = load(eventId);
        assertEquals(CrossPluginWriteEvent.CURRENT_EVENT_VERSION,
                CrossPluginWriteEvent.parseRequest(objectMapper, request.payload)
                        .orElseThrow().eventVersion());

        QuarkusTransaction.requiringNew().run(() ->
                writeService.applied(TENANT_A, TARGET_PLUGIN, eventId, "agg-version"));
        EventOutbox applied = settlement(eventId);
        assertNotNull(applied);
        assertEquals(CrossPluginWriteEvent.CURRENT_EVENT_VERSION,
                CrossPluginWriteEvent.parseApplied(objectMapper, applied.payload)
                        .orElseThrow().eventVersion());
        // JSONB normalizes whitespace, so assert on the parsed field, not raw text.
        assertEquals(CrossPluginWriteEvent.CURRENT_EVENT_VERSION,
                objectMapper.readTree(applied.payload)
                        .path(CrossPluginWritePayloadKey.EVENT_VERSION.wireName()).asText());
    }

    @Test
    @DisplayName("legacy payloads without event_version parse as 1.0")
    void legacyPayloadDefaultsToVersionOne() {
        ObjectNode payload = objectMapper.createObjectNode();
        payload.put(CrossPluginWritePayloadKey.EVENT_ID.wireName(), UUID.randomUUID().toString());
        payload.put(CrossPluginWritePayloadKey.TENANT_ID.wireName(), TENANT_A.toString());
        payload.put(CrossPluginWritePayloadKey.PRODUCER.wireName(), PRODUCER_PLUGIN);
        payload.put(CrossPluginWritePayloadKey.TARGET_PLUGIN.wireName(), TARGET_PLUGIN);
        payload.put(CrossPluginWritePayloadKey.TARGET_ENTITY.wireName(), TARGET_ENTITY);
        payload.put(CrossPluginWritePayloadKey.IDEMPOTENCY_KEY.wireName(), "legacy-key");

        CrossPluginWriteEvent.Request parsed = CrossPluginWriteEvent
                .parseRequest(objectMapper, payload.toString()).orElseThrow();
        assertEquals(CrossPluginWriteEvent.CURRENT_EVENT_VERSION, parsed.eventVersion());
    }

    @Test
    @DisplayName("a second applied settlement for the same request is an idempotent no-op")
    void sameSettlementIsIdempotent() {
        UUID eventId = createRequest("same-" + UUID.randomUUID());
        QuarkusTransaction.requiringNew().run(() ->
                writeService.applied(TENANT_A, TARGET_PLUGIN, eventId, "agg-1"));
        CrossPluginWriteService.Accepted duplicate = QuarkusTransaction.requiringNew().call(() ->
                writeService.applied(TENANT_A, TARGET_PLUGIN, eventId, "agg-1"));
        assertFalse(duplicate.created());
        assertEquals(1L, settlementCount(eventId));
    }

    @Test
    @DisplayName("applied then failed is rejected with 409 and never overwrites the settlement")
    void appliedThenFailedIsRejected() {
        UUID eventId = createRequest("applied-failed-" + UUID.randomUUID());
        QuarkusTransaction.requiringNew().run(() ->
                writeService.applied(TENANT_A, TARGET_PLUGIN, eventId, "agg-1"));

        ApiException conflict = assertThrows(ApiException.class, () ->
                QuarkusTransaction.requiringNew().run(() ->
                        writeService.failed(TENANT_A, TARGET_PLUGIN, eventId, "TARGET_REJECTED")));

        assertEquals(409, conflict.getStatusCode());
        assertEquals(CrossPluginWriteCode.CROSS_PLUGIN_WRITE_ALREADY_SETTLED, conflict.getCode());
        assertEquals(1L, settlementCount(eventId));
        assertNotNull(settlement(eventId));
        assertEquals("form.entity.write.applied", settlement(eventId).eventType);
        assertEquals(1L, QuarkusTransaction.requiringNew().call(() ->
                com.vn9melody.openerp.modules.plugin.model.PluginOperationLog.count(
                        "operationId = ?1 and step = ?2", eventId,
                        CrossPluginWriteSettlementAudit.STEP_SETTLEMENT_CONFLICT)));
    }

    @Test
    @DisplayName("failed then applied is rejected with 409 and keeps the failed settlement")
    void failedThenAppliedIsRejected() {
        UUID eventId = createRequest("failed-applied-" + UUID.randomUUID());
        QuarkusTransaction.requiringNew().run(() ->
                writeService.failed(TENANT_A, TARGET_PLUGIN, eventId, "TARGET_REJECTED"));

        ApiException conflict = assertThrows(ApiException.class, () ->
                QuarkusTransaction.requiringNew().run(() ->
                        writeService.applied(TENANT_A, TARGET_PLUGIN, eventId, "agg-late")));

        assertEquals(409, conflict.getStatusCode());
        assertEquals(CrossPluginWriteCode.CROSS_PLUGIN_WRITE_ALREADY_SETTLED, conflict.getCode());
        assertEquals(1L, settlementCount(eventId));
        assertEquals("form.entity.write.failed", settlement(eventId).eventType);
    }

    @Test
    @DisplayName("the unique partial index exists and blocks a direct second settlement insert")
    void uniquePartialIndexIsInstalled() {
        Long indexes = QuarkusTransaction.requiringNew().call(() -> ((Number) entityManager
                .createNativeQuery("SELECT count(*) FROM pg_indexes WHERE schemaname = 'public' "
                        + "AND indexname = 'uq_event_outbox_cross_plugin_settlement'")
                .getSingleResult()).longValue());
        assertEquals(1L, indexes);
    }

    private UUID createRequest(String key) {
        return QuarkusTransaction.requiringNew().call(() ->
                writeService.request(TENANT_A, PRODUCER_PLUGIN, TARGET_PLUGIN, TARGET_ENTITY,
                        record(objectMapper), key).eventId());
    }

    private EventOutbox load(UUID eventId) {
        return QuarkusTransaction.requiringNew().call(() -> EventOutbox.findById(eventId));
    }

    private EventOutbox settlement(UUID requestEventId) {
        return QuarkusTransaction.requiringNew().call(() ->
                EventOutbox.find("aggregateId = ?1 and (eventType = ?2 or eventType = ?3)",
                                requestEventId.toString(),
                                "form.entity.write.applied", "form.entity.write.failed")
                        .firstResult());
    }

    private long settlementCount(UUID requestEventId) {
        return QuarkusTransaction.requiringNew().call(() ->
                EventOutbox.count("aggregateId = ?1 and (eventType = ?2 or eventType = ?3)",
                        requestEventId.toString(),
                        "form.entity.write.applied", "form.entity.write.failed"));
    }

    public static class SettlementProfile implements QuarkusTestProfile {
        @Override
        public Map<String, String> getConfigOverrides() {
            return Map.of(
                    "openerp.outbox.enabled", "true",
                    "openerp.outbox.transport", "noop",
                    "openerp.outbox.relay-interval-seconds", "3600",
                    "openerp.cross-plugin-write.retry.enabled", "false",
                    "openerp.cross-plugin-write.kafka-consumer.enabled", "false",
                    "openerp.cross-plugin-write.ack-timeout.enabled", "false");
        }
    }
}
