package com.vn9melody.openerp.plugins.inventory.resource;

import com.vn9melody.openerp.plugin.sdk.api.ApiResponse;
import com.vn9melody.openerp.plugin.sdk.runtime.RequirePermission;
import com.vn9melody.openerp.plugins.inventory.api.InventoryErrorCode;
import com.vn9melody.openerp.plugins.inventory.api.InventorySupport;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryRequestDtos.CreateReceiptRequest;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryRequestDtos.QcRequest;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryRequestDtos.ReceiveRequest;
import com.vn9melody.openerp.plugins.inventory.service.InventoryPermissionGuard;
import com.vn9melody.openerp.plugins.inventory.service.ReceiptService;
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

/** DES-API §2.4 — receipt, submit, receive, QC (AC-05). */
@Blocking
@Path("/api/v1/inventory/receipts")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class InventoryReceiptResource {

    @Inject InventoryPermissionGuard guard;
    @Inject ReceiptService service;

    @GET
    @RequirePermission("inventory:voucher:read")
    public Response list(@QueryParam("status") String status, @QueryParam("voucher_type") String voucherType,
        @QueryParam("warehouse_id") UUID warehouseId, @QueryParam("parent") Boolean parent,
        @QueryParam("from") String from,
        @QueryParam("to") String to,
        @QueryParam("page") @DefaultValue("0") int page, @QueryParam("size") @DefaultValue("20") int size) {
        java.time.Instant fromAt = InventorySupport.parseInstant(from, "from");
        java.time.Instant toAt = InventorySupport.parseInstant(to, "to");
        int p = InventorySupport.page(page);
        int s = InventorySupport.size(size);
        return Response.ok(ApiResponse.successPaged(InventoryErrorCode.INV_RECEIPT_LIST_SUCCESS,
            "Receipts retrieved successfully.",
            service.list(guard.tenantId(), status, voucherType, warehouseId, parent, fromAt, toAt, p, s),
            p, s, service.count(guard.tenantId(), status, voucherType, warehouseId, parent, fromAt, toAt)))
            .build();
    }

    @GET
    @Path("/{id}")
    @RequirePermission("inventory:voucher:read")
    public Response get(@PathParam("id") UUID id) {
        return Response.ok(ApiResponse.success(InventoryErrorCode.INV_RECEIPT_GET_SUCCESS,
            "Receipt retrieved successfully.", service.get(guard.tenantId(), id))).build();
    }

    @GET
    @Path("/{id}/lines")
    @RequirePermission("inventory:voucher:read")
    public Response lines(@PathParam("id") UUID id) {
        return Response.ok(ApiResponse.successList(InventoryErrorCode.INV_RECEIPT_GET_SUCCESS,
            "Receipt lines retrieved successfully.", service.lines(guard.tenantId(), id))).build();
    }

    @POST
    @RequirePermission("inventory:voucher:manage")
    public Response create(CreateReceiptRequest req) {
        return Response.status(Response.Status.CREATED).entity(ApiResponse.success(
            InventoryErrorCode.INV_RECEIPT_CREATED, "Receipt created successfully.",
            service.create(guard.tenantId(), guard.actorId(), req))).build();
    }

    @POST
    @Path("/{id}/submit")
    @RequirePermission("inventory:voucher:manage")
    public Response submit(@PathParam("id") UUID id) {
        return Response.ok(ApiResponse.success(InventoryErrorCode.INV_RECEIPT_SUBMITTED,
            "Receipt submitted successfully.", service.submit(guard.tenantId(), id))).build();
    }

    @POST
    @Path("/{id}/receive")
    @RequirePermission("inventory:voucher:post")
    public Response receive(@PathParam("id") UUID id, ReceiveRequest req) {
        return Response.ok(ApiResponse.success(InventoryErrorCode.INV_RECEIPT_POSTED,
            "Receipt posted successfully.", service.receive(guard.tenantId(), guard.actorId(), id, req))).build();
    }

    @POST
    @Path("/{id}/qc")
    @RequirePermission("inventory:voucher:post")
    public Response qc(@PathParam("id") UUID id, QcRequest req) {
        return Response.ok(ApiResponse.success(InventoryErrorCode.INV_QC_RECORDED,
            "QC recorded successfully.", service.qc(guard.tenantId(), guard.actorId(), id, req))).build();
    }
}
