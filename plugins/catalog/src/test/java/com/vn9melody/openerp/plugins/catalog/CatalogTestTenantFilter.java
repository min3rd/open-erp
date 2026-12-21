package com.vn9melody.openerp.plugins.catalog;

import com.vn9melody.openerp.plugin.sdk.runtime.TenantContext;
import com.vn9melody.openerp.plugins.spi.TenantContextBridge;
import jakarta.annotation.Priority;
import jakarta.inject.Inject;
import jakarta.transaction.UserTransaction;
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
import org.jboss.logging.Logger;

/**
 * Test-only request/response filters for standalone catalog module tests.
 *
 * <p>Populates the SDK {@link TenantContext} and the persistence SPI tenant
 * bridge from emulated gateway headers, and wraps each request in the JTA
 * transaction the tenant connection provider requires (production Core
 * provides the equivalent request transaction in {@code TenantGucFilter}).</p>
 */
@Provider
@Priority(Priorities.AUTHENTICATION)
public class CatalogTestTenantFilter implements ContainerRequestFilter, ContainerResponseFilter {

    public static final String TENANT_HEADER = "X-Test-Tenant-Id";
    public static final String USER_HEADER = "X-Test-User-Id";
    public static final String PERMISSIONS_HEADER = "X-Test-Permissions";

    private static final Logger LOG = Logger.getLogger(CatalogTestTenantFilter.class);
    private static final ThreadLocal<UUID> CURRENT_TENANT = new ThreadLocal<>();
    private static final String TX_STARTED = "catalog.test.tx.started";
    private static volatile boolean bridgeInstalled;

    static {
        installBridge();
    }

    private static void installBridge() {
        if (!bridgeInstalled) {
            bridgeInstalled = true;
            TenantContextBridge.setTenantProvider(CURRENT_TENANT::get);
        }
    }

    @Inject
    TenantContext tenantContext;

    @Inject
    UserTransaction userTransaction;

    @Override
    public void filter(ContainerRequestContext requestContext) {
        installBridge();
        String tenant = requestContext.getHeaderString(TENANT_HEADER);
        if (tenant == null || tenant.isBlank()) {
            return;
        }
        UUID tenantId;
        UUID userId;
        try {
            tenantId = UUID.fromString(tenant.trim());
            String user = requestContext.getHeaderString(USER_HEADER);
            userId = user == null || user.isBlank() ? null : UUID.fromString(user.trim());
        } catch (IllegalArgumentException e) {
            return;
        }
        Set<String> permissions = split(requestContext.getHeaderString(PERMISSIONS_HEADER));
        tenantContext.set(tenantId, userId, Set.of("test-role"), Set.of(), permissions, Set.of(), false);
        CURRENT_TENANT.set(tenantId);
        try {
            userTransaction.begin();
            requestContext.setProperty(TX_STARTED, Boolean.TRUE);
        } catch (Exception e) {
            LOG.debugf("Catalog test request transaction could not start: %s", e.getMessage());
        }
    }

    @Override
    public void filter(ContainerRequestContext requestContext, ContainerResponseContext responseContext) {
        try {
            if (Boolean.TRUE.equals(requestContext.getProperty(TX_STARTED))) {
                try {
                    if (responseContext.getStatus() >= 400) {
                        userTransaction.rollback();
                    } else {
                        userTransaction.commit();
                    }
                } catch (Exception e) {
                    LOG.debugf("Catalog test request transaction finish failed: %s", e.getMessage());
                    try {
                        userTransaction.rollback();
                    } catch (Exception ignored) {
                        // no active transaction
                    }
                }
            }
        } finally {
            CURRENT_TENANT.remove();
        }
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
