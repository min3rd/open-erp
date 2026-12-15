package com.vn9melody.openerp.plugins.workflow.resource;

import com.vn9melody.openerp.plugin.sdk.api.ApiResponse;
import com.vn9melody.openerp.plugins.workflow.service.WorkflowOpsService;
import io.quarkus.arc.properties.IfBuildProperty;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.POST;
import io.smallrye.common.annotation.Blocking;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import java.util.Map;

/**
 * Root-level tenant bootstrap (PluginTenantBootstrapService contract:
 * POST {container}/internal/tenant/bootstrap with a service identity).
 * Seeds the employee-profile-change definition used by the employee plugin
 * (ADR-S08-004).
 */
@Blocking
@Path("/internal/tenant/bootstrap")
@IfBuildProperty(name = "openerp.plugin.runtime.mode", stringValue = "container", enableIfMissing = true)
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class WorkflowBootstrapResource {

    @Inject
    WorkflowOpsService opsService;

    @POST
    public ApiResponse<Map<String, Object>> bootstrap() {
        return ApiResponse.success("WORKFLOW_BOOTSTRAP_SUCCESS", "Tenant bootstrapped.", opsService.bootstrapTenant());
    }
}
