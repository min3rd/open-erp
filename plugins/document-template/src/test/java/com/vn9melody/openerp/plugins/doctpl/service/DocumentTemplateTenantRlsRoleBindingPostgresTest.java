package com.vn9melody.openerp.plugins.doctpl.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.TestMethodOrder;

/**
 * BUG-328 / HANDOFF-S21-038 real PostgreSQL test: the {@code V1.0.2} migration must
 * bind the 16 document-template tenant policies to {@code public.op_plugin_tenant()}
 * instead of the legacy {@code app.tenant_id} GUC so DIRECT plugin sessions (which
 * never set that GUC, DES-ARCH-S21-001 §17.6) read their own tenant rows.
 *
 * <p>No H2, no mocked repository. A disposable database is created, the plugin
 * migrations {@code V1.0.0 -> V1.0.1 -> V1.0.2} are applied in Flyway version order,
 * and real LOGIN roles are mapped through a real {@code core_meta.plugin_db_role_binding}
 * table + {@code public.op_plugin_tenant()} function mirroring Core V11. RLS is enforced
 * because the login roles are neither table owners nor {@code BYPASSRLS}.</p>
 */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class DocumentTemplateTenantRlsRoleBindingPostgresTest {

    private static final String HOST = env("OPENERP_PG_HOST", "localhost");
    private static final int PORT = Integer.parseInt(env("OPENERP_PG_PORT", "5432"));
    private static final String ADMIN_DB = env("OPENERP_PG_ADMIN_DB", "openerp_dev");
    private static final String ADMIN_USER = env("OPENERP_PG_USER", "openerp");
    private static final String ADMIN_PASSWORD = env("OPENERP_PG_PASSWORD", "openerp_dev_password");

    private static final List<String> TABLES = List.of(
            "plg_doctpl_templates", "plg_doctpl_template_versions", "plg_doctpl_runtime_param_bindings",
            "plg_doctpl_data_sources", "plg_doctpl_approval_logs", "plg_doctpl_template_diffs",
            "plg_doctpl_output_snapshots", "plg_doctpl_output_revocations", "plg_doctpl_print_counters",
            "plg_doctpl_reprint_overrides", "plg_doctpl_distribution_ledger", "plg_doctpl_email_logs",
            "plg_doctpl_batch_jobs", "plg_doctpl_mail_channels", "plg_doctpl_brand_assets",
            "plg_doctpl_tenant_policies");

    private static final UUID TENANT_A_TEMPLATE_ID = UUID.fromString("aaaa1111-1111-4111-8111-111111111111");
    private static final UUID TENANT_A_VERSION_ID = UUID.fromString("aaaa1111-1111-4111-8111-111111111112");
    private static final UUID TENANT_B_TEMPLATE_ID = UUID.fromString("bbbb2222-2222-4222-8222-222222222221");
    private static final UUID ACTOR = UUID.fromString("33333333-3333-4333-8333-333333333333");

    private String testDb;
    private String schema;
    private String appRole;
    private String loginRoleA;
    private String loginRoleB;
    private String loginRolePending;
    private String loginRoleUnbound;
    private String password;
    private UUID tenantA;
    private UUID tenantB;

    @BeforeAll
    void provision() throws Exception {
        Class.forName("org.postgresql.Driver");
        try (Connection probe = DriverManager.getConnection(jdbcUrl(ADMIN_DB), ADMIN_USER, ADMIN_PASSWORD)) {
            assertNotNull(probe);
        } catch (SQLException unavailable) {
            Assumptions.abort("PostgreSQL 16 is not available: " + unavailable.getMessage());
        }

        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 8);
        String tail = (suffix + suffix + "0000").substring(0, 12);
        tenantA = UUID.fromString("a9111111-1111-4111-8111-" + tail);
        tenantB = UUID.fromString("b9222222-2222-4222-8222-" + tail);
        schema = "tenant_" + tenantA.toString().replace("-", "").substring(0, 8) + "_document_template";
        testDb = "s21_doctpl_rls_" + suffix;
        appRole = schema + "_app";
        loginRoleA = "pdb_doctpl_a_" + suffix;
        loginRoleB = "pdb_doctpl_b_" + suffix;
        loginRolePending = "pdb_doctpl_p_" + suffix;
        loginRoleUnbound = "pdb_doctpl_u_" + suffix;
        password = "S21DocTplRls#" + suffix;

        try (Connection admin = DriverManager.getConnection(jdbcUrl(ADMIN_DB), ADMIN_USER, ADMIN_PASSWORD);
             Statement st = admin.createStatement()) {
            st.execute("DROP DATABASE IF EXISTS " + testDb + " WITH (FORCE)");
            for (String role : List.of(appRole, loginRoleA, loginRoleB, loginRolePending, loginRoleUnbound)) {
                st.execute("DROP ROLE IF EXISTS " + role);
            }
            st.execute("CREATE DATABASE " + testDb);
            st.execute("CREATE ROLE " + appRole + " NOLOGIN");
            for (String login : List.of(loginRoleA, loginRoleB, loginRolePending, loginRoleUnbound)) {
                st.execute("CREATE ROLE " + login + " LOGIN PASSWORD '" + password + "' INHERIT");
                st.execute("GRANT " + appRole + " TO " + login);
                st.execute("GRANT CONNECT ON DATABASE " + testDb + " TO " + login);
            }
        }

        try (Connection db = DriverManager.getConnection(jdbcUrl(testDb), ADMIN_USER, ADMIN_PASSWORD);
             Statement st = db.createStatement()) {
            st.execute("CREATE SCHEMA core_meta");
            st.execute("CREATE TABLE core_meta.plugin_db_role_binding ("
                    + "role_name varchar(63) PRIMARY KEY,"
                    + "tenant_id uuid NOT NULL,"
                    + "plugin_key varchar(100) NOT NULL,"
                    + "schema_name varchar(63) NOT NULL,"
                    + "credential_id uuid,"
                    + "status varchar(16) NOT NULL CHECK (status IN ('PENDING', 'ACTIVE', 'REVOKED')),"
                    + "settings_status varchar(16) NOT NULL DEFAULT 'PENDING_DBA',"
                    + "settings_applied_at timestamptz,"
                    + "settings_applied_by varchar(128),"
                    + "valid_until timestamptz,"
                    + "created_at timestamptz NOT NULL DEFAULT now(),"
                    + "revoked_at timestamptz)");
            st.execute("CREATE OR REPLACE FUNCTION public.op_plugin_tenant() RETURNS uuid "
                    + "LANGUAGE sql STABLE SECURITY DEFINER "
                    + "SET search_path = pg_catalog, core_meta AS $$ "
                    + "SELECT b.tenant_id FROM core_meta.plugin_db_role_binding b "
                    + "WHERE b.role_name = session_user::text AND b.status = 'ACTIVE' "
                    + "AND (b.valid_until IS NULL OR b.valid_until > now()) $$");
            st.execute("REVOKE ALL ON FUNCTION public.op_plugin_tenant() FROM PUBLIC");
            st.execute("GRANT EXECUTE ON FUNCTION public.op_plugin_tenant() TO " + appRole);
            st.execute("INSERT INTO core_meta.plugin_db_role_binding "
                    + "(role_name, tenant_id, plugin_key, schema_name, status, settings_status) VALUES "
                    + "('" + loginRoleA + "', '" + tenantA + "', 'document-template', '" + schema + "', 'ACTIVE', 'APPLIED'),"
                    + "('" + loginRoleB + "', '" + tenantB + "', 'document-template', '" + schema + "', 'ACTIVE', 'APPLIED'),"
                    + "('" + loginRolePending + "', '" + tenantA + "', 'document-template', '" + schema + "', 'PENDING', 'PENDING_DBA')");
            // loginRoleUnbound intentionally has no binding row.
            st.execute("CREATE SCHEMA " + schema);
            st.execute("REVOKE ALL ON SCHEMA " + schema + " FROM PUBLIC");
            // BUG-329: the published V1.0.1 seed migration resolves the tenant
            // from public.tenants by the schema-name prefix (no tenant GUC).
            st.execute("CREATE TABLE public.tenants (id uuid PRIMARY KEY,"
                    + " slug varchar(64) NOT NULL, name varchar(255) NOT NULL)");
            st.execute("INSERT INTO public.tenants (id, slug, name) VALUES ('"
                    + tenantA + "', 'doctpl-rls-a', 'DocTpl RLS A')");
        }

        applyMigration("V1.0.0__document_template_schema.sql");
        applyMigration("V1.0.1__system_seeded_templates.sql");
        applyMigration("V1.0.2__tenant_rls_role_binding.sql");
        // Re-apply to prove the migration is idempotent (DROP POLICY IF EXISTS + CREATE POLICY).
        applyMigration("V1.0.2__tenant_rls_role_binding.sql");
        seedTenantFixtures();
        grantAppPrivileges();
    }

    @AfterAll
    void tearDown() {
        if (testDb == null) {
            return;
        }
        try (Connection admin = DriverManager.getConnection(jdbcUrl(ADMIN_DB), ADMIN_USER, ADMIN_PASSWORD);
             Statement st = admin.createStatement()) {
            st.execute("DROP DATABASE IF EXISTS " + testDb + " WITH (FORCE)");
            for (String role : List.of(loginRoleA, loginRoleB, loginRolePending, loginRoleUnbound, appRole)) {
                st.execute("DROP ROLE IF EXISTS " + role);
            }
        } catch (SQLException ignored) {
            // best effort cleanup
        }
    }

    @Test
    @Order(1)
    void manifestChecksumsMatchMigrationFiles() throws Exception {
        Path pluginDir = repoRoot().resolve("plugins").resolve("document-template");
        JsonNode manifest = new ObjectMapper().readTree(pluginDir.resolve("plugin.json").toFile());
        JsonNode entry = null;
        for (JsonNode migration : manifest.path("migrations")) {
            if ("1.0.2".equals(migration.path("version").asText())) {
                entry = migration;
            }
        }
        assertNotNull(entry, "plugin.json must contain migration 1.0.2");
        assertEquals("V1.0.2__tenant_rls_role_binding.sql", entry.path("file").asText());
        assertEquals("V1.0.2__tenant_rls_role_binding.down.sql", entry.path("rollback_file").asText());
        assertFalse(entry.path("destructive").asBoolean(true), "migration must be non-destructive");
        assertFalse(entry.path("requires_backup").asBoolean(true), "migration must not require backup");

        Path up = pluginDir.resolve("migrations").resolve(entry.path("file").asText());
        Path down = pluginDir.resolve("migrations").resolve(entry.path("rollback_file").asText());
        assertEquals(entry.path("checksum").asText(), normalizedChecksum(up));
        assertEquals(entry.path("rollback_checksum").asText(), normalizedChecksum(down));
        System.out.println("[S21-038] manifest checksum OK: " + entry.path("file").asText()
                + " " + entry.path("checksum").asText());
        System.out.println("[S21-038] manifest rollback checksum OK: " + entry.path("rollback_file").asText()
                + " " + entry.path("rollback_checksum").asText());
    }

    @Test
    @Order(2)
    void allSixteenPoliciesAreBoundToRoleBindingFunction() throws Exception {
        try (Connection db = DriverManager.getConnection(jdbcUrl(testDb), ADMIN_USER, ADMIN_PASSWORD);
             var ps = db.prepareStatement("SELECT tablename, qual, with_check FROM pg_policies "
                     + "WHERE schemaname = ? AND policyname LIKE 'pol_%_tenant'")) {
            ps.setString(1, schema);
            List<String> found = new ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String table = rs.getString("tablename");
                    String qual = rs.getString("qual");
                    String check = rs.getString("with_check");
                    found.add(table);
                    assertTrue(qual.contains("op_plugin_tenant"), table + " USING must use op_plugin_tenant()");
                    assertFalse(qual.contains("current_setting"), table + " USING must not use GUC");
                    assertTrue(check.contains("op_plugin_tenant"), table + " WITH CHECK must use op_plugin_tenant()");
                    assertFalse(check.contains("current_setting"), table + " WITH CHECK must not use GUC");
                    if ("plg_doctpl_templates".equals(table)) {
                        assertTrue(check.contains("SYSTEM"), "templates WITH CHECK must keep scope_level <> 'SYSTEM'");
                    }
                    if ("plg_doctpl_template_versions".equals(table)
                            || "plg_doctpl_data_sources".equals(table)) {
                        assertTrue(check.contains("is_system_readonly"),
                                table + " WITH CHECK must keep NOT is_system_readonly");
                    }
                }
            }
            assertEquals(TABLES.size(), found.size(), "expected one bound policy per table: " + found);
        }

        try (Connection db = DriverManager.getConnection(jdbcUrl(testDb), ADMIN_USER, ADMIN_PASSWORD);
             var ps = db.prepareStatement("SELECT count(*) FROM pg_class c "
                     + "JOIN pg_namespace n ON n.oid = c.relnamespace "
                     + "WHERE n.nspname = ? AND c.relrowsecurity AND c.relname LIKE 'plg_doctpl_%'")) {
            ps.setString(1, schema);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                assertEquals(TABLES.size(), rs.getInt(1), "RLS must stay enabled on all 16 tables");
            }
        }
        System.out.println("[S21-038] 16 policies bound to public.op_plugin_tenant(); RLS enabled on 16 tables");
    }

    @Test
    @Order(3)
    void activeTenantRolesSeeOnlyTheirOwnRowsWithoutGuc() throws Exception {
        try (Connection a = DriverManager.getConnection(jdbcUrl(testDb), loginRoleA, password);
             Connection b = DriverManager.getConnection(jdbcUrl(testDb), loginRoleB, password)) {
            assertFalse(hasGuc(a), "tenant A direct session must not rely on app.tenant_id");
            assertFalse(hasGuc(b), "tenant B direct session must not rely on app.tenant_id");

            assertEquals(tenantA.toString(), scalar(a, "SELECT public.op_plugin_tenant()::text"));
            assertEquals(tenantB.toString(), scalar(b, "SELECT public.op_plugin_tenant()::text"));

            long rowsA = count(a, "SELECT count(*) FROM " + schema + ".plg_doctpl_templates");
            long rowsB = count(b, "SELECT count(*) FROM " + schema + ".plg_doctpl_templates");
            assertEquals(3L, rowsA, "tenant A sees 2 SYSTEM seeds + 1 tenant fixture");
            assertEquals(1L, rowsB, "tenant B sees only its own fixture");
            assertEquals("1", scalar(a, "SELECT count(DISTINCT tenant_id) FROM " + schema
                    + ".plg_doctpl_templates"), "tenant A must see exactly one tenant_id");
            assertEquals(tenantA.toString(), scalar(a,
                    "SELECT DISTINCT tenant_id::text FROM " + schema + ".plg_doctpl_templates"));
            assertEquals(tenantB.toString(), scalar(b,
                    "SELECT DISTINCT tenant_id::text FROM " + schema + ".plg_doctpl_templates"));

            System.out.println("[S21-038] role=" + loginRoleA + " tenant=" + tenantA
                    + " templates=" + rowsA + " guc=" + scalar(a, "SELECT coalesce(current_setting('app.tenant_id', true), '<unset>')"));
            System.out.println("[S21-038] role=" + loginRoleB + " tenant=" + tenantB
                    + " templates=" + rowsB + " guc=" + scalar(b, "SELECT coalesce(current_setting('app.tenant_id', true), '<unset>')"));
        }
    }

    @Test
    @Order(4)
    void pendingOrMissingBindingFailsClosed() throws Exception {
        try (Connection pending = DriverManager.getConnection(jdbcUrl(testDb), loginRolePending, password);
             Connection unbound = DriverManager.getConnection(jdbcUrl(testDb), loginRoleUnbound, password)) {
            assertFalse(hasGuc(pending), "pending session must not set app.tenant_id");
            assertFalse(hasGuc(unbound), "unbound session must not set app.tenant_id");
            assertEquals("", scalar(pending, "SELECT coalesce(public.op_plugin_tenant()::text, '')"));
            assertEquals("", scalar(unbound, "SELECT coalesce(public.op_plugin_tenant()::text, '')"));
            assertEquals(0L, count(pending, "SELECT count(*) FROM " + schema + ".plg_doctpl_templates"));
            assertEquals(0L, count(unbound, "SELECT count(*) FROM " + schema + ".plg_doctpl_templates"));

            for (String table : TABLES) {
                assertEquals(0L, count(unbound, "SELECT count(*) FROM " + schema + "." + table),
                        "unbound role must read 0 rows from " + table);
            }
            System.out.println("[S21-038] role=" + loginRolePending
                    + " status=PENDING op_plugin_tenant=<null> templates=0");
            System.out.println("[S21-038] role=" + loginRoleUnbound
                    + " status=MISSING op_plugin_tenant=<null> templates=0 tables=16");
        }
    }

    @Test
    @Order(5)
    void withCheckBlocksSystemCrossTenantAndSystemReadonlyWrites() throws Exception {
        try (Connection a = DriverManager.getConnection(jdbcUrl(testDb), loginRoleA, password)) {
            SQLException system = assertThrows(SQLException.class, () -> execute(a,
                    "INSERT INTO " + schema + ".plg_doctpl_templates "
                            + "(tenant_id, template_code, name, module_code, entity_type, scope_level, lang, "
                            + "designer_mode, paper_preset, is_system_readonly, status, created_by) VALUES "
                            + "('" + tenantA + "', 'RLS_SYSTEM_ATTEMPT', 'RLS system attempt', 'employee', "
                            + "'employee', 'SYSTEM', 'vi', 'VISUAL_PRINT', 'A4', TRUE, 'ACTIVE', '" + ACTOR + "')"));
            assertEquals("42501", system.getSQLState(), "SYSTEM template insert must be blocked by WITH CHECK");

            SQLException crossTenant = assertThrows(SQLException.class, () -> execute(a,
                    "INSERT INTO " + schema + ".plg_doctpl_templates "
                            + "(tenant_id, template_code, name, module_code, entity_type, scope_level, lang, "
                            + "designer_mode, paper_preset, is_system_readonly, status, created_by) VALUES "
                            + "('" + tenantB + "', 'RLS_CROSS_TENANT', 'RLS cross tenant', 'employee', "
                            + "'employee', 'TENANT', 'vi', 'VISUAL_PRINT', 'A4', FALSE, 'ACTIVE', '" + ACTOR + "')"));
            assertEquals("42501", crossTenant.getSQLState(),
                    "writing another tenant_id must be blocked by WITH CHECK");

            SQLException versionSystem = assertThrows(SQLException.class, () -> execute(a,
                    "INSERT INTO " + schema + ".plg_doctpl_template_versions "
                            + "(tenant_id, template_id, version_number, version_status, is_system_readonly, created_by) "
                            + "VALUES ('" + tenantA + "', '" + TENANT_A_TEMPLATE_ID + "', 9, 'DRAFT', TRUE, '"
                            + ACTOR + "')"));
            assertEquals("42501", versionSystem.getSQLState(),
                    "is_system_readonly template version insert must be blocked by WITH CHECK");

            SQLException dataSourceSystem = assertThrows(SQLException.class, () -> execute(a,
                    "INSERT INTO " + schema + ".plg_doctpl_data_sources "
                            + "(tenant_id, template_id, template_version_id, source_key, source_kind, plugin_key, "
                            + "entity_type, named_query_id, schema_hash, cardinality, is_system_readonly, created_by) "
                            + "VALUES ('" + tenantA + "', '" + TENANT_A_TEMPLATE_ID + "', '" + TENANT_A_VERSION_ID
                            + "', 'rls_probe', 'ENTITY', 'employee', 'Employee', 'employee.get', "
                            + "repeat('a', 64), 'ONE', TRUE, '" + ACTOR + "')"));
            assertEquals("42501", dataSourceSystem.getSQLState(),
                    "is_system_readonly data source insert must be blocked by WITH CHECK");

            // Positive control: a normal TENANT row for the bound tenant is accepted.
            execute(a, "INSERT INTO " + schema + ".plg_doctpl_templates "
                    + "(tenant_id, template_code, name, module_code, entity_type, scope_level, lang, "
                    + "designer_mode, paper_preset, is_system_readonly, status, created_by) VALUES "
                    + "('" + tenantA + "', 'RLS_APP_WRITE', 'RLS app write', 'employee', 'employee', "
                    + "'TENANT', 'vi', 'VISUAL_PRINT', 'A4', FALSE, 'ACTIVE', '" + ACTOR + "')");
            assertEquals(1L, count(a, "SELECT count(*) FROM " + schema
                    + ".plg_doctpl_templates WHERE template_code = 'RLS_APP_WRITE'"));
            System.out.println("[S21-038] WITH CHECK blocked SYSTEM template, cross-tenant tenant_id, "
                    + "is_system_readonly version/data source; normal TENANT insert accepted");
        }
    }

    @Test
    @Order(6)
    void downMigrationRestoresLegacyGucPoliciesWithoutDataLoss() throws Exception {
        long expectedA;
        try (Connection admin = DriverManager.getConnection(jdbcUrl(testDb), ADMIN_USER, ADMIN_PASSWORD)) {
            expectedA = count(admin, "SELECT count(*) FROM " + schema
                    + ".plg_doctpl_templates WHERE tenant_id = '" + tenantA + "'");
        }
        assertTrue(expectedA >= 3L, "tenant A fixture must still exist before rollback");

        applyMigration("V1.0.2__tenant_rls_role_binding.down.sql");

        try (Connection db = DriverManager.getConnection(jdbcUrl(testDb), ADMIN_USER, ADMIN_PASSWORD);
             var ps = db.prepareStatement("SELECT qual FROM pg_policies "
                     + "WHERE schemaname = ? AND policyname LIKE 'pol_%_tenant'")) {
            ps.setString(1, schema);
            int policies = 0;
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    policies++;
                    String qual = rs.getString(1);
                    assertTrue(qual.contains("current_setting"), "rollback must restore app.tenant_id predicate");
                    assertFalse(qual.contains("op_plugin_tenant"), "rollback must remove op_plugin_tenant predicate");
                }
            }
            assertEquals(TABLES.size(), policies);
        }

        try (Connection a = DriverManager.getConnection(jdbcUrl(testDb), loginRoleA, password)) {
            assertEquals(0L, count(a, "SELECT count(*) FROM " + schema + ".plg_doctpl_templates"),
                    "legacy GUC policy must fail closed when app.tenant_id is unset");
            execute(a, "SET app.tenant_id = '" + tenantA + "'");
            assertEquals(expectedA, count(a, "SELECT count(*) FROM " + schema + ".plg_doctpl_templates"),
                    "legacy GUC policy must expose tenant A rows again once the GUC is set");
        }

        try (Connection admin = DriverManager.getConnection(jdbcUrl(testDb), ADMIN_USER, ADMIN_PASSWORD)) {
            assertEquals(expectedA, count(admin, "SELECT count(*) FROM " + schema
                    + ".plg_doctpl_templates WHERE tenant_id = '" + tenantA + "'"),
                    "rollback must not delete or mutate rows");
        }
        System.out.println("[S21-038] rollback restored 16 legacy app.tenant_id policies; tenant A rows="
                + expectedA + " preserved; no-GUC read=0, GUC read=" + expectedA);
    }

    private void applyMigration(String fileName) throws Exception {
        String sql = readMigration("document-template", fileName);
        try (Connection conn = DriverManager.getConnection(jdbcUrl(testDb), ADMIN_USER, ADMIN_PASSWORD)) {
            conn.setAutoCommit(false);
            try (Statement st = conn.createStatement()) {
                st.execute("SET LOCAL search_path TO " + schema + ", public");
                st.execute(sql);
                conn.commit();
            } catch (Exception failure) {
                conn.rollback();
                throw failure;
            }
        }
    }

    private void seedTenantFixtures() throws Exception {
        try (Connection admin = DriverManager.getConnection(jdbcUrl(testDb), ADMIN_USER, ADMIN_PASSWORD);
             Statement st = admin.createStatement()) {
            // Two tenant rows in the SAME physical table prove RLS (not only schema isolation).
            st.execute("INSERT INTO " + schema + ".plg_doctpl_templates "
                    + "(id, tenant_id, template_code, name, module_code, entity_type, scope_level, lang, "
                    + "designer_mode, paper_preset, is_system_readonly, status, created_by) VALUES "
                    + "('" + TENANT_A_TEMPLATE_ID + "', '" + tenantA + "', 'RLS_FIXTURE_A', 'RLS fixture A', "
                    + "'employee', 'employee', 'TENANT', 'vi', 'VISUAL_PRINT', 'A4', FALSE, 'ACTIVE', '"
                    + ACTOR + "'),"
                    + "('" + TENANT_B_TEMPLATE_ID + "', '" + tenantB + "', 'RLS_FIXTURE_B', 'RLS fixture B', "
                    + "'employee', 'employee', 'TENANT', 'vi', 'VISUAL_PRINT', 'A4', FALSE, 'ACTIVE', '"
                    + ACTOR + "')");
            st.execute("INSERT INTO " + schema + ".plg_doctpl_template_versions "
                    + "(id, tenant_id, template_id, version_number, version_status, is_system_readonly, created_by) "
                    + "VALUES ('" + TENANT_A_VERSION_ID + "', '" + tenantA + "', '" + TENANT_A_TEMPLATE_ID
                    + "', 1, 'DRAFT', FALSE, '" + ACTOR + "')");
        }
    }

    private void grantAppPrivileges() throws Exception {
        try (Connection admin = DriverManager.getConnection(jdbcUrl(testDb), ADMIN_USER, ADMIN_PASSWORD);
             Statement st = admin.createStatement()) {
            st.execute("GRANT USAGE ON SCHEMA " + schema + " TO " + appRole);
            st.execute("GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA " + schema
                    + " TO " + appRole);
        }
    }

    private static boolean hasGuc(Connection conn) throws SQLException {
        String value = scalar(conn, "SELECT coalesce(current_setting('app.tenant_id', true), '')");
        return value != null && !value.isBlank();
    }

    private static String scalar(Connection conn, String sql) throws SQLException {
        try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            assertTrue(rs.next(), "query returned no row: " + sql);
            return rs.getString(1);
        }
    }

    private static long count(Connection conn, String sql) throws SQLException {
        try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            assertTrue(rs.next(), "count query returned no row: " + sql);
            return rs.getLong(1);
        }
    }

    private static void execute(Connection conn, String sql) throws SQLException {
        try (Statement st = conn.createStatement()) {
            st.execute(sql);
        }
    }

    private static String normalizedChecksum(Path file) throws Exception {
        byte[] content = Files.readAllBytes(file);
        String normalized = new String(content, StandardCharsets.UTF_8);
        if (!normalized.isEmpty() && normalized.codePointAt(0) == 0xFEFF) {
            normalized = normalized.substring(1);
        }
        normalized = normalized.replace("\r\n", "\n");
        byte[] digest = MessageDigest.getInstance("SHA-256")
                .digest(normalized.getBytes(StandardCharsets.UTF_8));
        return "sha256:" + HexFormat.of().formatHex(digest);
    }

    private static Path repoRoot() {
        Path cur = Path.of("").toAbsolutePath();
        while (cur != null && !Files.isDirectory(cur.resolve("plugins"))) {
            cur = cur.getParent();
        }
        if (cur == null) {
            throw new IllegalStateException("Cannot locate repo root containing plugins/");
        }
        return cur;
    }

    private static String readMigration(String pluginDir, String fileName) throws Exception {
        Path path = repoRoot().resolve("plugins").resolve(pluginDir).resolve("migrations").resolve(fileName);
        return Files.readString(path, StandardCharsets.UTF_8);
    }

    private static String jdbcUrl(String db) {
        return "jdbc:postgresql://" + HOST + ":" + PORT + "/" + db;
    }

    private static String env(String key, String fallback) {
        String value = System.getenv(key);
        return value == null || value.isBlank() ? fallback : value.trim();
    }
}
