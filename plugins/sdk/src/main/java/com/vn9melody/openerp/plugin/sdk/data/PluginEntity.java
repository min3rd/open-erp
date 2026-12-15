package com.vn9melody.openerp.plugin.sdk.data;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Compile-time entity registration metadata (ADR-S21-004 E1/E2). A plugin
 * entity annotated with this type is registered in the Entity Registry with
 * its owning plugin key, registry name, schema pattern and field allowlist.
 * The schema is resolved by the Core-provided {@code TenantSchemaResolver}
 * from the authenticated (tenant, plugin) pair; the plugin never sets
 * {@code search_path} or declares table/column strings for data access.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
public @interface PluginEntity {

    /** Owning plugin key; must match the authenticated service-token claim. */
    String pluginKey();

    /** Entity Registry name (stable identifier, not a table name). */
    String entityName();

    /** Expected tenant schema pattern validated by the Core resolver. */
    String schemaPattern() default "^tenant_[0-9a-f]{8}_[a-z0-9-]+$";

    /** Allowlisted entity fields exposed through the typed repository. */
    String[] allowedFields() default {};
}
