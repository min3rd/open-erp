package com.vn9melody.openerp.plugin.sdk.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import java.sql.Connection;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Real PostgreSQL 16 integration tests for the direct data plane (TASK-599).
 * No H2, no mocked database: every case runs against disposable databases
 * created from the local docker-compose instance.
 */
class PluginDbDirectIntegrationTest {

    private static SdkTestDatabase db;

    private PluginDataSettings settings;
    private PluginDbConnectionManager manager;
    private PluginDbClient client;

    @BeforeAll
    static void provisionDatabase() {
        db = SdkTestDatabase.create();
    }

    @AfterAll
    static void dropDatabase() {
        if (db != null) {
            db.close();
        }
    }

    @BeforeEach
    void setUp() {
        db.resetBindings();
        db.resetPrimaryItems();
        settings = PluginDataSettings.defaults()
                .mode(PluginDataAccessMode.DIRECT)
                .directEnabled(true)
                .pluginKey(db.pluginKey)
                .tenantId(db.tenantA)
                .connectionTimeoutMs(2000)
                .poolIdleTimeoutMs(10_000)
                .poolMaxLifetimeMs(60_000)
                .credentialExpirySkewMs(1000)
                .staleAfterSeconds(180);
    }

    @AfterEach
    void tearDown() {
        if (manager != null) {
            manager.close();
            manager = null;
            client = null;
        }
    }

    @Test
    void directQueryAndWriteStayInOwnSchema() {
        open(db.descriptorA(new PluginDbLimits(2, 10, 5000), true));

        int updated = client.update("UPDATE items SET name = ? WHERE id = ?", "written", 1);
        assertEquals(1, updated);

        List<Map<String, Object>> rows = client.queryMaps("SELECT name FROM items WHERE id = ?", 1);
        assertEquals("written", rows.get(0).get("name"));

        String schema = (String) client.queryMapsPrimary("SELECT current_schema() AS schema")
                .get(0).get("schema");
        assertEquals(db.schemaA, schema);
    }

    @Test
    void readAfterWriteUsesPrimaryThenReplica() throws InterruptedException {
        open(db.descriptorA(new PluginDbLimits(2, 10, 400), true));

        client.update("UPDATE items SET name = ? WHERE id = ?", "fresh", 1);
        assertEquals("fresh", client.queryMaps("SELECT name FROM items WHERE id = ?", 1)
                .get(0).get("name"));

        Thread.sleep(700);
        assertEquals("replica", client.queryMaps("SELECT name FROM items WHERE id = ?", 1)
                .get(0).get("name"));
    }

    @Test
    void crossTenantQueryIsDeniedByTheDatabaseRole() {
        open(db.descriptorA(new PluginDbLimits(2, 10, 0), false));

        ApiException error = assertThrows(ApiException.class,
                () -> client.queryMaps("SELECT * FROM " + db.schemaB + ".secrets"));
        assertEquals(PluginDbErrorCode.PLUGIN_DB_PERMISSION_DENIED, error.getCode());
    }

    @Test
    void runtimeDdlIsDenied() {
        open(db.descriptorA(new PluginDbLimits(2, 10, 0), false));

        ApiException error = assertThrows(ApiException.class,
                () -> client.update("CREATE TABLE " + db.schemaA + ".hack (id integer)"));
        assertEquals(PluginDbErrorCode.PLUGIN_DB_PERMISSION_DENIED, error.getCode());
    }

    @Test
    void parameterizedQueryBlocksInjection() {
        open(db.descriptorA(new PluginDbLimits(2, 10, 0), false));
        client.update("INSERT INTO items (id, name) VALUES (?, ?)", 2, "safe");

        Number count = (Number) client.queryMapsPrimary(
                "SELECT count(*) AS c FROM items WHERE name = ?", "' OR 1=1 --")
                .get(0).get("c");
        assertEquals(0L, count.longValue());

        Number safeCount = (Number) client.queryMapsPrimary(
                "SELECT count(*) AS c FROM items WHERE name = ?", "safe")
                .get(0).get("c");
        assertEquals(1L, safeCount.longValue());

        int updated = client.update("UPDATE items SET name = ? WHERE name = ?",
                "hacked", "' OR 1=1 --");
        assertEquals(0, updated);
    }

