package com.vn9melody.openerp.plugins.inventory.resource;

import com.vn9melody.openerp.plugin.sdk.api.ApiResponse;
import com.vn9melody.openerp.plugin.sdk.runtime.RequirePermission;
import com.vn9melody.openerp.plugins.inventory.api.InventoryErrorCode;
import com.vn9melody.openerp.plugins.inventory.api.InventorySupport;
import com.vn9melody.openerp.plugins.inventory.service.InventoryPermissionGuard;
import com.vn9melody.openerp.plugins.inventory.service.ReportService;
import io.smallrye.common.annotation.Blocking;
import jakarta.inject.Inject;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.time.Instant;
import java.util.UUID;

/** DES-API §2.2 — 5 stock indicators, stock card, XNT, aging and export. */
@Blocking
@Path("/api/v1/inventory")
@Produces(MediaType.APPLICATION_JSON)
public class InventoryStockResource {

    @Inject InventoryPermissionGuard guard;
    @Inject ReportService service;

    @GET
    @Path("/stock-balances")
    @RequirePermission("inventory:stock:read")
    public Response balances(@QueryParam("warehouse_id") UUID warehouseId, @QueryParam("sku_id") UUID skuId,
        @QueryParam("lot_id") UUID lotId, @QueryParam("view") String view,
        @QueryParam("below_min") Boolean belowMin, @QueryParam("near_expiry") Boolean nearExpiry,
        @QueryParam("q") String q,
        @QueryParam("page") @DefaultValue("0") int page, @QueryParam("size") @DefaultValue("20") int size) {
        int p = InventorySupport.page(page);
        int s = InventorySupport.size(size);
        var result = service.balances(guard.tenantId(), view, warehouseId, skuId, lotId,
            belowMin, nearExpiry, q, p, s);
        return Response.ok(ApiResponse.successPaged(InventoryErrorCode.INV_BALANCE_LIST_SUCCESS,
            "Stock balances retrieved successfully.", result.items(), p, s, result.totalItems())).build();
    }

    @GET
    @Path("/stock-balances/available")
    @RequirePermission("inventory:stock:read")
    public Response available(@QueryParam("warehouse_id") UUID warehouseId, @QueryParam("sku_id") UUID skuId,
                              @QueryParam("lot_id") UUID lotId) {
        return Response.ok(ApiResponse.success(InventoryErrorCode.INV_AVAILABLE_GET_SUCCESS,
            "Available stock retrieved successfully.",
            service.available(guard.tenantId(), warehouseId, skuId, lotId))).build();
    }

    @GET
    @Path("/stock-card")
    @RequirePermission("inventory:stock:read")
    public Response stockCard(@QueryParam("sku_id") UUID skuId, @QueryParam("warehouse_id") UUID warehouseId,
        @QueryParam("lot_id") UUID lotId, @QueryParam("from") String from, @QueryParam("to") String to,
        @QueryParam("page") @DefaultValue("0") int page, @QueryParam("size") @DefaultValue("20") int size) {
        int p = InventorySupport.page(page);
        int s = InventorySupport.size(size);
        Instant fromAt = InventorySupport.parseInstant(from, "from");
        Instant toAt = InventorySupport.parseInstant(to, "to");
        var items = service.stockCard(guard.tenantId(), skuId, warehouseId, lotId, fromAt, toAt, p, s);
        return Response.ok(ApiResponse.successPaged(InventoryErrorCode.INV_STOCK_CARD_SUCCESS,
            "Stock card retrieved successfully.", items, p, s,
            service.countStockCard(guard.tenantId(), skuId, warehouseId, lotId, fromAt, toAt))).build();
    }

    @GET
    @Path("/reports/xnt")
    @RequirePermission("inventory:stock:read")
    public Response xnt(@QueryParam("from") String from, @QueryParam("to") String to,
        @QueryParam("warehouse_id") UUID warehouseId, @QueryParam("branch_id") UUID branchId,
        @QueryParam("category_id") UUID categoryId, @QueryParam("sku_id") UUID skuId,
        @QueryParam("lot_id") UUID lotId,
        @QueryParam("page") @DefaultValue("0") int page, @QueryParam("size") @DefaultValue("20") int size) {
        int p = InventorySupport.page(page);
        int s = InventorySupport.size(size);
        var result = service.xnt(guard.tenantId(), parse(from, "from"), parse(to, "to"), warehouseId,
            branchId, categoryId, skuId, lotId, p, s);
        return Response.ok(ApiResponse.successPaged(InventoryErrorCode.INV_XNT_REPORT_SUCCESS,
            "XNT report retrieved successfully.", result.items(), p, s, result.totalItems())).build();
    }

    @GET
    @Path("/reports/xnt/export")
    @Produces("text/csv")
    @RequirePermission("inventory:stock:read")
    public Response export(@QueryParam("from") String from, @QueryParam("to") String to,
        @QueryParam("warehouse_id") UUID warehouseId, @QueryParam("branch_id") UUID branchId,
        @QueryParam("category_id") UUID categoryId,
        @QueryParam("sku_id") UUID skuId, @QueryParam("lot_id") UUID lotId,
        @QueryParam("format") @DefaultValue("csv") String format) {
        byte[] content = service.exportXnt(guard.tenantId(), parse(from, "from"), parse(to, "to"), warehouseId,
            branchId, categoryId, skuId, lotId, format);
        return Response.ok(content)
            .type("text/csv; charset=utf-8")
            .header("Content-Disposition", "attachment; filename=\"inventory-xnt.csv\"")
            .header("X-Content-Type-Options", "nosniff")
            .build();
    }

    @GET
    @Path("/reports/aging")
    @RequirePermission("inventory:stock:read")
    public Response aging(@QueryParam("warehouse_id") UUID warehouseId, @QueryParam("bucket") String bucket,
        @QueryParam("page") @DefaultValue("0") int page, @QueryParam("size") @DefaultValue("20") int size) {
        int p = InventorySupport.page(page);
        int s = InventorySupport.size(size);
        var result = service.aging(guard.tenantId(), warehouseId, bucket, p, s);
        return Response.ok(ApiResponse.successPaged(InventoryErrorCode.INV_AGING_REPORT_SUCCESS,
            "Aging report retrieved successfully.", result.items(), p, s, result.totalItems())).build();
    }

    private static Instant parse(String value, String field) {
        return InventorySupport.parseInstant(value, field);
    }
}
