package com.vn9melody.openerp.core.tenantisolation;

import com.vn9melody.openerp.core.security.TenantGucSupport;
import io.agroal.api.AgroalDataSource;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * AC-S19-01/02/04 on real PostgreSQL: role openerp_app, FORCE RLS, tenant GUC
 * isolation, cross-tenant write rejection and connection reuse.
 */
@QuarkusTest
class RlsTenantIsolationTest {

    @Inject
    AgroalDataSource dataSource;

    private UUID tenantA;
    private UUID tenantB;
    private UUID roleA;
    private UUID roleB;

    @BeforeEach
    void seed() throws SQLException {
        tenantA = UUID.randomUUID();
        tenantB = UUID.randomUUID();
        roleA = UUID.randomUUID();
        roleB = UUID.randomUUID();
        try (Connection connection = dataSource.getConnection()) {
            connection.setAutoCommit(true);
            insertTenant(connection, tenantA, "rls-a-" + tenantA.toString().substring(0, 8));
            insertTenant(connection, tenantB, "rls-b-" + tenantB.toString().substring(0, 8));
            insertRole(connection, roleA, tenantA, "RLS_A_" + roleA.toString().substring(0, 8));
            insertRole(connection, roleB, tenantB, "RLS_B_" + roleB.toString().substring(0, 8));
            insertPolicy(connection, UUID.randomUUID(), tenantA, roleA, "rls-resource-a");
            insertPolicy(connection, UUID.randomUUID(), tenantB, roleB, "rls-resource-b");
        }
    }

    @AfterEach
    void cleanup() throws SQLException {
        try (Connection connection = dataSource.getConnection()) {
            connection.setAutoCommit(true);
            deleteByTenant(connection, "role_data_policies", tenantA);
            deleteByTenant(connection, "role_data_policies", tenantB);
            deleteByTenant(connection, "roles", tenantA);
            deleteByTenant(connection, "roles", tenantB);
            deleteById(connection, "tenants", tenantA);
            deleteById(connection, "tenants", tenantB);
        }
    }

    @Test
    @DisplayName("AC-S19-01: no tenant GUC -> RLS returns 0 tenant rows (fail-closed)")
    void queryWithoutGucReturnsNoTenantRows() throws SQLException {
        long policies = inRuntimeTransaction(null,
            connection -> count(connection, "SELECT count(*) FROM role_data_policies WHERE tenant_id IS NOT NULL"));
        long tenantRoles = inRuntimeTransaction(null,
            connection -> count(connection, "SELECT count(*) FROM roles WHERE tenant_id IS NOT NULL"));

        Assertions.assertEquals(0L, policies, "Tenant-scoped policies must be invisible without a tenant GUC");
        Assertions.assertEquals(0L, tenantRoles, "Tenant roles must be invisible without a tenant GUC");
    }

    @Test
    @DisplayName("AC-S19-01: GUC tenant A only exposes tenant A rows")
    void gucScopesReadsToCurrentTenant() throws SQLException {
        long policiesA = inRuntimeTransaction(tenantA,
            connection -> count(connection, "SELECT count(*) FROM role_data_policies"));
        long crossTenantPolicies = inRuntimeTransaction(tenantA,
            connection -> count(connection, "SELECT count(*) FROM role_data_policies WHERE tenant_id = '" + tenantB + "'"));
        long roleAOnly = inRuntimeTransaction(tenantA,
            connection -> count(connection, "SELECT count(*) FROM roles WHERE code LIKE 'RLS_A_%'"));

        Assertions.assertEquals(1L, policiesA);
        Assertions.assertEquals(0L, crossTenantPolicies);
        Assertions.assertEquals(1L, roleAOnly);
    }

    @Test
    @DisplayName("AC-S19-01: GUC tenant A cannot INSERT a tenant B row")
    void crossTenantInsertIsRejected() throws SQLException {
        try (Connection connection = dataSource.getConnection()) {
            connection.setAutoCommit(false);
            setRuntimeRole(connection);
            TenantGucSupport.applyTenant(connection, tenantA);
            try (PreparedStatement statement = connection.prepareStatement(
                "INSERT INTO role_data_policies (id, tenant_id, role_id, resource) VALUES (?, ?, ?, ?)")) {
                statement.setObject(1, UUID.randomUUID());
                statement.setObject(2, tenantB);
                statement.setObject(3, roleB);
                statement.setString(4, "cross-tenant-attempt");
                SQLException failure = Assertions.assertThrows(SQLException.class, statement::executeUpdate,
                    "WITH CHECK must reject a row owned by another tenant");
                Assertions.assertTrue(failure.getMessage().toLowerCase().contains("row-level security")
                        || failure.getMessage().toLowerCase().contains("violates"),
                    "Unexpected rejection message: " + failure.getMessage());
            } finally {
                connection.rollback();
            }
        }
    }