    @Test
    void rowLimitIsEnforced() {
        open(db.descriptorA(new PluginDbLimits(2, 1, 0), false));
        client.update("INSERT INTO items (id, name) VALUES (?, ?)", 2, "second");

        ApiException error = assertThrows(ApiException.class,
                () -> client.queryMapsPrimary("SELECT id FROM items ORDER BY id"));
        assertEquals(PluginDbErrorCode.PLUGIN_DB_ROW_LIMIT_EXCEEDED, error.getCode());
    }

    @Test
    void statementTimeoutIsEnforced() {
        open(db.descriptorA(new PluginDbLimits(2, 10, 0), false, 200));

        ApiException error = assertThrows(ApiException.class,
                () -> client.queryMaps("SELECT pg_sleep(1)"));
        assertEquals(PluginDbErrorCode.PLUGIN_DB_TIMEOUT, error.getCode());
    }

    @Test
    void poolExhaustionIsReported() {
        settings.connectionTimeoutMs(300);
        open(db.descriptorA(new PluginDbLimits(1, 10, 0), false));

        try (Connection first = manager.openWriteConnection(db.tenantA, db.pluginKey)) {
            assertNotNull(first);
            ApiException error = assertThrows(ApiException.class,
                    () -> manager.openWriteConnection(db.tenantA, db.pluginKey));
            assertEquals(PluginDbErrorCode.PLUGIN_DB_QUOTA_EXCEEDED, error.getCode());
        } catch (Exception e) {
            throw new AssertionError(e);
        }
    }

    @Test
    void revokeEvictsPoolAndBlocksNewConnections() {
        PluginDbConnectionDescriptor descriptor = db.descriptorA(new PluginDbLimits(2, 10, 0), false);
        FixedProvider provider = open(descriptor);
        client.queryMapsPrimary("SELECT 1");

        db.disableRole(db.loginRoleA);
        manager.revoke(db.tenantA, db.pluginKey, descriptor.credentialId(), "TEST_REVOKE");
        assertEquals(1, provider.revokes.get());

        ApiException error = assertThrows(ApiException.class,
                () -> client.queryMapsPrimary("SELECT 1"));
        assertEquals(PluginDbErrorCode.PLUGIN_DB_CONNECTION_UNAVAILABLE, error.getCode());
    }

    @Test
    void identityMismatchFailsClosed() {
        db.setBinding(db.tenantB, db.loginRoleA);
        PluginDbConnectionDescriptor descriptor = db.descriptorA(new PluginDbLimits(2, 10, 0), false);

        ApiException error = assertThrows(ApiException.class, () -> open(descriptor));
        assertEquals(PluginDbErrorCode.PLUGIN_DB_IDENTITY_MISMATCH, error.getCode());
    }

    @Test
    void replicaFailureFallsBackToPrimary() {
        PluginDbConnectionDescriptor base = db.descriptorA(new PluginDbLimits(2, 10, 0), false);
        PluginDbConnectionDescriptor descriptor = withReplica(base, badReplicaEndpoint());
        open(descriptor);

        assertEquals("primary", client.queryMaps("SELECT name FROM items WHERE id = ?", 1)
                .get(0).get("name"));
    }

    @Test
    void strictReplicaFailsClosed() {
        settings.strictReplica(true);
        PluginDbConnectionDescriptor base = db.descriptorA(new PluginDbLimits(2, 10, 0), false);
        PluginDbConnectionDescriptor descriptor = withReplica(base, badReplicaEndpoint());
        open(descriptor);

        ApiException error = assertThrows(ApiException.class,
                () -> client.queryMaps("SELECT name FROM items WHERE id = ?", 1));
        assertEquals(PluginDbErrorCode.PLUGIN_DB_REPLICA_UNAVAILABLE, error.getCode());
    }

    @Test
    void transactionRollsBackOnFailure() {
        open(db.descriptorA(new PluginDbLimits(2, 10, 0), false));

        assertThrows(IllegalStateException.class, () -> client.transaction(session -> {
            session.update("INSERT INTO items (id, name) VALUES (?, ?)", 99, "temp");
            throw new IllegalStateException("rollback");
        }));

        Number count = (Number) client.queryMapsPrimary(
                "SELECT count(*) AS c FROM items WHERE id = ?", 99).get(0).get("c");
        assertEquals(0L, count.longValue());
    }

