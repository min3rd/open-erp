package com.vn9melody.openerp.modules.eventhub.cache;

import io.quarkus.arc.Arc;
import io.quarkus.redis.datasource.RedisDataSource;
import io.quarkus.redis.datasource.keys.KeyScanArgs;
import io.quarkus.redis.datasource.keys.KeyScanCursor;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Tenant-and-plugin-qualified cache index for Core-side caches, refactored per
 * ADR-S21-004 §8.2.1 (V-S21-89).
 *
 * <p><strong>Shared state:</strong> when a Quarkus Arc container is present,
 * entries are written to Redis under {@code openerp:cache:<plugin>:<tenant>:
 * <namespace>:<key>} with a TTL, so replicas see the same values and an
 * invalidation published by one instance removes the same keys on all of them.
 * The local L1 mirror is bounded and TTL-aware; it is a read-through optimisation
 * only and is never authoritative for a second tenant.</p>
 *
 * <p>Outside CDI (plain unit tests) the class degrades to the bounded L1, which
 * remains strictly tenant/plugin qualified. A {@code null} tenant/plugin/key is
 * rejected; there is no shared "global" bucket.</p>
 */
public final class TenantCacheIndex {

    public static final String KEY_PREFIX = "openerp:cache:";
    private static final long DEFAULT_TTL_SECONDS = 60;
    private static final int DEFAULT_L1_MAX = 512;

    /** Stateless shared client only; set by {@link TenantCacheRedisBridge} at startup. */
    private static volatile RedisDataSource sharedRedis;

    private final long ttlSeconds;
    private final int l1Max;
    private final RedisDataSource injectedRedis;
    /** Short-lived tombstones stop a just-invalidated key being re-read from Redis. */
    private final ConcurrentHashMap<String, Long> tombstones = new ConcurrentHashMap<>();

    /** Access-ordered bounded L1 mirror, guarded by {@code this}. */
    private final LinkedHashMap<String, L1Entry> l1 = new LinkedHashMap<>(64, 0.75f, true);

    public TenantCacheIndex() {
        this(DEFAULT_TTL_SECONDS, DEFAULT_L1_MAX, null);
    }

    public TenantCacheIndex(long ttlSeconds, int l1Max) {
        this(ttlSeconds, l1Max, null);
    }

    public TenantCacheIndex(long ttlSeconds, int l1Max, RedisDataSource injectedRedis) {
        this.ttlSeconds = Math.max(1, ttlSeconds);
        this.l1Max = Math.max(1, l1Max);
        this.injectedRedis = injectedRedis;
    }

    public void put(UUID tenantId, String namespace, String key, Object value) {
        if (tenantId == null || namespace == null || key == null) {
            return;
        }
        String redisKey = redisKey(tenantId, namespace, key);
        tombstones.remove(redisKey);
        RedisDataSource redis = redis();
        if (redis != null) {
            try {
                redis.value(String.class).setex(redisKey, ttlSeconds, String.valueOf(value));
            } catch (RuntimeException e) {
                // Cache writes must never break the business request; L1 stays usable.
                java.util.logging.Logger.getLogger(TenantCacheIndex.class.getName())
                        .fine("Redis cache write failed: " + e.getMessage());
            }
        }
        putL1(redisKey, value);
    }

    public Object get(UUID tenantId, String namespace, String key) {
        if (tenantId == null || namespace == null || key == null) {
            return null;
        }
        String redisKey = redisKey(tenantId, namespace, key);
        Long tombstone = tombstones.get(redisKey);
        if (tombstone != null) {
            if (tombstone > System.nanoTime()) {
                return null;
            }
            tombstones.remove(redisKey);
        }
        Object local = getL1(redisKey);
        if (local != null) {
            return local;
        }
        RedisDataSource redis = redis();
        if (redis != null) {
            try {
                String value = redis.value(String.class).get(redisKey);
                if (value != null) {
                    putL1(redisKey, value);
                    return value;
                }
            } catch (RuntimeException e) {
                java.util.logging.Logger.getLogger(TenantCacheIndex.class.getName())
                        .fine("Redis cache read failed: " + e.getMessage());
            }
        }
        return null;
    }

