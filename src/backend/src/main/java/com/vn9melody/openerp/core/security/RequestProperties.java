package com.vn9melody.openerp.core.security;

/**
 * Request-scoped property names shared between Core filters
 * ({@link TenantGucFilter} → {@code ModuleAccessFilter} → module resources)
 * for Sprint 22 module/public-surface routing (DES-ARCH-S22-001 §3.1).
 */
public final class RequestProperties {

    /** Module key carried by a verified PUBLIC_SURFACE token. */
    public static final String PUBLIC_MODULE_KEY = "openerp.public.module-key";
    /** Scope reference (form slug / device code) carried by a PUBLIC_SURFACE token. */
    public static final String PUBLIC_SCOPE_REF = "openerp.public.scope-ref";
    /** True when the current request is authenticated by a PUBLIC_SURFACE token. */
    public static final String PUBLIC_SURFACE = "openerp.public.surface";
    /** True when a platform token runs on the catalog system-admin surface. */
    public static final String PLATFORM_MODULE_ADMIN = "openerp.platform.module-admin";
    /** Owning module key resolved by {@code ModuleAccessFilter}. */
    public static final String MODULE_KEY = "openerp.module.key";
    /** Tenant id bound to the request transaction by {@link TenantGucFilter}. */
    public static final String TX_TENANT = "openerp.tenant.guc.tx.tenant";
    /** Marker for mutating requests (read-your-writes routing). */
    public static final String TX_MUTATION = "openerp.tenant.guc.tx.mutation";

    private RequestProperties() {
    }
}
