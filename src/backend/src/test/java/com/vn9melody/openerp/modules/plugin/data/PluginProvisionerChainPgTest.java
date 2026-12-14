package com.vn9melody.openerp.modules.plugin.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import com.vn9melody.openerp.modules.plugin.datasource.TenantDatasourceService;
import java.lang.reflect.Field;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

/**
 * Sprint 21 / TASK-605: real-PostgreSQL proof that the dedicated
 * {@code openerp_provisioner} LOGIN (non-superuser) can run the
 * {@code SET LOCAL ROLE openerp_migrator -> <schema>_owner} chain after the
 * admin provisioning step, and that the schema/owner/backup roles are created
 * with least privilege. This is a plain JUnit test so it does not depend on
 * the Quarkus test application booting.
 *
 * <p>Run against a disposable database:
 * {@code -Ds21.jdbc.url=jdbc:postgresql://localhost:5432/openerp_test_s21e}.
 * The DBA bootstrap roles/settings (docker/postgres/init/04-...) must exist.</p>
 */
public class PluginProvisionerChainPgTest {

    private static final String URL = System.getProperty("s21.jdbc.url",
            "jdbc:postgresql://localhost:5432/openerp_test");
    private static final String ADMIN_USER = System.getProperty("s21.db.user", "openerp");
    private static final String ADMIN_PASSWORD = System.getProperty("s21.db.password",
            "openerp_dev_password");

    @Test
    void nonSuperuserProvisionerSetsMigratorThenOwner() throws Exception {
        Assumptions.assumeTrue(databaseAvailable(), "PostgreSQL test database is not available");
        Assumptions.assumeTrue(roleExists("openerp_provisioner"),
                "DBA bootstrap role openerp_provisioner is not present");
        Assumptions.assumeTrue(provisionerHasNoPassword(),
                "openerp_provisioner already has an ops-managed password; refusing to overwrite it");
        TenantDatasourceService service = new TenantDatasourceService();
        configure(service);
        UUID tenantId = UUID.randomUUID();
        String pluginKey = "chain-" + Long.toHexString(System.nanoTime());
        TenantDatasourceService.TenantDatasource datasource =
                service.ensureDatasource(tenantId, pluginKey);
        String schema = datasource.schema();
        String password = "s21-chain-" + Long.toHexString(System.nanoTime());
        try {
            executeAdmin("GRANT CONNECT ON DATABASE " + quoteIdent(currentDatabase())
                    + " TO openerp_provisioner");
            executeAdmin("ALTER ROLE openerp_provisioner PASSWORD " + quoteLiteral(password));
            try (Connection connection = DriverManager.getConnection(
                    URL, "openerp_provisioner", password)) {
                connection.setAutoCommit(false);
                service.assertProvisionerReady(connection);
                try (Statement statement = connection.createStatement()) {
                    statement.execute("SET LOCAL ROLE openerp_migrator");
                    statement.execute("SET LOCAL ROLE " + schema + "_owner");
                    // S-15: the provisioner role default is pg_catalog; the
                    // migration transaction sets the plugin schema explicitly.
                    statement.execute("SET LOCAL search_path = " + schema + ", pg_catalog");
                    statement.execute("CREATE TABLE provisioner_chain_probe (id integer)");
                    try (ResultSet rows = statement.executeQuery("SELECT current_user")) {
                        rows.next();
                        assertEquals(schema + "_owner", rows.getString(1));
                    }
                }
                connection.rollback();
            } finally {
                executeAdmin("ALTER ROLE openerp_provisioner PASSWORD NULL");
            }

            assertRoleAttribute(schema + "_owner", false);
            assertRoleAttribute(schema + "_backup", false);
            String schemaOwner = queryString(
                    "SELECT nspowner::regrole::text FROM pg_namespace WHERE nspname = "
                            + quoteLiteral(schema));
            assertEquals(schema + "_owner", schemaOwner);
            String appCreate = queryString(
                    "SELECT has_schema_privilege(" + quoteLiteral(schema + "_app") + ", "
                            + quoteLiteral(schema) + ", 'CREATE')::text");
            assertEquals("false", appCreate, "runtime app role must not have CREATE");
            String migratorLogin = queryString(
                    "SELECT rolcanlogin::text FROM pg_roles WHERE rolname = 'openerp_migrator'");
            assertEquals("false", migratorLogin, "openerp_migrator must stay NOLOGIN");
            String backupSelect = queryString(
                    "SELECT has_schema_privilege(" + quoteLiteral(schema + "_backup") + ", "
                            + quoteLiteral(schema) + ", 'USAGE')::text");
            assertEquals("true", backupSelect, "backup role needs schema USAGE for pg_dump");
            assertNotEquals("public", schema);
        } finally {
            cleanup(schema);
        }
    }

