package com.vn9melody.openerp.plugins.crm.resource;

import com.vn9melody.openerp.plugin.sdk.api.ApiResponse;
import com.vn9melody.openerp.plugin.sdk.api.PagedData;
import com.vn9melody.openerp.plugin.sdk.runtime.RequirePermission;
import com.vn9melody.openerp.plugins.crm.api.CrmErrorCode;
import com.vn9melody.openerp.plugins.crm.api.CrmSupport;
import com.vn9melody.openerp.plugins.crm.dto.CrmActivityDtos.ActivityDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmCommonDtos.DeletedDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmOpportunityDtos.CloseOpportunityRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmOpportunityDtos.CreateOpportunityRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmOpportunityDtos.MoveStageRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmOpportunityDtos.OpportunityBoardDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmOpportunityDtos.OpportunityDetailDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmOpportunityDtos.OpportunityListItemDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmOpportunityDtos.UpdateOpportunityRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmQuotationDtos.QuotationListItemDto;
import com.vn9melody.openerp.plugins.crm.service.CrmContextSupport;
import com.vn9melody.openerp.plugins.crm.service.CrmOpportunityService;
import com.vn9melody.openerp.plugins.crm.service.CrmOpportunityService.OpportunityFilter;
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
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import java.time.LocalDate;
import java.util.UUID;

