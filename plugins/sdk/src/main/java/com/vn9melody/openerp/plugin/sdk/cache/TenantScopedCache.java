package com.vn9melody.openerp.plugin.sdk.cache;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In-memory cache helper that scopes every entry by tenant. Invalidation is
 * fail-safe: an event can only remove entries of its own tenant, so two tenants
 * sharing one plugin process cannot delete each other's cache.
 */
public final class TenantScopedCache<V> {

    private final Map<UUID, Map<String, Map<String, V>>> tenants = new ConcurrentHashMap<>();

    public void put(UUID tenantId, String namespace, String key, V value) {
        if (tenantId == null || namespace == null || key == null) {
            return;
        }
        tenants.computeIfAbsent(tenantId, ignored -> new ConcurrentHashMap<>())
                .computeIfAbsent(namespace, ignored -> new ConcurrentHashMap<>())
                .put(key, value);
    }

    public V get(UUID tenantId, String namespace, String key) {
        Map<String, Map<String, V>> namespaces = tenants.get(tenantId);
        if (namespaces == null) {
            return null;
        }
        Map<String, V> entries = namespaces.get(namespace);
        return entries == null ? null : entries.get(key);
    }

    public int invalidate(CacheInvalidationEvent event) {
        if (event == null || !event.valid()) {
            return 0;
        }
        Map<String, Map<String, V>> namespaces = tenants.get(event.tenantUuid());
        if (namespaces == null) {
            return 0;
        }
        if ("*".equals(event.namespace())) {
            int removed = namespaces.values().stream().mapToInt(Map::size).sum();
            namespaces.clear();
            return removed;
        }
        Map<String, V> entries = namespaces.get(event.namespace());
        if (entries == null) {
            return 0;
        }
        if ("*".equals(event.normalizedKey())) {
            int removed = entries.size();
            entries.clear();
            return removed;
        }
        return entries.remove(event.normalizedKey()) == null ? 0 : 1;
    }
}
