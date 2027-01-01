package com.vn9melody.openerp.plugins.purchasing.resource;

import com.vn9melody.openerp.plugin.sdk.api.ApiErrorResponse;
import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import com.vn9melody.openerp.plugin.sdk.api.ErrorCode;
import com.vn9melody.openerp.plugin.sdk.port.ModuleStatusPort;
import com.vn9melody.openerp.plugin.sdk.runtime.TenantContext;
import jakarta.annotation.Priority;
import jakarta.enterprise.inject.Instance;
import jakarta.inject.Inject;
import jakarta.ws.rs.Priorities;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.Provider;
import java.util.Map;

/** Fail-closed module guard for /api/v1/purchasing/**. */
@Provider
@Priority(Priorities.AUTHENTICATION + 20)
public class PurchasingModuleGuardFilter implements ContainerRequestFilter {

    private static final String PREFIX = "api/v1/purchasing";

    @Inject Instance<ModuleStatusPort> moduleStatus;
    @Inject TenantContext tenantContext;

    @Override
    public void filter(ContainerRequestContext ctx) {
        if ("OPTIONS".equalsIgnoreCase(ctx.getMethod())) return;
        String path = ctx.getUriInfo().getPath();
        if (path == null) return;
        String norm = path.startsWith("/") ? path.substring(1) : path;
        if (!norm.equals(PREFIX) && !norm.startsWith(PREFIX + "/")) return;
        if (tenantContext == null || tenantContext.tenantId() == null) return;
        if (moduleStatus == null || moduleStatus.isUnsatisfied()) return;
        if (!moduleStatus.get().isActive("purchasing")) {
            ApiException err = new ApiException(403, ErrorCode.MODULE_DISABLED_FOR_TENANT,
                    "Module is disabled for this tenant.", Map.of("module", "purchasing"));
            ctx.abortWith(Response.status(403)
                    .type(MediaType.APPLICATION_JSON_TYPE)
                    .entity(ApiErrorResponse.from(err))
                    .build());
        }
    }
}
