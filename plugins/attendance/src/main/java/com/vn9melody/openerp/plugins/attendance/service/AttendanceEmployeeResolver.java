package com.vn9melody.openerp.plugins.attendance.service;

import com.vn9melody.openerp.plugins.attendance.data.PluginDataClient;
import com.vn9melody.openerp.plugins.attendance.data.PluginQueryResult;
import com.vn9melody.openerp.plugin.sdk.runtime.TenantContext;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.util.Map;
import java.util.UUID;

/**
 * Maps the authenticated user to the attendance employee projection. Requests,
 * leave balances and records are keyed by employee_id, not user_id.
 */
@ApplicationScoped
public class AttendanceEmployeeResolver {

    @Inject
    PluginDataClient client;

    @Inject
    TenantContext tenantContext;

    public UUID resolve(UUID userId) {
        if (userId == null) {
            return null;
        }
        try {
            Map<String, Object> params = Map.of("user_id", userId.toString());
            PluginQueryResult result = client.query("attendance.employee_ref.get_by_user_id",
                    AttendanceTypedQueries.build("attendance.employee_ref.get_by_user_id", params, tenantContext),
                    params);
            if (!result.rows().isEmpty()) {
                Object employeeId = result.rows().get(0).get("employee_id");
                if (employeeId != null) {
                    return UUID.fromString(employeeId.toString());
                }
            }
        } catch (RuntimeException ignored) {
            // Projection not synced yet: fall back to the user id.
        }
        return userId;
    }
}
