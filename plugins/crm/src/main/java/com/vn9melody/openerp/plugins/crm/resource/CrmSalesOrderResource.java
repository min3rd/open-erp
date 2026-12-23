package com.vn9melody.openerp.plugins.crm.resource;

import com.vn9melody.openerp.plugin.sdk.api.ApiResponse;
import com.vn9melody.openerp.plugin.sdk.api.PagedData;
import com.vn9melody.openerp.plugin.sdk.runtime.RequirePermission;
import com.vn9melody.openerp.plugins.crm.api.CrmErrorCode;
import com.vn9melody.openerp.plugins.crm.api.CrmSupport;
import com.vn9melody.openerp.plugins.crm.dto.CrmSalesOrderDtos.CancelSalesOrderRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmSalesOrderDtos.CloseRemainingRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmSalesOrderDtos.ConfirmSalesOrderRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmSalesOrderDtos.CreateSalesOrderRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmSalesOrderDtos.CreditCheckResultDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmSalesOrderDtos.DeliveryProgressDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmSalesOrderDtos.ReservationRefDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmSalesOrderDtos.ReserveBackorderRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmSalesOrderDtos.SalesOrderConfirmResultDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmSalesOrderDtos.SalesOrderDetailDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmSalesOrderDtos.SalesOrderLineDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmSalesOrderDtos.SalesOrderListItemDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmSalesOrderDtos.UpdateSalesOrderRequest;
import com.vn9melody.openerp.plugins.crm.service.CrmContextSupport;
import com.vn9melody.openerp.plugins.crm.service.CrmSalesOrderService;
import com.vn9melody.openerp.plugins.crm.service.CrmSalesOrderService.SalesOrderFilter;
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

