package com.vn9melody.openerp.plugins.crm.resource;

import com.vn9melody.openerp.plugin.sdk.api.ApiResponse;
import com.vn9melody.openerp.plugin.sdk.api.ListData;
import com.vn9melody.openerp.plugin.sdk.api.PagedData;
import com.vn9melody.openerp.plugin.sdk.runtime.RequirePermission;
import com.vn9melody.openerp.plugins.crm.api.CrmErrorCode;
import com.vn9melody.openerp.plugins.crm.api.CrmSupport;
import com.vn9melody.openerp.plugins.crm.dto.CrmAccountDtos.ReceivableLedgerEntryDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmArDtos.AgingSummaryDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmArDtos.CreateAllocationRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmArDtos.CreatePaymentReceiptRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmArDtos.CustomerAgingRowDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmArDtos.ExportAgingRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmArDtos.PaymentAllocationDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmArDtos.PaymentReceiptDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmArDtos.ReverseReceiptRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmCommonDtos.ExportResultDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmQuotationDtos.ApprovalActionRequest;
import com.vn9melody.openerp.plugins.crm.service.CrmContextSupport;
import com.vn9melody.openerp.plugins.crm.service.CrmReceivableService;
import com.vn9melody.openerp.plugins.crm.service.CrmReceivableService.AgingFilter;
import com.vn9melody.openerp.plugins.crm.service.CrmReceivableService.LedgerFilter;
import com.vn9melody.openerp.plugins.crm.service.CrmReceivableService.ReceiptFilter;
import io.smallrye.common.annotation.Blocking;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.util.UUID;

