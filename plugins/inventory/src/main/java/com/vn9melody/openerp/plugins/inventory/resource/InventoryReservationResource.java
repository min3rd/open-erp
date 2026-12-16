package com.vn9melody.openerp.plugins.inventory.resource;

import com.vn9melody.openerp.plugin.sdk.api.ApiResponse;
import com.vn9melody.openerp.plugin.sdk.runtime.RequirePermission;
import com.vn9melody.openerp.plugins.inventory.api.InventoryErrorCode;
import com.vn9melody.openerp.plugins.inventory.api.InventorySupport;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryRequestDtos.CancelRequest;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryRequestDtos.CreateReservationRequest;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryRequestDtos.ReleaseRequest;
import com.vn9melody.openerp.plugins.inventory.service.InventoryPermissionGuard;
import com.vn9melody.openerp.plugins.inventory.service.ReservationService;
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

/** DES-API §2.3 — reservation endpoints (AC-06/AC-07). */
@Blocking
@Path("/api/v1/inventory/reservations")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class InventoryReservationResource {

    @Inject InventoryPermissionGuard guard;
    @Inject ReservationService service;

    @GET
    @RequirePermission("inventory:reservation:manage")
    public Response list(@QueryParam("status") String status, @QueryParam("reference_type") String referenceType,
        @QueryParam("reference_id") UUID referenceId, @QueryParam("warehouse_id") UUID warehouseId,
        @QueryParam("page") @DefaultValue("0") int page, @QueryParam("size") @DefaultValue("20") int size) {
        int p = InventorySupport.page(page);
        int s = InventorySupport.size(size);
        return Response.ok(ApiResponse.successPaged(InventoryErrorCode.INV_RESERVATION_LIST_SUCCESS,
            "Reservations retrieved successfully.",
            service.list(guard.tenantId(), status, referenceType, referenceId, warehouseId, p, s),
            p, s, service.count(guard.tenantId(), status, referenceType, referenceId, warehouseId))).build();
    }

    @GET
    @Path("/{id}")
    @RequirePermission("inventory:reservation:manage")
    public Response get(@PathParam("id") UUID id) {
        return Response.ok(ApiResponse.success(InventoryErrorCode.INV_RESERVATION_GET_SUCCESS,
            "Reservation retrieved successfully.", service.get(guard.tenantId(), id))).build();
    }

    @POST
    @RequirePermission("inventory:reservation:manage")
    public Response create(CreateReservationRequest req) {
        return Response.status(Response.Status.CREATED).entity(ApiResponse.success(
            InventoryErrorCode.INV_RESERVATION_CREATED, "Reservation created successfully.",
            service.create(guard.tenantId(), guard.actorId(), req))).build();
    }

    @POST
    @Path("/{id}/release")
    @RequirePermission("inventory:reservation:manage")
    public Response release(@PathParam("id") UUID id, ReleaseRequest req) {
        return Response.ok(ApiResponse.success(InventoryErrorCode.INV_RESERVATION_RELEASED,
            "Reservation released successfully.",
            service.release(guard.tenantId(), guard.actorId(), id, req))).build();
    }

    @POST
    @Path("/{id}/cancel")
    @RequirePermission("inventory:reservation:manage")
    public Response cancel(@PathParam("id") UUID id, CancelRequest req) {
        return Response.ok(ApiResponse.success(InventoryErrorCode.INV_RESERVATION_CANCELLED,
            "Reservation cancelled successfully.",
            service.cancel(guard.tenantId(), guard.actorId(), id, req))).build();
    }
}
