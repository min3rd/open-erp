package com.vn9melody.openerp.plugins.crm.support;

import com.vn9melody.openerp.plugin.sdk.runtime.TenantContext;
import com.vn9melody.openerp.plugins.spi.TenantContextBridge;
import jakarta.annotation.Priority;
import jakarta.inject.Inject;
import jakarta.ws.rs.Priorities;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.container.ContainerResponseContext;
import jakarta.ws.rs.container.ContainerResponseFilter;
import jakarta.ws.rs.ext.Provider;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Test-only request filter: populates the SDK request-scoped {@link TenantContext}
 * from test headers (emulating Core's authenticated gateway context) and binds
 * the same tenant into the persistence {@link TenantContextBridge} for the
 * duration of the request (so in-process REST calls into the form/workflow
 * modules use the same tenant GUC). The production CRM plugin never reads these
 * headers.
 */
@Provider
@Priority(Priorities.AUTHENTICATION)
public class CrmTestTenantContextFilter
        implements ContainerRequestFilter, ContainerResponseFilter {

    public static final String TENANT_HEADER = "X-Test-Tenant-Id";
    public static final String USER_HEADER = "X-Test-User-Id";
    public static final String ROLES_HEADER = "X-Test-Roles";
    public static final String PERMISSIONS_HEADER = "X-Test-Permissions";
    public static final String BRANCHES_HEADER = "X-Test-Branch-Ids";

    private static final ThreadLocal<UUID> REQUEST_TENANT = new ThreadLocal<>();

    static {
        // Plugin-only test JVM (no Core TenantJpaContext): expose the request
        // tenant through the bridge. Throwing when no request tenant is bound
        // makes TenantContextBridge fall back to its withTenant() local value.
        TenantContextBridge.setTenantProvider(() -> {
            UUID tenant = REQUEST_TENANT.get();
            if (tenant == null) {
                throw new IllegalStateException("No test request tenant bound");
            }
            return tenant;
        });
    }

    @Inject
    TenantContext tenantContext;

    @Override
    public void filter(ContainerRequestContext requestContext) {
        String tenant = requestContext.getHeaderString(TENANT_HEADER);
        String user = requestContext.getHeaderString(USER_HEADER);
        if (tenant == null || tenant.isBlank()) {
            return;
        }
        UUID tenantId;
        UUID userId;
        try {
            tenantId = UUID.fromString(tenant.trim());
            userId = user == null || user.isBlank() ? null : UUID.fromString(user.trim());
        } catch (IllegalArgumentException e) {
            return;
        }
        Set<String> roles = split(requestContext.getHeaderString(ROLES_HEADER));
        Set<String> permissions = split(requestContext.getHeaderString(PERMISSIONS_HEADER));
        Set<UUID> branches = split(requestContext.getHeaderString(BRANCHES_HEADER)).stream()
            .map(UUID::fromString)
            .collect(Collectors.toCollection(LinkedHashSet::new));
        tenantContext.set(tenantId, userId, roles, permissions, branches, false);
        REQUEST_TENANT.set(tenantId);
    }

    @Override
    public void filter(ContainerRequestContext requestContext,
                       ContainerResponseContext responseContext) {
        REQUEST_TENANT.remove();
    }

    private static Set<String> split(String raw) {
        if (raw == null || raw.isBlank()) {
            return Set.of();
        }
        return Arrays.stream(raw.split(","))
            .map(String::trim)
            .filter(s -> !s.isEmpty())
            .collect(Collectors.toCollection(LinkedHashSet::new));
    }
}
