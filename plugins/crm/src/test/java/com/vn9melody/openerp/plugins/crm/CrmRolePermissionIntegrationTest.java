package com.vn9melody.openerp.plugins.crm;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vn9melody.openerp.plugins.crm.bootstrap.CrmRolePermissionMatrix;
import com.vn9melody.openerp.plugins.crm.bootstrap.CrmRolePermissionMatrix.DefaultDataScope;
import com.vn9melody.openerp.plugins.crm.bootstrap.CrmRolePermissionMatrix.RoleDefault;
import com.vn9melody.openerp.plugins.crm.bootstrap.CrmRolePermissionSeeder;
import com.vn9melody.openerp.plugins.crm.support.CrmTestEnv;
import io.agroal.api.AgroalDataSource;
import io.quarkus.redis.datasource.RedisDataSource;
import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * TASK-804 integration test on real PostgreSQL 16 + Redis:
 * the idempotent CRM role/permission seed (3 new global system roles
 * {@code CFO}/{@code BRANCH_MANAGER}/{@code AUDITOR} plus the 9-role default
 * matrix from DES-API-S14-001 §1.5), the full 63-permission grant to
 * {@code TENANT_OWNER}/{@code TENANT_ADMIN}, and the guarantee that other
 * system roles are not widened.
 */
@QuarkusTest
@QuarkusTestResource(value = CrmTestEnv.class, restrictToAnnotatedClass = true)
class CrmRolePermissionIntegrationTest {

    @Inject
    AgroalDataSource dataSource;

    @Inject
    RedisDataSource redis;

    @Inject
    CrmRolePermissionSeeder seeder;

