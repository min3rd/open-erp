package com.vn9melody.openerp.plugins.employee.resource;

import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * TASK-623 / HANDOFF-S21-026 M-10: the target applier rejects the retired
 * fanout identity header and any user context before touching the service.
 */
class EmployeeInternalEntityWriteResourceTest {

    @Test
    void fanoutTokenIsRejectedBeforeAnyWrite() {
        EmployeeInternalEntityWriteResource resource = new EmployeeInternalEntityWriteResource();
        ApiException error = assertThrows(ApiException.class,
                () -> resource.apply("legacy-fanout-token", null, null, null));
        assertEquals(403, error.getStatusCode());
        assertEquals("CROSS_PLUGIN_WRITE_FANOUT_FORBIDDEN", error.getCode());
    }

    @Test
    void userBearerIsRejectedBeforeAnyWrite() {
        EmployeeInternalEntityWriteResource resource = new EmployeeInternalEntityWriteResource();
        ApiException error = assertThrows(ApiException.class,
                () -> resource.apply(null, "Bearer user-token", null, null));
        assertEquals(403, error.getStatusCode());
        assertEquals("CROSS_PLUGIN_WRITE_TARGET_DISPATCH_FORBIDDEN", error.getCode());
    }

    @Test
    void userHeaderIsRejectedBeforeAnyWrite() {
        EmployeeInternalEntityWriteResource resource = new EmployeeInternalEntityWriteResource();
        ApiException error = assertThrows(ApiException.class,
                () -> resource.apply(null, null, "11111111-1111-4111-8111-111111111111", null));
        assertEquals(403, error.getStatusCode());
        assertEquals("CROSS_PLUGIN_WRITE_TARGET_DISPATCH_FORBIDDEN", error.getCode());
    }

    @Test
    void legacyProxyRejectsFanoutTokenBeforeAnyWrite() {
        EmployeeLegacyEntityWriteResource resource = new EmployeeLegacyEntityWriteResource();
        ApiException error = assertThrows(ApiException.class,
                () -> resource.applyLegacyProxy("legacy-fanout-token", null, null, null));
        assertEquals(403, error.getStatusCode());
        assertEquals("CROSS_PLUGIN_WRITE_FANOUT_FORBIDDEN", error.getCode());
    }

    @Test
    void legacyProxyRejectsUserBearerAndUserHeaderBeforeAnyWrite() {
        EmployeeLegacyEntityWriteResource resource = new EmployeeLegacyEntityWriteResource();
        ApiException bearerErr = assertThrows(ApiException.class,
                () -> resource.applyLegacyProxy(null, "Bearer user-token", null, null));
        assertEquals(403, bearerErr.getStatusCode());
        assertEquals("CROSS_PLUGIN_WRITE_TARGET_DISPATCH_FORBIDDEN", bearerErr.getCode());

        ApiException headerErr = assertThrows(ApiException.class,
                () -> resource.applyLegacyProxy(null, null, "11111111-1111-4111-8111-111111111111", null));
        assertEquals(403, headerErr.getStatusCode());
        assertEquals("CROSS_PLUGIN_WRITE_TARGET_DISPATCH_FORBIDDEN", headerErr.getCode());
    }
}
