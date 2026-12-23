package com.vn9melody.openerp.plugins.crm.db;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vn9melody.openerp.plugins.crm.support.CrmDbTestSupport;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * TASK-805 integration test on real PostgreSQL 16: Flyway V12.14.0/V12.15.0
 * applied on a database already migrated to V12.13.0, the additive schema
 * delta (exactly the 41 crm_* tables, nothing else created/dropped, previous
 * migration history untouched), the tenant_modules backfill (11 modules per
 * tenant, system tenant untouched, existing CRM disabled/enabled rows
 * preserved) and idempotency of the V12.15.0 seed.
 *
 * <p>Uses the dedicated database {@code openerp_test_s14_805_backfill}; no H2,
 * no mocks, no shared database.</p>
 */
class CrmMigrationBackfillIntegrationTest {

    private static final String DB =
            System.getProperty("crm.db.backfill", "openerp_test_s14_805_backfill");
    private static final UUID SYSTEM_TENANT =
            UUID.fromString("00000000-0000-0000-0000-000000000001");

    @AfterAll
    static void cleanup() {
        CrmDbTestSupport.dropDatabaseQuietly(DB);
    }

    @Test
    @DisplayName("V12.14.0/V12.15.0 additive từ DB V12.13.0: 41 bảng crm_*, 11 module/tenant, giữ CRM đã tắt, history cũ không đổi")
    void additiveMigrationsBackfillElevenModulesPerTenant() throws Exception {
        CrmDbTestSupport.recreateDatabase(DB);
        CrmDbTestSupport.migrate(DB, "12.11.0");

        UUID tenantFresh = createTenant("bf-fresh");
        UUID tenantEnabled = createTenant("bf-enabled");
        UUID tenantDisabled = createTenant("bf-disabled");

        // V12.12.0 backfills the 10 existing modules for every non-system tenant.
        CrmDbTestSupport.migrate(DB, "12.13.0");
        for (UUID tenant : List.of(tenantFresh, tenantEnabled, tenantDisabled)) {
            assertEquals(10L, CrmDbTestSupport.countAsOwner(DB,
                    "SELECT count(*) FROM public.tenant_modules WHERE tenant_id = ?", tenant),
                    "V12.12.0 must backfill the 10 existing modules");
        }
        assertEquals(0L, CrmDbTestSupport.countAsOwner(DB,
                "SELECT count(*) FROM public.tenant_modules WHERE tenant_id = ?", SYSTEM_TENANT));
        assertEquals(0L, CrmDbTestSupport.countAsOwner(DB,
                "SELECT count(*) FROM pg_class c JOIN pg_namespace n ON n.oid = c.relnamespace "
                        + "WHERE n.nspname = 'public' AND c.relkind = 'r' AND c.relname LIKE 'crm\\_%'"),
                "No CRM table may exist before V12.14.0");

        // Pre-existing CRM rows: enabled by tenant admin / disabled by platform.
        try (Connection owner = CrmDbTestSupport.ownerConnection(DB)) {
            insertTenantModule(owner, tenantEnabled, "crm", "ACTIVE", "TENANT_ADMIN",
                    "2026-12-01T00:00:00+00", null);
            insertTenantModule(owner, tenantDisabled, "crm", "INACTIVE", "PLATFORM",
                    null, "2026-12-02T00:00:00+00");
        }

        List<String> historyBefore = flywayHistoryRows();
        List<String> oldModulesBefore = oldModuleSnapshot();
        Set<String> tablesBefore = new HashSet<>(CrmDbTestSupport.publicBaseTables(DB));

        CrmDbTestSupport.migrate(DB, null);

        // --- Flyway history ---
        List<String> historyAfter = flywayHistoryRows();
        assertTrue(historyAfter.size() > historyBefore.size(),
                "V12.14.0/V12.15.0 must add flyway_schema_history rows");
        assertEquals(historyBefore, historyAfter.subList(0, historyBefore.size()),
                "Previously applied migration history (through V12.13.0) must remain unchanged");
        List<String> versions = CrmDbTestSupport.flywayVersions(DB);
        assertTrue(versions.contains("12.14.0"), "flyway_schema_history must contain V12.14.0");
        assertTrue(versions.contains("12.15.0"), "flyway_schema_history must contain V12.15.0");
        assertEquals(1L, CrmDbTestSupport.countAsOwner(DB,
                "SELECT count(*) FROM public.flyway_schema_history "
                        + "WHERE version = '12.14.0' AND success = true"));
        assertEquals(1L, CrmDbTestSupport.countAsOwner(DB,
                "SELECT count(*) FROM public.flyway_schema_history "
                        + "WHERE version = '12.15.0' AND success = true"));

        // --- Additive delta: exactly the 41 crm_* tables, nothing else created/dropped ---
        Set<String> tablesAfter = new HashSet<>(CrmDbTestSupport.publicBaseTables(DB));
        Set<String> created = new HashSet<>(tablesAfter);
        created.removeAll(tablesBefore);
        Set<String> dropped = new HashSet<>(tablesBefore);
        dropped.removeAll(tablesAfter);
        assertTrue(dropped.isEmpty(), "V12.14/V12.15 must not drop any table: " + dropped);
        assertEquals(41, created.size(), "V12.14 must create exactly 41 tables, got: " + created);
        assertTrue(created.stream().allMatch(t -> t.startsWith("crm_")),
                "Only crm_* tables may be created: " + created);
        assertEquals(new HashSet<>(CrmDbTestSupport.CRM_TABLES), created,
                "Created tables must equal the 41 designed crm_* tables");

        // --- Backfill: 11 modules per tenant, system tenant untouched ---
        for (UUID tenant : List.of(tenantFresh, tenantEnabled, tenantDisabled)) {
            assertEquals(11L, CrmDbTestSupport.countAsOwner(DB,
                    "SELECT count(*) FROM public.tenant_modules WHERE tenant_id = ?", tenant),
                    "Each tenant must have 11 module rows (10 existing + crm)");
            assertEquals(11L, CrmDbTestSupport.countAsOwner(DB,
                    "SELECT count(DISTINCT module_key) FROM public.tenant_modules WHERE tenant_id = ?",
                    tenant), "Module keys must be distinct");
            assertEquals(1L, CrmDbTestSupport.countAsOwner(DB,
                    "SELECT count(*) FROM public.tenant_modules WHERE tenant_id = ? AND module_key = 'crm'",
                    tenant), "CRM module row must exist");
        }
        assertEquals(0L, CrmDbTestSupport.countAsOwner(DB,
                "SELECT count(*) FROM public.tenant_modules WHERE tenant_id = ?", SYSTEM_TENANT),
                "System tenant must receive no CRM module row");

        // Fresh tenant: CRM ACTIVE/DEFAULT/enabled_at set, disabled_at NULL.
        assertEquals("ACTIVE", moduleField(tenantFresh, "status"));
        assertEquals("DEFAULT", moduleField(tenantFresh, "source"));
        assertNotNull(moduleField(tenantFresh, "enabled_at"));
        assertNull(moduleField(tenantFresh, "disabled_at"));
        assertEquals(10L, CrmDbTestSupport.countAsOwner(DB,
                "SELECT count(*) FROM public.tenant_modules WHERE tenant_id = ? "
                        + "AND module_key <> 'crm' AND status = 'ACTIVE' AND source = 'DEFAULT' "
                        + "AND enabled_at IS NOT NULL", tenantFresh));

        // Pre-enabled tenant: existing CRM row preserved (ON CONFLICT DO NOTHING).
        assertEquals("ACTIVE", moduleField(tenantEnabled, "status"));
        assertEquals("TENANT_ADMIN", moduleField(tenantEnabled, "source"));
        assertEquals(1L, CrmDbTestSupport.countAsOwner(DB,
                "SELECT count(*) FROM public.tenant_modules WHERE tenant_id = ? AND module_key = 'crm' "
                        + "AND enabled_at = TIMESTAMPTZ '2026-12-01 00:00:00+00'", tenantEnabled),
                "Pre-existing CRM enabled_at must not be overwritten");
        assertEquals(10L, CrmDbTestSupport.countAsOwner(DB,
                "SELECT count(*) FROM public.tenant_modules WHERE tenant_id = ? "
                        + "AND module_key <> 'crm' AND status = 'ACTIVE' AND source = 'DEFAULT' "
                        + "AND enabled_at IS NOT NULL", tenantEnabled));

        // Disabled tenant: CRM INACTIVE/PLATFORM preserved, never re-enabled.
        assertEquals("INACTIVE", moduleField(tenantDisabled, "status"));
        assertEquals("PLATFORM", moduleField(tenantDisabled, "source"));
        assertNull(moduleField(tenantDisabled, "enabled_at"));
        assertEquals(1L, CrmDbTestSupport.countAsOwner(DB,
                "SELECT count(*) FROM public.tenant_modules WHERE tenant_id = ? AND module_key = 'crm' "
                        + "AND disabled_at = TIMESTAMPTZ '2026-12-02 00:00:00+00'", tenantDisabled),
                "Pre-existing CRM disabled_at must not be overwritten");
        assertEquals(10L, CrmDbTestSupport.countAsOwner(DB,
                "SELECT count(*) FROM public.tenant_modules WHERE tenant_id = ? "
                        + "AND module_key <> 'crm' AND status = 'ACTIVE' AND source = 'DEFAULT' "
                        + "AND enabled_at IS NOT NULL", tenantDisabled));

        // The 10 existing module rows are byte-for-byte unchanged by V12.14/V12.15.
        assertEquals(oldModulesBefore, oldModuleSnapshot(),
                "Existing 10-module tenant_modules rows must not be modified");

        // --- Idempotent re-run of V12.15.0 (SQL file) and Flyway no-op ---
        List<String> allModulesAfter = tenantModuleSnapshot();
        int historyCount = historyAfter.size();
        CrmDbTestSupport.executeSqlFile(DB, "V12.15.0__crm_module_seed.sql");
        assertEquals(allModulesAfter, tenantModuleSnapshot(),
                "Re-running V12.15.0 must not change tenant_modules");
        CrmDbTestSupport.migrate(DB, null);
        assertEquals(historyCount, flywayHistoryRows().size(),
                "Re-running Flyway must not add history rows");
        assertEquals(allModulesAfter, tenantModuleSnapshot(),
                "Flyway no-op must not change tenant_modules");
    }

