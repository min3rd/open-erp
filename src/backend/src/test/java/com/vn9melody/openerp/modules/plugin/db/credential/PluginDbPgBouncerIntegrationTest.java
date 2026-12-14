package com.vn9melody.openerp.modules.plugin.db.credential;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vn9melody.openerp.core.api.ApiException;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbConnectionPurpose;
import com.vn9melody.openerp.modules.plugin.db.dto.PluginDbConnectionDescriptor;
import com.vn9melody.openerp.modules.plugin.db.settings.PluginDbSettingsGate;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.transaction.Transactional;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Properties;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * TASK-628 / AC-S21-02 / S-11 / S-39 integration evidence on real
 * {@code openerp-pgbouncer} (port 6432, {@code pool_mode=session},
 * {@code auth_query=SELECT usename, passwd FROM pg_catalog.op_pgbouncer_lookup($1)})
 * in front of real PostgreSQL 16 ({@code openerp-postgres-primary}).
 *
 * <p>Proves dynamic {@code pdb_*} login without static {@code userlist.txt}
 * entries, tenant A/B isolation via {@code public.op_plugin_tenant()}, GUC
 * spoof immunity, {@code CONNECTION LIMIT} enforcement, {@code op_pgbouncer_lookup}
 * least privilege, and fail-closed rejection after revoke/expire.</p>
 */
@QuarkusTest
class PluginDbPgBouncerIntegrationTest {

    private static final String PGBOUNCER_HOST =
            System.getProperty("s21.pgbouncer.host", "localhost");
    private static final int PGBOUNCER_PORT =
            Integer.getInteger("s21.pgbouncer.port", 6432);
    private static final String PGBOUNCER_URL =
            "jdbc:postgresql://" + PGBOUNCER_HOST + ":" + PGBOUNCER_PORT + "/openerp_test";

    @Inject
    PluginDbCredentialService credentialService;

    @Inject
    PluginDbSettingsGate settingsGate;

    @Inject
    PluginDbTestFixture fixture;

    @Inject
    EntityManager em;

    private PluginDbTestFixture.Fixture scopeA;
    private PluginDbTestFixture.Fixture scopeB;

    @BeforeAll
    static void assumePgBouncerAvailable() {
        try (java.net.Socket socket = new java.net.Socket()) {
            socket.connect(new java.net.InetSocketAddress(PGBOUNCER_HOST, PGBOUNCER_PORT), 2000);
        } catch (Exception e) {
            Assumptions.assumeTrue(false,
                    "PgBouncer container is not listening on " + PGBOUNCER_HOST + ":" + PGBOUNCER_PORT);
        }
    }

    @AfterEach
    void tearDown() {
        deletePolicy(scopeA);
        deletePolicy(scopeB);
        fixture.cleanup(scopeA);
        fixture.cleanup(scopeB);
        scopeA = null;
        scopeB = null;
    }

    @Test
    @DisplayName("Dynamic pdb_* roles authenticate via auth_query on 6432, isolate tenant A/B and resist GUC spoof")
    void dynamicPdbRolesAuthenticateViaAuthQueryAndIsolateTenantsAAndB() throws Exception {
        scopeA = fixture.create();
        scopeB = fixture.create();
        PluginDbConnectionDescriptor descA = activate(scopeA);
        PluginDbConnectionDescriptor descB = activate(scopeB);

        // Verify neither dynamic pdb_* role is listed in docker/pgbouncer/userlist.txt.
        Path userlist = repoRoot().resolve("docker/pgbouncer/userlist.txt");
        String userlistContent = Files.readString(userlist, StandardCharsets.UTF_8);
        assertFalse(userlistContent.contains(descA.role()),
                "dynamic pdb_* role A must not be statically present in userlist.txt");
        assertFalse(userlistContent.contains(descB.role()),
                "dynamic pdb_* role B must not be statically present in userlist.txt");

        // Alternating connections A -> B -> A through PgBouncer 6432 prove session_user,
        // op_plugin_tenant(), role GUCs, application_name preservation and GUC spoof immunity.
        try (Connection connA = connectViaPgBouncer(descA)) {
            assertSessionIdentity(connA, descA, scopeA);

            // GUC spoof attempt must have zero effect on op_plugin_tenant().
            connA.setAutoCommit(false);
            try (PreparedStatement spoof = connA.prepareStatement(
                    "SELECT set_config('app.current_tenant_id', ?, true)")) {
                spoof.setString(1, scopeB.tenantId().toString());
                spoof.execute();
            }
            try (Statement stmt = connA.createStatement();
                 ResultSet rs = stmt.executeQuery("SELECT public.op_plugin_tenant()")) {
                assertTrue(rs.next());
                assertEquals(scopeA.tenantId(), rs.getObject(1),
                        "GUC spoof must not alter op_plugin_tenant() through PgBouncer");
            }
            connA.rollback();
            connA.setAutoCommit(true);

            // Dynamic plugin role must NOT have EXECUTE on pg_catalog.op_pgbouncer_lookup.
            SQLException lookupDenied = assertThrows(SQLException.class, () -> {
                try (Statement stmt = connA.createStatement()) {
                    stmt.executeQuery("SELECT * FROM pg_catalog.op_pgbouncer_lookup('openerp')");
                }
            });
            assertEquals("42501", lookupDenied.getSQLState(),
                    "pdb_* must be denied EXECUTE on op_pgbouncer_lookup");
        }

        try (Connection connB = connectViaPgBouncer(descB)) {
            assertSessionIdentity(connB, descB, scopeB);
            assertNotEquals(scopeA.tenantId(), scopeB.tenantId());
        }

        try (Connection connA2 = connectViaPgBouncer(descA)) {
            assertSessionIdentity(connA2, descA, scopeA);
        }
    }

