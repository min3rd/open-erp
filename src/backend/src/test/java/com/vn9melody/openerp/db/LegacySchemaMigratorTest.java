package com.vn9melody.openerp.db;

import com.vn9melody.openerp.tools.legacy.LegacySchemaMigrationReport;
import com.vn9melody.openerp.tools.legacy.LegacySchemaMigrator;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Real PostgreSQL tests for {@link LegacySchemaMigrator} (DES-DB-S22-001 §9.3).
 * Uses the fresh migrated database {@code openerp_test_s22_w1_migrator}; no H2
 * and no in-memory stubs.
 */
class LegacySchemaMigratorTest {

    private static final String DB = "openerp_test_s22_w1_migrator";
    private static final Instant FIXED_TIME = Instant.parse("2024-02-03T04:05:06Z");
    private static final UUID SYSTEM_TENANT = UUID.fromString(LegacySchemaMigrator.SYSTEM_TENANT_ID);

    private static String url;
    private final LegacySchemaMigrator migrator = new LegacySchemaMigrator();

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
    }

    @BeforeEach
    void resetState() throws SQLException {
        try (Connection connection = owner(); Statement st = connection.createStatement()) {
            st.execute("""
                    DO $$
                    DECLARE r record;
                    BEGIN
                      FOR r IN SELECT nspname FROM pg_namespace WHERE nspname LIKE 'tenant\\_%' ESCAPE '\\' LOOP
                        EXECUTE format('DROP SCHEMA %I CASCADE', r.nspname);
                      END LOOP;
                    END $$;
                    """);
            st.execute("DELETE FROM public.legacy_migration_runs");
            st.execute("DELETE FROM public.tenant_plugins");
            st.execute("DELETE FROM public.tenants WHERE id <> '" + LegacySchemaMigrator.SYSTEM_TENANT_ID + "'");
            st.execute("DELETE FROM public.catalog_item_edges");
            st.execute("DELETE FROM public.catalog_items");
            st.execute("DELETE FROM public.catalog_type_grants");
            st.execute("DELETE FROM public.catalog_type_relations");
            st.execute("DELETE FROM public.catalog_types WHERE tenant_id IS NOT NULL "
                    + "OR NOT (code IN ('PROVINCE','DISTRICT','COMMUNE','INDUSTRY','JOB'))");
            st.execute("DELETE FROM public.stock_balances");
            st.execute("DELETE FROM public.warehouse_zones");
            st.execute("DELETE FROM public.warehouses");
            st.execute("DELETE FROM public.skus");
            st.execute("DELETE FROM public.plg_employee_profiles");
            st.execute("DELETE FROM public.approval_history");
        }
    }

    // -----------------------------------------------------------------
    // Fixture helpers
    // -----------------------------------------------------------------

    private Connection owner() throws SQLException {
        return DriverManager.getConnection(url, PostgresTestSupport.USER, PostgresTestSupport.PASSWORD);
    }

    private LegacySchemaMigrator.Options options(String... extra) {
        List<String> args = new java.util.ArrayList<>(List.of(
                "--jdbc-url", url,
                "--user", PostgresTestSupport.USER,
                "--password", PostgresTestSupport.PASSWORD));
        args.addAll(List.of(extra));
        return LegacySchemaMigrator.Options.parse(args.toArray(String[]::new));
    }

    private UUID createTenant(String prefix) throws SQLException {
        UUID id = UUID.randomUUID();
        createTenantWithId(id, prefix);
        return id;
    }

    private void createTenantWithId(UUID id, String prefix) throws SQLException {
        String slug = prefix + "-" + id.toString().substring(0, 8);
        try (Connection connection = owner();
             PreparedStatement ps = connection.prepareStatement(
                     "INSERT INTO tenants (id, slug, name, type) VALUES (?, ?, ?, 'BUSINESS')")) {
            ps.setObject(1, id);
            ps.setString(2, slug);
            ps.setString(3, "Tenant " + slug);
            ps.executeUpdate();
        }
    }

    private void addLedger(UUID tenantId, String pluginKey, String schema, String status) throws SQLException {
        try (Connection connection = owner();
             PreparedStatement ps = connection.prepareStatement(
                     "INSERT INTO public.tenant_plugins "
                             + "(tenant_id, catalog_id, plugin_key, status, storage_model, storage_schema) "
                             + "SELECT ?, id, ?, ?, 'DEDICATED_SCHEMA', ? FROM public.plugin_catalog WHERE plugin_key = ?")) {
            ps.setObject(1, tenantId);
            ps.setString(2, pluginKey);
            ps.setString(3, status);
            ps.setString(4, schema);
            ps.setString(5, pluginKey);
            int inserted = ps.executeUpdate();
            if (inserted != 1) {
                throw new IllegalStateException("plugin_catalog has no key " + pluginKey);
            }
        }
    }

    private void createCatalogSchema(String schema) throws SQLException {
        try (Connection connection = owner(); Statement st = connection.createStatement()) {
            st.execute("CREATE SCHEMA " + q(schema));
            st.execute("CREATE TABLE " + q(schema) + ".catalog_types ("
                    + "id UUID PRIMARY KEY, tenant_id UUID, code VARCHAR(64) NOT NULL, "
                    + "name_key VARCHAR(128) NOT NULL, created_at TIMESTAMPTZ NOT NULL)");
        }
    }

    private void createInventorySchema(String schema) throws SQLException {
        try (Connection connection = owner(); Statement st = connection.createStatement()) {
            st.execute("CREATE SCHEMA " + q(schema));
            st.execute("CREATE TABLE " + q(schema) + ".warehouses ("
                    + "id UUID PRIMARY KEY, tenant_id UUID NOT NULL, code VARCHAR(64) NOT NULL, "
                    + "name VARCHAR(255) NOT NULL, created_at TIMESTAMPTZ NOT NULL)");
            st.execute("CREATE TABLE " + q(schema) + ".warehouse_zones ("
                    + "id UUID PRIMARY KEY, tenant_id UUID NOT NULL, warehouse_id UUID NOT NULL, "
                    + "code VARCHAR(64) NOT NULL, name VARCHAR(255) NOT NULL, created_at TIMESTAMPTZ NOT NULL)");
            st.execute("CREATE TABLE " + q(schema) + ".skus ("
                    + "id UUID PRIMARY KEY, tenant_id UUID NOT NULL, sku_code VARCHAR(64) NOT NULL, "
                    + "name VARCHAR(255) NOT NULL, base_uom_id UUID NOT NULL)");
            st.execute("CREATE TABLE " + q(schema) + ".stock_balances ("
                    + "id UUID PRIMARY KEY, tenant_id UUID NOT NULL, warehouse_id UUID NOT NULL, "
                    + "sku_id UUID NOT NULL, on_hand_qty NUMERIC(18,6) NOT NULL, "
                    + "reserved_qty NUMERIC(18,6) NOT NULL, available_qty NUMERIC(18,6) NOT NULL)");
        }
    }

    private void insertCatalogRow(String schema, UUID id, UUID tenantId, String code, String nameKey,
                                  Instant createdAt) throws SQLException {
        try (Connection connection = owner();
             PreparedStatement ps = connection.prepareStatement(
                     "INSERT INTO " + q(schema) + ".catalog_types "
                             + "(id, tenant_id, code, name_key, created_at) VALUES (?, ?, ?, ?, ?)")) {
            ps.setObject(1, id);
            ps.setObject(2, tenantId);
            ps.setString(3, code);
            ps.setString(4, nameKey);
            ps.setTimestamp(5, Timestamp.from(createdAt));
            ps.executeUpdate();
        }
    }

    private void insertWarehouseRow(String schema, UUID id, UUID tenantId, String code, String name,
                                    Instant createdAt) throws SQLException {
        try (Connection connection = owner();
             PreparedStatement ps = connection.prepareStatement(
                     "INSERT INTO " + q(schema) + ".warehouses "
                             + "(id, tenant_id, code, name, created_at) VALUES (?, ?, ?, ?, ?)")) {
            ps.setObject(1, id);
            ps.setObject(2, tenantId);
            ps.setString(3, code);
            ps.setString(4, name);
            ps.setTimestamp(5, Timestamp.from(createdAt));
            ps.executeUpdate();
        }
    }

    private void insertZoneRow(String schema, UUID id, UUID tenantId, UUID warehouseId, String code,
                               String name, Instant createdAt) throws SQLException {
        try (Connection connection = owner();
             PreparedStatement ps = connection.prepareStatement(
                     "INSERT INTO " + q(schema) + ".warehouse_zones "
                             + "(id, tenant_id, warehouse_id, code, name, created_at) VALUES (?, ?, ?, ?, ?, ?)")) {
            ps.setObject(1, id);
            ps.setObject(2, tenantId);
            ps.setObject(3, warehouseId);
            ps.setString(4, code);
            ps.setString(5, name);
            ps.setTimestamp(6, Timestamp.from(createdAt));
            ps.executeUpdate();
        }
    }

    private void insertSkuRow(String schema, UUID id, UUID tenantId, String code, String name,
                              UUID baseUomId) throws SQLException {
        try (Connection connection = owner();
             PreparedStatement ps = connection.prepareStatement(
                     "INSERT INTO " + q(schema) + ".skus "
                             + "(id, tenant_id, sku_code, name, base_uom_id) VALUES (?, ?, ?, ?, ?)")) {
            ps.setObject(1, id);
            ps.setObject(2, tenantId);
            ps.setString(3, code);
            ps.setString(4, name);
            ps.setObject(5, baseUomId);
            ps.executeUpdate();
        }
    }

    private void insertBalanceRow(String schema, UUID id, UUID tenantId, UUID warehouseId, UUID skuId)
            throws SQLException {
        try (Connection connection = owner();
             PreparedStatement ps = connection.prepareStatement(
                     "INSERT INTO " + q(schema) + ".stock_balances "
                             + "(id, tenant_id, warehouse_id, sku_id, on_hand_qty, reserved_qty, available_qty) "
                             + "VALUES (?, ?, ?, ?, 10, 2, 8)")) {
            ps.setObject(1, id);
            ps.setObject(2, tenantId);
            ps.setObject(3, warehouseId);
            ps.setObject(4, skuId);
            ps.executeUpdate();
        }
    }

    private void execOwner(String sql, Object... params) throws SQLException {
        try (Connection connection = owner();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                ps.setObject(i + 1, params[i]);
            }
            ps.executeUpdate();
        }
    }

    private long countOwner(String sql, Object... params) throws SQLException {
        try (Connection connection = owner();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                ps.setObject(i + 1, params[i]);
            }
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getLong(1);
            }
        }
    }

    private String stringOwner(String sql, Object... params) throws SQLException {
        try (Connection connection = owner();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                ps.setObject(i + 1, params[i]);
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString(1) : null;
            }
        }
    }

    private record TwoTenantFixture(UUID tenantA, UUID tenantB, String catA, String invA,
                                    String catB, String invB, UUID sharedSystemId) {}

    private TwoTenantFixture buildTwoTenantFixture() throws SQLException {
        UUID tenantA = createTenant("mig-a");
        UUID tenantB = createTenant("mig-b");
        String id8a = tenantA.toString().replace("-", "").substring(0, 8);
        String id8b = tenantB.toString().replace("-", "").substring(0, 8);
        String catA = "tenant_" + id8a + "_catalog";
        String invA = "tenant_" + id8a + "_inventory";
        String catB = "tenant_" + id8b + "_catalog";
        String invB = "tenant_" + id8b + "_inventory";
        createCatalogSchema(catA);
        createInventorySchema(invA);
        createCatalogSchema(catB);
        createInventorySchema(invB);
        addLedger(tenantA, "catalog", catA, "ACTIVE");
        addLedger(tenantA, "inventory", invA, "ACTIVE");
        addLedger(tenantB, "catalog", catB, "ACTIVE");
        addLedger(tenantB, "inventory", invB, "ACTIVE");

        UUID sharedSystemId = UUID.randomUUID();
        for (String catalogSchema : List.of(catA, catB)) {
            insertCatalogRow(catalogSchema, sharedSystemId, null, "SYS_SHARED", "SYS_SHARED", FIXED_TIME);
        }
        for (UUID tenant : List.of(tenantA, tenantB)) {
            String id8 = tenant.toString().replace("-", "").substring(0, 8);
            String catalogSchema = "tenant_" + id8 + "_catalog";
            String inventorySchema = "tenant_" + id8 + "_inventory";
            insertCatalogRow(catalogSchema, UUID.randomUUID(), tenant, "CAT_" + id8.toUpperCase(),
                    "KEY_CAT_" + id8.toUpperCase(), FIXED_TIME);
            UUID warehouseId = UUID.randomUUID();
            UUID zoneId = UUID.randomUUID();
            UUID skuId = UUID.randomUUID();
            UUID balanceId = UUID.randomUUID();
            insertWarehouseRow(inventorySchema, warehouseId, tenant, "WH_" + id8, "Warehouse " + id8, FIXED_TIME);
            insertZoneRow(inventorySchema, zoneId, tenant, warehouseId, "Z_" + id8, "Zone " + id8, FIXED_TIME);
            insertSkuRow(inventorySchema, skuId, tenant, "SKU_" + id8, "SKU " + id8, UUID.randomUUID());
            insertBalanceRow(inventorySchema, balanceId, tenant, warehouseId, skuId);
        }
        return new TwoTenantFixture(tenantA, tenantB, catA, invA, catB, invB, sharedSystemId);
    }

    private LegacySchemaMigrationReport.ModuleReport module(LegacySchemaMigrationReport.TenantReport tenant,
                                                            String moduleKey) {
        return tenant.modules().stream().filter(m -> moduleKey.equals(m.moduleKey())).findFirst()
                .orElseThrow(() -> new AssertionError("Missing module report " + moduleKey + " in " + tenant));
    }

    private LegacySchemaMigrationReport.TableReport table(LegacySchemaMigrationReport.ModuleReport module,
                                                          String table) {
        return module.tables().stream().filter(t -> table.equals(t.table())).findFirst()
                .orElseThrow(() -> new AssertionError("Missing table report " + table + " in " + module));
    }

    private LegacySchemaMigrationReport.TenantReport tenant(LegacySchemaMigrationReport report, UUID tenantId) {
        return report.tenants().stream().filter(t -> tenantId.toString().equals(t.tenantId())).findFirst()
                .orElseThrow(() -> new AssertionError("Missing tenant report " + tenantId));
    }

    private Path tempBackup() throws Exception {
        Path file = Files.createTempFile("s22-backup-", ".dump");
        Files.writeString(file, "fake-pg-dump-backup", StandardCharsets.UTF_8);
        file.toFile().deleteOnExit();
        return file;
    }

    // -----------------------------------------------------------------
    // Tests
    // -----------------------------------------------------------------

    @Test
    @DisplayName("Dry-run reports counts/checksums for 2 tenants x catalog+inventory without writing target rows")
    void dryRunReportsCountsAndChecksumsWithoutWriting() throws Exception {
        TwoTenantFixture fx = buildTwoTenantFixture();
        LegacySchemaMigrationReport report = migrator.execute(options("--mode", "dry-run"));

        Assertions.assertEquals("OK", report.status(), report.errorMessage());
        Assertions.assertNull(report.errorCode());
        Assertions.assertEquals(2, report.tenants().size());

        LegacySchemaMigrationReport.TenantReport tenantA = tenant(report, fx.tenantA());
        LegacySchemaMigrationReport.ModuleReport catalogA = module(tenantA, "catalog");
        Assertions.assertEquals(fx.catA(), catalogA.sourceSchema());
        LegacySchemaMigrationReport.TableReport catalogTypes = table(catalogA, "catalog_types");
        Assertions.assertEquals(2L, catalogTypes.sourceRows(), "tenant row + shared system row");
        Assertions.assertEquals(0L, catalogTypes.targetRowsExisting());
        Assertions.assertEquals(0L, catalogTypes.inserted());
        Assertions.assertTrue(catalogTypes.sourceChecksum() != null
                && !catalogTypes.sourceChecksum().isEmpty(), "source checksum must be computed");
        Assertions.assertEquals(2L, catalogTypes.insertedEstimate());

        LegacySchemaMigrationReport.ModuleReport inventoryA = module(tenantA, "inventory");
        Assertions.assertEquals(fx.invA(), inventoryA.sourceSchema());
        Assertions.assertEquals(4, inventoryA.tables().size());
        for (String name : List.of("warehouses", "warehouse_zones", "skus", "stock_balances")) {
            LegacySchemaMigrationReport.TableReport tableReport = table(inventoryA, name);
            Assertions.assertEquals(1L, tableReport.sourceRows(), name);
            Assertions.assertEquals("OK", tableReport.status());
        }

        Assertions.assertEquals(0L, countOwner("SELECT count(*) FROM public.warehouses"));
        Assertions.assertEquals(0L, countOwner(
                "SELECT count(*) FROM public.catalog_types WHERE code = 'SYS_SHARED'"));
        Assertions.assertEquals(1L, countOwner(
                "SELECT count(*) FROM public.legacy_migration_runs WHERE mode = 'dry-run' AND status = 'OK'"));
    }

    @Test
    @DisplayName("Apply copies rows preserving UUID/timestamps, skips shared nullable system rows, is idempotent")
    void applyCopiesRowsAndIsIdempotent() throws Exception {
        TwoTenantFixture fx = buildTwoTenantFixture();
        Path backup = tempBackup();

        LegacySchemaMigrationReport apply = migrator.execute(options(
                "--mode", "apply", "--backup-confirmed", backup.toString()));
        Assertions.assertEquals("OK", apply.status(), apply.errorMessage());
        Assertions.assertNull(apply.errorCode());

        Assertions.assertEquals(2L, countOwner("SELECT count(*) FROM public.warehouses"));
        Assertions.assertEquals(1L, countOwner(
                "SELECT count(*) FROM public.warehouses WHERE tenant_id = ?", fx.tenantA()));
        Assertions.assertEquals(1L, countOwner(
                "SELECT count(*) FROM public.warehouses WHERE tenant_id = ?", fx.tenantB()));
        Assertions.assertEquals(2L, countOwner("SELECT count(*) FROM public.warehouse_zones"));
        Assertions.assertEquals(2L, countOwner("SELECT count(*) FROM public.skus"));
        Assertions.assertEquals(2L, countOwner("SELECT count(*) FROM public.stock_balances"));
        Assertions.assertEquals(1L, countOwner(
                "SELECT count(*) FROM public.catalog_types WHERE code = 'SYS_SHARED' AND tenant_id IS NULL"));
        Assertions.assertEquals(2L, countOwner(
                "SELECT count(*) FROM public.catalog_types WHERE code LIKE 'CAT_%'"));
        long warehouseCountA = countOwner(
                "SELECT count(*) FROM public.warehouses WHERE tenant_id = ?", fx.tenantA());
        Assertions.assertEquals(1L, warehouseCountA);
        long epoch = countOwner("SELECT extract(epoch FROM created_at)::bigint FROM public.warehouses "
                + "WHERE tenant_id = ? LIMIT 1", fx.tenantA());
        Assertions.assertEquals(FIXED_TIME.getEpochSecond(), epoch,
                "Original timestamp must be preserved");

        long catalogExistingAcrossTenants = 0L;
        long catalogInsertedAcrossTenants = 0L;
        long catalogSkippedAcrossTenants = 0L;
        for (LegacySchemaMigrationReport.TenantReport tenantReport : apply.tenants()) {
            LegacySchemaMigrationReport.TableReport catalogReport =
                    table(module(tenantReport, "catalog"), "catalog_types");
            catalogExistingAcrossTenants += catalogReport.targetRowsExisting();
            catalogInsertedAcrossTenants += catalogReport.inserted();
            catalogSkippedAcrossTenants += catalogReport.skippedExisting();
        }
        Assertions.assertEquals(1L, catalogExistingAcrossTenants,
                "The shared system row is inserted by one tenant and seen as existing by the other");
        Assertions.assertEquals(3L, catalogInsertedAcrossTenants,
                "2 tenant rows + 1 shared system row must be inserted");
        Assertions.assertEquals(1L, catalogSkippedAcrossTenants,
                "The second tenant must skip the identical shared system row");

        LegacySchemaMigrationReport verify = migrator.execute(options("--mode", "verify"));
        Assertions.assertEquals("OK", verify.status(), verify.errorMessage());

        LegacySchemaMigrationReport secondApply = migrator.execute(options(
                "--mode", "apply", "--backup-confirmed", backup.toString()));
        Assertions.assertEquals("OK", secondApply.status(), secondApply.errorMessage());
        for (LegacySchemaMigrationReport.TenantReport tenantReport : secondApply.tenants()) {
            for (LegacySchemaMigrationReport.ModuleReport moduleReport : tenantReport.modules()) {
                for (LegacySchemaMigrationReport.TableReport tableReport : moduleReport.tables()) {
                    Assertions.assertEquals(0L, tableReport.inserted(),
                            "Idempotent apply must insert 0 for " + tableReport.table());
                    Assertions.assertEquals(tableReport.sourceRows(), tableReport.skippedExisting(),
                            "Idempotent apply must skip all existing rows for " + tableReport.table());
                }
            }
        }
        LegacySchemaMigrationReport verifyAgain = migrator.execute(options("--mode", "verify"));
        Assertions.assertEquals("OK", verifyAgain.status(), verifyAgain.errorMessage());
    }

    @Test
    @DisplayName("Identity column copy uses OVERRIDING SYSTEM VALUE and advances the target sequence")
    void identityColumnCopyUpdatesSequence() throws Exception {
        UUID tenant = createTenant("identity");
        String id8 = tenant.toString().replace("-", "").substring(0, 8);
        String schema = "tenant_" + id8 + "_inventory";
        createInventorySchema(schema);
        try (Connection connection = owner(); Statement st = connection.createStatement()) {
            st.execute("CREATE TABLE " + q(schema) + ".approval_history ("
                    + "id BIGINT PRIMARY KEY, tenant_id UUID NOT NULL, target_type VARCHAR(32) NOT NULL, "
                    + "target_id UUID NOT NULL, step_no INT NOT NULL, actor_id UUID NOT NULL, "
                    + "decision VARCHAR(16) NOT NULL, decided_at TIMESTAMPTZ NOT NULL)");
        }
        UUID targetId = UUID.randomUUID();
        UUID actorId = UUID.randomUUID();
        execOwner("INSERT INTO " + q(schema) + ".approval_history "
                        + "(id, tenant_id, target_type, target_id, step_no, actor_id, decision, decided_at) "
                        + "VALUES (?, ?, 'DOC', ?, 1, ?, 'APPROVE', ?)",
                7L, tenant, targetId, actorId, Timestamp.from(FIXED_TIME));
        addLedger(tenant, "inventory", schema, "ACTIVE");
        Path backup = tempBackup();

        LegacySchemaMigrationReport apply = migrator.execute(options(
                "--mode", "apply", "--backup-confirmed", backup.toString()));
        Assertions.assertEquals("OK", apply.status(), apply.errorMessage());
        Assertions.assertEquals(1L, countOwner(
                "SELECT count(*) FROM public.approval_history WHERE id = 7 AND tenant_id = ?", tenant));

        long nextId;
        try (Connection connection = owner();
             PreparedStatement ps = connection.prepareStatement(
                     "INSERT INTO public.approval_history "
                             + "(tenant_id, target_type, target_id, step_no, actor_id, decision) "
                             + "VALUES (?, 'DOC', ?, 1, ?, 'APPROVE') RETURNING id")) {
            ps.setObject(1, tenant);
            ps.setObject(2, targetId);
            ps.setObject(3, actorId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                nextId = rs.getLong(1);
            }
        }
        Assertions.assertEquals(8L, nextId, "Identity sequence must continue after migrated id 7");
    }

    @Test
    @DisplayName("Two tenants sharing the same id8 but distinct storage_schema copy by ledger without mixing")
    void sameId8TenantsWithDistinctSchemasStayIsolated() throws Exception {
        UUID tenantA = UUID.fromString("aaaaaaaa-1111-4111-8111-111111111111");
        UUID tenantB = UUID.fromString("aaaaaaaa-2222-4222-8222-222222222222");
        createTenantWithId(tenantA, "same-a");
        createTenantWithId(tenantB, "same-b");
        String catSchema = "tenant_aaaaaaaa_catalog";
        String invSchema = "tenant_aaaaaaaa_inventory";
        createCatalogSchema(catSchema);
        createInventorySchema(invSchema);
        addLedger(tenantA, "catalog", catSchema, "ACTIVE");
        addLedger(tenantB, "inventory", invSchema, "ACTIVE");
        UUID catalogRow = UUID.randomUUID();
        insertCatalogRow(catSchema, catalogRow, tenantA, "SAME_A_CAT", "KEY_A", FIXED_TIME);
        UUID warehouseId = UUID.randomUUID();
        insertWarehouseRow(invSchema, warehouseId, tenantB, "SAME_B_WH", "Warehouse B", FIXED_TIME);
        Path backup = tempBackup();

        LegacySchemaMigrationReport report = migrator.execute(options(
                "--mode", "apply", "--backup-confirmed", backup.toString()));
        Assertions.assertEquals("OK", report.status(), report.errorMessage());
        Assertions.assertEquals(1L, countOwner(
                "SELECT count(*) FROM public.catalog_types WHERE id = ? AND tenant_id = ?",
                catalogRow, tenantA));
        Assertions.assertEquals(0L, countOwner(
                "SELECT count(*) FROM public.catalog_types WHERE tenant_id = ?", tenantB));
        Assertions.assertEquals(1L, countOwner(
                "SELECT count(*) FROM public.warehouses WHERE id = ? AND tenant_id = ?",
                warehouseId, tenantB));
        Assertions.assertEquals(0L, countOwner(
                "SELECT count(*) FROM public.warehouses WHERE tenant_id = ?", tenantA));
        Assertions.assertEquals("OK", migrator.execute(options("--mode", "verify")).status());
    }

    @Test
    @DisplayName("Duplicate storage_schema across ledger rows fails closed with SCHEMA_CONFLICT")
    void duplicateSchemaFailsClosed() throws Exception {
        UUID tenantA = UUID.fromString("bbbbbbbb-1111-4111-8111-111111111111");
        UUID tenantB = UUID.fromString("bbbbbbbb-2222-4222-8222-222222222222");
        createTenantWithId(tenantA, "conf-a");
        createTenantWithId(tenantB, "conf-b");
        String schema = "tenant_bbbbbbbb_catalog";
        createCatalogSchema(schema);
        insertCatalogRow(schema, UUID.randomUUID(), tenantA, "CONF_CAT", "KEY_C", FIXED_TIME);
        addLedger(tenantA, "catalog", schema, "ACTIVE");
        addLedger(tenantB, "catalog", schema, "ACTIVE");

        LegacySchemaMigrationReport report = migrator.execute(options("--mode", "dry-run"));
        Assertions.assertEquals("FAILED", report.status());
        Assertions.assertEquals(LegacySchemaMigrator.ERR_SCHEMA_CONFLICT, report.errorCode());
        Assertions.assertEquals(0L, countOwner("SELECT count(*) FROM public.catalog_types WHERE code = 'CONF_CAT'"));
        Assertions.assertEquals(1L, countOwner(
                "SELECT count(*) FROM public.legacy_migration_runs WHERE status = 'FAILED' "
                        + "AND error_code = ?", LegacySchemaMigrator.ERR_SCHEMA_CONFLICT));
    }

    @Test
    @DisplayName("Schema suffix that contradicts tenant_plugins.plugin_key fails with SCHEMA_CONFLICT")
    void schemaSuffixModuleMismatchFailsClosed() throws Exception {
        UUID tenant = createTenant("suffix");
        String id8 = tenant.toString().replace("-", "").substring(0, 8);
        String inventorySchema = "tenant_" + id8 + "_inventory";
        createInventorySchema(inventorySchema);
        insertWarehouseRow(inventorySchema, UUID.randomUUID(), tenant, "MISMATCH_WH", "Wh", FIXED_TIME);
        addLedger(tenant, "catalog", inventorySchema, "ACTIVE");

        LegacySchemaMigrationReport report = migrator.execute(options("--mode", "dry-run"));
        Assertions.assertEquals("FAILED", report.status());
        Assertions.assertEquals(LegacySchemaMigrator.ERR_SCHEMA_CONFLICT, report.errorCode());
        Assertions.assertEquals(0L, countOwner("SELECT count(*) FROM public.warehouses"));
    }

    @Test
    @DisplayName("Orphan legacy schema not present in ledger fails with ORPHAN_SCHEMA")
    void orphanSchemaFailsClosed() throws Exception {
        createCatalogSchema("tenant_deadbeef_catalog");
        LegacySchemaMigrationReport report = migrator.execute(options("--mode", "dry-run"));
        Assertions.assertEquals("FAILED", report.status());
        Assertions.assertEquals(LegacySchemaMigrator.ERR_ORPHAN_SCHEMA, report.errorCode());
        Assertions.assertTrue(report.errorMessage().contains("tenant_deadbeef_catalog"));
    }

    @Test
    @DisplayName("Unknown source table fails with UNKNOWN_TABLE")
    void unknownTableFailsClosed() throws Exception {
        UUID tenant = createTenant("unknown-table");
        String id8 = tenant.toString().replace("-", "").substring(0, 8);
        String schema = "tenant_" + id8 + "_catalog";
        createCatalogSchema(schema);
        try (Connection connection = owner(); Statement st = connection.createStatement()) {
            st.execute("CREATE TABLE " + q(schema) + ".stray_table (id UUID PRIMARY KEY)");
        }
        insertCatalogRow(schema, UUID.randomUUID(), tenant, "UNK_CAT", "KEY_U", FIXED_TIME);
        addLedger(tenant, "catalog", schema, "ACTIVE");

        LegacySchemaMigrationReport report = migrator.execute(options("--mode", "dry-run"));
        Assertions.assertEquals("FAILED", report.status());
        Assertions.assertEquals(LegacySchemaMigrator.ERR_UNKNOWN_TABLE, report.errorCode());
    }

    @Test
    @DisplayName("Column mismatch in either direction fails with COLUMN_MISMATCH")
    void columnMismatchFailsClosed() throws Exception {
        UUID tenantExtra = createTenant("col-extra");
        String id8Extra = tenantExtra.toString().replace("-", "").substring(0, 8);
        String catalogSchema = "tenant_" + id8Extra + "_catalog";
        try (Connection connection = owner(); Statement st = connection.createStatement()) {
            st.execute("CREATE SCHEMA " + q(catalogSchema));
            st.execute("CREATE TABLE " + q(catalogSchema) + ".catalog_types ("
                    + "id UUID PRIMARY KEY, tenant_id UUID, code VARCHAR(64) NOT NULL, "
                    + "name_key VARCHAR(128) NOT NULL, created_at TIMESTAMPTZ NOT NULL, "
                    + "legacy_only_column TEXT)");
        }
        insertCatalogRow(catalogSchema, UUID.randomUUID(), tenantExtra, "COL_CAT", "KEY", FIXED_TIME);
        addLedger(tenantExtra, "catalog", catalogSchema, "ACTIVE");

        UUID tenantMissing = createTenant("col-missing");
        String id8Missing = tenantMissing.toString().replace("-", "").substring(0, 8);
        String inventorySchema = "tenant_" + id8Missing + "_inventory";
        try (Connection connection = owner(); Statement st = connection.createStatement()) {
            st.execute("CREATE SCHEMA " + q(inventorySchema));
            // warehouses.name is NOT NULL without default in public.warehouses.
            st.execute("CREATE TABLE " + q(inventorySchema) + ".warehouses ("
                    + "id UUID PRIMARY KEY, tenant_id UUID NOT NULL, code VARCHAR(64) NOT NULL, "
                    + "created_at TIMESTAMPTZ NOT NULL)");
        }
        execOwner("INSERT INTO " + q(inventorySchema) + ".warehouses "
                + "(id, tenant_id, code, created_at) VALUES (?, ?, ?, ?)",
                UUID.randomUUID(), tenantMissing, "COL_WH", Timestamp.from(FIXED_TIME));
        addLedger(tenantMissing, "inventory", inventorySchema, "ACTIVE");

        LegacySchemaMigrationReport report = migrator.execute(options("--mode", "dry-run"));
        Assertions.assertEquals("FAILED", report.status());
        Assertions.assertEquals(LegacySchemaMigrator.ERR_COLUMN_MISMATCH, report.errorCode());
        Assertions.assertTrue(report.errorMessage().contains("legacy_only_column"));
        Assertions.assertTrue(report.errorMessage().contains("public.warehouses.name"));
    }

    @Test
    @DisplayName("Source row with another tenant_id fails with TENANT_MISMATCH")
    void tenantMismatchFailsClosed() throws Exception {
        UUID tenant = createTenant("tenant-mismatch");
        UUID other = createTenant("other");
        String id8 = tenant.toString().replace("-", "").substring(0, 8);
        String schema = "tenant_" + id8 + "_catalog";
        createCatalogSchema(schema);
        insertCatalogRow(schema, UUID.randomUUID(), other, "TENANT_BAD", "KEY", FIXED_TIME);
        addLedger(tenant, "catalog", schema, "ACTIVE");

        LegacySchemaMigrationReport report = migrator.execute(options("--mode", "dry-run"));
        Assertions.assertEquals("FAILED", report.status());
        Assertions.assertEquals(LegacySchemaMigrator.ERR_TENANT_MISMATCH, report.errorCode());
    }

    @Test
    @DisplayName("NULL tenant_id on non-nullable module table fails with NULL_TENANT")
    void nullTenantFailsClosed() throws Exception {
        UUID tenant = createTenant("null-tenant");
        String id8 = tenant.toString().replace("-", "").substring(0, 8);
        String schema = "tenant_" + id8 + "_inventory";
        createInventorySchema(schema);
        try (Connection connection = owner(); Statement st = connection.createStatement()) {
            st.execute("ALTER TABLE " + q(schema) + ".warehouses ALTER COLUMN tenant_id DROP NOT NULL");
        }
        insertWarehouseRow(schema, UUID.randomUUID(), null, "NULL_WH", "Wh", FIXED_TIME);
        addLedger(tenant, "inventory", schema, "ACTIVE");

        LegacySchemaMigrationReport report = migrator.execute(options("--mode", "dry-run"));
        Assertions.assertEquals("FAILED", report.status());
        Assertions.assertEquals(LegacySchemaMigrator.ERR_NULL_TENANT, report.errorCode());
    }

    @Test
    @DisplayName("Existing target id with different content fails with CONFLICT_DIFF and is not overwritten")
    void conflictDiffFailsAndDoesNotOverwrite() throws Exception {
        UUID tenant = createTenant("conflict");
        String id8 = tenant.toString().replace("-", "").substring(0, 8);
        String schema = "tenant_" + id8 + "_catalog";
        createCatalogSchema(schema);
        UUID conflictId = UUID.randomUUID();
        UUID newId = UUID.randomUUID();
        insertCatalogRow(schema, conflictId, tenant, "CAT_CONFLICT", "NEW_VALUE", FIXED_TIME);
        insertCatalogRow(schema, newId, tenant, "CAT_NEW", "NEW_ROW", FIXED_TIME);
        addLedger(tenant, "catalog", schema, "ACTIVE");
        execOwner("INSERT INTO public.catalog_types (id, tenant_id, code, name_key, created_at) "
                + "VALUES (?, ?, ?, ?, ?)", conflictId, tenant, "CAT_CONFLICT", "OLD_VALUE",
                Timestamp.from(FIXED_TIME));
        Path backup = tempBackup();

        LegacySchemaMigrationReport report = migrator.execute(options(
                "--mode", "apply", "--backup-confirmed", backup.toString()));
        Assertions.assertEquals("FAILED", report.status());
        Assertions.assertEquals(LegacySchemaMigrator.ERR_CONFLICT_DIFF, report.errorCode());
        Assertions.assertEquals("OLD_VALUE", stringOwner(
                "SELECT name_key FROM public.catalog_types WHERE id = ?", conflictId),
                "Existing target row must not be overwritten");
        Assertions.assertEquals(0L, countOwner(
                "SELECT count(*) FROM public.catalog_types WHERE id = ?", newId),
                "Table transaction must roll back all inserts on conflict");
        Assertions.assertEquals(0L, countOwner(
                "SELECT count(*) FROM public.legacy_migration_runs WHERE status = 'OK'"));
    }

    @Test
    @DisplayName("Apply requires a readable --backup-confirmed file")
    void applyRequiresBackupConfirmed() throws Exception {
        UUID tenant = createTenant("backup");
        String id8 = tenant.toString().replace("-", "").substring(0, 8);
        String schema = "tenant_" + id8 + "_catalog";
        createCatalogSchema(schema);
        insertCatalogRow(schema, UUID.randomUUID(), tenant, "BACKUP_CAT", "KEY", FIXED_TIME);
        addLedger(tenant, "catalog", schema, "ACTIVE");

        LegacySchemaMigrationReport missing = migrator.execute(options("--mode", "apply"));
        Assertions.assertEquals("FAILED", missing.status());
        Assertions.assertEquals(LegacySchemaMigrator.ERR_BACKUP_REQUIRED, missing.errorCode());
        Assertions.assertEquals(0L, countOwner(
                "SELECT count(*) FROM public.catalog_types WHERE code = 'BACKUP_CAT'"));

        LegacySchemaMigrationReport badPath = migrator.execute(options(
                "--mode", "apply", "--backup-confirmed", "target/does-not-exist-backup.dump"));
        Assertions.assertEquals("FAILED", badPath.status());
        Assertions.assertEquals(LegacySchemaMigrator.ERR_BACKUP_REQUIRED, badPath.errorCode());
    }

    @Test
    @DisplayName("Running as openerp_app is rejected with FORBIDDEN_ROLE")
    void openerpAppRoleIsForbidden() throws Exception {
        LegacySchemaMigrationReport report = migrator.execute(LegacySchemaMigrator.Options.parse(new String[]{
                "--mode", "dry-run",
                "--jdbc-url", url,
                "--user", PostgresTestSupport.APP_USER,
                "--password", PostgresTestSupport.APP_PASSWORD
        }));
        Assertions.assertEquals("FAILED", report.status());
        Assertions.assertEquals(LegacySchemaMigrator.ERR_FORBIDDEN_ROLE, report.errorCode());
    }

    @Test
    @DisplayName("Ledger row whose storage_schema does not exist is skipped with SKIPPED_MISSING_SCHEMA warning")
    void missingSchemaIsWarningOnly() throws Exception {
        UUID tenant = createTenant("missing-schema");
        String id8 = tenant.toString().replace("-", "").substring(0, 8);
        addLedger(tenant, "catalog", "tenant_" + id8 + "_catalog", "ACTIVE");

        LegacySchemaMigrationReport report = migrator.execute(options("--mode", "dry-run"));
        Assertions.assertEquals("OK", report.status(), report.errorMessage());
        Assertions.assertTrue(report.tenants().isEmpty());
        Assertions.assertTrue(report.warnings().stream()
                .anyMatch(w -> w.startsWith("SKIPPED_MISSING_SCHEMA:")), "Warnings: " + report.warnings());
    }

    @Test
    @DisplayName("Ledger row pointing to a non-managed schema (e.g. public) is skipped with a warning")
    void nonManagedSchemaRowIsSkipped() throws Exception {
        UUID tenant = createTenant("non-managed");
        addLedger(tenant, "attendance", "public", "ACTIVE");
        LegacySchemaMigrationReport report = migrator.execute(options("--mode", "dry-run"));
        Assertions.assertEquals("OK", report.status(), report.errorMessage());
        Assertions.assertTrue(report.tenants().isEmpty());
        Assertions.assertTrue(report.warnings().stream()
                .anyMatch(w -> w.startsWith("SKIPPED_NON_MANAGED_SCHEMA:")),
                "Warnings: " + report.warnings());
    }

    @Test
    @DisplayName("Verify fails with VERIFY_FAILED when target rows diverge from source")
    void verifyFailsOnDivergence() throws Exception {
        buildTwoTenantFixture();
        Path backup = tempBackup();
        Assertions.assertEquals("OK", migrator.execute(options(
                "--mode", "apply", "--backup-confirmed", backup.toString())).status());
        execOwner("UPDATE public.warehouses SET name = 'TAMPERED' WHERE code LIKE 'WH_%'");

        LegacySchemaMigrationReport verify = migrator.execute(options("--mode", "verify"));
        Assertions.assertEquals("FAILED", verify.status());
        Assertions.assertEquals(LegacySchemaMigrator.ERR_VERIFY_FAILED, verify.errorCode());
        Assertions.assertTrue(verify.errorMessage().contains("warehouses"));
    }

    @Test
    @DisplayName("Rollback deletes only rows inserted by the run, preserves pre-existing rows, and is idempotent")
    void rollbackDeletesOnlyRunRowsAndIsIdempotent() throws Exception {
        UUID tenant = createTenant("rollback");
        String id8 = tenant.toString().replace("-", "").substring(0, 8);
        String schema = "tenant_" + id8 + "_catalog";
        createCatalogSchema(schema);
        UUID preExistingId = UUID.randomUUID();
        UUID insertedId = UUID.randomUUID();
        insertCatalogRow(schema, preExistingId, tenant, "CAT_PRE", "KEY_PRE", FIXED_TIME);
        insertCatalogRow(schema, insertedId, tenant, "CAT_NEW", "KEY_NEW", FIXED_TIME);
        addLedger(tenant, "catalog", schema, "ACTIVE");
        execOwner("INSERT INTO public.catalog_types (id, tenant_id, code, name_key, created_at) "
                + "VALUES (?, ?, ?, ?, ?)", preExistingId, tenant, "CAT_PRE", "KEY_PRE",
                Timestamp.from(FIXED_TIME));
        Path backup = tempBackup();

        LegacySchemaMigrationReport apply = migrator.execute(options(
                "--mode", "apply", "--backup-confirmed", backup.toString()));
        Assertions.assertEquals("OK", apply.status(), apply.errorMessage());
        LegacySchemaMigrationReport.TableReport catalogReport =
                table(module(tenant(apply, tenant), "catalog"), "catalog_types");
        Assertions.assertEquals(1L, catalogReport.inserted());
        Assertions.assertEquals(1L, catalogReport.skippedExisting());
        Assertions.assertEquals(2L, countOwner(
                "SELECT count(*) FROM public.catalog_types WHERE tenant_id = ?", tenant));

        LegacySchemaMigrationReport rollback = migrator.execute(options(
                "--mode", "rollback", "--run", apply.runId()));
        Assertions.assertEquals("ROLLED_BACK", rollback.status(), rollback.errorMessage());
        Assertions.assertNull(rollback.errorCode());
        Assertions.assertEquals(1L, countOwner(
                "SELECT count(*) FROM public.catalog_types WHERE tenant_id = ?", tenant),
                "Pre-existing row must remain after rollback");
        Assertions.assertEquals(1L, countOwner(
                "SELECT count(*) FROM public.catalog_types WHERE id = ?", preExistingId));
        Assertions.assertEquals(0L, countOwner(
                "SELECT count(*) FROM public.catalog_types WHERE id = ?", insertedId),
                "Inserted row must be deleted by rollback");

        LegacySchemaMigrationReport secondRollback = migrator.execute(options(
                "--mode", "rollback", "--run", apply.runId()));
        Assertions.assertEquals("ROLLED_BACK", secondRollback.status(), secondRollback.errorMessage());
        Assertions.assertNull(secondRollback.errorCode());
        Assertions.assertEquals(1L, countOwner(
                "SELECT count(*) FROM public.catalog_types WHERE tenant_id = ?", tenant));
        Assertions.assertEquals(3L, countOwner(
                "SELECT count(*) FROM public.legacy_migration_runs WHERE status IN ('OK','ROLLED_BACK')"));
        Assertions.assertEquals(2L, countOwner(
                "SELECT count(*) FROM public.legacy_migration_runs WHERE mode = 'rollback' "
                        + "AND status = 'ROLLED_BACK'"));
    }

    @Test
    @DisplayName("Rollback rejects runs that are not apply runs and missing run ids")
    void rollbackValidatesRunId() throws Exception {
        LegacySchemaMigrationReport missingRun = migrator.execute(options(
                "--mode", "rollback", "--run", UUID.randomUUID().toString()));
        Assertions.assertEquals("FAILED", missingRun.status());
        Assertions.assertEquals(LegacySchemaMigrator.ERR_RUN_NOT_FOUND, missingRun.errorCode());

        LegacySchemaMigrationReport noRun = migrator.execute(options("--mode", "rollback"));
        Assertions.assertEquals("FAILED", noRun.status());
        Assertions.assertEquals(LegacySchemaMigrator.ERR_RUN_REQUIRED, noRun.errorCode());
    }

    private static String q(String identifier) {
        return "\"" + identifier.replace("\"", "\"\"") + "\"";
    }
}