    @Test
    @DisplayName("Seed tạo 3 vai trò hệ thống mới + mapping 9 vai trò đúng DES-API §1.5 trên PostgreSQL thật")
    void seedsNewSystemRolesAndRoleMatrixOnRealPostgres() throws SQLException {
        try (Connection connection = dataSource.getConnection()) {
            assertEquals(CrmTestEnv.TEST_DB, stringValue(connection, "SELECT current_database()"),
                "Integration test must run on the dedicated CRM test database");

            for (String roleCode : CrmRolePermissionMatrix.NEW_SYSTEM_ROLES) {
                assertEquals(1L, count(connection,
                        "SELECT count(*) FROM roles WHERE tenant_id IS NULL AND code = ?", roleCode),
                    "New global system role missing: " + roleCode);
            }
            for (RoleDefault defaultRole : CrmRolePermissionMatrix.ROLE_DEFAULTS) {
                List<Object[]> rows = rows(connection,
                        "SELECT is_system, tenant_id FROM roles WHERE tenant_id IS NULL AND code = ?",
                        defaultRole.roleCode());
                assertEquals(1, rows.size(), "Expected one global role row for " + defaultRole.roleCode());
                assertEquals(Boolean.TRUE, rows.get(0)[0], defaultRole.roleCode() + " must be is_system=true");
                assertNull(rows.get(0)[1], defaultRole.roleCode() + " must have tenant_id NULL");
            }

            assertEquals(63L, count(connection,
                    "SELECT count(*) FROM permissions WHERE domain = 'crm'"),
                "All 63 crm:* permissions must be seeded");

            for (RoleDefault defaultRole : CrmRolePermissionMatrix.ROLE_DEFAULTS) {
                Set<String> actual = crmPermissionsOf(connection, defaultRole.roleCode());
                assertEquals(Set.copyOf(defaultRole.permissions()), actual,
                    "Role permission mapping mismatch for " + defaultRole.roleCode());
                assertTrue(actual.contains(CrmRolePermissionMatrix.WORKSPACE_READ),
                    defaultRole.roleCode() + " must include crm:workspace:read");
            }

            assertEquals(DefaultDataScope.OWN, dataScopeOf("TELESALES"));
            assertEquals(DefaultDataScope.OWN, dataScopeOf("SALES_REP"));
            assertEquals(DefaultDataScope.TEAM, dataScopeOf("SALES_MANAGER"));
            assertEquals(DefaultDataScope.BRANCH, dataScopeOf("BRANCH_MANAGER"));
            assertEquals(DefaultDataScope.BRANCH, dataScopeOf("AR_ACCOUNTANT"));
            assertEquals(DefaultDataScope.ALL, dataScopeOf("CFO"));
            assertEquals(DefaultDataScope.OWN, dataScopeOf("CS_STAFF"));
            assertEquals(DefaultDataScope.ALL, dataScopeOf("AUDITOR"));
            assertEquals(DefaultDataScope.ALL, dataScopeOf("CRM_ADMIN"));

            // AUDITOR is read/export only; no write/approve/manage/confirm/settle/record/reverse/import/convert/output.
            assertTrue(crmPermissionsOf(connection, "AUDITOR").stream()
                    .allMatch(permission -> permission.endsWith(":read") || permission.endsWith(":export")),
                "AUDITOR must be read/export only");
            assertEquals(Set.copyOf(CrmRolePermissionMatrix.PERMISSIONS),
                crmPermissionsOf(connection, "CRM_ADMIN"));

            assertFalse(crmPermissionsOf(connection, "TELESALES").contains("crm:lead:convert"));
            assertFalse(crmPermissionsOf(connection, "TELESALES").contains("crm:lead:assign"));
            assertFalse(crmPermissionsOf(connection, "TELESALES").contains("crm:account:manage"));

            assertFalse(crmPermissionsOf(connection, "SALES_REP").contains("crm:quotation:approve"));
            assertFalse(crmPermissionsOf(connection, "SALES_REP").contains("crm:credit-override:approve"));
            assertFalse(crmPermissionsOf(connection, "SALES_REP").contains("crm:rma:approve"));
            assertFalse(crmPermissionsOf(connection, "SALES_REP").contains("crm:contract:approve"));
            assertFalse(crmPermissionsOf(connection, "SALES_REP").contains("crm:payment:reverse"));
            assertFalse(crmPermissionsOf(connection, "SALES_REP").contains("crm:credit-limit:manage"));
            assertFalse(crmPermissionsOf(connection, "SALES_REP").contains("crm:settings:manage"));
            assertFalse(crmPermissionsOf(connection, "SALES_REP").contains("crm:audit:read"));

            assertFalse(crmPermissionsOf(connection, "SALES_MANAGER").contains("crm:contract:approve"));
            assertFalse(crmPermissionsOf(connection, "SALES_MANAGER").contains("crm:rma:approve"));
            assertFalse(crmPermissionsOf(connection, "SALES_MANAGER").contains("crm:payment:record"));
            assertFalse(crmPermissionsOf(connection, "SALES_MANAGER").contains("crm:settings:manage"));

            assertFalse(crmPermissionsOf(connection, "BRANCH_MANAGER").contains("crm:credit-limit:manage"));
            assertFalse(crmPermissionsOf(connection, "BRANCH_MANAGER").contains("crm:payment:record"));
            assertFalse(crmPermissionsOf(connection, "BRANCH_MANAGER").contains("crm:payment:reverse"));
            assertFalse(crmPermissionsOf(connection, "BRANCH_MANAGER").contains("crm:settings:manage"));

            assertFalse(crmPermissionsOf(connection, "AR_ACCOUNTANT").contains("crm:payment:reverse"));
            assertFalse(crmPermissionsOf(connection, "AR_ACCOUNTANT").contains("crm:lead:manage"));
            assertFalse(crmPermissionsOf(connection, "AR_ACCOUNTANT").contains("crm:quotation:manage"));
            assertFalse(crmPermissionsOf(connection, "AR_ACCOUNTANT").contains("crm:sales-order:manage"));
            assertFalse(crmPermissionsOf(connection, "AR_ACCOUNTANT").contains("crm:settings:manage"));

            assertFalse(crmPermissionsOf(connection, "CFO").contains("crm:lead:manage"));
            assertFalse(crmPermissionsOf(connection, "CFO").contains("crm:quotation:manage"));
            assertFalse(crmPermissionsOf(connection, "CFO").contains("crm:sales-order:manage"));
            assertFalse(crmPermissionsOf(connection, "CFO").contains("crm:sales-order:confirm"));
            assertFalse(crmPermissionsOf(connection, "CFO").contains("crm:payment:record"));
            assertFalse(crmPermissionsOf(connection, "CFO").contains("crm:settings:manage"));

            assertFalse(crmPermissionsOf(connection, "CS_STAFF").contains("crm:rma:approve"));
            assertFalse(crmPermissionsOf(connection, "CS_STAFF").contains("crm:rma:settle"));
            assertFalse(crmPermissionsOf(connection, "CS_STAFF").contains("crm:account:manage"));
            assertFalse(crmPermissionsOf(connection, "CS_STAFF").contains("crm:settings:manage"));
        }
    }

    @Test
    @DisplayName("TENANT_OWNER và TENANT_ADMIN nhận toàn bộ 63 permission CRM")
    void tenantOwnerAndAdminReceiveAll63CrmPermissions() throws SQLException {
        Set<String> expected = Set.copyOf(CrmRolePermissionMatrix.PERMISSIONS);
        try (Connection connection = dataSource.getConnection()) {
            for (String roleCode : List.of(CrmRolePermissionMatrix.TENANT_OWNER,
                    CrmRolePermissionMatrix.TENANT_ADMIN)) {
                Set<String> actual = crmPermissionsOf(connection, roleCode);
                assertEquals(expected, actual, roleCode + " must receive all 63 CRM permissions");
            }
        }
    }

    @Test
    @DisplayName("Role hệ thống khác không bị nới quyền CRM")
    void otherSystemRolesAreNotWidened() throws SQLException {
        try (Connection connection = dataSource.getConnection()) {
            for (String roleCode : List.of("GENERAL_MANAGER", "STAFF", "VIEWER")) {
                assertEquals(Set.of(), crmPermissionsOf(connection, roleCode),
                    roleCode + " must not be granted any CRM permission");
            }
        }
    }

