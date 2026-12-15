package com.vn9melody.openerp.plugins.spi;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.UUID;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;

/**
 * TASK-643 PoC (ADR-S21-004 1.3 §14.1.4 step 4 / V-S21-97): two plugins × two
 * tenants interleaved on a REAL PostgreSQL 16 primary, each repository-bound
 * request reading only its own schema through Core's {@code SET LOCAL
 * search_path}. No H2, no mock DB.
 *
 * <p>Uses the exact SQL the shared {@link TenantSchemaConnectionProvider}
 * executes (its {@code searchPathStatement}) and the exact schema derivation
 * of {@link TenantSchemaResolver#schemaFor}. The dedicated database
 * {@code openerp_test_s21spi} is created/dropped by this test so it cannot
 * contaminate other sprint fixtures.</p>
 */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class PluginSchemaInterleavePostgresTest {

    private static final String DB = "openerp_test_s21spi";
    private static final String ADMIN_URL = env("OPENERP_TEST_ADMIN_JDBC_URL", "jdbc:postgresql://localhost:5432/postgres");
    private static final String TEST_URL = env("OPENERP_TEST_JDBC_URL", "jdbc:postgresql://localhost:5432/" + DB);
    private static final String USER = env("OPENERP_TEST_JDBC_USER", "openerp");
    private static final String PASSWORD = env("OPENERP_TEST_JDBC_PASSWORD", "openerp_dev_password");

    private static final UUID TENANT_A = UUID.fromString("a1000001-0000-4000-8000-000000000001");
    private static final UUID TENANT_B = UUID.fromString("b2000002-0000-4000-8000-000000000002");
    private static final String PLUGIN_1 = "catalog";
    private static final String PLUGIN_2 = "workflow";

    private String schemaA1;
    private String schemaA2;
    private String schemaB1;
    private String schemaB2;

    private static String env(String key, String fallback) {
        String value = System.getenv(key);
        if (value == null || value.isBlank()) {
            value = System.getProperty(key);
        }
        return value == null || value.isBlank() ? fallback : value;
    }

    @BeforeAll
    void createDedicatedDatabaseAndSchemas() throws Exception {
        try (Connection admin = DriverManager.getConnection(ADMIN_URL, USER, PASSWORD)) {
            execute(admin, "DROP DATABASE IF EXISTS " + DB);
            execute(admin, "CREATE DATABASE " + DB);
        }
        schemaA1 = TenantSchemaResolver.schemaFor(TENANT_A, PLUGIN_1);
        schemaA2 = TenantSchemaResolver.schemaFor(TENANT_A, PLUGIN_2);
        schemaB1 = TenantSchemaResolver.schemaFor(TENANT_B, PLUGIN_1);
        schemaB2 = TenantSchemaResolver.schemaFor(TENANT_B, PLUGIN_2);

        assertEquals("tenant_a1000001_catalog", schemaA1);
        assertEquals("tenant_a1000001_workflow", schemaA2);
        assertEquals("tenant_b2000002_catalog", schemaB1);
        assertEquals("tenant_b2000002_workflow", schemaB2);

        try (Connection connection = DriverManager.getConnection(TEST_URL, USER, PASSWORD)) {
            for (String schema : new String[] {schemaA1, schemaA2, schemaB1, schemaB2}) {
                execute(connection, "CREATE SCHEMA " + schema);
                execute(connection, "CREATE TABLE " + schema + ".probe_marker(marker text NOT NULL)");
            }
            insertMarker(connection, schemaA1, "A-CATALOG-ONLY");
            insertMarker(connection, schemaA2, "A-WORKFLOW-ONLY");
            insertMarker(connection, schemaB1, "B-CATALOG-ONLY");
            insertMarker(connection, schemaB2, "B-WORKFLOW-ONLY");
        }
    }

    @AfterAll
    void dropDedicatedDatabase() throws Exception {
        // Terminate any lingering session so the drop is deterministic.
        try (Connection admin = DriverManager.getConnection(ADMIN_URL, USER, PASSWORD)) {
            execute(admin, "SELECT pg_terminate_backend(pid) FROM pg_stat_activity WHERE datname = '" + DB + "' AND pid <> pg_backend_pid()");
            execute(admin, "DROP DATABASE IF EXISTS " + DB);
        }
    }

    @Test
    @DisplayName("2 plugins x 2 tenants interleave: each read sees only its own schema")
    void twoPluginsTwoTenantsInterleave() throws Exception {
        String[][] sequence = {
            {schemaA1, "A-CATALOG-ONLY"},
            {schemaB1, "B-CATALOG-ONLY"},
            {schemaA2, "A-WORKFLOW-ONLY"},
            {schemaB2, "B-WORKFLOW-ONLY"},
            {schemaA1, "A-CATALOG-ONLY"},
            {schemaB2, "B-WORKFLOW-ONLY"},
            {schemaB1, "B-CATALOG-ONLY"},
            {schemaA2, "A-WORKFLOW-ONLY"},
        };
        try (Connection connection = DriverManager.getConnection(TEST_URL, USER, PASSWORD)) {
            connection.setAutoCommit(false);
            for (int i = 0; i < sequence.length; i++) {
                String schema = sequence[i][0];
                String expected = sequence[i][1];
                assertTrue(TenantSchemaResolver.SCHEMA_PATTERN.matcher(schema).matches(), "schema regex at step " + i);
                try (Statement statement = connection.createStatement()) {
                    statement.execute(TenantSchemaConnectionProvider.searchPathStatement(schema));
                    try (ResultSet result = statement.executeQuery("SELECT marker FROM probe_marker")) {
                        assertTrue(result.next(), "marker row missing at step " + i);
                        assertEquals(expected, result.getString(1), "wrong tenant/plugin schema at step " + i);
                        assertFalse(result.next(), "unexpected extra row at step " + i);
                    }
                    statement.execute(TenantSchemaConnectionProvider.resetSearchPathStatement());
                }
                connection.commit();
            }
            connection.setAutoCommit(true);
        }
    }

    @Test
    @DisplayName("SET LOCAL is transaction-scoped: no schema leaks after commit/rollback")
    void searchPathDoesNotLeakOutsideTransaction() throws Exception {
        try (Connection connection = DriverManager.getConnection(TEST_URL, USER, PASSWORD)) {
            connection.setAutoCommit(false);
            try (Statement statement = connection.createStatement()) {
                statement.execute(TenantSchemaConnectionProvider.searchPathStatement(schemaA1));
                assertTrue(currentSchema(statement).contains(schemaA1));
                statement.execute("ROLLBACK");
                assertFalse(currentSchema(statement).contains(schemaA1));
            }
            connection.setAutoCommit(true);
        }
    }

    @Test
    @DisplayName("Resolver fails closed on missing tenant, malformed plugin key and shared sentinel")
    void resolverFailsClosed() {
        assertThrows(SchemaResolutionException.class, () -> TenantSchemaResolver.schemaFor(null, PLUGIN_1));
        assertThrows(SchemaResolutionException.class, () -> TenantSchemaResolver.schemaFor(TENANT_A, "catalog; DROP SCHEMA public"));
        assertThrows(SchemaResolutionException.class, () -> TenantSchemaResolver.parseTenant(TenantContextBridge.SHARED_TENANT_IDENTIFIER));
    }

    private static String currentSchema(Statement statement) throws SQLException {
        try (ResultSet result = statement.executeQuery("SHOW search_path")) {
            assertTrue(result.next());
            return result.getString(1);
        }
    }

    private static void insertMarker(Connection connection, String schema, String marker) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.execute("INSERT INTO " + schema + ".probe_marker(marker) VALUES ('" + marker + "')");
        }
    }

    private static void execute(Connection connection, String sql) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.execute(sql);
        }
    }
}
