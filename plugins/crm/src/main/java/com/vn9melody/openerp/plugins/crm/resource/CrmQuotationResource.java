package com.vn9melody.openerp.plugins.crm.resource;

import com.vn9melody.openerp.plugin.sdk.api.ApiResponse;
import com.vn9melody.openerp.plugin.sdk.api.ListData;
import com.vn9melody.openerp.plugin.sdk.api.PagedData;
import com.vn9melody.openerp.plugin.sdk.runtime.RequirePermission;
import com.vn9melody.openerp.plugins.crm.api.CrmErrorCode;
import com.vn9melody.openerp.plugins.crm.api.CrmSupport;
import com.vn9melody.openerp.plugins.crm.dto.CrmCommonDtos.DeletedDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmQuotationDtos.AcceptQuotationRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmQuotationDtos.ApprovalActionRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmQuotationDtos.CreateQuotationRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmQuotationDtos.CreateRevisionRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmQuotationDtos.ConvertQuotationRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmQuotationDtos.QuotationDetailDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmQuotationDtos.QuotationListItemDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmQuotationDtos.QuotationVersionDetailDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmQuotationDtos.QuotationVersionSummaryDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmQuotationDtos.ReplaceQuotationLinesRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmQuotationDtos.SubmitQuotationRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmQuotationDtos.UpdateQuotationRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmSalesOrderDtos.SalesOrderDetailDto;
import com.vn9melody.openerp.plugins.crm.service.CrmContextSupport;
import com.vn9melody.openerp.plugins.crm.service.CrmQuotationService;
import com.vn9melody.openerp.plugins.crm.service.CrmQuotationService.QuotationFilter;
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
import java.util.UUID;

