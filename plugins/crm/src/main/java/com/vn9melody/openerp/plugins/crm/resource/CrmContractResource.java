package com.vn9melody.openerp.plugins.crm.resource;

import com.vn9melody.openerp.plugin.sdk.api.ApiResponse;
import com.vn9melody.openerp.plugin.sdk.api.ListData;
import com.vn9melody.openerp.plugin.sdk.api.PagedData;
import com.vn9melody.openerp.plugin.sdk.runtime.RequirePermission;
import com.vn9melody.openerp.plugins.crm.api.CrmErrorCode;
import com.vn9melody.openerp.plugins.crm.api.CrmSupport;
import com.vn9melody.openerp.plugins.crm.dto.CrmCommonDtos.DeletedDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmContractDtos.ContractDetailDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmContractDtos.ContractListItemDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmContractDtos.CreateContractRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmContractDtos.CreateMilestoneRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmContractDtos.LinkContractOrdersRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmContractDtos.PaymentMilestoneDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmContractDtos.SubmitContractRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmContractDtos.TerminateContractRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmContractDtos.UpdateContractRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmContractDtos.UpdateMilestoneRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmQuotationDtos.ApprovalActionRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmSalesOrderDtos.SalesOrderListItemDto;
import com.vn9melody.openerp.plugins.crm.service.CrmContextSupport;
import com.vn9melody.openerp.plugins.crm.service.CrmContractService;
import com.vn9melody.openerp.plugins.crm.service.CrmContractService.ContractFilter;
import com.vn9melody.openerp.plugins.crm.service.CrmContractService.MilestoneFilter;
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