    @Test
    @DisplayName("AC-S19-01/04: runtime requests execute as openerp_app (no superuser, no bypass)")
    void runtimeRoleIsNonOwner() throws SQLException {
        Object[] userAndFlags = inRuntimeTransaction(tenantA, connection -> {
            try (Statement statement = connection.createStatement();
                 ResultSet result = statement.executeQuery(
                     "SELECT current_user, r.rolsuper, r.rolbypassrls FROM pg_roles r "
                         + "WHERE r.rolname = current_user")) {
                result.next();
                return new Object[]{result.getString(1), result.getBoolean(2), result.getBoolean(3)};
            }
        });

        Assertions.assertEquals("openerp_app", userAndFlags[0]);
        Assertions.assertEquals(Boolean.FALSE, userAndFlags[1]);
        Assertions.assertEquals(Boolean.FALSE, userAndFlags[2]);
    }

    @Test
    @DisplayName("AC-S19-02: GUC and role are cleared when the transaction ends (connection reuse)")
    void gucDoesNotLeakAfterCommit() throws SQLException {
        try (Connection connection = dataSource.getConnection()) {
            connection.setAutoCommit(false);
            setRuntimeRole(connection);
            TenantGucSupport.applyTenant(connection, tenantA);
            Assertions.assertEquals(tenantA.toString(), TenantGucSupport.currentTenant(connection));
            connection.commit();

            String setting = TenantGucSupport.currentTenant(connection);
            Assertions.assertTrue(setting == null || setting.isBlank(),
                "Tenant GUC must be empty after commit, was: " + setting);
            try (Statement statement = connection.createStatement();
                 ResultSet result = statement.executeQuery("SELECT current_user")) {
                result.next();
                Assertions.assertEquals("openerp", result.getString(1),
                    "SET LOCAL ROLE must revert when the transaction ends");
            }

            // Reuse the same physical connection for a different tenant.
            connection.setAutoCommit(false);
            setRuntimeRole(connection);
            TenantGucSupport.applyTenant(connection, tenantB);
            long tenantBRows = count(connection, "SELECT count(*) FROM role_data_policies");
            connection.commit();
            Assertions.assertEquals(1L, tenantBRows);
        }
    }

    private void insertTenant(Connection connection, UUID id, String slug) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
            "INSERT INTO tenants (id, slug, name, type) VALUES (?, ?, ?, 'BUSINESS')")) {
            statement.setObject(1, id);
            statement.setString(2, slug);
            statement.setString(3, "RLS " + slug);
            statement.executeUpdate();
        }
    }

    private void insertRole(Connection connection, UUID id, UUID tenantId, String code) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
            "INSERT INTO roles (id, tenant_id, code, name, is_system) VALUES (?, ?, ?, ?, false)")) {
            statement.setObject(1, id);
            statement.setObject(2, tenantId);
            statement.setString(3, code);
            statement.setString(4, "Role " + code);
            statement.executeUpdate();
        }
    }

    private void insertPolicy(Connection connection, UUID id, UUID tenantId, UUID roleId, String resource)
            throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
            "INSERT INTO role_data_policies (id, tenant_id, role_id, resource) VALUES (?, ?, ?, ?)")) {
            statement.setObject(1, id);
            statement.setObject(2, tenantId);
            statement.setObject(3, roleId);
            statement.setString(4, resource);
            statement.executeUpdate();
        }
    }

    private void deleteByTenant(Connection connection, String table, UUID tenantId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
            "DELETE FROM " + table + " WHERE tenant_id = ?")) {
            statement.setObject(1, tenantId);
            statement.executeUpdate();
        }
    }

    private void deleteById(Connection connection, String table, UUID id) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
            "DELETE FROM " + table + " WHERE id = ?")) {
            statement.setObject(1, id);
            statement.executeUpdate();
        }
    }

    private void setRuntimeRole(Connection connection) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.execute("SET LOCAL ROLE openerp_app");
        }
    }

    private <T> T inRuntimeTransaction(UUID tenantId, SqlFunction<Connection, T> action) throws SQLException {
        try (Connection connection = dataSource.getConnection()) {
            connection.setAutoCommit(false);
            setRuntimeRole(connection);
            if (tenantId != null) {
                TenantGucSupport.applyTenant(connection, tenantId);
            }
            try {
                T result = action.apply(connection);
                connection.commit();
                return result;
            } catch (SQLException | RuntimeException e) {
                connection.rollback();
                throw e;
            }
        }
    }

    private long count(Connection connection, String sql) throws SQLException {
        try (Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery(sql)) {
            result.next();
            return result.getLong(1);
        }
    }

    @FunctionalInterface
    private interface SqlFunction<T, R> {
        R apply(T value) throws SQLException;
    }
}
