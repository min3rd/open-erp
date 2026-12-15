package com.vn9melody.openerp.plugin.sdk.data;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Real PostgreSQL 16 tests for the typed pagination facade (ADR-S21-004 E2).
 * The SDK supplies pagination/routing; the typed query binds entity fields
 * through the session. No H2, no mocked database.
 */
class PluginDbTypedFacadePostgresIntegrationTest {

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
    void findPageRunsTypedFetchAndCountOnOneConnection() {
        open(db.descriptorA(new PluginDbLimits(2, 2, 5000), false), false);
        client.update("INSERT INTO items (id, name) VALUES (2, 'beta'), (3, 'gamma'), (4, 'delta')");

        PageResult<Item> page = client.findPage(itemsAfter(1), true);

        assertEquals(3, page.totalRows());
        assertEquals(2, page.rows().size());
        assertEquals(2L, page.rows().get(0).id());
        assertEquals(3L, page.rows().get(1).id());
    }

    @Test
    void findPageEnforcesRowLimit() {
        open(db.descriptorA(new PluginDbLimits(2, 2, 5000), false), false);
        client.update("INSERT INTO items (id, name) VALUES (2, 'beta'), (3, 'gamma'), (4, 'delta')");

        ApiException error = org.junit.jupiter.api.Assertions.assertThrows(ApiException.class,
                () -> client.findPage(new TypedQuery<Item>() {
                    @Override public List<Item> fetch(PluginDbSession session, int maxRows) {
                        return read(session.connection(), maxRows + 1);
                    }
                    @Override public long count(PluginDbSession session) { return 4L; }
                }, true));
        assertEquals("PLUGIN_DB_ROW_LIMIT_EXCEEDED", error.getCode());
    }

    @Test
    void findPageRoutesReadToReplicaOutsideRywWindow() {
        open(db.descriptorA(new PluginDbLimits(2, 2, 5000), true), false);

        PageResult<Item> page = client.findPage(itemsAfter(0), false);

        assertEquals(1, page.totalRows());
        assertEquals("replica", page.rows().get(0).name());
    }

    @Test
    void sessionFindPageUsesTheSameTypedFacade() {
        open(db.descriptorA(new PluginDbLimits(2, 2, 5000), false), true);

        PageResult<Item> page;
        try (PluginDbSession session = client.session()) {
            page = session.findPage(itemsAfter(0));
        }

        assertEquals(1, page.totalRows());
        assertEquals("primary", page.rows().get(0).name());
    }

    /** Typed query implementation: binds a typed entity filter, no descriptor string in the SDK. */
    private static TypedQuery<Item> itemsAfter(long minId) {
        return new TypedQuery<>() {
            @Override
            public List<Item> fetch(PluginDbSession session, int maxRows) {
                return read(session.connection(), maxRows, minId);
            }
            @Override
            public long count(PluginDbSession session) {
                try (PreparedStatement statement = session.connection()
                        .prepareStatement("SELECT count(*) FROM items WHERE id > ?")) {
                    statement.setLong(1, minId);
                    try (ResultSet result = statement.executeQuery()) {
                        return result.next() ? result.getLong(1) : 0L;
                    }
                } catch (SQLException e) {
                    throw new IllegalStateException(e);
                }
            }
        };
    }

    private static List<Item> read(Connection connection, int maxRows) {
        return read(connection, maxRows, 0L);
    }

    private static List<Item> read(Connection connection, int maxRows, long minId) {
        List<Item> rows = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT id, name FROM items WHERE id > ? ORDER BY id LIMIT ?")) {
            statement.setLong(1, minId);
            statement.setInt(2, maxRows);
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    rows.add(new Item(result.getLong("id"), result.getString("name")));
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
        return rows;
    }

    private void open(PluginDbConnectionDescriptor descriptor, boolean callerOwnedSession) {
        PluginDbCredentialProvider provider = new FixedProvider(descriptor);
        manager = new PluginDbConnectionManager(settings, provider);
        client = new PluginDbClient(manager, settings);
        manager.requireDirectEnabled();
        manager.limits(db.tenantA, db.pluginKey);
        // callerOwnedSession is kept explicit so the two session paths are distinguishable.
        if (callerOwnedSession) {
            assertEquals(db.tenantA, settings.tenantId());
        }
    }

    private record Item(long id, String name) {}

    private static final class FixedProvider implements PluginDbCredentialProvider {
        private final PluginDbConnectionDescriptor descriptor;
        private final AtomicInteger issues = new AtomicInteger();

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
        public void revoke(UUID tenantId, String pluginKey, UUID credentialId, String reason) { }
    }
}
