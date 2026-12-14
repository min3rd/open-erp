package com.vn9melody.openerp.modules.plugin.db.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import com.vn9melody.openerp.core.api.ApiException;
import com.vn9melody.openerp.modules.plugin.datasource.TenantDatasourceService;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * TASK-602 on the real PostgreSQL 16 test database (no H2/mock): the contract
 * view is owned by {@code openerp_meta}, filters by {@code op_plugin_tenant()},
 * grants SELECT to the stable consumer {@code _app} role, survives credential
 * generation rotation, loses access after revoke and fails closed on a missing
 * source-column grant.
 */
@QuarkusTest
public class PluginDbContractViewServiceTest {

    private static final String CONTRACT = "employee.identity";
    private static final String VERSION = "1.0";

    @Inject
    PluginDbContractViewService contractViewService;

    @Inject
    TenantDatasourceService datasourceService;

    private UUID tenantA;
    private UUID tenantB;
    private String tenantA8;
    private String tenantB8;
    private String employeeA;
    private String attendanceA;
    private String employeeB;
    private String attendanceB;
    private final List<String> roles = new ArrayList<>();
    private final List<String> schemas = new ArrayList<>();

    @BeforeEach
    void setUp() throws SQLException {
        tenantA = UUID.randomUUID();
        tenantB = UUID.randomUUID();
        tenantA8 = tenantA.toString().replace("-", "").substring(0, 8);
        tenantB8 = tenantB.toString().replace("-", "").substring(0, 8);

        employeeA = datasourceService.ensureDatasource(tenantA, "employee").schema();
        attendanceA = datasourceService.ensureDatasource(tenantA, "attendance").schema();
        employeeB = datasourceService.ensureDatasource(tenantB, "employee").schema();
        attendanceB = datasourceService.ensureDatasource(tenantB, "attendance").schema();
        schemas.addAll(List.of(employeeA, attendanceA, employeeB, attendanceB));

        createEmployeeSource(employeeA);
        createDirectRole("pdb_" + tenantA8 + "_attendance_1", tenantA, "attendance", attendanceA);
        createDirectRole("pdb_" + tenantB8 + "_attendance_1", tenantB, "attendance", attendanceB);
        seedScope(tenantA);
        seedScope(tenantB);
    }

    @AfterEach
    void tearDown() {
        for (String schema : schemas) {
            quietly("DROP SCHEMA IF EXISTS " + quote(schema) + " CASCADE");
        }
        for (String role : roles) {
            quietly("DROP ROLE IF EXISTS " + quote(role));
        }
        for (String schema : schemas) {
            String reader = readerRole(schema);
            quietly("REVOKE ALL ON core_read.user_scope_v, core_read.user_manager_edge_v,"
                    + " core_read.department_closure_v FROM " + quote(reader));
            quietly("REVOKE EXECUTE ON FUNCTION public.op_plugin_tenant() FROM " + quote(reader));
            quietly("REVOKE USAGE ON SCHEMA core_read FROM " + quote(reader));
            quietly("DROP ROLE IF EXISTS " + quote(reader));
            quietly("REVOKE " + quote(schema + "_owner") + " FROM openerp_migrator");
            quietly("DROP ROLE IF EXISTS " + quote(schema + "_owner"));
            quietly("DROP ROLE IF EXISTS " + quote(schema + "_backup"));
            quietly("DROP ROLE IF EXISTS " + quote(schema + "_app"));
        }
        quietly("DELETE FROM core_meta.plugin_cross_plugin_grant WHERE tenant_id IN ('"
                + tenantA + "','" + tenantB + "')");
        quietly("DELETE FROM core_meta.plugin_db_audit WHERE tenant_id IN ('"
                + tenantA + "','" + tenantB + "')");
        quietly("DELETE FROM core_meta.plugin_db_role_binding WHERE tenant_id IN ('"
                + tenantA + "','" + tenantB + "')");
        quietly("DELETE FROM public.core_user_scope WHERE tenant_id IN ('"
                + tenantA + "','" + tenantB + "')");
    }

