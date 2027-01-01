package com.vn9melody.openerp.plugins.purchasing.resource;

import com.vn9melody.openerp.plugin.sdk.api.ApiResponse;
import com.vn9melody.openerp.plugin.sdk.api.ListData;
import com.vn9melody.openerp.plugin.sdk.api.PagedData;
import com.vn9melody.openerp.plugin.sdk.runtime.RequirePermission;
import com.vn9melody.openerp.plugins.purchasing.api.PurchasingErrorCode;
import com.vn9melody.openerp.plugins.purchasing.api.PurchasingSupport;
import com.vn9melody.openerp.plugins.purchasing.dto.PurchasingDtos.*;
import com.vn9melody.openerp.plugins.purchasing.service.PurchasingExecutionAndApService;
import io.smallrye.common.annotation.Blocking;
import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import java.util.UUID;

@Blocking
@Path("/api/v1/purchasing")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class PurchasingExecutionResource {

    @Inject PurchasingExecutionAndApService svc;

    // ---------------- SES & Landed Cost ----------------
    @GET @Path("/ses") @RequirePermission("purchasing:ses:read")
    public ApiResponse<PagedData<SesDto>> listSes(@QueryParam("page") int page, @QueryParam("size") Integer size) {
        var r = svc.listSes(page, size);
        return ApiResponse.successPaged(PurchasingErrorCode.OK_SES_LIST,
                "SES list retrieved.", r.items(), r.page(), r.size(), r.totalItems());
    }

    @POST @Path("/ses") @RequirePermission("purchasing:ses:create")
    public ApiResponse<SesDto> createSes(SesReq req) {
        return ApiResponse.success(PurchasingErrorCode.OK_SES_SAVED, "SES created.", svc.createSes(req));
    }

    @POST @Path("/ses/{id}/decide") @RequirePermission("purchasing:ses:approve")
    public ApiResponse<SesDto> decideSes(@PathParam("id") UUID id, DecisionReq req) {
        return ApiResponse.success(PurchasingErrorCode.OK_SES_SAVED, "SES decided.", svc.decideSes(id, req));
    }

    @GET @Path("/landed-costs") @RequirePermission("purchasing:cost:read")
    public ApiResponse<PagedData<LandedCostDto>> listLcv(@QueryParam("page") int page, @QueryParam("size") Integer size) {
        var r = svc.listLandedCosts(page, size);
        return ApiResponse.successPaged(PurchasingErrorCode.OK_LCV_LIST,
                "Landed costs retrieved.", r.items(), r.page(), r.size(), r.totalItems());
    }

    @POST @Path("/landed-costs/preview") @RequirePermission("purchasing:cost:read")
    public ApiResponse<ListData<LandedCostAllocationDto>> previewLcv(LandedCostReq req) {
        return ApiResponse.successList(PurchasingErrorCode.OK_LCV_SAVED,
                "Landed cost previewed.", svc.previewLandedCost(req));
    }

    @POST @Path("/landed-costs") @RequirePermission("purchasing:cost:manage")
    public ApiResponse<LandedCostDto> createLcv(LandedCostReq req) {
        return ApiResponse.success(PurchasingErrorCode.OK_LCV_SAVED,
                "Landed cost created.", svc.createLandedCost(req));
    }

    @POST @Path("/landed-costs/{id}/post") @RequirePermission("purchasing:cost:manage")
    public ApiResponse<LandedCostDto> postLcv(@PathParam("id") UUID id) {
        return ApiResponse.success(PurchasingErrorCode.OK_LCV_SAVED,
                "Landed cost posted.", svc.postLandedCost(id));
    }

    // ---------------- Bills & 3-Way Match ----------------
    @GET @Path("/bills") @RequirePermission("purchasing:bill:read")
    public ApiResponse<PagedData<BillDto>> listBills(
            @QueryParam("match_status") String matchStatus,
            @QueryParam("page") int page, @QueryParam("size") Integer size) {
        var r = svc.listBills(matchStatus, page, size);
        return ApiResponse.successPaged(PurchasingErrorCode.OK_BILL_LIST,
                "Bills retrieved.", r.items(), r.page(), r.size(), r.totalItems());
    }

    @POST @Path("/bills") @RequirePermission("purchasing:bill:manage")
    public ApiResponse<BillDto> createBill(BillReq req) {
        return ApiResponse.success(PurchasingErrorCode.OK_BILL_SAVED, "Bill created.", svc.createBill(req));
    }

    @GET @Path("/bills/{id}/three-way-match") @RequirePermission("purchasing:bill:read")
    public ApiResponse<ThreeWayMatchDto> match(@PathParam("id") UUID id) {
        return ApiResponse.success(PurchasingErrorCode.OK_MATCH_VIEW,
                "Three-way match retrieved.", svc.getThreeWayMatch(id));
    }

    @POST @Path("/bills/{id}/rerun-match") @RequirePermission("purchasing:bill:manage")
    public ApiResponse<ThreeWayMatchDto> rerunMatch(@PathParam("id") UUID id) {
        return ApiResponse.success(PurchasingErrorCode.OK_MATCH_RERUN,
                "Three-way match rerun.", svc.rerunMatch(id));
    }

    @POST @Path("/bills/{id}/variance-override/decide") @RequirePermission("purchasing:bill:override")
    public ApiResponse<BillDto> override(@PathParam("id") UUID id, VarianceOverrideReq req) {
        return ApiResponse.success(PurchasingErrorCode.OK_OVERRIDE_DECIDED,
                "Variance override decided.", svc.decideVarianceOverride(id, req));
    }

    @POST @Path("/bills/{id}/post") @RequirePermission("purchasing:bill:manage")
    public ApiResponse<BillDto> postBill(@PathParam("id") UUID id) {
        return ApiResponse.success(PurchasingErrorCode.OK_BILL_POSTED, "Bill posted.", svc.postBill(id));
    }

    // ---------------- Payments / AP / Reports ----------------
    @GET @Path("/payments") @RequirePermission("purchasing:payment:read")
    public ApiResponse<PagedData<PaymentDto>> listPayments(@QueryParam("page") int page, @QueryParam("size") Integer size) {
        var r = svc.listPayments(page, size);
        return ApiResponse.successPaged(PurchasingErrorCode.OK_PAYMENT_LIST,
                "Payments retrieved.", r.items(), r.page(), r.size(), r.totalItems());
    }

    @POST @Path("/payments") @RequirePermission("purchasing:payment:manage")
    public ApiResponse<PaymentDto> createPayment(PaymentReq req) {
        return ApiResponse.success(PurchasingErrorCode.OK_PAYMENT_SAVED,
                "Payment recorded.", svc.createPayment(req));
    }

    @POST @Path("/payments/{id}/offset") @RequirePermission("purchasing:payment:manage")
    public ApiResponse<PaymentDto> offset(@PathParam("id") UUID id, OffsetReq req) {
        return ApiResponse.success(PurchasingErrorCode.OK_PAYMENT_SAVED,
                "Payment offset applied.", svc.offsetPayment(id, req));
    }

    @POST @Path("/payments/{id}/reverse") @RequirePermission("purchasing:ap:approve")
    public ApiResponse<PaymentDto> reverse(@PathParam("id") UUID id, BlacklistReq req) {
        return ApiResponse.success(PurchasingErrorCode.OK_PAYMENT_REVERSED,
                "Payment reversed.", svc.reversePayment(id, req == null ? null : req.reason()));
    }

    @GET @Path("/ap/ledger") @RequirePermission("purchasing:ap:read")
    public ApiResponse<PagedData<ApLedgerDto>> apLedger(
            @QueryParam("supplier_id") String supId, @QueryParam("page") int page, @QueryParam("size") Integer size) {
        var r = svc.listApLedger(PurchasingSupport.parseUuid(supId, "supplier_id"), page, size);
        return ApiResponse.successPaged(PurchasingErrorCode.OK_AP_LEDGER,
                "AP ledger retrieved.", r.items(), r.page(), r.size(), r.totalItems());
    }

    @GET @Path("/ap/aging") @RequirePermission("purchasing:ap:read")
    public ApiResponse<ApAgingReportDto> aging(@QueryParam("as_of") String asOf) {
        return ApiResponse.success(PurchasingErrorCode.OK_AP_AGING,
                "AP aging retrieved.", svc.getApAging(PurchasingSupport.parseDate(asOf, "as_of")));
    }

    @GET @Path("/reports/spend") @RequirePermission("purchasing:report:read")
    public ApiResponse<ListData<SpendReportRowDto>> spend() {
        return ApiResponse.successList(PurchasingErrorCode.OK_REPORT_SUCCESS,
                "Spend report retrieved.", svc.getSpendReport());
    }

    // ---------------- Returns & Debit Notes ----------------
    @GET @Path("/returns") @RequirePermission("purchasing:return:read")
    public ApiResponse<PagedData<PurchaseReturnDto>> listReturns(@QueryParam("page") int page, @QueryParam("size") Integer size) {
        var r = svc.listReturns(page, size);
        return ApiResponse.successPaged(PurchasingErrorCode.OK_RETURN_LIST,
                "Returns retrieved.", r.items(), r.page(), r.size(), r.totalItems());
    }

    @POST @Path("/returns") @RequirePermission("purchasing:return:manage")
    public ApiResponse<PurchaseReturnDto> createReturn(PurchaseReturnReq req) {
        return ApiResponse.success(PurchasingErrorCode.OK_RETURN_SAVED,
                "Return created.", svc.createReturn(req));
    }

    @POST @Path("/returns/{id}/submit") @RequirePermission("purchasing:return:manage")
    public ApiResponse<PurchaseReturnDto> submitReturn(@PathParam("id") UUID id) {
        return ApiResponse.success(PurchasingErrorCode.OK_RETURN_SAVED,
                "Return submitted to warehouse.", svc.submitReturn(id));
    }

    @GET @Path("/debit-notes") @RequirePermission("purchasing:ap:read")
    public ApiResponse<PagedData<DebitNoteDto>> listDebitNotes(@QueryParam("page") int page, @QueryParam("size") Integer size) {
        var r = svc.listDebitNotes(page, size);
        return ApiResponse.successPaged(PurchasingErrorCode.OK_DEBIT_NOTE_LIST,
                "Debit notes retrieved.", r.items(), r.page(), r.size(), r.totalItems());
    }

    @POST @Path("/debit-notes/{id}/refund-receipt") @RequirePermission("purchasing:payment:manage")
    public ApiResponse<DebitNoteDto> refund(@PathParam("id") UUID id, RefundReceiptReq req) {
        return ApiResponse.success(PurchasingErrorCode.OK_DEBIT_NOTE_REFUNDED,
                "Refund receipt recorded.", svc.refundReceipt(id, req));
    }
}
