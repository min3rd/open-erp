package com.vn9melody.openerp.modules.eventhub.outbox;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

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
import org.junit.jupiter.api.Test;

/**
 * AC-S19-14: after the configured attempts a failed publish is moved to the
 * DLQ state/topic and the relay does not lose the row.
 */
@QuarkusTest
@TestProfile(OutboxRelayDlqTest.DlqProfile.class)
class OutboxRelayDlqTest {

    @Inject
    OutboxService outboxService;

    @Inject
    OutboxRelayService relayService;

    @Inject
    EntityManager entityManager;

    @BeforeEach
    @Transactional
    void cleanup() {
        entityManager.createNativeQuery("DELETE FROM event_consumer_checkpoint").executeUpdate();
        entityManager.createNativeQuery("DELETE FROM event_outbox").executeUpdate();
    }

    @Test
    void unreachableBrokerMovesEventToDlqAfterMaxAttempts() {
        UUID id = QuarkusTransaction.requiringNew().call(() ->
                outboxService.enqueue(UUID.randomUUID(), OutboxEventType.PLUGIN_DATA_CHANGED,
                        "plugin", "catalog", Map.of("tenant", "A"), "dlq-key"));

        QuarkusTransaction.requiringNew().call(() -> relayService.relayBatch());

        EventOutbox event = QuarkusTransaction.requiringNew().call(() -> EventOutbox.findById(id));
        assertEquals(EventOutbox.STATUS_DLQ, event.status);
        assertEquals(1, event.attempts);
        assertNotNull(event.lastError);
    }

    public static class DlqProfile implements QuarkusTestProfile {
        @Override
        public Map<String, String> getConfigOverrides() {
            return Map.of(
                    "openerp.outbox.enabled", "true",
                    "openerp.outbox.transport", "kafka",
                    "kafka.bootstrap.servers", "localhost:1",
                    "openerp.outbox.kafka.bootstrap.servers", "localhost:1",
                    "openerp.outbox.max-attempts", "1",
                    "openerp.outbox.send-timeout-ms", "500",
                    // Keep the periodic relay out of the deterministic test path.
                    "openerp.outbox.relay-interval-seconds", "3600");
        }
    }
}
