package com.vn9melody.openerp.core.tenancy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vn9melody.openerp.core.api.ApiException;
import com.vn9melody.openerp.core.registry.TenantSchemaRegistryValidator;
import io.agroal.api.AgroalDataSource;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import jakarta.transaction.TransactionManager;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.UUID;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;

/**
 * Sprint 21 / TASK-632 PoC (DES-DB 17.1.1, AC-S21-19).
 *
 * <p>Runs on the real PostgreSQL 16 primary ({@code openerp_test}), never H2.
 * Two tenants of the SAME plugin each see only their own schema through the
 * Core-owned {@link TenantSchemaConnectionProvider}; cross-tenant access is
 * denied both at the resolver (unregistered pair / context mismatch / no JTA
 * transaction) and at the database role boundary.</p>
 */
@QuarkusTest
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class TenantSchemaResolverIsolationTest {

    private static final String PLUGIN = "poc";
    private static final String ROLE_A = "s21_046_a_app";
    private static final String ROLE_B = "s21_046_b_app";
    private static final String ROLE_PASSWORD = "local-poc-only";
    // Distinct first-8-hex prefixes: the schema id is derived from those bytes.
    private static final UUID TENANT_A = UUID.fromString("a0000001-0000-4000-8000-000000000001");
    private static final UUID TENANT_B = UUID.fromString("b0000002-0000-4000-8000-000000000002");
    private static final String CATALOG_ID = "11111111-2222-4333-8444-555555555555";

    @Inject
    TenantSchemaResolver schemaResolver;

    @Inject
    TenantSchemaRegistryValidator registryValidator;

    @Inject
    AgroalDataSource dataSource;

    @Inject
    TransactionManager transactionManager;

    @ConfigProperty(name = "quarkus.datasource.jdbc.url")
    String jdbcUrl;

    @ConfigProperty(name = "quarkus.datasource.username")
    String dbUser;

    @ConfigProperty(name = "quarkus.datasource.password")
    String dbPassword;

    private String schemaA;
    private String schemaB;

    @BeforeAll
    void seedRealSchemasAndRegistry() throws Exception {
        schemaA = TenantSchemaResolver.schemaFor(TENANT_A, PLUGIN);
        schemaB = TenantSchemaResolver.schemaFor(TENANT_B, PLUGIN);
        try (Connection connection = admin()) {
            // Idempotent fixtures: a previous interrupted run must not leak state.
            execute(connection, "DROP SCHEMA IF EXISTS " + schemaA + " CASCADE");
            execute(connection, "DROP SCHEMA IF EXISTS " + schemaB + " CASCADE");
            execute(connection, "CREATE SCHEMA " + schemaA);
            execute(connection, "CREATE SCHEMA " + schemaB);
            execute(connection, "CREATE TABLE " + schemaA + ".poc_marker(marker text)");
            execute(connection, "CREATE TABLE " + schemaB + ".poc_marker(marker text)");
            insertMarker(connection, schemaA, "TENANT-A-ONLY");
            insertMarker(connection, schemaB, "TENANT-B-ONLY");

            insertTenant(connection, TENANT_A, "s21-046-a");
            insertTenant(connection, TENANT_B, "s21-046-b");
            execute(connection, "DELETE FROM tenant_plugins WHERE tenant_id IN ('" + TENANT_A + "','" + TENANT_B
                + "') AND plugin_key = '" + PLUGIN + "'");
            execute(connection, "DELETE FROM plugin_catalog WHERE plugin_key = '" + PLUGIN + "'");
            execute(connection, "INSERT INTO plugin_catalog (id, plugin_key, name_key, description_key) "
                + "VALUES ('" + CATALOG_ID + "', '" + PLUGIN + "', 'poc.name', 'poc.description') "
                + "ON CONFLICT (plugin_key) DO NOTHING");
            for (UUID tenant : new UUID[] {TENANT_A, TENANT_B}) {
                String schema = TenantSchemaResolver.schemaFor(tenant, PLUGIN);
                try (PreparedStatement statement = connection.prepareStatement(
                        "INSERT INTO tenant_plugins (id, tenant_id, catalog_id, plugin_key, status, "
                            + "storage_model, storage_schema) VALUES (?, ?, ?, ?, 'ACTIVE', "
                            + "'DEDICATED_SCHEMA', ?) ON CONFLICT (tenant_id, plugin_key) DO UPDATE SET "
                            + "status = 'ACTIVE', storage_schema = EXCLUDED.storage_schema")) {
                    statement.setObject(1, UUID.randomUUID());
                    statement.setObject(2, tenant);
                    statement.setObject(3, UUID.fromString(CATALOG_ID));
                    statement.setString(4, PLUGIN);
                    statement.setString(5, schema);
                    statement.executeUpdate();
                }
            }
            execute(connection, "DELETE FROM sys_entity_registry WHERE plugin_id = '" + PLUGIN + "'");
            String metadata = "{\"fields\":[\"marker\"],\"schema_pattern\":\"^tenant_[0-9a-f]{8}_poc$\","
                + "\"repository_signature\":\"PocMarkerRepository\"}";
            try (PreparedStatement statement = connection.prepareStatement(
                    "INSERT INTO sys_entity_registry (id, plugin_id, entity_name, storage_type, "
                        + "table_or_collection, schema_definition) VALUES (gen_random_uuid(), ?, 'PocMarker', "
                        + "'postgres', 'poc_marker', CAST(? AS jsonb))")) {
                statement.setString(1, PLUGIN);
                statement.setString(2, metadata);
                statement.executeUpdate();
            }
            dropRole(connection, ROLE_A);
            dropRole(connection, ROLE_B);
            execute(connection, "CREATE ROLE " + ROLE_A + " LOGIN PASSWORD '" + ROLE_PASSWORD + "'");
            execute(connection, "CREATE ROLE " + ROLE_B + " LOGIN PASSWORD '" + ROLE_PASSWORD + "'");
            execute(connection, "GRANT CONNECT ON DATABASE openerp_test TO " + ROLE_A + ", " + ROLE_B);
            execute(connection, "GRANT USAGE ON SCHEMA " + schemaA + " TO " + ROLE_A);
            execute(connection, "GRANT SELECT ON " + schemaA + ".poc_marker TO " + ROLE_A);
            execute(connection, "GRANT USAGE ON SCHEMA " + schemaB + " TO " + ROLE_B);
            execute(connection, "GRANT SELECT ON " + schemaB + ".poc_marker TO " + ROLE_B);
        }
        registryValidator.invalidate();
    }

    @AfterAll
    void cleanUp() throws Exception {
        registryValidator.invalidate();
        try (Connection connection = admin()) {
            execute(connection, "DROP SCHEMA IF EXISTS " + schemaA + " CASCADE");
            execute(connection, "DROP SCHEMA IF EXISTS " + schemaB + " CASCADE");
            execute(connection, "DELETE FROM tenant_plugins WHERE tenant_id IN ('" + TENANT_A + "','" + TENANT_B
                + "') AND plugin_key = '" + PLUGIN + "'");
            execute(connection, "DELETE FROM sys_entity_registry WHERE plugin_id = '" + PLUGIN + "'");
            execute(connection, "DELETE FROM plugin_catalog WHERE plugin_key = '" + PLUGIN + "'");
            execute(connection, "DELETE FROM tenants WHERE id IN ('" + TENANT_A + "','" + TENANT_B + "')");
            dropRole(connection, ROLE_A);
            dropRole(connection, ROLE_B);
        }
    }

    private static void dropRole(Connection connection, String role) throws SQLException {
        // Database-level grants block DROP ROLE; revoke idempotently first.
        execute(connection, "DO $$ BEGIN REVOKE CONNECT ON DATABASE openerp_test FROM " + role
            + "; EXCEPTION WHEN undefined_object THEN NULL; END $$;");
        execute(connection, "DROP ROLE IF EXISTS " + role);
    }

    @Test
    @DisplayName("Two tenants of the same plugin resolve to distinct validated schemas")
    void twoTenantsResolveToTheirOwnSchema() {
        String resolvedA = schemaResolver.resolve(TENANT_A, PLUGIN);
        String resolvedB = schemaResolver.resolve(TENANT_B, PLUGIN);
        assertEquals(schemaA, resolvedA);
        assertEquals(schemaB, resolvedB);
        assertFalse(resolvedA.equals(resolvedB));
        assertTrue(TenantSchemaResolver.SCHEMA_PATTERN.matcher(resolvedA).matches());
        assertTrue(TenantSchemaResolver.SCHEMA_PATTERN.matcher(resolvedB).matches());
    }

    @Test
    @DisplayName("Core provider sets SET LOCAL search_path in JTA and each tenant reads only its own marker")
    void providerReadsOnlyOwnSchema() {
        assertEquals("TENANT-A-ONLY", readWithProvider(TENANT_A));
        assertEquals("TENANT-B-ONLY", readWithProvider(TENANT_B));
    }

    @Test
    @DisplayName("Cross-tenant and malformed identifiers fail closed")
    void crossTenantAndMalformedIdentifiersFailClosed() throws Exception {
        assertThrows(ApiException.class, () -> schemaResolver.resolve(TENANT_A, "unregistered"));
        assertThrows(ApiException.class, () -> schemaResolver.resolve(TENANT_A, "POC; DROP SCHEMA public"));
        assertThrows(ApiException.class, () -> schemaResolver.resolve(null, PLUGIN));

        // A connection requested for tenant A refuses to run in tenant B's authenticated context.
        TenantSchemaConnectionProvider providerA = provider(TENANT_A.toString());
        RuntimeException contextMismatch = assertThrows(RuntimeException.class, () -> TenantJpaContext.withTenant(
            TENANT_B, () -> QuarkusTransaction.requiringNew().call(() -> {
                try {
                    return providerA.getConnection();
                } catch (SQLException e) {
                    throw new IllegalStateException(e);
                }
            })));
        assertTrue(contextMismatch.getCause() instanceof SQLException);

        // No JTA transaction: SET LOCAL would be a no-op, so the provider refuses.
        assertThrows(SQLException.class, () -> provider(TENANT_A.toString()).getConnection());

        // Database role boundary: A's runtime credential cannot read B's schema.
        try (Connection connection = DriverManager.getConnection(jdbcUrl, ROLE_A, ROLE_PASSWORD)) {
            assertEquals("TENANT-A-ONLY", selectMarker(connection, schemaA));
            assertThrows(SQLException.class, () -> selectMarker(connection, schemaB));
        }
    }

    @Test
    @DisplayName("Regex and registry checks reject public/foreign schema identifiers")
    void regexAndRegistryValidateSchema() {
        assertFalse(TenantSchemaResolver.SCHEMA_PATTERN.matcher("public").matches());
        assertFalse(TenantSchemaResolver.SCHEMA_PATTERN.matcher("tenant_zzzzzzzz_poc").matches());
        assertFalse(registryValidator.validate(TENANT_A, PLUGIN, "public"));
        assertTrue(registryValidator.hasRegisteredEntity(PLUGIN, schemaA));
    }

    @Test
    @DisplayName("Fallback composite identifier resolves the same validated schema")
    void compositeFallbackResolvesSchema() {
        assertEquals(schemaA, schemaResolver.resolveComposite(TENANT_A + "|" + PLUGIN, null));
        assertEquals(schemaB, schemaResolver.resolveComposite(TENANT_B.toString(), PLUGIN));
        assertThrows(ApiException.class, () -> schemaResolver.resolveComposite("not-a-uuid|poc", null));
    }

    private String readWithProvider(UUID tenant) {
        return TenantJpaContext.withTenant(tenant, () -> QuarkusTransaction.requiringNew().call(() -> {
            try (Connection connection = provider(tenant.toString()).getConnection();
                 Statement statement = connection.createStatement();
                 ResultSet result = statement.executeQuery("SHOW search_path")) {
                assertTrue(result.next());
                assertTrue(result.getString(1).contains(schemaFor(tenant)), "search_path must pin the tenant schema");
            } catch (SQLException e) {
                throw new IllegalStateException(e);
            }
            try (Connection connection = provider(tenant.toString()).getConnection();
                 Statement statement = connection.createStatement();
                 ResultSet result = statement.executeQuery("SELECT marker FROM poc_marker")) {
                assertTrue(result.next());
                return result.getString(1);
            } catch (SQLException e) {
                throw new IllegalStateException(e);
            }
        }));
    }

    private String schemaFor(UUID tenant) {
        return TenantSchemaResolver.schemaFor(tenant, PLUGIN);
    }

    private TenantSchemaConnectionProvider provider(String tenantIdentifier) {
        return new TenantSchemaConnectionProvider(PLUGIN, tenantIdentifier, schemaResolver, dataSource,
            transactionManager);
    }

    private Connection admin() throws SQLException {
        return DriverManager.getConnection(jdbcUrl, dbUser, dbPassword);
    }

    private static void insertMarker(Connection connection, String schema, String marker) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "INSERT INTO " + schema + ".poc_marker(marker) VALUES (?)")) {
            statement.setString(1, marker);
            statement.executeUpdate();
        }
    }

    private static void insertTenant(Connection connection, UUID tenantId, String slug) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "INSERT INTO tenants (id, slug, name, type) VALUES (?, ?, ?, 'BUSINESS') "
                    + "ON CONFLICT (id) DO NOTHING")) {
            statement.setObject(1, tenantId);
            statement.setString(2, slug);
            statement.setString(3, "S21-046 PoC " + slug);
            statement.executeUpdate();
        }
    }

    private static String selectMarker(Connection connection, String schema) throws SQLException {
        try (Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery("SELECT marker FROM " + schema + ".poc_marker")) {
            assertTrue(result.next());
            return result.getString(1);
        }
    }

    private static void execute(Connection connection, String sql) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.execute(sql);
        }
    }
}
