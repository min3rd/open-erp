package com.vn9melody.openerp.plugins.inventory.support;

import com.vn9melody.openerp.plugin.sdk.runtime.TenantContext;
import jakarta.annotation.Priority;
import jakarta.inject.Inject;
import jakarta.ws.rs.Priorities;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.ext.Provider;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Test-only request filter: populates the SDK request-scoped {@link TenantContext}
 * from the caller's authenticated gateway headers (emulated for module tests).
 * The production plugin never reads these headers; Core populates TenantContext
 * from the access token.
 */
@Provider
@Priority(Priorities.AUTHENTICATION)
public class TestTenantContextFilter implements ContainerRequestFilter {

    public static final String TENANT_HEADER = "X-Test-Tenant-Id";
    public static final String USER_HEADER = "X-Test-User-Id";
    public static final String PERMISSIONS_HEADER = "X-Test-Permissions";
    public static final String BRANCHES_HEADER = "X-Test-Branch-Ids";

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
        Set<String> permissions = split(requestContext.getHeaderString(PERMISSIONS_HEADER));
        Set<UUID> branches = split(requestContext.getHeaderString(BRANCHES_HEADER)).stream()
            .map(UUID::fromString)
            .collect(Collectors.toCollection(LinkedHashSet::new));
        tenantContext.set(tenantId, userId, Set.of("test-role"), Set.of(),
            permissions, branches, false);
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
