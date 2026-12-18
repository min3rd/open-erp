package com.vn9melody.openerp.core.tenancy;

import com.vn9melody.openerp.core.api.ApiException;
import com.vn9melody.openerp.core.api.ErrorCode;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Core-owned schema resolver for the unified Sprint 22 schema
 * (ADR-S22-003 D-020; DES-DB-S22-001): every tenant and module resolves to
 * the single {@code public} schema with {@code tenant_id} + FORCE RLS.
 *
 * <p>This class is standalone (it does not extend
 * {@code com.vn9melody.openerp.plugins.spi.TenantSchemaResolver}) so the SPI
 * bean remains the single injection candidate for the module persistence-unit
 * adapters while Core keeps its canonical exception type and fail-closed
 * validation.</p>
 */
@ApplicationScoped
public class TenantSchemaResolver {

    public static final String PUBLIC_SCHEMA = "public";
    private static final Pattern MODULE_KEY_PATTERN = Pattern.compile("^[a-z0-9][a-z0-9-]{0,62}$");

    /**
     * Validates the tenant/module pair and returns the unified schema. Kept as
     * a static helper for call sites that only need the validated value.
     */
    public static String schemaFor(UUID tenantId, String moduleKey) {
        if (tenantId == null || moduleKey == null || !MODULE_KEY_PATTERN.matcher(moduleKey).matches()) {
            throw new ApiException(403, ErrorCode.TENANT_CONTEXT_INVALID,
                    "invalid tenant or module key");
        }
        return PUBLIC_SCHEMA;
    }

    public String resolve(UUID tenantId, String moduleKey) {
        return schemaFor(tenantId, moduleKey);
    }

    public String resolveAuthenticated(String moduleKey) {
        return resolve(TenantJpaContext.requireTenantId(), moduleKey);
    }

    public String resolveComposite(String tenantIdentifier, String defaultModuleKey) {
        if (tenantIdentifier == null || tenantIdentifier.isBlank()) {
            throw new ApiException(403, ErrorCode.TENANT_CONTEXT_INVALID,
                    "composite tenant identifier is required");
        }
        int separator = tenantIdentifier.indexOf('|');
        UUID tenantId;
        String moduleKey;
        try {
            tenantId = UUID.fromString(separator < 0
                    ? tenantIdentifier : tenantIdentifier.substring(0, separator));
            moduleKey = separator < 0 ? defaultModuleKey : tenantIdentifier.substring(separator + 1);
        } catch (IllegalArgumentException e) {
            throw new ApiException(403, ErrorCode.TENANT_CONTEXT_INVALID,
                    "composite tenant identifier is malformed");
        }
        return resolve(tenantId, moduleKey);
    }

    /** Core-owned exception type for call sites that parse a tenant identifier. */
    public static UUID parseTenant(String tenantIdentifier) {
        if (tenantIdentifier == null || tenantIdentifier.isBlank()
                || TenantJpaContext.SHARED_TENANT_IDENTIFIER.equals(tenantIdentifier)) {
            throw new ApiException(403, ErrorCode.TENANT_CONTEXT_INVALID,
                    "tenant context is required for schema routing");
        }
        String raw = tenantIdentifier;
        int separator = raw.indexOf('|');
        if (separator > 0) {
            raw = raw.substring(0, separator);
        }
        try {
            return UUID.fromString(raw);
        } catch (IllegalArgumentException e) {
            throw new ApiException(403, ErrorCode.TENANT_CONTEXT_INVALID,
                    "tenant identifier is malformed");
        }
    }
}
