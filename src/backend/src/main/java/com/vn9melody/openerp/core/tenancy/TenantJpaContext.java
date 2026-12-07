package com.vn9melody.openerp.core.tenancy;

import com.vn9melody.openerp.core.api.ApiException;
import com.vn9melody.openerp.core.api.ErrorCode;
import com.vn9melody.openerp.core.context.TenantRequestContext;
import io.quarkus.arc.Arc;
import io.quarkus.arc.ArcContainer;
import io.quarkus.arc.ManagedContext;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * Binds the tenant identity used by Hibernate multi-tenancy DATABASE routing
 * (ADR-S19-005 / FEAT-56).
 *
 * <p>Quarkus resolves the current tenant identifier only while a CDI request
 * context is active (see {@code HibernateCurrentTenantIdentifierResolver}).
 * HTTP requests already have that context because the tenant GUC filter sets
 * {@link TenantRequestContext}. Background jobs and integration tests often do
 * not, so {@link #withTenant(UUID, Supplier)} activates a request context,
 * binds the tenant and restores the previous state afterwards.</p>
 *
 * <p>When no tenant is bound the shared datasource is used on purpose: platform
 * jobs, auth and bootstrap code run before any tenant exists. Tenant HTTP
 * endpoints stay fail-closed in {@code TenantGucFilter}; a dedicated tenant
 * whose registry row is missing/inactive is rejected by the connection routing
 * provider instead of falling back to the shared database.</p>
 */
public final class TenantJpaContext {

    /** Sentinel tenant identifier that maps to the shared (default) datasource. */
    public static final String SHARED_TENANT_IDENTIFIER = "__shared__";

    private static final ThreadLocal<UUID> EXPLICIT_TENANT = new ThreadLocal<>();

    private TenantJpaContext() {
    }

    /**
     * Runs {@code work} with the given tenant bound for Hibernate routing.
     * Restores the previous request context and tenant afterwards.
     */
    public static <T> T withTenant(UUID tenantId, Supplier<T> work) {
        Objects.requireNonNull(tenantId, "tenantId is required for tenant-scoped JPA work");
        Objects.requireNonNull(work, "work is required");
        ArcContainer container = Arc.container();
        if (container == null) {
            return withThreadLocalOnly(tenantId, work);
        }
        ManagedContext requestContext = container.requestContext();
        boolean activated = !requestContext.isActive();
        if (activated) {
            requestContext.activate();
        }
        TenantRequestContext tenantContext = container.instance(TenantRequestContext.class).get();
        UUID previousTenant = tenantContext.getTenantId();
        UUID previousExplicit = EXPLICIT_TENANT.get();
        tenantContext.setTenantId(tenantId);
        EXPLICIT_TENANT.set(tenantId);
        try {
            return work.get();
        } finally {
            if (previousExplicit == null) {
                EXPLICIT_TENANT.remove();
            } else {
                EXPLICIT_TENANT.set(previousExplicit);
            }
            tenantContext.setTenantId(previousTenant);
            if (activated) {
                requestContext.terminate();
            }
        }
    }

    public static void runAsTenant(UUID tenantId, Runnable work) {
        Objects.requireNonNull(work, "work is required");
        withTenant(tenantId, () -> {
            work.run();
            return null;
        });
    }

    /**
     * Runs platform-global work (background jobs, bootstrap) with an active CDI
     * request context but no tenant, so Hibernate resolves the shared sentinel.
     * Quarkus' tenant identifier resolver only consults a {@code TenantResolver}
     * while a request context is active; without this wrapper background job
     * threads fail with "no tenant identifier specified".
     */
    public static <T> T withPlatformContext(Supplier<T> work) {
        Objects.requireNonNull(work, "work is required");
        ArcContainer container = Arc.container();
        if (container == null) {
            return work.get();
        }
        ManagedContext requestContext = container.requestContext();
        boolean activated = !requestContext.isActive();
        if (activated) {
            requestContext.activate();
        }
        try {
            return work.get();
        } finally {
            if (activated) {
                requestContext.terminate();
            }
        }
    }

    public static void runWithPlatformContext(Runnable work) {
        Objects.requireNonNull(work, "work is required");
        withPlatformContext(() -> {
            work.run();
            return null;
        });
    }

    /** Current tenant from the explicit scope, request context or thread-local, if any. */
    public static UUID currentTenantId() {
        UUID explicit = EXPLICIT_TENANT.get();
        if (explicit != null) {
            return explicit;
        }
        ArcContainer container = Arc.container();
        if (container == null) {
            return null;
        }
        ManagedContext requestContext = container.requestContext();
        if (!requestContext.isActive()) {
            return null;
        }
        try {
            return container.instance(TenantRequestContext.class).get().getTenantId();
        } catch (RuntimeException e) {
            return null;
        }
    }

    /**
     * Fail-closed accessor for call sites that must never run without a tenant.
     * HTTP tenant endpoints are rejected earlier by {@code TenantGucFilter}.
     */
    public static UUID requireTenantId() {
        UUID tenantId = currentTenantId();
        if (tenantId == null) {
            throw new ApiException(400, ErrorCode.TENANT_CONTEXT_REQUIRED,
                "Tenant context is required for this operation");
        }
        return tenantId;
    }

    private static <T> T withThreadLocalOnly(UUID tenantId, Supplier<T> work) {
        UUID previous = EXPLICIT_TENANT.get();
        EXPLICIT_TENANT.set(tenantId);
        try {
            return work.get();
        } finally {
            if (previous == null) {
                EXPLICIT_TENANT.remove();
            } else {
                EXPLICIT_TENANT.set(previous);
            }
        }
    }
}
