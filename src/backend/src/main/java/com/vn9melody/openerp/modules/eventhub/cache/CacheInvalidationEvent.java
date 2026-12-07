package com.vn9melody.openerp.modules.eventhub.cache;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import java.time.Instant;
import java.util.UUID;

/**
 * Cache invalidation contract (Sprint 19 / TASK-565). The same JSON shape is
 * published in {@code plugin-sdk} and consumed by plugin runtimes.
 */
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public record CacheInvalidationEvent(
        String tenantId,
        String namespace,
        String key,
        String version,
        String idempotencyKey,
        String occurredAt) {

    public UUID tenantUuid() {
        if (tenantId == null || tenantId.isBlank()) {
            return null;
        }
        try {
            return UUID.fromString(tenantId);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    public boolean valid() {
        return tenantUuid() != null && namespace != null && !namespace.isBlank();
    }

    public String normalizedKey() {
        return key == null || key.isBlank() ? "*" : key;
    }

    public String occurredAtOrNow() {
        return occurredAt == null || occurredAt.isBlank() ? Instant.now().toString() : occurredAt;
    }
}