    @Test
    void pendingDbaSettingsFailsClosed() {
        PluginDbConnectionDescriptor descriptor = withSettingsStatus(
                db.descriptorA(new PluginDbLimits(2, 10, 0), false), PluginDbSettingsStatus.PENDING_DBA);

        ApiException error = assertThrows(ApiException.class, () -> open(descriptor));
        assertEquals(PluginDbErrorCode.PLUGIN_DB_LOG_SETTINGS_PENDING, error.getCode());
    }

    @Test
    void unsupportedContractFailsClosed() {
        PluginDbConnectionDescriptor base = db.descriptorA(new PluginDbLimits(2, 10, 0), false);
        PluginDbConnectionDescriptor descriptor = new PluginDbConnectionDescriptor(
                "2.0", base.credentialId(), base.tenantId(), base.pluginKey(), base.schema(),
                base.role(), base.generation(), base.settingsStatus(), base.expiresAt(),
                base.primary(), base.replica(), base.session(), base.limits());

        ApiException error = assertThrows(ApiException.class, () -> open(descriptor));
        assertEquals(PluginDbErrorCode.PLUGIN_DB_CONTRACT_UNSUPPORTED, error.getCode());
    }

    @Test
    void healthIsAnObjectNotAScalar() {
        open(db.descriptorA(new PluginDbLimits(2, 10, 0), false));
        client.queryMapsPrimary("SELECT 1");

        PluginDbHealthSummary health = client.healthSummary();
        assertNotNull(health.status());
        assertEquals(PluginDbHealthStatus.UP, health.status());
        assertNotNull(health.reportedAt());
        assertNotNull(health.staleAfter());
        assertFalse(health.stale());
        assertEquals(4, PluginDbHealthSummary.class.getRecordComponents().length);
    }

    private FixedProvider open(PluginDbConnectionDescriptor descriptor) {
        FixedProvider provider = new FixedProvider(descriptor);
        manager = new PluginDbConnectionManager(settings, provider);
        client = new PluginDbClient(manager, settings);
        manager.requireDirectEnabled();
        manager.limits(db.tenantA, db.pluginKey);
        return provider;
    }

    private PluginDbEndpoint badReplicaEndpoint() {
        return new PluginDbEndpoint("127.0.0.1", 1, db.primaryDb, "disable",
                db.loginRoleA, SecretString.of(db.password), null);
    }

    private static PluginDbConnectionDescriptor withReplica(PluginDbConnectionDescriptor base,
                                                            PluginDbEndpoint replica) {
        return new PluginDbConnectionDescriptor(base.contractVersion(), base.credentialId(),
                base.tenantId(), base.pluginKey(), base.schema(), base.role(), base.generation(),
                base.settingsStatus(), base.expiresAt(), base.primary(), replica,
                base.session(), base.limits());
    }

    private static PluginDbConnectionDescriptor withSettingsStatus(PluginDbConnectionDescriptor base,
                                                                   PluginDbSettingsStatus status) {
        return new PluginDbConnectionDescriptor(base.contractVersion(), base.credentialId(),
                base.tenantId(), base.pluginKey(), base.schema(), base.role(), base.generation(),
                status, base.expiresAt(), base.primary(), base.replica(), base.session(), base.limits());
    }

    private static final class FixedProvider implements PluginDbCredentialProvider {

        private final PluginDbConnectionDescriptor descriptor;
        private final AtomicInteger issues = new AtomicInteger();
        private final AtomicInteger revokes = new AtomicInteger();

        private FixedProvider(PluginDbConnectionDescriptor descriptor) {
            this.descriptor = descriptor;
        }

        @Override
        public PluginDbConnectionDescriptor issue(UUID tenantId, String pluginKey,
                                                  PluginDbCredentialPurpose purpose) {
            issues.incrementAndGet();
            return descriptor;
        }

        @Override
        public void revoke(UUID tenantId, String pluginKey, UUID credentialId, String reason) {
            revokes.incrementAndGet();
        }
    }
}
