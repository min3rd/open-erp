package com.vn9melody.openerp.modules.eventhub.crossplugin;

import static com.vn9melody.openerp.modules.eventhub.crossplugin.CrossPluginWriteTestSupport.PRODUCER_PLUGIN;
import static com.vn9melody.openerp.modules.eventhub.crossplugin.CrossPluginWriteTestSupport.TARGET_ENTITY;
import static com.vn9melody.openerp.modules.eventhub.crossplugin.CrossPluginWriteTestSupport.TARGET_PLUGIN;
import static com.vn9melody.openerp.modules.eventhub.crossplugin.CrossPluginWriteTestSupport.TENANT_A;
import static com.vn9melody.openerp.modules.eventhub.crossplugin.CrossPluginWriteTestSupport.TENANT_B;
import static com.vn9melody.openerp.modules.eventhub.crossplugin.CrossPluginWriteTestSupport.record;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.vn9melody.openerp.core.security.TenantGucSupport;
import com.vn9melody.openerp.modules.eventhub.outbox.EventConsumerCheckpoint;
import com.vn9melody.openerp.modules.eventhub.outbox.EventOutbox;
import com.vn9melody.openerp.modules.plugin.model.PluginOperationLog;
import io.agroal.api.AgroalDataSource;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.QuarkusTestProfile;
import io.quarkus.test.junit.TestProfile;
import io.restassured.RestAssured;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.transaction.Transactional;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * TASK-610 consumer on real PostgreSQL: idempotent apply, tenant isolation,
 * exponential retry and DLQ with applied/failed acknowledgements. No mock DB.
 */
@QuarkusTest
@TestProfile(CrossPluginWriteConsumerTest.ConsumerProfile.class)
class CrossPluginWriteConsumerTest {

    private static final String CONSUMER_GROUP = "cross-plugin-write-" + TARGET_PLUGIN;

    @Inject
    CrossPluginWriteService writeService;

    @Inject
    CrossPluginWriteConsumerService consumerService;

    @Inject
    CrossPluginWriteHandlerRegistry registry;

    @Inject
    EntityManager entityManager;

    @Inject
    ObjectMapper objectMapper;

    @Inject
    AgroalDataSource dataSource;

    private CrossPluginWriteTestSupport.RecordingHandler handler;

    @BeforeEach
    @Transactional
    void setUp() {
        CrossPluginWriteTestSupport.createTargetTable(entityManager);
        CrossPluginWriteTestSupport.cleanup(entityManager);
        CrossPluginWriteTestSupport.seedRegistry(entityManager, TARGET_ENTITY);
        handler = new CrossPluginWriteTestSupport.RecordingHandler(entityManager);
        registry.register(handler);
    }

    @AfterEach
    void tearDown() {
        registry.unregister(TARGET_PLUGIN);
    }

    @Test
    @DisplayName("applies once, records the checkpoint and emits form.entity.write.applied")
    void appliesExactlyOnceAndEmitsAppliedAck() {
        UUID eventId = createRequest(TENANT_A, "apply-" + UUID.randomUUID());
        EventOutbox event = loadEvent(eventId);

        CrossPluginWriteConsumerService.ConsumeOutcome outcome = consumerService.consume(
                CrossPluginWriteConsumerService.ConsumedEvent.fromOutbox(event), null);

        assertEquals(CrossPluginWriteConsumerService.ConsumeResult.PROCESSED, outcome.result());
        assertEquals(1, handler.calls.get());
        assertEquals(1L, targetRows(eventId));
        assertEquals(1L, QuarkusTransaction.requiringNew().call(() ->
                EventConsumerCheckpoint.count("consumerGroup = ?1 and eventId = ?2", CONSUMER_GROUP, eventId)));
        EventOutbox ack = appliedAck(eventId);
        assertNotNull(ack, "Applied acknowledgement must be written to the outbox");
        assertEquals(EventOutbox.STATUS_PENDING, ack.status);
        assertEquals(1L, QuarkusTransaction.requiringNew().call(() ->
                PluginOperationLog.count("operationId = ?1 and operation = ?2 and step = ?3",
                        eventId, CrossPluginWriteService.OPERATION, CrossPluginWriteService.STEP_APPLIED)));
    }