    @Test
    @DisplayName("Chạy lại V12.15.0 nhiều lần idempotent: không thêm/ghi đè tenant_modules, không đổi trạng thái CRM đã tắt")
    void rerunningSeedScriptIsIdempotent() throws Exception {
        CrmDbTestSupport.recreateDatabase(DB);
        CrmDbTestSupport.migrate(DB, null);
        UUID tenant = createTenant("bf-idem");
        // Tenant created after V12.15.0 has no tenant_modules rows yet (onboarding owns new tenants).
        assertEquals(0L, CrmDbTestSupport.countAsOwner(DB,
                "SELECT count(*) FROM public.tenant_modules WHERE tenant_id = ?", tenant));
        // Add the 10 existing modules as V12.12 would for an onboarded tenant, plus CRM disabled.
        try (Connection owner = CrmDbTestSupport.ownerConnection(DB)) {
            for (String key : List.of("catalog", "org-structure", "employee", "form", "workflow",
                    "attendance", "document-template", "in-app-notification", "office-webapp",
                    "inventory")) {
                insertTenantModule(owner, tenant, key, "ACTIVE", "DEFAULT",
                        "2026-12-01T00:00:00+00", null);
            }
            insertTenantModule(owner, tenant, "crm", "INACTIVE", "TENANT_ADMIN",
                    null, "2026-12-03T00:00:00+00");
        }
        List<String> snapshot = tenantModuleSnapshot();
        CrmDbTestSupport.executeSqlFile(DB, "V12.15.0__crm_module_seed.sql");
        CrmDbTestSupport.executeSqlFile(DB, "V12.15.0__crm_module_seed.sql");
        assertEquals(snapshot, tenantModuleSnapshot(),
                "Repeated V12.15.0 execution must be a no-op for existing rows");
        assertEquals(11L, CrmDbTestSupport.countAsOwner(DB,
                "SELECT count(*) FROM public.tenant_modules WHERE tenant_id = ?", tenant));
        assertEquals("INACTIVE", moduleField(tenant, "status"),
                "CRM disabled state must survive repeated seed execution");
    }

