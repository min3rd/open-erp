package com.vn9melody.openerp.modules.plugin.db.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import com.vn9melody.openerp.modules.plugin.datasource.TenantDatasourceService;
import com.vn9melody.openerp.modules.plugin.db.view.PluginDbContractCatalog;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * TASK-603/TASK-604 fail-closed evidence on the real PostgreSQL 16 test
 * database: cross-tenant Core-read isolation (session_user mapping, GUC spoof
 * inert), Core base table/control-plane/DDL denial, revoked mapping, rotation,
 * audit append-only + action widening, platform secret/key boundary and a
 * static contract allowlist leak scan. No H2, no mocked repositories.
 */
@QuarkusTest
public class PluginDbSecurityFailClosedTest {

    @Inject
    TenantDatasourceService datasourceService;

    @ConfigProperty(name = "quarkus.datasource.jdbc.url")
    String jdbcUrl;

    private UUID tenantA;
    private UUID tenantB;
    private String tenantA8;
    private String tenantB8;
    private String schemaA;
    private String schemaB;
    private String pdbA;
    private String pdbB;
    private UUID userA;
    private UUID userB;
    private String currentDatabase;
    private final List<String> roles = new ArrayList<>();
    private final List<String> loginRoles = new ArrayList<>();
    private final List<String> schemas = new ArrayList<>();

    @BeforeEach
    void setUp() {
        tenantA = UUID.randomUUID();
        tenantB = UUID.randomUUID();
        tenantA8 = tenantA.toString().replace("-", "").substring(0, 8);
        tenantB8 = tenantB.toString().replace("-", "").substring(0, 8);
        schemaA = datasourceService.ensureDatasource(tenantA, "attendance").schema();
        schemaB = datasourceService.ensureDatasource(tenantB, "attendance").schema();
        schemas.addAll(List.of(schemaA, schemaB));

        pdbA = "pdb_" + tenantA8 + "_attendance_1";
        pdbB = "pdb_" + tenantB8 + "_attendance_1";
        createDirectRole(pdbA, tenantA, schemaA);
        createDirectRole(pdbB, tenantB, schemaB);
        userA = seedScope(tenantA);
        userB = seedScope(tenantB);
        currentDatabase = queryString("SELECT current_database()");
        execAsRole(schemaA + "_owner",
                "CREATE TABLE IF NOT EXISTS " + schemaA + ".plg_attendance_records ("
                        + "id uuid PRIMARY KEY, tenant_id uuid NOT NULL, code varchar(32))");
    }

