package com.vn9melody.openerp.core.outbox;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import java.util.List;
import java.util.UUID;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

/**
 * Slim transactional outbox writer kept for auth email events
 * (Sprint 22 / W3: message-broker relay removed from the modular monolith). When
 * {@code openerp.outbox.enabled} is false (default) callers use the existing
 * post-commit email dispatch path; setting it to true writes a
 * {@code PENDING} row into the legacy {@code event_outbox} table in the
 * caller's transaction (no broker relay ships in the monolith).
 */
@ApplicationScoped
public class OutboxService {

    private static final Logger LOG = Logger.getLogger(OutboxService.class);

    @Inject
    ObjectMapper objectMapper;

    @Inject
    EntityManager entityManager;

    @ConfigProperty(name = "openerp.outbox.enabled", defaultValue = "false")
    boolean enabled;

    public boolean enabled() {
        return enabled;
    }

    /**
     * Enqueues one event in the caller's transaction.
     *
     * @return the persisted row id, or {@code null} when a row with the same
     *         idempotency key already exists
     */
    public UUID enqueue(UUID tenantId, OutboxEventType type, String aggregateType, String aggregateId,
                        Object payload, String idempotencyKey) {
        return enqueue(null, tenantId, type, aggregateType, aggregateId, payload, idempotencyKey);
    }

    public UUID enqueue(UUID eventId, UUID tenantId, OutboxEventType type, String aggregateType,
                        String aggregateId, Object payload, String idempotencyKey) {
        if (type == null) {
            throw new IllegalArgumentException("Outbox event type is required");
        }
        String key = idempotencyKey == null || idempotencyKey.isBlank()
                ? UUID.randomUUID().toString()
                : idempotencyKey;
        UUID rowId = eventId != null ? eventId : UUID.randomUUID();
        String jsonPayload;
        try {
            jsonPayload = payload == null ? "{}" : objectMapper.writeValueAsString(payload);
        } catch (Exception e) {
            throw new IllegalStateException("Cannot serialize outbox payload", e);
        }
        List<?> existing = entityManager.createNativeQuery(
                        "SELECT id FROM event_outbox WHERE idempotency_key = ?1")
                .setParameter(1, key)
                .getResultList();
        if (!existing.isEmpty()) {
            LOG.debugf("Outbox event already exists type=%s", type.wireName());
            return null;
        }
        int inserted = entityManager.createNativeQuery("""
                INSERT INTO event_outbox
                    (id, tenant_id, event_type, aggregate_type, aggregate_id, payload,
                     idempotency_key, status, attempts, next_attempt_at, created_at)
                VALUES (?1, ?2, ?3, ?4, ?5, CAST(?6 AS jsonb), ?7, 'PENDING', 0, NOW(), NOW())
                ON CONFLICT (idempotency_key) DO NOTHING
                """)
                .setParameter(1, rowId)
                .setParameter(2, tenantId)
                .setParameter(3, type.wireName())
                .setParameter(4, aggregateType)
                .setParameter(5, aggregateId)
                .setParameter(6, jsonPayload)
                .setParameter(7, key)
                .executeUpdate();
        if (inserted == 0) {
            return null;
        }
        LOG.debugf("Outbox event enqueued id=%s type=%s", rowId, type.wireName());
        return rowId;
    }
}
