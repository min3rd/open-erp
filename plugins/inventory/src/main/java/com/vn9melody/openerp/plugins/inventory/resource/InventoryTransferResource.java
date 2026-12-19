package com.vn9melody.openerp.plugins.inventory.resource;

import com.vn9melody.openerp.plugin.sdk.api.ApiResponse;
import com.vn9melody.openerp.plugin.sdk.runtime.RequirePermission;
import com.vn9melody.openerp.plugins.inventory.api.InventoryErrorCode;
import com.vn9melody.openerp.plugins.inventory.api.InventorySupport;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryRequestDtos.CreateTransferRequest;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryRequestDtos.DispatchRequest;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryRequestDtos.ReceiveTransferRequest;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryRequestDtos.ResolveDiscrepancyRequest;
import com.vn9melody.openerp.plugins.inventory.service.InventoryPermissionGuard;
import com.vn9melody.openerp.plugins.inventory.service.TransferService;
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

/** DES-API §2.6 — one/two-step transfer (AC-10). */
@Blocking
@Path("/api/v1/inventory/transfers")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class InventoryTransferResource {

    @Inject InventoryPermissionGuard guard;
    @Inject TransferService service;

    @GET
    @RequirePermission("inventory:voucher:read")
    public Response list(@QueryParam("direction") String direction, @QueryParam("status") String status,
        @QueryParam("warehouse_id") String warehouseIdRaw,
        @QueryParam("page") @DefaultValue("0") int page, @QueryParam("size") @DefaultValue("20") int size) {
        UUID warehouseId = InventorySupport.parseUuid(warehouseIdRaw, "warehouse_id");
        int p = InventorySupport.page(page);
        int s = InventorySupport.size(size);
        return Response.ok(ApiResponse.successPaged(InventoryErrorCode.INV_TRANSFER_LIST_SUCCESS,
            "Transfers retrieved successfully.",
            service.list(guard.tenantId(), direction, status, warehouseId, p, s),
            p, s, service.count(guard.tenantId(), direction, status, warehouseId))).build();
    }

    @GET
    @Path("/{id}")
    @RequirePermission("inventory:voucher:read")
    public Response get(@PathParam("id") UUID id) {
        return Response.ok(ApiResponse.success(InventoryErrorCode.INV_TRANSFER_GET_SUCCESS,
            "Transfer retrieved successfully.", service.get(guard.tenantId(), id))).build();
    }

    @GET
    @Path("/{id}/lines")
    @RequirePermission("inventory:voucher:read")
    public Response lines(@PathParam("id") UUID id) {
        return Response.ok(ApiResponse.successList(InventoryErrorCode.INV_TRANSFER_LINES_SUCCESS,
            "Transfer lines retrieved successfully.", service.lines(guard.tenantId(), id))).build();
    }

    @GET
    @Path("/{id}/discrepancies")
    @RequirePermission("inventory:voucher:read")
    public Response discrepancies(@PathParam("id") UUID id) {
        return Response.ok(ApiResponse.successList(InventoryErrorCode.INV_TRANSFER_DISCREPANCIES_SUCCESS,
            "Transfer discrepancies retrieved successfully.",
            service.discrepancies(guard.tenantId(), id))).build();
    }

    @POST
    @RequirePermission("inventory:voucher:manage")
    public Response create(CreateTransferRequest req) {
        return Response.status(Response.Status.CREATED).entity(ApiResponse.success(
            InventoryErrorCode.INV_TRANSFER_CREATED, "Transfer created successfully.",
            service.create(guard.tenantId(), guard.actorId(), req))).build();
    }

    @POST
    @Path("/{id}/dispatch")
    @RequirePermission("inventory:voucher:post")
    public Response dispatch(@PathParam("id") UUID id, DispatchRequest req) {
        return Response.ok(ApiResponse.success(InventoryErrorCode.INV_TRANSFER_DISPATCHED,
            "Transfer dispatched successfully.",
            service.dispatch(guard.tenantId(), guard.actorId(), id, req))).build();
    }

    @POST
    @Path("/{id}/receive")
    @RequirePermission("inventory:voucher:post")
    public Response receive(@PathParam("id") UUID id, ReceiveTransferRequest req) {
        return Response.ok(ApiResponse.success(InventoryErrorCode.INV_TRANSFER_RECEIVED,
            "Transfer received successfully.",
            service.receive(guard.tenantId(), guard.actorId(), id, req))).build();
    }

    @POST
    @Path("/{id}/resolve-discrepancy")
    @RequirePermission("inventory:voucher:approve")
    public Response resolve(@PathParam("id") UUID id, ResolveDiscrepancyRequest req) {
        return Response.ok(ApiResponse.success(InventoryErrorCode.INV_DISCREPANCY_RESOLVED,
            "Transfer discrepancy resolved successfully.",
            service.resolveDiscrepancy(guard.tenantId(), guard.actorId(), id, req))).build();
    }
}
