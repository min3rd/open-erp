package com.vn9melody.openerp.modules.eventhub.crossplugin;

import static com.vn9melody.openerp.modules.eventhub.crossplugin.CrossPluginWriteTestSupport.PRODUCER_PLUGIN;
import static com.vn9melody.openerp.modules.eventhub.crossplugin.CrossPluginWriteTestSupport.TARGET_ENTITY;
import static com.vn9melody.openerp.modules.eventhub.crossplugin.CrossPluginWriteTestSupport.TARGET_PLUGIN;
import static com.vn9melody.openerp.modules.eventhub.crossplugin.CrossPluginWriteTestSupport.TENANT_A;
import static com.vn9melody.openerp.modules.eventhub.crossplugin.CrossPluginWriteTestSupport.record;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vn9melody.openerp.modules.eventhub.crossplugin.CrossPluginWriteTargetDispatcher.DispatchAck;
import com.vn9melody.openerp.modules.eventhub.crossplugin.CrossPluginWriteTargetDispatcher.DispatchCommand;
import com.vn9melody.openerp.modules.eventhub.crossplugin.CrossPluginWriteTargetDispatcher.DispatchTransport;
import com.vn9melody.openerp.modules.eventhub.outbox.EventConsumerCheckpoint;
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
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * TASK-641: SaaS target dispatch no longer uses HTTP. The typed
 * {@link DispatchTransport} is stubbed; the typed command, settlement,
 * checkpoint, retry and DLQ state are verified on real PostgreSQL.
 */
@QuarkusTest
@TestProfile(CrossPluginWriteSaasDispatchTest.SaasProfile.class)
class CrossPluginWriteSaasDispatchTest {

    private static final String CONSUMER_GROUP = "cross-plugin-write-" + TARGET_PLUGIN;

    @Inject
    EntityManager entityManager;

    @Inject
    ObjectMapper objectMapper;

    @Inject
    CrossPluginWriteService writeService;

    @Inject
    CrossPluginWriteConsumerService consumerService;

    @Inject
    CrossPluginWriteTargetDispatcher targetDispatcher;

    private final AtomicReference<DispatchCommand> lastCommand = new AtomicReference<>();

    @BeforeEach
    @Transactional
    void setUp() {
        CrossPluginWriteTestSupport.createTargetTable(entityManager);
        CrossPluginWriteTestSupport.cleanup(entityManager);
        CrossPluginWriteTestSupport.seedRegistry(entityManager, TARGET_ENTITY);
        lastCommand.set(null);
        targetDispatcher.setTransportOverride(command -> {
            lastCommand.set(command);
            return ack;
        });
    }

    private DispatchAck ack;

    private void stub(DispatchAck ack) {
        this.ack = ack;
    }

    @Test
    @DisplayName("applied ack settles applied with the aggregate id and carries a typed command")
    void twoHundredApplies() {
        stub(DispatchAck.applied("employee-1001"));
        UUID eventId = createRequest("saas-ok-" + UUID.randomUUID());

        CrossPluginWriteConsumerService.ConsumeOutcome outcome = consume(eventId);

        assertEquals(CrossPluginWriteConsumerService.ConsumeResult.PROCESSED, outcome.result());
        EventOutbox applied = settlement(eventId, "form.entity.write.applied");
        assertNotNull(applied);
        assertEquals("employee-1001", CrossPluginWriteEvent
                .parseApplied(objectMapper, applied.payload).orElseThrow().aggregateId());
        assertNull(settlement(eventId, "form.entity.write.failed"));
        assertEquals(1L, checkpointRows(eventId));
        DispatchCommand command = lastCommand.get();
        assertNotNull(command);
        assertEquals(TENANT_A, command.tenantId());
        assertEquals(TARGET_PLUGIN, command.targetPlugin());
        assertEquals(eventId, command.eventId());
        assertNotNull(command.typedRecord());
        assertTrue(command.typedRecord().isObject(),
                "the payload must stay a typed record, not a REST byte blob");
    }

    @Test
    @DisplayName("an idempotent duplicate ack is treated as applied without a retry")
    void duplicateConflictIsApplied() {
        stub(DispatchAck.duplicate("employee-1001"));
        UUID eventId = createRequest("saas-duplicate-" + UUID.randomUUID());

        CrossPluginWriteConsumerService.ConsumeOutcome outcome = consume(eventId);

        assertEquals(CrossPluginWriteConsumerService.ConsumeResult.PROCESSED, outcome.result());
        assertNotNull(settlement(eventId, "form.entity.write.applied"));
        assertEquals(0L, retryRows(eventId));
    }