    @Test
    @DisplayName("CONNECTION LIMIT is enforced through PgBouncer session pooling and released on close")
    void connectionLimitIsEnforcedThroughPgBouncerSessionPooling() throws Exception {
        scopeA = fixture.create();
        insertPolicyMaxConnections(scopeA.tenantId(), scopeA.pluginKey(), 2);
        PluginDbConnectionDescriptor desc = activate(scopeA);

        try (Connection c1 = connectViaPgBouncer(desc);
             Connection c2 = connectViaPgBouncer(desc)) {
            try (Statement s1 = c1.createStatement(); ResultSet r1 = s1.executeQuery("SELECT 1");
                 Statement s2 = c2.createStatement(); ResultSet r2 = s2.executeQuery("SELECT 1")) {
                assertTrue(r1.next());
                assertTrue(r2.next());
            }
            // 3rd concurrent connection exceeds role CONNECTION LIMIT 2.
            assertThrows(SQLException.class, () -> {
                try (Connection c3 = connectViaPgBouncer(desc);
                     Statement s3 = c3.createStatement()) {
                    s3.executeQuery("SELECT 1");
                }
            });
        }

        // After closing the 2 sessions, session pool releases server connections cleanly.
        SQLException lastError = null;
        boolean reconnected = false;
        for (int attempt = 0; attempt < 5; attempt++) {
            try (Connection cAfter = connectViaPgBouncer(desc);
                 Statement stmt = cAfter.createStatement();
                 ResultSet rs = stmt.executeQuery("SELECT current_user")) {
                assertTrue(rs.next());
                assertEquals(desc.role(), rs.getString(1));
                reconnected = true;
                break;
            } catch (SQLException e) {
                lastError = e;
                Thread.sleep(300L);
            }
        }
        assertTrue(reconnected, "Expected reconnect after closing active sessions: "
                + (lastError != null ? lastError.getMessage() : ""));
    }

    @Test
    @DisplayName("Revoked and expired pdb_* roles fail closed on new PgBouncer connections")
    void revokedAndExpiredRolesFailClosedThroughPgBouncer() throws Exception {
        scopeA = fixture.create();
        PluginDbConnectionDescriptor descA = activate(scopeA);
        try (Connection conn = connectViaPgBouncer(descA)) {
            assertSessionIdentity(conn, descA, scopeA);
        }

        credentialService.revoke(scopeA.tenantId(), scopeA.pluginKey(), descA.credentialId(),
                "PGBOUNCER_REVOKE_TEST", "tester");
        assertThrows(SQLException.class, () -> {
            try (Connection rejected = connectViaPgBouncer(descA)) {
                rejected.createStatement().executeQuery("SELECT 1");
            }
        });
        assertEquals(0L, lookupCount(descA.role()),
                "op_pgbouncer_lookup must return 0 rows for revoked role");

        scopeB = fixture.create();
        PluginDbConnectionDescriptor descB = activate(scopeB);
        try (Connection conn = connectViaPgBouncer(descB)) {
            assertSessionIdentity(conn, descB, scopeB);
        }
        fixture.setCredentialExpired(descB.credentialId());
        assertEquals(1, credentialService.expireDue(scopeB.tenantId(), scopeB.pluginKey()));
        assertThrows(SQLException.class, () -> {
            try (Connection rejected = connectViaPgBouncer(descB)) {
                rejected.createStatement().executeQuery("SELECT 1");
            }
        });
        assertEquals(0L, lookupCount(descB.role()),
                "op_pgbouncer_lookup must return 0 rows for expired role");
    }

    @Test
    @DisplayName("Credential descriptor routes primary port to 6432 when pgbouncer.enabled=true")
    void descriptorRoutesToPgBouncerPortWhenEnabled() throws Exception {
        scopeA = fixture.create();
        boolean originalEnabled = (boolean) getField(credentialService, "pgbouncerEnabled");
        String originalHost = (String) getField(credentialService, "pgbouncerHost");
        int originalPort = (int) getField(credentialService, "pgbouncerPort");
        try {
            setField(credentialService, "pgbouncerEnabled", true);
            setField(credentialService, "pgbouncerHost", PGBOUNCER_HOST);
            setField(credentialService, "pgbouncerPort", PGBOUNCER_PORT);
            PluginDbConnectionDescriptor desc = activate(scopeA);
            assertEquals(PGBOUNCER_HOST, desc.primary().host());
            assertEquals(PGBOUNCER_PORT, desc.primary().port());
            try (Connection conn = connectViaPgBouncer(desc)) {
                assertSessionIdentity(conn, desc, scopeA);
            }
        } finally {
            setField(credentialService, "pgbouncerEnabled", originalEnabled);
            setField(credentialService, "pgbouncerHost", originalHost);
            setField(credentialService, "pgbouncerPort", originalPort);
        }
    }

