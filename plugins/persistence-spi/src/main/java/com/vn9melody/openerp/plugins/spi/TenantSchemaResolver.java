package com.vn9melody.openerp.plugins.spi;

import jakarta.enterprise.context.ApplicationScoped;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Resolves the physical schema for an authenticated tenant/module pair.
 *
 * <p>Sprint 22 (ADR-S22-003 §2.4): all modules share the single {@code public}
 * schema with {@code tenant_id} + FORCE RLS. No per-tenant/per-module schema is
 * created or looked up in the database. The resolver remains fail-closed: the
 * tenant id must be present and the module key must be a valid identifier.</p>
 */
@ApplicationScoped
public class TenantSchemaResolver {

    /** The single unified schema (ADR-S22-003 D-020). */
    public static final String PUBLIC_SCHEMA = "public";

    /** Module keys are lower-case ASCII identifiers; hyphens are allowed. */
    private static final Pattern MODULE_KEY_PATTERN = Pattern.compile("^[a-z0-9][a-z0-9-]{0,62}$");

    /** Resolves and validates the schema for an authenticated tenant/module pair. */
    public String resolve(UUID tenantId, String moduleKey) {
        if (tenantId == null) {
            throw invalid("tenant is required for schema resolution");
        }
        requireModuleKey(moduleKey);
        return PUBLIC_SCHEMA;
    }

    /** Resolves using the tenant already bound by the authenticated request. */
    public String resolveAuthenticated(String moduleKey) {
        UUID tenant = TenantContextBridge.currentTenantId();
        if (tenant == null) {
            throw invalid("tenant context is required for schema resolution");
        }
        return resolve(tenant, moduleKey);
    }

    /**
     * Backward-compatible alias for a composite Hibernate tenant identifier
     * {@code <tenant>|<module>} or a plain tenant UUID.
     */
    public String resolveComposite(String tenantIdentifier, String defaultModuleKey) {
        if (tenantIdentifier == null || tenantIdentifier.isBlank()) {
            throw invalid("tenant identifier is required");
        }
        int separator = tenantIdentifier.indexOf('|');
        UUID tenantId;
        String moduleKey;
        try {
            tenantId = UUID.fromString(separator < 0 ? tenantIdentifier : tenantIdentifier.substring(0, separator));
            moduleKey = separator < 0 ? defaultModuleKey : tenantIdentifier.substring(separator + 1);
        } catch (IllegalArgumentException e) {
            throw invalid("tenant identifier is malformed");
        }
        return resolve(tenantId, moduleKey);
    }

    /** Parses a tenant identifier supplied by a tenant resolver. */
    public static UUID parseTenant(String tenantIdentifier) {
        if (tenantIdentifier == null || tenantIdentifier.isBlank()
            || TenantContextBridge.SHARED_TENANT_IDENTIFIER.equals(tenantIdentifier)) {
            throw invalid("tenant context is required for schema resolution");
        }
        String raw = tenantIdentifier;
        int separator = raw.indexOf('|');
        if (separator > 0) {
            raw = raw.substring(0, separator);
        }
        try {
            return UUID.fromString(raw);
        } catch (IllegalArgumentException e) {
            throw invalid("tenant identifier is malformed");
        }
    }

    private static void requireModuleKey(String moduleKey) {
        if (moduleKey == null || !MODULE_KEY_PATTERN.matcher(moduleKey).matches()) {
            throw invalid("module key is not a valid identifier");
        }
    }

    private static SchemaResolutionException invalid(String message) {
        return new SchemaResolutionException(message);
    }
}
