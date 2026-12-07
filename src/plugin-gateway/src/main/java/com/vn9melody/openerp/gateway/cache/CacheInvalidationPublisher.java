package com.vn9melody.openerp.gateway.cache;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.opentelemetry.api.trace.Span;
import io.quarkus.redis.datasource.RedisDataSource;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

/**
 * Publishes the {@code openerp:cache-invalidate} contract after a plugin data
 * mutation commits. Payload fields match the plugin-sdk
 * {@code CacheInvalidationEvent}: tenant_id, namespace, key, version,
 * idempotency_key and occurred_at. Cache keys always carry the tenant.
 */
@ApplicationScoped
public class CacheInvalidationPublisher {

    public static final String DEFAULT_CHANNEL = "openerp:cache-invalidate";
    private static final Logger LOG = Logger.getLogger(CacheInvalidationPublisher.class);

    @Inject
    RedisDataSource redis;

    @Inject
    ObjectMapper objectMapper;

    @ConfigProperty(name = "openerp.cache.invalidation.channel", defaultValue = DEFAULT_CHANNEL)
    String channel;

    public void publish(UUID tenantId, String namespace, String key, String version) {
        if (tenantId == null || namespace == null || namespace.isBlank()) {
            return;
        }
        try {
            Map<String, Object> event = new LinkedHashMap<>();
            event.put("tenant_id", tenantId.toString());
            event.put("namespace", namespace);
            event.put("key", key == null || key.isBlank() ? "*" : key);
            event.put("version", version == null ? "" : version);
            event.put("idempotency_key", UUID.randomUUID().toString());
            event.put("occurred_at", Instant.now().toString());
            redis.pubsub(String.class).publish(channel, objectMapper.writeValueAsString(event));
            Span span = Span.current();
            if (span.getSpanContext().isValid()) {
                span.addEvent("cache_invalidation_published");
            }
            LOG.debugf("Published cache invalidation tenant=%s namespace=%s key=%s trace_id=%s",
                    tenantId, namespace, key, span.getSpanContext().getTraceId());
        } catch (Exception e) {
            // Cache invalidation must never break the committed mutation.
            LOG.warnf("Unable to publish cache invalidation tenant=%s namespace=%s: %s",
                    tenantId, namespace, e.getMessage());
        }
    }
}
