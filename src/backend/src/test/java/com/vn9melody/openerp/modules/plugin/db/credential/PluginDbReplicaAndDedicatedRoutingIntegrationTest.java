package com.vn9melody.openerp.modules.plugin.db.credential;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vn9melody.openerp.core.api.ApiException;
import com.vn9melody.openerp.modules.plugin.api.PluginErrorCode;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbConnectionPurpose;
import com.vn9melody.openerp.modules.plugin.db.dto.PluginDbConnectionDescriptor;
import com.vn9melody.openerp.modules.plugin.db.dto.PluginDbEndpoint;
import com.vn9melody.openerp.modules.plugin.db.settings.PluginDbSettingsGate;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.transaction.Transactional;
import java.lang.reflect.Field;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Optional;
import java.util.Properties;
import java.util.UUID;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * TASK-628 / AC-S21-10 integration evidence on real
 * {@code openerp-postgres-primary} (5432) and real streaming
 * {@code openerp-postgres-replica} (5433):
 *
 * <ul>
 *   <li>Streaming replication confirmed ({@code pg_is_in_recovery()} false on
 *       5432, true on 5433).</li>
 *   <li>Primary write → immediate read inside read-after-write window goes to
 *       primary ({@code pg_is_in_recovery()=false}) → read after window goes to
 *       replica ({@code pg_is_in_recovery()=true}) and sees replicated row.</li>
 *   <li>{@code strict_replica=true} when replica is unavailable fails closed
 *       with {@code 503 PLUGIN_DB_REPLICA_UNAVAILABLE};
 *       {@code strict_replica=false} falls back to primary.</li>
 *   <li>{@code DEDICATED} DB routing: descriptor points to disposable dedicated
 *       DB (with {@code replica=null}), role connects ONLY to its dedicated DB
 *       and is rejected on shared/other-tenant DBs; {@code PROVISIONING}/
 *       {@code DISABLED} dedicated status fails closed with 503 (never falls
 *       back to shared DB).</li>
 * </ul>
 */
@QuarkusTest
class PluginDbReplicaAndDedicatedRoutingIntegrationTest {

    private static final String REPLICA_HOST =
            System.getProperty("s21.replica.host", "localhost");
    private static final int REPLICA_PORT =
            Integer.getInteger("s21.replica.port", 5433);
    private static final String PRIMARY_ADMIN_URL =
            "jdbc:postgresql://localhost:5432/postgres";

    @Inject
    PluginDbCredentialService credentialService;

    @Inject
    PluginDbSettingsGate settingsGate;

    @Inject
    PluginDbTestFixture fixture;

    @Inject
    EntityManager em;

    @ConfigProperty(name = "quarkus.datasource.username")
    String adminUser;

    @ConfigProperty(name = "quarkus.datasource.password")
    String adminPassword;

    private PluginDbTestFixture.Fixture scope;

    @BeforeAll
    static void assumeReplicaAvailable() {
        try (Connection conn = DriverManager.getConnection(
                "jdbc:postgresql://" + REPLICA_HOST + ":" + REPLICA_PORT + "/openerp_test",
                "openerp", "openerp_dev_password");
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT pg_is_in_recovery()")) {
            Assumptions.assumeTrue(rs.next() && rs.getBoolean(1),
                    "PostgreSQL on port " + REPLICA_PORT + " is not in streaming recovery");
        } catch (Exception e) {
            Assumptions.assumeTrue(false,
                    "PostgreSQL replica is not reachable on " + REPLICA_HOST + ":" + REPLICA_PORT
                            + " (" + e.getMessage() + ")");
        }
    }

    @AfterEach
    void tearDown() {
        cleanupPolicyAndRegistry(scope);
        fixture.cleanup(scope);
        scope = null;
    }

