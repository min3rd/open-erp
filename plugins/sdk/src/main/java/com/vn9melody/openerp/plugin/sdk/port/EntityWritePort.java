package com.vn9melody.openerp.plugin.sdk.port;

import java.util.Map;
import java.util.UUID;

/**
 * In-process cross-module entity write port (Sprint 22 / ADR-S22-002 §2.5.1
 * X5; replaces the gRPC cross-plugin write command service). Each target module
 * that accepts writes from other modules implements this port; the caller
 * dispatches by {@link #moduleKey()} (e.g. {@code catalog}, {@code employee}).
 * The tenant is taken from the authenticated request context.
 */
public interface EntityWritePort {

    /** Module that owns the target entity (matches ModuleKey value / package key). */
    String moduleKey();

    /** Applies one write idempotently by {@code eventId} / {@code idempotencyKey}. */
    Outcome apply(String producerModule, String entity, UUID eventId,
                  String idempotencyKey, Map<String, Object> record);

    /** Current delivery status for an event: APPLIED / FAILED / NOT_FOUND. */
    String status(UUID eventId);

    record Outcome(String aggregateId, boolean duplicate) {
    }
}
