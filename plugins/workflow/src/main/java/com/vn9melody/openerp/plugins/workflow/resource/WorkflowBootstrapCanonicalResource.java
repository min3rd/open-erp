package com.vn9melody.openerp.plugins.workflow.resource;

import com.vn9melody.openerp.plugin.sdk.api.ApiResponse;
import com.vn9melody.openerp.plugins.workflow.service.WorkflowOpsService;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.POST;
import io.smallrye.common.annotation.Blocking;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import java.util.Map;

/** Sprint 20 / FEAT-68 (D-01): canonical tenant bootstrap endpoint. */
@Blocking
@Path("/internal/plugins/workflow/tenant/bootstrap")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class WorkflowBootstrapCanonicalResource {

    @Inject
    WorkflowOpsService opsService;

    @POST
    public ApiResponse<Map<String, Object>> bootstrap() {
        return ApiResponse.success("WORKFLOW_BOOTSTRAP_SUCCESS", "Tenant bootstrapped.", opsService.bootstrapTenant());
    }
}
