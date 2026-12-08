package com.vn9melody.openerp.modules.plugin.runtime;

import com.vn9melody.openerp.core.api.ApiErrorResponse;
import com.vn9melody.openerp.core.enums.TenantPluginStatus;
import com.vn9melody.openerp.modules.plugin.api.PluginErrorCode;
import com.vn9melody.openerp.modules.plugin.model.TenantPlugin;
import com.vn9melody.openerp.modules.plugin.repository.TenantPluginRepository;
import io.smallrye.common.annotation.Blocking;
import jakarta.annotation.Priority;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.Priorities;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.Provider;
import java.util.Map;
import java.util.UUID;

/**
 * Sprint 20 / FEAT-68 (TASK-591, D-03): tenant plugin ledger gate for
 * in-process requests. Runs on a worker thread because the ledger lookup is a
 * blocking Hibernate query; the pre-matching authentication filter stays
 * non-blocking.
 */
@Provider
@ApplicationScoped
@Blocking
@Priority(Priorities.AUTHENTICATION + 2)
public class PluginInProcessLedgerFilter implements ContainerRequestFilter {

    @Inject
    TenantPluginRepository tenantPluginRepository;

    @Override
    public void filter(ContainerRequestContext requestContext) {
        if (!Boolean.TRUE.equals(requestContext.getProperty(PluginInProcessGateFilter.DISPATCH_PROPERTY))) {
            return;
        }
        String tenant = property(requestContext, PluginInProcessGateFilter.TENANT_PROPERTY);
        String pluginKey = property(requestContext, PluginInProcessGateFilter.KEY_PROPERTY);
        if (tenant == null || tenant.isBlank() || pluginKey == null || pluginKey.isBlank()) {
            abort(requestContext, 401, "UNAUTHORIZED", "In-process plugin identity is missing");
            return;
        }
        UUID tenantId;
        try {
            tenantId = UUID.fromString(tenant);
        } catch (IllegalArgumentException e) {
            abort(requestContext, 401, "UNAUTHORIZED", "In-process plugin tenant is invalid");
            return;
        }
        TenantPlugin ledger = tenantPluginRepository.findByTenantAndKey(tenantId, pluginKey).orElse(null);
        if (ledger == null) {
            abort(requestContext, 403, PluginErrorCode.PLUGIN_DISABLED_FOR_TENANT,
                    "Plugin is not enabled for this tenant",
                    Map.of("plugin_key", pluginKey));
            return;
        }
        boolean bootstrap = Boolean.TRUE.equals(requestContext.getProperty(PluginInProcessGateFilter.BOOTSTRAP_PROPERTY));
        boolean allowed = ledger.status == TenantPluginStatus.ACTIVE
                || (bootstrap && (ledger.status == TenantPluginStatus.INSTALLING
                || ledger.status == TenantPluginStatus.UPGRADING));
        if (!allowed) {
            abort(requestContext, 403, PluginErrorCode.PLUGIN_DISABLED_FOR_TENANT,
                    "Plugin is not active for this tenant", Map.of("plugin_key", pluginKey));
        }
    }

    private static String property(ContainerRequestContext requestContext, String name) {
        Object value = requestContext.getProperty(name);
        return value instanceof String text ? text : null;
    }

    private static void abort(ContainerRequestContext requestContext, int status, String code, String message) {
        abort(requestContext, status, code, message, Map.of());
    }

    private static void abort(ContainerRequestContext requestContext, int status, String code, String message,
                              Map<String, Object> params) {
        requestContext.abortWith(Response.status(status)
                .type(MediaType.APPLICATION_JSON)
                .entity(new ApiErrorResponse(code, message, params))
                .build());
    }
}
