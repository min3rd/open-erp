package com.vn9melody.openerp.plugins.crm.resource;

import com.vn9melody.openerp.plugin.sdk.api.ApiResponse;
import com.vn9melody.openerp.plugin.sdk.api.ListData;
import com.vn9melody.openerp.plugin.sdk.runtime.RequirePermission;
import com.vn9melody.openerp.plugins.crm.api.CrmErrorCode;
import com.vn9melody.openerp.plugins.crm.dto.CrmCommonDtos.DeletedDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmOpportunityDtos.CreatePipelineRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmOpportunityDtos.CreateStageRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmOpportunityDtos.PipelineDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmOpportunityDtos.PipelineStageDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmOpportunityDtos.UpdatePipelineRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmOpportunityDtos.UpdateStageRequest;
import com.vn9melody.openerp.plugins.crm.service.CrmContextSupport;
import com.vn9melody.openerp.plugins.crm.service.CrmPipelineService;
import io.smallrye.common.annotation.Blocking;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import java.util.UUID;

/** Group D — Pipelines and stages (DES-API §5.4). */
@Blocking
@Path("/api/v1/crm")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class CrmPipelineResource {

    @Inject CrmPipelineService service;
    @Inject CrmContextSupport ctx;

    @GET
    @Path("/pipelines")
    @RequirePermission("crm:pipeline:read")
    public ApiResponse<ListData<PipelineDto>> list() {
        return ApiResponse.successList(CrmErrorCode.CRM_PIPELINE_LIST_SUCCESS,
            "Pipelines retrieved.", service.list(ctx.tenantId()));
    }

    @POST
    @Path("/pipelines")
    @RequirePermission("crm:pipeline:manage")
    public ApiResponse<PipelineDto> create(CreatePipelineRequest request) {
        return ApiResponse.success(CrmErrorCode.CRM_PIPELINE_CREATED, "Pipeline created.",
            service.create(ctx.tenantId(), ctx.actorId(), request));
    }

    @PUT
    @Path("/pipelines/{id}")
    @RequirePermission("crm:pipeline:manage")
    public ApiResponse<PipelineDto> update(@PathParam("id") UUID id,
                                           UpdatePipelineRequest request) {
        return ApiResponse.success(CrmErrorCode.CRM_PIPELINE_UPDATED, "Pipeline updated.",
            service.update(ctx.tenantId(), ctx.actorId(), id, request));
    }

    @POST
    @Path("/pipelines/{id}/stages")
    @RequirePermission("crm:pipeline:manage")
    public ApiResponse<PipelineStageDto> createStage(@PathParam("id") UUID id,
                                                     CreateStageRequest request) {
        return ApiResponse.success(CrmErrorCode.CRM_STAGE_CREATED, "Stage created.",
            service.createStage(ctx.tenantId(), ctx.actorId(), id, request));
    }

    @PUT
    @Path("/pipelines/{pipelineId}/stages/{stageId}")
    @RequirePermission("crm:pipeline:manage")
    public ApiResponse<PipelineStageDto> updateStage(@PathParam("pipelineId") UUID pipelineId,
                                                     @PathParam("stageId") UUID stageId,
                                                     UpdateStageRequest request) {
        return ApiResponse.success(CrmErrorCode.CRM_STAGE_UPDATED, "Stage updated.",
            service.updateStage(ctx.tenantId(), ctx.actorId(), pipelineId, stageId, request));
    }

    @DELETE
    @Path("/pipelines/{pipelineId}/stages/{stageId}")
    @RequirePermission("crm:pipeline:manage")
    public ApiResponse<DeletedDto> deleteStage(@PathParam("pipelineId") UUID pipelineId,
                                               @PathParam("stageId") UUID stageId) {
        return ApiResponse.success(CrmErrorCode.CRM_STAGE_DELETED, "Stage deleted.",
            service.deleteStage(ctx.tenantId(), ctx.actorId(), pipelineId, stageId));
    }
}
