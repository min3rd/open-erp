package com.vn9melody.openerp.plugins.doctpl.service;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * TASK-636 verification: document-template DIRECT typed reads on real PostgreSQL 16.
 *
 * <p>Reproduces the BUG-328 canonical fixture (6 template rows, 3 ACTIVE in the
 * tenant schema) and proves that the V1.0.2 RLS policy bound to
 * {@code public.op_plugin_tenant()} returns all 6 / 3 ACTIVE for the bound ACTIVE
 * plugin role, 0 for a different tenant and 0 for an unbound role. No GUC is
 * set and no H2/mock database is used (AGENTS #13/#33).</p>
 */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class DocumentTemplateDirectAccessParityPostgresTest {

    private static final String HOST = env("OPENERP_PG_HOST", "localhost");
    private static final String PORT = env("OPENERP_PG_PORT", "5432");
    private static final String ADMIN_DB = env("OPENERP_PG_ADMIN_DB", "openerp_dev");
    private static final String ADMIN_USER = env("OPENERP_PG_USER", "openerp");
    private static final String ADMIN_PASSWORD = env("OPENERP_PG_PASSWORD", "openerp_dev_password");

    // V1.0.1 is the immutable published seed migration (BUG-329, checksum
    // 28ef...); it is deliberately not applied here so this fixture isolates
    // the exact BUG-328 6-row/3-ACTIVE dataset. V1.0.1 is never edited.
    private static final List<String> MIGRATIONS = List.of(
            "V1.0.0__document_template_schema.sql",
            "V1.0.2__tenant_rls_role_binding.sql");

    private String testDb;
    private String schema;
    private String appRole;
    private String roleA;
    private String roleB;
    private String roleUnbound;
    private String password;
    private UUID tenantA;
    private UUID tenantB;

    @BeforeAll
    void provision() throws Exception {
        Class.forName("org.postgresql.Driver");
        try (Connection probe = DriverManager.getConnection(jdbcUrl(ADMIN_DB), ADMIN_USER, ADMIN_PASSWORD)) {
            assertNotNull(probe);
        } catch (SQLException unavailable) {
            Assumptions.abort("PostgreSQL 16 unavailable: " + unavailable.getMessage());
        }
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 8);
        tenantA = UUID.fromString("a6a61111-1111-4111-8111-" + suffix + suffix.substring(0, 4));
        tenantB = UUID.fromString("b6b62222-2222-4222-8222-" + suffix + suffix.substring(0, 4));
        schema = "tenant_" + tenantA.toString().replace("-", "").substring(0, 8) + "_document_template";
        testDb = "s21_doctpl_parity_" + suffix;
        appRole = schema + "_app";
        roleA = "pdb_doctpl_par_a_" + suffix;
        roleB = "pdb_doctpl_par_b_" + suffix;
        roleUnbound = "pdb_doctpl_par_u_" + suffix;
        password = "S21Parity#" + suffix;

        try (Connection admin = DriverManager.getConnection(jdbcUrl(ADMIN_DB), ADMIN_USER, ADMIN_PASSWORD);
             Statement st = admin.createStatement()) {
            st.execute("DROP DATABASE IF EXISTS " + testDb + " WITH (FORCE)");
            for (String r : List.of(appRole, roleA, roleB, roleUnbound)) st.execute("DROP ROLE IF EXISTS " + r);
            st.execute("CREATE DATABASE " + testDb);
            st.execute("CREATE ROLE " + appRole + " NOLOGIN");
            for (String login : List.of(roleA, roleB, roleUnbound)) {
                st.execute("CREATE ROLE " + login + " LOGIN PASSWORD '" + password + "' INHERIT");
                st.execute("GRANT " + appRole + " TO " + login);
                st.execute("GRANT CONNECT ON DATABASE " + testDb + " TO " + login);
            }
        }

        try (Connection db = DriverManager.getConnection(jdbcUrl(testDb), ADMIN_USER, ADMIN_PASSWORD);
             Statement st = db.createStatement()) {
            st.execute("CREATE SCHEMA " + schema);
            st.execute("GRANT USAGE ON SCHEMA " + schema + " TO " + appRole);
            st.execute("CREATE SCHEMA core_meta");
            st.execute("CREATE TABLE core_meta.plugin_db_role_binding ("
                    + "role_name varchar(63) PRIMARY KEY, tenant_id uuid NOT NULL,"
                    + "plugin_key varchar(100) NOT NULL, schema_name varchar(63) NOT NULL,"
                    + "status varchar(16) NOT NULL, settings_status varchar(16) DEFAULT 'PENDING_DBA')");
            st.execute("CREATE OR REPLACE FUNCTION public.op_plugin_tenant() RETURNS uuid "
                    + "LANGUAGE sql STABLE SECURITY DEFINER SET search_path = pg_catalog, core_meta AS $$ "
                    + "SELECT b.tenant_id FROM core_meta.plugin_db_role_binding b "
                    + "WHERE b.role_name = session_user::text AND b.status = 'ACTIVE' $$");
            st.execute("GRANT EXECUTE ON FUNCTION public.op_plugin_tenant() TO " + appRole);
            st.execute("INSERT INTO core_meta.plugin_db_role_binding "
                    + "(role_name, tenant_id, plugin_key, schema_name, status) VALUES "
                    + "('" + roleA + "','" + tenantA + "','document-template','" + schema + "','ACTIVE'),"
                    + "('" + roleB + "','" + tenantB + "','document-template','" + schema + "','ACTIVE')");
            // BUG-329: V1.0.1 resolves seed tenants by schema-name prefix from public.tenants.
            st.execute("CREATE TABLE public.tenants (id uuid PRIMARY KEY, slug varchar(64), name varchar(255))");
            st.execute("INSERT INTO public.tenants VALUES ('" + tenantA + "','parity-a','Parity A')");
        }
        for (String migration : MIGRATIONS) applyMigration(migration);
        seedSixRowsThreeActive();
        try (Connection db = DriverManager.getConnection(jdbcUrl(testDb), ADMIN_USER, ADMIN_PASSWORD);
             Statement st = db.createStatement()) {
            st.execute("GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA " + schema + " TO " + appRole);
        }
    }

    @AfterAll
    void tearDown() throws Exception {
        if (testDb == null) return;
        try (Connection admin = DriverManager.getConnection(jdbcUrl(ADMIN_DB), ADMIN_USER, ADMIN_PASSWORD);
             Statement st = admin.createStatement()) {
            st.execute("DROP DATABASE IF EXISTS " + testDb + " WITH (FORCE)");
            for (String r : List.of(roleA, roleB, roleUnbound, appRole)) st.execute("DROP ROLE IF EXISTS " + r);
        }
    }

    @Test
    void directReadSeesSixRowsThreeActiveAndIsTenantIsolated() throws Exception {
        try (Connection a = DriverManager.getConnection(jdbcUrl(testDb), roleA, password);
             Connection b = DriverManager.getConnection(jdbcUrl(testDb), roleB, password);
             Connection u = DriverManager.getConnection(jdbcUrl(testDb), roleUnbound, password)) {
            assertEquals(6L, count(a, "SELECT count(*) FROM " + schema + ".plg_doctpl_templates"),
                    "BUG-328 canonical fixture: bound DIRECT role sees all 6 rows");
            assertEquals(3L, count(a, "SELECT count(*) FROM " + schema
                            + ".plg_doctpl_templates WHERE status = 'ACTIVE'"),
                    "bound DIRECT role sees 3 ACTIVE rows");
            assertEquals(0L, count(b, "SELECT count(*) FROM " + schema + ".plg_doctpl_templates"),
                    "tenant B role sees 0 rows from tenant A schema");
            assertEquals(0L, count(u, "SELECT count(*) FROM " + schema + ".plg_doctpl_templates"),
                    "unbound role is fail-closed (0 rows)");
            System.out.println("[S21-636] document-template DIRECT parity 6 rows / 3 ACTIVE, "
                    + "tenant-B=0, unbound=0, no GUC set");
        }
    }

    private void seedSixRowsThreeActive() throws Exception {
        try (Connection db = DriverManager.getConnection(jdbcUrl(testDb), ADMIN_USER, ADMIN_PASSWORD);
             Statement st = db.createStatement()) {
            String status[] = {"ACTIVE", "ACTIVE", "ACTIVE", "ARCHIVED", "ARCHIVED", "ARCHIVED"};
            for (int i = 0; i < 6; i++) {
                st.execute("INSERT INTO " + schema + ".plg_doctpl_templates "
                        + "(id, tenant_id, template_code, name, module_code, entity_type, "
                        + "scope_level, designer_mode, paper_preset, status) VALUES ("
                        + "'" + UUID.randomUUID() + "','" + tenantA + "','PARITY_0" + i + "','Parity " + i
                        + "','employee','employee',"
                        + (i < 2 ? "'SYSTEM'" : "'TENANT'") + ","
                        + "'VISUAL_PRINT','A4','" + status[i] + "')");
            }
        }
    }

    private void applyMigration(String file) throws Exception {
        String sql = Files.readString(repoRoot().resolve("plugins").resolve("document-template")
                .resolve("migrations").resolve(file), StandardCharsets.UTF_8);
        try (Connection db = DriverManager.getConnection(jdbcUrl(testDb), ADMIN_USER, ADMIN_PASSWORD);
             Statement st = db.createStatement()) {
            st.execute("SET search_path TO " + schema + ", public");
            st.execute(sql);
        }
    }

    private static long count(Connection c, String sql) throws SQLException {
        try (Statement st = c.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            rs.next();
            return rs.getLong(1);
        }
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

    private static String jdbcUrl(String db) {
        return "jdbc:postgresql://" + HOST + ":" + PORT + "/" + db;
    }

    private static String env(String key, String fallback) {
        String v = System.getenv(key);
        return v == null || v.isBlank() ? fallback : v.trim();
    }
}
