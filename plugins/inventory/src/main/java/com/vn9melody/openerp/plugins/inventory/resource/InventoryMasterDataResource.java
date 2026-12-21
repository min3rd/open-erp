package com.vn9melody.openerp.plugins.inventory.resource;

import com.vn9melody.openerp.plugin.sdk.api.ApiResponse;
import com.vn9melody.openerp.plugin.sdk.runtime.RequirePermission;
import com.vn9melody.openerp.plugins.inventory.api.InventoryErrorCode;
import com.vn9melody.openerp.plugins.inventory.api.InventorySupport;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryRequestDtos.BulkLocationRequest;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryRequestDtos.CreateBinRequest;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryRequestDtos.CreateRackRequest;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryRequestDtos.CreateSkuRequest;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryRequestDtos.CreateWarehouseRequest;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryRequestDtos.CreateZoneRequest;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryRequestDtos.FreezeRequest;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryRequestDtos.LotQcHoldRequest;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryRequestDtos.StatusRequest;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryRequestDtos.SkuUomRequest;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryRequestDtos.UpdateSkuRequest;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryRequestDtos.UpdateWarehouseRequest;
import com.vn9melody.openerp.plugins.inventory.service.InventoryPermissionGuard;
import com.vn9melody.openerp.plugins.inventory.service.LocationGridService;
import com.vn9melody.openerp.plugins.inventory.service.MasterDataService;
import io.smallrye.common.annotation.Blocking;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.PATCH;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.util.UUID;

