package com.vn9melody.openerp.modules.eventhub.cache;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Tenant-qualified in-memory cache index used by Core-side caches. A cache key
 * is always scoped by {@code tenantId -> namespace -> key}; an invalidation
 * event can therefore never delete another tenant's entries.
 */
public final class TenantCacheIndex {

    private final Map<UUID, Map<String, Map<String, Object>>> tenants = new ConcurrentHashMap<>();

    public void put(UUID tenantId, String namespace, String key, Object value) {
        if (tenantId == null || namespace == null || key == null) {
            return;
        }
        tenants.computeIfAbsent(tenantId, ignored -> new ConcurrentHashMap<>())
                .computeIfAbsent(namespace, ignored -> new ConcurrentHashMap<>())
                .put(key, value);
    }

    public Object get(UUID tenantId, String namespace, String key) {
        Map<String, Map<String, Object>> namespaces = tenants.get(tenantId);
        if (namespaces == null) {
            return null;
        }
        Map<String, Object> entries = namespaces.get(namespace);
        return entries == null ? null : entries.get(key);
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
        Map<String, Map<String, Object>> namespaces = tenants.get(tenantId);
        if (namespaces == null) {
            return 0;
        }
        String namespace = event.namespace();
        if ("*".equals(namespace)) {
            int removed = namespaces.values().stream().mapToInt(Map::size).sum();
            namespaces.clear();
            return removed;
        }
        Map<String, Object> entries = namespaces.get(namespace);
        if (entries == null) {
            return 0;
        }
        String key = event.normalizedKey();
        if ("*".equals(key)) {
            int removed = entries.size();
            entries.clear();
            return removed;
        }
        return entries.remove(key) == null ? 0 : 1;
    }
}