    @Test
    @DisplayName("Seed idempotent: chạy lại không thêm role_permission/permission/role nào")
    void seedIsIdempotentOnRerun() throws SQLException {
        long rolesBefore;
        long permissionsBefore;
        long grantsBefore;
        try (Connection connection = dataSource.getConnection()) {
            rolesBefore = count(connection, "SELECT count(*) FROM roles WHERE tenant_id IS NULL");
            permissionsBefore = count(connection,
                    "SELECT count(*) FROM permissions WHERE domain = 'crm'");
            grantsBefore = count(connection, """
                    SELECT count(*) FROM role_permissions rp
                    JOIN roles r ON r.id = rp.role_id
                    JOIN permissions p ON p.id = rp.permission_id
                    WHERE r.tenant_id IS NULL AND p.domain = 'crm'
                    """);
        }

        int changed = seeder.seed();
        assertEquals(0, changed, "Re-running the CRM seed must insert no rows");

        try (Connection connection = dataSource.getConnection()) {
            assertEquals(rolesBefore,
                    count(connection, "SELECT count(*) FROM roles WHERE tenant_id IS NULL"));
            assertEquals(permissionsBefore,
                    count(connection, "SELECT count(*) FROM permissions WHERE domain = 'crm'"));
            assertEquals(grantsBefore, count(connection, """
                    SELECT count(*) FROM role_permissions rp
                    JOIN roles r ON r.id = rp.role_id
                    JOIN permissions p ON p.id = rp.permission_id
                    WHERE r.tenant_id IS NULL AND p.domain = 'crm'
                    """));
            for (RoleDefault defaultRole : CrmRolePermissionMatrix.ROLE_DEFAULTS) {
                assertEquals(Set.copyOf(defaultRole.permissions()),
                    crmPermissionsOf(connection, defaultRole.roleCode()),
                    "Mapping must remain exact after re-run for " + defaultRole.roleCode());
            }
        }
    }

    @Test
    @DisplayName("Redis thật (DB index riêng) round-trip key kiểm thử")
    void redisRoundTripOnDedicatedIndex() {
        String key = "crm:test:s14-804:" + UUID.randomUUID();
        try {
            redis.value(String.class).set(key, "ok");
            assertEquals("ok", redis.value(String.class).get(key));
        } finally {
            redis.key(String.class).del(key);
        }
    }

    private static DefaultDataScope dataScopeOf(String roleCode) {
        return CrmRolePermissionMatrix.findRoleDefault(roleCode).orElseThrow().dataScope();
    }

    private static Set<String> crmPermissionsOf(Connection connection, String roleCode) throws SQLException {
        List<String> codes = strings(connection, """
                SELECT p.code FROM role_permissions rp
                JOIN roles r ON r.id = rp.role_id
                JOIN permissions p ON p.id = rp.permission_id
                WHERE r.tenant_id IS NULL AND r.code = ? AND p.domain = 'crm'
                ORDER BY p.code
                """, roleCode);
        return new LinkedHashSet<>(codes);
    }

    private static String stringValue(Connection connection, String sql) throws SQLException {
        List<String> values = strings(connection, sql);
        return values.isEmpty() ? null : values.get(0);
    }

    private static long count(Connection connection, String sql, Object... params) throws SQLException {
        try (PreparedStatement statement = prepare(connection, sql, params);
             ResultSet resultSet = statement.executeQuery()) {
            return resultSet.next() ? resultSet.getLong(1) : 0L;
        }
    }

    private static List<String> strings(Connection connection, String sql, Object... params)
            throws SQLException {
        List<String> values = new ArrayList<>();
        try (PreparedStatement statement = prepare(connection, sql, params);
             ResultSet resultSet = statement.executeQuery()) {
            while (resultSet.next()) {
                values.add(resultSet.getString(1));
            }
        }
        return values;
    }

    private static List<Object[]> rows(Connection connection, String sql, Object... params)
            throws SQLException {
        List<Object[]> result = new ArrayList<>();
        try (PreparedStatement statement = prepare(connection, sql, params);
             ResultSet resultSet = statement.executeQuery()) {
            int columns = resultSet.getMetaData().getColumnCount();
            while (resultSet.next()) {
                Object[] row = new Object[columns];
                for (int i = 0; i < columns; i++) {
                    row[i] = resultSet.getObject(i + 1);
                }
                result.add(row);
            }
        }
        return result;
    }

    private static PreparedStatement prepare(Connection connection, String sql, Object... params)
            throws SQLException {
        PreparedStatement statement = connection.prepareStatement(sql);
        for (int i = 0; i < params.length; i++) {
            statement.setObject(i + 1, params[i]);
        }
        return statement;
    }
}
