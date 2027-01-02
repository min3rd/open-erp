package com.vn9melody.openerp.plugins.accounting.resource;

import com.vn9melody.openerp.plugin.sdk.api.ApiResponse;
import com.vn9melody.openerp.plugin.sdk.runtime.RequirePermission;
import com.vn9melody.openerp.plugins.accounting.api.AccountingErrorCode;
import com.vn9melody.openerp.plugins.accounting.api.AccountingSupport;
import com.vn9melody.openerp.plugins.accounting.dto.AccountingDtos.*;
import com.vn9melody.openerp.plugins.accounting.service.AccountingBankAndArApService;
import io.smallrye.common.annotation.Blocking;
import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import java.util.UUID;

@Blocking
@Path("/api/v1/accounting")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class AccountingBankArApResource {

    @Inject AccountingBankAndArApService svc;

    @POST @Path("/bank-statements/import") @RequirePermission("accounting:bank:manage")
    public ApiResponse<BankImportResultDto> importStatements(BankImportReq req) {
        return ApiResponse.success(AccountingErrorCode.OK_IMPORTED, "Bank statement imported.", svc.importStatements(req));
    }

    @GET @Path("/bank-statements/lines") @RequirePermission("accounting:bank:read")
    public ApiResponse<PageResult<BankLineDto>> listLines(
            @QueryParam("status") String status,
            @QueryParam("page") @DefaultValue("0") int page, @QueryParam("size") Integer size) {
        return ApiResponse.success(AccountingErrorCode.OK_LIST, "Bank lines listed.",
                svc.listBankLines(status, AccountingSupport.page(page), AccountingSupport.size(size)));
    }

    @GET @Path("/bank-statements/lines/{id}/candidates") @RequirePermission("accounting:bank:read")
    public ApiResponse<ListResult<BankMatchCandidateDto>> candidates(@PathParam("id") UUID id) {
        return ApiResponse.success(AccountingErrorCode.OK_LIST, "Candidates listed.", new ListResult<>(svc.findCandidates(id)));
    }

    @POST @Path("/bank-statements/lines/{id}/match") @RequirePermission("accounting:bank:manage")
    public ApiResponse<BankLineDto> match(@PathParam("id") UUID id, BankMatchReq req) {
        return ApiResponse.success(AccountingErrorCode.OK_MATCHED, "Bank line matched.", svc.matchLine(id, req));
    }

    @POST @Path("/bank-statements/lines/{id}/quick-create") @RequirePermission("accounting:bank:manage")
    public ApiResponse<BankLineDto> quickCreate(@PathParam("id") UUID id, BankQuickCreateReq req) {
        return ApiResponse.success(AccountingErrorCode.OK_MATCHED, "Bank entry created and matched.", svc.quickCreateRuleMatch(id, req));
    }

    @POST @Path("/fx-revaluations/post") @RequirePermission("accounting:gl:manage")
    public ApiResponse<FxRevalDto> fxReval(FxRevalReq req) {
        return ApiResponse.success(AccountingErrorCode.OK_POSTED, "FX revaluation posted.", svc.runFxRevaluation(req));
    }

    @GET @Path("/open-items") @RequirePermission("accounting:arap:read")
    public ApiResponse<PageResult<OpenItemDto>> listOpenItems(
            @QueryParam("type") String type,
            @QueryParam("page") @DefaultValue("0") int page, @QueryParam("size") Integer size) {
        return ApiResponse.success(AccountingErrorCode.OK_LIST, "Open items listed.",
                svc.listOpenItems(type, AccountingSupport.page(page), AccountingSupport.size(size)));
    }

    @POST @Path("/open-items") @RequirePermission("accounting:arap:manage")
    public ApiResponse<OpenItemDto> createOpenItem(OpenItemReq req) {
        return ApiResponse.success(AccountingErrorCode.OK_SAVED, "Open item created.", svc.createOpenItem(req));
    }

    @GET @Path("/open-items/aging") @RequirePermission("accounting:arap:read")
    public ApiResponse<AgingSummaryDto> aging(@QueryParam("type") String type) {
        return ApiResponse.success(AccountingErrorCode.OK_GET, "Aging retrieved.", svc.getAging(type));
    }

    @POST @Path("/allocations") @RequirePermission("accounting:arap:manage")
    public ApiResponse<OpenItemDto> allocate(AllocationReq req) {
        return ApiResponse.success(AccountingErrorCode.OK_ALLOCATED, "Allocation posted.", svc.allocate(req));
    }

    @GET @Path("/offsets") @RequirePermission("accounting:arap:read")
    public ApiResponse<ListResult<OffsetDto>> listOffsets() {
        return ApiResponse.success(AccountingErrorCode.OK_LIST, "Offsets listed.", new ListResult<>(svc.listOffsets()));
    }

    @POST @Path("/offsets") @RequirePermission("accounting:arap:manage")
    public ApiResponse<OffsetDto> createOffset(OffsetReq req) {
        return ApiResponse.success(AccountingErrorCode.OK_SAVED, "Offset created.", svc.createOffset(req));
    }

    @POST @Path("/offsets/{id}/decide") @RequirePermission("accounting:arap:approve")
    public ApiResponse<OffsetDto> decideOffset(@PathParam("id") UUID id, DecisionReq req) {
        return ApiResponse.success(AccountingErrorCode.OK_DECIDED, "Offset decided.", svc.decideOffset(id, req));
    }

    @GET @Path("/payment-runs") @RequirePermission("accounting:paymentrun:read")
    public ApiResponse<ListResult<PaymentRunDto>> listPaymentRuns() {
        return ApiResponse.success(AccountingErrorCode.OK_LIST, "Payment runs listed.", new ListResult<>(svc.listPaymentRuns()));
    }

    @POST @Path("/payment-runs") @RequirePermission("accounting:paymentrun:manage")
    public ApiResponse<PaymentRunDto> createPaymentRun(PaymentRunReq req) {
        return ApiResponse.success(AccountingErrorCode.OK_SAVED, "Payment run created.", svc.createPaymentRun(req));
    }

    @GET @Path("/payment-runs/{id}/export-bank") @RequirePermission("accounting:paymentrun:read")
    public ApiResponse<BankExportDto> exportBank(@PathParam("id") UUID id) {
        return ApiResponse.success(AccountingErrorCode.OK_EXPORTED, "Payment run exported.", svc.exportPaymentRun(id));
    }
}
