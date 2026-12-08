package com.vn9melody.openerp.plugins.organization.resource;

import com.vn9melody.openerp.plugin.sdk.api.ApiResponse;
import com.vn9melody.openerp.plugins.organization.api.OrganizationErrorCode;
import com.vn9melody.openerp.plugins.organization.dto.OrganizationDtos.BootstrapResult;
import com.vn9melody.openerp.plugins.organization.service.OrganizationService;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.POST;
import io.smallrye.common.annotation.Blocking;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;

/** Sprint 20 / FEAT-68 (D-01): canonical tenant bootstrap endpoint. */
@Blocking
@Path("/internal/plugins/org-structure/tenant/bootstrap")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class OrganizationBootstrapCanonicalResource {

    @Inject
    OrganizationService service;

    @POST
    public ApiResponse<BootstrapResult> bootstrap() {
        return ApiResponse.success(OrganizationErrorCode.BOOTSTRAP_SUCCESS,
                "Organization defaults provisioned.", service.bootstrap());
    }
}