/** Group I — Payment receipts, receivable ledger and AR aging (DES-API §5.9). */
@Blocking
@Path("/api/v1/crm")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class CrmReceivableResource {

    @Inject CrmReceivableService service;
    @Inject CrmContextSupport ctx;

    @GET
    @Path("/payment-receipts")
    @RequirePermission("crm:payment:read")
    public ApiResponse<PagedData<PaymentReceiptDto>> listReceipts(
            @QueryParam("status") String status,
            @QueryParam("account_id") String accountId,
            @QueryParam("receipt_date_from") String receiptDateFrom,
            @QueryParam("receipt_date_to") String receiptDateTo,
            @QueryParam("q") String q,
            @QueryParam("page") int page,
            @QueryParam("size") Integer size,
            @QueryParam("sort") String sort,
            @QueryParam("direction") String direction) {
        ReceiptFilter filter = new ReceiptFilter(status,
            CrmSupport.parseUuid(accountId, "account_id"),
            CrmSupport.parseDate(receiptDateFrom, "receipt_date_from"),
            CrmSupport.parseDate(receiptDateTo, "receipt_date_to"), q, page, size, sort,
            direction);
        var result = service.listReceipts(ctx.tenantId(), filter);
        return ApiResponse.successPaged(CrmErrorCode.CRM_PAYMENT_RECEIPT_LIST_SUCCESS,
            "Payment receipts retrieved.", result.items(), result.page(), result.size(),
            result.totalItems());
    }

    @POST
    @Path("/payment-receipts")
    @RequirePermission("crm:payment:record")
    public ApiResponse<PaymentReceiptDto> createReceipt(CreatePaymentReceiptRequest request) {
        return ApiResponse.success(CrmErrorCode.CRM_PAYMENT_RECEIPT_CREATED,
            "Payment receipt recorded.",
            service.createReceipt(ctx.tenantId(), ctx.actorId(), request));
    }

    @GET
    @Path("/payment-receipts/{id}")
    @RequirePermission("crm:payment:read")
    public ApiResponse<PaymentReceiptDto> getReceipt(@PathParam("id") UUID id) {
        return ApiResponse.success(CrmErrorCode.CRM_PAYMENT_RECEIPT_GET_SUCCESS,
            "Payment receipt retrieved.",
            service.getReceipt(ctx.tenantId(), ctx.actorId(), id));
    }

    @POST
    @Path("/payment-receipts/{id}/allocations")
    @RequirePermission("crm:payment:allocate")
    public ApiResponse<PaymentAllocationDto> addAllocation(@PathParam("id") UUID id,
                                                           CreateAllocationRequest request) {
        return ApiResponse.success(CrmErrorCode.CRM_PAYMENT_RECEIPT_ALLOCATION_CREATED,
            "Payment allocation created.",
            service.addAllocation(ctx.tenantId(), ctx.actorId(), id, request));
    }

    @GET
    @Path("/payment-receipts/{id}/allocations")
    @RequirePermission("crm:payment:read")
    public ApiResponse<ListData<PaymentAllocationDto>> allocations(@PathParam("id") UUID id) {
        return ApiResponse.successList(CrmErrorCode.CRM_PAYMENT_RECEIPT_ALLOCATION_LIST_SUCCESS,
            "Payment allocations retrieved.",
            service.allocationsOfReceipt(ctx.tenantId(), ctx.actorId(), id));
    }

    @POST
    @Path("/payment-receipts/{id}/reverse")
    @RequirePermission("crm:payment:reverse")
    public ApiResponse<PaymentReceiptDto> reverse(@PathParam("id") UUID id,
                                                  ReverseReceiptRequest request) {
        return ApiResponse.success(CrmErrorCode.CRM_PAYMENT_RECEIPT_REVERSAL_REQUESTED,
            "Payment receipt reversal requested.",
            service.requestReversal(ctx.tenantId(), ctx.actorId(), id, request));
    }

    @POST
    @Path("/payment-receipts/{id}/reversal-action")
    @RequirePermission("crm:payment:reverse")
    public ApiResponse<PaymentReceiptDto> reversalAction(@PathParam("id") UUID id,
                                                         ApprovalActionRequest request) {
        return ApiResponse.success(CrmErrorCode.CRM_PAYMENT_RECEIPT_REVERSAL_ACTION_SUCCESS,
            "Payment receipt reversal action processed.",
            service.reversalAction(ctx.tenantId(), ctx.actorId(), id, request));
    }

    @GET
    @Path("/receivables/ledger")
    @RequirePermission("crm:receivable:read")
    public ApiResponse<PagedData<ReceivableLedgerEntryDto>> ledger(
            @QueryParam("account_id") String accountId,
            @QueryParam("order_id") String orderId,
            @QueryParam("entry_type") String entryType,
            @QueryParam("entry_date_from") String entryDateFrom,
            @QueryParam("entry_date_to") String entryDateTo,
            @QueryParam("q") String q,
            @QueryParam("page") int page,
            @QueryParam("size") Integer size,
            @QueryParam("sort") String sort,
            @QueryParam("direction") String direction) {
        LedgerFilter filter = new LedgerFilter(
            CrmSupport.parseUuid(accountId, "account_id"),
            CrmSupport.parseUuid(orderId, "order_id"), entryType,
            CrmSupport.parseDate(entryDateFrom, "entry_date_from"),
            CrmSupport.parseDate(entryDateTo, "entry_date_to"), q, page, size, sort, direction);
        var result = service.listLedger(ctx.tenantId(), filter);
        return ApiResponse.successPaged(CrmErrorCode.CRM_RECEIVABLE_LEDGER_LIST_SUCCESS,
            "Receivable ledger retrieved.", result.items(), result.page(), result.size(),
            result.totalItems());
    }

    @GET
    @Path("/receivables/aging/summary")
    @RequirePermission("crm:receivable:read")
    public ApiResponse<AgingSummaryDto> agingSummary(
            @QueryParam("as_of") String asOf,
            @QueryParam("branch_id") String branchId) {
        return ApiResponse.success(CrmErrorCode.CRM_RECEIVABLE_AGING_SUMMARY_SUCCESS,
            "AR aging summary retrieved.",
            service.agingSummary(ctx.tenantId(), ctx.actorId(), CrmSupport.parseDate(asOf, "as_of"),
                CrmSupport.parseUuid(branchId, "branch_id")));
    }

    @GET
    @Path("/receivables/aging/customers")
    @RequirePermission("crm:receivable:read")
    public ApiResponse<PagedData<CustomerAgingRowDto>> agingCustomers(
            @QueryParam("aging_bucket") String agingBucket,
            @QueryParam("as_of") String asOf,
            @QueryParam("branch_id") String branchId,
            @QueryParam("account_id") String accountId,
            @QueryParam("q") String q,
            @QueryParam("page") int page,
            @QueryParam("size") Integer size,
            @QueryParam("sort") String sort,
            @QueryParam("direction") String direction) {
        AgingFilter filter = new AgingFilter(CrmSupport.parseDate(asOf, "as_of"),
            CrmSupport.parseUuid(accountId, "account_id"),
            CrmSupport.parseUuid(branchId, "branch_id"), agingBucket, q, page, size, sort,
            direction);
        var result = service.agingCustomers(ctx.tenantId(), ctx.actorId(), filter);
        return ApiResponse.successPaged(CrmErrorCode.CRM_RECEIVABLE_AGING_CUSTOMERS_SUCCESS,
            "AR aging customers retrieved.", result.items(), result.page(), result.size(),
            result.totalItems());
    }

    @POST
    @Path("/receivables/aging/export")
    @RequirePermission("crm:receivable:export")
    public ApiResponse<ExportResultDto> exportAging(ExportAgingRequest request) {
        return ApiResponse.success(CrmErrorCode.CRM_RECEIVABLE_AGING_EXPORT_SUCCESS,
            "AR aging export ready.",
            service.exportAging(ctx.tenantId(), ctx.actorId(), request));
    }

    @GET
    @Path("/receivables/aging/export/{token}")
    @RequirePermission("crm:receivable:export")
    @Produces("text/csv")
    public Response downloadAging(@PathParam("token") String token) {
        CrmReceivableService.ExportDownload download = service.downloadAgingExport(
            ctx.tenantId(), ctx.actorId(), token);
        return Response.ok(download.content(), "text/csv")
            .header("Content-Disposition", "attachment; filename=\"" + download.filename() + "\"")
            .header("Cache-Control", "no-store")
            .build();
    }
}
