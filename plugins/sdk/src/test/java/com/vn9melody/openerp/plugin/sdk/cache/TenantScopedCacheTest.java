package com.vn9melody.openerp.plugin.sdk.cache;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;
import org.junit.jupiter.api.Test;

class TenantScopedCacheTest {

    private static final UUID TENANT_A = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID TENANT_B = UUID.fromString("22222222-2222-2222-2222-222222222222");

    @Test
    void invalidatingTenantADoesNotDeleteTenantBCache() {
        TenantScopedCache<String> cache = new TenantScopedCache<>();
        cache.put(TENANT_A, "catalog", "items", "A");
        cache.put(TENANT_B, "catalog", "items", "B");

        int removed = cache.invalidate(new CacheInvalidationEvent(
                TENANT_A.toString(), "catalog", "items", "1.0.0", "idem-1", "2026-12-06T00:00:00Z"));

        assertEquals(1, removed);
        assertNull(cache.get(TENANT_A, "catalog", "items"));
        assertEquals("B", cache.get(TENANT_B, "catalog", "items"));
    }

    @Test
    void wildcardInvalidationIsStillTenantScoped() {
        TenantScopedCache<String> cache = new TenantScopedCache<>();
        cache.put(TENANT_A, "catalog", "one", "A1");
        cache.put(TENANT_A, "catalog", "two", "A2");
        cache.put(TENANT_B, "catalog", "one", "B1");

        int removed = cache.invalidate(new CacheInvalidationEvent(
                TENANT_A.toString(), "catalog", "*", "", "idem-2", null));

        assertEquals(2, removed);
        assertEquals("B1", cache.get(TENANT_B, "catalog", "one"));
        assertTrue(cache.get(TENANT_A, "catalog", "one") == null);
    }

    @Test
    void invalidEventIsIgnored() {
        TenantScopedCache<String> cache = new TenantScopedCache<>();
        cache.put(TENANT_A, "catalog", "items", "A");
        assertEquals(0, cache.invalidate(new CacheInvalidationEvent(
                "not-a-uuid", "catalog", "items", "", "idem-3", null)));
        assertEquals("A", cache.get(TENANT_A, "catalog", "items"));
    }
}
