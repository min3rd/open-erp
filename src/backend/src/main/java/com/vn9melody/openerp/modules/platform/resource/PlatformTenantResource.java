package com.vn9melody.openerp.modules.platform.resource;

import com.vn9melody.openerp.core.api.ApiException;
import com.vn9melody.openerp.core.api.ApiResponse;
import com.vn9melody.openerp.core.api.ErrorCode;
import com.vn9melody.openerp.core.api.PagedData;
import com.vn9melody.openerp.core.enums.ResponseKey;
import com.vn9melody.openerp.core.module.ModuleDescriptor;
import com.vn9melody.openerp.core.module.ModuleKey;
import com.vn9melody.openerp.core.module.ModuleRegistry;
import com.vn9melody.openerp.core.module.ModuleRequestValidator;
import com.vn9melody.openerp.core.module.ModuleSource;
import com.vn9melody.openerp.core.module.TenantModuleService;
import com.vn9melody.openerp.core.module.TenantModuleStatus;
import com.vn9melody.openerp.core.module.dto.TenantModuleAdminDto;
import com.vn9melody.openerp.core.module.dto.TenantModuleStatusDto;
import com.vn9melody.openerp.core.module.dto.UpdateModuleStatusRequest;
import com.vn9melody.openerp.core.tenancy.TenantJpaContext;
import com.vn9melody.openerp.modules.iam.model.Tenant;
import com.vn9melody.openerp.modules.platform.api.PlatformErrorCode;
import com.vn9melody.openerp.modules.platform.dto.PlatformPage;
import com.vn9melody.openerp.modules.platform.dto.PlatformRequests;
import com.vn9melody.openerp.modules.platform.dto.PlatformResponses;
import com.vn9melody.openerp.modules.platform.service.PlatformActor;
import com.vn9melody.openerp.modules.platform.service.PlatformTenantService;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.vertx.core.http.HttpServerRequest;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.PATCH;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Path("/api/v1/platform/tenants")
@Produces(MediaType.APPLICATION_JSON)
public class PlatformTenantResource extends BasePlatformResource {

    @Inject
    PlatformTenantService tenantService;

    @Inject
    com.vn9melody.openerp.modules.platform.service.ImpersonationService impersonationService;

    @Inject
    ModuleRegistry moduleRegistry;

    @Inject
    TenantModuleService tenantModuleService;

    @Inject
    EntityManager entityManager;

    @Context
    ContainerRequestContext requestContext;

    @Context
    HttpServerRequest serverRequest;

    @Context
    HttpHeaders headers;

    @GET
    public Response list(@QueryParam("page") Integer page, @QueryParam("size") Integer size,
                         @QueryParam("status") String status, @QueryParam("keyword") String keyword) {
        int safePage = page == null || page < 0 ? 0 : page;
        int safeSize = size == null || size <= 0 ? 20 : Math.min(size, 200);
        PlatformPage<PlatformResponses.TenantItem> result =
            tenantService.listTenants(status, keyword, safePage, safeSize);
        PagedData<PlatformResponses.TenantItem> data = PagedData.of(
            result.items, safePage, safeSize, result.totalItems);
        return Response.ok(ApiResponse.success(PlatformErrorCode.PLATFORM_TENANT_LIST_SUCCESS,
            "Tenant list retrieved successfully.", data)).build();
    }

    @GET
    @Path("/{tenantId}")
    public Response detail(@PathParam("tenantId") UUID tenantId) {
        PlatformResponses.TenantDetail detail = tenantService.getTenant(tenantId);
        return Response.ok(ApiResponse.success(PlatformErrorCode.PLATFORM_TENANT_DETAIL_SUCCESS,
            "Tenant detail retrieved successfully.", detail)).build();
    }

    /**
     * BUG-713: tenant module list for the platform portal
     * (DES-API-S22-001 §5.3). Declared on this {@code /api/v1/platform/tenants}
     * root resource so JAX-RS does not shadow it with the tenant root path.
     */
    @GET
    @Path("/{tenantId}/modules")
    public Response listTenantModules(@PathParam("tenantId") UUID tenantId) {
        requireTenantExists(tenantId);
        List<TenantModuleAdminDto> items = tenantModuleService.listForTenant(tenantId);
        return Response.ok(ApiResponse.successList(
                ErrorCode.PLATFORM_TENANT_MODULE_LIST_SUCCESS,
                "Tenant modules retrieved successfully.",
                items)).build();
    }