/** Group F — Quotations, versioning and discount approval (DES-API §5.6). */
@Blocking
@Path("/api/v1/crm")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class CrmQuotationResource {

    @Inject CrmQuotationService service;
    @Inject CrmContextSupport ctx;

    @GET
    @Path("/quotations")
    @RequirePermission("crm:quotation:read")
    public ApiResponse<PagedData<QuotationListItemDto>> list(
            @QueryParam("status") String status,
            @QueryParam("account_id") String accountId,
            @QueryParam("opportunity_id") String opportunityId,
            @QueryParam("owner_employee_id") String ownerEmployeeId,
            @QueryParam("branch_id") String branchId,
            @QueryParam("valid_until_from") String validUntilFrom,
            @QueryParam("valid_until_to") String validUntilTo,
            @QueryParam("created_from") String createdFrom,
            @QueryParam("created_to") String createdTo,
            @QueryParam("q") String q,
            @QueryParam("page") int page,
            @QueryParam("size") Integer size,
            @QueryParam("sort") String sort,
            @QueryParam("direction") String direction) {
        QuotationFilter filter = new QuotationFilter(status,
            CrmSupport.parseUuid(accountId, "account_id"),
            CrmSupport.parseUuid(opportunityId, "opportunity_id"),
            CrmSupport.parseUuid(ownerEmployeeId, "owner_employee_id"),
            CrmSupport.parseUuid(branchId, "branch_id"),
            CrmSupport.parseDate(validUntilFrom, "valid_until_from"),
            CrmSupport.parseDate(validUntilTo, "valid_until_to"),
            CrmSupport.parseDate(createdFrom, "created_from"),
            CrmSupport.parseDate(createdTo, "created_to"), q, page, size, sort, direction);
        var result = service.list(ctx.tenantId(), filter);
        return ApiResponse.successPaged(CrmErrorCode.CRM_QUOTATION_LIST_SUCCESS,
            "Quotations retrieved.", result.items(), result.page(), result.size(),
            result.totalItems());
    }

    @POST
    @Path("/quotations")
    @RequirePermission("crm:quotation:manage")
    public ApiResponse<QuotationDetailDto> create(CreateQuotationRequest request) {
        return ApiResponse.success(CrmErrorCode.CRM_QUOTATION_CREATED, "Quotation created.",
            service.create(ctx.tenantId(), ctx.actorId(), request));
    }

    @GET
    @Path("/quotations/{id}")
    @RequirePermission("crm:quotation:read")
    public ApiResponse<QuotationDetailDto> get(@PathParam("id") UUID id) {
        return ApiResponse.success(CrmErrorCode.CRM_QUOTATION_GET_SUCCESS, "Quotation retrieved.",
            service.get(ctx.tenantId(), ctx.actorId(), id));
    }

    @PUT
    @Path("/quotations/{id}")
    @RequirePermission("crm:quotation:manage")
    public ApiResponse<QuotationDetailDto> update(@PathParam("id") UUID id,
                                                  UpdateQuotationRequest request) {
        return ApiResponse.success(CrmErrorCode.CRM_QUOTATION_UPDATED, "Quotation updated.",
            service.update(ctx.tenantId(), ctx.actorId(), id, request));
    }

    @DELETE
    @Path("/quotations/{id}")
    @RequirePermission("crm:quotation:manage")
    public ApiResponse<DeletedDto> archive(@PathParam("id") UUID id) {
        return ApiResponse.success(CrmErrorCode.CRM_QUOTATION_ARCHIVED, "Quotation archived.",
            service.archive(ctx.tenantId(), ctx.actorId(), id));
    }

    @POST
    @Path("/quotations/{id}/revisions")
    @RequirePermission("crm:quotation:revise")
    public ApiResponse<QuotationVersionDetailDto> createRevision(@PathParam("id") UUID id,
                                                                 CreateRevisionRequest request) {
        return ApiResponse.success(CrmErrorCode.CRM_QUOTATION_REVISED, "Quotation revised.",
            service.createRevision(ctx.tenantId(), ctx.actorId(), id, request));
    }

    @GET
    @Path("/quotations/{id}/versions")
    @RequirePermission("crm:quotation:read")
    public ApiResponse<ListData<QuotationVersionSummaryDto>> versions(@PathParam("id") UUID id) {
        return ApiResponse.successList(CrmErrorCode.CRM_QUOTATION_VERSION_LIST_SUCCESS,
            "Quotation versions retrieved.", service.versions(ctx.tenantId(), ctx.actorId(), id));
    }

    @GET
    @Path("/quotations/{id}/versions/{versionId}")
    @RequirePermission("crm:quotation:read")
    public ApiResponse<QuotationVersionDetailDto> version(@PathParam("id") UUID id,
                                                          @PathParam("versionId") UUID versionId) {
        return ApiResponse.success(CrmErrorCode.CRM_QUOTATION_VERSION_GET_SUCCESS,
            "Quotation version retrieved.",
            service.version(ctx.tenantId(), ctx.actorId(), id, versionId));
    }

    @PUT
    @Path("/quotations/{id}/versions/{versionId}/lines")
    @RequirePermission("crm:quotation:manage")
    public ApiResponse<QuotationVersionDetailDto> replaceLines(
            @PathParam("id") UUID id,
            @PathParam("versionId") UUID versionId,
            ReplaceQuotationLinesRequest request) {
        return ApiResponse.success(CrmErrorCode.CRM_QUOTATION_LINES_REPLACED,
            "Quotation lines replaced.",
            service.replaceLines(ctx.tenantId(), ctx.actorId(), id, versionId, request));
    }

    @POST
    @Path("/quotations/{id}/submit")
    @RequirePermission("crm:quotation:manage")
    public ApiResponse<QuotationDetailDto> submit(@PathParam("id") UUID id,
                                                  SubmitQuotationRequest request) {
        return ApiResponse.success(CrmErrorCode.CRM_QUOTATION_SUBMITTED, "Quotation submitted.",
            service.submit(ctx.tenantId(), ctx.actorId(), id, request));
    }

    @POST
    @Path("/quotations/{id}/approval-action")
    @RequirePermission("crm:quotation:approve")
    public ApiResponse<QuotationDetailDto> approvalAction(@PathParam("id") UUID id,
                                                          ApprovalActionRequest request) {
        return ApiResponse.success(CrmErrorCode.CRM_QUOTATION_APPROVAL_ACTION_SUCCESS,
            "Quotation approval action processed.",
            service.approvalAction(ctx.tenantId(), ctx.actorId(), id, request));
    }

    @POST
    @Path("/quotations/{id}/accept")
    @RequirePermission("crm:quotation:manage")
    public ApiResponse<QuotationDetailDto> accept(@PathParam("id") UUID id,
                                                  AcceptQuotationRequest request) {
        return ApiResponse.success(CrmErrorCode.CRM_QUOTATION_ACCEPTED, "Quotation accepted.",
            service.accept(ctx.tenantId(), ctx.actorId(), id, request));
    }

    @POST
    @Path("/quotations/{id}/convert-to-order")
    @RequirePermission("crm:sales-order:manage")
    public ApiResponse<SalesOrderDetailDto> convertToOrder(@PathParam("id") UUID id,
                                                           ConvertQuotationRequest request) {
        return ApiResponse.success(CrmErrorCode.CRM_QUOTATION_CONVERTED,
            "Quotation converted to sales order.",
            service.convertToOrder(ctx.tenantId(), ctx.actorId(), id, request));
    }
}
