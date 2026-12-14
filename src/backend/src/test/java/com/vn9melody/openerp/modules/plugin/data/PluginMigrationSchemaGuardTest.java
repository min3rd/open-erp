package com.vn9melody.openerp.modules.plugin.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.UUID;
import org.junit.jupiter.api.Test;

/**
 * Sprint 21 / TASK-605 guard: the migration executor must never run DDL
 * against a shared/foreign schema (for example the legacy
 * {@code storage_schema=public} seed row). This test is a plain JUnit test so
 * the guard is covered even when the Quarkus test application is busy with
 * another module build.
 */
public class PluginMigrationSchemaGuardTest {

    @Test
    void rejectsPublicSchemaBeforeTouchingTheDatabase() {
        PluginMigrationExecutor executor = new PluginMigrationExecutor();
        PluginDataException error = assertThrows(PluginDataException.class,
                () -> executor.migrate(UUID.randomUUID(), "guard", "1.0.0", null, null, "public"));
        assertEquals(PluginDataException.Code.INVALID_QUERY, error.code());
        assertEquals("PLUGIN_DATA_MIGRATION_SCHEMA_INVALID:public", error.getMessage());
    }

    @Test
    void rejectsSchemaWithoutTenantPrefix() {
        PluginMigrationExecutor executor = new PluginMigrationExecutor();
        PluginDataException error = assertThrows(PluginDataException.class,
                () -> executor.rollback(UUID.randomUUID(), "guard", "1.0.0", null, null,
                        "other_schema", "1.0.0"));
        assertEquals(PluginDataException.Code.INVALID_QUERY, error.code());
    }
}
