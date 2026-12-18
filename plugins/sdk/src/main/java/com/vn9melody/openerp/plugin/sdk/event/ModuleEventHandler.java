package com.vn9melody.openerp.plugin.sdk.event;

/**
 * In-process domain event subscriber (Sprint 22 / ADR-S22-002 §2.5.2 X8,
 * DES-ARCH-S22-001 §4). Modules expose one {@code @ApplicationScoped} CDI bean
 * per subscription; Core's {@code ModuleEventDispatcher} drains
 * {@code module_outbox_events} and invokes every handler that
 * {@link #supports(ModuleDomainEvent) supports} the event.
 *
 * <p>Handlers must be idempotent: retries reuse the same {@code eventId}
 * ({@code deliveryId}). They run inside a tenant GUC transaction bound to
 * {@code event.tenantId()}. Logs carry codes only — never the payload.</p>
 */
public interface ModuleEventHandler {

    /** True when this handler consumes the event (module, type, entity filter). */
    boolean supports(ModuleDomainEvent event);

    /** Delivers the event; throwing marks the delivery for retry/backoff. */
    void handle(ModuleDomainEvent event);
}