    @Test
    @DisplayName("Primary write -> read-after-write primary -> replica read on 5433 (pg_is_in_recovery=true)")
    void primaryWriteReplicatesToReplicaAndReadAfterWriteWindowRoutesToPrimary() throws Exception {
        // Confirm real primary (5432) vs streaming replica (5433).
        assertFalse(isInRecovery("jdbc:postgresql://localhost:5432/openerp_test",
                adminUser, adminPassword));
        assertTrue(isInRecovery("jdbc:postgresql://" + REPLICA_HOST + ":" + REPLICA_PORT
                + "/openerp_test", adminUser, adminPassword));

        scope = fixture.create();
        insertPolicy(scope.tenantId(), scope.pluginKey(), true, false, 5000);
        createProbeTable(scope.schema());

        Object origReplicaHost = getField(credentialService, "replicaHost");
        int origReplicaPort = (int) getField(credentialService, "replicaPort");
        String origSsl = (String) getField(credentialService, "sslMode");
        String origReplicaSsl = (String) getField(credentialService, "replicaSslMode");
        try {
            setField(credentialService, "replicaHost", Optional.of(REPLICA_HOST));
            setField(credentialService, "replicaPort", REPLICA_PORT);
            setField(credentialService, "sslMode", "disable");
            setField(credentialService, "replicaSslMode", "disable");

            PluginDbConnectionDescriptor desc = activate(scope);
            assertEquals(5432, desc.primary().port());
            assertNotNull(desc.replica(), "descriptor must expose replica when policy enabled");
            assertEquals(REPLICA_HOST, desc.replica().host());
            assertEquals(REPLICA_PORT, desc.replica().port());

            PluginDbReadWriteRouter router = new PluginDbReadWriteRouter(desc, false);
            UUID rowId = UUID.randomUUID();
            String marker = "replicated-" + rowId;

            // 1. Write to primary (pg_is_in_recovery = false) and open read-after-write window.
            try (Connection writeConn = router.openWriteConnection()) {
                assertFalse(isInRecovery(writeConn));
                try (PreparedStatement insert = writeConn.prepareStatement(
                        "INSERT INTO " + quote(scope.schema())
                                + ".plg_repl_probe (id, label) VALUES (?, ?)")) {
                    insert.setObject(1, rowId);
                    insert.setString(2, marker);
                    assertEquals(1, insert.executeUpdate());
                }
            }
            router.markWrite();
            assertTrue(router.isInReadAfterWriteWindow());

            // 2. Immediate read inside read-after-write window routes to PRIMARY (5432).
            try (Connection rywConn = router.openReadConnection()) {
                assertFalse(isInRecovery(rywConn),
                        "Read inside read-after-write window must hit primary");
                assertEquals(marker, readProbeLabel(rywConn, scope.schema(), rowId));
            }

            // 3. Outside read-after-write window, read routes to REPLICA (5433) and sees WAL-replicated row.
            router.clearReadAfterWriteWindow();
            assertFalse(router.isInReadAfterWriteWindow());

            String replicatedLabel = null;
            boolean readHitReplica = false;
            for (int attempt = 0; attempt < 30; attempt++) {
                try (Connection readConn = router.openReadConnection()) {
                    readHitReplica = isInRecovery(readConn);
                    replicatedLabel = readProbeLabel(readConn, scope.schema(), rowId);
                    if (readHitReplica && marker.equals(replicatedLabel)) {
                        break;
                    }
                }
                Thread.sleep(150L);
            }
            assertTrue(readHitReplica, "Read outside window must route to streaming replica (5433)");
            assertEquals(marker, replicatedLabel,
                    "Row written on primary must replicate to standby 5433");
        } finally {
            setField(credentialService, "replicaHost", origReplicaHost);
            setField(credentialService, "replicaPort", origReplicaPort);
            setField(credentialService, "sslMode", origSsl);
            setField(credentialService, "replicaSslMode", origReplicaSsl);
        }
    }

