package com.vn9melody.openerp.db;

import com.vn9melody.openerp.tools.legacy.LegacySchemaMigrator;
import java.sql.Array;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Sprint 22 / W1: Flyway V12 on a fresh real PostgreSQL database, RLS
 * fail-closed semantics as the direct runtime role {@code openerp_app},
 * nullable catalog/system rows, tenant_modules isolation, contract views and
 * V12.12 backfill. No H2, no mocks.
 */
class UnifiedSchemaRlsTest {

    private static final String DB = "openerp_test_s22_w1_rls";
    private static final String BACKFILL_DB = "openerp_test_s22_w1_backfill";
    private static final UUID SYSTEM_TENANT = UUID.fromString(LegacySchemaMigrator.SYSTEM_TENANT_ID);

    /** Sprint 14 / TASK-805: the 41 crm_* tables created by V12.14.0 (DES-DB-S14-001 §3). */
    private static final List<String> CRM_TABLES = List.of(
            "crm_tenant_settings", "crm_lead_assignment_rules", "crm_duplicate_rules",
            "crm_pipelines", "crm_pipeline_stages", "crm_price_lists", "crm_price_list_items",
            "crm_sla_policies",
            "crm_accounts", "crm_leads", "crm_contacts", "crm_account_addresses",
            "crm_opportunities", "crm_credit_snapshots", "crm_quotations",
            "crm_quotation_versions", "crm_quotation_lines", "crm_contracts",
            "crm_sales_orders", "crm_sales_order_lines", "crm_contract_orders",
            "crm_payment_milestones", "crm_payment_receipts", "crm_payment_allocations",
            "crm_sales_returns", "crm_sales_return_lines", "crm_receivable_ledger",
            "crm_return_settlements", "crm_support_tickets", "crm_ticket_sla_events",
            "crm_csat_responses", "crm_activities", "crm_tasks",
            "crm_approval_history", "crm_field_diffs", "crm_lineage_edges",
            "crm_form_snapshots", "crm_workflow_links", "crm_document_links",
            "crm_email_logs", "crm_processed_events");

    private static String url;

    @BeforeAll
    static void migrateFreshDatabase() throws Exception {
        PostgresTestSupport.recreateDatabase(DB);
        PostgresTestSupport.migrate(DB, null);
        PostgresTestSupport.ensureAppPassword(DB);
        url = PostgresTestSupport.jdbcUrl(DB);
    }

    @AfterAll
    static void cleanup() {
        PostgresTestSupport.dropDatabaseQuietly(DB);
        PostgresTestSupport.dropDatabaseQuietly(BACKFILL_DB);
    }

    // -----------------------------------------------------------------
    // Helpers
    // -----------------------------------------------------------------

    private interface SqlWork<T> {
        T apply(Connection connection) throws SQLException;
    }

    private Connection owner() throws SQLException {
        return DriverManager.getConnection(url, PostgresTestSupport.USER, PostgresTestSupport.PASSWORD);
    }

    private Connection app() throws SQLException {
        return PostgresTestSupport.appConnection(DB);
    }

