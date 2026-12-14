package com.vn9melody.openerp.plugins.employee.resource;

import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import com.vn9melody.openerp.plugin.sdk.api.ApiFieldError;
import com.vn9melody.openerp.plugin.sdk.api.ApiResponse;
import com.vn9melody.openerp.plugins.employee.api.CrossPluginWriteCodes;
import com.vn9melody.openerp.plugins.employee.dto.CrossPluginEntityWriteDtos;
import com.vn9melody.openerp.plugins.employee.service.CrossPluginEntityWriteService;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.HeaderParam;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import io.smallrye.common.annotation.Blocking;
import java.util.List;
import java.util.Map;

/**
 * TASK-623 / DES-API-S21-001 1.2 section 3.3: internal target applier called by
 * the Core dispatcher with a Core-minted {@code PLUGIN_SERVICE} JWT. This is a
 * control-plane command, not a plugin-to-plugin REST endpoint. The employee
 * plugin validates and writes its own schema.
 */
@Blocking
@Path("/api/v1/employee/internal-entity-write")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class EmployeeInternalEntityWriteResource {

    @Inject
    CrossPluginEntityWriteService service;

    @POST
    public ApiResponse<CrossPluginEntityWriteDtos.Result> apply(
            @HeaderParam("X-Plugin-Fanout-Token") String fanoutToken,
            @HeaderParam("Authorization") String authorization,
            @HeaderParam("X-User-Id") String userId,
            CrossPluginEntityWriteDtos.Request request) {
        if (fanoutToken != null && !fanoutToken.isBlank()) {
            throw new ApiException(403, CrossPluginWriteCodes.FANOUT_FORBIDDEN,
                    "Fanout tokens are not accepted on the target applier", Map.of(),
                    List.of(new ApiFieldError("X-Plugin-Fanout-Token",
                            CrossPluginWriteCodes.FANOUT_FORBIDDEN, Map.of())));
        }
        // M-10: the dispatch applier is a Core command channel. A user context
        // (user Bearer or X-User-Id) must be empty; only Core's dispatch token
        // is accepted.
        if ((authorization != null && !authorization.isBlank())
                || (userId != null && !userId.isBlank())) {
            throw new ApiException(403, CrossPluginWriteCodes.TARGET_DISPATCH_FORBIDDEN,
                    "User credentials are not accepted on the target applier", Map.of(),
                    List.of(new ApiFieldError("X-Plugin-Service-Token",
                            CrossPluginWriteCodes.TARGET_DISPATCH_FORBIDDEN, Map.of())));
        }
        CrossPluginEntityWriteService.Outcome outcome = service.apply(request);
        return ApiResponse.success(CrossPluginWriteCodes.TARGET_APPLIED,
                "Cross-plugin write applied.",
                new CrossPluginEntityWriteDtos.Result(outcome.aggregateId()));
    }
}
