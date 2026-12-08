package com.vn9melody.openerp.modules.deployment.resource;

import com.vn9melody.openerp.core.api.ApiResponse;
import com.vn9melody.openerp.core.api.ErrorCode;
import com.vn9melody.openerp.modules.deployment.service.DeploymentStateService;
import io.smallrye.common.annotation.Blocking;
import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.CacheControl;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

/** Sprint 20 / DES-API-S20-001 §3.4: public frontend bootstrap context. */
@Blocking
@Path("/api/v1/deployment")
@Produces(MediaType.APPLICATION_JSON)
public class DeploymentContextResource {

    @Inject
    DeploymentStateService deploymentStateService;

    @GET
    @Path("/context")
    public Response context() {
        CacheControl cache = new CacheControl();
        cache.setNoStore(true);
        return Response.ok(ApiResponse.success(ErrorCode.DEPLOYMENT_CONTEXT_SUCCESS,
                "Deployment context retrieved.", deploymentStateService.context()))
            .cacheControl(cache)
            .build();
    }
}
