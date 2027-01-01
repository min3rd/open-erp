package com.vn9melody.openerp.plugins.purchasing.resource;

import com.vn9melody.openerp.plugin.sdk.api.ApiResponse;
import com.vn9melody.openerp.plugin.sdk.api.ListData;
import com.vn9melody.openerp.plugin.sdk.api.PagedData;
import com.vn9melody.openerp.plugin.sdk.runtime.RequirePermission;
import com.vn9melody.openerp.plugins.purchasing.api.PurchasingErrorCode;
import com.vn9melody.openerp.plugins.purchasing.api.PurchasingSupport;
import com.vn9melody.openerp.plugins.purchasing.dto.PurchasingDtos.*;
import com.vn9melody.openerp.plugins.purchasing.service.PurchasingSupplierService;
import io.smallrye.common.annotation.Blocking;
import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import java.util.UUID;

@Blocking
@Path("/api/v1/purchasing")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class PurchasingSupplierResource {

    @Inject PurchasingSupplierService service;

    @GET @Path("/suppliers") @RequirePermission("purchasing:supplier:read")
    public ApiResponse<PagedData<SupplierSummaryDto>> listSuppliers(
            @QueryParam("q") String q, @QueryParam("status") String status,
            @QueryParam("group") String group, @QueryParam("page") int page,
            @QueryParam("size") Integer size) {
        var r = service.listSuppliers(q, status, group, page, size);
        return ApiResponse.successPaged(PurchasingErrorCode.OK_SUPPLIER_LIST,
                "Suppliers retrieved.", r.items(), r.page(), r.size(), r.totalItems());
    }

    @POST @Path("/suppliers") @RequirePermission("purchasing:supplier:manage")
    public ApiResponse<SupplierDetailDto> createSupplier(CreateSupplierReq req) {
        return ApiResponse.success(PurchasingErrorCode.OK_SUPPLIER_CREATED,
                "Supplier created.", service.createSupplier(req));
    }

    @GET @Path("/suppliers/{id}") @RequirePermission("purchasing:supplier:read")
    public ApiResponse<SupplierDetailDto> getSupplier(@PathParam("id") UUID id) {
        return ApiResponse.success(PurchasingErrorCode.OK_SUPPLIER_GET,
                "Supplier retrieved.", service.getSupplier(id));
    }

    @POST @Path("/suppliers/{id}/change-requests") @RequirePermission("purchasing:supplier:manage")
    public ApiResponse<ChangeRequestDto> createChangeReq(@PathParam("id") UUID id, CreateChangeReq req) {
        return ApiResponse.success(PurchasingErrorCode.OK_CHANGE_REQUEST_CREATED,
                "Change request submitted.", service.createChangeRequest(id, req));
    }

    @POST @Path("/suppliers/{id}/change-requests/{reqId}/decide") @RequirePermission("purchasing:supplier:approve")
    public ApiResponse<ChangeRequestDto> decideChangeReq(
            @PathParam("id") UUID id, @PathParam("reqId") UUID reqId, DecisionReq req) {
        return ApiResponse.success(PurchasingErrorCode.OK_CHANGE_REQUEST_DECIDED,
                "Change request decided.", service.decideChangeRequest(id, reqId, req));
    }

    @POST @Path("/suppliers/{id}/blacklist") @RequirePermission("purchasing:supplier:blacklist")
    public ApiResponse<SupplierDetailDto> blacklist(@PathParam("id") UUID id, BlacklistReq req) {
        return ApiResponse.success(PurchasingErrorCode.OK_SUPPLIER_BLACKLISTED,
                "Supplier blacklisted.", service.blacklist(id, req));
    }

    @POST @Path("/suppliers/{id}/contacts") @RequirePermission("purchasing:supplier:manage")
    public ApiResponse<ContactDto> addContact(@PathParam("id") UUID id, ContactReq req) {
        return ApiResponse.success(PurchasingErrorCode.OK_CONTACT_SAVED,
                "Contact saved.", service.addContact(id, req));
    }

    @GET @Path("/suppliers/{id}/kyc-documents") @RequirePermission("purchasing:supplier:read")
    public ApiResponse<ListData<KycDocumentDto>> listKyc(@PathParam("id") UUID id) {
        return ApiResponse.successList(PurchasingErrorCode.OK_KYC_SAVED,
                "KYC documents retrieved.", service.listKycDocs(id));
    }

    @POST @Path("/suppliers/{id}/kyc-documents") @RequirePermission("purchasing:supplier:manage")
    public ApiResponse<KycDocumentDto> addKyc(@PathParam("id") UUID id, KycDocReq req) {
        return ApiResponse.success(PurchasingErrorCode.OK_KYC_SAVED,
                "KYC document saved.", service.addKycDoc(id, req));
    }

    @GET @Path("/suppliers/{id}/scorecards") @RequirePermission("purchasing:supplier:read")
    public ApiResponse<ListData<ScorecardDto>> listScorecards(@PathParam("id") UUID id) {
        return ApiResponse.successList(PurchasingErrorCode.OK_SCORECARD_LIST,
                "Scorecards retrieved.", service.listScorecards(id));
    }

    @GET @Path("/avl") @RequirePermission("purchasing:avl:read")
    public ApiResponse<PagedData<AvlItemDto>> listAvl(
            @QueryParam("supplier_id") String supplierId,
            @QueryParam("page") int page, @QueryParam("size") Integer size) {
        var r = service.listAvl(PurchasingSupport.parseUuid(supplierId, "supplier_id"), page, size);
        return ApiResponse.successPaged(PurchasingErrorCode.OK_AVL_LIST,
                "AVL items retrieved.", r.items(), r.page(), r.size(), r.totalItems());
    }

    @POST @Path("/avl") @RequirePermission("purchasing:avl:manage")
    public ApiResponse<AvlItemDto> createAvl(AvlReq req) {
        return ApiResponse.success(PurchasingErrorCode.OK_AVL_SAVED,
                "AVL item saved.", service.createAvl(req));
    }

    @GET @Path("/pricelists") @RequirePermission("purchasing:avl:read")
    public ApiResponse<PagedData<PricelistDto>> listPricelists(
            @QueryParam("avl_item_id") String avlItemId,
            @QueryParam("page") int page, @QueryParam("size") Integer size) {
        var r = service.listPricelists(PurchasingSupport.parseUuid(avlItemId, "avl_item_id"), page, size);
        return ApiResponse.successPaged(PurchasingErrorCode.OK_PRICELIST_LIST,
                "Pricelists retrieved.", r.items(), r.page(), r.size(), r.totalItems());
    }

    @POST @Path("/pricelists") @RequirePermission("purchasing:avl:manage")
    public ApiResponse<PricelistDto> createPricelist(PricelistReq req) {
        return ApiResponse.success(PurchasingErrorCode.OK_PRICELIST_SAVED,
                "Pricelist saved.", service.createPricelist(req));
    }
}
