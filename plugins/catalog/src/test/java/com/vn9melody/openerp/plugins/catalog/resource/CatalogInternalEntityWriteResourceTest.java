package com.vn9melody.openerp.plugins.catalog.resource;

import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * TASK-623 / HANDOFF-S21-026 M-10: the catalog target applier rejects the
 * retired fanout identity header and any user context before writing.
 */
class CatalogInternalEntityWriteResourceTest {

    @Test
    void fanoutTokenIsRejectedBeforeAnyWrite() {
        CatalogInternalEntityWriteResource resource = new CatalogInternalEntityWriteResource();
        ApiException error = assertThrows(ApiException.class,
                () -> resource.apply("legacy-fanout-token", null, null, null));
        assertEquals(403, error.getStatusCode());
        assertEquals("CROSS_PLUGIN_WRITE_FANOUT_FORBIDDEN", error.getCode());
    }

    @Test
    void userBearerIsRejectedBeforeAnyWrite() {
        CatalogInternalEntityWriteResource resource = new CatalogInternalEntityWriteResource();
        ApiException error = assertThrows(ApiException.class,
                () -> resource.apply(null, "Bearer user-token", null, null));
        assertEquals(403, error.getStatusCode());
        assertEquals("CROSS_PLUGIN_WRITE_TARGET_DISPATCH_FORBIDDEN", error.getCode());
    }

    @Test
    void userHeaderIsRejectedBeforeAnyWrite() {
        CatalogInternalEntityWriteResource resource = new CatalogInternalEntityWriteResource();
        ApiException error = assertThrows(ApiException.class,
                () -> resource.apply(null, null, "11111111-1111-4111-8111-111111111111", null));
        assertEquals(403, error.getStatusCode());
        assertEquals("CROSS_PLUGIN_WRITE_TARGET_DISPATCH_FORBIDDEN", error.getCode());
    }
}
