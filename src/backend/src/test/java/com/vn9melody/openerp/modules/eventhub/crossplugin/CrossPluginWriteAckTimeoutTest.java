package com.vn9melody.openerp.modules.eventhub.crossplugin;

import static com.vn9melody.openerp.modules.eventhub.crossplugin.CrossPluginWriteTestSupport.PRODUCER_PLUGIN;
import static com.vn9melody.openerp.modules.eventhub.crossplugin.CrossPluginWriteTestSupport.TARGET_ENTITY;
import static com.vn9melody.openerp.modules.eventhub.crossplugin.CrossPluginWriteTestSupport.TARGET_PLUGIN;
import static com.vn9melody.openerp.modules.eventhub.crossplugin.CrossPluginWriteTestSupport.TENANT_A;
import static com.vn9melody.openerp.modules.eventhub.crossplugin.CrossPluginWriteTestSupport.TENANT_B;
import static com.vn9melody.openerp.modules.eventhub.crossplugin.CrossPluginWriteTestSupport.record;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vn9melody.openerp.core.api.ApiException;
import com.vn9melody.openerp.modules.eventhub.outbox.EventOutbox;
import com.vn9melody.openerp.modules.plugin.model.PluginOperationLog;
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
 * TASK-622 / T21-06 on real PostgreSQL: requests older than the ack TTL are
 * settled once as {@code CROSS_PLUGIN_WRITE_ACK_TIMEOUT}. A applied settlement
 * (late target success) is never overwritten; the sweep is idempotent.
 */
@QuarkusTest
@TestProfile(CrossPluginWriteAckTimeoutTest.TimeoutProfile.class)
class CrossPluginWriteAckTimeoutTest {

    @Inject
    EntityManager entityManager;

    @Inject
    ObjectMapper objectMapper;

    @Inject
    CrossPluginWriteService writeService;

    @Inject
    CrossPluginWriteAckTimeoutService timeoutService;

    @BeforeEach
    @Transactional
    void setUp() {
        CrossPluginWriteTestSupport.createTargetTable(entityManager);
        CrossPluginWriteTestSupport.cleanup(entityManager);
        CrossPluginWriteTestSupport.seedRegistry(entityManager, TARGET_ENTITY);
    }

    @Test
    @DisplayName("M-12 Option B: default ack-timeout (1800s) exceeds retry/DLQ budget (~1055s) and below-budget fails closed")
    void budgetCheckFailsClosedWhenAckTimeoutBelowRetryBudget() {
        long defaultBudget = CrossPluginWriteAckTimeoutService.computeRetryDlqBudgetSeconds(
                8, 10L, 5L, 300L, 60L);
        assertEquals(1055L, defaultBudget, "8*10 + 915 + 60 = 1055s per DES-ARCH 0.12 §13.3");
        assertEquals(1800L, timeoutService.ackTimeoutSeconds());
        assertEquals(1055L, timeoutService.retryDlqBudgetSeconds());

        timeoutService.validateConfiguration();
        CrossPluginWriteAckTimeoutService.validateBudgetOrThrow(1800L, 8, 10L, 5L, 300L, 60L);
        CrossPluginWriteAckTimeoutService.validateBudgetOrThrow(1055L, 8, 10L, 5L, 300L, 60L);

        org.junit.jupiter.api.Assertions.assertThrows(IllegalStateException.class, () ->
                CrossPluginWriteAckTimeoutService.validateBudgetOrThrow(300L, 8, 10L, 5L, 300L, 60L));
        org.junit.jupiter.api.Assertions.assertThrows(IllegalStateException.class, () ->
                CrossPluginWriteAckTimeoutService.validateBudgetOrThrow(1054L, 8, 10L, 5L, 300L, 60L));
    }

    @Test
    @DisplayName("expired requests of two tenants are each failed exactly once with ACK_TIMEOUT")
    void expiredRequestsAreSettledOncePerTenant() {
        UUID eventA = createRequest(TENANT_A, "timeout-a-" + UUID.randomUUID());
        UUID eventB = createRequest(TENANT_B, "timeout-b-" + UUID.randomUUID());
        backdate(eventA, 2000);
        backdate(eventB, 2000);

        assertEquals(2, timeoutService.settleDue());

        EventOutbox failedA = settlement(eventA, "form.entity.write.failed");
        EventOutbox failedB = settlement(eventB, "form.entity.write.failed");
        assertNotNull(failedA);
        assertNotNull(failedB);
        assertEquals(CrossPluginWriteCode.CROSS_PLUGIN_WRITE_ACK_TIMEOUT,
                CrossPluginWriteEvent.parseFailed(objectMapper, failedA.payload)
                        .orElseThrow().errorCode());
        assertEquals(TENANT_A, failedA.tenantId);
        assertEquals(TENANT_B, failedB.tenantId);
        assertEquals(1L, settlementCount(eventA, "form.entity.write.failed"));
        assertEquals(0L, settlementCount(eventA, "form.entity.write.applied"));
        assertEquals(2L, QuarkusTransaction.requiringNew().call(() ->
                PluginOperationLog.count("step = ?1", CrossPluginWriteAckTimeoutService.STEP_ACK_TIMEOUT)));

        // Second sweep: the settlement exists, so nothing is due.
        assertEquals(0, timeoutService.settleDue());
    }