    /**
     * Removes only entries owned by the event tenant. A {@code *} key clears the
     * whole namespace; a {@code *} namespace clears every cache of that tenant.
     */
    public int invalidate(CacheInvalidationEvent event) {
        if (event == null || !event.valid()) {
            return 0;
        }
        UUID tenantId = event.tenantUuid();
        String namespace = event.namespace();
        String key = event.normalizedKey();
        String pattern = "*".equals(namespace)
                ? KEY_PREFIX + "*:" + tenantId + ":*"
                : KEY_PREFIX + pluginOf(namespace) + ":" + tenantId + ":" + namespace + ":"
                    + ("*".equals(key) ? "*" : key);
        int removed = removeMatchingL1(pattern);
        RedisDataSource redis = redis();
        if (redis != null) {
            try {
                KeyScanCursor<String> cursor = redis.key().scan(new KeyScanArgs().match(pattern).count(200));
                while (cursor.hasNext()) {
                    Set<String> batch = cursor.next();
                    if (!batch.isEmpty()) {
                        removed += redis.key().del(batch.toArray(String[]::new));
                        long expires = System.nanoTime() + 2_000_000_000L;
                        batch.forEach(name -> tombstones.put(name, expires));
                    }
                }
            } catch (RuntimeException e) {
                java.util.logging.Logger.getLogger(TenantCacheIndex.class.getName())
                        .fine("Redis cache invalidation failed: " + e.getMessage());
            }
        }
        return removed;
    }

    private synchronized void putL1(String redisKey, Object value) {
        l1.put(redisKey, new L1Entry(value, System.nanoTime() + ttlSeconds * 1_000_000_000L));
        while (l1.size() > l1Max) {
            String oldest = l1.keySet().iterator().next();
            l1.remove(oldest);
        }
    }

    private synchronized Object getL1(String redisKey) {
        L1Entry entry = l1.get(redisKey);
        if (entry == null) {
            return null;
        }
        if (entry.expiresAtNanos <= System.nanoTime()) {
            l1.remove(redisKey);
            return null;
        }
        return entry.value;
    }

    private synchronized int removeMatchingL1(String pattern) {
        int removed = 0;
        java.util.Iterator<Map.Entry<String, L1Entry>> iterator = l1.entrySet().iterator();
        while (iterator.hasNext()) {
            String key = iterator.next().getKey();
            if (matchesGlob(pattern, key)) {
                iterator.remove();
                tombstones.put(key, System.nanoTime() + 2_000_000_000L);
                removed++;
            }
        }
        return removed;
    }

    /** Minimal glob matcher: only {@code *} is a wildcard; everything else is literal. */
    private static boolean matchesGlob(String pattern, String value) {
        int cursor = 0;
        int segment = 0;
        while (segment < pattern.length()) {
            int star = pattern.indexOf('*', segment);
            if (star < 0) {
                String tail = pattern.substring(segment);
                return value.startsWith(tail, cursor) && value.length() == cursor + tail.length();
            }
            String literal = pattern.substring(segment, star);
            int found = value.indexOf(literal, cursor);
            if (found < 0) {
                return false;
            }
            cursor = found + literal.length();
            segment = star + 1;
        }
        return true;
    }

    static void setSharedRedis(RedisDataSource redis) {
        sharedRedis = redis;
    }

    private RedisDataSource redis() {
        if (injectedRedis != null) {
            return injectedRedis;
        }
        if (sharedRedis != null) {
            return sharedRedis;
        }
        if (Arc.container() == null) {
            return null;
        }
        try {
            return Arc.container().instance(RedisDataSource.class).get();
        } catch (RuntimeException e) {
            return null;
        }
    }

    private static String redisKey(UUID tenantId, String namespace, String key) {
        return KEY_PREFIX + pluginOf(namespace) + ":" + tenantId + ":" + namespace + ":" + key;
    }

    private static String pluginOf(String namespace) {
        return namespace.startsWith("plugin:") && namespace.length() > 7
                ? namespace.substring(7, namespace.indexOf(':', 7) < 0 ? namespace.length() : namespace.indexOf(':', 7))
                : "core";
    }

    private record L1Entry(Object value, long expiresAtNanos) {
    }
}