    @Test
    @DisplayName("strict_replica=true returns 503 PLUGIN_DB_REPLICA_UNAVAILABLE; strict_replica=false falls back to primary")
    void strictReplicaTrueFailsClosedAndStrictReplicaFalseFallsBackToPrimary() throws Exception {
        scope = fixture.create();
        Object origReplicaHost = getField(credentialService, "replicaHost");
        int origReplicaPort = (int) getField(credentialService, "replicaPort");
        String origSsl = (String) getField(credentialService, "sslMode");
        String origReplicaSsl = (String) getField(credentialService, "replicaSslMode");
        int origTimeout = (int) getField(credentialService, "replicaConnectTimeoutMs");
        try {
            // Activate once with healthy primary first so the role exists and is ACTIVE.
            setField(credentialService, "sslMode", "disable");
            setField(credentialService, "replicaSslMode", "disable");
            setField(credentialService, "replicaConnectTimeoutMs", 500);
            setField(credentialService, "replicaHost", Optional.of(REPLICA_HOST));
            setField(credentialService, "replicaPort", REPLICA_PORT);
            insertPolicy(scope.tenantId(), scope.pluginKey(), true, false, 2000);
            PluginDbConnectionDescriptor healthy = activate(scope);
            assertNotNull(healthy.replica());

            // Now point replica to an unreachable port (15433).
            setField(credentialService, "replicaHost", Optional.of("127.0.0.1"));
            setField(credentialService, "replicaPort", 15433);

            // Case A: strict_replica=true -> control plane fails closed 503 PLUGIN_DB_REPLICA_UNAVAILABLE.
            updatePolicyStrictReplica(scope.tenantId(), scope.pluginKey(), true);
            ApiException strictIssueError = assertThrows(ApiException.class,
                    () -> credentialService.issue(scope.tenantId(), scope.pluginKey(),
                            "tester", "1.0", PluginDbConnectionPurpose.READ_ONLY));
            assertEquals(503, strictIssueError.getStatusCode());
            assertEquals(PluginErrorCode.PLUGIN_DB_REPLICA_UNAVAILABLE, strictIssueError.getCode());

            // Case A2: router with unreachable replica + strictReplica=true -> 503 PLUGIN_DB_REPLICA_UNAVAILABLE.
            PluginDbEndpoint deadReplica = new PluginDbEndpoint("127.0.0.1", 15433, "openerp_test",
                    "disable", healthy.role(), healthy.primary().password(),
                    healthy.primary().options());
            PluginDbConnectionDescriptor withDeadReplica = new PluginDbConnectionDescriptor(
                    healthy.contractVersion(), healthy.credentialId(), healthy.tenantId(),
                    healthy.pluginKey(), healthy.schema(), healthy.role(), healthy.generation(),
                    healthy.settingsStatus(), healthy.expiresAt(), healthy.primary(), deadReplica,
                    healthy.session(), healthy.limits());
            PluginDbReadWriteRouter strictRouter = new PluginDbReadWriteRouter(withDeadReplica, true);
            ApiException strictReadError = assertThrows(ApiException.class,
                    strictRouter::openReadConnection);
            assertEquals(503, strictReadError.getStatusCode());
            assertEquals(PluginErrorCode.PLUGIN_DB_REPLICA_UNAVAILABLE, strictReadError.getCode());

            // Case B: strict_replica=false -> control plane falls back cleanly (replica=null) and router falls back to primary.
            updatePolicyStrictReplica(scope.tenantId(), scope.pluginKey(), false);
            PluginDbConnectionDescriptor fallbackDesc = credentialService.issue(
                    scope.tenantId(), scope.pluginKey(), "tester", "1.0",
                    PluginDbConnectionPurpose.READ_ONLY);
            assertNull(fallbackDesc.replica(),
                    "strict_replica=false must degrade gracefully to primary when replica is down");

            PluginDbReadWriteRouter fallbackRouter =
                    new PluginDbReadWriteRouter(withDeadReplica, false);
            try (Connection fallbackConn = fallbackRouter.openReadConnection()) {
                assertFalse(isInRecovery(fallbackConn),
                        "strict_replica=false must fall back to primary when replica fails");
            }
            assertEquals(1L, fallbackRouter.replicaFallbackCount());
        } finally {
            setField(credentialService, "replicaHost", origReplicaHost);
            setField(credentialService, "replicaPort", origReplicaPort);
            setField(credentialService, "sslMode", origSsl);
            setField(credentialService, "replicaSslMode", origReplicaSsl);
            setField(credentialService, "replicaConnectTimeoutMs", origTimeout);
        }
    }

