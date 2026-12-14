package com.vn9melody.openerp.modules.eventhub.outbox;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.opentelemetry.api.trace.Span;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.util.UUID;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

/**
 * Writes domain events into {@code event_outbox} in the caller's transaction.
 * No Kafka/DB dual write: if the business transaction rolls back, the row is
 * rolled back with it. The relay owns publishing.
 */
@ApplicationScoped
public class OutboxService {

    private static final Logger LOG = Logger.getLogger(OutboxService.class);

    @Inject
    ObjectMapper objectMapper;

    @ConfigProperty(name = "openerp.outbox.enabled", defaultValue = "false")
    boolean enabled;

    public boolean enabled() {
        return enabled;
    }

    /**
     * Enqueues one event. MUST be called inside the business transaction.
     *
     * @return the persisted row id, or {@code null} when a row with the same
     *         idempotency key already exists.
     */
    public UUID enqueue(UUID tenantId, OutboxEventType type, String aggregateType, String aggregateId,
                        Object payload, String idempotencyKey) {
        return enqueue(null, tenantId, type, aggregateType, aggregateId, payload, idempotencyKey);
    }

    /**
     * Enqueues one event with a caller-chosen row id. Cross-plugin write events
     * use their contract {@code event_id} so the Kafka header, payload and
     * idempotency checkpoint all agree.
     */
    public UUID enqueue(UUID eventId, UUID tenantId, OutboxEventType type, String aggregateType,
                        String aggregateId, Object payload, String idempotencyKey) {
        if (type == null) {
            throw new IllegalArgumentException("Outbox event type is required");
        }
        String key = idempotencyKey == null || idempotencyKey.isBlank()
                ? UUID.randomUUID().toString()
                : idempotencyKey;
        EventOutbox existing = EventOutbox.find("idempotencyKey", key).firstResult();
        if (existing != null) {
            LOG.debugf("Outbox event already exists type=%s idempotencyKey=%s", type.wireName(), key);
            return null;
        }
        EventOutbox event = new EventOutbox();
        if (eventId != null) {
            event.id = eventId;
        }
        event.tenantId = tenantId;
        event.eventType = type.wireName();
        event.aggregateType = aggregateType;
        event.aggregateId = aggregateId;
        event.idempotencyKey = key;
        try {
            event.payload = payload == null ? "{}" : objectMapper.writeValueAsString(payload);
        } catch (Exception e) {
            throw new IllegalStateException("Cannot serialize outbox payload", e);
        }
        event.traceId = traceId();
        event.persist();
        LOG.debugf("Outbox event enqueued id=%s type=%s tenant=%s trace_id=%s",
                event.id, event.eventType, tenantId, event.traceId);
        return event.id;
    }

    private static String traceId() {
        String traceId = Span.current().getSpanContext().getTraceId();
        return traceId == null || traceId.isBlank() ? null : traceId;
    }
}
