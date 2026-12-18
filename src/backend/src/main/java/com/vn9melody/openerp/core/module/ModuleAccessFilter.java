package com.vn9melody.openerp.core.module;

import com.vn9melody.openerp.core.api.ApiErrorResponse;
import com.vn9melody.openerp.core.api.ApiException;
import com.vn9melody.openerp.core.api.ApiFieldError;
import com.vn9melody.openerp.core.api.ErrorCode;
import com.vn9melody.openerp.core.context.SecurityContextService;
import com.vn9melody.openerp.core.context.TenantRequestContext;
import com.vn9melody.openerp.core.context.UserSecurityContext;
import com.vn9melody.openerp.core.enums.ResponseKey;
import com.vn9melody.openerp.core.security.RequestProperties;
import com.vn9melody.openerp.plugin.sdk.runtime.PublicModuleEndpoint;
import com.vn9melody.openerp.plugin.sdk.runtime.TenantContext;
import io.smallrye.common.annotation.Blocking;
import jakarta.annotation.Priority;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.Priorities;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.container.ResourceInfo;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.Provider;
import java.lang.reflect.Method;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.jboss.logging.Logger;

/**
 * In-process module gate (ADR-S22-005 D-043, DES-ARCH-S22-001 §3.1).
 *
 * <p>Runs after {@link com.vn9melody.openerp.core.security.TenantGucFilter}
 * (priority {@code AUTHENTICATION + 10}) and:</p>
 * <ol>
 *   <li>resolves the owning module from the JAX-RS resource package and lets
 *       Core routes pass untouched;</li>
 *   <li>for PUBLIC_SURFACE tokens, requires {@link PublicModuleEndpoint}, a
 *       matching module key and an ACTIVE {@code tenant_modules} row, then
 *       populates the SDK {@link TenantContext} as public;</li>
 *   <li>for platform catalog-system requests, populates the SDK context with
 *       {@code platform = true};</li>
 *   <li>for tenant tokens, requires an ACTIVE {@code tenant_modules} row
 *       (fail-closed {@code 403 MODULE_DISABLED_FOR_TENANT}), loads the
 *       caller {@link UserSecurityContext} from {@link SecurityContextService}
 *       and populates the SDK {@link TenantContext} used by the module
 *       {@code PermissionEnforcementFilter}.</li>
 * </ol>
 */
@Provider
@ApplicationScoped
@Blocking
@Priority(Priorities.AUTHENTICATION + 10)
public class ModuleAccessFilter implements ContainerRequestFilter {

    private static final Logger LOG = Logger.getLogger(ModuleAccessFilter.class);
    private static final String LEGACY_PLUGIN_PACKAGE_PREFIX = "com.vn9melody.openerp.plugins.";

    @Inject
    ResourceInfo resourceInfo;

    @Inject
    ModuleRegistry moduleRegistry;

    @Inject
    TenantModuleService tenantModuleService;

    @Inject
    TenantRequestContext tenantRequestContext;

    @Inject
    SecurityContextService securityContextService;

    @Inject
    TenantContext tenantContext;

    @Override
    public void filter(ContainerRequestContext requestContext) {
        if ("OPTIONS".equalsIgnoreCase(requestContext.getMethod())) {
            return;
        }
        Class<?> resourceClass = resourceInfo.getResourceClass();
        if (resourceClass == null) {
            return;
        }
        String packageName = resourceClass.getPackageName();
        ModuleKey moduleKey = moduleRegistry.moduleForPackage(packageName).orElse(null);
        if (moduleKey == null) {
            if (packageName != null && packageName.startsWith(LEGACY_PLUGIN_PACKAGE_PREFIX)) {
                LOG.errorf("ModuleAccessFilter: unmapped module package %s", packageName);
                abort(requestContext, 403, ErrorCode.MODULE_NOT_FOUND,
                        "Module is not registered in the module registry.",
                        Map.of(ResponseKey.MODULE.getKey(), packageName));
            }
            return;
        }

        String publicModule = stringProperty(requestContext, RequestProperties.PUBLIC_MODULE_KEY);
        if (publicModule != null) {
            handlePublicSurface(requestContext, resourceClass, moduleKey, publicModule);
            return;
        }
        if (Boolean.TRUE.equals(requestContext.getProperty(RequestProperties.PLATFORM_MODULE_ADMIN))) {
            handlePlatformModuleAdmin(requestContext, moduleKey);
            return;
        }
        handleTenantToken(requestContext, moduleKey);
    }

    private void handlePublicSurface(ContainerRequestContext requestContext, Class<?> resourceClass,
                                     ModuleKey moduleKey, String tokenModule) {
        if (!hasPublicAnnotation(resourceClass) || !moduleKey.value().equals(tokenModule)) {
            abort(requestContext, 403, ErrorCode.PUBLIC_SURFACE_SCOPE_FORBIDDEN,
                    "Public session token is not valid for this endpoint.",
                    Map.of(ResponseKey.MODULE.getKey(), moduleKey.value()));
            return;
        }
        UUID tenantId = tenantRequestContext.getTenantId();
        if (tenantId == null) {
            abort(requestContext, 401, ErrorCode.UNAUTHORIZED,
                    "Unauthorized access: valid token required", Map.of());
            return;
        }
        try {
            if (!tenantModuleService.isEnabledInCurrentTransaction(tenantId, moduleKey)) {
                abortModuleDisabled(requestContext, moduleKey);
                return;
            }
        } catch (RuntimeException e) {
            LOG.errorf(e, "ModuleAccessFilter could not resolve module %s for tenant %s",
                    moduleKey.value(), tenantId);
            abort(requestContext, 500, ErrorCode.INTERNAL_SERVER_ERROR,
                    "Could not verify module availability.", Map.of());
            return;
        }
        tenantContext.set(tenantId, null, Set.of(), Set.of(), Set.of(), Set.of(), false);
        tenantContext.setPublic(true);
        tenantContext.setPublicScopeRef(stringProperty(requestContext, RequestProperties.PUBLIC_SCOPE_REF));
        tenantRequestContext.setPluginKey(moduleKey.value());
        requestContext.setProperty(RequestProperties.MODULE_KEY, moduleKey.value());
    }

