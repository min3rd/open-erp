package com.vn9melody.openerp.plugins.crm.resource;

import com.vn9melody.openerp.plugin.sdk.api.ApiResponse;
import com.vn9melody.openerp.plugin.sdk.api.PagedData;
import com.vn9melody.openerp.plugin.sdk.runtime.RequirePermission;
import com.vn9melody.openerp.plugins.crm.api.CrmErrorCode;
import com.vn9melody.openerp.plugins.crm.api.CrmSupport;
import com.vn9melody.openerp.plugins.crm.dto.CrmActivityDtos.ActivityDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmActivityDtos.CreateActivityRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmCommonDtos.DeletedDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmCommonDtos.DuplicateCheckResultDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmLeadDtos.AssignLeadRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmLeadDtos.ConvertLeadRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmLeadDtos.CreateLeadRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmLeadDtos.DisqualifyLeadRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmLeadDtos.DuplicateCheckRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmLeadDtos.ImportLeadsRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmLeadDtos.LeadConversionResultDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmLeadDtos.LeadDetailDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmLeadDtos.LeadImportResultDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmLeadDtos.LeadListItemDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmLeadDtos.UpdateLeadRequest;
import com.vn9melody.openerp.plugins.crm.service.CrmContextSupport;
import com.vn9melody.openerp.plugins.crm.service.CrmLeadService;
import com.vn9melody.openerp.plugins.crm.service.CrmLeadService.LeadFilter;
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