    private void configure(TenantDatasourceService service) throws Exception {
        set(service, "jdbcUrl", URL);
        set(service, "provisioningUsername", Optional.of(ADMIN_USER));
        set(service, "provisioningPassword", Optional.of(ADMIN_PASSWORD));
        set(service, "datasourceUsername", Optional.of(ADMIN_USER));
        set(service, "datasourcePassword", Optional.of(ADMIN_PASSWORD));
        set(service, "schemaPrefix", "tenant_");
        set(service, "runtimeMode", "container");
        set(service, "provisionerRole", "openerp_provisioner");
        set(service, "migratorRole", "openerp_migrator");
    }

    private static void set(Object target, String field, Object value) throws Exception {
        Field declared = target.getClass().getDeclaredField(field);
        declared.setAccessible(true);
        declared.set(target, value);
    }

    private void cleanup(String schema) throws Exception {
        executeAdmin("DROP SCHEMA IF EXISTS " + quoteIdent(schema) + " CASCADE");
        executeAdmin("REVOKE " + quoteIdent(schema + "_owner") + " FROM openerp_migrator");
        dropRole(schema + "_owner");
        dropRole(schema + "_backup");
        dropRole(schema + "_app");
        String rest = schema.substring("tenant_".length());
        int separator = rest.indexOf('_');
        dropRole("tenant_" + (separator > 0 ? rest.substring(0, separator) : rest) + "_reader");
    }

    private void dropRole(String role) throws Exception {
        String exists = queryString(
                "SELECT count(*)::text FROM pg_roles WHERE rolname = " + quoteLiteral(role));
        if ("0".equals(exists)) {
            return;
        }
        executeAdmin("DROP OWNED BY " + quoteIdent(role) + " CASCADE");
        executeAdmin("DROP ROLE " + quoteIdent(role));
    }

    private void assertRoleAttribute(String role, boolean expectedLogin) throws Exception {
        String login = queryString(
                "SELECT rolcanlogin::text FROM pg_roles WHERE rolname = " + quoteLiteral(role));
        assertEquals(Boolean.toString(expectedLogin), login);
    }

    private String currentDatabase() throws Exception {
        return queryString("SELECT current_database()");
    }

    private boolean databaseAvailable() {
        try (Connection connection = DriverManager.getConnection(URL, ADMIN_USER, ADMIN_PASSWORD)) {
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private boolean roleExists(String role) {
        try {
            return !"0".equals(queryString(
                    "SELECT count(*)::text FROM pg_roles WHERE rolname = " + quoteLiteral(role)));
        } catch (Exception e) {
            return false;
        }
    }

    private boolean provisionerHasNoPassword() {
        try {
            return "true".equals(queryString(
                    "SELECT (rolpassword IS NULL)::text FROM pg_authid"
                            + " WHERE rolname = 'openerp_provisioner'"));
        } catch (Exception e) {
            return false;
        }
    }

    private String queryString(String sql) throws Exception {
        try (Connection connection = DriverManager.getConnection(URL, ADMIN_USER, ADMIN_PASSWORD);
             Statement statement = connection.createStatement();
             ResultSet rows = statement.executeQuery(sql)) {
            rows.next();
            return rows.getString(1);
        }
    }

    private void executeAdmin(String sql) throws Exception {
        try (Connection connection = DriverManager.getConnection(URL, ADMIN_USER, ADMIN_PASSWORD);
             Statement statement = connection.createStatement()) {
            statement.execute(sql);
        }
    }

    private static String quoteIdent(String identifier) {
        return "\"" + identifier.replace("\"", "\"\"") + "\"";
    }

    private static String quoteLiteral(String value) {
        return "'" + value.replace("'", "''") + "'";
    }
}