/** Group G — Sales Orders, credit lock, reserve/cancel/close-remaining (DES-API §5.7). */
@Blocking
@Path("/api/v1/crm")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class CrmSalesOrderResource {

    @Inject CrmSalesOrderService service;
    @Inject CrmContextSupport ctx;

    @GET
    @Path("/sales-orders")
    @RequirePermission("crm:sales-order:read")
    public ApiResponse<PagedData<SalesOrderListItemDto>> list(
            @QueryParam("status") String status,
            @QueryParam("account_id") String accountId,
            @QueryParam("owner_employee_id") String ownerEmployeeId,
            @QueryParam("branch_id") String branchId,
            @QueryParam("confirmation_mode") String confirmationMode,
            @QueryParam("created_from") String createdFrom,
            @QueryParam("created_to") String createdTo,
            @QueryParam("q") String q,
            @QueryParam("page") int page,
            @QueryParam("size") Integer size,
            @QueryParam("sort") String sort,
            @QueryParam("direction") String direction) {
        SalesOrderFilter filter = new SalesOrderFilter(status,
            CrmSupport.parseUuid(accountId, "account_id"),
            CrmSupport.parseUuid(ownerEmployeeId, "owner_employee_id"),
            CrmSupport.parseUuid(branchId, "branch_id"), confirmationMode,
            CrmSupport.parseDate(createdFrom, "created_from"),
            CrmSupport.parseDate(createdTo, "created_to"), q, page, size, sort, direction);
        var result = service.list(ctx.tenantId(), filter);
        return ApiResponse.successPaged(CrmErrorCode.CRM_SALES_ORDER_LIST_SUCCESS,
            "Sales orders retrieved.", result.items(), result.page(), result.size(),
            result.totalItems());
    }

    @POST
    @Path("/sales-orders")
    @RequirePermission("crm:sales-order:manage")
    public ApiResponse<SalesOrderDetailDto> create(CreateSalesOrderRequest request) {
        return ApiResponse.success(CrmErrorCode.CRM_SALES_ORDER_CREATED, "Sales order created.",
            service.create(ctx.tenantId(), ctx.actorId(), request));
    }

    @GET
    @Path("/sales-orders/{id}")
    @RequirePermission("crm:sales-order:read")
    public ApiResponse<SalesOrderDetailDto> get(@PathParam("id") UUID id) {
        return ApiResponse.success(CrmErrorCode.CRM_SALES_ORDER_GET_SUCCESS,
            "Sales order retrieved.", service.get(ctx.tenantId(), ctx.actorId(), id));
    }

    @PUT
    @Path("/sales-orders/{id}")
    @RequirePermission("crm:sales-order:manage")
    public ApiResponse<SalesOrderDetailDto> update(@PathParam("id") UUID id,
                                                   UpdateSalesOrderRequest request) {
        return ApiResponse.success(CrmErrorCode.CRM_SALES_ORDER_UPDATED, "Sales order updated.",
            service.update(ctx.tenantId(), ctx.actorId(), id, request));
    }

    @GET
    @Path("/sales-orders/{id}/credit-check")
    @RequirePermission("crm:sales-order:read")
    public ApiResponse<CreditCheckResultDto> creditCheck(@PathParam("id") UUID id) {
        return ApiResponse.success(CrmErrorCode.CRM_SALES_ORDER_CREDIT_CHECK_SUCCESS,
            "Credit check retrieved.",
            service.creditCheck(ctx.tenantId(), ctx.actorId(), id));
    }

    @POST
    @Path("/sales-orders/{id}/confirm")
    @RequirePermission("crm:sales-order:confirm")
    public ApiResponse<SalesOrderConfirmResultDto> confirm(@PathParam("id") UUID id,
                                                           ConfirmSalesOrderRequest request) {
        return ApiResponse.success(CrmErrorCode.CRM_SALES_ORDER_CONFIRMED,
            "Sales order confirmation processed.",
            service.confirm(ctx.tenantId(), ctx.actorId(), id, request));
    }

    @POST
    @Path("/sales-orders/{id}/reserve")
    @RequirePermission("crm:sales-order:confirm")
    public ApiResponse<SalesOrderConfirmResultDto> reserve(@PathParam("id") UUID id,
                                                           ReserveBackorderRequest request) {
        return ApiResponse.success(CrmErrorCode.CRM_SALES_ORDER_RESERVED,
            "Backorder stock reservation processed.",
            service.reserve(ctx.tenantId(), ctx.actorId(), id, request));
    }

    @POST
    @Path("/sales-orders/{id}/cancel")
    @RequirePermission("crm:sales-order:cancel")
    public ApiResponse<SalesOrderDetailDto> cancel(@PathParam("id") UUID id,
                                                   CancelSalesOrderRequest request) {
        return ApiResponse.success(CrmErrorCode.CRM_SALES_ORDER_CANCELLED,
            "Sales order cancelled.",
            service.cancel(ctx.tenantId(), ctx.actorId(), id, request));
    }

    @POST
    @Path("/sales-orders/{id}/close-remaining")
    @RequirePermission("crm:sales-order:close-remaining")
    public ApiResponse<SalesOrderDetailDto> closeRemaining(@PathParam("id") UUID id,
                                                           CloseRemainingRequest request) {
        return ApiResponse.success(CrmErrorCode.CRM_SALES_ORDER_CLOSED_REMAINING,
            "Remaining quantities closed.",
            service.closeRemaining(ctx.tenantId(), ctx.actorId(), id, request));
    }

    @GET
    @Path("/sales-orders/{id}/lines")
    @RequirePermission("crm:sales-order:read")
    public ApiResponse<PagedData<SalesOrderLineDto>> lines(
            @PathParam("id") UUID id,
            @QueryParam("page") int page,
            @QueryParam("size") Integer size,
            @QueryParam("sort") String sort,
            @QueryParam("direction") String direction) {
        var result = service.linePage(ctx.tenantId(), id, page, size, sort, direction);
        return ApiResponse.successPaged(CrmErrorCode.CRM_SALES_ORDER_LINE_LIST_SUCCESS,
            "Sales order lines retrieved.", result.items(), result.page(), result.size(),
            result.totalItems());
    }

    @GET
    @Path("/sales-orders/{id}/deliveries")
    @RequirePermission("crm:sales-order:read")
    public ApiResponse<PagedData<DeliveryProgressDto>> deliveries(
            @PathParam("id") UUID id,
            @QueryParam("page") int page,
            @QueryParam("size") Integer size) {
        var result = service.deliveries(ctx.tenantId(), id, page, size);
        return ApiResponse.successPaged(CrmErrorCode.CRM_SALES_ORDER_DELIVERY_LIST_SUCCESS,
            "Sales order deliveries retrieved.", result.items(), result.page(), result.size(),
            result.totalItems());
    }

    @GET
    @Path("/sales-orders/{id}/reservations")
    @RequirePermission("crm:sales-order:read")
    public ApiResponse<PagedData<ReservationRefDto>> reservations(
            @PathParam("id") UUID id,
            @QueryParam("page") int page,
            @QueryParam("size") Integer size) {
        var result = service.reservations(ctx.tenantId(), id, page, size);
        return ApiResponse.successPaged(CrmErrorCode.CRM_SALES_ORDER_RESERVATION_LIST_SUCCESS,
            "Sales order reservations retrieved.", result.items(), result.page(), result.size(),
            result.totalItems());
    }
}