/** Group B — Leads (DES-API §5.2). */
@Blocking
@Path("/api/v1/crm")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class CrmLeadResource {

    @Inject CrmLeadService service;
    @Inject CrmContextSupport ctx;

    @GET
    @Path("/leads")
    @RequirePermission("crm:lead:read")
    public ApiResponse<PagedData<LeadListItemDto>> list(
            @QueryParam("status") String status,
            @QueryParam("owner_employee_id") String ownerEmployeeId,
            @QueryParam("branch_id") String branchId,
            @QueryParam("source_code") String sourceCode,
            @QueryParam("sla_state") String slaState,
            @QueryParam("referrer_type") String referrerType,
            @QueryParam("referrer_employee_id") String referrerEmployeeId,
            @QueryParam("referrer_account_id") String referrerAccountId,
            @QueryParam("created_from") String createdFrom,
            @QueryParam("created_to") String createdTo,
            @QueryParam("q") String q,
            @QueryParam("page") int page,
            @QueryParam("size") Integer size,
            @QueryParam("sort") String sort,
            @QueryParam("direction") String direction) {
        LocalDate from = CrmSupport.parseDate(createdFrom, "created_from");
        LocalDate to = CrmSupport.parseDate(createdTo, "created_to");
        LeadFilter filter = new LeadFilter(status,
            CrmSupport.parseUuid(ownerEmployeeId, "owner_employee_id"),
            CrmSupport.parseUuid(branchId, "branch_id"), sourceCode, slaState, referrerType,
            CrmSupport.parseUuid(referrerEmployeeId, "referrer_employee_id"),
            CrmSupport.parseUuid(referrerAccountId, "referrer_account_id"), from, to, q, page,
            size, sort, direction);
        var result = service.list(ctx.tenantId(), filter);
        return ApiResponse.successPaged(CrmErrorCode.CRM_LEAD_LIST_SUCCESS, "Leads retrieved.",
            result.items(), result.page(), result.size(), result.totalItems());
    }

    @POST
    @Path("/leads")
    @RequirePermission("crm:lead:manage")
    public ApiResponse<LeadDetailDto> create(CreateLeadRequest request) {
        return ApiResponse.success(CrmErrorCode.CRM_LEAD_CREATED, "Lead created.",
            service.create(ctx.tenantId(), ctx.actorId(), request));
    }

    @GET
    @Path("/leads/{id}")
    @RequirePermission("crm:lead:read")
    public ApiResponse<LeadDetailDto> get(@PathParam("id") UUID id) {
        return ApiResponse.success(CrmErrorCode.CRM_LEAD_GET_SUCCESS, "Lead retrieved.",
            service.get(ctx.tenantId(), ctx.actorId(), id));
    }

    @PUT
    @Path("/leads/{id}")
    @RequirePermission("crm:lead:manage")
    public ApiResponse<LeadDetailDto> update(@PathParam("id") UUID id, UpdateLeadRequest request) {
        return ApiResponse.success(CrmErrorCode.CRM_LEAD_UPDATED, "Lead updated.",
            service.update(ctx.tenantId(), ctx.actorId(), id, request));
    }

    @DELETE
    @Path("/leads/{id}")
    @RequirePermission("crm:lead:manage")
    public ApiResponse<DeletedDto> archive(@PathParam("id") UUID id) {
        return ApiResponse.success(CrmErrorCode.CRM_LEAD_ARCHIVED, "Lead archived.",
            service.archive(ctx.tenantId(), ctx.actorId(), id));
    }

    @POST
    @Path("/leads/duplicate-check")
    @RequirePermission("crm:lead:read")
    public ApiResponse<DuplicateCheckResultDto> duplicateCheck(DuplicateCheckRequest request) {
        return ApiResponse.success(CrmErrorCode.CRM_LEAD_DUPLICATE_CHECK_SUCCESS,
            "Duplicate check completed.",
            service.duplicateCheck(ctx.tenantId(), request));
    }

    @POST
    @Path("/leads/import")
    @RequirePermission("crm:lead:import")
    public ApiResponse<LeadImportResultDto> importLeads(ImportLeadsRequest request) {
        return ApiResponse.success(CrmErrorCode.CRM_LEAD_IMPORT_SUCCESS, "Leads imported.",
            service.importLeads(ctx.tenantId(), ctx.actorId(), request));
    }

    @POST
    @Path("/leads/{id}/assign")
    @RequirePermission("crm:lead:assign")
    public ApiResponse<LeadDetailDto> assign(@PathParam("id") UUID id, AssignLeadRequest request) {
        return ApiResponse.success(CrmErrorCode.CRM_LEAD_ASSIGNED, "Lead assigned.",
            service.assign(ctx.tenantId(), ctx.actorId(), id, request));
    }

    @POST
    @Path("/leads/{id}/convert")
    @RequirePermission("crm:lead:convert")
    public ApiResponse<LeadConversionResultDto> convert(@PathParam("id") UUID id,
                                                        ConvertLeadRequest request) {
        return ApiResponse.success(CrmErrorCode.CRM_LEAD_CONVERTED, "Lead converted.",
            service.convert(ctx.tenantId(), ctx.actorId(), id, request));
    }

    @POST
    @Path("/leads/{id}/disqualify")
    @RequirePermission("crm:lead:manage")
    public ApiResponse<LeadDetailDto> disqualify(@PathParam("id") UUID id,
                                                 DisqualifyLeadRequest request) {
        return ApiResponse.success(CrmErrorCode.CRM_LEAD_DISQUALIFIED, "Lead disqualified.",
            service.disqualify(ctx.tenantId(), ctx.actorId(), id, request));
    }

    @GET
    @Path("/leads/{id}/activities")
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
        LocalDate from = CrmSupport.parseDate(happenedFrom, "happened_from");
        LocalDate to = CrmSupport.parseDate(happenedTo, "happened_to");
        var result = service.activities(ctx.tenantId(), ctx.actorId(), id, page, size, sort,
            direction, activityType, from, to, q);
        return ApiResponse.successPaged(CrmErrorCode.CRM_LEAD_ACTIVITY_LIST_SUCCESS,
            "Lead activities retrieved.", result.items(), result.page(), result.size(),
            result.totalItems());
    }

    @POST
    @Path("/leads/{id}/activities")
    @RequirePermission("crm:activity:manage")
    public ApiResponse<ActivityDto> createActivity(@PathParam("id") UUID id,
                                                   CreateActivityRequest request) {
        return ApiResponse.success(CrmErrorCode.CRM_LEAD_ACTIVITY_CREATED, "Activity created.",
            service.createActivity(ctx.tenantId(), ctx.actorId(), id, request));
    }
}