    // -----------------------------------------------------------------
    // Helpers
    // -----------------------------------------------------------------

    private static UUID createTenant(String prefix) throws SQLException {
        return CrmDbTestSupport.createTenant(DB, prefix);
    }

    private static void insertTenantModule(Connection connection, UUID tenantId, String moduleKey,
            String status, String source, String enabledAt, String disabledAt) throws SQLException {
        String sql = "INSERT INTO public.tenant_modules "
                + "(id, tenant_id, module_key, status, source, enabled_at, disabled_at) "
                + "VALUES (?, ?, ?, ?, ?, "
                + (enabledAt == null ? "NULL" : "?::timestamptz") + ", "
                + (disabledAt == null ? "NULL" : "?::timestamptz") + ")";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            int index = 1;
            ps.setObject(index++, UUID.randomUUID());
            ps.setObject(index++, tenantId);
            ps.setString(index++, moduleKey);
            ps.setString(index++, status);
            ps.setString(index++, source);
            if (enabledAt != null) {
                ps.setString(index++, enabledAt);
            }
            if (disabledAt != null) {
                ps.setString(index++, disabledAt);
            }
            ps.executeUpdate();
        }
    }

    private static String moduleField(UUID tenantId, String column) throws SQLException {
        try (Connection connection = CrmDbTestSupport.ownerConnection(DB)) {
            return CrmDbTestSupport.stringValue(connection,
                    "SELECT " + column + "::text FROM public.tenant_modules "
                            + "WHERE tenant_id = ? AND module_key = 'crm'", tenantId);
        }
    }

    private static List<String> flywayHistoryRows() throws SQLException {
        try (Connection connection = CrmDbTestSupport.ownerConnection(DB)) {
            return CrmDbTestSupport.strings(connection,
                    "SELECT installed_rank || '|' || version || '|' || script || '|' || "
                            + "coalesce(checksum::text, '') || '|' || success "
                            + "FROM public.flyway_schema_history ORDER BY installed_rank");
        }
    }

    private static List<String> tenantModuleSnapshot() throws SQLException {
        try (Connection connection = CrmDbTestSupport.ownerConnection(DB)) {
            return CrmDbTestSupport.strings(connection,
                    "SELECT tenant_id || '|' || module_key || '|' || status || '|' || source || '|' || "
                            + "coalesce(enabled_at::text, '') || '|' || coalesce(disabled_at::text, '') "
                            + "FROM public.tenant_modules ORDER BY tenant_id, module_key");
        }
    }

    private static List<String> oldModuleSnapshot() throws SQLException {
        try (Connection connection = CrmDbTestSupport.ownerConnection(DB)) {
            List<String> all = CrmDbTestSupport.strings(connection,
                    "SELECT tenant_id || '|' || module_key || '|' || status || '|' || source || '|' || "
                            + "coalesce(enabled_at::text, '') || '|' || coalesce(disabled_at::text, '') "
                            + "FROM public.tenant_modules ORDER BY tenant_id, module_key");
            List<String> filtered = new ArrayList<>();
            for (String row : all) {
                // row format: <tenant_id>|<module_key>|...
                String[] parts = row.split("\\|", -1);
                if (parts.length > 1 && !"crm".equals(parts[1])) {
                    filtered.add(row);
                }
            }
            return filtered;
        }
    }
}