/** Group D — Opportunities, Kanban board, stage moves and close (DES-API §5.4). */
@Blocking
@Path("/api/v1/crm")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class CrmOpportunityResource {

    @Inject CrmOpportunityService service;
    @Inject CrmContextSupport ctx;

    @GET
    @Path("/opportunities")
    @RequirePermission("crm:opportunity:read")
    public ApiResponse<PagedData<OpportunityListItemDto>> list(
            @QueryParam("pipeline_id") String pipelineId,
            @QueryParam("stage_id") String stageId,
            @QueryParam("status") String status,
            @QueryParam("owner_employee_id") String ownerEmployeeId,
            @QueryParam("branch_id") String branchId,
            @QueryParam("expected_close_date_from") String closeFrom,
            @QueryParam("expected_close_date_to") String closeTo,
            @QueryParam("account_id") String accountId,
            @QueryParam("q") String q,
            @QueryParam("page") int page,
            @QueryParam("size") Integer size,
            @QueryParam("sort") String sort,
            @QueryParam("direction") String direction) {
        OpportunityFilter filter = new OpportunityFilter(
            CrmSupport.parseUuid(pipelineId, "pipeline_id"),
            CrmSupport.parseUuid(stageId, "stage_id"), status,
            CrmSupport.parseUuid(ownerEmployeeId, "owner_employee_id"),
            CrmSupport.parseUuid(branchId, "branch_id"),
            CrmSupport.parseDate(closeFrom, "expected_close_date_from"),
            CrmSupport.parseDate(closeTo, "expected_close_date_to"),
            CrmSupport.parseUuid(accountId, "account_id"), q, page, size, sort, direction);
        var result = service.list(ctx.tenantId(), filter);
        return ApiResponse.successPaged(CrmErrorCode.CRM_OPPORTUNITY_LIST_SUCCESS,
            "Opportunities retrieved.", result.items(), result.page(), result.size(),
            result.totalItems());
    }

    @GET
    @Path("/opportunities/board")
    @RequirePermission("crm:opportunity:read")
    public ApiResponse<OpportunityBoardDto> board(
            @QueryParam("pipeline_id") String pipelineId,
            @QueryParam("owner_employee_id") String ownerEmployeeId,
            @QueryParam("branch_id") String branchId,
            @QueryParam("q") String q,
            @QueryParam("page") int page,
            @QueryParam("size") Integer size) {
        OpportunityBoardDto board = service.board(ctx.tenantId(),
            CrmSupport.parseUuid(pipelineId, "pipeline_id"),
            CrmSupport.parseUuid(ownerEmployeeId, "owner_employee_id"),
            CrmSupport.parseUuid(branchId, "branch_id"), q, page, size);
        return ApiResponse.success(CrmErrorCode.CRM_OPPORTUNITY_BOARD_SUCCESS,
            "Opportunity board retrieved.", board);
    }

    @POST
    @Path("/opportunities")
    @RequirePermission("crm:opportunity:manage")
    public ApiResponse<OpportunityDetailDto> create(CreateOpportunityRequest request) {
        return ApiResponse.success(CrmErrorCode.CRM_OPPORTUNITY_CREATED, "Opportunity created.",
            service.create(ctx.tenantId(), ctx.actorId(), request));
    }

    @GET
    @Path("/opportunities/{id}")
    @RequirePermission("crm:opportunity:read")
    public ApiResponse<OpportunityDetailDto> get(@PathParam("id") UUID id) {
        return ApiResponse.success(CrmErrorCode.CRM_OPPORTUNITY_GET_SUCCESS,
            "Opportunity retrieved.", service.get(ctx.tenantId(), ctx.actorId(), id));
    }

    @PUT
    @Path("/opportunities/{id}")
    @RequirePermission("crm:opportunity:manage")
    public ApiResponse<OpportunityDetailDto> update(@PathParam("id") UUID id,
                                                    UpdateOpportunityRequest request) {
        return ApiResponse.success(CrmErrorCode.CRM_OPPORTUNITY_UPDATED, "Opportunity updated.",
            service.update(ctx.tenantId(), ctx.actorId(), id, request));
    }

    @DELETE
    @Path("/opportunities/{id}")
    @RequirePermission("crm:opportunity:manage")
    public ApiResponse<DeletedDto> archive(@PathParam("id") UUID id) {
        return ApiResponse.success(CrmErrorCode.CRM_OPPORTUNITY_ARCHIVED, "Opportunity archived.",
            service.archive(ctx.tenantId(), ctx.actorId(), id));
    }

    @POST
    @Path("/opportunities/{id}/stage")
    @RequirePermission("crm:opportunity:stage-move")
    public ApiResponse<OpportunityDetailDto> moveStage(@PathParam("id") UUID id,
                                                       MoveStageRequest request) {
        return ApiResponse.success(CrmErrorCode.CRM_OPPORTUNITY_STAGE_MOVED, "Stage moved.",
            service.moveStage(ctx.tenantId(), ctx.actorId(), id, request));
    }

    @POST
    @Path("/opportunities/{id}/close")
    @RequirePermission("crm:opportunity:manage")
    public ApiResponse<OpportunityDetailDto> close(@PathParam("id") UUID id,
                                                   CloseOpportunityRequest request) {
        return ApiResponse.success(CrmErrorCode.CRM_OPPORTUNITY_CLOSED, "Opportunity closed.",
            service.close(ctx.tenantId(), ctx.actorId(), id, request));
    }

    @GET
    @Path("/opportunities/{id}/quotations")
    @RequirePermission("crm:quotation:read")
    public ApiResponse<PagedData<QuotationListItemDto>> quotations(
            @PathParam("id") UUID id,
            @QueryParam("status") String status,
            @QueryParam("q") String q,
            @QueryParam("page") int page,
            @QueryParam("size") Integer size,
            @QueryParam("sort") String sort,
            @QueryParam("direction") String direction) {
        var result = service.quotations(ctx.tenantId(), id, status, q, page, size, sort,
            direction);
        return ApiResponse.successPaged(CrmErrorCode.CRM_OPPORTUNITY_QUOTATION_LIST_SUCCESS,
            "Opportunity quotations retrieved.", result.items(), result.page(), result.size(),
            result.totalItems());
    }

    @GET
    @Path("/opportunities/{id}/activities")
    @RequirePermission("crm:activity:read")
    public ApiResponse<PagedData<ActivityDto>> activities(
            @PathParam("id") UUID id,
            @QueryParam("activity_type") String activityType,
            @QueryParam("happened_from") String happenedFrom,
            @QueryParam("happened_to") String happenedTo,
            @QueryParam("q") String q,
            @QueryParam("page") int page,
            @QueryParam("size") Integer size,
            @QueryParam("sort") String sort,
            @QueryParam("direction") String direction) {
        var result = service.activities(ctx.tenantId(), id, page, size, sort, direction,
            activityType, CrmSupport.parseDate(happenedFrom, "happened_from"),
            CrmSupport.parseDate(happenedTo, "happened_to"), q);
        return ApiResponse.successPaged(CrmErrorCode.CRM_OPPORTUNITY_ACTIVITY_LIST_SUCCESS,
            "Opportunity activities retrieved.", result.items(), result.page(), result.size(),
            result.totalItems());
    }
}