    private void handlePlatformModuleAdmin(ContainerRequestContext requestContext, ModuleKey moduleKey) {
        UUID tenantId = tenantRequestContext.getTenantId();
        UUID userId = tenantRequestContext.getUserId();
        tenantContext.set(tenantId, userId, Set.of(), Set.of(), Set.of(), Set.of(), true);
        tenantContext.setPublic(false);
        tenantRequestContext.setPluginKey(moduleKey.value());
        requestContext.setProperty(RequestProperties.MODULE_KEY, moduleKey.value());
    }

    private void handleTenantToken(ContainerRequestContext requestContext, ModuleKey moduleKey) {
        UUID tenantId = tenantRequestContext.getTenantId();
        UUID userId = tenantRequestContext.getUserId();
        if (tenantId == null) {
            abort(requestContext, 401, ErrorCode.TENANT_CONTEXT_REQUIRED,
                    "Tenant context is required for this operation", Map.of());
            return;
        }
        if (userId == null) {
            abort(requestContext, 401, ErrorCode.UNAUTHORIZED,
                    "Unauthorized access: valid token required", Map.of());
            return;
        }
        try {
            if (!tenantModuleService.isEnabledInCurrentTransaction(tenantId, moduleKey)) {
                abortModuleDisabled(requestContext, moduleKey);
                return;
            }
        } catch (RuntimeException e) {
            LOG.errorf(e, "ModuleAccessFilter could not resolve module %s for tenant %s",
                    moduleKey.value(), tenantId);
            abort(requestContext, 500, ErrorCode.INTERNAL_SERVER_ERROR,
                    "Could not verify module availability.", Map.of());
            return;
        }

        UserSecurityContext context;
        try {
            context = securityContextService.getContext(tenantId, userId);
        } catch (ApiException e) {
            abort(requestContext, e.getStatusCode(), e.getErrorCode(), e.getMessage(), e.getParams());
            return;
        } catch (RuntimeException e) {
            LOG.errorf(e, "ModuleAccessFilter could not resolve security context for tenant %s", tenantId);
            abort(requestContext, 500, ErrorCode.INTERNAL_SERVER_ERROR,
                    "Could not resolve the caller security context.", Map.of());
            return;
        }
        tenantContext.set(tenantId, userId, context.roleCodes(), context.roleIds(),
                context.functionalPermissions(), context.effectiveBranchIds(), false);
        tenantContext.setPublic(false);
        tenantRequestContext.setPluginKey(moduleKey.value());
        requestContext.setProperty(RequestProperties.MODULE_KEY, moduleKey.value());
    }

    private boolean hasPublicAnnotation(Class<?> resourceClass) {
        Method method = resourceInfo.getResourceMethod();
        if (method != null && method.isAnnotationPresent(PublicModuleEndpoint.class)) {
            return true;
        }
        return resourceClass.isAnnotationPresent(PublicModuleEndpoint.class);
    }

    private String stringProperty(ContainerRequestContext requestContext, String name) {
        Object value = requestContext.getProperty(name);
        return value instanceof String text && !text.isBlank() ? text : null;
    }

    private void abortModuleDisabled(ContainerRequestContext requestContext, ModuleKey moduleKey) {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put(ResponseKey.MODULE.getKey(), moduleKey.value());
        Map<String, Object> errorParams = new LinkedHashMap<>();
        errorParams.put(ResponseKey.MODULE.getKey(), moduleKey.value());
        List<ApiFieldError> errors = List.of(
                new ApiFieldError(null, ErrorCode.MODULE_DISABLED_FOR_TENANT, errorParams));
        abort(requestContext, 403, ErrorCode.MODULE_DISABLED_FOR_TENANT,
                "Module is disabled for this tenant.", params, errors);
    }

    private void abort(ContainerRequestContext requestContext, int status, ErrorCode code,
                       String message, Map<String, Object> params) {
        abort(requestContext, status, code.name(), message, params, null);
    }

    private void abort(ContainerRequestContext requestContext, int status, String code,
                       String message, Map<String, Object> params) {
        abort(requestContext, status, code, message, params, null);
    }

    private void abort(ContainerRequestContext requestContext, int status, String code,
                       String message, Map<String, Object> params, List<ApiFieldError> errors) {
        ApiErrorResponse body = new ApiErrorResponse(code, message, params, errors);
        requestContext.abortWith(Response.status(status)
                .type(MediaType.APPLICATION_JSON_TYPE)
                .entity(body)
                .build());
    }

    private void abort(ContainerRequestContext requestContext, int status, ErrorCode code,
                       String message, Map<String, Object> params, List<ApiFieldError> errors) {
        abort(requestContext, status, code.name(), message, params, errors);
    }
}