/** Group H — Contracts and payment milestones (DES-API §5.8). */
@Blocking
@Path("/api/v1/crm")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class CrmContractResource {

    @Inject CrmContractService service;
    @Inject CrmContextSupport ctx;

    @GET
    @Path("/contracts")
    @RequirePermission("crm:contract:read")
    public ApiResponse<PagedData<ContractListItemDto>> list(
            @QueryParam("status") String status,
            @QueryParam("account_id") String accountId,
            @QueryParam("owner_employee_id") String ownerEmployeeId,
            @QueryParam("branch_id") String branchId,
            @QueryParam("end_date_from") String endDateFrom,
            @QueryParam("end_date_to") String endDateTo,
            @QueryParam("q") String q,
            @QueryParam("page") int page,
            @QueryParam("size") Integer size,
            @QueryParam("sort") String sort,
            @QueryParam("direction") String direction) {
        ContractFilter filter = new ContractFilter(status,
            CrmSupport.parseUuid(accountId, "account_id"),
            CrmSupport.parseUuid(ownerEmployeeId, "owner_employee_id"),
            CrmSupport.parseUuid(branchId, "branch_id"),
            CrmSupport.parseDate(endDateFrom, "end_date_from"),
            CrmSupport.parseDate(endDateTo, "end_date_to"), q, page, size, sort, direction);
        var result = service.list(ctx.tenantId(), filter);
        return ApiResponse.successPaged(CrmErrorCode.CRM_CONTRACT_LIST_SUCCESS,
            "Contracts retrieved.", result.items(), result.page(), result.size(),
            result.totalItems());
    }

    @POST
    @Path("/contracts")
    @RequirePermission("crm:contract:manage")
    public ApiResponse<ContractDetailDto> create(CreateContractRequest request) {
        return ApiResponse.success(CrmErrorCode.CRM_CONTRACT_CREATED, "Contract created.",
            service.create(ctx.tenantId(), ctx.actorId(), request));
    }

    @GET
    @Path("/contracts/{id}")
    @RequirePermission("crm:contract:read")
    public ApiResponse<ContractDetailDto> get(@PathParam("id") UUID id) {
        return ApiResponse.success(CrmErrorCode.CRM_CONTRACT_GET_SUCCESS, "Contract retrieved.",
            service.get(ctx.tenantId(), ctx.actorId(), id));
    }

    @PUT
    @Path("/contracts/{id}")
    @RequirePermission("crm:contract:manage")
    public ApiResponse<ContractDetailDto> update(@PathParam("id") UUID id,
                                                 UpdateContractRequest request) {
        return ApiResponse.success(CrmErrorCode.CRM_CONTRACT_UPDATED, "Contract updated.",
            service.update(ctx.tenantId(), ctx.actorId(), id, request));
    }

    @POST
    @Path("/contracts/{id}/submit")
    @RequirePermission("crm:contract:manage")
    public ApiResponse<ContractDetailDto> submit(@PathParam("id") UUID id,
                                                 SubmitContractRequest request) {
        return ApiResponse.success(CrmErrorCode.CRM_CONTRACT_SUBMITTED, "Contract submitted.",
            service.submit(ctx.tenantId(), ctx.actorId(), id, request));
    }

    @POST
    @Path("/contracts/{id}/approval-action")
    @RequirePermission("crm:contract:approve")
    public ApiResponse<ContractDetailDto> approvalAction(@PathParam("id") UUID id,
                                                         ApprovalActionRequest request) {
        return ApiResponse.success(CrmErrorCode.CRM_CONTRACT_APPROVAL_ACTION_SUCCESS,
            "Contract approval action processed.",
            service.approvalAction(ctx.tenantId(), ctx.actorId(), id, request));
    }

    @POST
    @Path("/contracts/{id}/terminate")
    @RequirePermission("crm:contract:manage")
    public ApiResponse<ContractDetailDto> terminate(@PathParam("id") UUID id,
                                                    TerminateContractRequest request) {
        return ApiResponse.success(CrmErrorCode.CRM_CONTRACT_TERMINATED, "Contract terminated.",
            service.terminate(ctx.tenantId(), ctx.actorId(), id, request));
    }

    @GET
    @Path("/contracts/{id}/orders")
    @RequirePermission("crm:sales-order:read")
    public ApiResponse<PagedData<SalesOrderListItemDto>> orders(
            @PathParam("id") UUID id,
            @QueryParam("page") int page,
            @QueryParam("size") Integer size) {
        var result = service.orders(ctx.tenantId(), id, page, size);
        return ApiResponse.successPaged(CrmErrorCode.CRM_CONTRACT_ORDER_LIST_SUCCESS,
            "Contract orders retrieved.", result.items(), result.page(), result.size(),
            result.totalItems());
    }

    @POST
    @Path("/contracts/{id}/orders")
    @RequirePermission("crm:contract:manage")
    public ApiResponse<ContractDetailDto> linkOrders(@PathParam("id") UUID id,
                                                     LinkContractOrdersRequest request) {
        return ApiResponse.success(CrmErrorCode.CRM_CONTRACT_ORDERS_LINKED,
            "Contract orders linked.", service.linkOrders(ctx.tenantId(), ctx.actorId(), id,
                request));
    }

    @GET
    @Path("/contracts/{id}/milestones")
    @RequirePermission("crm:contract:read")
    public ApiResponse<ListData<PaymentMilestoneDto>> milestones(@PathParam("id") UUID id) {
        return ApiResponse.successList(CrmErrorCode.CRM_CONTRACT_MILESTONE_LIST_SUCCESS,
            "Contract milestones retrieved.",
            service.milestonesOfContract(ctx.tenantId(), id));
    }

    @POST
    @Path("/contracts/{id}/milestones")
    @RequirePermission("crm:contract:manage")
    public ApiResponse<PaymentMilestoneDto> createMilestone(@PathParam("id") UUID id,
                                                            CreateMilestoneRequest request) {
        return ApiResponse.success(CrmErrorCode.CRM_CONTRACT_MILESTONE_CREATED,
            "Payment milestone created.",
            service.createMilestone(ctx.tenantId(), ctx.actorId(), id, request));
    }

    @PUT
    @Path("/contracts/{id}/milestones/{milestoneId}")
    @RequirePermission("crm:contract:manage")
    public ApiResponse<PaymentMilestoneDto> updateMilestone(@PathParam("id") UUID id,
                                                            @PathParam("milestoneId") UUID milestoneId,
                                                            UpdateMilestoneRequest request) {
        return ApiResponse.success(CrmErrorCode.CRM_CONTRACT_MILESTONE_UPDATED,
            "Payment milestone updated.",
            service.updateMilestone(ctx.tenantId(), ctx.actorId(), id, milestoneId, request));
    }

    @DELETE
    @Path("/contracts/{id}/milestones/{milestoneId}")
    @RequirePermission("crm:contract:manage")
    public ApiResponse<DeletedDto> deleteMilestone(@PathParam("id") UUID id,
                                                   @PathParam("milestoneId") UUID milestoneId) {
        return ApiResponse.success(CrmErrorCode.CRM_CONTRACT_MILESTONE_DELETED,
            "Payment milestone deleted.",
            service.deleteMilestone(ctx.tenantId(), ctx.actorId(), id, milestoneId));
    }

    @GET
    @Path("/payment-milestones")
    @RequirePermission("crm:contract:read")
    public ApiResponse<PagedData<PaymentMilestoneDto>> paymentMilestones(
            @QueryParam("status") String status,
            @QueryParam("due_from") String dueFrom,
            @QueryParam("due_to") String dueTo,
            @QueryParam("account_id") String accountId,
            @QueryParam("q") String q,
            @QueryParam("page") int page,
            @QueryParam("size") Integer size,
            @QueryParam("sort") String sort,
            @QueryParam("direction") String direction) {
        MilestoneFilter filter = new MilestoneFilter(status,
            CrmSupport.parseDate(dueFrom, "due_from"), CrmSupport.parseDate(dueTo, "due_to"),
            CrmSupport.parseUuid(accountId, "account_id"), q, page, size, sort, direction);
        var result = service.listPaymentMilestones(ctx.tenantId(), filter);
        return ApiResponse.successPaged(CrmErrorCode.CRM_PAYMENT_MILESTONE_LIST_SUCCESS,
            "Payment milestones retrieved.", result.items(), result.page(), result.size(),
            result.totalItems());
    }
}