    @Test
    @DisplayName("at-least-once redelivery is a no-op via event_consumer_checkpoint")
    void redeliveryIsIdempotent() {
        UUID eventId = createRequest(TENANT_A, "redeliver-" + UUID.randomUUID());
        EventOutbox event = loadEvent(eventId);

        consumerService.consume(CrossPluginWriteConsumerService.ConsumedEvent.fromOutbox(event), null);
        CrossPluginWriteConsumerService.ConsumeOutcome duplicate = consumerService.consume(
                CrossPluginWriteConsumerService.ConsumedEvent.fromOutbox(event), null);

        assertEquals(CrossPluginWriteConsumerService.ConsumeResult.DUPLICATE, duplicate.result());
        assertEquals(1, handler.calls.get());
        assertEquals(1L, targetRows(eventId));
        assertEquals(1L, appliedAckCount(eventId));
    }

    @Test
    @DisplayName("SaaS without an in-process handler dispatches to the target applier; an inactive target fails terminally")
    void missingCoreHandlerDispatchesInSaas() {
        registry.unregister(TARGET_PLUGIN);
        UUID eventId = createRequest(TENANT_A, "saas-" + UUID.randomUUID());
        // HANDOFF-S21-026: the request now needs an ACTIVE ledger + manifest
        // grant to enqueue, so make the target inactive after enqueue to model
        // "target not dispatchable" for the HTTP applier.
        QuarkusTransaction.requiringNew().run(() ->
                entityManager.createNativeQuery("""
                                UPDATE tenant_plugins SET status = 'INACTIVE'
                                 WHERE tenant_id = ?1 AND plugin_key = ?2
                                """)
                        .setParameter(1, TENANT_A).setParameter(2, TARGET_PLUGIN)
                        .executeUpdate());

        CrossPluginWriteConsumerService.ConsumeOutcome outcome = consumerService.consume(
                CrossPluginWriteConsumerService.ConsumedEvent.fromOutbox(loadEvent(eventId)), null);

        // The gateway rejects the dispatch as a configuration failure, not a
        // retry loop.
        assertEquals(CrossPluginWriteConsumerService.ConsumeResult.DEAD_LETTER, outcome.result());
        EventConsumerRetry retry = retryRow(eventId);
        assertNotNull(retry);
        assertEquals(EventConsumerRetry.STATUS_DLQ, retry.status);
        EventOutbox failed = failedAck(eventId);
        assertNotNull(failed, "Producer must observe a failed settlement");
        assertEquals(CrossPluginWriteCode.CROSS_PLUGIN_WRITE_TARGET_UNAVAILABLE,
                CrossPluginWriteEvent.parseFailed(objectMapper, failed.payload)
                        .map(CrossPluginWriteEvent.Failed::errorCode).orElse(null));
    }

    @Test
    @DisplayName("payload tenant that differs from the authenticated event tenant is dead-lettered")
    void payloadTenantMismatchIsDeadLettered() throws Exception {
        UUID eventId = createRequest(TENANT_A, "mismatch-" + UUID.randomUUID());
        EventOutbox event = loadEvent(eventId);
        ObjectNode payload = (ObjectNode) objectMapper.readTree(event.payload);
        payload.put(CrossPluginWritePayloadKey.TENANT_ID.wireName(), TENANT_B.toString());
        CrossPluginWriteConsumerService.ConsumedEvent tampered =
                new CrossPluginWriteConsumerService.ConsumedEvent(event.id, TENANT_A, event.eventType,
                        objectMapper.writeValueAsString(payload), event.idempotencyKey, null, 0);

        CrossPluginWriteConsumerService.ConsumeOutcome outcome = consumerService.consume(tampered, null);

        assertEquals(CrossPluginWriteConsumerService.ConsumeResult.DEAD_LETTER, outcome.result());
        assertEquals(0, handler.calls.get());
        EventConsumerRetry retry = QuarkusTransaction.requiringNew().call(() ->
                EventConsumerRetry.find("eventId = ?1", eventId).firstResult());
        assertNotNull(retry);
        assertEquals(EventConsumerRetry.STATUS_DLQ, retry.status);
        assertEquals(TENANT_A, retry.tenantId);
        assertNull(appliedAck(eventId));
        // The payload tenant is untrusted: no acknowledgement is emitted for a
        // mismatched tenant; the producer-side timeout marks the form FAILED.
        assertNull(failedAck(eventId));
    }

