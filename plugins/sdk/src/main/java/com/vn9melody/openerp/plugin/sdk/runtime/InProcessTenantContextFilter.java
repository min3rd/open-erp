package com.vn9melody.openerp.plugin.sdk.runtime;

import io.quarkus.arc.properties.IfBuildProperty;
import jakarta.annotation.Priority;
import jakarta.inject.Inject;
import jakarta.ws.rs.Priorities;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.ext.Provider;
import java.util.Arrays;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Sprint 20 / FEAT-68 (TASK-591, D-03): populates the plugin tenant context
 * from the identity verified by the Core in-process gate. The plugin never
 * reads client headers in this mode; the gate rewrites the URI inside the same
 * JVM and stores immutable request properties.
 *
 * <p>Active only when {@code openerp.plugin.runtime.mode=inprocess}. The
 * container {@link TenantContextFilter} remains the default for SaaS.</p>
 */
@Provider
@Priority(Priorities.AUTHENTICATION)
@IfBuildProperty(name = "openerp.plugin.runtime.mode", stringValue = "inprocess")
public class InProcessTenantContextFilter implements ContainerRequestFilter {

    static final String TENANT_PROPERTY = "openerp.plugin.inprocess.tenant-id";
    static final String USER_PROPERTY = "openerp.plugin.inprocess.user-id";
    static final String ROLES_PROPERTY = "openerp.plugin.inprocess.roles";
    static final String ROLE_IDS_PROPERTY = "openerp.plugin.inprocess.role-ids";
    static final String PERMISSIONS_PROPERTY = "openerp.plugin.inprocess.permissions";
    static final String BRANCH_IDS_PROPERTY = "openerp.plugin.inprocess.branch-ids";
    static final String PLATFORM_PROPERTY = "openerp.plugin.inprocess.platform";
    static final String SERVICE_TOKEN_PROPERTY = "openerp.plugin.inprocess.service-token";

    @Inject
    TenantContext tenantContext;

    @Override
    public void filter(ContainerRequestContext requestContext) {
        if (!Boolean.TRUE.equals(requestContext.getProperty("openerp.plugin.inprocess.dispatch"))) {
            return;
        }
        tenantContext.set(
            uuid(property(requestContext, TENANT_PROPERTY)),
            uuid(property(requestContext, USER_PROPERTY)),
            csv(property(requestContext, ROLES_PROPERTY)),
            uuidSet(property(requestContext, ROLE_IDS_PROPERTY)),
            csv(property(requestContext, PERMISSIONS_PROPERTY)),
            uuidSet(property(requestContext, BRANCH_IDS_PROPERTY)),
            Boolean.TRUE.equals(requestContext.getProperty(PLATFORM_PROPERTY)));
        tenantContext.setServiceToken(property(requestContext, SERVICE_TOKEN_PROPERTY));
    }

    private static String property(ContainerRequestContext requestContext, String name) {
        Object value = requestContext.getProperty(name);
        return value instanceof String text ? text : null;
    }

    private static UUID uuid(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return UUID.fromString(value.trim());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private static Set<UUID> uuidSet(String value) {
        return csv(value).stream().map(InProcessTenantContextFilter::uuid)
            .filter(java.util.Objects::nonNull)
            .collect(Collectors.toUnmodifiableSet());
    }

    private static Set<String> csv(String value) {
        if (value == null || value.isBlank()) {
            return Set.of();
        }
        return Arrays.stream(value.split(","))
            .map(String::trim)
            .filter(item -> !item.isEmpty())
            .collect(Collectors.toUnmodifiableSet());
    }
}
