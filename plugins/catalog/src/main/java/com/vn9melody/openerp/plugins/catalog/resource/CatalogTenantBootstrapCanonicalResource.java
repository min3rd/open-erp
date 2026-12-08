package com.vn9melody.openerp.plugins.catalog.resource;

import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import com.vn9melody.openerp.plugin.sdk.api.ApiResponse;
import com.vn9melody.openerp.plugin.sdk.runtime.TenantContext;
import com.vn9melody.openerp.plugins.catalog.api.CatalogErrorCode;
import com.vn9melody.openerp.plugins.catalog.service.CatalogAdminUnitSeeder;
import com.vn9melody.openerp.plugins.catalog.service.CatalogTenantSeeder;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.POST;
import io.smallrye.common.annotation.Blocking;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.util.Map;
import java.util.UUID;

/**
 * Sprint 20 / FEAT-68 (TASK-591, D-01): canonical tenant bootstrap endpoint.
 * Core owns the route, service token, tenant and ledger; the plugin owns only
 * the business seed payload.
 */
@Blocking
@Path("/internal/plugins/catalog/tenant/bootstrap")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class CatalogTenantBootstrapCanonicalResource {

    @Inject
    TenantContext tenantContext;

    @Inject
    CatalogTenantSeeder tenantSeeder;

    @Inject
    CatalogAdminUnitSeeder adminUnitSeeder;

    @POST
    public Response bootstrap() {
        UUID tenantId = tenantContext.tenantId();
        if (tenantId == null) {
            throw new ApiException(401, CatalogErrorCode.SYSTEM_CATALOG_FORBIDDEN,
                    "Tenant bootstrap requires a tenant identity", Map.of());
        }
        tenantSeeder.seed(tenantId);
        adminUnitSeeder.seed();
        return Response.ok(ApiResponse.success(CatalogErrorCode.SYSTEM_CATALOG_SYNC_SUCCESS,
                "Tenant catalog bootstrapped successfully.", Map.of())).build();
    }
}
