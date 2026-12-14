package com.vn9melody.openerp.plugins.catalog.resource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import org.junit.jupiter.api.Test;

/**
 * TASK-623 / S-30: the legacy entity-write rollback endpoint rejects fanout
 * tokens and user context before any write.
 */
class CatalogLegacyEntityWriteResourceTest {

    @Test
    void fanoutTokenIsRejectedBeforeAnyWrite() {
        CatalogLegacyEntityWriteResource resource = new CatalogLegacyEntityWriteResource();
        ApiException error = assertThrows(ApiException.class,
                () -> resource.applyLegacyProxy("legacy-fanout-token", null, null, null));
        assertEquals(403, error.getStatusCode());
        assertEquals("CROSS_PLUGIN_WRITE_FANOUT_FORBIDDEN", error.getCode());
    }

    @Test
    void userBearerIsRejectedBeforeAnyWrite() {
        CatalogLegacyEntityWriteResource resource = new CatalogLegacyEntityWriteResource();
        ApiException error = assertThrows(ApiException.class,
                () -> resource.applyLegacyProxy(null, "Bearer user-token", null, null));
        assertEquals(403, error.getStatusCode());
        assertEquals("CROSS_PLUGIN_WRITE_TARGET_DISPATCH_FORBIDDEN", error.getCode());
    }

    @Test
    void userHeaderIsRejectedBeforeAnyWrite() {
        CatalogLegacyEntityWriteResource resource = new CatalogLegacyEntityWriteResource();
        ApiException error = assertThrows(ApiException.class,
                () -> resource.applyLegacyProxy(null, null, "11111111-1111-4111-8111-111111111111", null));
        assertEquals(403, error.getStatusCode());
        assertEquals("CROSS_PLUGIN_WRITE_TARGET_DISPATCH_FORBIDDEN", error.getCode());
    }
}
