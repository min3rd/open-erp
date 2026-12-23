package com.vn9melody.openerp.plugins.crm.resource;

import com.vn9melody.openerp.plugin.sdk.api.ApiResponse;
import com.vn9melody.openerp.plugin.sdk.api.PagedData;
import com.vn9melody.openerp.plugin.sdk.runtime.RequirePermission;
import com.vn9melody.openerp.plugins.crm.api.CrmErrorCode;
import com.vn9melody.openerp.plugins.crm.api.CrmSupport;
import com.vn9melody.openerp.plugins.crm.dto.CrmCommonDtos.DeletedDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmQuotationDtos.CreatePriceListItemRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmQuotationDtos.CreatePriceListRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmQuotationDtos.PriceListDetailDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmQuotationDtos.PriceListDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmQuotationDtos.PriceListItemDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmQuotationDtos.UpdatePriceListItemRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmQuotationDtos.UpdatePriceListRequest;
import com.vn9melody.openerp.plugins.crm.service.CrmContextSupport;
import com.vn9melody.openerp.plugins.crm.service.CrmPriceListService;
import com.vn9melody.openerp.plugins.crm.service.CrmPriceListService.PriceListFilter;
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

/** Group E — Price lists and items (DES-API §5.5). */
@Blocking
@Path("/api/v1/crm")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class CrmPriceListResource {

    @Inject CrmPriceListService service;
    @Inject CrmContextSupport ctx;

    @GET
    @Path("/price-lists")
    @RequirePermission("crm:price-list:read")
    public ApiResponse<PagedData<PriceListDto>> list(
            @QueryParam("applies_to") String appliesTo,
            @QueryParam("is_active") Boolean isActive,
            @QueryParam("customer_id") String customerId,
            @QueryParam("tier") String tier,
            @QueryParam("branch_id") String branchId,
            @QueryParam("valid_on") String validOn,
            @QueryParam("page") int page,
            @QueryParam("size") Integer size,
            @QueryParam("sort") String sort,
            @QueryParam("direction") String direction) {
        PriceListFilter filter = new PriceListFilter(appliesTo, isActive,
            CrmSupport.parseUuid(customerId, "customer_id"), tier,
            CrmSupport.parseUuid(branchId, "branch_id"),
            CrmSupport.parseDate(validOn, "valid_on"), page, size, sort, direction);
        var result = service.list(ctx.tenantId(), filter);
        return ApiResponse.successPaged(CrmErrorCode.CRM_PRICE_LIST_LIST_SUCCESS,
            "Price lists retrieved.", result.items(), result.page(), result.size(),
            result.totalItems());
    }

    @POST
    @Path("/price-lists")
    @RequirePermission("crm:price-list:manage")
    public ApiResponse<PriceListDto> create(CreatePriceListRequest request) {
        return ApiResponse.success(CrmErrorCode.CRM_PRICE_LIST_CREATED, "Price list created.",
            service.create(ctx.tenantId(), ctx.actorId(), request));
    }

    @GET
    @Path("/price-lists/{id}")
    @RequirePermission("crm:price-list:read")
    public ApiResponse<PriceListDetailDto> get(@PathParam("id") UUID id) {
        return ApiResponse.success(CrmErrorCode.CRM_PRICE_LIST_GET_SUCCESS,
            "Price list retrieved.", service.get(ctx.tenantId(), ctx.actorId(), id));
    }

    @PUT
    @Path("/price-lists/{id}")
    @RequirePermission("crm:price-list:manage")
    public ApiResponse<PriceListDto> update(@PathParam("id") UUID id,
                                            UpdatePriceListRequest request) {
        return ApiResponse.success(CrmErrorCode.CRM_PRICE_LIST_UPDATED, "Price list updated.",
            service.update(ctx.tenantId(), ctx.actorId(), id, request));
    }

    @DELETE
    @Path("/price-lists/{id}")
    @RequirePermission("crm:price-list:manage")
    public ApiResponse<DeletedDto> archive(@PathParam("id") UUID id) {
        return ApiResponse.success(CrmErrorCode.CRM_PRICE_LIST_ARCHIVED, "Price list archived.",
            service.archive(ctx.tenantId(), ctx.actorId(), id));
    }

    @GET
    @Path("/price-lists/{id}/items")
    @RequirePermission("crm:price-list:read")
    public ApiResponse<PagedData<PriceListItemDto>> items(
            @PathParam("id") UUID id,
            @QueryParam("sku_id") String skuId,
            @QueryParam("q") String q,
            @QueryParam("page") int page,
            @QueryParam("size") Integer size) {
        var result = service.listItems(ctx.tenantId(), id,
            CrmSupport.parseUuid(skuId, "sku_id"), q, page, size);
        return ApiResponse.successPaged(CrmErrorCode.CRM_PRICE_LIST_ITEM_LIST_SUCCESS,
            "Price list items retrieved.", result.items(), result.page(), result.size(),
            result.totalItems());
    }

    @POST
    @Path("/price-lists/{id}/items")
    @RequirePermission("crm:price-list:manage")
    public ApiResponse<PriceListItemDto> createItem(@PathParam("id") UUID id,
                                                    CreatePriceListItemRequest request) {
        return ApiResponse.success(CrmErrorCode.CRM_PRICE_LIST_ITEM_CREATED,
            "Price list item created.", service.createItem(ctx.tenantId(), ctx.actorId(), id,
                request));
    }

    @PUT
    @Path("/price-lists/{id}/items/{itemId}")
    @RequirePermission("crm:price-list:manage")
    public ApiResponse<PriceListItemDto> updateItem(@PathParam("id") UUID id,
                                                    @PathParam("itemId") UUID itemId,
                                                    UpdatePriceListItemRequest request) {
        return ApiResponse.success(CrmErrorCode.CRM_PRICE_LIST_ITEM_UPDATED,
            "Price list item updated.", service.updateItem(ctx.tenantId(), ctx.actorId(), id,
                itemId, request));
    }

    @DELETE
    @Path("/price-lists/{id}/items/{itemId}")
    @RequirePermission("crm:price-list:manage")
    public ApiResponse<DeletedDto> deleteItem(@PathParam("id") UUID id,
                                              @PathParam("itemId") UUID itemId) {
        return ApiResponse.success(CrmErrorCode.CRM_PRICE_LIST_ITEM_DELETED,
            "Price list item deleted.", service.deleteItem(ctx.tenantId(), ctx.actorId(), id,
                itemId));
    }
}