    private void assertSessionIdentity(Connection connection, PluginDbConnectionDescriptor desc,
                                       PluginDbTestFixture.Fixture target) throws SQLException {
        try (Statement stmt = connection.createStatement();
             ResultSet rs = stmt.executeQuery("""
                     SELECT current_user,
                            session_user,
                            public.op_plugin_tenant(),
                            current_setting('search_path'),
                            current_setting('log_statement'),
                            current_setting('log_parameter_max_length'),
                            current_setting('application_name')
                     """)) {
            assertTrue(rs.next());
            assertEquals(desc.role(), rs.getString(1));
            assertEquals(desc.role(), rs.getString(2));
            assertEquals(target.tenantId(), rs.getObject(3));
            assertTrue(rs.getString(4).startsWith(target.schema()),
                    "search_path must start with tenant schema, was: " + rs.getString(4));
            assertFalse(rs.getString(4).contains("public"),
                    "search_path must not contain public");
            assertEquals("all", rs.getString(5));
            assertEquals("0", rs.getString(6));
            assertTrue(rs.getString(7).contains(target.pluginKey()),
                    "application_name must not be swallowed by PgBouncer, was: " + rs.getString(7));
        }
    }

    private Connection connectViaPgBouncer(PluginDbConnectionDescriptor desc) throws SQLException {
        Properties props = new Properties();
        props.setProperty("user", desc.role());
        props.setProperty("password", desc.primary().password().value());
        props.setProperty("sslmode", "disable");
        props.setProperty("connectTimeout", "3");
        props.setProperty("socketTimeout", "5");
        props.setProperty("ApplicationName", desc.session().applicationName());
        return DriverManager.getConnection(PGBOUNCER_URL, props);
    }

    private PluginDbConnectionDescriptor activate(PluginDbTestFixture.Fixture target) {
        assertThrows(ApiException.class, () -> credentialService.issue(target.tenantId(),
                target.pluginKey(), "tester", "1.0", PluginDbConnectionPurpose.READ_WRITE));
        PluginDbTestFixture.BindingInfo binding = fixture.binding(target.tenantId(),
                target.pluginKey());
        fixture.grantConnect(target, binding.roleName());
        settingsGate.applyPendingSettings(binding.roleName());
        return credentialService.issue(target.tenantId(), target.pluginKey(), "tester",
                "1.0", PluginDbConnectionPurpose.READ_WRITE);
    }

    @Transactional
    void insertPolicyMaxConnections(UUID tenantId, String pluginKey, int maxConnections) {
        em.createNativeQuery("""
                        INSERT INTO core_meta.plugin_db_policy
                            (tenant_id, plugin_key, max_connections, max_pool_size)
                        VALUES (?1, ?2, ?3, ?3)
                        """)
                .setParameter(1, tenantId)
                .setParameter(2, pluginKey)
                .setParameter(3, maxConnections)
                .executeUpdate();
    }

    @Transactional
    void deletePolicy(PluginDbTestFixture.Fixture target) {
        if (target == null) {
            return;
        }
        em.createNativeQuery("DELETE FROM core_meta.plugin_db_policy WHERE tenant_id = ?1")
                .setParameter(1, target.tenantId())
                .executeUpdate();
    }

    @Transactional
    long lookupCount(String roleName) {
        Number count = (Number) em.createNativeQuery(
                        "SELECT count(*) FROM pg_catalog.op_pgbouncer_lookup(?1)")
                .setParameter(1, roleName)
                .getSingleResult();
        return count.longValue();
    }

    private static Path repoRoot() {
        Path current = Paths.get(System.getProperty("user.dir")).toAbsolutePath();
        while (current != null) {
            if (Files.exists(current.resolve("docker/pgbouncer/userlist.txt"))) {
                return current;
            }
            current = current.getParent();
        }
        throw new IllegalStateException("Cannot locate repository root");
    }

    private static Object getField(Object target, String name) throws Exception {
        Object unwrapped = unwrapProxy(target);
        Field field = unwrapped.getClass().getDeclaredField(name);
        field.setAccessible(true);
        return field.get(unwrapped);
    }

    private static void setField(Object target, String name, Object value) throws Exception {
        Object unwrapped = unwrapProxy(target);
        Field field = unwrapped.getClass().getDeclaredField(name);
        field.setAccessible(true);
        field.set(unwrapped, value);
    }

    private static Object unwrapProxy(Object bean) {
        if (bean instanceof io.quarkus.arc.ClientProxy proxy) {
            return proxy.arc_contextualInstance();
        }
        return bean;
    }
}
