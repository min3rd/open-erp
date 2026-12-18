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

    /**
     * Optional provider registered by Core at startup ({@code TenantJpaContext::currentTenantId}).
     * Reflection alone can fail under Quarkus' layered class loaders because this SPI
     * class lives in a parent class loader that cannot see application classes; Core
     * registers the provider directly instead.
     */
    private static volatile java.util.function.Supplier<UUID> tenantProvider;

    private TenantContextBridge() {
    }

    /** Core registers its request-scoped tenant reader once at startup. */
    public static void setTenantProvider(java.util.function.Supplier<UUID> provider) {
        tenantProvider = provider;
    }

    public static UUID currentTenantId() {
        java.util.function.Supplier<UUID> provider = tenantProvider;
        if (provider != null) {
            try {
                return provider.get();
            } catch (RuntimeException ignored) {
                // fall through to the legacy lookup/local fallback
            }
        }
        try {
            ClassLoader tccl = Thread.currentThread().getContextClassLoader();
            Class<?> core = Class.forName("com.vn9melody.openerp.core.tenancy.TenantJpaContext",
                    false, tccl != null ? tccl : TenantContextBridge.class.getClassLoader());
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