    private static void setTenant(Connection connection, Object tenantId) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(
                "SELECT set_config('app.current_tenant_id', ?, true), set_config('app.tenant_id', ?, true)")) {
            String value = tenantId == null ? "" : tenantId.toString();
            ps.setString(1, value);
            ps.setString(2, value);
            ps.execute();
        }
    }

    private <T> T inAppTransaction(Object tenantId, SqlWork<T> work) throws SQLException {
        try (Connection connection = app()) {
            connection.setAutoCommit(false);
            if (tenantId != null) {
                setTenant(connection, tenantId);
            }
            try {
                T result = work.apply(connection);
                connection.commit();
                return result;
            } catch (SQLException | RuntimeException e) {
                connection.rollback();
                throw e;
            }
        }
    }

    private long countInApp(Object tenantId, String sql, Object... params) throws SQLException {
        return inAppTransaction(tenantId, c -> countAs(c, sql, params));
    }

    private SQLException expectFailureInTransaction(Connection connection, String sql) throws SQLException {
        var savepoint = connection.setSavepoint();
        try (Statement st = connection.createStatement()) {
            st.executeUpdate(sql);
            Assertions.fail("Expected SQLException for: " + sql);
            return null;
        } catch (SQLException e) {
            connection.rollback(savepoint);
            return e;
        }
    }

    private UUID createTenant(String prefix) throws SQLException {
        UUID id = UUID.randomUUID();
        String slug = prefix + "-" + id.toString().substring(0, 8);
        try (Connection connection = owner();
             PreparedStatement ps = connection.prepareStatement(
                     "INSERT INTO tenants (id, slug, name, type) VALUES (?, ?, ?, 'BUSINESS')")) {
            ps.setObject(1, id);
            ps.setString(2, slug);
            ps.setString(3, "Tenant " + slug);
            ps.executeUpdate();
        }
        return id;
    }

    private void seedWarehouse(UUID id, UUID tenantId, String code) throws SQLException {
        try (Connection connection = owner();
             PreparedStatement ps = connection.prepareStatement(
                     "INSERT INTO public.warehouses (id, tenant_id, code, name) VALUES (?, ?, ?, ?)")) {
            ps.setObject(1, id);
            ps.setObject(2, tenantId);
            ps.setString(3, code);
            ps.setString(4, "Warehouse " + code);
            ps.executeUpdate();
        }
    }

    private void seedCatalogType(UUID id, UUID tenantId, String code) throws SQLException {
        try (Connection connection = owner();
             PreparedStatement ps = connection.prepareStatement(
                     "INSERT INTO public.catalog_types (id, tenant_id, code, name_key) VALUES (?, ?, ?, ?)")) {
            ps.setObject(1, id);
            ps.setObject(2, tenantId);
            ps.setString(3, code);
            ps.setString(4, "KEY_" + code);
            ps.executeUpdate();
        }
    }

    private void seedTenantModule(UUID id, UUID tenantId, String moduleKey, String status) throws SQLException {
        try (Connection connection = owner();
             PreparedStatement ps = connection.prepareStatement(
                     "INSERT INTO public.tenant_modules (id, tenant_id, module_key, status, source) "
                             + "VALUES (?, ?, ?, ?, 'DEFAULT')")) {
            ps.setObject(1, id);
            ps.setObject(2, tenantId);
            ps.setString(3, moduleKey);
            ps.setString(4, status);
            ps.executeUpdate();
        }
    }

    private void seedOutboxEvent(UUID id, UUID tenantId, UUID eventId) throws SQLException {
        try (Connection connection = owner();
             PreparedStatement ps = connection.prepareStatement(
                     "INSERT INTO public.module_outbox_events "
                             + "(id, tenant_id, event_id, event_type, source_module) "
                             + "VALUES (?, ?, ?, 'test.event', 'catalog')")) {
            ps.setObject(1, id);
            ps.setObject(2, tenantId);
            ps.setObject(3, eventId);
            ps.executeUpdate();
        }
    }

    private void seedEmployee(UUID id, UUID tenantId, String code, String fullName) throws SQLException {
        try (Connection connection = owner();
             PreparedStatement ps = connection.prepareStatement(
                     "INSERT INTO public.plg_employee_profiles (id, tenant_id, employee_code, full_name) "
                             + "VALUES (?, ?, ?, ?)")) {
            ps.setObject(1, id);
            ps.setObject(2, tenantId);
            ps.setString(3, code);
            ps.setString(4, fullName);
            ps.executeUpdate();
        }
    }

    private void seedBranch(UUID id, UUID tenantId, String code) throws SQLException {
        try (Connection connection = owner();
             PreparedStatement ps = connection.prepareStatement(
                     "INSERT INTO public.plg_organization_branches (id, tenant_id, code, name) "
                             + "VALUES (?, ?, ?, ?)")) {
            ps.setObject(1, id);
            ps.setObject(2, tenantId);
            ps.setString(3, code);
            ps.setString(4, "Branch " + code);
            ps.executeUpdate();
        }
    }

    private long countAs(Connection connection, String sql, Object... params) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                ps.setObject(i + 1, params[i]);
            }
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getLong(1);
            }
        }
    }

    private long countAsOwner(String sql, Object... params) throws SQLException {
        try (Connection connection = owner()) {
            return countAs(connection, sql, params);
        }
    }

    private boolean boolAsOwner(String sql, Object... params) throws SQLException {
        try (Connection connection = owner();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                ps.setObject(i + 1, params[i]);
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getBoolean(1);
            }
        }
    }

    private static List<String> expectedModuleTables() {
        Set<String> tables = new LinkedHashSet<>();
        for (List<String> values : LegacySchemaMigrator.MODULE_TABLES.values()) {
            tables.addAll(values);
        }
        tables.addAll(CRM_TABLES);
        tables.add("tenant_modules");
        tables.add("module_outbox_events");
        return new ArrayList<>(tables);
    }

    private static List<String> expectedViews() {
        return List.of(
                "api_catalog_type_v", "api_catalog_item_v", "api_employee_identity_v",
                "api_employee_assignment_v", "api_employee_profile_v", "api_form_response_v",
                "api_form_file_v", "api_org_branch_v", "api_org_department_v",
                "api_workflow_instance_v", "api_inventory_balance_v", "api_inventory_stock_v");
    }

    // -----------------------------------------------------------------
    // Tests
    // -----------------------------------------------------------------

    @Test
    @DisplayName("Flyway V12.0.0..V12.15.0 applies cleanly on an empty real PostgreSQL database")
    void flywayMigratesFromEmptyDatabase() throws SQLException {
        try (Connection connection = owner()) {
            long v12Count = countAs(connection,
                    "SELECT count(*) FROM flyway_schema_history WHERE success = true AND version IN ("
                            + "'12.0.0','12.1.0','12.2.0','12.3.0','12.4.0','12.5.0','12.6.0',"
                            + "'12.7.0','12.8.0','12.9.0','12.10.0','12.11.0','12.12.0',"
                            + "'12.13.0','12.14.0','12.15.0')");
            Assertions.assertEquals(16L, v12Count, "All 16 V12 migrations must be applied");

            List<String> tables = expectedModuleTables();
            Assertions.assertEquals(151, tables.size(),
                    "149 module tables (108 + 41 crm) + tenant_modules + module_outbox_events");
            Array array = connection.createArrayOf("text", tables.toArray());
            long present = countAs(connection,
                    "SELECT count(*) FROM pg_class c JOIN pg_namespace n ON n.oid = c.relnamespace "
                            + "WHERE n.nspname = 'public' AND c.relkind = 'r' AND c.relname = ANY (?)", array);
            Assertions.assertEquals(151L, present, "Every unified module table must exist in public");

            long rlsGaps = countAs(connection,
                    "SELECT count(*) FROM pg_class c JOIN pg_namespace n ON n.oid = c.relnamespace "
                            + "WHERE n.nspname = 'public' AND c.relkind = 'r' AND c.relname = ANY (?) "
                            + "AND (NOT c.relrowsecurity OR NOT c.relforcerowsecurity "
                            + "OR NOT EXISTS (SELECT 1 FROM pg_policy p WHERE p.polrelid = c.oid))", array);
            Assertions.assertEquals(0L, rlsGaps, "Every module table must have ENABLE+FORCE RLS and a policy");

            Assertions.assertEquals(41, CRM_TABLES.size(), "V12.14.0 defines 41 CRM tables");
            long crmPresent = countAs(connection,
                    "SELECT count(*) FROM pg_class c JOIN pg_namespace n ON n.oid = c.relnamespace "
                            + "WHERE n.nspname = 'public' AND c.relkind = 'r' "
                            + "AND c.relname LIKE 'crm\\_%'");
            Assertions.assertEquals(41L, crmPresent,
                    "Public schema must contain exactly 41 crm_* tables (no commission tables)");
            for (String crmTable : CRM_TABLES) {
                long crmPolicies = countAs(connection,
                        "SELECT count(*) FROM pg_policies WHERE schemaname = 'public' "
                                + "AND tablename = ? AND policyname = ?",
                        crmTable, "pol_" + crmTable + "_tenant");
                Assertions.assertEquals(1L, crmPolicies,
                        crmTable + " must have policy pol_" + crmTable + "_tenant");
            }

            for (String nullable : LegacySchemaMigrator.NULLABLE_TENANT_TABLES) {
                long policies = countAs(connection,
                        "SELECT count(*) FROM pg_policies WHERE schemaname = 'public' AND tablename = ?",
                        nullable);
                Assertions.assertTrue(policies >= 2L,
                        nullable + " must have separate SELECT and write policies, found " + policies);
            }
            for (String doctpl : List.of("plg_doctpl_templates", "plg_doctpl_template_versions",
                    "plg_doctpl_data_sources")) {
                long policies = countAs(connection,
                        "SELECT count(*) FROM pg_policies WHERE schemaname = 'public' AND tablename = ?",
                        doctpl);
                Assertions.assertTrue(policies >= 2L, doctpl + " must have SYSTEM-aware SELECT + write policies");
            }

            long views = countAs(connection,
                    "SELECT count(*) FROM pg_class c JOIN pg_namespace n ON n.oid = c.relnamespace "
                            + "WHERE n.nspname = 'public' AND c.relkind = 'v' AND c.relname = ANY (?)",
                    connection.createArrayOf("text", expectedViews().toArray()));
            Assertions.assertEquals(12L, views, "All 12 api_*_v contract views must exist in public");

            for (String view : expectedViews()) {
                String options = null;
                try (PreparedStatement ps = connection.prepareStatement(
                        "SELECT array_to_string(reloptions, ',') FROM pg_class c "
                                + "JOIN pg_namespace n ON n.oid = c.relnamespace "
                                + "WHERE n.nspname = 'public' AND c.relname = ? AND c.relkind = 'v'")) {
                    ps.setString(1, view);
                    try (ResultSet rs = ps.executeQuery()) {
                        Assertions.assertTrue(rs.next(), view + " must exist");
                        options = rs.getString(1);
                    }
                }
                Assertions.assertNotNull(options, view + " must carry reloptions");
                Assertions.assertTrue(options.contains("security_barrier=true"), view + " needs security_barrier");
                Assertions.assertTrue(options.contains("security_invoker=true"), view + " needs security_invoker");
                Assertions.assertTrue(boolAsOwner(
                        "SELECT has_table_privilege('openerp_app', ?, 'SELECT')", "public." + view),
                        view + " must be granted SELECT to openerp_app");
            }

            Assertions.assertFalse(boolAsOwner(
                    "SELECT relrowsecurity FROM pg_class c JOIN pg_namespace n ON n.oid = c.relnamespace "
                            + "WHERE n.nspname = 'public' AND c.relname = 'legacy_migration_runs'"),
                    "legacy_migration_runs must not have RLS (ops-only table)");
            for (String privilege : List.of("SELECT", "INSERT", "UPDATE", "DELETE")) {
                Assertions.assertFalse(boolAsOwner(
                        "SELECT has_table_privilege('openerp_app', 'public.legacy_migration_runs', ?)", privilege),
                        "openerp_app must not have " + privilege + " on legacy_migration_runs");
            }
            Assertions.assertTrue(boolAsOwner(
                    "SELECT has_table_privilege('openerp_app', 'public.warehouses', 'SELECT')"),
                    "openerp_app must be granted module table access");
            Assertions.assertTrue(boolAsOwner(
                    "SELECT has_function_privilege('openerp_app', 'public.op_current_tenant()', 'EXECUTE')"),
                    "openerp_app must execute op_current_tenant()");
            Assertions.assertTrue(boolAsOwner(
                    "SELECT has_function_privilege('openerp_app', 'public.op_is_system_tenant()', 'EXECUTE')"),
                    "openerp_app must execute op_is_system_tenant()");

            Assertions.assertFalse(boolAsOwner(
                    "SELECT rolsuper OR rolbypassrls FROM pg_roles WHERE rolname = 'openerp_app'"),
                    "openerp_app must remain NOSUPERUSER NOBYPASSRLS");
            Assertions.assertFalse(boolAsOwner(
                    "SELECT EXISTS (SELECT 1 FROM pg_class c JOIN pg_namespace n ON n.oid = c.relnamespace "
                            + "JOIN pg_roles r ON r.oid = c.relowner WHERE n.nspname = 'public' "
                            + "AND r.rolname = 'openerp_app')"),
                    "openerp_app must not own public relations");
            Assertions.assertTrue(boolAsOwner(
                    "SELECT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_schema = 'public' "
                            + "AND table_name = 'sys_entity_registry' AND column_name = 'module_key' "
                            + "AND is_nullable = 'NO')"),
                    "sys_entity_registry.module_key must exist and be NOT NULL");
        }
    }

    @Test
    @DisplayName("Tenant GUC helpers are fail-closed and recognise the hidden system tenant")
    void helperFunctionsFailClosed() throws SQLException {
        try (Connection connection = app()) {
            Assertions.assertTrue(boolAsOwner("SELECT public.op_current_tenant() IS NULL"),
                    "Owner session with no GUC must see NULL (sanity)");
            try (Statement st = connection.createStatement();
                 ResultSet rs = st.executeQuery(
                         "SELECT public.op_current_tenant() IS NULL, public.op_is_system_tenant()")) {
                Assertions.assertTrue(rs.next());
                Assertions.assertTrue(rs.getBoolean(1), "No GUC must return NULL tenant");
                Assertions.assertFalse(rs.getBoolean(2), "No GUC must not be system tenant");
            }

            connection.setAutoCommit(false);
            try {
                setTenant(connection, "");
                try (Statement st = connection.createStatement();
                     ResultSet rs = st.executeQuery(
                             "SELECT public.op_current_tenant() IS NULL, public.op_is_system_tenant()")) {
                    rs.next();
                    Assertions.assertTrue(rs.getBoolean(1), "Empty GUC must return NULL tenant");
                    Assertions.assertFalse(rs.getBoolean(2));
                }
                setTenant(connection, "not-a-uuid");
                try (Statement st = connection.createStatement();
                     ResultSet rs = st.executeQuery(
                             "SELECT public.op_current_tenant() IS NULL, public.op_is_system_tenant()")) {
                    rs.next();
                    Assertions.assertTrue(rs.getBoolean(1), "Malformed GUC must return NULL tenant");
                    Assertions.assertFalse(rs.getBoolean(2));
                }
                UUID nonsystem = UUID.randomUUID();
                setTenant(connection, nonsystem);
                try (Statement st = connection.createStatement();
                     ResultSet rs = st.executeQuery(
                             "SELECT public.op_current_tenant(), public.op_is_system_tenant()")) {
                    rs.next();
                    Assertions.assertEquals(nonsystem, rs.getObject(1, UUID.class));
                    Assertions.assertFalse(rs.getBoolean(2));
                }
                // app.tenant_id fallback path
                try (PreparedStatement ps = connection.prepareStatement(
                        "SELECT set_config('app.current_tenant_id', '', true), "
                                + "set_config('app.tenant_id', ?, true)")) {
                    ps.setString(1, SYSTEM_TENANT.toString());
                    ps.execute();
                }
                try (Statement st = connection.createStatement();
                     ResultSet rs = st.executeQuery(
                             "SELECT public.op_current_tenant(), public.op_is_system_tenant()")) {
                    rs.next();
                    Assertions.assertEquals(SYSTEM_TENANT, rs.getObject(1, UUID.class));
                    Assertions.assertTrue(rs.getBoolean(2), "Fallback app.tenant_id system must be recognised");
                }
                connection.commit();
            } catch (SQLException | RuntimeException e) {
                connection.rollback();
                throw e;
            }
        }
    }

    @Test
    @DisplayName("Without a tenant GUC every module table and contract view returns 0 rows and writes are rejected")
    void withoutGucEveryModuleTableIsFailClosed() throws SQLException {
        UUID tenant = createTenant("noguc");
        seedWarehouse(UUID.randomUUID(), tenant, "NOGUC-WH");
        seedCatalogType(UUID.randomUUID(), tenant, "NOGUC_CAT");
        seedEmployee(UUID.randomUUID(), tenant, "NOGUC-E1", "No GUC Employee");
        seedTenantModule(UUID.randomUUID(), tenant, "catalog", "ACTIVE");
        seedOutboxEvent(UUID.randomUUID(), tenant, UUID.randomUUID());

        try (Connection connection = app()) {
            for (String table : expectedModuleTables()) {
                long rows = countAs(connection, "SELECT count(*) FROM public." + quote(table));
                Assertions.assertEquals(0L, rows,
                        "No GUC must return 0 rows for public." + table + " (RLS fail-closed)");
            }
            for (String view : expectedViews()) {
                long rows = countAs(connection, "SELECT count(*) FROM public." + quote(view));
                Assertions.assertEquals(0L, rows, "No GUC must return 0 rows for view " + view);
            }
            try (Statement st = connection.createStatement()) {
                SQLException warehouseFailure = Assertions.assertThrows(SQLException.class,
                        () -> st.executeUpdate("INSERT INTO public.warehouses (id, tenant_id, code, name) "
                                + "VALUES ('" + UUID.randomUUID() + "', '" + tenant + "', 'REJECT', 'Reject')"),
                        "INSERT without GUC must be rejected");
                Assertions.assertTrue(warehouseFailure.getMessage().toLowerCase().contains("row-level security")
                                || warehouseFailure.getMessage().toLowerCase().contains("permission"),
                        "Unexpected failure: " + warehouseFailure.getMessage());

                SQLException catalogFailure = Assertions.assertThrows(SQLException.class,
                        () -> st.executeUpdate("INSERT INTO public.catalog_types (tenant_id, code, name_key) "
                                + "VALUES (NULL, 'NOGUC_SYS', 'NOGUC_SYS')"),
                        "INSERT of a system catalog row without GUC must be rejected");
                Assertions.assertTrue(catalogFailure.getMessage().toLowerCase().contains("row-level security")
                                || catalogFailure.getMessage().toLowerCase().contains("permission"),
                        "Unexpected failure: " + catalogFailure.getMessage());

                SQLException moduleFailure = Assertions.assertThrows(SQLException.class,
                        () -> st.executeUpdate("INSERT INTO public.tenant_modules (tenant_id, module_key) "
                                + "VALUES ('" + tenant + "', 'form')"),
                        "INSERT into tenant_modules without GUC must be rejected");
                Assertions.assertTrue(moduleFailure.getMessage().toLowerCase().contains("row-level security"),
                        "Unexpected failure: " + moduleFailure.getMessage());
            }
        }
    }

    @Test
    @DisplayName("Tenant A and tenant B are isolated on reads and cross-tenant writes are rejected")
    void tenantIsolationReadsAndWrites() throws SQLException {
        UUID tenantA = createTenant("iso-a");
        UUID tenantB = createTenant("iso-b");
        UUID warehouseA = UUID.randomUUID();
        UUID warehouseB = UUID.randomUUID();
        seedWarehouse(warehouseA, tenantA, "ISO-A-WH");
        seedWarehouse(warehouseB, tenantB, "ISO-B-WH");
        seedCatalogType(UUID.randomUUID(), tenantA, "ISO_CAT_A");
        seedCatalogType(UUID.randomUUID(), tenantB, "ISO_CAT_B");
        seedEmployee(UUID.randomUUID(), tenantA, "ISO-E-A", "Employee A");
        seedEmployee(UUID.randomUUID(), tenantB, "ISO-E-B", "Employee B");
        seedTenantModule(UUID.randomUUID(), tenantA, "catalog", "ACTIVE");
        seedTenantModule(UUID.randomUUID(), tenantB, "catalog", "ACTIVE");
        seedTenantModule(UUID.randomUUID(), tenantB, "inventory", "INACTIVE");
        seedOutboxEvent(UUID.randomUUID(), tenantA, UUID.randomUUID());
        seedOutboxEvent(UUID.randomUUID(), tenantB, UUID.randomUUID());
        long systemTypes = countAsOwner("SELECT count(*) FROM public.catalog_types WHERE tenant_id IS NULL");

        long aWarehouses = inAppTransaction(tenantA, c -> countAs(c,
                "SELECT count(*) FROM public.warehouses WHERE tenant_id = ?", tenantA));
        long aWarehouseRows = inAppTransaction(tenantA, c -> countAs(c,
                "SELECT count(*) FROM public.warehouses"));
        long aCrossWarehouse = inAppTransaction(tenantA, c -> countAs(c,
                "SELECT count(*) FROM public.warehouses WHERE tenant_id = ?", tenantB));
        long aCatalog = inAppTransaction(tenantA, c -> countAs(c,
                "SELECT count(*) FROM public.catalog_types"));
        long aCrossCatalog = inAppTransaction(tenantA, c -> countAs(c,
                "SELECT count(*) FROM public.catalog_types WHERE code = 'ISO_CAT_B'"));
        long aEmployees = inAppTransaction(tenantA, c -> countAs(c,
                "SELECT count(*) FROM public.plg_employee_profiles"));
        long aModules = inAppTransaction(tenantA, c -> countAs(c,
                "SELECT count(*) FROM public.tenant_modules"));
        long aModulesCross = inAppTransaction(tenantA, c -> countAs(c,
                "SELECT count(*) FROM public.tenant_modules WHERE tenant_id = ?", tenantB));
        long aOutbox = inAppTransaction(tenantA, c -> countAs(c,
                "SELECT count(*) FROM public.module_outbox_events"));

        Assertions.assertEquals(1L, aWarehouses);
        Assertions.assertEquals(1L, aWarehouseRows);
        Assertions.assertEquals(0L, aCrossWarehouse);
        Assertions.assertEquals(systemTypes + 1, aCatalog, "Tenant A sees system + own catalog types only");
        Assertions.assertEquals(0L, aCrossCatalog);
        Assertions.assertEquals(1L, aEmployees);
        Assertions.assertEquals(1L, aModules);
        Assertions.assertEquals(0L, aModulesCross);
        Assertions.assertEquals(1L, aOutbox);

        long bWarehouses = inAppTransaction(tenantB, c -> countAs(c,
                "SELECT count(*) FROM public.warehouses"));
        long bCatalogA = inAppTransaction(tenantB, c -> countAs(c,
                "SELECT count(*) FROM public.catalog_types WHERE code = 'ISO_CAT_A'"));
        long bModules = inAppTransaction(tenantB, c -> countAs(c,
                "SELECT count(*) FROM public.tenant_modules"));
        long bOutbox = inAppTransaction(tenantB, c -> countAs(c,
                "SELECT count(*) FROM public.module_outbox_events"));
        Assertions.assertEquals(1L, bWarehouses);
        Assertions.assertEquals(0L, bCatalogA);
        Assertions.assertEquals(2L, bModules);
        Assertions.assertEquals(1L, bOutbox);

        try (Connection connection = app()) {
            connection.setAutoCommit(false);
            setTenant(connection, tenantA);
            SQLException insertB = expectFailureInTransaction(connection,
                    "INSERT INTO public.warehouses (id, tenant_id, code, name) "
                            + "VALUES ('" + UUID.randomUUID() + "', '" + tenantB + "', 'CROSS', 'Cross')");
            Assertions.assertTrue(insertB.getMessage().toLowerCase().contains("row-level security"),
                    "Tenant A must not insert tenant B rows: " + insertB.getMessage());
            SQLException updateB = expectFailureInTransaction(connection,
                    "INSERT INTO public.tenant_modules (tenant_id, module_key) "
                            + "VALUES ('" + tenantB + "', 'form')");
            Assertions.assertTrue(updateB.getMessage().toLowerCase().contains("row-level security"),
                    "Tenant A must not insert tenant B module rows: " + updateB.getMessage());
            connection.rollback();
        }
    }

    @Test
    @DisplayName("Nullable catalog rows: system rows are readable by tenants, writable only under system GUC")
    void catalogNullableSystemRowsRules() throws SQLException {
        UUID tenantA = createTenant("cat-a");
        UUID tenantB = createTenant("cat-b");
        seedCatalogType(UUID.randomUUID(), tenantA, "CAT_RULE_A");
        seedCatalogType(UUID.randomUUID(), tenantB, "CAT_RULE_B");
        long systemRows = countAsOwner("SELECT count(*) FROM public.catalog_types WHERE tenant_id IS NULL");
        Assertions.assertTrue(systemRows >= 5L, "V12.1 must seed the 5 system catalog types");

        long visibleSystem = inAppTransaction(tenantA, c -> countAs(c,
                "SELECT count(*) FROM public.catalog_types WHERE tenant_id IS NULL"));
        long visibleB = inAppTransaction(tenantA, c -> countAs(c,
                "SELECT count(*) FROM public.catalog_types WHERE code = 'CAT_RULE_B'"));
        long visibleA = inAppTransaction(tenantA, c -> countAs(c,
                "SELECT count(*) FROM public.catalog_types WHERE code = 'CAT_RULE_A'"));
        Assertions.assertEquals(systemRows, visibleSystem, "Tenants must see shared system catalog rows");
        Assertions.assertEquals(0L, visibleB);
        Assertions.assertEquals(1L, visibleA);

        try (Connection connection = app()) {
            connection.setAutoCommit(false);
            setTenant(connection, tenantA);
            SQLException insertNull = expectFailureInTransaction(connection,
                    "INSERT INTO public.catalog_types (tenant_id, code, name_key) "
                            + "VALUES (NULL, 'CAT_NULL_ATTEMPT', 'X')");
            Assertions.assertTrue(insertNull.getMessage().toLowerCase().contains("row-level security"),
                    "Tenant must not insert a system (NULL tenant) catalog row: " + insertNull.getMessage());
            SQLException insertCross = expectFailureInTransaction(connection,
                    "INSERT INTO public.catalog_types (tenant_id, code, name_key) "
                            + "VALUES ('" + tenantB + "', 'CAT_CROSS_ATTEMPT', 'X')");
            Assertions.assertTrue(insertCross.getMessage().toLowerCase().contains("row-level security"),
                    "Tenant must not insert another tenant's catalog row: " + insertCross.getMessage());
            try (Statement st = connection.createStatement()) {
                int updatedSystem = st.executeUpdate(
                        "UPDATE public.catalog_types SET name_key = 'HACK' WHERE tenant_id IS NULL");
                Assertions.assertEquals(0, updatedSystem, "Tenant must not update system catalog rows");
            }
            connection.rollback();
        }

        long systemUpdates = inAppTransaction(SYSTEM_TENANT, c -> {
            try (Statement st = c.createStatement()) {
                return st.executeUpdate("UPDATE public.catalog_types SET name_key = 'SYS_UPDATED' "
                        + "WHERE code = 'PROVINCE' AND tenant_id IS NULL");
            }
        });
        Assertions.assertEquals(1, systemUpdates, "System-tenant GUC must be able to manage system rows");
        long systemInserts = inAppTransaction(SYSTEM_TENANT, c -> {
            try (Statement st = c.createStatement()) {
                return st.executeUpdate("INSERT INTO public.catalog_types (tenant_id, code, name_key) "
                        + "VALUES (NULL, 'SYS_TEST_INSERT', 'SYS_TEST_INSERT')");
            }
        });
        Assertions.assertEquals(1, systemInserts, "System-tenant GUC must be able to insert system rows");
        // restore seeded value for other tests
        try (Connection connection = owner();
             Statement st = connection.createStatement()) {
            st.executeUpdate("UPDATE public.catalog_types SET name_key = 'CATALOG_TYPE_PROVINCE' "
                    + "WHERE code = 'PROVINCE' AND tenant_id IS NULL");
            st.executeUpdate("DELETE FROM public.catalog_types WHERE code = 'SYS_TEST_INSERT'");
        }
    }

    @Test
    @DisplayName("Document-template SYSTEM seed rows are readable by tenants but immutable to them")
    void documentTemplateSystemRowsAreReadOnlyForTenants() throws SQLException {
        UUID tenantA = createTenant("doctpl-a");
        long templates = inAppTransaction(tenantA, c -> countAs(c,
                "SELECT count(*) FROM public.plg_doctpl_templates WHERE tenant_id = ? AND scope_level = 'SYSTEM'",
                SYSTEM_TENANT));
        long versions = inAppTransaction(tenantA, c -> countAs(c,
                "SELECT count(*) FROM public.plg_doctpl_template_versions"));
        Assertions.assertEquals(2L, templates, "Tenant must see the 2 seeded SYSTEM templates");
        Assertions.assertTrue(versions >= 2L, "Tenant must see SYSTEM template versions");

        try (Connection connection = app()) {
            connection.setAutoCommit(false);
            setTenant(connection, tenantA);
            try (Statement st = connection.createStatement()) {
                int updated = st.executeUpdate("UPDATE public.plg_doctpl_templates SET name = 'HACK' "
                        + "WHERE id = '11111111-1111-4111-8111-111111111111'");
                Assertions.assertEquals(0, updated, "Tenant must not update SYSTEM templates");
                int deleted = st.executeUpdate("DELETE FROM public.plg_doctpl_templates "
                        + "WHERE id = '11111111-1111-4111-8111-111111111111'");
                Assertions.assertEquals(0, deleted, "Tenant must not delete SYSTEM templates");
            }
            SQLException systemInsert = expectFailureInTransaction(connection,
                    "INSERT INTO public.plg_doctpl_templates "
                            + "(tenant_id, template_code, name, module_code, entity_type, scope_level, "
                            + "designer_mode, paper_preset) VALUES ('" + tenantA + "', 'SYS_HACK', 'Hack', "
                            + "'employee', 'employee', 'SYSTEM', 'OFFICE_FILE', 'A4')");
            Assertions.assertTrue(systemInsert.getMessage().toLowerCase().contains("row-level security"));
            try (Statement st = connection.createStatement()) {
                int tenantInsert = st.executeUpdate("INSERT INTO public.plg_doctpl_templates "
                        + "(tenant_id, template_code, name, module_code, entity_type, scope_level, "
                        + "designer_mode, paper_preset) VALUES ('" + tenantA + "', 'TENANT_TPL', 'Tenant', "
                        + "'employee', 'employee', 'TENANT', 'OFFICE_FILE', 'A4')");
                Assertions.assertEquals(1, tenantInsert, "Tenant must create its own TENANT template");
            }
            connection.rollback();
        }
    }

    @Test
    @DisplayName("tenant_modules and module_outbox_events are isolated per tenant (RLS)")
    void tenantModulesAndOutboxIsolation() throws SQLException {
        UUID tenantA = createTenant("mod-a");
        UUID tenantB = createTenant("mod-b");
        seedTenantModule(UUID.randomUUID(), tenantA, "catalog", "ACTIVE");
        seedTenantModule(UUID.randomUUID(), tenantA, "inventory", "ACTIVE");
        seedTenantModule(UUID.randomUUID(), tenantB, "catalog", "INACTIVE");
        seedOutboxEvent(UUID.randomUUID(), tenantA, UUID.randomUUID());
        seedOutboxEvent(UUID.randomUUID(), tenantB, UUID.randomUUID());

        Assertions.assertEquals(2L, countInApp(tenantA,
                "SELECT count(*) FROM public.tenant_modules"));
        Assertions.assertEquals(0L, countInApp(tenantA,
                "SELECT count(*) FROM public.tenant_modules WHERE tenant_id = ?", tenantB));
        Assertions.assertEquals(1L, countInApp(tenantB,
                "SELECT count(*) FROM public.tenant_modules"));
        Assertions.assertEquals(1L, countInApp(tenantA,
                "SELECT count(*) FROM public.module_outbox_events"));
        Assertions.assertEquals(0L, countInApp(tenantA,
                "SELECT count(*) FROM public.module_outbox_events WHERE tenant_id = ?", tenantB));

        // Platform admin toggling tenant B works under GUC B and cannot see tenant A.
        Integer updated = inAppTransaction(tenantB, c -> {
            try (PreparedStatement ps = c.prepareStatement(
                    "UPDATE public.tenant_modules SET status = 'ACTIVE', source = 'PLATFORM', "
                            + "row_version = row_version + 1 WHERE module_key = 'catalog'")) {
                return ps.executeUpdate();
            }
        });
        Assertions.assertEquals(1, updated, "GUC B must allow toggling tenant B's module");

        try (Connection connection = app()) {
            connection.setAutoCommit(false);
            setTenant(connection, tenantA);
            SQLException crossInsert = expectFailureInTransaction(connection,
                    "INSERT INTO public.tenant_modules (tenant_id, module_key) "
                            + "VALUES ('" + tenantB + "', 'form')");
            Assertions.assertTrue(crossInsert.getMessage().toLowerCase().contains("row-level security"));
            SQLException crossOutbox = expectFailureInTransaction(connection,
                    "INSERT INTO public.module_outbox_events "
                            + "(tenant_id, event_id, event_type, source_module) VALUES ('" + tenantB
                            + "', '" + UUID.randomUUID() + "', 'x', 'catalog')");
            Assertions.assertTrue(crossOutbox.getMessage().toLowerCase().contains("row-level security"));
            connection.rollback();
        }
        // restore tenant B status
        try (Connection connection = owner();
             PreparedStatement ps = connection.prepareStatement(
                     "UPDATE public.tenant_modules SET status = 'INACTIVE', source = 'DEFAULT', "
                             + "row_version = 0 WHERE tenant_id = ? AND module_key = 'catalog'")) {
            ps.setObject(1, tenantB);
            ps.executeUpdate();
        }
    }

    @Test
    @DisplayName("Inventory immutability and negative-stock triggers survive the V12.10 copy")
    void inventoryTriggersAreActive() throws SQLException {
        UUID tenant = createTenant("inv-trigger");
        UUID warehouseId = UUID.randomUUID();
        seedWarehouse(warehouseId, tenant, "TRIG-WH");
        try (Connection connection = owner()) {
            SQLException negative = Assertions.assertThrows(SQLException.class, () -> {
                try (PreparedStatement ps = connection.prepareStatement(
                        "INSERT INTO public.stock_balances (id, tenant_id, warehouse_id, sku_id, "
                                + "on_hand_qty, reserved_qty, available_qty) VALUES (?, ?, ?, ?, -5, 0, -5)")) {
                    ps.setObject(1, UUID.randomUUID());
                    ps.setObject(2, tenant);
                    ps.setObject(3, warehouseId);
                    ps.setObject(4, UUID.randomUUID());
                    ps.executeUpdate();
                }
            }, "Negative stock must be rejected by the trigger when warehouse does not allow it");
            Assertions.assertTrue(negative.getMessage().contains("ERR_NEGATIVE_STOCK_BLOCKED"),
                    "Unexpected error: " + negative.getMessage());

            connection.setAutoCommit(false);
            try {
                long auditId;
                try (PreparedStatement ps = connection.prepareStatement(
                        "INSERT INTO public.inventory_audit_logs "
                                + "(tenant_id, entity_type, entity_id, action, actor_id) "
                                + "VALUES (?, 'DOC', ?, 'CREATE', ?) RETURNING id")) {
                    ps.setObject(1, tenant);
                    ps.setObject(2, UUID.randomUUID());
                    ps.setObject(3, UUID.randomUUID());
                    try (ResultSet rs = ps.executeQuery()) {
                        rs.next();
                        auditId = rs.getLong(1);
                    }
                }
                SQLException immutable = Assertions.assertThrows(SQLException.class, () -> {
                    try (Statement st = connection.createStatement()) {
                        st.executeUpdate("UPDATE public.inventory_audit_logs SET action = 'UPDATE'");
                    }
                }, "inventory_audit_logs must be append-only");
                Assertions.assertTrue(immutable.getMessage().contains("inventory immutable table"),
                        "Unexpected error: " + immutable.getMessage());
                Assertions.assertTrue(auditId > 0L);
                connection.rollback();
            } catch (SQLException | RuntimeException e) {
                connection.rollback();
                throw e;
            }
        }
        try (Connection connection = owner()) {
            long triggers = countAs(connection,
                    "SELECT count(*) FROM pg_trigger t JOIN pg_class c ON c.oid = t.tgrelid "
                            + "JOIN pg_namespace n ON n.oid = c.relnamespace "
                            + "WHERE n.nspname = 'public' AND NOT t.tgisinternal "
                            + "AND c.relname IN ('stock_ledger_entries','inventory_audit_logs',"
                            + "'approval_history','inventory_lineage','plg_doctpl_templates',"
                            + "'plg_doctpl_template_versions','plg_doctpl_data_sources',"
                            + "'stock_balances','plg_doctpl_approval_logs','plg_doctpl_template_diffs',"
                            + "'plg_doctpl_output_snapshots','plg_doctpl_output_revocations',"
                            + "'plg_doctpl_distribution_ledger')");
            Assertions.assertTrue(triggers >= 15L,
                    "Expected inventory + document-template triggers to be recreated, found " + triggers);
        }
    }

    @Test
    @DisplayName("legacy_migration_runs is accessible to the owner only, never to openerp_app")
    void legacyMigrationRunsOwnerOnly() throws SQLException {
        UUID runId = UUID.randomUUID();
        try (Connection owner = owner();
             PreparedStatement ps = owner.prepareStatement(
                     "INSERT INTO public.legacy_migration_runs (run_id, mode, status) "
                             + "VALUES (?, 'dry-run', 'OK')")) {
            ps.setObject(1, runId);
            ps.executeUpdate();
        }
        Assertions.assertEquals(1L, countAsOwner(
                "SELECT count(*) FROM public.legacy_migration_runs WHERE run_id = ?", runId));

        try (Connection connection = app()) {
            SQLException select = Assertions.assertThrows(SQLException.class,
                    () -> countAs(connection, "SELECT count(*) FROM public.legacy_migration_runs"),
                    "openerp_app must not read legacy_migration_runs");
            Assertions.assertTrue(select.getMessage().toLowerCase().contains("permission denied"),
                    "Unexpected error: " + select.getMessage());
            try (Statement st = connection.createStatement()) {
                SQLException insert = Assertions.assertThrows(SQLException.class,
                        () -> st.executeUpdate("INSERT INTO public.legacy_migration_runs (run_id, mode, status) "
                                + "VALUES ('" + UUID.randomUUID() + "', 'dry-run', 'OK')"),
                        "openerp_app must not insert legacy_migration_runs");
                Assertions.assertTrue(insert.getMessage().toLowerCase().contains("permission denied"));
                SQLException update = Assertions.assertThrows(SQLException.class,
                        () -> st.executeUpdate("UPDATE public.legacy_migration_runs SET status = 'FAILED'"),
                        "openerp_app must not update legacy_migration_runs");
                Assertions.assertTrue(update.getMessage().toLowerCase().contains("permission denied"));
                SQLException delete = Assertions.assertThrows(SQLException.class,
                        () -> st.executeUpdate("DELETE FROM public.legacy_migration_runs"),
                        "openerp_app must not delete legacy_migration_runs");
                Assertions.assertTrue(delete.getMessage().toLowerCase().contains("permission denied"));
            }
        }
    }

    @Test
    @DisplayName("Contract views enforce tenant scope and fail closed without GUC")
    void contractViewsRespectTenantScopeAndFailClosed() throws SQLException {
        UUID tenantA = createTenant("view-a");
        UUID tenantB = createTenant("view-b");
        UUID stampA = UUID.randomUUID();
        UUID stampB = UUID.randomUUID();
        try (Connection connection = owner()) {
            try (PreparedStatement ps = connection.prepareStatement(
                    "INSERT INTO public.catalog_types (id, tenant_id, code, name_key) VALUES (?, ?, ?, ?)")) {
                ps.setObject(1, UUID.randomUUID());
                ps.setObject(2, tenantA);
                ps.setString(3, "VIEW_CAT_A");
                ps.setString(4, "VIEW_CAT_A");
                ps.executeUpdate();
                ps.setObject(1, UUID.randomUUID());
                ps.setObject(2, tenantB);
                ps.setString(3, "VIEW_CAT_B");
                ps.setString(4, "VIEW_CAT_B");
                ps.executeUpdate();
            }
            try (PreparedStatement ps = connection.prepareStatement(
                    "INSERT INTO public.plg_organization_branches (id, tenant_id, code, name) VALUES (?, ?, ?, ?)")) {
                ps.setObject(1, UUID.randomUUID());
                ps.setObject(2, tenantA);
                ps.setString(3, "VIEW-BR-A");
                ps.setString(4, "View Branch A");
                ps.executeUpdate();
                ps.setObject(1, UUID.randomUUID());
                ps.setObject(2, tenantB);
                ps.setString(3, "VIEW-BR-B");
                ps.setString(4, "View Branch B");
                ps.executeUpdate();
            }
            try (PreparedStatement ps = connection.prepareStatement(
                    "INSERT INTO public.plg_employee_profiles (id, tenant_id, employee_code, full_name) "
                            + "VALUES (?, ?, ?, ?)")) {
                ps.setObject(1, UUID.randomUUID());
                ps.setObject(2, tenantA);
                ps.setString(3, "VIEW-E-A");
                ps.setString(4, "View Employee A");
                ps.executeUpdate();
                ps.setObject(1, UUID.randomUUID());
                ps.setObject(2, tenantB);
                ps.setString(3, "VIEW-E-B");
                ps.setString(4, "View Employee B");
                ps.executeUpdate();
            }
            try (PreparedStatement ps = connection.prepareStatement(
                    "INSERT INTO public.stock_balances (id, tenant_id, warehouse_id, sku_id, "
                            + "on_hand_qty, reserved_qty, available_qty) VALUES (?, ?, ?, ?, 10, 0, 10)")) {
                ps.setObject(1, UUID.randomUUID());
                ps.setObject(2, tenantA);
                ps.setObject(3, UUID.randomUUID());
                ps.setObject(4, UUID.randomUUID());
                ps.executeUpdate();
                ps.setObject(1, UUID.randomUUID());
                ps.setObject(2, tenantB);
                ps.setObject(3, UUID.randomUUID());
                ps.setObject(4, UUID.randomUUID());
                ps.executeUpdate();
            }
            try (PreparedStatement ps = connection.prepareStatement(
                    "INSERT INTO public.plg_form_responses (id, tenant_id, form_id, form_version, "
                            + "idempotency_key) VALUES (?, ?, ?, 1, ?)")) {
                ps.setObject(1, UUID.randomUUID());
                ps.setObject(2, tenantA);
                ps.setObject(3, UUID.randomUUID());
                ps.setString(4, "view-idem-a");
                ps.executeUpdate();
                ps.setObject(1, UUID.randomUUID());
                ps.setObject(2, tenantB);
                ps.setObject(3, UUID.randomUUID());
                ps.setString(4, "view-idem-b");
                ps.executeUpdate();
            }
        }

        Assertions.assertEquals(1L, countInApp(tenantA,
                "SELECT count(*) FROM public.api_org_branch_v WHERE code = 'VIEW-BR-A'"));
        Assertions.assertEquals(0L, countInApp(tenantA,
                "SELECT count(*) FROM public.api_org_branch_v WHERE code = 'VIEW-BR-B'"));
        Assertions.assertEquals(1L, countInApp(tenantA,
                "SELECT count(*) FROM public.api_employee_identity_v WHERE employee_code = 'VIEW-E-A'"));
        Assertions.assertEquals(0L, countInApp(tenantA,
                "SELECT count(*) FROM public.api_employee_identity_v WHERE employee_code = 'VIEW-E-B'"));
        Assertions.assertEquals(1L, countInApp(tenantA,
                "SELECT count(*) FROM public.api_employee_profile_v WHERE employee_code = 'VIEW-E-A'"));
        Assertions.assertEquals(0L, countInApp(tenantA,
                "SELECT count(*) FROM public.api_employee_profile_v WHERE employee_code = 'VIEW-E-B'"));
        Assertions.assertEquals(1L, countInApp(tenantA,
                "SELECT count(*) FROM public.api_inventory_balance_v"));
        Assertions.assertEquals(0L, countInApp(tenantA,
                "SELECT count(*) FROM public.api_inventory_balance_v WHERE tenant_id = ?", tenantB));
        Assertions.assertEquals(1L, countInApp(tenantA,
                "SELECT count(*) FROM public.api_form_response_v"));
        Assertions.assertEquals(0L, countInApp(tenantA,
                "SELECT count(*) FROM public.api_form_response_v WHERE form_id = ?", UUID.randomUUID()));
        Assertions.assertEquals(0L, countInApp(tenantA,
                "SELECT count(*) FROM public.api_catalog_type_v WHERE code = 'VIEW_CAT_B'"));
        long systemTypes = countAsOwner("SELECT count(*) FROM public.catalog_types WHERE tenant_id IS NULL");
        Assertions.assertEquals(systemTypes + 1, countInApp(tenantA,
                "SELECT count(*) FROM public.api_catalog_type_v"));
    }

    @Test
    @DisplayName("V12.12 + V12.15 backfill 11 tenant_modules per tenant (10 legacy modules + crm), preserving disabled CRM")
    void tenantModulesBackfillFromLegacyLedger() throws SQLException {
        String backfillUrl = PostgresTestSupport.jdbcUrl(BACKFILL_DB);
        PostgresTestSupport.recreateDatabase(BACKFILL_DB);
        PostgresTestSupport.migrate(BACKFILL_DB, "12.11.0");
        UUID activeTenant = UUID.randomUUID();
        UUID defaultTenant = UUID.randomUUID();
        try (Connection connection = PostgresTestSupport.ownerConnection(BACKFILL_DB)) {
            for (UUID tenant : List.of(activeTenant, defaultTenant)) {
                try (PreparedStatement ps = connection.prepareStatement(
                        "INSERT INTO tenants (id, slug, name, type) VALUES (?, ?, ?, 'BUSINESS')")) {
                    ps.setObject(1, tenant);
                    ps.setString(2, "bf-" + tenant.toString().substring(0, 8));
                    ps.setString(3, "Backfill " + tenant.toString().substring(0, 8));
                    ps.executeUpdate();
                }
            }
            try (PreparedStatement ps = connection.prepareStatement(
                    "INSERT INTO tenant_plugins (tenant_id, catalog_id, plugin_key, status, storage_model, "
                            + "storage_schema) SELECT ?, id, ?, ?, 'DEDICATED_SCHEMA', ? "
                            + "FROM plugin_catalog WHERE plugin_key = ?")) {
                insertLedger(ps, activeTenant, "catalog", "ACTIVE", "tenant_x_catalog");
                insertLedger(ps, activeTenant, "form", "INACTIVE", "tenant_x_form");
            }
            // Pre-existing CRM row disabled by platform: V12.15.0 must not overwrite it.
            try (PreparedStatement ps = connection.prepareStatement(
                    "INSERT INTO public.tenant_modules "
                            + "(tenant_id, module_key, status, source, enabled_at, disabled_at) "
                            + "VALUES (?, 'crm', 'INACTIVE', 'PLATFORM', NULL, now())")) {
                ps.setObject(1, defaultTenant);
                ps.executeUpdate();
            }
        }
        PostgresTestSupport.migrate(BACKFILL_DB, null);
        try (Connection connection = PostgresTestSupport.ownerConnection(BACKFILL_DB)) {
            Assertions.assertEquals(11L, countAs(connection,
                    "SELECT count(*) FROM public.tenant_modules WHERE tenant_id = ?", activeTenant),
                    "10 existing modules + crm");
            Assertions.assertEquals(11L, countAs(connection,
                    "SELECT count(*) FROM public.tenant_modules WHERE tenant_id = ?", defaultTenant),
                    "10 existing modules + preserved crm row");
            Assertions.assertEquals(0L, countAs(connection,
                    "SELECT count(*) FROM public.tenant_modules WHERE tenant_id = ?", SYSTEM_TENANT));
            Assertions.assertEquals("ACTIVE", stringValue(connection,
                    "SELECT status FROM public.tenant_modules WHERE tenant_id = ? AND module_key = 'catalog'",
                    activeTenant));
            Assertions.assertEquals("INACTIVE", stringValue(connection,
                    "SELECT status FROM public.tenant_modules WHERE tenant_id = ? AND module_key = 'form'",
                    activeTenant));
            Assertions.assertEquals("ACTIVE", stringValue(connection,
                    "SELECT status FROM public.tenant_modules WHERE tenant_id = ? AND module_key = 'inventory'",
                    activeTenant));
            Assertions.assertEquals("ACTIVE", stringValue(connection,
                    "SELECT status FROM public.tenant_modules WHERE tenant_id = ? AND module_key = 'crm'",
                    activeTenant));
            Assertions.assertEquals(1L, countAs(connection,
                    "SELECT count(*) FROM public.tenant_modules WHERE tenant_id = ? "
                            + "AND module_key = 'crm' AND status = 'ACTIVE' AND source = 'DEFAULT' "
                            + "AND enabled_at IS NOT NULL AND disabled_at IS NULL",
                    activeTenant), "V12.15.0 must backfill CRM ACTIVE/DEFAULT/enabled_at");
            Assertions.assertEquals(10L, countAs(connection,
                    "SELECT count(*) FROM public.tenant_modules WHERE tenant_id = ? "
                            + "AND module_key <> 'crm' AND status = 'ACTIVE' "
                            + "AND source = 'DEFAULT' AND enabled_at IS NOT NULL",
                    defaultTenant));
            Assertions.assertEquals(1L, countAs(connection,
                    "SELECT count(*) FROM public.tenant_modules WHERE tenant_id = ? "
                            + "AND module_key = 'crm' AND status = 'INACTIVE' "
                            + "AND source = 'PLATFORM' AND disabled_at IS NOT NULL",
                    defaultTenant), "V12.15.0 must not overwrite a disabled CRM row");
            Assertions.assertEquals(1L, countAs(connection,
                    "SELECT count(*) FROM public.tenant_modules WHERE tenant_id = ? "
                            + "AND module_key = 'form' AND disabled_at IS NOT NULL",
                    activeTenant));
            Assertions.assertEquals(2L, countAs(connection,
                    "SELECT count(*) FROM public.tenant_plugins WHERE tenant_id IN (?, ?)",
                    activeTenant, defaultTenant), "Backfill must not modify tenant_plugins rows");
            Assertions.assertEquals("ACTIVE", stringValue(connection,
                    "SELECT status FROM public.tenant_plugins WHERE tenant_id = ? AND plugin_key = 'catalog'",
                    activeTenant));
            Assertions.assertEquals("INACTIVE", stringValue(connection,
                    "SELECT status FROM public.tenant_plugins WHERE tenant_id = ? AND plugin_key = 'form'",
                    activeTenant));
        }
        Assertions.assertNotNull(backfillUrl);
    }

    private static void insertLedger(PreparedStatement ps, UUID tenant, String pluginKey, String status,
                                     String schema) throws SQLException {
        ps.setObject(1, tenant);
        ps.setString(2, pluginKey);
        ps.setString(3, status);
        ps.setString(4, schema);
        ps.setString(5, pluginKey);
        ps.executeUpdate();
    }

    private static String stringValue(Connection connection, String sql, Object... params)
            throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                ps.setObject(i + 1, params[i]);
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString(1) : null;
            }
        }
    }

    private static String quote(String identifier) {
        return "\"" + identifier.replace("\"", "\"\"") + "\"";
    }
}
