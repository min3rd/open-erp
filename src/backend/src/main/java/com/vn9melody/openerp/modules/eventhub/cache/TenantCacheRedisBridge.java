package com.vn9melody.openerp.modules.eventhub.cache;

import io.quarkus.redis.datasource.RedisDataSource;
import io.quarkus.runtime.StartupEvent;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.inject.Inject;
import jakarta.annotation.PostConstruct;

/**
 * Hands the stateless Redis datasource to {@link TenantCacheIndex} instances
 * created outside CDI (e.g. {@code CacheInvalidationService.cacheIndex()}).
 *
 * <p>The static holder carries only the shared, stateless Redis client — never
 * a tenant id, credential or connection. This is required because the pub/sub
 * invalidation callback runs on a Vert.x event-loop thread where a direct
 * {@code Arc.container().instance(...)} lookup is not guaranteed to resolve.</p>
 */
@ApplicationScoped
public class TenantCacheRedisBridge {

    @Inject
    RedisDataSource redis;

    @PostConstruct
    void register() {
        TenantCacheIndex.setSharedRedis(redis);
    }

    void onStart(@Observes StartupEvent event) {
        // Force eager initialisation before any cache invalidation can arrive.
        register();
    }
}