    @Test
    @DisplayName("DEDICATED tenant routes only to its dedicated DB, blocks cross-DB access and fails closed when unavailable")
    void dedicatedTenantDbRoutingAndCrossDatabaseIsolation() throws Exception {
        scope = fixture.create();
        String suffix = Long.toHexString(System.nanoTime());
        String dedicatedDbA = "s21_ded_a_" + suffix;
        String dedicatedDbB = "s21_ded_b_" + suffix;
        String dedicatedUrlA = "jdbc:postgresql://localhost:5432/" + dedicatedDbA;
        String dedicatedUrlB = "jdbc:postgresql://localhost:5432/" + dedicatedDbB;

        Object origSsl = getField(credentialService, "sslMode");
        Object origReplicaHost = getField(credentialService, "replicaHost");
        try {
            setField(credentialService, "sslMode", "disable");
            setField(credentialService, "replicaHost", Optional.of(REPLICA_HOST));

            // Create two isolated disposable dedicated databases on real PG16.
            createDisposableDatabase(dedicatedDbA);
            createDisposableDatabase(dedicatedDbB);
            provisionDedicatedSchema(dedicatedUrlA, scope.schema(), scope.tenantId());

            // Register tenant as DEDICATED / ACTIVE pointing to dedicatedDbA.
            insertDedicatedRegistry(scope.tenantId(), dedicatedUrlA, "ACTIVE");
            insertPolicy(scope.tenantId(), scope.pluginKey(), true, false, 2000);

            // Issue & activate credential (grant CONNECT ONLY on dedicatedDbA, NOT on openerp_test or dedicatedDbB).
            assertThrows(ApiException.class, () -> credentialService.issue(scope.tenantId(),
                    scope.pluginKey(), "tester", "1.0", PluginDbConnectionPurpose.READ_WRITE));
            PluginDbTestFixture.BindingInfo binding = fixture.binding(scope.tenantId(),
                    scope.pluginKey());
            grantConnectOnDatabase(dedicatedDbA, binding.roleName());
            settingsGate.applyPendingSettings(binding.roleName());

            PluginDbConnectionDescriptor desc = credentialService.issue(scope.tenantId(),
                    scope.pluginKey(), "tester", "1.0", PluginDbConnectionPurpose.READ_WRITE);
            assertEquals("localhost", desc.primary().host());
            assertEquals(5432, desc.primary().port());
            assertEquals(dedicatedDbA, desc.primary().database());
            assertNull(desc.replica(),
                    "DEDICATED tenant must not receive the shared-tier replica endpoint");

            // Role connects cleanly to its own dedicated DB and reads its schema.
            Properties props = new Properties();
            props.setProperty("user", desc.role());
            props.setProperty("password", desc.primary().password().value());
            props.setProperty("sslmode", "disable");
            try (Connection dedConn = DriverManager.getConnection(dedicatedUrlA, props);
                 Statement stmt = dedConn.createStatement();
                 ResultSet rs = stmt.executeQuery(
                         "SELECT current_database(), count(*) FROM plg_dedicated_probe")) {
                assertTrue(rs.next());
                assertEquals(dedicatedDbA, rs.getString(1));
                assertEquals(1L, rs.getLong(2));
            }

            // Cross-DB isolation (S-09): role CANNOT connect to tenant B's DB or shared openerp_test.
            assertThrows(SQLException.class,
                    () -> DriverManager.getConnection(dedicatedUrlB, props),
                    "DEDICATED role must be denied CONNECT on another tenant's dedicated database");
            assertThrows(SQLException.class,
                    () -> DriverManager.getConnection("jdbc:postgresql://localhost:5432/openerp_test", props),
                    "DEDICATED role must be denied CONNECT on shared database");

            // Registry PROVISIONING / DISABLED -> fail-closed 503, NEVER fall back to shared DB.
            updateDedicatedStatus(scope.tenantId(), "PROVISIONING");
            ApiException provErr = assertThrows(ApiException.class, () -> credentialService.issue(
                    scope.tenantId(), scope.pluginKey(), "tester", "1.0",
                    PluginDbConnectionPurpose.READ_WRITE));
            assertEquals(503, provErr.getStatusCode());
            assertEquals(PluginErrorCode.PLUGIN_DB_CONNECTION_UNAVAILABLE, provErr.getCode());
            assertEquals("PLUGIN_DB_DEDICATED_UNAVAILABLE", provErr.getParams().get("reason"));

            updateDedicatedStatus(scope.tenantId(), "DISABLED");
            ApiException disabledErr = assertThrows(ApiException.class, () -> credentialService.issue(
                    scope.tenantId(), scope.pluginKey(), "tester", "1.0",
                    PluginDbConnectionPurpose.READ_WRITE));
            assertEquals(503, disabledErr.getStatusCode());
            assertEquals("PLUGIN_DB_DEDICATED_UNAVAILABLE", disabledErr.getParams().get("reason"));
        } finally {
            setField(credentialService, "sslMode", origSsl);
            setField(credentialService, "replicaHost", origReplicaHost);
            dropDisposableDatabase(dedicatedDbA);
            dropDisposableDatabase(dedicatedDbB);
        }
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

    private void createDisposableDatabase(String dbName) throws SQLException {
        try (Connection server = DriverManager.getConnection(PRIMARY_ADMIN_URL,
                adminUser, adminPassword);
             Statement stmt = server.createStatement()) {
            stmt.execute("CREATE DATABASE " + quote(dbName) + " OWNER " + quote(adminUser));
            stmt.execute("REVOKE CREATE, CONNECT ON DATABASE " + quote(dbName) + " FROM PUBLIC");
        }
    }

    private void grantConnectOnDatabase(String dbName, String roleName) throws SQLException {
        try (Connection server = DriverManager.getConnection(PRIMARY_ADMIN_URL,
                adminUser, adminPassword);
             Statement stmt = server.createStatement()) {
            stmt.execute("GRANT CONNECT ON DATABASE " + quote(dbName) + " TO " + quote(roleName));
        }
    }

    private void provisionDedicatedSchema(String jdbcUrl, String schema, UUID tenantId)
            throws SQLException {
        try (Connection ded = DriverManager.getConnection(jdbcUrl, adminUser, adminPassword);
             Statement stmt = ded.createStatement()) {
            stmt.execute("CREATE SCHEMA " + quote(schema) + " AUTHORIZATION "
                    + quote(schema + "_owner"));
            stmt.execute("GRANT USAGE ON SCHEMA " + quote(schema) + " TO " + quote(schema + "_app"));
            stmt.execute("SET LOCAL ROLE " + quote(schema + "_owner"));
            stmt.execute("CREATE TABLE " + quote(schema)
                    + ".plg_dedicated_probe (id uuid PRIMARY KEY, tenant_id uuid NOT NULL)");
            stmt.execute("INSERT INTO " + quote(schema)
                    + ".plg_dedicated_probe (id, tenant_id) VALUES (gen_random_uuid(), '"
                    + tenantId + "')");
            stmt.execute("RESET ROLE");
            stmt.execute("GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA "
                    + quote(schema) + " TO " + quote(schema + "_app"));
        }
    }

    private void dropDisposableDatabase(String dbName) {
        try (Connection server = DriverManager.getConnection(PRIMARY_ADMIN_URL,
                adminUser, adminPassword);
             Statement stmt = server.createStatement()) {
            stmt.execute("DROP DATABASE IF EXISTS " + quote(dbName) + " WITH (FORCE)");
        } catch (SQLException ignored) {
            // best effort
        }
    }

    @Transactional
    void createProbeTable(String schema) {
        em.createNativeQuery("CREATE TABLE IF NOT EXISTS " + quote(schema)
                        + ".plg_repl_probe (id uuid PRIMARY KEY, label text NOT NULL)")
                .executeUpdate();
        em.createNativeQuery("GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE " + quote(schema)
                        + ".plg_repl_probe TO " + quote(schema + "_app"))
                .executeUpdate();
    }

    @Transactional
    void insertPolicy(UUID tenantId, String pluginKey, boolean readReplicaEnabled,
                      boolean strictReplica, int rywMs) {
        em.createNativeQuery("""
                        INSERT INTO core_meta.plugin_db_policy
                            (tenant_id, plugin_key, read_replica_enabled, strict_replica,
                             read_after_write_window_ms)
                        VALUES (?1, ?2, ?3, ?4, ?5)
                        """)
                .setParameter(1, tenantId)
                .setParameter(2, pluginKey)
                .setParameter(3, readReplicaEnabled)
                .setParameter(4, strictReplica)
                .setParameter(5, rywMs)
                .executeUpdate();
    }

    @Transactional
    void updatePolicyStrictReplica(UUID tenantId, String pluginKey, boolean strictReplica) {
        em.createNativeQuery("""
                        UPDATE core_meta.plugin_db_policy
                           SET strict_replica = ?3
                         WHERE tenant_id = ?1 AND plugin_key = ?2
                        """)
                .setParameter(1, tenantId)
                .setParameter(2, pluginKey)
                .setParameter(3, strictReplica)
                .executeUpdate();
    }

    @Transactional
    void insertDedicatedRegistry(UUID tenantId, String jdbcUrl, String status) {
        em.createNativeQuery("""
                        INSERT INTO public.tenant_database_registry
                            (id, tenant_id, tier, jdbc_url, username_secret_ref, status)
                        VALUES (gen_random_uuid(), ?1, 'DEDICATED', ?2, 'secret://dedicated/test', ?3)
                        """)
                .setParameter(1, tenantId)
                .setParameter(2, jdbcUrl)
                .setParameter(3, status)
                .executeUpdate();
    }

    @Transactional
    void updateDedicatedStatus(UUID tenantId, String status) {
        em.createNativeQuery("""
                        UPDATE public.tenant_database_registry
                           SET status = ?2
                         WHERE tenant_id = ?1
                        """)
                .setParameter(1, tenantId)
                .setParameter(2, status)
                .executeUpdate();
    }

    @Transactional
    void cleanupPolicyAndRegistry(PluginDbTestFixture.Fixture target) {
        if (target == null) {
            return;
        }
        em.createNativeQuery("DELETE FROM core_meta.plugin_db_policy WHERE tenant_id = ?1")
                .setParameter(1, target.tenantId()).executeUpdate();
        em.createNativeQuery("DELETE FROM public.tenant_database_registry WHERE tenant_id = ?1")
                .setParameter(1, target.tenantId()).executeUpdate();
    }

    private static boolean isInRecovery(String url, String user, String pass) throws SQLException {
        try (Connection conn = DriverManager.getConnection(url, user, pass)) {
            return isInRecovery(conn);
        }
    }

    private static boolean isInRecovery(Connection connection) throws SQLException {
        try (Statement stmt = connection.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT pg_is_in_recovery()")) {
            rs.next();
            return rs.getBoolean(1);
        }
    }

    private static String readProbeLabel(Connection connection, String schema, UUID id)
            throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(
                "SELECT label FROM " + quote(schema) + ".plg_repl_probe WHERE id = ?")) {
            ps.setObject(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString(1) : null;
            }
        }
    }

    private static String quote(String identifier) {
        return "\"" + identifier.replace("\"", "\"\"") + "\"";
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
