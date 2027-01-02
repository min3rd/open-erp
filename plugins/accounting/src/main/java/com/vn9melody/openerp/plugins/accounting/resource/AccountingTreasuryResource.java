package com.vn9melody.openerp.plugins.accounting.resource;

import com.vn9melody.openerp.plugin.sdk.api.ApiResponse;
import com.vn9melody.openerp.plugin.sdk.runtime.RequirePermission;
import com.vn9melody.openerp.plugins.accounting.api.AccountingErrorCode;
import com.vn9melody.openerp.plugins.accounting.api.AccountingSupport;
import com.vn9melody.openerp.plugins.accounting.dto.AccountingDtos.*;
import com.vn9melody.openerp.plugins.accounting.service.AccountingSetupAndTreasuryService;
import io.smallrye.common.annotation.Blocking;
import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import java.util.UUID;

@Blocking
@Path("/api/v1/accounting")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class AccountingTreasuryResource {

    @Inject AccountingSetupAndTreasuryService svc;

    @GET @Path("/payment-requests") @RequirePermission("accounting:request:read")
    public ApiResponse<PageResult<PaymentRequestDto>> listRequests(
            @QueryParam("status") String status, @QueryParam("q") String q,
            @QueryParam("page") @DefaultValue("0") int page, @QueryParam("size") Integer size) {
        return ApiResponse.success(AccountingErrorCode.OK_LIST, "Payment requests listed.",
                svc.listPaymentRequests(status, q, AccountingSupport.page(page), AccountingSupport.size(size)));
    }

    @POST @Path("/payment-requests") @RequirePermission("accounting:request:create")
    public ApiResponse<PaymentRequestDto> createRequest(PaymentRequestReq req) {
        return ApiResponse.success(AccountingErrorCode.OK_SAVED, "Payment request created.", svc.createPaymentRequest(req));
    }

    @POST @Path("/payment-requests/{id}/submit") @RequirePermission("accounting:request:create")
    public ApiResponse<PaymentRequestDto> submitRequest(@PathParam("id") UUID id) {
        return ApiResponse.success(AccountingErrorCode.OK_SAVED, "Payment request submitted.", svc.submitPaymentRequest(id));
    }

    @POST @Path("/payment-requests/{id}/decide") @RequirePermission("accounting:request:approve")
    public ApiResponse<PaymentRequestDto> decideRequest(@PathParam("id") UUID id, DecisionReq req) {
        return ApiResponse.success(AccountingErrorCode.OK_DECIDED, "Payment request decided.", svc.decidePaymentRequest(id, req));
    }

    @PUT @Path("/payment-requests/{id}/rpt") @RequirePermission("accounting:rpt:manage")
    public ApiResponse<PaymentRequestDto> updateRpt(@PathParam("id") UUID id, RptResolutionReq req) {
        return ApiResponse.success(AccountingErrorCode.OK_SAVED, "RPT resolution updated.", svc.updateRptResolution(id, req));
    }

    @GET @Path("/vouchers") @RequirePermission("accounting:voucher:read")
    public ApiResponse<PageResult<CashVoucherDto>> listVouchers(
            @QueryParam("status") String status,
            @QueryParam("page") @DefaultValue("0") int page, @QueryParam("size") Integer size) {
        return ApiResponse.success(AccountingErrorCode.OK_LIST, "Vouchers listed.",
                svc.listVouchers(status, AccountingSupport.page(page), AccountingSupport.size(size)));
    }

    @POST @Path("/vouchers") @RequirePermission("accounting:voucher:create")
    public ApiResponse<CashVoucherDto> createVoucher(CashVoucherReq req) {
        return ApiResponse.success(AccountingErrorCode.OK_SAVED, "Voucher created.", svc.createVoucher(req));
    }

    @POST @Path("/vouchers/{id}/decide") @RequirePermission("accounting:voucher:approve")
    public ApiResponse<CashVoucherDto> decideVoucher(@PathParam("id") UUID id, DecisionReq req) {
        return ApiResponse.success(AccountingErrorCode.OK_DECIDED, "Voucher decided.", svc.decideVoucher(id, req));
    }

    @POST @Path("/vouchers/{id}/execute") @RequirePermission("accounting:voucher:execute")
    public ApiResponse<CashVoucherDto> executeVoucher(@PathParam("id") UUID id, ExecuteVoucherReq req) {
        return ApiResponse.success(AccountingErrorCode.OK_EXECUTED, "Voucher executed.", svc.executeVoucher(id, req));
    }

    @POST @Path("/vouchers/{id}/reverse") @RequirePermission("accounting:voucher:approve")
    public ApiResponse<CashVoucherDto> reverseVoucher(@PathParam("id") UUID id, ReasonReq req) {
        return ApiResponse.success(AccountingErrorCode.OK_REVERSED, "Voucher reversed.", svc.reverseVoucher(id, req));
    }

    @GET @Path("/fund-transfers") @RequirePermission("accounting:treasury:read")
    public ApiResponse<ListResult<FundTransferDto>> listTransfers() {
        return ApiResponse.success(AccountingErrorCode.OK_LIST, "Transfers listed.", new ListResult<>(svc.listTransfers()));
    }

    @POST @Path("/fund-transfers") @RequirePermission("accounting:treasury:manage")
    public ApiResponse<FundTransferDto> createTransfer(FundTransferReq req) {
        return ApiResponse.success(AccountingErrorCode.OK_EXECUTED, "Fund transfer executed.", svc.createTransfer(req));
    }

    @GET @Path("/advances") @RequirePermission("accounting:advance:read")
    public ApiResponse<PageResult<EmployeeAdvanceDto>> listAdvances(
            @QueryParam("page") @DefaultValue("0") int page, @QueryParam("size") Integer size) {
        return ApiResponse.success(AccountingErrorCode.OK_LIST, "Advances listed.",
                svc.listAdvances(AccountingSupport.page(page), AccountingSupport.size(size)));
    }

    @POST @Path("/advances") @RequirePermission("accounting:advance:create")
    public ApiResponse<EmployeeAdvanceDto> createAdvance(EmployeeAdvanceReq req) {
        return ApiResponse.success(AccountingErrorCode.OK_SAVED, "Advance created.", svc.createAdvance(req));
    }

    @POST @Path("/advances/{id}/decide") @RequirePermission("accounting:advance:approve")
    public ApiResponse<EmployeeAdvanceDto> decideAdvance(@PathParam("id") UUID id, DecisionReq req) {
        return ApiResponse.success(AccountingErrorCode.OK_DECIDED, "Advance decided.", svc.decideAdvance(id, req));
    }

    @POST @Path("/advances/{id}/disburse") @RequirePermission("accounting:voucher:execute")
    public ApiResponse<EmployeeAdvanceDto> disburseAdvance(@PathParam("id") UUID id, DisburseAdvanceReq req) {
        return ApiResponse.success(AccountingErrorCode.OK_EXECUTED, "Advance disbursed.", svc.disburseAdvance(id, req));
    }

    @GET @Path("/expense-claims") @RequirePermission("accounting:claim:read")
    public ApiResponse<PageResult<ExpenseClaimDto>> listClaims(
            @QueryParam("page") @DefaultValue("0") int page, @QueryParam("size") Integer size) {
        return ApiResponse.success(AccountingErrorCode.OK_LIST, "Expense claims listed.",
                svc.listClaims(AccountingSupport.page(page), AccountingSupport.size(size)));
    }

    @POST @Path("/expense-claims") @RequirePermission("accounting:claim:create")
    public ApiResponse<ExpenseClaimDto> createClaim(ExpenseClaimReq req) {
        return ApiResponse.success(AccountingErrorCode.OK_SAVED, "Expense claim created.", svc.createClaim(req));
    }

    @POST @Path("/expense-claims/{id}/settle") @RequirePermission("accounting:claim:approve")
    public ApiResponse<ExpenseClaimDto> settleClaim(@PathParam("id") UUID id, SettleClaimReq req) {
        return ApiResponse.success(AccountingErrorCode.OK_DECIDED, "Expense claim settled.", svc.settleClaim(id, req));
    }
}