    @Test
    @DisplayName("retryable failure schedules a retry, then applies and deletes the retry row")
    void retryableFailureSchedulesRetryThenApplies() {
        handler.failuresRemaining.set(1);
        UUID eventId = createRequest(TENANT_A, "retry-ok-" + UUID.randomUUID());

        CrossPluginWriteConsumerService.ConsumeOutcome first = consumerService.consume(
                CrossPluginWriteConsumerService.ConsumedEvent.fromOutbox(loadEvent(eventId)), null);
        assertEquals(CrossPluginWriteConsumerService.ConsumeResult.RETRY_SCHEDULED, first.result());
        EventConsumerRetry retry = retryRow(eventId);
        assertNotNull(retry);
        assertEquals(EventConsumerRetry.STATUS_RETRY, retry.status);
        assertEquals(1, retry.attempts);
        assertEquals(1, handler.calls.get());

        makeRetryDue(eventId);
        int processed = consumerService.retryDue();
        assertEquals(1, processed);

        assertEquals(2, handler.calls.get());
        assertEquals(1L, targetRows(eventId));
        assertNull(QuarkusTransaction.requiringNew().call(() ->
                EventConsumerRetry.find("eventId = ?1", eventId).firstResult()));
        assertNotNull(appliedAck(eventId));
    }

    @Test
    @DisplayName("non-retryable failure goes straight to DLQ and emits failed ack")
    void permanentFailureMovesStraightToDlq() {
        handler.permanentFailure = true;
        UUID eventId = createRequest(TENANT_A, "permanent-" + UUID.randomUUID());

        CrossPluginWriteConsumerService.ConsumeOutcome outcome = consumerService.consume(
                CrossPluginWriteConsumerService.ConsumedEvent.fromOutbox(loadEvent(eventId)), null);

        assertEquals(CrossPluginWriteConsumerService.ConsumeResult.DEAD_LETTER, outcome.result());
        EventConsumerRetry retry = retryRow(eventId);
        assertEquals(EventConsumerRetry.STATUS_DLQ, retry.status);
        assertEquals(1, retry.attempts);
        assertEquals(1, handler.calls.get());
        assertNotNull(failedAck(eventId));
        assertEquals(1L, QuarkusTransaction.requiringNew().call(() ->
                PluginOperationLog.count("operationId = ?1 and operation = ?2 and step = ?3",
                        eventId, CrossPluginWriteService.OPERATION,
                        CrossPluginWriteConsumerService.STEP_DLQ)));
    }

    @Test
    @DisplayName("exhausted retries move to DLQ after max-attempts")
    void exhaustedRetriesMoveToDlq() {
        handler.failuresRemaining.set(99);
        UUID eventId = createRequest(TENANT_A, "exhaust-" + UUID.randomUUID());

        consumerService.consume(CrossPluginWriteConsumerService.ConsumedEvent.fromOutbox(loadEvent(eventId)), null);
        makeRetryDue(eventId);
        consumerService.retryDue();
        makeRetryDue(eventId);
        consumerService.retryDue();

        EventConsumerRetry retry = retryRow(eventId);
        assertEquals(EventConsumerRetry.STATUS_DLQ, retry.status);
        assertEquals(3, retry.attempts);
        assertEquals(3, handler.calls.get());
        assertNotNull(failedAck(eventId));
        assertNull(appliedAck(eventId));
    }

    @Test
    @DisplayName("tenant A cannot see or update tenant B retry rows through the runtime role")
    void retryRowsAreTenantIsolated() throws Exception {
        handler.failuresRemaining.set(2);
        UUID eventA = createRequest(TENANT_A, "iso-retry-a-" + UUID.randomUUID());
        UUID eventB = createRequest(TENANT_B, "iso-retry-b-" + UUID.randomUUID());
        consumerService.consume(CrossPluginWriteConsumerService.ConsumedEvent.fromOutbox(loadEvent(eventA)), null);
        consumerService.consume(CrossPluginWriteConsumerService.ConsumedEvent.fromOutbox(loadEvent(eventB)), null);
        assertEquals(2L, retryRows());

        try (Connection connection = dataSource.getConnection()) {
            connection.setAutoCommit(false);
            try {
                TenantGucSupport.applyRole(connection, "openerp_app");
                TenantGucSupport.applyTenant(connection, TENANT_A);
                assertEquals(1L, countRetryRows(connection, TENANT_A));
                assertEquals(0L, countRetryRows(connection, TENANT_B));
                try (PreparedStatement update = connection.prepareStatement(
                        "UPDATE event_consumer_retry SET attempts = attempts + 10 "
                                + "WHERE tenant_id = CAST(? AS uuid)")) {
                    update.setString(1, TENANT_B.toString());
                    assertEquals(0, update.executeUpdate(), "Cross-tenant retry update must affect zero rows");
                }
                connection.rollback();
            } catch (Exception e) {
                connection.rollback();
                throw e;
            }
        }
        assertEquals(2L, retryRows());
    }

