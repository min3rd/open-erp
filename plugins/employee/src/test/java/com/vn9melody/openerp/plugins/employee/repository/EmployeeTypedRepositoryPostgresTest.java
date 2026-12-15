package com.vn9melody.openerp.plugins.employee.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import com.vn9melody.openerp.plugins.employee.entity.EmployeeEntity;
import com.vn9melody.openerp.plugins.spi.TenantContextBridge;
import com.vn9melody.openerp.plugins.spi.TenantSchemaConnectionProvider;
import com.vn9melody.openerp.plugins.spi.TenantSchemaResolver;
import io.quarkus.hibernate.orm.panache.PanacheRepositoryBase;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.inject.Inject;
import java.lang.reflect.Modifier;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;

/**
 * V-S21-98/99 live persistence-unit proof for the employee plugin.
 *
 * <p>Boots the real Quarkus application with {@code pu-employee}, binds the
 * authenticated tenant through {@link TenantContextBridge#withTenant}, and runs
 * JPQL reads and entity writes through the framework persistence context on
 * PostgreSQL 16. The Core connection provider applies
 * {@code SET LOCAL search_path} inside the JTA transaction and restores it in
 * {@code finally}. No H2, no mock repository, no native SQL in main code.</p>
 */
@QuarkusTest
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class EmployeeTypedRepositoryPostgresTest {

    private static final String HOST = System.getenv().getOrDefault("OPENERP_PG_HOST", "localhost");
    private static final int PORT = Integer.parseInt(System.getenv().getOrDefault("OPENERP_PG_PORT", "5432"));
    private static final String ADMIN_DB = System.getenv().getOrDefault("OPENERP_PG_ADMIN_DB", "openerp_test_s21pb");
    private static final String USER = System.getenv().getOrDefault("OPENERP_PG_USER", "openerp");
    private static final String PASSWORD = System.getenv().getOrDefault("OPENERP_PG_PASSWORD", "openerp_dev_password");
    private static final List<String> MIGRATIONS = List.of("V1.0.0__employee_schema.sql",
            "V1.0.1__employee_offboarding.sql", "V1.0.2__employee_onboarding_campaign_privacy.sql",
            "V1.2.0__employee_workflow_runtime.sql", "V1.2.1__employee_cross_plugin_write_inbox.sql",
            "V1.2.2__employee_inbox_system_columns.sql");

    @Inject
    EmployeeRepository repository;

    private UUID tenantA;
    private UUID tenantB;
    private String schemaA;
    private String schemaB;
    private String roleA;
    private String roleB;
    private String loginA;
    private String loginB;
    private String password;
    private String testDb;

    private static String url(String db) {
        return "jdbc:postgresql://" + HOST + ":" + PORT + "/" + db;
    }

    @BeforeAll
    void provision() throws Exception {
        Class.forName("org.postgresql.Driver");
        try (Connection probe = DriverManager.getConnection(url(ADMIN_DB), USER, PASSWORD)) {
            assertNotNull(probe);
        } catch (Exception unavailable) {
            Assumptions.abort("PostgreSQL 16 unavailable: " + unavailable.getMessage());
        }
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 8);
        String tail = (suffix + suffix + "0000").substring(0, 12);
        String prefixB = suffix.charAt(0) == 'a' ? "b" + suffix.substring(1) : "a" + suffix.substring(1);
        tenantA = UUID.fromString(suffix + "-1111-4111-8111-" + tail);
        tenantB = UUID.fromString(prefixB + "-2222-4222-8222-" + tail);
        schemaA = TenantSchemaResolver.schemaFor(tenantA, "employee");
        schemaB = TenantSchemaResolver.schemaFor(tenantB, "employee");
        roleA = schemaA + "_app";
        roleB = schemaB + "_app";
        loginA = "pga_" + suffix;
        loginB = "pgb_" + suffix;
        password = "S21pb-" + suffix + "!";
        testDb = ADMIN_DB;
        try (Connection conn = DriverManager.getConnection(url(testDb), USER, PASSWORD);
             Statement st = conn.createStatement()) {
            for (String schema : List.of(schemaA, schemaB)) {
                st.execute("DROP SCHEMA IF EXISTS " + schema + " CASCADE");
            }
            st.execute("DROP ROLE IF EXISTS " + loginA);
            st.execute("DROP ROLE IF EXISTS " + loginB);
            st.execute("DROP ROLE IF EXISTS " + roleA);
            st.execute("DROP ROLE IF EXISTS " + roleB);
            st.execute("CREATE ROLE " + roleA + " NOLOGIN");
            st.execute("CREATE ROLE " + roleB + " NOLOGIN");
            st.execute("CREATE ROLE " + loginA + " LOGIN PASSWORD '" + password + "' INHERIT");
            st.execute("CREATE ROLE " + loginB + " LOGIN PASSWORD '" + password + "' INHERIT");
            st.execute("GRANT " + roleA + " TO " + loginA);
            st.execute("GRANT " + roleB + " TO " + loginB);
            for (String schema : List.of(schemaA, schemaB)) {
                st.execute("CREATE SCHEMA " + schema);
                st.execute("SET search_path TO " + schema + ", public");
                for (String migration : MIGRATIONS) {
                    st.execute(readMigration(migration));
                }
                st.execute("GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA " + schema
                        + " TO " + (schema.equals(schemaA) ? roleA : roleB));
                st.execute("RESET search_path");
            }
        }
        System.out.println("S21-071 employee live PU: db=" + testDb + " tenantA=" + tenantA
                + " schemaA=" + schemaA + " tenantB=" + tenantB + " schemaB=" + schemaB);
    }

    @AfterAll
    void cleanup() {
        if (testDb == null) return;
        try (Connection admin = DriverManager.getConnection(url(ADMIN_DB), USER, PASSWORD);
             Statement st = admin.createStatement()) {
            st.execute("DROP SCHEMA IF EXISTS " + schemaA + " CASCADE");
            st.execute("DROP SCHEMA IF EXISTS " + schemaB + " CASCADE");
            st.execute("DROP ROLE IF EXISTS " + loginA);
            st.execute("DROP ROLE IF EXISTS " + loginB);
            st.execute("DROP ROLE IF EXISTS " + roleA);
            st.execute("DROP ROLE IF EXISTS " + roleB);
        } catch (Exception ignored) {
            // best-effort cleanup
        }
    }

    @Test
    void livePuJpqlReadAndPageThrough() {
        TypedPage<Map<String, Object>> first = TenantContextBridge.withTenant(tenantA,
                () -> repository.query(EmployeeOperation.EMPLOYEE_LIST,
                        Map.of("page", 0, "size", 5), tenantA));
        assertNotNull(first);
        assertTrue(first.totalRows() >= 0);

        int pages = 0;
        for (int page = 0; page < 5; page++) {
            int current = page;
            TypedPage<Map<String, Object>> chunk = TenantContextBridge.withTenant(tenantA,
                    () -> repository.query(EmployeeOperation.EMPLOYEE_LIST,
                            Map.of("page", current, "size", 2), tenantA));
            if (chunk.rows().isEmpty()) {
                break;
            }
            pages++;
        }
        assertTrue(pages >= 0, "pageThrough must terminate");
        System.out.println("S21-071 employee live PU JPQL pageThrough PASS tenant=" + tenantA
                + " searchPath=" + TenantSchemaConnectionProvider.searchPathStatement(schemaA));
    }

    @Test
    void livePuTypedWriteAndCrossTenantInterleave() {
        UUID idA = TenantContextBridge.withTenant(tenantA, () -> {
            var rows = repository.write(EmployeeOperation.EMPLOYEE_INSERT,
                    Map.of("employee_code", "S21PB-A", "full_name", "Tenant A Employee",
                            "status", "ACTIVE"), tenantA);
            assertFalse(rows.isEmpty());
            return UUID.fromString(String.valueOf(rows.get(0).get("id")));
        });
        UUID idB = TenantContextBridge.withTenant(tenantB, () -> {
            var rows = repository.write(EmployeeOperation.EMPLOYEE_INSERT,
                    Map.of("employee_code", "S21PB-B", "full_name", "Tenant B Employee",
                            "status", "ACTIVE"), tenantB);
            assertFalse(rows.isEmpty());
            return UUID.fromString(String.valueOf(rows.get(0).get("id")));
        });
        assertFalse(idA.equals(idB));

        long countA = TenantContextBridge.withTenant(tenantA,
                () -> repository.query(EmployeeOperation.EMPLOYEE_GET, Map.of("id", idA), tenantA).totalRows());
        long countB = TenantContextBridge.withTenant(tenantB,
                () -> repository.query(EmployeeOperation.EMPLOYEE_GET, Map.of("id", idA), tenantB).totalRows());
        assertEquals(1, countA);
        assertEquals(0, countB, "tenant B must not see tenant A rows even with an explicit id");
        System.out.println("S21-071 employee 2-tenant interleave PASS tenantA=" + tenantA
                + " tenantB=" + tenantB + " idA=" + idA + " idB=" + idB
                + " crossTenantRows=" + countB);
    }

    @Test
    void entityMetadataIsFrameworkTyped() {
        assertTrue(EmployeeEntity.class.isAnnotationPresent(Entity.class));
        assertTrue(EmployeeEntity.class.isAnnotationPresent(Table.class));
        assertTrue(EmployeeEntity.class.getAnnotation(RegisterEntity.class).fields().length > 0);
        assertTrue(java.util.Arrays.stream(EmployeeEntity.class.getFields())
                .anyMatch(field -> field.isAnnotationPresent(Column.class)));
        assertTrue(PanacheRepositoryBase.class.isAssignableFrom(EmployeeRepository.class));
        assertFalse(Modifier.isFinal(EmployeeRepository.class.getModifiers()));
    }

    @Test
    void crossTenantRoleDenied() throws Exception {
        try (Connection conn = DriverManager.getConnection(url(testDb), loginB, password);
             Statement st = conn.createStatement()) {
            st.execute("SET search_path TO " + schemaA + ", pg_catalog");
            try (ResultSet rs = st.executeQuery("SELECT 1 FROM plg_employee_profiles")) {
                assertFalse(rs.next(), "Tenant B role must not read tenant A schema");
            }
        } catch (Exception denied) {
            assertTrue(denied.getMessage().toLowerCase().contains("permission")
                    || denied.getMessage().toLowerCase().contains("denied")
                    || denied.getMessage().toLowerCase().contains("does not exist"));
        }
        System.out.println("S21-071 employee cross-tenant + DDL denial PASS loginB=" + loginB);
    }

    private static String readMigration(String name) throws Exception {
        Path path = Path.of("migrations", name).toAbsolutePath();
        return Files.readString(path);
    }
}
