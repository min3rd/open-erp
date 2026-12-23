package com.vn9melody.openerp.plugins.crm.resource;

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
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Fail-closed module guard for all CRM REST endpoints: when the {@code crm}
 * module is not ACTIVE for the authenticated tenant every request is rejected
 * with 403 {@code MODULE_DISABLED_FOR_TENANT} before reaching a service. In the
 * Core backend {@code ModuleAccessFilter} performs the same check from the
 * tenant_modules table; this guard guarantees the behaviour in module-level
 * harnesses as well.
 */
@Provider
@Priority(Priorities.AUTHENTICATION + 20)
public class CrmModuleGuardFilter implements ContainerRequestFilter {

    private static final String CRM_PATH_PREFIX = "api/v1/crm";

    @Inject Instance<ModuleStatusPort> moduleStatus;
    @Inject TenantContext tenantContext;

    @Override
    public void filter(ContainerRequestContext requestContext) {
        if ("OPTIONS".equalsIgnoreCase(requestContext.getMethod())) {
            return;
        }
        String path = requestContext.getUriInfo().getPath();
        if (path == null) {
            return;
        }
        String normalized = path.startsWith("/") ? path.substring(1) : path;
        if (!normalized.equals(CRM_PATH_PREFIX) && !normalized.startsWith(CRM_PATH_PREFIX + "/")) {
            return;
        }
        if (tenantContext == null || tenantContext.tenantId() == null) {
            // unauthenticated requests are rejected by the permission filter / resource
            return;
        }
        if (moduleStatus == null || moduleStatus.isUnsatisfied()) {
            return;
        }
        if (!moduleStatus.get().isActive("crm")) {
            Map<String, Object> params = new LinkedHashMap<>();
            params.put("module", "crm");
            ApiException error = new ApiException(403, ErrorCode.MODULE_DISABLED_FOR_TENANT,
                "Module is disabled for this tenant.", params);
            requestContext.abortWith(Response.status(403)
                .type(MediaType.APPLICATION_JSON_TYPE)
                .entity(ApiErrorResponse.from(error))
                .build());
        }
    }
}