    @Test
    void provisionsTenantFilteredReadOnlyContractAndAuditsGrant() throws Exception {
        contractViewService.bootstrapProducerSource(tenantA, "employee", CONTRACT, VERSION,
                "trace-bootstrap");
        PluginDbContractViewService.ContractViewResult result = contractViewService.provision(
                tenantA, "attendance", CONTRACT, VERSION, "trace-provision");

        assertTrue(result.viewCreated());
        assertEquals("openerp_meta", queryString(
                "SELECT pg_get_userbyid(relowner) FROM pg_class WHERE oid = to_regclass('"
                        + employeeA + ".api_employee_identity_v')"));
        assertEquals("true", queryString(
                "SELECT option_value FROM pg_options_to_table("
                        + "(SELECT reloptions FROM pg_class WHERE oid = to_regclass('"
                        + employeeA + ".api_employee_identity_v')))"
                        + " WHERE option_name = 'security_barrier'"));
        assertEquals(1, queryIntAs(pdbRole(tenantA8), "SELECT count(*) FROM "
                + employeeA + ".api_employee_identity_v"));
        assertEquals("A-001", queryStringAs(pdbRole(tenantA8),
                "SELECT employee_code FROM " + employeeA + ".api_employee_identity_v"));

        // The schema deliberately contains a mislabeled tenant B row; the view
        // must still return tenant A only, and a spoofed GUC must not change it.
        assertEquals(1, queryIntAs(pdbRole(tenantA8),
                "SET app.current_tenant_id = '" + tenantB + "'",
                "SELECT count(*) FROM " + employeeA + ".api_employee_identity_v"));

        assertDenied(pdbRole(tenantA8),
                "SELECT * FROM " + employeeA + ".plg_employee_profiles");
        assertDenied(pdbRole(tenantA8), "SELECT * FROM public.core_user_scope");
        assertDenied(pdbRole(tenantA8),
                "UPDATE " + employeeA + ".api_employee_identity_v SET full_name = 'x'");

        assertEquals(1L, queryLong("SELECT count(*) FROM core_meta.plugin_cross_plugin_grant"
                + " WHERE tenant_id = '" + tenantA + "' AND consumer_plugin = 'attendance'"
                + " AND producer_plugin = 'employee' AND contract_name = '" + CONTRACT
                + "' AND contract_version = '" + VERSION + "' AND status = 'ACTIVE'"));
        assertTrue(hasColumnPrivilege("openerp_meta", employeeA + ".plg_employee_profiles",
                "tenant_id"));
        assertFalse(hasColumnPrivilege("openerp_meta", employeeA + ".plg_employee_profiles",
                "national_id"));

        assertEquals(1L, queryLong("SELECT count(*) FROM core_meta.plugin_db_audit"
                + " WHERE tenant_id = '" + tenantA + "' AND action = 'VIEW_GRANT'"
                + " AND detail->>'consumer' = 'attendance'"));
        assertEquals(2L, queryLong("SELECT count(*) FROM core_meta.plugin_db_audit"
                + " WHERE tenant_id = '" + tenantA + "' AND action = 'META_ROLE_USED'"
                + " AND detail->>'phase' = 'SUCCEEDED'"));
        assertEquals(0L, queryLong("SELECT count(*) FROM core_meta.plugin_db_audit"
                + " WHERE tenant_id = '" + tenantA + "' AND detail::text ~* '"
                + "password|secret|token|national_id|tax_code'"));
    }

    @Test
    void stableGrantSurvivesRotationAndRevokeRemovesIt() throws Exception {
        contractViewService.bootstrapProducerSource(tenantA, "employee", CONTRACT, VERSION,
                "trace-bootstrap");
        contractViewService.provision(tenantA, "attendance", CONTRACT, VERSION,
                "trace-provision");

        String rotated = pdbRole(tenantA8) + "_g2";
        createDirectRole(rotated, tenantA, "attendance", attendanceA);
        assertEquals(1, queryIntAs(rotated, "SELECT count(*) FROM "
                + employeeA + ".api_employee_identity_v"));

        contractViewService.revoke(tenantA, "attendance", CONTRACT, VERSION, "trace-revoke");

        assertDenied(pdbRole(tenantA8),
                "SELECT * FROM " + employeeA + ".api_employee_identity_v");
        assertDenied(rotated, "SELECT * FROM " + employeeA + ".api_employee_identity_v");
        assertEquals(1L, queryLong("SELECT count(*) FROM core_meta.plugin_cross_plugin_grant"
                + " WHERE tenant_id = '" + tenantA + "' AND contract_name = '" + CONTRACT
                + "' AND status = 'REVOKED'"));
        assertEquals(1L, queryLong("SELECT count(*) FROM core_meta.plugin_db_audit"
                + " WHERE tenant_id = '" + tenantA + "' AND action = 'VIEW_REVOKE'"));
    }

