package com.vn9melody.openerp.plugins.inventory.resource;

import com.vn9melody.openerp.plugin.sdk.api.ApiResponse;
import com.vn9melody.openerp.plugin.sdk.runtime.RequirePermission;
import com.vn9melody.openerp.plugins.inventory.api.InventoryErrorCode;
import com.vn9melody.openerp.plugins.inventory.api.InventorySupport;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryRequestDtos.ConfigUpdateRequest;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryRequestDtos.PeriodLockRequest;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryRequestDtos.ReverseRequest;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryRequestDtos.UnlockRequest;
import com.vn9melody.openerp.plugins.inventory.service.InventoryPermissionGuard;
import com.vn9melody.openerp.plugins.inventory.service.ReversalService;
import com.vn9melody.openerp.plugins.inventory.service.ReportService;
import io.smallrye.common.annotation.Blocking;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.util.Map;
import java.util.UUID;

/** DES-API §2.8/§2.9 — reversal, period lock, audit, config, manifest. */
@Blocking
@Path("/api/v1/inventory")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class InventoryGovernanceResource {

    @Inject InventoryPermissionGuard guard;
    @Inject ReversalService reversal;
    @Inject ReportService report;

    @POST
    @Path("/vouchers/{id}/reverse")
    @RequirePermission("inventory:voucher:approve")
    public Response reverse(@PathParam("id") UUID id, ReverseRequest req) {
        return Response.ok(ApiResponse.success(InventoryErrorCode.INV_VOUCHER_REVERSED,
            "Voucher reversed successfully.",
            reversal.reverse(guard.tenantId(), guard.actorId(), id, req))).build();
    }

    @GET
    @Path("/period-locks")
    @RequirePermission("inventory:period:manage")
    public Response periods(@QueryParam("page") @DefaultValue("0") int page,
                            @QueryParam("size") @DefaultValue("20") int size) {
        int p = InventorySupport.page(page);
        int s = InventorySupport.size(size);
        return Response.ok(ApiResponse.successPaged(InventoryErrorCode.INV_PERIOD_LIST_SUCCESS,
            "Period locks retrieved successfully.", reversal.listPeriods(guard.tenantId(), p, s),
            p, s, reversal.countPeriods(guard.tenantId()))).build();
    }

    @POST
    @Path("/period-locks")
    @RequirePermission("inventory:period:manage")
    public Response closePeriod(PeriodLockRequest req) {
        return Response.status(Response.Status.CREATED).entity(ApiResponse.success(
            InventoryErrorCode.INV_PERIOD_CLOSED, "Period closed successfully.",
            reversal.closePeriod(guard.tenantId(), guard.actorId(), req))).build();
    }

    @POST
    @Path("/period-locks/{id}/unlock")
    @RequirePermission("inventory:period:manage")
    public Response unlock(@PathParam("id") UUID id, UnlockRequest req) {
        return Response.ok(ApiResponse.success(InventoryErrorCode.INV_PERIOD_UNLOCKED,
            "Period unlocked successfully.",
            reversal.unlockPeriod(guard.tenantId(), guard.actorId(), id, req))).build();
    }

    @GET
    @Path("/audit")
    @RequirePermission("inventory:audit:read")
    public Response audit(@QueryParam("entity_type") String entityType,
        @QueryParam("entity_id") String entityIdRaw, @QueryParam("actor_id") String actorIdRaw,
        @QueryParam("from") String fromRaw, @QueryParam("to") String toRaw,
        @QueryParam("auditTab") String auditTab,
        @QueryParam("page") @DefaultValue("0") int page, @QueryParam("size") @DefaultValue("20") int size) {
        UUID entityId = parseEntityId(entityIdRaw);
        UUID actorId = InventorySupport.parseUuid(actorIdRaw, "actor_id");
        java.time.Instant from = InventorySupport.parseInstant(fromRaw, "from");
        java.time.Instant to = InventorySupport.parseInstant(toRaw, "to");
        if (from != null && to != null && from.isAfter(to)) {
            throw InventorySupport.dateRangeInvalid("from");
        }
        int p = InventorySupport.page(page);
        int s = InventorySupport.size(size);
        var result = report.audit(guard.tenantId(), entityType, entityId, actorId, from, to,
            auditTab, p, s);
        return Response.ok(ApiResponse.successPaged(InventoryErrorCode.INV_AUDIT_LIST_SUCCESS,
            "Audit records retrieved successfully.", result.items(), p, s, result.totalItems())).build();
    }

    @GET
    @Path("/audit/{entityType}/{entityId}")
    @RequirePermission("inventory:audit:read")
    public Response auditEntity(@PathParam("entityType") String entityType,
                                @PathParam("entityId") String entityIdRaw) {
        UUID entityId = parseEntityId(entityIdRaw);
        if (entityId == null) {
            throw InventorySupport.validation("entity_id", InventoryErrorCode.INV_VALIDATION_REQUIRED, Map.of());
        }
        return Response.ok(ApiResponse.success(InventoryErrorCode.INV_AUDIT_GET_SUCCESS,
            "Audit record retrieved successfully.",
            report.auditForEntity(guard.tenantId(), entityType, entityId))).build();
    }

    @GET
    @Path("/config")
    @RequirePermission("inventory:config:manage")
    public Response config() {
        return Response.ok(ApiResponse.success(InventoryErrorCode.INV_CONFIG_GET_SUCCESS,
            "Configuration retrieved successfully.", report.getConfig(guard.tenantId()))).build();
    }

    @PUT
    @Path("/config")
    @RequirePermission("inventory:config:manage")
    public Response updateConfig(ConfigUpdateRequest req) {
        return Response.ok(ApiResponse.success(InventoryErrorCode.INV_CONFIG_UPDATED,
            "Configuration updated successfully.",
            report.putConfig(guard.tenantId(), guard.actorId(), req))).build();
    }

    private static UUID parseEntityId(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return UUID.fromString(raw.trim());
        } catch (IllegalArgumentException e) {
            throw InventorySupport.validation("entity_id",
                InventoryErrorCode.INV_VALIDATION_REQUIRED, Map.of());
        }
    }

    @GET
    @Path("/plugin-manifest")
    @RequirePermission("inventory:config:manage")
    public Response manifest() {
        return Response.ok(ApiResponse.success(InventoryErrorCode.INV_PLUGIN_MANIFEST_SUCCESS,
            "Plugin manifest retrieved successfully.", report.manifest())).build();
    }
}
