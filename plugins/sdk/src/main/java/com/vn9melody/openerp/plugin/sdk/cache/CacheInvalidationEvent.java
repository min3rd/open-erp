package com.vn9melody.openerp.plugin.sdk.cache;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import java.util.UUID;

/**
 * Cache invalidation contract (Sprint 19 / TASK-565). Payload is published on
 * Redis Pub/Sub channel {@link CacheInvalidationChannel#CHANNEL} by the Plugin
 * Data Gateway/Core after a committed plugin data mutation.
 *
 * <p>The tenant is always part of the event; a plugin must reject/ignore events
 * whose tenant does not match its own context.</p>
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
        return occurredAt == null || occurredAt.isBlank()
                ? java.time.Instant.now().toString()
                : occurredAt;
    }
}
