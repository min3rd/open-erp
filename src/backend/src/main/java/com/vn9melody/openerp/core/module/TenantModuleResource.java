package com.vn9melody.openerp.core.module;

import com.vn9melody.openerp.core.api.ApiException;
import com.vn9melody.openerp.core.api.ApiResponse;
import com.vn9melody.openerp.core.api.ErrorCode;
import com.vn9melody.openerp.core.context.TenantRequestContext;
import com.vn9melody.openerp.core.enums.DataOperation;
import com.vn9melody.openerp.core.enums.ResponseKey;
import com.vn9melody.openerp.core.module.dto.TenantModuleAdminDto;
import com.vn9melody.openerp.core.module.dto.TenantModuleStatusDto;
import com.vn9melody.openerp.core.module.dto.UpdateModuleStatusRequest;
import com.vn9melody.openerp.core.security.RequirePermission;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Tenant module administration API (DES-API-S22-001 §5.1–§5.2):
 * {@code GET /api/v1/tenant/modules} ({@code core:module:read}) and
 * {@code PUT /api/v1/tenant/modules/{moduleKey}} ({@code core:module:manage}).
 */
@Path("/api/v1/tenant/modules")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class TenantModuleResource {

    @Inject
    ModuleRegistry moduleRegistry;

    @Inject
    TenantModuleService tenantModuleService;

    @Inject
    TenantRequestContext tenantRequestContext;

    @GET
    @RequirePermission(ModuleRegistry.PERMISSION_CORE_MODULE_READ)
    public Response list() {
        UUID tenantId = requireTenantId();
        List<TenantModuleAdminDto> items = tenantModuleService.listForTenant(tenantId);
        return Response.ok(ApiResponse.successList(
                ErrorCode.TENANT_MODULE_LIST_SUCCESS,
                "Tenant modules retrieved successfully.",
                items)).build();
    }

    @PUT
    @Path("/{moduleKey}")
    @RequirePermission(value = ModuleRegistry.PERMISSION_CORE_MODULE_MANAGE, operation = DataOperation.UPDATE)
    public Response update(@PathParam("moduleKey") String moduleKey, UpdateModuleStatusRequest request) {
        UUID tenantId = requireTenantId();
        ModuleKey key = moduleRegistry.find(moduleKey)
                .map(ModuleDescriptor::key)
                .orElseThrow(() -> new ApiException(404, ErrorCode.MODULE_NOT_FOUND, "Module not found",
                        Map.of(ResponseKey.MODULE.getKey(), moduleKey)));
        TenantModuleStatus target = ModuleRequestValidator.validateStatus(request);
        TenantModuleStatusDto result = tenantModuleService.setStatus(
                tenantId, key, target, request.expectedVersion(),
                tenantRequestContext.getUserId(), ModuleSource.TENANT_ADMIN);
        return Response.ok(responseFor(result)).build();
    }

    static ApiResponse<TenantModuleStatusDto> responseFor(TenantModuleStatusDto result) {
        if (result.status() == TenantModuleStatus.ACTIVE) {
            return ApiResponse.success(ErrorCode.MODULE_ENABLED_SUCCESS,
                    "Module enabled successfully.", result);
        }
        return ApiResponse.success(ErrorCode.MODULE_DISABLED_SUCCESS,
                "Module disabled successfully.", result);
    }

    private UUID requireTenantId() {
        UUID tenantId = tenantRequestContext.getTenantId();
        if (tenantId == null) {
            throw new ApiException(401, ErrorCode.TENANT_CONTEXT_REQUIRED,
                    "Tenant context is required for this operation");
        }
        return tenantId;
    }
}
