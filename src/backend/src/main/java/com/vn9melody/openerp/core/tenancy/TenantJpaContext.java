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
 * (ADR-S19-005 / FEAT-56, reopened by ADR-S21-004 §8.2.1 / DES-ARCH §19.2).
 *
 * <p><strong>Scale-out invariant (V-S21-89):</strong> the <em>only</em> tenant
 * source on the business path is the CDI {@link TenantRequestContext}
 * ({@code @RequestScoped}). There is no process-wide {@code static
 * ThreadLocal<UUID>} that a sibling request or worker thread could read. Each
 * entrypoint activates a CDI request context when needed, binds the tenant and
 * always restores the previous value and terminates a context it activated in a
 * {@code finally} block (retry/cancel safe). Nested scopes restore correctly and
 * worker threads never inherit another request's tenant.</p>
 *
 * <p>The {@link #TEST_FALLBACK_TENANT} below is deliberately <em>not</em> on the
 * business path: it is consulted only when no Arc container exists at all
 * (plain unit-test/utility wrappers outside Quarkus). It never overrides the
 * request-scoped value whenever CDI is present.</p>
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

    /** No-CDI test fallback only; never read while an Arc container is available. */
    private static final ThreadLocal<UUID> TEST_FALLBACK_TENANT = new ThreadLocal<>();

    private TenantJpaContext() {
    }

    /**
     * Runs {@code work} with the given tenant bound for Hibernate routing.
     * Restores the previous request-scoped tenant and terminates a context this
     * call activated, in {@code finally}.
     */
    public static <T> T withTenant(UUID tenantId, Supplier<T> work) {
        Objects.requireNonNull(tenantId, "tenantId is required for tenant-scoped JPA work");
        Objects.requireNonNull(work, "work is required");
        ArcContainer container = Arc.container();
        if (container == null) {
            return withTestFallback(tenantId, work);
        }
        ManagedContext requestContext = container.requestContext();
        boolean activated = !requestContext.isActive();
        if (activated) {
            requestContext.activate();
        }
        TenantRequestContext tenantContext = container.instance(TenantRequestContext.class).get();
        UUID previousTenant = tenantContext.getTenantId();
        tenantContext.setTenantId(tenantId);
        try {
            return work.get();
        } finally {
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
     * request context but <em>no</em> tenant: the request-scoped tenant is
     * explicitly cleared and restored, so a platform job entered from an active
     * tenant request cannot read that tenant's connection. Quarkus' tenant
     * identifier resolver only consults a {@code TenantResolver} while a request
     * context is active; without this wrapper background threads fail with
     * "no tenant identifier specified".
     */
    public static <T> T withPlatformContext(Supplier<T> work) {
        Objects.requireNonNull(work, "work is required");
        ArcContainer container = Arc.container();
        if (container == null) {
            UUID previous = TEST_FALLBACK_TENANT.get();
            TEST_FALLBACK_TENANT.remove();
            try {
                return work.get();
            } finally {
                if (previous == null) {
                    TEST_FALLBACK_TENANT.remove();
                } else {
                    TEST_FALLBACK_TENANT.set(previous);
                }
            }
        }
        ManagedContext requestContext = container.requestContext();
        boolean activated = !requestContext.isActive();
        if (activated) {
            requestContext.activate();
        }
        TenantRequestContext tenantContext = container.instance(TenantRequestContext.class).get();
        UUID previousTenant = tenantContext.getTenantId();
        tenantContext.setTenantId(null);
        try {
            return work.get();
        } finally {
            tenantContext.setTenantId(previousTenant);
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

    /** Current tenant from the CDI request scope (or the no-CDI test fallback). */
    public static UUID currentTenantId() {
        ArcContainer container = Arc.container();
        if (container == null) {
            return TEST_FALLBACK_TENANT.get();
        }
        ManagedContext requestContext = container.requestContext();
        if (!requestContext.isActive()) {
            // No active request: a tenant must never be inferred from a worker
            // thread local. Callers that need one open withTenant explicitly.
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

    private static <T> T withTestFallback(UUID tenantId, Supplier<T> work) {
        UUID previous = TEST_FALLBACK_TENANT.get();
        TEST_FALLBACK_TENANT.set(tenantId);
        try {
            return work.get();
        } finally {
            if (previous == null) {
                TEST_FALLBACK_TENANT.remove();
            } else {
                TEST_FALLBACK_TENANT.set(previous);
            }
        }
    }
}
