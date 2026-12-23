package com.vn9melody.openerp.plugins.crm.resource;

import com.vn9melody.openerp.plugin.sdk.api.ApiResponse;
import com.vn9melody.openerp.plugin.sdk.runtime.RequirePermission;
import com.vn9melody.openerp.plugins.crm.api.CrmErrorCode;
import com.vn9melody.openerp.plugins.crm.dto.CrmCommonDtos.CrmContextDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmCommonDtos.OverviewDto;
import com.vn9melody.openerp.plugins.crm.service.CrmContextSupport;
import com.vn9melody.openerp.plugins.crm.service.CrmOverviewService;
import io.smallrye.common.annotation.Blocking;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;

/** Group A — Workspace overview and context (DES-API §5.1). */
@Blocking
@Path("/api/v1/crm")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class CrmWorkspaceResource {

    @Inject CrmOverviewService overviewService;
    @Inject CrmContextSupport ctx;

    @GET
    @Path("/overview")
    @RequirePermission("crm:workspace:read")
    public ApiResponse<OverviewDto> overview() {
        OverviewDto data = overviewService.overview(ctx.tenantId(), ctx.actorId());
        return ApiResponse.success(CrmErrorCode.CRM_WORKSPACE_OVERVIEW_SUCCESS,
            "Workspace overview retrieved.", data);
    }

    @GET
    @Path("/context")
    @RequirePermission("crm:workspace:read")
    public ApiResponse<CrmContextDto> context() {
        CrmContextDto data = overviewService.context(ctx.tenantId(), ctx.actorId());
        return ApiResponse.success(CrmErrorCode.CRM_CONTEXT_GET_SUCCESS,
            "Workspace context retrieved.", data);
    }
}