    @Test
    void crossTenantConsumerCannotReadProducerSchema() throws SQLException {
        contractViewService.bootstrapProducerSource(tenantA, "employee", CONTRACT, VERSION,
                "trace-bootstrap");
        contractViewService.provision(tenantA, "attendance", CONTRACT, VERSION,
                "trace-provision");

        assertDenied(pdbRole(tenantB8), "SELECT * FROM "
                + employeeA + ".api_employee_identity_v");
        // Tenant B's own Core-read remains tenant B, not tenant A.
        assertEquals(1, queryIntAs(pdbRole(tenantB8),
                "SELECT count(*) FROM core_read.user_scope_v"));
        assertFalse(relationExists(attendanceB + ".api_employee_identity_v"));
    }

    @Test
    void failsClosedWhenSourceGrantIsMissingAndWritesFailureAudit() {
        ApiException error = assertThrows(ApiException.class, () ->
                contractViewService.provision(tenantA, "attendance", CONTRACT, VERSION,
                        "trace-missing"));
        assertEquals("PLUGIN_DB_CONTRACT_PREFLIGHT_FAILED", error.getCode());
        assertFalse(relationExists(employeeA + ".api_employee_identity_v"));
        assertEquals(0L, queryLong("SELECT count(*) FROM core_meta.plugin_cross_plugin_grant"
                + " WHERE tenant_id = '" + tenantA + "' AND contract_name = '" + CONTRACT + "'"));
        assertTrue(queryLong("SELECT count(*) FROM core_meta.plugin_db_audit"
                + " WHERE tenant_id = '" + tenantA + "' AND action = 'META_ROLE_USED'"
                + " AND detail->>'phase' = 'FAILED'"
                + " AND detail->>'operation' = 'VIEW_PROVISION'") >= 1L);
        assertNotNull(error.getMessage());
    }

    @Test
    void rejectsContractsAndConsumersOutsideTheAllowlist() {
        ApiException unknownContract = assertThrows(ApiException.class, () ->
                contractViewService.provision(tenantA, "attendance", "employee.secret",
                        VERSION, "trace-unknown"));
        assertEquals("PLUGIN_DB_CONTRACT_UNSUPPORTED", unknownContract.getCode());

        ApiException wrongConsumer = assertThrows(ApiException.class, () ->
                contractViewService.provision(tenantA, "form", CONTRACT, VERSION,
                        "trace-wrong-consumer"));
        assertEquals("PLUGIN_DB_CONTRACT_UNSUPPORTED", wrongConsumer.getCode());
        assertEquals(403, wrongConsumer.getStatusCode());
    }

    private void createEmployeeSource(String schema) {
        execAsRole(schema + "_owner",
                "CREATE TABLE " + schema + ".plg_employee_profiles ("
                        + "id uuid PRIMARY KEY, tenant_id uuid NOT NULL,"
                        + "employee_code varchar(32) NOT NULL, full_name varchar(255) NOT NULL,"
                        + "user_id uuid, status varchar(32) NOT NULL,"
                        + "employee_type varchar(32) NOT NULL, exit_date date,"
                        + "national_id varchar(32),"
                        + "updated_at timestamptz NOT NULL DEFAULT now())",
                "INSERT INTO " + schema + ".plg_employee_profiles"
                        + " (id, tenant_id, employee_code, full_name, user_id, status,"
                        + " employee_type) VALUES"
                        + " ('33333333-3333-4333-8333-333333333333', '" + tenantA + "',"
                        + " 'A-001', 'Tenant A Employee', '11111111-1111-4111-8111-111111111111',"
                        + " 'ACTIVE', 'EMPLOYEE'),"
                        + " ('44444444-4444-4444-8444-444444444444', '" + tenantB + "',"
                        + " 'B-001', 'Mislabeled Tenant B Employee',"
                        + " '22222222-2222-4222-8222-222222222222', 'ACTIVE', 'EMPLOYEE')");
    }

    private void createDirectRole(String role, UUID tenantId, String pluginKey, String schema) {
        exec("CREATE ROLE " + quote(role)
                + " NOLOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE");
        roles.add(role);
        String reader = readerRole(schema);
        exec("GRANT " + quote(reader) + " TO " + quote(role));
        exec("GRANT " + quote(schema + "_app") + " TO " + quote(role));
        exec("INSERT INTO core_meta.plugin_db_role_binding"
                + " (role_name, tenant_id, plugin_key, schema_name, status, settings_status,"
                + " valid_until) VALUES ('" + role + "', '" + tenantId + "', '" + pluginKey
                + "', '" + schema + "', 'ACTIVE', 'APPLIED', now() + interval '1 hour')"
                + " ON CONFLICT (role_name) DO UPDATE SET status = 'ACTIVE',"
                + " valid_until = EXCLUDED.valid_until");
    }

