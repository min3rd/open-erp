package com.vn9melody.openerp.plugins.spi;

import jakarta.enterprise.inject.spi.CDI;
import jakarta.enterprise.inject.Instance;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * SPI-facing registry validation bridge.
 *
 * <p>The Core backend owns the database-backed, {@code @ApplicationScoped}
 * {@code TenantSchemaRegistryValidator}; this bridge resolves it through CDI by
 * type name (never embedding a duplicate class in the SPI jar, which would
 * shadow the Core bean during discovery). In a plugin application with no Core
 * bean, the fail-closed pattern check is used; production plugins must provide
 * the Core-backed validator before {@code DIRECT} mode is enabled (tranche
 * TASK-634/635/636).</p>
 */
public final class SchemaValidatorBridge {

    private static final String CORE_VALIDATOR = "com.vn9melody.openerp.core.registry.TenantSchemaRegistryValidator";

    private SchemaValidatorBridge() {
    }

    public static boolean validate(UUID tenantId, String pluginKey, String schema, Pattern schemaPattern) {
        if (tenantId == null || pluginKey == null || pluginKey.isBlank() || schema == null) {
            return false;
        }
        try {
            Class<?> type = Class.forName(CORE_VALIDATOR);
            @SuppressWarnings({"unchecked", "rawtypes"})
            Instance<Object> instance = (Instance<Object>) (Instance) CDI.current().select(type);
            if (instance.isUnsatisfied()) {
                return schemaPattern.matcher(schema).matches();
            }
            Object validator = instance.get();
            Object result = type.getMethod("validate", UUID.class, String.class, String.class)
                .invoke(validator, tenantId, pluginKey, schema);
            return Boolean.TRUE.equals(result);
        } catch (Exception | LinkageError noCoreValidator) {
            // Plugin runtime / plain unit test: fail-closed pattern check only.
            return schemaPattern.matcher(schema).matches();
        }
    }
}
