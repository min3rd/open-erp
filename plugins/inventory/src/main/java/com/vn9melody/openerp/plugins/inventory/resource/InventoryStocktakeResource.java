package com.vn9melody.openerp.plugins.inventory.resource;

import com.vn9melody.openerp.plugin.sdk.api.ApiResponse;
import com.vn9melody.openerp.plugin.sdk.runtime.RequirePermission;
import com.vn9melody.openerp.plugins.inventory.api.InventoryErrorCode;
import com.vn9melody.openerp.plugins.inventory.api.InventorySupport;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryRequestDtos.CountRequest;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryRequestDtos.CreateStocktakeRequest;
import com.vn9melody.openerp.plugins.inventory.service.InventoryPermissionGuard;
import com.vn9melody.openerp.plugins.inventory.service.StocktakeService;
import io.smallrye.common.annotation.Blocking;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.util.UUID;

/** DES-API §2.7 — stocktake, blind count (AC-11). */
@Blocking
@Path("/api/v1/inventory/stocktakes")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class InventoryStocktakeResource {

    @Inject InventoryPermissionGuard guard;
    @Inject StocktakeService service;

    @GET
    @RequirePermission("inventory:voucher:read")
    public Response list(@QueryParam("status") String status, @QueryParam("warehouse_id") UUID warehouseId,
        @QueryParam("page") @DefaultValue("0") int page, @QueryParam("size") @DefaultValue("20") int size) {
        int p = InventorySupport.page(page);
        int s = InventorySupport.size(size);
        return Response.ok(ApiResponse.successPaged(InventoryErrorCode.INV_STOCKTAKE_LIST_SUCCESS,
            "Stocktakes retrieved successfully.",
            service.list(guard.tenantId(), status, warehouseId, p, s),
            p, s, service.count(guard.tenantId(), status, warehouseId))).build();
    }

    @POST
    @RequirePermission("inventory:stocktake:manage")
    public Response create(CreateStocktakeRequest req) {
        return Response.status(Response.Status.CREATED).entity(ApiResponse.success(
            InventoryErrorCode.INV_STOCKTAKE_CREATED, "Stocktake created successfully.",
            service.create(guard.tenantId(), guard.actorId(), req))).build();
    }

    @POST
    @Path("/{id}/start")
    @RequirePermission("inventory:stocktake:manage")
    public Response start(@PathParam("id") UUID id) {
        return Response.ok(ApiResponse.success(InventoryErrorCode.INV_STOCKTAKE_STARTED,
            "Stocktake started successfully.", service.start(guard.tenantId(), guard.actorId(), id))).build();
    }

    @GET
    @Path("/{id}/lines")
    @RequirePermission("inventory:stocktake:manage")
    public Response lines(@PathParam("id") UUID id,
        @QueryParam("page") @DefaultValue("0") int page, @QueryParam("size") @DefaultValue("20") int size) {
        int p = InventorySupport.page(page);
        int s = InventorySupport.size(size);
        return Response.ok(ApiResponse.successPaged(InventoryErrorCode.INV_STOCKTAKE_LINES_SUCCESS,
            "Stocktake lines retrieved successfully.",
            service.lines(guard.tenantId(), id, p, s),
            p, s, service.countLines(guard.tenantId(), id))).build();
    }

    @POST
    @Path("/{id}/counts")
    @RequirePermission("inventory:stocktake:manage")
    public Response count(@PathParam("id") UUID id, CountRequest req) {
        return Response.ok(ApiResponse.success(InventoryErrorCode.INV_STOCKTAKE_COUNT_SAVED,
            "Stocktake count saved successfully.", service.count(guard.tenantId(), id, req))).build();
    }

    @POST
    @Path("/{id}/review")
    @RequirePermission("inventory:stocktake:manage")
    public Response review(@PathParam("id") UUID id) {
        return Response.ok(ApiResponse.success(InventoryErrorCode.INV_STOCKTAKE_REVIEWED,
            "Stocktake reviewed successfully.", service.review(guard.tenantId(), guard.actorId(), id))).build();
    }

    @POST
    @Path("/{id}/approve")
    @RequirePermission("inventory:voucher:approve")
    public Response approve(@PathParam("id") UUID id,
                            @QueryParam("threshold_check") Boolean thresholdCheck) {
        return Response.ok(ApiResponse.success(InventoryErrorCode.INV_STOCKTAKE_POSTED,
            "Stocktake posted successfully.",
            service.approve(guard.tenantId(), guard.actorId(), id, thresholdCheck))).build();
    }

    @GET
    @Path("/{id}/vouchers")
    @RequirePermission("inventory:voucher:read")
    public Response vouchers(@PathParam("id") UUID id) {
        return Response.ok(ApiResponse.successList(InventoryErrorCode.INV_STOCKTAKE_POSTED,
            "Stocktake vouchers retrieved successfully.", service.vouchers(guard.tenantId(), id))).build();
    }
}
