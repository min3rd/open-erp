package com.vn9melody.openerp.plugins.accounting.resource;

import com.vn9melody.openerp.plugin.sdk.api.ApiResponse;
import com.vn9melody.openerp.plugin.sdk.runtime.RequirePermission;
import com.vn9melody.openerp.plugins.accounting.api.AccountingErrorCode;
import com.vn9melody.openerp.plugins.accounting.api.AccountingSupport;
import com.vn9melody.openerp.plugins.accounting.dto.AccountingDtos.*;
import com.vn9melody.openerp.plugins.accounting.service.AccountingGlAssetVatClosingService;
import io.smallrye.common.annotation.Blocking;
import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import java.util.UUID;

@Blocking
@Path("/api/v1/accounting")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class AccountingGlTaxResource {

    @Inject AccountingGlAssetVatClosingService svc;

    @GET @Path("/posting-rules") @RequirePermission("accounting:matrix:read")
    public ApiResponse<ListResult<PostingRuleDto>> listRules() {
        return ApiResponse.success(AccountingErrorCode.OK_LIST, "Posting rules listed.", new ListResult<>(svc.listPostingRules()));
    }

    @PUT @Path("/posting-rules/{id}") @RequirePermission("accounting:matrix:manage")
    public ApiResponse<PostingRuleDto> updateRule(@PathParam("id") UUID id, PostingRuleUpdateReq req) {
        return ApiResponse.success(AccountingErrorCode.OK_SAVED, "Posting rule updated.", svc.updatePostingRule(id, req));
    }

    @POST @Path("/posting-rules/{id}/decide") @RequirePermission("accounting:matrix:approve")
    public ApiResponse<PostingRuleDto> decideRule(@PathParam("id") UUID id, DecisionReq req) {
        return ApiResponse.success(AccountingErrorCode.OK_DECIDED, "Posting rule decided.", svc.decidePostingRule(id, req));
    }

    @GET @Path("/inbox-events") @RequirePermission("accounting:matrix:read")
    public ApiResponse<ListResult<InboxEventDto>> listInbox() {
        return ApiResponse.success(AccountingErrorCode.OK_LIST, "Inbox events listed.", new ListResult<>(svc.listInboxEvents()));
    }

    @GET @Path("/journals") @RequirePermission("accounting:gl:read")
    public ApiResponse<PageResult<JournalEntryDto>> listJournals(
            @QueryParam("page") @DefaultValue("0") int page, @QueryParam("size") Integer size) {
        return ApiResponse.success(AccountingErrorCode.OK_LIST, "Journals listed.",
                svc.listJournals(AccountingSupport.page(page), AccountingSupport.size(size)));
    }

    @POST @Path("/journals") @RequirePermission("accounting:gl:create")
    public ApiResponse<JournalEntryDto> createJournal(JournalEntryReq req) {
        return ApiResponse.success(AccountingErrorCode.OK_SAVED, "Journal created.", svc.createJournal(req));
    }

    @POST @Path("/journals/{id}/decide") @RequirePermission("accounting:gl:approve")
    public ApiResponse<JournalEntryDto> decideJournal(@PathParam("id") UUID id, DecisionReq req) {
        return ApiResponse.success(AccountingErrorCode.OK_DECIDED, "Journal decided.", svc.decideJournal(id, req));
    }

    @POST @Path("/journals/{id}/reverse") @RequirePermission("accounting:gl:approve")
    public ApiResponse<JournalEntryDto> reverseJournal(@PathParam("id") UUID id, ReasonReq req) {
        return ApiResponse.success(AccountingErrorCode.OK_REVERSED, "Journal reversed.", svc.reverseJournal(id, req));
    }

    @GET @Path("/ledgers/trial-balance") @RequirePermission("accounting:gl:read")
    public ApiResponse<ListResult<TrialBalanceRowDto>> trialBalance(@QueryParam("period_key") String periodKey) {
        return ApiResponse.success(AccountingErrorCode.OK_GET, "Trial balance retrieved.", new ListResult<>(svc.getTrialBalance(periodKey)));
    }

    @GET @Path("/reports/pnl") @RequirePermission("accounting:gl:read")
    public ApiResponse<PnlReportDto> pnl(@QueryParam("period_key") String periodKey) {
        return ApiResponse.success(AccountingErrorCode.OK_GET, "P&L retrieved.", svc.getPnl(periodKey));
    }

    @POST @Path("/cost-allocations/post") @RequirePermission("accounting:cost:manage")
    public ApiResponse<CostAllocDto> postCost(CostAllocReq req) {
        return ApiResponse.success(AccountingErrorCode.OK_POSTED, "Cost allocation 154 posted.", svc.postCostAllocation154(req));
    }

    @GET @Path("/fixed-assets") @RequirePermission("accounting:asset:read")
    public ApiResponse<PageResult<FixedAssetDto>> listAssets(
            @QueryParam("page") @DefaultValue("0") int page, @QueryParam("size") Integer size) {
        return ApiResponse.success(AccountingErrorCode.OK_LIST, "Assets listed.",
                svc.listAssets(AccountingSupport.page(page), AccountingSupport.size(size)));
    }

    @POST @Path("/fixed-assets") @RequirePermission("accounting:asset:manage")
    public ApiResponse<FixedAssetDto> createAsset(FixedAssetReq req) {
        return ApiResponse.success(AccountingErrorCode.OK_SAVED, "Asset created.", svc.createAsset(req));
    }

    @POST @Path("/fixed-assets/{id}/events") @RequirePermission("accounting:asset:manage")
    public ApiResponse<FixedAssetDto> assetEvent(@PathParam("id") UUID id, AssetEventReq req) {
        return ApiResponse.success(AccountingErrorCode.OK_SAVED, "Asset event recorded.", svc.recordAssetEvent(id, req));
    }

    @POST @Path("/depreciations/post") @RequirePermission("accounting:asset:approve")
    public ApiResponse<DepreciationRunDto> postDepr(PeriodKeyReq req) {
        return ApiResponse.success(AccountingErrorCode.OK_POSTED, "Depreciation posted.", svc.postDepreciation(req));
    }

    @GET @Path("/vat-invoices") @RequirePermission("accounting:vat:read")
    public ApiResponse<PageResult<VatInvoiceDto>> listVat(
            @QueryParam("page") @DefaultValue("0") int page, @QueryParam("size") Integer size) {
        return ApiResponse.success(AccountingErrorCode.OK_LIST, "VAT invoices listed.",
                svc.listVatInvoices(AccountingSupport.page(page), AccountingSupport.size(size)));
    }

    @POST @Path("/vat-invoices") @RequirePermission("accounting:vat:manage")
    public ApiResponse<VatInvoiceDto> createVat(VatInvoiceReq req) {
        return ApiResponse.success(AccountingErrorCode.OK_SAVED, "VAT invoice created.", svc.createVatInvoice(req));
    }

    @POST @Path("/vat-deductions/post") @RequirePermission("accounting:vat:manage")
    public ApiResponse<VatDeductionDto> postVatDeduct(PeriodKeyReq req) {
        return ApiResponse.success(AccountingErrorCode.OK_POSTED, "VAT deduction posted.", svc.postVatDeduction(req));
    }

    @GET @Path("/closing/{periodKey}/checklist") @RequirePermission("accounting:closing:manage")
    public ApiResponse<ClosingChecklistDto> checklist(@PathParam("periodKey") String periodKey) {
        return ApiResponse.success(AccountingErrorCode.OK_GET, "Closing checklist retrieved.", svc.getClosingChecklist(periodKey));
    }

    @POST @Path("/closing/{periodKey}/provisions") @RequirePermission("accounting:closing:manage")
    public ApiResponse<ProvisionDto> provision(@PathParam("periodKey") String periodKey, ProvisionReq req) {
        return ApiResponse.success(AccountingErrorCode.OK_POSTED, "Provision posted.", svc.postProvision(periodKey, req));
    }

    @POST @Path("/closing/{periodKey}/cit-tax") @RequirePermission("accounting:closing:manage")
    public ApiResponse<CitDto> cit(@PathParam("periodKey") String periodKey, CitReq req) {
        return ApiResponse.success(AccountingErrorCode.OK_POSTED, "CIT tax posted.", svc.postCitTax(periodKey, req));
    }

    @POST @Path("/closing/{periodKey}/close-911") @RequirePermission("accounting:closing:manage")
    public ApiResponse<ClosingChecklistDto> close911(@PathParam("periodKey") String periodKey) {
        return ApiResponse.success(AccountingErrorCode.OK_POSTED, "Period 911 closed.", svc.closePeriod911(periodKey));
    }
}
