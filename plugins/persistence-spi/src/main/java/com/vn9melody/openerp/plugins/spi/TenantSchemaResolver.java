package com.vn9melody.openerp.plugins.spi;

import com.vn9melody.openerp.plugins.spi.SchemaValidatorBridge;
import com.vn9melody.openerp.plugins.spi.TenantContextBridge;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.Locale;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Resolves the physical schema of a plugin for an authenticated tenant
 * (DES-DB-S21-001 0.15 §17.1.1, DES-ARCH 0.16 §19.2).
 *
 * <p>The pair {@code (tenant, plugin)} comes from the request that has already
 * been authenticated. No schema/table/column name is read from a body, header
 * or manifest string: the identifier is computed from the tenant UUID and the
 * configured plugin key, validated against {@link #SCHEMA_PATTERN}, then checked
 * against the tenant/plugin registry. A failed check is fail-closed — it never
 * falls back to another tenant or to a public schema.</p>
 */
@ApplicationScoped
public class TenantSchemaResolver {

    /** {@code tenant_<id8>_<plugin>} — the only schema form Core will route to. */
    public static final Pattern SCHEMA_PATTERN = Pattern.compile("^tenant_[0-9a-f]{8}_[a-z0-9-]+$");

    /** Plugin keys are lower-case ASCII identifiers; hyphens are allowed. */
    private static final Pattern PLUGIN_PATTERN = Pattern.compile("^[a-z0-9][a-z0-9-]{0,62}$");

    /**
     * Computes the schema without a registry check. Used for provisioning,
     * fixtures and the PoC; request paths must call {@link #resolve(UUID, String)}.
     */
    public static String schemaFor(UUID tenantId, String pluginKey) {
        requirePluginKey(pluginKey);
        if (tenantId == null) {
            throw invalid("tenant is required for schema resolution");
        }
        String id8 = tenantId.toString().replace("-", "").substring(0, 8).toLowerCase(Locale.ROOT);
        String schema = "tenant_" + id8 + "_" + pluginKey;
        if (!SCHEMA_PATTERN.matcher(schema).matches()) {
            throw invalid("resolved schema identifier is not valid");
        }
        return schema;
    }

    /** Resolves and validates a schema for an authenticated tenant/plugin pair. */
    public String resolve(UUID tenantId, String pluginKey) {
        String schema = schemaFor(tenantId, pluginKey);
        if (!SchemaValidatorBridge.validate(tenantId, pluginKey, schema, SCHEMA_PATTERN)) {
            throw invalid("schema is not registered and active for this tenant and plugin");
        }
        return schema;
    }

    /** Resolves using the tenant already bound by the authenticated request. */
    public String resolveAuthenticated(String pluginKey) {
        UUID tenant = TenantContextBridge.currentTenantId();
        if (tenant == null) {
            throw invalid("tenant context is required for plugin schema routing");
        }
        return resolve(tenant, pluginKey);
    }

    /**
     * Fallback (option B) for a composite Hibernate tenant identifier
     * {@code <tenant>|<plugin>}. The plugin half is still validated as a
     * configured identifier, never accepted as free-form input.
     */
    public String resolveComposite(String tenantIdentifier, String defaultPluginKey) {
        if (tenantIdentifier == null || tenantIdentifier.isBlank()) {
            throw invalid("composite tenant identifier is required");
        }
        int separator = tenantIdentifier.indexOf('|');
        UUID tenantId;
        String pluginKey;
        try {
            tenantId = UUID.fromString(separator < 0 ? tenantIdentifier : tenantIdentifier.substring(0, separator));
            pluginKey = separator < 0 ? defaultPluginKey : tenantIdentifier.substring(separator + 1);
        } catch (IllegalArgumentException e) {
            throw invalid("composite tenant identifier is malformed");
        }
        return resolve(tenantId, pluginKey);
    }

    /** Parses a tenant identifier supplied by a tenant resolver. */
    public static UUID parseTenant(String tenantIdentifier) {
        if (tenantIdentifier == null || tenantIdentifier.isBlank()
            || TenantContextBridge.SHARED_TENANT_IDENTIFIER.equals(tenantIdentifier)) {
            throw invalid("tenant context is required for plugin schema routing");
        }
        try {
            return UUID.fromString(tenantIdentifier);
        } catch (IllegalArgumentException e) {
            throw invalid("tenant identifier is malformed");
        }
    }

    private static void requirePluginKey(String pluginKey) {
        if (pluginKey == null || !PLUGIN_PATTERN.matcher(pluginKey).matches()) {
            throw invalid("plugin key is not a valid identifier");
        }
    }

    private static SchemaResolutionException invalid(String message) {
        return new SchemaResolutionException(message);
    }
}
