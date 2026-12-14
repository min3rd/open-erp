package com.vn9melody.openerp.plugins.employee.resource;

import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import com.vn9melody.openerp.plugin.sdk.api.ApiFieldError;
import com.vn9melody.openerp.plugin.sdk.api.ApiResponse;
import com.vn9melody.openerp.plugins.employee.api.CrossPluginWriteCodes;
import com.vn9melody.openerp.plugins.employee.dto.CrossPluginEntityWriteDtos;
import com.vn9melody.openerp.plugins.employee.service.CrossPluginEntityWriteService;
import io.smallrye.common.annotation.Blocking;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.HeaderParam;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import java.util.List;
import java.util.Map;

/**
 * TASK-623 / S-30 (CONF-S21-001 1.3 A3 / DES-API-S21-001 1.4 §3.3): legacy
 * target endpoint for temporary {@code PROXY} rollback ({@code T21-08}).
 *
 * <p>PM decision {@code D-20} (Sprint 21, Wave 5 hotfix): the endpoint is
 * plugin-scoped ({@code /api/v1/employee/internal/entity-write}) so the 9-plugin
 * on-premise in-process bundle does not register the same JAX-RS path twice.
 * Core {@code InternalEntityWriteProxyResource} forwards to
 * {@code /api/v1/{pluginId}/internal/entity-write}.</p>
 *
 * <p>Only active while {@code openerp.plugin.data.entity-write-proxy-retired=false}.
 * Returns HTTP {@code 410 ENTITY_WRITE_PROXY_RETIRED} once retired, rejects
 * fanout tokens and user credentials before any write, validates M-11
 * producer/entity/field allowlists, and shares {@code plg_employee_cross_plugin_inbox}
 * {@code (tenant_id, idempotency_key)} with {@code /api/v1/employee/internal-entity-write}
 * so switching {@code PROXY <-> OUTBOX} is idempotent.</p>
 */
@Blocking
@Path("/api/v1/employee/internal/entity-write")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class EmployeeLegacyEntityWriteResource {

    @Inject
    CrossPluginEntityWriteService service;

    @POST
    public ApiResponse<CrossPluginEntityWriteDtos.Result> applyLegacyProxy(
            @HeaderParam("X-Plugin-Fanout-Token") String fanoutToken,
            @HeaderParam("Authorization") String authorization,
            @HeaderParam("X-User-Id") String userId,
            CrossPluginEntityWriteDtos.LegacyProxyRequest request) {
        if (fanoutToken != null && !fanoutToken.isBlank()) {
            throw new ApiException(403, CrossPluginWriteCodes.FANOUT_FORBIDDEN,
                    "Fanout tokens are not accepted on the legacy entity-write endpoint", Map.of(),
                    List.of(new ApiFieldError("X-Plugin-Fanout-Token",
                            CrossPluginWriteCodes.FANOUT_FORBIDDEN, Map.of())));
        }
        if ((authorization != null && !authorization.isBlank())
                || (userId != null && !userId.isBlank())) {
            throw new ApiException(403, CrossPluginWriteCodes.TARGET_DISPATCH_FORBIDDEN,
                    "User credentials are not accepted on the legacy entity-write endpoint", Map.of(),
                    List.of(new ApiFieldError("X-Plugin-Service-Token",
                            CrossPluginWriteCodes.TARGET_DISPATCH_FORBIDDEN, Map.of())));
        }
        CrossPluginEntityWriteService.Outcome outcome = service.applyLegacyProxy(request);
        return ApiResponse.success(CrossPluginWriteCodes.TARGET_APPLIED,
                "Cross-plugin write applied.",
                new CrossPluginEntityWriteDtos.Result(outcome.aggregateId()));
    }
}
