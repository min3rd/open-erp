package com.vn9melody.openerp.modules.eventhub.crossplugin;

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

/**
 * Persisted consumer retry state for at-least-once event delivery. A row is
 * created when an event consumer fails to apply an event and is removed after
 * a successful retry; terminal failures stay as {@code DLQ} for replay tooling.
 */
@Entity
@Table(name = "event_consumer_retry")
@IdClass(EventConsumerRetry.Key.class)
public class EventConsumerRetry extends PanacheEntityBase {

    public static final String STATUS_RETRY = "RETRY";
    public static final String STATUS_DLQ = "DLQ";

    @Id
    @Column(name = "consumer_group", nullable = false, length = 80)
    public String consumerGroup;

    @Id
    @Column(name = "event_id", nullable = false)
    public UUID eventId;

    @Column(name = "tenant_id", nullable = false)
    public UUID tenantId;

    @Column(name = "event_type", nullable = false, length = 80)
    public String eventType;

    @org.hibernate.annotations.JdbcTypeCode(org.hibernate.type.SqlTypes.JSON)
    @Column(columnDefinition = "jsonb", nullable = false)
    public String payload = "{}";

    @Column(name = "idempotency_key", length = 160)
    public String idempotencyKey;

    @Column(name = "attempts", nullable = false)
    public int attempts;

    @Column(name = "next_attempt_at", nullable = false)
    public OffsetDateTime nextAttemptAt = OffsetDateTime.now();

    @Column(name = "status", nullable = false, length = 16)
    public String status = STATUS_RETRY;

    @Column(name = "last_error", columnDefinition = "text")
    public String lastError;

    @Column(name = "created_at", nullable = false)
    public OffsetDateTime createdAt = OffsetDateTime.now();

    @Column(name = "updated_at", nullable = false)
    public OffsetDateTime updatedAt = OffsetDateTime.now();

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
