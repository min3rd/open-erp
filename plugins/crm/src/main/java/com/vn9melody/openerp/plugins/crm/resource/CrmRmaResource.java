package com.vn9melody.openerp.plugins.crm.resource;

import com.vn9melody.openerp.plugin.sdk.api.ApiResponse;
import com.vn9melody.openerp.plugin.sdk.api.ListData;
import com.vn9melody.openerp.plugin.sdk.api.PagedData;
import com.vn9melody.openerp.plugin.sdk.runtime.RequirePermission;
import com.vn9melody.openerp.plugins.crm.api.CrmErrorCode;
import com.vn9melody.openerp.plugins.crm.api.CrmSupport;
import com.vn9melody.openerp.plugins.crm.dto.CrmQuotationDtos.ApprovalActionRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmRmaDtos.CancelSalesReturnRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmRmaDtos.CreateSalesReturnRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmRmaDtos.ReturnSettlementDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmRmaDtos.SalesReturnDetailDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmRmaDtos.SalesReturnLineDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmRmaDtos.SalesReturnListItemDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmRmaDtos.SettleSalesReturnRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmRmaDtos.SubmitSalesReturnRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmRmaDtos.UpdateSalesReturnRequest;
import com.vn9melody.openerp.plugins.crm.service.CrmContextSupport;
import com.vn9melody.openerp.plugins.crm.service.CrmRmaService;
import com.vn9melody.openerp.plugins.crm.service.CrmRmaService.RmaFilter;
import io.smallrye.common.annotation.Blocking;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import java.util.UUID;

/** Group J — Sales Returns (RMA) (DES-API §5.10). */
@Blocking
@Path("/api/v1/crm")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class CrmRmaResource {

    @Inject CrmRmaService service;
    @Inject CrmContextSupport ctx;

    @GET
    @Path("/sales-returns")
    @RequirePermission("crm:rma:read")
    public ApiResponse<PagedData<SalesReturnListItemDto>> list(
            @QueryParam("status") String status,
            @QueryParam("order_id") String orderId,
            @QueryParam("account_id") String accountId,
            @QueryParam("method") String method,
            @QueryParam("created_at_from") String createdFrom,
            @QueryParam("created_at_to") String createdTo,
            @QueryParam("q") String q,
            @QueryParam("page") int page,
            @QueryParam("size") Integer size,
            @QueryParam("sort") String sort,
            @QueryParam("direction") String direction) {
        RmaFilter filter = new RmaFilter(status, CrmSupport.parseUuid(orderId, "order_id"),
            CrmSupport.parseUuid(accountId, "account_id"), method,
            CrmSupport.parseDate(createdFrom, "created_at_from"),
            CrmSupport.parseDate(createdTo, "created_at_to"), q, page, size, sort, direction);
        var result = service.list(ctx.tenantId(), filter);
        return ApiResponse.successPaged(CrmErrorCode.CRM_RMA_LIST_SUCCESS,
            "Sales returns retrieved.", result.items(), result.page(), result.size(),
            result.totalItems());
    }

    @POST
    @Path("/sales-returns")
    @RequirePermission("crm:rma:manage")
    public ApiResponse<SalesReturnDetailDto> create(CreateSalesReturnRequest request) {
        return ApiResponse.success(CrmErrorCode.CRM_RMA_CREATED, "Sales return created.",
            service.create(ctx.tenantId(), ctx.actorId(), request));
    }

    @GET
    @Path("/sales-returns/{id}")
    @RequirePermission("crm:rma:read")
    public ApiResponse<SalesReturnDetailDto> get(@PathParam("id") UUID id) {
        return ApiResponse.success(CrmErrorCode.CRM_RMA_GET_SUCCESS, "Sales return retrieved.",
            service.get(ctx.tenantId(), ctx.actorId(), id));
    }

    @PUT
    @Path("/sales-returns/{id}")
    @RequirePermission("crm:rma:manage")
    public ApiResponse<SalesReturnDetailDto> update(@PathParam("id") UUID id,
                                                    UpdateSalesReturnRequest request) {
        return ApiResponse.success(CrmErrorCode.CRM_RMA_UPDATED, "Sales return updated.",
            service.update(ctx.tenantId(), ctx.actorId(), id, request));
    }

    @POST
    @Path("/sales-returns/{id}/submit")
    @RequirePermission("crm:rma:manage")
    public ApiResponse<SalesReturnDetailDto> submit(@PathParam("id") UUID id,
                                                    SubmitSalesReturnRequest request) {
        return ApiResponse.success(CrmErrorCode.CRM_RMA_SUBMITTED, "Sales return submitted.",
            service.submit(ctx.tenantId(), ctx.actorId(), id, request));
    }

    @POST
    @Path("/sales-returns/{id}/approval-action")
    @RequirePermission("crm:rma:approve")
    public ApiResponse<SalesReturnDetailDto> approvalAction(@PathParam("id") UUID id,
                                                            ApprovalActionRequest request) {
        return ApiResponse.success(CrmErrorCode.CRM_RMA_APPROVAL_ACTION_SUCCESS,
            "Sales return approval action processed.",
            service.approvalAction(ctx.tenantId(), ctx.actorId(), id, request));
    }

    @POST
    @Path("/sales-returns/{id}/cancel")
    @RequirePermission("crm:rma:manage")
    public ApiResponse<SalesReturnDetailDto> cancel(@PathParam("id") UUID id,
                                                    CancelSalesReturnRequest request) {
        return ApiResponse.success(CrmErrorCode.CRM_RMA_CANCELLED, "Sales return cancelled.",
            service.cancel(ctx.tenantId(), ctx.actorId(), id, request));
    }

    @GET
    @Path("/sales-returns/{id}/lines")
    @RequirePermission("crm:rma:read")
    public ApiResponse<PagedData<SalesReturnLineDto>> lines(@PathParam("id") UUID id,
                                                           @QueryParam("page") int page,
                                                           @QueryParam("size") Integer size) {
        var result = service.linePage(ctx.tenantId(), id, page, size);
        return ApiResponse.successPaged(CrmErrorCode.CRM_RMA_LINE_LIST_SUCCESS,
            "Sales return lines retrieved.", result.items(), result.page(), result.size(),
            result.totalItems());
    }

    @GET
    @Path("/sales-returns/{id}/settlements")
    @RequirePermission("crm:rma:read")
    public ApiResponse<ListData<ReturnSettlementDto>> settlements(@PathParam("id") UUID id) {
        return ApiResponse.successList(CrmErrorCode.CRM_RMA_SETTLEMENT_LIST_SUCCESS,
            "Sales return settlements retrieved.", service.settlementsOf(ctx.tenantId(), id));
    }

    @POST
    @Path("/sales-returns/{id}/settle")
    @RequirePermission("crm:rma:settle")
    public ApiResponse<ReturnSettlementDto> settle(@PathParam("id") UUID id,
                                                   SettleSalesReturnRequest request) {
        return ApiResponse.success(CrmErrorCode.CRM_RMA_SETTLED, "Sales return settled.",
            service.settle(ctx.tenantId(), ctx.actorId(), id, request));
    }
}
