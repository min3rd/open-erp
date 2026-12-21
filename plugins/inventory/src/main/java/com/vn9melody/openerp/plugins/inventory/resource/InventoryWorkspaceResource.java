package com.vn9melody.openerp.plugins.inventory.resource;

import com.vn9melody.openerp.plugin.sdk.api.ApiResponse;
import com.vn9melody.openerp.plugin.sdk.runtime.RequirePermission;
import com.vn9melody.openerp.plugins.inventory.api.InventoryErrorCode;
import com.vn9melody.openerp.plugins.inventory.api.InventorySupport;
import com.vn9melody.openerp.plugins.inventory.service.InventoryPermissionGuard;
import com.vn9melody.openerp.plugins.inventory.service.InventoryWorkspaceService;
import io.smallrye.common.annotation.Blocking;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.util.UUID;

/** DES-API-S13-003 0.3 §2.3 N1–N3 — landing overview, branch options, scan lookup. */
@Blocking
@Path("/api/v1/inventory")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class InventoryWorkspaceResource {

    @Inject InventoryPermissionGuard guard;
    @Inject InventoryWorkspaceService service;

    @GET
    @Path("/workspace/overview")
    @RequirePermission("inventory:stock:read")
    public Response overview(@QueryParam("warehouse_id") String warehouseId) {
        UUID whId = warehouseId == null || warehouseId.isBlank() ? null
            : InventorySupport.parseUuid(warehouseId, "warehouse_id");
        return Response.ok(ApiResponse.success(InventoryErrorCode.INV_WORKSPACE_OVERVIEW_SUCCESS,
            "Inventory workspace overview retrieved successfully.",
            service.overview(guard.tenantId(), whId))).build();
    }

    @GET
    @Path("/workspace/branches")
    @RequirePermission("inventory:warehouse:read")
    public Response branches() {
        return Response.ok(ApiResponse.success(InventoryErrorCode.INV_BRANCH_OPTIONS_SUCCESS,
            "Branch options retrieved successfully.",
            service.branches(guard.tenantId()))).build();
    }

    @GET
    @Path("/workspace/map-config")
    @RequirePermission("inventory:warehouse:read")
    public Response mapConfig() {
        return Response.ok(ApiResponse.success(InventoryErrorCode.INV_MAP_CONFIG_SUCCESS,
            "Map configuration retrieved successfully.",
            service.mapConfig())).build();
    }

    @GET
    @Path("/scan")
    @RequirePermission("inventory:stock:read")
    public Response scan(@QueryParam("q") String q, @QueryParam("warehouse_id") String warehouseId) {
        UUID whId = warehouseId == null || warehouseId.isBlank() ? null
            : InventorySupport.parseUuid(warehouseId, "warehouse_id");
        return Response.ok(ApiResponse.success(InventoryErrorCode.INV_SCAN_SUCCESS,
            "Scan lookup completed successfully.",
            service.scan(guard.tenantId(), q, whId))).build();
    }
}