    private void seedScope(UUID tenantId) {
        String user = UUID.randomUUID().toString();
        exec("INSERT INTO public.core_user_scope (tenant_id, user_id, version)"
                + " VALUES ('" + tenantId + "', '" + user + "', 1)");
    }

    private String readerRole(String schema) {
        String suffix = schema.substring("tenant_".length());
        int separator = suffix.indexOf('_');
        return "tenant_" + (separator > 0 ? suffix.substring(0, separator) : suffix) + "_reader";
    }

    private String pdbRole(String tenant8) {
        return "pdb_" + tenant8 + "_attendance_1";
    }

    private void assertDenied(String role, String sql) {
        try (Connection connection = admin();
             Statement statement = connection.createStatement()) {
            statement.execute("SET SESSION AUTHORIZATION " + quote(role));
            statement.execute(sql);
            fail("Expected permission denied for role " + role + ": " + sql);
        } catch (SQLException e) {
            assertEquals("42501", e.getSQLState(), "Unexpected SQLState: " + e.getMessage());
        }
    }

    private int queryIntAs(String role, String... statements) throws SQLException {
        try (Connection connection = admin();
             Statement statement = connection.createStatement()) {
            statement.execute("SET SESSION AUTHORIZATION " + quote(role));
            for (int index = 0; index < statements.length - 1; index++) {
                statement.execute(statements[index]);
            }
            try (ResultSet rows = statement.executeQuery(statements[statements.length - 1])) {
                rows.next();
                return rows.getInt(1);
            }
        }
    }

    private String queryStringAs(String role, String sql) throws SQLException {
        try (Connection connection = admin();
             Statement statement = connection.createStatement()) {
            statement.execute("SET SESSION AUTHORIZATION " + quote(role));
            try (ResultSet rows = statement.executeQuery(sql)) {
                return rows.next() ? rows.getString(1) : null;
            }
        }
    }

    private String queryString(String sql) {
        try (Connection connection = admin();
             Statement statement = connection.createStatement();
             ResultSet rows = statement.executeQuery(sql)) {
            return rows.next() ? rows.getString(1) : null;
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    private long queryLong(String sql) {
        try (Connection connection = admin();
             Statement statement = connection.createStatement();
             ResultSet rows = statement.executeQuery(sql)) {
            rows.next();
            return rows.getLong(1);
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    private boolean hasColumnPrivilege(String role, String table, String column) {
        try (Connection connection = admin();
             Statement statement = connection.createStatement();
             ResultSet rows = statement.executeQuery(
                     "SELECT has_column_privilege(CAST('" + role + "' AS name), CAST('"
                             + table + "' AS text), CAST('" + column + "' AS text), 'SELECT')")) {
            rows.next();
            return rows.getBoolean(1);
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    private boolean relationExists(String qualifiedName) {
        try (Connection connection = admin();
             Statement statement = connection.createStatement();
             ResultSet rows = statement.executeQuery(
                     "SELECT to_regclass('" + qualifiedName + "')")) {
            rows.next();
            return rows.getObject(1) != null;
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    private void exec(String sql) {
        try (Connection connection = admin();
             Statement statement = connection.createStatement()) {
            statement.execute(sql);
        } catch (SQLException e) {
            throw new IllegalStateException("SQL failed: " + sql, e);
        }
    }

    private void execAsRole(String role, String... statements) {
        try (Connection connection = admin()) {
            connection.setAutoCommit(false);
            try (Statement statement = connection.createStatement()) {
                statement.execute("SET LOCAL ROLE " + quote(role));
                for (String sql : statements) {
                    statement.execute(sql);
                }
            }
            connection.commit();
        } catch (SQLException e) {
            throw new IllegalStateException("SQL as " + role + " failed", e);
        }
    }

    private void quietly(String sql) {
        try (Connection connection = admin();
             Statement statement = connection.createStatement()) {
            statement.execute(sql);
        } catch (SQLException ignored) {
            // best-effort cleanup
        }
    }

    private Connection admin() throws SQLException {
        return datasourceService.openAdminConnection();
    }

    private String quote(String identifier) {
        return "\"" + identifier.replace("\"", "\"\"") + "\"";
    }
}