    @Test
    @DisplayName("a structured business rejection is a terminal failure with the target code")
    void businessRejectionIsTerminal() {
        stub(DispatchAck.failed("CROSS_PLUGIN_WRITE_TARGET_APPLY_FAILED"));
        UUID eventId = createRequest("saas-rejected-" + UUID.randomUUID());

        CrossPluginWriteConsumerService.ConsumeOutcome outcome = consume(eventId);

        assertEquals(CrossPluginWriteConsumerService.ConsumeResult.PROCESSED, outcome.result());
        // A business rejection must settle FAILED (not APPLIED and not
        // TARGET_UNAVAILABLE/DLQ), so the outcome detail identifies the path.
        assertEquals("target-rejected", outcome.detail());
        EventOutbox failed = settlement(eventId, "form.entity.write.failed");
        assertNotNull(failed);
        assertEquals("CROSS_PLUGIN_WRITE_TARGET_APPLY_FAILED",
                CrossPluginWriteEvent.parseFailed(objectMapper, failed.payload).orElseThrow().errorCode());
        assertEquals(0L, retryRows(eventId));
        assertEquals(1L, checkpointRows(eventId));
    }

    @Test
    @DisplayName("a transient gRPC failure schedules a retry and does not settle yet")
    void temporaryFailureSchedulesRetry() {
        stub(DispatchAck.retryable(CrossPluginWriteCode.CROSS_PLUGIN_WRITE_TARGET_UNAVAILABLE));
        UUID eventId = createRequest("saas-5xx-" + UUID.randomUUID());

        CrossPluginWriteConsumerService.ConsumeOutcome outcome = consume(eventId);

        assertEquals(CrossPluginWriteConsumerService.ConsumeResult.RETRY_SCHEDULED, outcome.result());
        EventConsumerRetry retry = retryRow(eventId);
        assertNotNull(retry);
        assertEquals(EventConsumerRetry.STATUS_RETRY, retry.status);
        assertEquals(1, retry.attempts);
        assertNull(settlement(eventId, "form.entity.write.applied"));
        assertNull(settlement(eventId, "form.entity.write.failed"));
    }

    @Test
    @DisplayName("an unavailable gRPC target is a terminal TARGET_UNAVAILABLE with DLQ; no FAILED->OK")
    void missingEndpointGoesToDlq() {
        stub(DispatchAck.unavailable(CrossPluginWriteCode.CROSS_PLUGIN_WRITE_TARGET_UNAVAILABLE));
        UUID eventId = createRequest("saas-404-" + UUID.randomUUID());

        CrossPluginWriteConsumerService.ConsumeOutcome outcome = consume(eventId);

        assertEquals(CrossPluginWriteConsumerService.ConsumeResult.DEAD_LETTER, outcome.result());
        EventConsumerRetry retry = retryRow(eventId);
        assertNotNull(retry);
        assertEquals(EventConsumerRetry.STATUS_DLQ, retry.status);
        EventOutbox failed = settlement(eventId, "form.entity.write.failed");
        assertNotNull(failed);
        assertEquals(CrossPluginWriteCode.CROSS_PLUGIN_WRITE_TARGET_UNAVAILABLE,
                CrossPluginWriteEvent.parseFailed(objectMapper, failed.payload).orElseThrow().errorCode());
    }

    private UUID createRequest(String key) {
        return QuarkusTransaction.requiringNew().call(() ->
                writeService.request(TENANT_A, PRODUCER_PLUGIN, TARGET_PLUGIN, TARGET_ENTITY,
                        record(objectMapper), key).eventId());
    }

    private CrossPluginWriteConsumerService.ConsumeOutcome consume(UUID eventId) {
        EventOutbox event = QuarkusTransaction.requiringNew().call(() -> EventOutbox.findById(eventId));
        return consumerService.consume(
                CrossPluginWriteConsumerService.ConsumedEvent.fromOutbox(event), null);
    }

    private EventOutbox settlement(UUID requestEventId, String type) {
        return QuarkusTransaction.requiringNew().call(() ->
                EventOutbox.find("aggregateId = ?1 and eventType = ?2",
                        requestEventId.toString(), type).firstResult());
    }

    private EventConsumerRetry retryRow(UUID eventId) {
        return QuarkusTransaction.requiringNew().call(() ->
                EventConsumerRetry.find("eventId = ?1", eventId).firstResult());
    }

    private long retryRows(UUID eventId) {
        return QuarkusTransaction.requiringNew().call(() ->
                EventConsumerRetry.count("eventId = ?1", eventId));
    }

    private long checkpointRows(UUID eventId) {
        return QuarkusTransaction.requiringNew().call(() ->
                EventConsumerCheckpoint.count("consumerGroup = ?1 and eventId = ?2",
                        CONSUMER_GROUP, eventId));
    }

    public static class SaasProfile implements QuarkusTestProfile {
        @Override
        public Map<String, String> getConfigOverrides() {
            return Map.of(
                    "openerp.outbox.enabled", "true",
                    "openerp.outbox.transport", "noop",
                    "openerp.outbox.relay-interval-seconds", "3600",
                    "openerp.cross-plugin-write.retry.enabled", "false",
                    "openerp.cross-plugin-write.kafka-consumer.enabled", "false",
                    "openerp.cross-plugin-write.ack-timeout.enabled", "false",
                    "openerp.cross-plugin-write.max-attempts", "3",
                    "openerp.cross-plugin-write.base-backoff-seconds", "1",
                    "openerp.cross-plugin-write.max-backoff-seconds", "1");
        }
    }
}
