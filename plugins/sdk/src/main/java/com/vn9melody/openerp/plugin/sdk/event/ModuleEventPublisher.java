package com.vn9melody.openerp.plugin.sdk.event;

/**
 * Module-facing business event publisher facade (Sprint 22 / ADR-S22-002 §2.5.1,
 * DES-ARCH-S22-001 §4). Modules publish domain events in-process; Core's
 * implementation writes a {@code module_outbox_events} row in the caller's
 * transaction (no message broker, no RPC, no REST).
 *
 * <p>Publishing stays best-effort: a missing/duplicate dependency or a publish
 * failure is logged and never propagated into the business action. Logs carry
 * only the event type and delivery id — never the payload (which may contain
 * PII).</p>
 */
public interface ModuleEventPublisher {

    /**
     * Publishes one domain event.
     *
     * @param eventType      lower.dot.case event type (e.g. {@code form.response.submitted})
     * @param entity         aggregate entity name
     * @param aggregateId    aggregate identifier
     * @param payload        JSON-serializable payload (may contain PII; never logged)
     * @param idempotencyKey optional deterministic idempotency key
     * @return true when a NEW event was accepted; false on duplicate/skip/failure
     */
    boolean publish(String eventType, String entity, String aggregateId,
                    Object payload, String idempotencyKey);

    /**
     * Explicit-tenant variant for callers whose transaction opened its own
     * tenant scope (e.g. {@code InventoryTx}). Default delegates to the
     * context-derived variant.
     */
    default boolean publish(java.util.UUID tenantId, String eventType, String entity,
                            String aggregateId, Object payload, String idempotencyKey) {
        return publish(eventType, entity, aggregateId, payload, idempotencyKey);
    }
}