    @Test
    @DisplayName("/q/metrics exposes consumer, retry and DLQ counters")
    void metricsAreExposed() {
        UUID eventId = createRequest(TENANT_A, "metrics-" + UUID.randomUUID());
        consumerService.consume(CrossPluginWriteConsumerService.ConsumedEvent.fromOutbox(loadEvent(eventId)), null);

        String metrics = RestAssured.given().get("/q/metrics").then().statusCode(200)
                .extract().asString();
        assertTrue(metrics.contains("openerp_cross_plugin_write_consumed_total"),
                "consumer counter must be exposed");
        assertTrue(metrics.contains("openerp_cross_plugin_write_retry_backlog"),
                "retry backlog gauge must be exposed");
        assertTrue(metrics.contains("openerp_cross_plugin_write_dlq_total"),
                "DLQ counter must be exposed");
    }

    private UUID createRequest(UUID tenantId, String idempotencyKey) {
        return QuarkusTransaction.requiringNew().call(() ->
                writeService.request(tenantId, PRODUCER_PLUGIN, TARGET_PLUGIN, TARGET_ENTITY,
                        record(objectMapper), idempotencyKey).eventId());
    }

    private EventOutbox loadEvent(UUID eventId) {
        return QuarkusTransaction.requiringNew().call(() -> EventOutbox.findById(eventId));
    }

    private long targetRows(UUID eventId) {
        return QuarkusTransaction.requiringNew().call(() -> ((Number) entityManager
                .createNativeQuery("SELECT count(*) FROM s21_cross_plugin_write_target WHERE event_id = ?1")
                .setParameter(1, eventId).getSingleResult()).longValue());
    }

    private long retryRows() {
        return QuarkusTransaction.requiringNew().call(() -> EventConsumerRetry.count());
    }

    private long checkpointRows(String group, UUID eventId) {
        return QuarkusTransaction.requiringNew().call(() ->
                EventConsumerCheckpoint.count("consumerGroup = ?1 and eventId = ?2", group, eventId));
    }

    private EventConsumerRetry retryRow(UUID eventId) {
        return QuarkusTransaction.requiringNew().call(() ->
                EventConsumerRetry.find("eventId = ?1", eventId).firstResult());
    }

    private void makeRetryDue(UUID eventId) {
        QuarkusTransaction.requiringNew().run(() ->
                entityManager.createNativeQuery(
                                "UPDATE event_consumer_retry SET next_attempt_at = now() WHERE event_id = ?1")
                        .setParameter(1, eventId).executeUpdate());
    }

    private EventOutbox appliedAck(UUID requestEventId) {
        return ack(requestEventId, "form.entity.write.applied");
    }

    private EventOutbox failedAck(UUID requestEventId) {
        return ack(requestEventId, "form.entity.write.failed");
    }

    private long appliedAckCount(UUID requestEventId) {
        return ackCount(requestEventId, "form.entity.write.applied");
    }

    private EventOutbox ack(UUID requestEventId, String type) {
        for (EventOutbox event : QuarkusTransaction.requiringNew().call(() ->
                EventOutbox.<EventOutbox>find("eventType", type).list())) {
            boolean matches = CrossPluginWriteEvent.parseApplied(objectMapper, event.payload)
                    .map(applied -> requestEventId.equals(applied.requestEventId()))
                    .orElseGet(() -> CrossPluginWriteEvent.parseFailed(objectMapper, event.payload)
                            .map(failed -> requestEventId.equals(failed.requestEventId()))
                            .orElse(false));
            if (matches) {
                return event;
            }
        }
        return null;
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

    private static long countRetryRows(Connection connection, UUID tenantId) throws Exception {
        try (Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery(
                     "SELECT count(*) FROM event_consumer_retry WHERE tenant_id = '" + tenantId + "'")) {
            assertTrue(result.next());
            return result.getLong(1);
        }
    }

    public static class ConsumerProfile implements QuarkusTestProfile {
        @Override
        public Map<String, String> getConfigOverrides() {
            return Map.of(
                    "openerp.outbox.enabled", "true",
                    "openerp.outbox.transport", "noop",
                    "openerp.outbox.relay-interval-seconds", "3600",
                    "openerp.cross-plugin-write.max-attempts", "3",
                    "openerp.cross-plugin-write.base-backoff-seconds", "1",
                    "openerp.cross-plugin-write.max-backoff-seconds", "1",
                    "openerp.cross-plugin-write.retry.enabled", "false",
                    "openerp.cross-plugin-write.kafka-consumer.enabled", "false");
        }
    }
}
