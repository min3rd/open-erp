package com.vn9melody.openerp.modules.eventhub.outbox;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.junit.QuarkusTest;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/**
 * AC-S19-14: consumer idempotency is enforced by
 * {@code event_consumer_checkpoint (consumer_group, event_id)} on the real
 * PostgreSQL database, so an at-least-once Kafka redelivery is a no-op.
 */
@QuarkusTest
class EventConsumerCheckpointTest {

    private static final String GROUP = "s19-consumer-test";

    @AfterEach
    void cleanup() {
        QuarkusTransaction.requiringNew().run(() ->
            EventConsumerCheckpoint.delete("consumerGroup", GROUP));
    }

    @Test
    void duplicateEventIdIsProcessedOnce() {
        UUID eventId = UUID.randomUUID();

        QuarkusTransaction.requiringNew().run(() ->
            EventConsumerCheckpoint.markProcessed(GROUP, eventId));
        QuarkusTransaction.requiringNew().run(() ->
            EventConsumerCheckpoint.markProcessed(GROUP, eventId));

        long count = QuarkusTransaction.requiringNew().call(() -> EventConsumerCheckpoint.count(
            "consumerGroup = ?1 and eventId = ?2", GROUP, eventId));
        assertEquals(1, count, "a redelivered event_id must not create a second checkpoint");

        assertTrue(QuarkusTransaction.requiringNew().call(() ->
            EventConsumerCheckpoint.processed(GROUP, eventId)));
        assertFalse(QuarkusTransaction.requiringNew().call(() ->
            EventConsumerCheckpoint.processed(GROUP, UUID.randomUUID())));
    }
}
