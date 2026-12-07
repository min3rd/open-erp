package com.vn9melody.openerp.modules.eventhub.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vn9melody.openerp.modules.eventhub.cache.CacheInvalidationEvent;
import com.vn9melody.openerp.modules.eventhub.cache.TenantCacheIndex;
import io.opentelemetry.api.trace.Span;
import io.quarkus.redis.datasource.ReactiveRedisDataSource;
import io.quarkus.redis.datasource.RedisDataSource;
import io.quarkus.runtime.StartupEvent;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.inject.Inject;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

/**
 * Publishes the {@code openerp:cache-invalidate} contract and applies incoming
 * events to Core-side caches. The event always includes {@code tenant_id}; the
 * consumer only removes keys owned by that tenant.
 */
@ApplicationScoped
public class CacheInvalidationService {

    public static final String DEFAULT_CHANNEL = "openerp:cache-invalidate";
    private static final Logger LOG = Logger.getLogger(CacheInvalidationService.class);

    @Inject
    RedisDataSource redis;

    @Inject
    ReactiveRedisDataSource reactiveRedis;

    @Inject
    ObjectMapper objectMapper;

    @ConfigProperty(name = "openerp.cache.invalidation.channel", defaultValue = DEFAULT_CHANNEL)
    String channel;

    private final TenantCacheIndex cacheIndex = new TenantCacheIndex();

    void onStart(@Observes StartupEvent event) {
        subscribe();
    }

    public void subscribe() {
        reactiveRedis.pubsub(String.class)
                .subscribe(channel, this::handlePayload)
                .subscribe().with(
                        subscriber -> LOG.infof("Cache invalidation subscriber ready on channel %s", channel),
                        failure -> LOG.errorf(failure, "Cache invalidation subscriber failed to start"));
    }

    public void publish(UUID tenantId, String namespace, String key, String version) {
        if (tenantId == null || namespace == null || namespace.isBlank()) {
            return;
        }
        try {
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("tenant_id", tenantId.toString());
            payload.put("namespace", namespace);
            payload.put("key", key == null || key.isBlank() ? "*" : key);
            payload.put("version", version == null ? "" : version);
            payload.put("idempotency_key", UUID.randomUUID().toString());
            payload.put("occurred_at", Instant.now().toString());
            redis.pubsub(String.class).publish(channel, objectMapper.writeValueAsString(payload));
            Span span = Span.current();
            if (span.getSpanContext().isValid()) {
                span.addEvent("cache_invalidation_published");
            }
            LOG.debugf("Published cache invalidation tenant=%s namespace=%s key=%s trace_id=%s",
                    tenantId, namespace, key, span.getSpanContext().getTraceId());
        } catch (Exception e) {
            // Cache invalidation must never break the business transaction.
            LOG.warnf("Unable to publish cache invalidation tenant=%s namespace=%s: %s",
                    tenantId, namespace, e.getMessage());
        }
    }

    public void handlePayload(String payload) {
        if (payload == null || payload.isBlank()) {
            return;
        }
        try {
            CacheInvalidationEvent event = objectMapper.readValue(payload, CacheInvalidationEvent.class);
            if (!event.valid()) {
                return;
            }
            int removed = cacheIndex.invalidate(event);
            LOG.debugf("Cache invalidation tenant=%s namespace=%s key=%s removed=%d",
                    event.tenantId(), event.namespace(), event.normalizedKey(), removed);
        } catch (Exception e) {
            LOG.warnf("Ignoring malformed cache invalidation payload: %s", e.getMessage());
        }
    }

    public TenantCacheIndex cacheIndex() {
        return cacheIndex;
    }
}