    /** BUG-713: enable/disable one module for a tenant from the platform portal (DES-API-S22-001 §5.3). */
    @PUT
    @Path("/{tenantId}/modules/{moduleKey}")
    @Consumes(MediaType.APPLICATION_JSON)
    public Response updateTenantModule(@PathParam("tenantId") UUID tenantId,
                                       @PathParam("moduleKey") String moduleKey,
                                       UpdateModuleStatusRequest request) {
        requireTenantExists(tenantId);
        ModuleKey key = moduleRegistry.find(moduleKey)
                .map(ModuleDescriptor::key)
                .orElseThrow(() -> new ApiException(404, ErrorCode.MODULE_NOT_FOUND, "Module not found",
                        Map.of(ResponseKey.MODULE.getKey(), moduleKey)));
        TenantModuleStatus target = ModuleRequestValidator.validateStatus(request);
        PlatformActor actor = actor(requestContext, serverRequest, headers);
        TenantModuleStatusDto result = tenantModuleService.setStatus(
                tenantId, key, target, request.expectedVersion(), actor.userId, ModuleSource.PLATFORM);
        return Response.ok(ApiResponse.success(
                ErrorCode.PLATFORM_MODULE_UPDATED_SUCCESS,
                "Tenant module updated successfully.",
                result)).build();
    }

    @PATCH
    @Path("/{tenantId}/quotas")
    public Response updateQuotasPatch(@PathParam("tenantId") UUID tenantId,
                                      PlatformRequests.QuotaUpdate request) {
        return updateQuotas(tenantId, request);
    }

    @PUT
    @Path("/{tenantId}/quotas")
    public Response updateQuotasPut(@PathParam("tenantId") UUID tenantId,
                                    PlatformRequests.QuotaUpdate request) {
        return updateQuotas(tenantId, request);
    }

    @POST
    @Path("/{tenantId}/lock")
    public Response lock(@PathParam("tenantId") UUID tenantId, PlatformRequests.ReasonConfirm request) {
        PlatformActor actor = actor(requestContext, serverRequest, headers);
        PlatformRequests.ReasonConfirm body = request != null ? request : new PlatformRequests.ReasonConfirm();
        PlatformResponses.TenantStatus status =
            tenantService.lockTenant(tenantId, body.reason, body.confirmPassword, actor);
        return Response.ok(ApiResponse.success(PlatformErrorCode.PLATFORM_TENANT_LOCK_SUCCESS,
            "Tenant locked successfully.", status)).build();
    }

    @POST
    @Path("/{tenantId}/unlock")
    public Response unlock(@PathParam("tenantId") UUID tenantId, PlatformRequests.Confirm request) {
        PlatformActor actor = actor(requestContext, serverRequest, headers);
        PlatformRequests.Confirm body = request != null ? request : new PlatformRequests.Confirm();
        PlatformResponses.TenantStatus status = tenantService.unlockTenant(tenantId, body.confirmPassword, actor);
        return Response.ok(ApiResponse.success(PlatformErrorCode.PLATFORM_TENANT_UNLOCK_SUCCESS,
            "Tenant unlocked successfully.", status)).build();
    }

    @POST
    @Path("/{tenantId}/impersonate")
    public Response impersonate(@PathParam("tenantId") UUID tenantId, PlatformRequests.Impersonate request) {
        PlatformActor actor = actor(requestContext, serverRequest, headers);
        PlatformRequests.Impersonate body = request != null ? request : new PlatformRequests.Impersonate();
        PlatformResponses.ImpersonationStart result = impersonationService.start(tenantId, body, actor);
        return Response.ok(ApiResponse.success(PlatformErrorCode.PLATFORM_IMPERSONATION_STARTED,
            "Impersonation session started successfully.", result)).build();
    }

    private Response updateQuotas(UUID tenantId, PlatformRequests.QuotaUpdate request) {
        PlatformActor actor = actor(requestContext, serverRequest, headers);
        PlatformResponses.Quota quota = tenantService.updateQuotas(tenantId, request, actor);
        return Response.ok(ApiResponse.success(PlatformErrorCode.PLATFORM_TENANT_QUOTA_UPDATED,
            "Tenant quota updated successfully.", quota)).build();
    }

    private void requireTenantExists(UUID tenantId) {
        Boolean exists = TenantJpaContext.withPlatformContext(() ->
                QuarkusTransaction.requiringNew().call(() -> entityManager.find(Tenant.class, tenantId) != null));
        if (!Boolean.TRUE.equals(exists)) {
            throw new ApiException(404, PlatformErrorCode.PLATFORM_TENANT_NOT_FOUND, "Tenant not found");
        }
    }
}
