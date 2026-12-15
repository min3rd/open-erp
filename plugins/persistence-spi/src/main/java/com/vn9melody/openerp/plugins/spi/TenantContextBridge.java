package com.vn9melody.openerp.plugins.spi;

import java.util.Objects;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * SPI-facing tenant context bridge.
 *
 * <p>In the Core backend the real, CDI request-scoped
 * {@code com.vn9melody.openerp.core.tenancy.TenantJpaContext} is present and is
 * the only tenant source — this bridge delegates to it by name so no duplicate
 * class shadows it during CDI discovery. In a plugin application (no backend
 * classes) the bridge uses an explicitly bound local value; a plugin entry
 * point binds the authenticated tenant with {@link #withTenant} and it is
 * always restored in {@code finally}. No tenant is ever read from a body or
 * header by the resolver itself.</p>
 */
public final class TenantContextBridge {

    public static final String SHARED_TENANT_IDENTIFIER = "__shared__";

    private static final ThreadLocal<UUID> LOCAL_TENANT = new ThreadLocal<>();

    private TenantContextBridge() {
    }

    public static UUID currentTenantId() {
        try {
            Class<?> core = Class.forName("com.vn9melody.openerp.core.tenancy.TenantJpaContext");
            Object value = core.getMethod("currentTenantId").invoke(null);
            return value instanceof UUID ? (UUID) value : null;
        } catch (Exception | LinkageError noCoreContext) {
            return LOCAL_TENANT.get();
        }
    }

    public static <T> T withTenant(UUID tenantId, Supplier<T> work) {
        Objects.requireNonNull(tenantId, "tenantId is required for tenant-scoped work");
        Objects.requireNonNull(work, "work is required");
        UUID previous = LOCAL_TENANT.get();
        LOCAL_TENANT.set(tenantId);
        try {
            return work.get();
        } finally {
            if (previous == null) {
                LOCAL_TENANT.remove();
            } else {
                LOCAL_TENANT.set(previous);
            }
        }
    }

    /** Test-only cleanup; production callers use the {@code finally} in withTenant. */
    public static void clear() {
        LOCAL_TENANT.remove();
    }
}