    @Test
    @DisplayName("an applied request is not timed out and a late settlement after timeout stays 409")
    void appliedIsNotTimedOutAndLateSettlementConflicts() {
        UUID applied = createRequest(TENANT_A, "timeout-applied-" + UUID.randomUUID());
        QuarkusTransaction.requiringNew().run(() ->
                writeService.applied(TENANT_A, TARGET_PLUGIN, applied, "agg-applied"));
        backdate(applied, 2000);
        assertEquals(0, timeoutService.settleDue());
        assertNull(settlement(applied, "form.entity.write.failed"));

        UUID timedOut = createRequest(TENANT_A, "timeout-late-" + UUID.randomUUID());
        backdate(timedOut, 2000);
        assertEquals(1, timeoutService.settleDue());
        assertNotNull(settlement(timedOut, "form.entity.write.failed"));

        ApiException late = org.junit.jupiter.api.Assertions.assertThrows(ApiException.class, () ->
                QuarkusTransaction.requiringNew().run(() ->
                        writeService.applied(TENANT_A, TARGET_PLUGIN, timedOut, "agg-late")));
        assertEquals(409, late.getStatusCode());
        assertEquals(CrossPluginWriteCode.CROSS_PLUGIN_WRITE_ALREADY_SETTLED, late.getCode());
        assertEquals(1L, settlementCount(timedOut, "form.entity.write.failed"));
    }

    @Test
    @DisplayName("a request still inside the TTL is left pending")
    void freshRequestIsNotSettled() {
        UUID eventId = createRequest(TENANT_A, "timeout-fresh-" + UUID.randomUUID());
        assertEquals(0, timeoutService.settleDue());
        assertNull(settlement(eventId, "form.entity.write.failed"));
    }

    @Test
    @DisplayName("an expired DLQ request row is settled with CROSS_PLUGIN_WRITE_OUTBOX_DLQ")
    void expiredDlqRequestUsesOutboxDlqCode() {
        UUID dlqEvent = createRequest(TENANT_A, "timeout-dlq-" + UUID.randomUUID());
        QuarkusTransaction.requiringNew().run(() ->
                entityManager.createNativeQuery(
                                "UPDATE event_outbox SET status = 'DLQ', "
                                        + "created_at = now() - make_interval(secs => 2000) "
                                        + "WHERE id = ?1")
                        .setParameter(1, dlqEvent)
                        .executeUpdate());

        assertEquals(1, timeoutService.settleDue());
        EventOutbox failed = settlement(dlqEvent, "form.entity.write.failed");
        assertNotNull(failed);
        assertEquals(CrossPluginWriteCode.CROSS_PLUGIN_WRITE_OUTBOX_DLQ,
                CrossPluginWriteEvent.parseFailed(objectMapper, failed.payload)
                        .orElseThrow().errorCode());
    }

    private UUID createRequest(UUID tenantId, String key) {
        return QuarkusTransaction.requiringNew().call(() ->
                writeService.request(tenantId, PRODUCER_PLUGIN, TARGET_PLUGIN, TARGET_ENTITY,
                        record(objectMapper), key).eventId());
    }

    private void backdate(UUID eventId, long seconds) {
        QuarkusTransaction.requiringNew().run(() ->
                entityManager.createNativeQuery(
                                "UPDATE event_outbox SET created_at = now() - make_interval(secs => ?1) "
                                        + "WHERE id = ?2")
                        .setParameter(1, (double) seconds)
                        .setParameter(2, eventId)
                        .executeUpdate());
    }

    private EventOutbox settlement(UUID requestEventId, String type) {
        return QuarkusTransaction.requiringNew().call(() ->
                EventOutbox.find("aggregateId = ?1 and eventType = ?2",
                        requestEventId.toString(), type).firstResult());
    }

    private long settlementCount(UUID requestEventId, String type) {
        return QuarkusTransaction.requiringNew().call(() ->
                EventOutbox.count("aggregateId = ?1 and eventType = ?2",
                        requestEventId.toString(), type));
    }

    public static class TimeoutProfile implements QuarkusTestProfile {
        @Override
        public Map<String, String> getConfigOverrides() {
            return Map.of(
                    "openerp.outbox.enabled", "true",
                    "openerp.outbox.transport", "noop",
                    "openerp.outbox.relay-interval-seconds", "3600",
                    "openerp.cross-plugin-write.retry.enabled", "false",
                    "openerp.cross-plugin-write.kafka-consumer.enabled", "false",
                    "openerp.cross-plugin-write.ack-timeout.enabled", "false",
                    "openerp.cross-plugin-write.ack-timeout-seconds", "1800");
        }
    }
}
