package com.vn9melody.openerp.plugins.accounting.resource;

import com.vn9melody.openerp.plugin.sdk.api.ApiResponse;
import com.vn9melody.openerp.plugin.sdk.runtime.RequirePermission;
import com.vn9melody.openerp.plugins.accounting.api.AccountingErrorCode;
import com.vn9melody.openerp.plugins.accounting.api.AccountingSupport;
import com.vn9melody.openerp.plugins.accounting.dto.AccountingDtos.*;
import com.vn9melody.openerp.plugins.accounting.service.AccountingSetupAndTreasuryService;
import com.vn9melody.openerp.plugins.accounting.service.AccountingStarterPackService;
import io.smallrye.common.annotation.Blocking;
import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import java.util.UUID;

@Blocking
@Path("/api/v1/accounting")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class AccountingWorkspaceResource {

    @Inject AccountingStarterPackService starter;
    @Inject AccountingSetupAndTreasuryService setup;

    @GET @Path("/overview") @RequirePermission("accounting:workspace:read")
    public ApiResponse<AccOverviewDto> overview() {
        return ApiResponse.success(AccountingErrorCode.OK_OVERVIEW, "Accounting overview retrieved.", starter.getOverview());
    }

    @GET @Path("/settings/policy") @RequirePermission("accounting:settings:manage")
    public ApiResponse<AccPolicyDto> getPolicy() {
        return ApiResponse.success(AccountingErrorCode.OK_POLICY, "Policy retrieved.", starter.getPolicy());
    }

    @PUT @Path("/settings/policy") @RequirePermission("accounting:settings:manage")
    public ApiResponse<AccPolicyDto> savePolicy(AccPolicyDto req) {
        return ApiResponse.success(AccountingErrorCode.OK_POLICY, "Policy updated.", starter.savePolicy(req));
    }

    @POST @Path("/settings/mode/upgrade") @RequirePermission("accounting:settings:manage")
    public ApiResponse<RetroactiveJobDto> upgradeMode(ModeUpgradeReq req) {
        return ApiResponse.success(AccountingErrorCode.OK_MODE_UPGRADED, "Mode upgraded.", starter.upgradeMode(req));
    }

    @GET @Path("/settings/readiness") @RequirePermission("accounting:settings:manage")
    public ApiResponse<AccReadinessDto> readiness() {
        return ApiResponse.success(AccountingErrorCode.OK_READINESS, "Readiness retrieved.", starter.getReadiness());
    }

    @POST @Path("/settings/bootstrap-defaults") @RequirePermission("accounting:settings:manage")
    public ApiResponse<BootstrapResultDto> bootstrapDefaults() {
        return ApiResponse.success(AccountingErrorCode.OK_BOOTSTRAPPED, "Defaults bootstrapped.", starter.bootstrapDefaults());
    }

    @POST @Path("/settings/demo-data/seed") @RequirePermission("accounting:settings:manage")
    public ApiResponse<DemoDataResultDto> seedDemo() {
        return ApiResponse.success(AccountingErrorCode.OK_DEMO_SEEDED, "Demo data seeded.", starter.seedDemoData());
    }

    @POST @Path("/settings/demo-data/reset") @RequirePermission("accounting:settings:manage")
    public ApiResponse<DemoDataResultDto> resetDemo(DemoResetReq req) {
        return ApiResponse.success(AccountingErrorCode.OK_DEMO_RESET, "Demo data reset.", starter.resetDemoData(req));
    }

    @GET @Path("/accounts") @RequirePermission("accounting:coa:read")
    public ApiResponse<ListResult<AccountDto>> listAccounts(@QueryParam("q") String q) {
        return ApiResponse.success(AccountingErrorCode.OK_LIST, "COA listed.", new ListResult<>(setup.listAccounts(q)));
    }

    @POST @Path("/accounts") @RequirePermission("accounting:coa:manage")
    public ApiResponse<AccountDto> createAccount(AccountReq req) {
        return ApiResponse.success(AccountingErrorCode.OK_SAVED, "Account created.", setup.createAccount(req));
    }

    @POST @Path("/accounts/{id}/decide") @RequirePermission("accounting:coa:approve")
    public ApiResponse<AccountDto> decideAccount(@PathParam("id") UUID id, DecisionReq req) {
        return ApiResponse.success(AccountingErrorCode.OK_DECIDED, "Account decided.", setup.decideAccount(id, req));
    }

    @GET @Path("/categories") @RequirePermission("accounting:workspace:read")
    public ApiResponse<ListResult<CashflowCategoryDto>> listCategories() {
        return ApiResponse.success(AccountingErrorCode.OK_LIST, "Categories listed.", new ListResult<>(setup.listCategories()));
    }

    @GET @Path("/cash-accounts") @RequirePermission("accounting:treasury:read")
    public ApiResponse<PageResult<CashAccountDto>> listCashAccounts(
            @QueryParam("type") String type, @QueryParam("page") @DefaultValue("0") int page,
            @QueryParam("size") Integer size) {
        return ApiResponse.success(AccountingErrorCode.OK_LIST, "Cash accounts listed.",
                setup.listCashAccounts(type, AccountingSupport.page(page), AccountingSupport.size(size)));
    }

    @POST @Path("/cash-accounts") @RequirePermission("accounting:treasury:manage")
    public ApiResponse<CashAccountDto> createCashAccount(CashAccountReq req) {
        return ApiResponse.success(AccountingErrorCode.OK_SAVED, "Cash account created.", setup.createCashAccount(req));
    }

    @GET @Path("/fiscal-periods") @RequirePermission("accounting:period:read")
    public ApiResponse<ListResult<FiscalPeriodDto>> listPeriods() {
        return ApiResponse.success(AccountingErrorCode.OK_LIST, "Fiscal periods listed.", new ListResult<>(setup.listPeriods()));
    }

    @POST @Path("/fiscal-periods/init-year") @RequirePermission("accounting:period:manage")
    public ApiResponse<ListResult<FiscalPeriodDto>> initYear(InitYearReq req) {
        return ApiResponse.success(AccountingErrorCode.OK_SAVED, "Fiscal year initialized.", new ListResult<>(setup.initFiscalYear(req)));
    }

    @POST @Path("/fiscal-periods/{id}/lock") @RequirePermission("accounting:period:manage")
    public ApiResponse<FiscalPeriodDto> lockPeriod(@PathParam("id") UUID id, LockPeriodReq req) {
        return ApiResponse.success(AccountingErrorCode.OK_DECIDED, "Fiscal period updated.", setup.lockPeriod(id, req));
    }

    @POST @Path("/fiscal-periods/{id}/request-unlock") @RequirePermission("accounting:period:manage")
    public ApiResponse<FiscalPeriodDto> requestUnlock(@PathParam("id") UUID id, ReasonReq req) {
        return ApiResponse.success(AccountingErrorCode.OK_SAVED, "Unlock requested.", setup.requestUnlock(id, req));
    }

    @POST @Path("/fiscal-periods/{id}/decide-unlock") @RequirePermission("accounting:period:approve")
    public ApiResponse<FiscalPeriodDto> decideUnlock(@PathParam("id") UUID id, DecisionReq req) {
        return ApiResponse.success(AccountingErrorCode.OK_DECIDED, "Unlock decided.", setup.decideUnlock(id, req));
    }

    @GET @Path("/opening-balances") @RequirePermission("accounting:gl:read")
    public ApiResponse<OpeningBalanceDto> getOpening() {
        return ApiResponse.success(AccountingErrorCode.OK_GET, "Opening balance retrieved.", setup.getOpeningBalance());
    }

    @PUT @Path("/opening-balances") @RequirePermission("accounting:gl:manage")
    public ApiResponse<OpeningBalanceDto> saveOpening(OpeningBalanceReq req) {
        return ApiResponse.success(AccountingErrorCode.OK_SAVED, "Opening balance saved.", setup.saveOpeningBalance(req));
    }

    @POST @Path("/opening-balances/post") @RequirePermission("accounting:gl:manage")
    public ApiResponse<OpeningBalanceDto> postOpening() {
        return ApiResponse.success(AccountingErrorCode.OK_POSTED, "Opening balance posted.", setup.postOpeningBalance());
    }

    @GET @Path("/audit/{entityType}/{entityId}") @RequirePermission("accounting:audit:read")
    public ApiResponse<AuditBundleDto> audit(@PathParam("entityType") String entityType, @PathParam("entityId") UUID entityId) {
        return ApiResponse.success(AccountingErrorCode.OK_AUDIT, "Audit trail retrieved.", starter.getAudit(entityType, entityId));
    }

    @GET @Path("/forms/{entityType}/schema") @RequirePermission("accounting:workspace:read")
    public ApiResponse<FormSchemaDto> formSchema(@PathParam("entityType") String entityType, @QueryParam("branch_id") UUID branchId) {
        return ApiResponse.success(AccountingErrorCode.OK_GET, "Form schema resolved.", starter.getFormSchema(entityType, branchId));
    }

    @POST @Path("/documents/{entityType}/{entityId}/render") @RequirePermission("accounting:doc:output")
    public ApiResponse<DocRenderDto> renderDoc(@PathParam("entityType") String entityType,
                                               @PathParam("entityId") UUID entityId,
                                               @QueryParam("format") String format,
                                               @QueryParam("template_code") String templateCode) {
        return ApiResponse.success(AccountingErrorCode.OK_DOC_OUTPUT, "Document rendered.", starter.renderDocument(entityType, entityId, format, templateCode));
    }

    @GET @Path("/documents/{entityType}/{entityId}/history") @RequirePermission("accounting:doc:output")
    public ApiResponse<ListResult<DocHistoryItemDto>> docHistory(@PathParam("entityType") String entityType,
                                                                 @PathParam("entityId") UUID entityId) {
        return ApiResponse.success(AccountingErrorCode.OK_LIST, "Document history listed.",
                new ListResult<>(starter.getDocumentHistory(entityType, entityId)));
    }

    @POST @Path("/documents/{entityType}/{entityId}/email") @RequirePermission("accounting:doc:output")
    public ApiResponse<DocEmailResultDto> emailDoc(@PathParam("entityType") String entityType,
                                                   @PathParam("entityId") UUID entityId,
                                                   DocEmailReq req) {
        return ApiResponse.success(AccountingErrorCode.OK_DOC_OUTPUT, "Document email queued.", starter.emailDocument(entityType, entityId, req));
    }
}
