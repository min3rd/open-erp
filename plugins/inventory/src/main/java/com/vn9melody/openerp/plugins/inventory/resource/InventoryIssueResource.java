package com.vn9melody.openerp.plugins.inventory.resource;

import com.vn9melody.openerp.plugin.sdk.api.ApiResponse;
import com.vn9melody.openerp.plugin.sdk.runtime.RequirePermission;
import com.vn9melody.openerp.plugins.inventory.api.InventoryErrorCode;
import com.vn9melody.openerp.plugins.inventory.api.InventorySupport;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryRequestDtos.CreateIssueRequest;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryRequestDtos.PickRequest;
import com.vn9melody.openerp.plugins.inventory.service.InventoryPermissionGuard;
import com.vn9melody.openerp.plugins.inventory.service.IssueService;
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

/** DES-API §2.5 — issue, picking suggestions (FEFO/FIFO/SERIAL), pick, post. */
@Blocking
@Path("/api/v1/inventory/issues")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class InventoryIssueResource {

    @Inject InventoryPermissionGuard guard;
    @Inject IssueService service;

    @GET
    @RequirePermission("inventory:voucher:read")
    public Response list(@QueryParam("status") String status, @QueryParam("voucher_type") String voucherType,
        @QueryParam("warehouse_id") UUID warehouseId,
        @QueryParam("page") @DefaultValue("0") int page, @QueryParam("size") @DefaultValue("20") int size) {
        int p = InventorySupport.page(page);
        int s = InventorySupport.size(size);
        return Response.ok(ApiResponse.successPaged(InventoryErrorCode.INV_ISSUE_LIST_SUCCESS,
            "Issues retrieved successfully.",
            service.list(guard.tenantId(), status, voucherType, warehouseId, p, s),
            p, s, service.count(guard.tenantId(), status, voucherType, warehouseId))).build();
    }

    @GET
    @Path("/{id}")
    @RequirePermission("inventory:voucher:read")
    public Response get(@PathParam("id") UUID id) {
        return Response.ok(ApiResponse.success(InventoryErrorCode.INV_ISSUE_GET_SUCCESS,
            "Issue retrieved successfully.", service.get(guard.tenantId(), id))).build();
    }

    @GET
    @Path("/{id}/lines")
    @RequirePermission("inventory:voucher:read")
    public Response lines(@PathParam("id") UUID id) {
        return Response.ok(ApiResponse.successList(InventoryErrorCode.INV_ISSUE_GET_SUCCESS,
            "Issue lines retrieved successfully.", service.lines(guard.tenantId(), id))).build();
    }

    @POST
    @RequirePermission("inventory:voucher:manage")
    public Response create(CreateIssueRequest req) {
        return Response.status(Response.Status.CREATED).entity(ApiResponse.success(
            InventoryErrorCode.INV_ISSUE_CREATED, "Issue created successfully.",
            service.create(guard.tenantId(), guard.actorId(), req))).build();
    }

    @GET
    @Path("/{id}/picking-suggestions")
    @RequirePermission("inventory:voucher:read")
    public Response suggestions(@PathParam("id") UUID id,
                                @QueryParam("strategy") @DefaultValue("FEFO") String strategy) {
        return Response.ok(ApiResponse.successList(InventoryErrorCode.INV_PICKING_SUGGESTIONS_SUCCESS,
            "Picking suggestions retrieved successfully.",
            service.suggestions(guard.tenantId(), id, strategy))).build();
    }

    @POST
    @Path("/{id}/pick")
    @RequirePermission("inventory:voucher:post")
    public Response pick(@PathParam("id") UUID id, PickRequest req) {
        return Response.ok(ApiResponse.success(InventoryErrorCode.INV_ISSUE_PICKED,
            "Issue picked successfully.", service.pick(guard.tenantId(), id, req))).build();
    }

    @POST
    @Path("/{id}/post")
    @RequirePermission("inventory:voucher:post")
    public Response post(@PathParam("id") UUID id) {
        return Response.ok(ApiResponse.success(InventoryErrorCode.INV_ISSUE_POSTED,
            "Issue posted successfully.", service.post(guard.tenantId(), guard.actorId(), id))).build();
    }
}