/** DES-API §2.1 — warehouse topology, SKU/UoM, lot and serial endpoints (S/P/L). */
@Blocking
@Path("/api/v1/inventory")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class InventoryMasterDataResource {

    @Inject InventoryPermissionGuard guard;
    @Inject MasterDataService service;
    @Inject LocationGridService locationGrid;

    @GET
    @Path("/warehouses")
    @RequirePermission("inventory:warehouse:read")
    public Response warehouses(@QueryParam("branch_id") UUID branchId, @QueryParam("q") String q,
        @QueryParam("status") String status, @QueryParam("missing_bins") Boolean missingBins,
        @QueryParam("has_frozen_bins") Boolean hasFrozenBins,
        @QueryParam("page") @DefaultValue("0") int page,
        @QueryParam("size") @DefaultValue("20") int size) {
        Boolean active = status == null || status.isBlank() ? null : "ACTIVE".equalsIgnoreCase(status);
        int p = InventorySupport.page(page);
        int s = InventorySupport.size(size);
        var items = service.listWarehouses(guard.tenantId(), q, active, branchId,
            missingBins, hasFrozenBins, p, s);
        return Response.ok(ApiResponse.successPaged(InventoryErrorCode.INV_WAREHOUSE_LIST_SUCCESS,
            "Warehouses retrieved successfully.", items, p, s,
            service.countWarehouses(guard.tenantId(), q, active, branchId,
                missingBins, hasFrozenBins))).build();
    }

    @GET
    @Path("/warehouses/{id}")
    @RequirePermission("inventory:warehouse:read")
    public Response warehouse(@PathParam("id") UUID id) {
        return Response.ok(ApiResponse.success(InventoryErrorCode.INV_WAREHOUSE_GET_SUCCESS,
            "Warehouse retrieved successfully.", service.getWarehouse(guard.tenantId(), id))).build();
    }

    @POST
    @Path("/warehouses")
    @RequirePermission("inventory:warehouse:manage")
    public Response createWarehouse(CreateWarehouseRequest req) {
        return Response.status(Response.Status.CREATED).entity(ApiResponse.success(
            InventoryErrorCode.INV_WAREHOUSE_CREATED, "Warehouse created successfully.",
            service.createWarehouse(guard.tenantId(), guard.actorId(), req))).build();
    }

    @PUT
    @Path("/warehouses/{id}")
    @RequirePermission("inventory:warehouse:manage")
    public Response updateWarehouse(@PathParam("id") UUID id, UpdateWarehouseRequest req) {
        return Response.ok(ApiResponse.success(InventoryErrorCode.INV_WAREHOUSE_UPDATED,
            "Warehouse updated successfully.", service.updateWarehouse(guard.tenantId(), id, req))).build();
    }

    @PATCH
    @Path("/warehouses/{id}/status")
    @RequirePermission("inventory:warehouse:manage")
    public Response warehouseStatus(@PathParam("id") UUID id, StatusRequest req) {
        boolean active = req.status() == null || !"INACTIVE".equalsIgnoreCase(req.status());
        return Response.ok(ApiResponse.success(InventoryErrorCode.INV_WAREHOUSE_STATUS_UPDATED,
            "Warehouse status updated successfully.", service.setWarehouseStatus(guard.tenantId(), id, active)))
            .build();
    }

    @GET
    @Path("/warehouses/{id}/bins")
    @RequirePermission("inventory:warehouse:read")
    public Response bins(@PathParam("id") UUID id, @QueryParam("zone_id") UUID zoneId,
        @QueryParam("rack_id") UUID rackId, @QueryParam("is_frozen") Boolean frozen,
        @QueryParam("page") @DefaultValue("0") int page, @QueryParam("size") @DefaultValue("20") int size) {
        int p = InventorySupport.page(page);
        int s = InventorySupport.size(size);
        var items = service.listBins(guard.tenantId(), id, zoneId, rackId, frozen, p, s);
        return Response.ok(ApiResponse.successPaged(InventoryErrorCode.INV_BIN_LIST_SUCCESS,
            "Bins retrieved successfully.", items, p, s,
            service.countBins(guard.tenantId(), id, zoneId, rackId, frozen))).build();
    }

    @GET
    @Path("/warehouses/{id}/zones")
    @RequirePermission("inventory:warehouse:read")
    public Response zones(@PathParam("id") UUID id) {
        return Response.ok(ApiResponse.successList(InventoryErrorCode.INV_WAREHOUSE_GET_SUCCESS,
            "Zones retrieved successfully.", service.listZones(guard.tenantId(), id))).build();
    }

    @GET
    @Path("/warehouses/{id}/racks")
    @RequirePermission("inventory:warehouse:read")
    public Response racks(@PathParam("id") UUID id, @QueryParam("zone_id") UUID zoneId) {
        return Response.ok(ApiResponse.successList(InventoryErrorCode.INV_RACK_LIST_SUCCESS,
            "Racks retrieved successfully.", service.listRacks(guard.tenantId(), id, zoneId))).build();
    }

    @POST
    @Path("/warehouses/{id}/zones")
    @RequirePermission("inventory:warehouse:manage")
    public Response createZone(@PathParam("id") UUID id, CreateZoneRequest req,
        @QueryParam("code") String code, @QueryParam("name") String name,
        @QueryParam("sort_order") Integer sortOrder) {
        // DES-API-S13-004 §4.1 — JSON body takes precedence, legacy query params fallback.
        String resolvedCode = req != null && req.code() != null ? req.code() : code;
        String resolvedName = req != null && req.name() != null ? req.name() : name;
        Integer resolvedSortOrder = req != null && req.sortOrder() != null ? req.sortOrder() : sortOrder;
        return Response.status(Response.Status.CREATED).entity(ApiResponse.success(
            InventoryErrorCode.INV_ZONE_CREATED, "Zone created successfully.",
            service.createZone(guard.tenantId(), resolvedCode, resolvedName, resolvedSortOrder, id))).build();
    }

    @POST
    @Path("/warehouses/{warehouseId}/locations/bulk")
    @RequirePermission("inventory:warehouse:manage")
    public Response bulkLocations(@PathParam("warehouseId") UUID warehouseId, BulkLocationRequest req) {
        LocationGridService.BulkOutcome outcome = locationGrid.createBulk(guard.tenantId(), warehouseId, req);
        var body = ApiResponse.success(InventoryErrorCode.INV_LOCATION_BULK_CREATED,
            "Location grid created successfully.", outcome.result());
        return outcome.replay()
            ? Response.ok(body).build()
            : Response.status(Response.Status.CREATED).entity(body).build();
    }

    @POST
    @Path("/zones/{id}/racks")
    @RequirePermission("inventory:warehouse:manage")
    public Response createRack(@PathParam("id") UUID id, CreateRackRequest req) {
        return Response.status(Response.Status.CREATED).entity(ApiResponse.success(
            InventoryErrorCode.INV_RACK_CREATED, "Rack created successfully.",
            service.createRack(guard.tenantId(), id, req))).build();
    }

    @POST
    @Path("/warehouses/{id}/bins")
    @RequirePermission("inventory:warehouse:manage")
    public Response createBin(@PathParam("id") UUID id, CreateBinRequest req) {
        return Response.status(Response.Status.CREATED).entity(ApiResponse.success(
            InventoryErrorCode.INV_BIN_CREATED, "Bin created successfully.",
            service.createBin(guard.tenantId(), id, req))).build();
    }

    @PATCH
    @Path("/bins/{id}/freeze")
    @RequirePermission("inventory:warehouse:manage")
    public Response freezeBin(@PathParam("id") UUID id, FreezeRequest req) {
        return Response.ok(ApiResponse.success(InventoryErrorCode.INV_BIN_FREEZE_UPDATED,
            "Bin freeze status updated successfully.",
            service.freezeBin(guard.tenantId(), id, Boolean.TRUE.equals(req.frozen()), req.reason()))).build();
    }

    @PATCH
    @Path("/bins/{id}/default")
    @RequirePermission("inventory:warehouse:manage")
    public Response defaultBin(@PathParam("id") UUID id) {
        return Response.ok(ApiResponse.success(InventoryErrorCode.INV_BIN_DEFAULT_UPDATED,
            "Default bin updated successfully.", service.setDefaultBin(guard.tenantId(), id))).build();
    }

    @GET
    @Path("/skus")
    @RequirePermission("inventory:sku:read")
    public Response skus(@QueryParam("category_id") UUID categoryId,
        @QueryParam("tracking_mode") String trackingMode, @QueryParam("status") String status,
        @QueryParam("q") String q,
        @QueryParam("page") @DefaultValue("0") int page, @QueryParam("size") @DefaultValue("20") int size) {
        int p = InventorySupport.page(page);
        int s = InventorySupport.size(size);
        var items = service.listSkus(guard.tenantId(), categoryId, trackingMode, status, q, p, s);
        return Response.ok(ApiResponse.successPaged(InventoryErrorCode.INV_SKU_LIST_SUCCESS,
            "SKUs retrieved successfully.", items, p, s,
            service.countSkus(guard.tenantId(), categoryId, trackingMode, status, q))).build();
    }

    @GET
    @Path("/skus/{id}")
    @RequirePermission("inventory:sku:read")
    public Response sku(@PathParam("id") UUID id) {
        return Response.ok(ApiResponse.success(InventoryErrorCode.INV_SKU_GET_SUCCESS,
            "SKU retrieved successfully.", service.getSku(guard.tenantId(), id))).build();
    }

    @POST
    @Path("/skus")
    @RequirePermission("inventory:sku:manage")
    public Response createSku(CreateSkuRequest req) {
        return Response.status(Response.Status.CREATED).entity(ApiResponse.success(
            InventoryErrorCode.INV_SKU_CREATED, "SKU created successfully.",
            service.createSku(guard.tenantId(), guard.actorId(), req))).build();
    }

    @PUT
    @Path("/skus/{id}")
    @RequirePermission("inventory:sku:manage")
    public Response updateSku(@PathParam("id") UUID id, UpdateSkuRequest req) {
        return Response.ok(ApiResponse.success(InventoryErrorCode.INV_SKU_UPDATED,
            "SKU updated successfully.", service.updateSku(guard.tenantId(), id, req))).build();
    }

    @PATCH
    @Path("/skus/{id}/status")
    @RequirePermission("inventory:sku:manage")
    public Response skuStatus(@PathParam("id") UUID id, StatusRequest req) {
        boolean active = req.status() == null || !"INACTIVE".equalsIgnoreCase(req.status());
        return Response.ok(ApiResponse.success(InventoryErrorCode.INV_SKU_STATUS_UPDATED,
            "SKU status updated successfully.", service.setSkuStatus(guard.tenantId(), id, active))).build();
    }

    @GET
    @Path("/skus/{id}/uoms")
    @RequirePermission("inventory:sku:read")
    public Response uoms(@PathParam("id") UUID id) {
        return Response.ok(ApiResponse.successList(InventoryErrorCode.INV_SKU_UOM_LIST_SUCCESS,
            "SKU UoMs retrieved successfully.", service.listUoms(guard.tenantId(), id))).build();
    }

    @POST
    @Path("/skus/{id}/uoms")
    @RequirePermission("inventory:sku:manage")
    public Response createUom(@PathParam("id") UUID id, SkuUomRequest req) {
        return Response.status(Response.Status.CREATED).entity(ApiResponse.success(
            InventoryErrorCode.INV_SKU_UOM_CREATED, "SKU UoM created successfully.",
            service.createUom(guard.tenantId(), id, req))).build();
    }

    @GET
    @Path("/lots")
    @RequirePermission("inventory:sku:read")
    public Response lots(@QueryParam("sku_id") UUID skuId, @QueryParam("qc_status") String qcStatus,
        @QueryParam("q") String q,
        @QueryParam("page") @DefaultValue("0") int page, @QueryParam("size") @DefaultValue("20") int size) {
        int p = InventorySupport.page(page);
        int s = InventorySupport.size(size);
        return Response.ok(ApiResponse.successPaged(InventoryErrorCode.INV_LOT_LIST_SUCCESS,
            "Lots retrieved successfully.", service.listLots(guard.tenantId(), skuId, qcStatus, q, p, s),
            p, s, service.countLots(guard.tenantId(), skuId, qcStatus, q))).build();
    }

    @POST
    @Path("/lots/{id}/qc-hold")
    @RequirePermission("inventory:sku:manage")
    public Response qcHold(@PathParam("id") UUID id, LotQcHoldRequest req) {
        return Response.ok(ApiResponse.success(InventoryErrorCode.INV_LOT_QC_HOLD_UPDATED,
            "Lot QC hold updated successfully.", service.qcHoldLot(guard.tenantId(), id, req))).build();
    }

    @GET
    @Path("/serials")
    @RequirePermission("inventory:sku:read")
    public Response serials(@QueryParam("sku_id") UUID skuId, @QueryParam("status") String status,
        @QueryParam("serial_no") String serialNo,
        @QueryParam("page") @DefaultValue("0") int page, @QueryParam("size") @DefaultValue("20") int size) {
        int p = InventorySupport.page(page);
        int s = InventorySupport.size(size);
        return Response.ok(ApiResponse.successPaged(InventoryErrorCode.INV_SERIAL_LIST_SUCCESS,
            "Serials retrieved successfully.",
            service.listSerials(guard.tenantId(), skuId, status, serialNo, p, s),
            p, s, service.countSerials(guard.tenantId(), skuId, status, serialNo))).build();
    }
}
