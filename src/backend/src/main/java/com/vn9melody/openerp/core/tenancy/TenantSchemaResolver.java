package com.vn9melody.openerp.core.tenancy;

import com.vn9melody.openerp.core.api.ApiException;
import com.vn9melody.openerp.core.api.ErrorCode;
import com.vn9melody.openerp.core.registry.TenantSchemaRegistryValidator;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.util.Locale;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Core adapter over the shared {@code plugin-persistence-spi} resolver.
 *
 * <p>All schema derivation/validation logic lives in the SPI artifact (one
 * source for backend + 9 plugins, R-S21-28). This adapter keeps the canonical
 * Core exception type and the database-backed registry check on the backend
 * path; the SPI class is used directly by plugins.</p>
 */
@ApplicationScoped
public class TenantSchemaResolver extends com.vn9melody.openerp.plugins.spi.TenantSchemaResolver {

    @Inject
    TenantSchemaRegistryValidator registryValidator;

    private static final Pattern PLUGIN_PATTERN = Pattern.compile("^[a-z0-9][a-z0-9-]{0,62}$");

    /** Hides the SPI static helper so Core call sites keep the canonical exception. */
    public static String schemaFor(UUID tenantId, String pluginKey) {
        if (pluginKey == null || !PLUGIN_PATTERN.matcher(pluginKey).matches() || tenantId == null) {
            throw new ApiException(403, ErrorCode.TENANT_CONTEXT_INVALID, "invalid tenant or plugin key");
        }
        String id8 = tenantId.toString().replace("-", "").substring(0, 8).toLowerCase(Locale.ROOT);
        String schema = "tenant_" + id8 + "_" + pluginKey;
        if (!SCHEMA_PATTERN.matcher(schema).matches()) {
            throw new ApiException(403, ErrorCode.TENANT_CONTEXT_INVALID, "resolved schema identifier is not valid");
        }
        return schema;
    }

    @Override
    public String resolve(UUID tenantId, String pluginKey) {
        String schema = schemaFor(tenantId, pluginKey);
        if (!registryValidator.validate(tenantId, pluginKey, schema)) {
            throw new ApiException(403, ErrorCode.TENANT_CONTEXT_INVALID,
                "schema is not registered and active for this tenant and plugin");
        }
        return schema;
    }

    @Override
    public String resolveAuthenticated(String pluginKey) {
        return resolve(TenantJpaContext.requireTenantId(), pluginKey);
    }

    @Override
    public String resolveComposite(String tenantIdentifier, String defaultPluginKey) {
        if (tenantIdentifier == null || tenantIdentifier.isBlank()) {
            throw new ApiException(403, ErrorCode.TENANT_CONTEXT_INVALID, "composite tenant identifier is required");
        }
        int separator = tenantIdentifier.indexOf('|');
        UUID tenantId;
        String pluginKey;
        try {
            tenantId = UUID.fromString(separator < 0 ? tenantIdentifier : tenantIdentifier.substring(0, separator));
            pluginKey = separator < 0 ? defaultPluginKey : tenantIdentifier.substring(separator + 1);
        } catch (IllegalArgumentException e) {
            throw new ApiException(403, ErrorCode.TENANT_CONTEXT_INVALID, "composite tenant identifier is malformed");
        }
        return resolve(tenantId, pluginKey);
    }

    /** Core-owned exception type for call sites that parse a tenant identifier. */
    public static UUID parseTenant(String tenantIdentifier) {
        if (tenantIdentifier == null || tenantIdentifier.isBlank()
            || TenantJpaContext.SHARED_TENANT_IDENTIFIER.equals(tenantIdentifier)) {
            throw new ApiException(403, ErrorCode.TENANT_CONTEXT_INVALID,
                "tenant context is required for plugin schema routing");
        }
        try {
            return UUID.fromString(tenantIdentifier);
        } catch (IllegalArgumentException e) {
            throw new ApiException(403, ErrorCode.TENANT_CONTEXT_INVALID, "tenant identifier is malformed");
        }
    }
}
