package com.vn9melody.openerp.plugin.sdk.event;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * One persisted cross-module domain event drained from
 * {@code module_outbox_events} (Sprint 22 / ADR-S22-002 §2.5.1, §2.8,
 * DES-ARCH-S22-001 §4).
 *
 * <p>Lives in the shared SDK jar so module {@link ModuleEventHandler} beans can
 * consume events without depending on the Core backend artifact. Payloads may
 * contain PII and are never logged by the dispatcher.</p>
 */
public record ModuleDomainEvent(
        UUID id,
        UUID tenantId,
        UUID eventId,
        String eventType,
        String sourceModule,
        String aggregateType,
        String aggregateId,
        Map<String, Object> payload,
        int attempts) {

    public ModuleDomainEvent {
        payload = payload == null
                ? Map.of()
                : Collections.unmodifiableMap(new LinkedHashMap<>(payload));
    }
}
