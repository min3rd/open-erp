package com.vn9melody.openerp.core.module;

import com.vn9melody.openerp.core.api.ApiResponse;
import com.vn9melody.openerp.core.api.ErrorCode;
import com.vn9melody.openerp.core.module.dto.PlatformModuleSummaryDto;
import com.vn9melody.openerp.modules.platform.resource.BasePlatformResource;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.util.List;

/**
 * Platform module registry API (DES-API-S22-001 §5.3).
 *
 * <p>Only {@code GET /api/v1/platform/modules} lives here. The tenant-scoped
 * platform endpoints ({@code /api/v1/platform/tenants/{tenantId}/modules[/{moduleKey}]})
 * are declared on {@link com.vn9melody.openerp.modules.platform.resource.PlatformTenantResource}
 * (class path {@code /api/v1/platform/tenants}); declaring them on this
 * {@code /api/v1/platform} root resource caused JAX-RS root-resource shadowing
 * and a 404 (BUG-713).</p>
 */
@Path("/api/v1/platform")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class PlatformModuleResource extends BasePlatformResource {

    @Inject
    ModuleRegistry moduleRegistry;

    @GET
    @Path("/modules")
    public Response listRegistryModules() {
        List<PlatformModuleSummaryDto> items = moduleRegistry.ordered().stream()
                .map(descriptor -> new PlatformModuleSummaryDto(
                        descriptor.key().value(),
                        descriptor.nameKey(),
                        descriptor.descriptionKey(),
                        descriptor.version(),
                        descriptor.dependencies().stream().map(ModuleKey::value).toList(),
                        descriptor.platforms().stream().map(ModulePlatform::value).toList(),
                        descriptor.order(),
                        descriptor.defaultEnabled()))
                .toList();
        return Response.ok(ApiResponse.successList(
                ErrorCode.PLATFORM_MODULE_LIST_SUCCESS,
                "Platform modules retrieved successfully.",
                items)).build();
    }
}