    @AfterEach
    void tearDown() {
        for (String schema : schemas) {
            quietly("DROP SCHEMA IF EXISTS " + quote(schema) + " CASCADE");
        }
        for (String role : roles) {
            quietly("DROP ROLE IF EXISTS " + quote(role));
        }
        for (String role : loginRoles) {
            quietly("REVOKE CONNECT ON DATABASE " + quote(currentDatabase) + " FROM "
                    + quote(role));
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
        quietly("DELETE FROM core_meta.plugin_db_audit WHERE tenant_id IN ('"
                + tenantA + "','" + tenantB + "')");
        quietly("DELETE FROM core_meta.plugin_db_role_binding WHERE tenant_id IN ('"
                + tenantA + "','" + tenantB + "')");
        quietly("DELETE FROM public.core_user_scope WHERE tenant_id IN ('"
                + tenantA + "','" + tenantB + "')");
    }

    @Test
    void coreReadIsSessionUserScopedAndGucSpoofIsInert() throws SQLException {
        assertEquals(1, queryIntAs(pdbA, "SELECT count(*) FROM core_read.user_scope_v"
                + " WHERE user_id = '" + userA + "'"));
        assertEquals(0, queryIntAs(pdbA, "SELECT count(*) FROM core_read.user_scope_v"
                + " WHERE user_id = '" + userB + "'"));
        assertEquals(1, queryIntAs(pdbA,
                "SET app.current_tenant_id = '" + tenantB + "'",
                "SELECT count(*) FROM core_read.user_scope_v WHERE user_id = '" + userA + "'"));
        assertEquals(0, queryIntAs(pdbA,
                "SET app.current_tenant_id = '" + tenantB + "'",
                "SELECT count(*) FROM core_read.user_scope_v WHERE user_id = '" + userB + "'"));
        assertEquals(1, queryIntAs(pdbB, "SELECT count(*) FROM core_read.user_scope_v"
                + " WHERE user_id = '" + userB + "'"));
        assertEquals(0, queryIntAs(pdbB, "SELECT count(*) FROM core_read.user_scope_v"
                + " WHERE user_id = '" + userA + "'"));
    }

    @Test
    void coreBaseTablesControlPlaneAndOtherTenantAreDenied() {
        assertDenied(pdbA, "SELECT * FROM public.core_user_scope");
        assertDenied(pdbA, "SELECT * FROM public.core_user_manager_edge");
        assertDenied(pdbA, "SELECT * FROM public.core_department_closure");
        assertDenied(pdbA, "SELECT * FROM core_meta.plugin_db_role_binding");
        assertDenied(pdbA, "SELECT * FROM core_meta.plugin_db_credential");
        assertDenied(pdbA, "SELECT * FROM " + schemaB + ".plg_attendance_records");
    }

    @Test
    void ddlAndRoleEscalationAreDenied() {
        assertDenied(pdbA, "CREATE TABLE " + schemaA + ".hack (id int)");
        assertDenied(pdbA, "ALTER TABLE " + schemaA + ".plg_attendance_records"
                + " ADD COLUMN hack int");
        assertDenied(pdbA, "DROP TABLE " + schemaA + ".plg_attendance_records");
        assertDenied(pdbA, "CREATE SCHEMA hack_schema");
        assertDenied(pdbA, "SET ROLE " + readerRole(schemaB));
        assertDenied(pdbA, "SET ROLE openerp_control");
        assertRealLoginCannotSetSessionAuthorization();
    }

    @Test
    void revokedBindingMakesCoreReadReturnZeroRows() throws SQLException {
        exec("UPDATE core_meta.plugin_db_role_binding SET status = 'REVOKED'"
                + " WHERE role_name = '" + pdbA + "'");
        assertEquals(0, queryIntAs(pdbA, "SELECT count(*) FROM core_read.user_scope_v"));
        exec("UPDATE core_meta.plugin_db_role_binding SET status = 'ACTIVE'"
                + " WHERE role_name = '" + pdbA + "'");
        assertEquals(1, queryIntAs(pdbA, "SELECT count(*) FROM core_read.user_scope_v"));
    }

    @Test
    void credentialRotationKeepsCoreReadThroughStableReaderRole() throws SQLException {
        String rotated = pdbA + "_g2";
        createDirectRole(rotated, tenantA, schemaA);
        assertEquals(1, queryIntAs(rotated, "SELECT count(*) FROM core_read.user_scope_v"));
    }

    @Test
    void auditIsAppendOnlyAndS26ActionsAreAccepted() throws SQLException {
        assertEquals(64, queryInt("SELECT character_maximum_length"
                + " FROM information_schema.columns WHERE table_schema = 'core_meta'"
                + " AND table_name = 'plugin_db_audit' AND column_name = 'action'"));
        assertTrue(queryLong("SELECT count(*) FROM pg_constraint"
                + " WHERE conrelid = 'core_meta.plugin_db_audit'::regclass"
                + " AND conname = 'chk_plugin_db_audit_action'"
                + " AND pg_get_constraintdef(oid) LIKE"
                + " '%RESTORE_CONTRACT_VIEW_REPROVISION_SKIPPED%'") == 1L);

        // openerp_app writes with the authenticated tenant GUC.
        execAsRole("openerp_app",
                "SELECT set_config('app.current_tenant_id', '" + tenantA + "', true)",
                "INSERT INTO core_meta.plugin_db_audit"
                        + " (tenant_id, plugin_key, action, actor, trace_id, detail)"
                        + " VALUES ('" + tenantA + "', 'attendance', 'PLATFORM_ACCESS',"
                        + " 'openerp_platform', 's21-sec-app', '{}'::jsonb)");
        // openerp_migrator writes the first-class contract-view restore actions.
        execAsRole("openerp_migrator",
                "INSERT INTO core_meta.plugin_db_audit"
                        + " (tenant_id, plugin_key, action, actor, trace_id, detail)"
                        + " VALUES ('" + tenantA + "', 'attendance',"
                        + " 'RESTORE_CONTRACT_VIEW_REPROVISION_SKIPPED', 'openerp_migrator',"
                        + " 's21-sec-migrator', '{\"error_code\":\"PLUGIN_DB_RESTORE_\"}'::jsonb)");

        assertTrue(queryLong("SELECT count(*) FROM core_meta.plugin_db_audit"
                + " WHERE trace_id IN ('s21-sec-app','s21-sec-migrator')") == 2L);
        assertDeniedAs("openerp_app", "UPDATE core_meta.plugin_db_audit SET actor = 'x'"
                + " WHERE trace_id = 's21-sec-app'");
        assertDeniedAs("openerp_app", "DELETE FROM core_meta.plugin_db_audit"
                + " WHERE trace_id = 's21-sec-app'");
        assertDeniedAs("openerp_migrator", "UPDATE core_meta.plugin_db_audit SET actor = 'x'"
                + " WHERE trace_id = 's21-sec-migrator'");
        assertDeniedAs("openerp_migrator", "DELETE FROM core_meta.plugin_db_audit"
                + " WHERE trace_id = 's21-sec-migrator'");
        assertSqlState("openerp_migrator", "INSERT INTO core_meta.plugin_db_audit"
                + " (tenant_id, plugin_key, action, actor)"
                + " VALUES ('" + tenantA + "', 'attendance', 'NOT_AN_ACTION', 'x')", "23514");

        assertTrue(queryLong("SELECT count(*) FROM core_meta.plugin_db_audit"
                + " WHERE tenant_id IN ('" + tenantA + "','" + tenantB + "')"
                + " AND detail::text ~* 'password|secret|token|ciphertext|private_key|"
                + "national_id|tax_code|social_insurance_no|health_insurance_no|ip_hash'")
                == 0L);
    }

    @Test
    void platformCannotReadSecretsKeysAttestationOrBecomeTenant() throws SQLException {
        assertFalse(queryBoolean("SELECT rolbypassrls FROM pg_roles"
                + " WHERE rolname = 'openerp_platform'"));
        assertFalse(queryBoolean("SELECT has_table_privilege('openerp_platform',"
                + " 'core_meta.plugin_db_secret', 'SELECT')"));
        assertFalse(queryBoolean("SELECT has_table_privilege('openerp_platform',"
                + " 'core_meta.plugin_db_backup_key', 'SELECT')"));
        assertFalse(queryBoolean("SELECT has_table_privilege('openerp_platform',"
                + " 'core_meta.plugin_db_backup_attestation', 'SELECT')"));
        assertFalse(queryBoolean("SELECT pg_has_role('openerp_platform', '"
                + readerRole(schemaA) + "', 'MEMBER')"));
        assertDeniedAs("openerp_platform", "SELECT * FROM core_meta.plugin_db_secret");
        assertDeniedAs("openerp_platform", "SELECT * FROM core_meta.plugin_db_backup_key");
        assertDeniedAs("openerp_platform",
                "SELECT * FROM core_meta.plugin_db_backup_attestation");
        assertDeniedAs("openerp_platform", "SET ROLE " + readerRole(schemaA));
    }

    @Test
    void contractAllowlistDoesNotExposeHardDeniedPiiOrSystemColumns() {
        List<String> hardDeniedEverywhere = List.of(
                "ip_hash", "scan_error", "created_by", "updated_by",
                "notes", "photo_url", "scope_sync_status", "archived_at",
                "context", "idempotency_key");
        List<String> piiColumns = List.of(
                "national_id", "tax_code", "social_insurance_no",
                "health_insurance_no", "responder_email");
        List<String> allowedSystemColumns = List.of("system_type_id", "system_item_id");

        for (PluginDbContractCatalog.ContractSpec spec : PluginDbContractCatalog.all()) {
            boolean isPii = spec.dataClassification()
                    == PluginDbContractCatalog.DataClassification.PII;
            boolean isTenantOrSystem = spec.tenantScope()
                    == PluginDbContractCatalog.TenantScope.TENANT_OR_SYSTEM;

            for (String column : spec.viewColumns()) {
                for (String denied : hardDeniedEverywhere) {
                    if (column.equalsIgnoreCase(denied)) {
                        fail("Contract " + spec.contractName()
                                + " exposes hard-denied column " + column);
                    }
                }
                // Optimistic-lock `version` is hard-denied everywhere except
                // catalog.item where `version` is the approved business item version (DES-DB 0.12 §7.4).
                if ("version".equalsIgnoreCase(column)
                        && !"catalog.item".equalsIgnoreCase(spec.contractName())) {
                    fail("Contract " + spec.contractName()
                            + " exposes hard-denied optimistic-lock column version");
                }
                if (!isPii) {
                    for (String pii : piiColumns) {
                        if (column.equalsIgnoreCase(pii)) {
                            fail("NON_PII contract " + spec.contractName()
                                    + " exposes PII column " + column);
                        }
                    }
                }
                if (column.toLowerCase(java.util.Locale.ROOT).startsWith("system_")) {
                    boolean allowed = isTenantOrSystem && allowedSystemColumns.stream()
                            .anyMatch(item -> item.equalsIgnoreCase(column));
                    if (!allowed) {
                        fail("Contract " + spec.contractName()
                                + " (" + spec.tenantScope() + ") exposes forbidden system column "
                                + column);
                    }
                }
            }
            if (!isPii) {
                for (String pii : piiColumns) {
                    assertFalse(spec.sourceColumns().contains(pii),
                            "NON_PII source grant must not include " + pii + " for "
                                    + spec.contractName());
                }
            }
        }
    }

    /**
     * SET SESSION AUTHORIZATION must be denied for a role that authenticated
     * as a plugin login. Simulating it with SET SESSION AUTHORIZATION from a
     * superuser session would be a false positive because PostgreSQL allows
     * the original superuser to switch back; this test opens a real login
     * connection.
     */
    private void assertRealLoginCannotSetSessionAuthorization() {
        String role = "pdb_login_" + tenantA8;
        String password = UUID.randomUUID().toString();
        exec("CREATE ROLE " + quote(role) + " LOGIN PASSWORD '" + password
                + "' NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE");
        loginRoles.add(role);
        exec("GRANT CONNECT ON DATABASE " + quote(currentDatabase) + " TO " + quote(role));
        try (Connection connection = DriverManager.getConnection(jdbcUrl, role, password);
             Statement statement = connection.createStatement()) {
            statement.execute("SET SESSION AUTHORIZATION openerp");
            fail("Plugin login must not be able to SET SESSION AUTHORIZATION");
        } catch (SQLException e) {
            assertEquals("42501", e.getSQLState(), "Unexpected SQLState: " + e.getMessage());
        }
    }

    private void createDirectRole(String role, UUID tenantId, String schema) {
        exec("CREATE ROLE " + quote(role)
                + " NOLOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE");
        roles.add(role);
        exec("GRANT " + quote(readerRole(schema)) + " TO " + quote(role));
        exec("GRANT " + quote(schema + "_app") + " TO " + quote(role));
        exec("INSERT INTO core_meta.plugin_db_role_binding"
                + " (role_name, tenant_id, plugin_key, schema_name, status, settings_status,"
                + " valid_until) VALUES ('" + role + "', '" + tenantId + "', 'attendance', '"
                + schema + "', 'ACTIVE', 'APPLIED', now() + interval '1 hour')"
                + " ON CONFLICT (role_name) DO UPDATE SET status = 'ACTIVE',"
                + " valid_until = EXCLUDED.valid_until");
    }

    private UUID seedScope(UUID tenantId) {
        UUID user = UUID.randomUUID();
        exec("INSERT INTO public.core_user_scope (tenant_id, user_id, version)"
                + " VALUES ('" + tenantId + "', '" + user + "', 1)");
        return user;
    }

    private String readerRole(String schema) {
        String suffix = schema.substring("tenant_".length());
        int separator = suffix.indexOf('_');
        return "tenant_" + (separator > 0 ? suffix.substring(0, separator) : suffix) + "_reader";
    }

    private void assertDenied(String role, String sql) {
        assertDeniedAs(role, sql);
    }

    private void assertDeniedAs(String role, String sql) {
        assertSqlState(role, sql, "42501");
    }

    private void assertSqlState(String role, String sql, String expectedState) {
        try (Connection connection = admin();
             Statement statement = connection.createStatement()) {
            statement.execute("SET SESSION AUTHORIZATION " + quote(role));
            statement.execute(sql);
            fail("Expected SQLState " + expectedState + " for role " + role + ": " + sql);
        } catch (SQLException e) {
            assertEquals(expectedState, e.getSQLState(),
                    "Unexpected SQLState: " + e.getMessage());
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

    private String queryStringAs(String role, String... statements) throws SQLException {
        try (Connection connection = admin();
             Statement statement = connection.createStatement()) {
            statement.execute("SET SESSION AUTHORIZATION " + quote(role));
            for (int index = 0; index < statements.length - 1; index++) {
                statement.execute(statements[index]);
            }
            try (ResultSet rows = statement.executeQuery(statements[statements.length - 1])) {
                return rows.next() ? rows.getString(1) : null;
            }
        }
    }

    private boolean queryBoolean(String sql) throws SQLException {
        try (Connection connection = admin();
             Statement statement = connection.createStatement();
             ResultSet rows = statement.executeQuery(sql)) {
            rows.next();
            return rows.getBoolean(1);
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

    private int queryInt(String sql) {
        try (Connection connection = admin();
             Statement statement = connection.createStatement();
             ResultSet rows = statement.executeQuery(sql)) {
            rows.next();
            return rows.getInt(1);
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
