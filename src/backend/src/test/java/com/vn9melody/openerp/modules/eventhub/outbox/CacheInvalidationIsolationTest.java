package com.vn9melody.openerp.modules.eventhub.outbox;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.vn9melody.openerp.modules.eventhub.service.CacheInvalidationService;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/**
 * AC-S19-16: invalidation events carry tenant_id and never clear another
 * tenant's cache entry. Uses real Redis Pub/Sub (test database index /1).
 */
@QuarkusTest
class CacheInvalidationIsolationTest {

    private static final UUID TENANT_A = UUID.fromString("aaaaaaaa-1111-4111-8111-111111111111");
    private static final UUID TENANT_B = UUID.fromString("bbbbbbbb-2222-4222-8222-222222222222");

    @Inject
    CacheInvalidationService cacheInvalidationService;

    @Test
    void publishedEventOnlyInvalidatesItsTenant() throws Exception {
        cacheInvalidationService.cacheIndex().put(TENANT_A, "plugin:catalog", "items", "A");
        cacheInvalidationService.cacheIndex().put(TENANT_B, "plugin:catalog", "items", "B");

        cacheInvalidationService.publish(TENANT_A, "plugin:catalog", "items", "1.0.0");

        awaitRemoved(TENANT_A, "plugin:catalog", "items");
        assertEquals("B", cacheInvalidationService.cacheIndex().get(TENANT_B, "plugin:catalog", "items"));
    }

    @Test
    void directPayloadForTenantBDoesNotTouchTenantA() {
        cacheInvalidationService.cacheIndex().put(TENANT_A, "plugin:crm", "customers", "A");
        cacheInvalidationService.cacheIndex().put(TENANT_B, "plugin:crm", "customers", "B");

        cacheInvalidationService.handlePayload("""
                {"tenant_id":"%s","namespace":"plugin:crm","key":"customers",
                 "version":"1.0.0","idempotency_key":"manual-1","occurred_at":"2026-12-06T00:00:00Z"}
                """.formatted(TENANT_B));

        assertNull(cacheInvalidationService.cacheIndex().get(TENANT_B, "plugin:crm", "customers"));
        assertEquals("A", cacheInvalidationService.cacheIndex().get(TENANT_A, "plugin:crm", "customers"));
    }

    @Test
    void malformedPayloadIsIgnored() {
        cacheInvalidationService.cacheIndex().put(TENANT_A, "plugin:crm", "customers", "A");
        cacheInvalidationService.handlePayload("{not-json");
        assertEquals("A", cacheInvalidationService.cacheIndex().get(TENANT_A, "plugin:crm", "customers"));
    }

    private void awaitRemoved(UUID tenantId, String namespace, String key) throws Exception {
        long deadline = System.currentTimeMillis() + 5000;
        while (System.currentTimeMillis() < deadline) {
            if (cacheInvalidationService.cacheIndex().get(tenantId, namespace, key) == null) {
                return;
            }
            Thread.sleep(50);
        }
        throw new AssertionError("Cache invalidation event was not consumed in time");
    }
}
