package com.vn9melody.openerp.modules.eventhub.outbox;

import io.quarkus.hibernate.orm.panache.PanacheEntityBase;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import java.io.Serializable;
import java.time.OffsetDateTime;
import java.util.Objects;
import java.util.UUID;

/** Consumer-side idempotency marker (at-least-once delivery). */
@Entity
@Table(name = "event_consumer_checkpoint")
@IdClass(EventConsumerCheckpoint.Key.class)
public class EventConsumerCheckpoint extends PanacheEntityBase {

    @Id
    @Column(name = "consumer_group", nullable = false, length = 80)
    public String consumerGroup;

    @Id
    @Column(name = "event_id", nullable = false)
    public UUID eventId;

    @Column(name = "processed_at", nullable = false)
    public OffsetDateTime processedAt = OffsetDateTime.now();

    public static boolean processed(String consumerGroup, UUID eventId) {
        return count("consumerGroup = ?1 and eventId = ?2", consumerGroup, eventId) > 0;
    }

    public static void markProcessed(String consumerGroup, UUID eventId) {
        if (processed(consumerGroup, eventId)) {
            return;
        }
        EventConsumerCheckpoint checkpoint = new EventConsumerCheckpoint();
        checkpoint.consumerGroup = consumerGroup;
        checkpoint.eventId = eventId;
        checkpoint.persist();
    }

    public static final class Key implements Serializable {
        public String consumerGroup;
        public UUID eventId;

        public Key() {
        }

        public Key(String consumerGroup, UUID eventId) {
            this.consumerGroup = consumerGroup;
            this.eventId = eventId;
        }

        @Override
        public boolean equals(Object other) {
            if (this == other) {
                return true;
            }
            if (!(other instanceof Key key)) {
                return false;
            }
            return Objects.equals(consumerGroup, key.consumerGroup) && Objects.equals(eventId, key.eventId);
        }

        @Override
        public int hashCode() {
            return Objects.hash(consumerGroup, eventId);
        }
    }
}
