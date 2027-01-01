package com.vn9melody.openerp.plugins.purchasing.resource;

import com.vn9melody.openerp.plugin.sdk.api.ApiResponse;
import com.vn9melody.openerp.plugin.sdk.api.ListData;
import com.vn9melody.openerp.plugin.sdk.api.PagedData;
import com.vn9melody.openerp.plugin.sdk.runtime.RequirePermission;
import com.vn9melody.openerp.plugins.crm.api.CrmBackToBackDemandApi;
import com.vn9melody.openerp.plugins.inventory.api.InventoryPurchasingApi;
import com.vn9melody.openerp.plugins.purchasing.api.PurchasingErrorCode;
import com.vn9melody.openerp.plugins.purchasing.api.PurchasingSupport;
import com.vn9melody.openerp.plugins.purchasing.dto.PurchasingDtos.*;
import com.vn9melody.openerp.plugins.purchasing.service.PurchasingBudgetAndPrService;
import com.vn9melody.openerp.plugins.purchasing.service.PurchasingRfqAndOrderService;
import io.smallrye.common.annotation.Blocking;
import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import java.util.List;
import java.util.UUID;

@Blocking
@Path("/api/v1/purchasing")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class PurchasingSourcingResource {

    @Inject PurchasingBudgetAndPrService budgetPr;
    @Inject PurchasingRfqAndOrderService rfqOrder;

    // ---------------- Budgets ----------------
    @GET @Path("/budgets") @RequirePermission("purchasing:budget:read")
    public ApiResponse<PagedData<BudgetDto>> listBudgets(
            @QueryParam("department_id") String deptId, @QueryParam("period_key") String periodKey,
            @QueryParam("page") int page, @QueryParam("size") Integer size) {
        var r = budgetPr.listBudgets(PurchasingSupport.parseUuid(deptId, "department_id"), periodKey, page, size);
        return ApiResponse.successPaged(PurchasingErrorCode.OK_BUDGET_LIST,
                "Budgets retrieved.", r.items(), r.page(), r.size(), r.totalItems());
    }

    @POST @Path("/budgets") @RequirePermission("purchasing:budget:manage")
    public ApiResponse<BudgetDto> createBudget(BudgetReq req) {
        return ApiResponse.success(PurchasingErrorCode.OK_BUDGET_CREATED,
                "Budget created.", budgetPr.createBudget(req));
    }

    @POST @Path("/budgets/{id}/adjust") @RequirePermission("purchasing:budget:manage")
    public ApiResponse<BudgetDto> adjustBudget(@PathParam("id") UUID id, BudgetAdjustReq req) {
        return ApiResponse.success(PurchasingErrorCode.OK_BUDGET_ADJUSTED,
                "Budget adjusted.", budgetPr.adjustBudget(id, req));
    }

    @GET @Path("/budgets/{id}/ledger") @RequirePermission("purchasing:budget:read")
    public ApiResponse<PagedData<BudgetLedgerDto>> budgetLedger(
            @PathParam("id") UUID id, @QueryParam("page") int page, @QueryParam("size") Integer size) {
        var r = budgetPr.listBudgetLedger(id, page, size);
        return ApiResponse.successPaged(PurchasingErrorCode.OK_BUDGET_LEDGER,
                "Budget ledger retrieved.", r.items(), r.page(), r.size(), r.totalItems());
    }

    // ---------------- PR ----------------
    @GET @Path("/requisitions") @RequirePermission("purchasing:pr:read")
    public ApiResponse<PagedData<PrDto>> listPrs(
            @QueryParam("status") String status, @QueryParam("department_id") String deptId,
            @QueryParam("page") int page, @QueryParam("size") Integer size) {
        var r = budgetPr.listPrs(status, PurchasingSupport.parseUuid(deptId, "department_id"), page, size);
        return ApiResponse.successPaged(PurchasingErrorCode.OK_PR_LIST,
                "Requisitions retrieved.", r.items(), r.page(), r.size(), r.totalItems());
    }

    @POST @Path("/requisitions") @RequirePermission("purchasing:pr:create")
    public ApiResponse<PrDto> createPr(PrReq req) {
        return ApiResponse.success(PurchasingErrorCode.OK_PR_SAVED,
                "Requisition created.", budgetPr.createPr(req));
    }

    @GET @Path("/requisitions/reorder-suggestions") @RequirePermission("purchasing:pr:create")
    public ApiResponse<PagedData<InventoryPurchasingApi.BelowMinSkuItem>> reorderSuggestions(
            @QueryParam("warehouse_id") String whId, @QueryParam("page") int page, @QueryParam("size") Integer size) {
        var r = budgetPr.listReorderSuggestions(PurchasingSupport.parseUuid(whId, "warehouse_id"), page, size);
        return ApiResponse.successPaged(PurchasingErrorCode.OK_REORDER_LIST,
                "Reorder suggestions retrieved.", r.items(), r.page(), r.size(), r.totalItems());
    }

    @GET @Path("/requisitions/crm-demands") @RequirePermission("purchasing:pr:create")
    public ApiResponse<PagedData<CrmBackToBackDemandApi.PendingPurchaseDemand>> crmDemands(
            @QueryParam("page") int page, @QueryParam("size") Integer size) {
        var r = budgetPr.listCrmDemands(page, size);
        return ApiResponse.successPaged(PurchasingErrorCode.OK_CRM_DEMAND_LIST,
                "CRM back-to-back demands retrieved.", r.items(), r.page(), r.size(), r.totalItems());
    }

    @GET @Path("/requisitions/{id}") @RequirePermission("purchasing:pr:read")
    public ApiResponse<PrDto> getPr(@PathParam("id") UUID id) {
        return ApiResponse.success(PurchasingErrorCode.OK_PR_LIST,
                "Requisition retrieved.", budgetPr.getPr(id));
    }

    @POST @Path("/requisitions/{id}/submit") @RequirePermission("purchasing:pr:create")
    public ApiResponse<PrDto> submitPr(@PathParam("id") UUID id) {
        return ApiResponse.success(PurchasingErrorCode.OK_PR_SUBMITTED,
                "Requisition submitted.", budgetPr.submitPr(id));
    }

    @POST @Path("/requisitions/{id}/decide") @RequirePermission("purchasing:pr:approve")
    public ApiResponse<PrDto> decidePr(@PathParam("id") UUID id, DecisionReq req) {
        return ApiResponse.success(PurchasingErrorCode.OK_PR_DECIDED,
                "Requisition decided.", budgetPr.decidePr(id, req));
    }

    @POST @Path("/requisitions/{id}/cancel") @RequirePermission("purchasing:pr:create")
    public ApiResponse<PrDto> cancelPr(@PathParam("id") UUID id, BlacklistReq req) {
        return ApiResponse.success(PurchasingErrorCode.OK_PR_CANCELLED,
                "Requisition cancelled.", budgetPr.cancelPr(id, req == null ? "Cancelled" : req.reason()));
    }

    @POST @Path("/requisitions/consolidate") @RequirePermission("purchasing:rfq:manage")
    public ApiResponse<ConsolidateResultDto> consolidate(ConsolidateReq req) {
        return ApiResponse.success(PurchasingErrorCode.OK_PR_CONSOLIDATED,
                "Requisitions consolidated.", budgetPr.consolidatePrs(req));
    }

    // ---------------- RFQ ----------------
    @GET @Path("/rfqs") @RequirePermission("purchasing:rfq:read")
    public ApiResponse<PagedData<RfqDto>> listRfqs(
            @QueryParam("status") String status, @QueryParam("page") int page, @QueryParam("size") Integer size) {
        var r = rfqOrder.listRfqs(status, page, size);
        return ApiResponse.successPaged(PurchasingErrorCode.OK_RFQ_LIST,
                "RFQs retrieved.", r.items(), r.page(), r.size(), r.totalItems());
    }

    @POST @Path("/rfqs") @RequirePermission("purchasing:rfq:manage")
    public ApiResponse<RfqDto> createRfq(RfqReq req) {
        return ApiResponse.success(PurchasingErrorCode.OK_RFQ_SAVED,
                "RFQ created.", rfqOrder.createRfq(req));
    }

    @GET @Path("/rfqs/{id}") @RequirePermission("purchasing:rfq:read")
    public ApiResponse<RfqDto> getRfq(@PathParam("id") UUID id) {
        return ApiResponse.success(PurchasingErrorCode.OK_RFQ_LIST,
                "RFQ retrieved.", rfqOrder.getRfq(id));
    }

    @POST @Path("/rfqs/{id}/send-invitations") @RequirePermission("purchasing:rfq:manage")
    public ApiResponse<RfqDto> sendInvitations(@PathParam("id") UUID id) {
        return ApiResponse.success(PurchasingErrorCode.OK_RFQ_INVITATIONS_SENT,
                "RFQ invitations sent.", rfqOrder.sendInvitations(id));
    }

    @POST @Path("/rfqs/{id}/quotations") @RequirePermission("purchasing:rfq:manage")
    public ApiResponse<BidMatrixDto> enterQuotation(@PathParam("id") UUID id, QuotationReq req) {
        return ApiResponse.success(PurchasingErrorCode.OK_QUOTATION_SAVED,
                "Quotation saved.", rfqOrder.enterQuotation(id, req));
    }

    @GET @Path("/rfqs/{id}/comparison") @RequirePermission("purchasing:rfq:read")
    public ApiResponse<BidMatrixDto> comparison(@PathParam("id") UUID id) {
        return ApiResponse.success(PurchasingErrorCode.OK_BID_MATRIX,
                "Bid comparison retrieved.", rfqOrder.getBidMatrix(id));
    }

    @POST @Path("/rfqs/{id}/award") @RequirePermission("purchasing:rfq:manage")
    public ApiResponse<RfqDto> award(@PathParam("id") UUID id, AwardReq req) {
        return ApiResponse.success(PurchasingErrorCode.OK_RFQ_AWARD_SUBMITTED,
                "Award submitted.", rfqOrder.submitAward(id, req));
    }

    @POST @Path("/rfqs/{id}/award/decide") @RequirePermission("purchasing:rfq:approve")
    public ApiResponse<RfqDto> decideAward(@PathParam("id") UUID id, DecisionReq req) {
        return ApiResponse.success(PurchasingErrorCode.OK_RFQ_AWARD_DECIDED,
                "Award decided.", rfqOrder.decideAward(id, req));
    }

    @POST @Path("/rfqs/{id}/requote") @RequirePermission("purchasing:rfq:manage")
    public ApiResponse<RfqDto> requote(@PathParam("id") UUID id, RequoteReq req) {
        return ApiResponse.success(PurchasingErrorCode.OK_RFQ_BAFO_ISSUED,
                "BAFO round issued.", rfqOrder.requoteBafo(id, req));
    }

    // ---------------- Blanket & PO ----------------
    @GET @Path("/blanket-orders") @RequirePermission("purchasing:po:read")
    public ApiResponse<PagedData<BlanketDto>> listBlankets(
            @QueryParam("page") int page, @QueryParam("size") Integer size) {
        var r = rfqOrder.listBlankets(page, size);
        return ApiResponse.successPaged(PurchasingErrorCode.OK_BLANKET_LIST,
                "Blanket orders retrieved.", r.items(), r.page(), r.size(), r.totalItems());
    }

    @POST @Path("/blanket-orders") @RequirePermission("purchasing:po:manage")
    public ApiResponse<BlanketDto> createBlanket(BlanketReq req) {
        return ApiResponse.success(PurchasingErrorCode.OK_BLANKET_SAVED,
                "Blanket order created.", rfqOrder.createBlanket(req));
    }

    @POST @Path("/blanket-orders/{id}/release-po") @RequirePermission("purchasing:po:manage")
    public ApiResponse<PoDto> releasePo(@PathParam("id") UUID id, PoReq req) {
        return ApiResponse.success(PurchasingErrorCode.OK_RELEASE_PO_CREATED,
                "Release PO created.", rfqOrder.createReleasePo(id, req));
    }

    @POST @Path("/blanket-orders/{id}/close") @RequirePermission("purchasing:po:approve")
    public ApiResponse<BlanketDto> closeBlanket(@PathParam("id") UUID id) {
        return ApiResponse.success(PurchasingErrorCode.OK_BLANKET_SAVED,
                "Blanket order closed.", rfqOrder.closeBlanket(id));
    }

    @GET @Path("/orders") @RequirePermission("purchasing:po:read")
    public ApiResponse<PagedData<PoDto>> listPos(
            @QueryParam("status") String status, @QueryParam("supplier_id") String supId,
            @QueryParam("page") int page, @QueryParam("size") Integer size) {
        var r = rfqOrder.listPos(status, PurchasingSupport.parseUuid(supId, "supplier_id"), page, size);
        return ApiResponse.successPaged(PurchasingErrorCode.OK_PO_LIST,
                "Purchase orders retrieved.", r.items(), r.page(), r.size(), r.totalItems());
    }

    @POST @Path("/orders") @RequirePermission("purchasing:po:manage")
    public ApiResponse<PoDto> createPo(PoReq req) {
        return ApiResponse.success(PurchasingErrorCode.OK_PO_SAVED,
                "Purchase order created.", rfqOrder.createPo(req));
    }

    @GET @Path("/orders/{id}") @RequirePermission("purchasing:po:read")
    public ApiResponse<PoDto> getPo(@PathParam("id") UUID id) {
        return ApiResponse.success(PurchasingErrorCode.OK_PO_LIST,
                "Purchase order retrieved.", rfqOrder.getPo(id));
    }

    @POST @Path("/orders/{id}/submit") @RequirePermission("purchasing:po:manage")
    public ApiResponse<PoDto> submitPo(@PathParam("id") UUID id) {
        return ApiResponse.success(PurchasingErrorCode.OK_PO_SAVED,
                "Purchase order submitted.", rfqOrder.submitPo(id));
    }

    @POST @Path("/orders/{id}/decide") @RequirePermission("purchasing:po:approve")
    public ApiResponse<PoDto> decidePo(@PathParam("id") UUID id, DecisionReq req) {
        return ApiResponse.success(PurchasingErrorCode.OK_PO_DECIDED,
                "Purchase order decided.", rfqOrder.decidePo(id, req));
    }

    @POST @Path("/orders/{id}/change-order") @RequirePermission("purchasing:po:manage")
    public ApiResponse<PoDto> changeOrder(@PathParam("id") UUID id, PoChangeReq req) {
        return ApiResponse.success(PurchasingErrorCode.OK_PO_CHANGE_ORDER,
                "Change order applied.", rfqOrder.createChangeOrder(id, req));
    }

    @POST @Path("/orders/{id}/close-short") @RequirePermission("purchasing:po:approve")
    public ApiResponse<PoDto> closeShort(@PathParam("id") UUID id, BlacklistReq req) {
        return ApiResponse.success(PurchasingErrorCode.OK_PO_CLOSED_SHORT,
                "Purchase order closed short.", rfqOrder.closeShort(id, req == null ? "Closed short" : req.reason()));
    }

    @GET @Path("/orders/{id}/revisions") @RequirePermission("purchasing:po:read")
    public ApiResponse<ListData<PoRevisionDto>> revisions(@PathParam("id") UUID id) {
        return ApiResponse.successList(PurchasingErrorCode.OK_PO_REVISIONS,
                "PO revisions retrieved.", rfqOrder.listRevisions(id));
    }

    @GET @Path("/orders/{id}/delivery-schedules") @RequirePermission("purchasing:po:read")
    public ApiResponse<ListData<DeliveryScheduleDto>> getSchedules(@PathParam("id") UUID id) {
        return ApiResponse.successList(PurchasingErrorCode.OK_PO_SCHEDULE_SAVED,
                "Delivery schedules retrieved.", rfqOrder.listSchedules(id));
    }

    @PUT @Path("/orders/{id}/delivery-schedules") @RequirePermission("purchasing:po:manage")
    public ApiResponse<ListData<DeliveryScheduleDto>> saveSchedules(@PathParam("id") UUID id, List<DeliveryScheduleDto> items) {
        return ApiResponse.successList(PurchasingErrorCode.OK_PO_SCHEDULE_SAVED,
                "Delivery schedules saved.", rfqOrder.saveSchedules(id, items));
    }
}
