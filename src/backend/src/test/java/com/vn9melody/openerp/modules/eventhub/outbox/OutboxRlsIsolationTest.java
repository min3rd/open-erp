package com.vn9melody.openerp.modules.eventhub.outbox;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vn9melody.openerp.core.security.TenantGucSupport;
import io.agroal.api.AgroalDataSource;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.QuarkusTestProfile;
import io.quarkus.test.junit.TestProfile;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.transaction.Transactional;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * BUG-301 on real PostgreSQL (Sprint 19 G4 outbox):
 *
 * <ul>
 *   <li>tenant A cannot SELECT/UPDATE tenant B outbox rows;</li>
 *   <li>the runtime app role without a tenant GUC sees zero tenant rows;</li>
 *   <li>INSERT of a tenant B row under GUC A is rejected by RLS;</li>
 *   <li>the relay role sees and updates every tenant but cannot INSERT/DELETE;</li>
 *   <li>the real relay service publishes events of two tenants with the noop
 *       transport and the transaction-local role does not leak after commit.</li>
 * </ul>
 *
 * <p>The test datasource connects as the schema owner (superuser in dev/test),
 * so every assertion that must exercise RLS first switches to
 * {@code SET LOCAL ROLE openerp_app} or {@code SET LOCAL ROLE
 * openerp_outbox_relay} inside the transaction, matching production runtime
 * roles.</p>
 */
@QuarkusTest
@TestProfile(OutboxRlsIsolationTest.RelayNoopProfile.class)
class OutboxRlsIsolationTest {

    private static final UUID TENANT_A = UUID.fromString("aaaaaaaa-1111-4111-8111-111111111111");
    private static final UUID TENANT_B = UUID.fromString("bbbbbbbb-2222-4222-8222-222222222222");
    private static final String APP_ROLE = "openerp_app";
    private static final String RELAY_ROLE = "openerp_outbox_relay";

    @Inject
    AgroalDataSource dataSource;

    @Inject
    EntityManager entityManager;

    @Inject
    OutboxService outboxService;

    @Inject
    OutboxRelayService relayService;

    @BeforeEach
    @Transactional
    void cleanup() {
        entityManager.createNativeQuery("DELETE FROM event_consumer_checkpoint").executeUpdate();
        entityManager.createNativeQuery("DELETE FROM event_outbox").executeUpdate();
    }

    @Test
    @DisplayName("BUG-301: tenant A cannot read or update tenant B outbox rows")
    void appRoleCannotReadOrUpdateOtherTenantEvents() throws SQLException {
        UUID eventA = seed(TENANT_A, "app-a");
        UUID eventB = seed(TENANT_B, "app-b");

        long visibleA = inRoleTransaction(APP_ROLE, TENANT_A,
            connection -> count(connection, "SELECT count(*) FROM event_outbox WHERE id = '" + eventA + "'"));
        long visibleB = inRoleTransaction(APP_ROLE, TENANT_A,
            connection -> count(connection, "SELECT count(*) FROM event_outbox WHERE id = '" + eventB + "'"));
        assertEquals(1L, visibleA, "Tenant A must see its own outbox row");
        assertEquals(0L, visibleB, "Tenant A must not see tenant B outbox rows");

        int updatedB = inRoleTransaction(APP_ROLE, TENANT_A,
            connection -> executeUpdate(connection,
                "UPDATE event_outbox SET attempts = attempts + 1 WHERE id = '" + eventB + "'"));
        int updatedA = inRoleTransaction(APP_ROLE, TENANT_A,
            connection -> executeUpdate(connection,
                "UPDATE event_outbox SET attempts = attempts + 1 WHERE id = '" + eventA + "'"));
        assertEquals(0, updatedB, "UPDATE of another tenant's row must affect zero rows");
        assertEquals(1, updatedA, "UPDATE of the current tenant's row must succeed");

        assertEquals(0, attempts(eventB), "Tenant B row must not be modified");
        assertEquals(1, attempts(eventA), "Tenant A row must keep the tenant update");
    }

    @Test
    @DisplayName("BUG-301: openerp_app without a tenant GUC sees zero tenant outbox rows")
    void appRoleWithoutGucSeesNoTenantRows() throws SQLException {
        seed(TENANT_A, "guc-a");
        seed(TENANT_B, "guc-b");

        long tenantRows = inRoleTransaction(APP_ROLE, null,
            connection -> count(connection,
                "SELECT count(*) FROM event_outbox WHERE tenant_id IS NOT NULL"));
        assertEquals(0L, tenantRows, "Fail-closed: no tenant GUC must expose no tenant rows");

        assertEquals(2L, countAsOwner("SELECT count(*) FROM event_outbox WHERE tenant_id IS NOT NULL"),
            "Sanity: the owner connection still sees both seeded rows");
    }

    @Test
    @DisplayName("BUG-301: app cannot INSERT another tenant's row; own and platform events are accepted")
    void appInsertIsCheckedPerTenant() throws SQLException {
        try (Connection connection = dataSource.getConnection()) {
            connection.setAutoCommit(false);
            try {
                TenantGucSupport.applyRole(connection, APP_ROLE);
                TenantGucSupport.applyTenant(connection, TENANT_A);
                SQLException failure = assertThrows(SQLException.class,
                    () -> insertEvent(connection, UUID.randomUUID(), TENANT_B, "cross-tenant-insert"),
                    "INSERT tenant B under GUC A must be rejected by WITH CHECK");
                String message = failure.getMessage().toLowerCase();
                assertTrue(message.contains("row-level security") || message.contains("violates"),
                    "Unexpected rejection message: " + failure.getMessage());
            } finally {
                connection.rollback();
            }
        }

        UUID ownId = UUID.randomUUID();
        inRoleTransaction(APP_ROLE, TENANT_A, connection -> {
            insertEvent(connection, ownId, TENANT_A, "own-tenant-insert");
            return null;
        });

        UUID platformId = UUID.randomUUID();
        inRoleTransaction(APP_ROLE, TENANT_A, connection -> {
            insertEvent(connection, platformId, null, "platform-insert");
            return null;
        });

        // Platform/auth events (tenant_id NULL) may be written, but tenant
        // sessions must not read them back.
        long visiblePlatformRows = inRoleTransaction(APP_ROLE, TENANT_A,
            connection -> count(connection, "SELECT count(*) FROM event_outbox WHERE tenant_id IS NULL"));
        assertEquals(0L, visiblePlatformRows, "NULL-tenant platform events must stay invisible to tenant sessions");
        assertEquals(1L, countAsOwner("SELECT count(*) FROM event_outbox WHERE id = '" + ownId + "'"));
        assertEquals(1L, countAsOwner("SELECT count(*) FROM event_outbox WHERE id = '" + platformId + "'"));
    }

    @Test
    @DisplayName("BUG-301: relay role sees/updates all tenants but cannot INSERT or DELETE")
    void relayRoleIsCrossTenantButLeastPrivilege() throws SQLException {
        UUID eventA = seed(TENANT_A, "relay-a");
        UUID eventB = seed(TENANT_B, "relay-b");
        String tenantFilter = "tenant_id IN ('" + TENANT_A + "', '" + TENANT_B + "')";

        Object[] result = inRoleTransaction(RELAY_ROLE, null, connection -> new Object[]{
            count(connection, "SELECT count(*) FROM event_outbox WHERE " + tenantFilter),
            executeUpdate(connection, "UPDATE event_outbox SET attempts = attempts + 4 WHERE " + tenantFilter)
        });
        assertEquals(2L, result[0], "Relay role must see both tenant rows");
        assertEquals(2, result[1], "Relay role must update both tenant rows");
        assertEquals(4, attempts(eventA));
        assertEquals(4, attempts(eventB));

        SQLException insertFailure = expectSqlFailure(RELAY_ROLE,
            connection -> insertEvent(connection, UUID.randomUUID(), TENANT_A, "relay-insert"));
        assertTrue(insertFailure.getMessage().toLowerCase().contains("permission denied"),
            "Relay role must not INSERT event_outbox: " + insertFailure.getMessage());

        SQLException deleteFailure = expectSqlFailure(RELAY_ROLE,
            connection -> executeUpdate(connection,
                "DELETE FROM event_outbox WHERE id = '" + eventA + "'"));
        assertTrue(deleteFailure.getMessage().toLowerCase().contains("permission denied"),
            "Relay role must not DELETE event_outbox: " + deleteFailure.getMessage());

        assertEquals(1L, countAsOwner("SELECT count(*) FROM event_outbox WHERE id = '" + eventA + "'"),
            "Relay DELETE attempt must not remove the row");
    }

    @Test
    @DisplayName("BUG-301: relay service publishes two tenants and the role resets after commit")
    void relayServicePublishesTwoTenantsAndResetsRole() throws SQLException {
        UUID eventA = seed(TENANT_A, "service-a");
        UUID eventB = seed(TENANT_B, "service-b");
        String sessionUserBefore = currentUser();

        int published = QuarkusTransaction.requiringNew().call(() -> relayService.relayBatch());

        assertEquals(2, published, "Relay service must publish one event per tenant");
        assertEquals(sessionUserBefore, currentUser(),
            "SET LOCAL ROLE must not leak past the relay transaction");
        assertEquals("PUBLISHED", status(eventA));
        assertEquals("PUBLISHED", status(eventB));
        assertEquals(2L, countAsOwner("SELECT count(*) FROM event_outbox WHERE status = 'PUBLISHED'"));
    }

    private UUID seed(UUID tenantId, String suffix) {
        return QuarkusTransaction.requiringNew().call(() ->
            outboxService.enqueue(tenantId, OutboxEventType.PLUGIN_DATA_CHANGED, "plugin",
                "catalog", Map.of("tenant", tenantId.toString()),
                "bug301-" + suffix + "-" + UUID.randomUUID()));
    }

    private void insertEvent(Connection connection, UUID id, UUID tenantId, String label) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
            "INSERT INTO event_outbox (id, tenant_id, event_type, idempotency_key) "
                + "VALUES (?, ?, 'plugin.data.changed', ?)")) {
            statement.setObject(1, id);
            statement.setObject(2, tenantId);
            statement.setString(3, "bug301-" + label + "-" + UUID.randomUUID());
            statement.executeUpdate();
        }
    }

    private int attempts(UUID eventId) throws SQLException {
        return queryInt("SELECT attempts FROM event_outbox WHERE id = '" + eventId + "'");
    }

    private String status(UUID eventId) throws SQLException {
        try (Connection connection = dataSource.getConnection();
             Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery(
                 "SELECT status FROM event_outbox WHERE id = '" + eventId + "'")) {
            assertTrue(result.next(), "Outbox event not found: " + eventId);
            return result.getString(1);
        }
    }

    private int queryInt(String sql) throws SQLException {
        try (Connection connection = dataSource.getConnection();
             Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery(sql)) {
            assertTrue(result.next(), "Expected one row for: " + sql);
            return result.getInt(1);
        }
    }

    private long countAsOwner(String sql) throws SQLException {
        try (Connection connection = dataSource.getConnection();
             Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery(sql)) {
            assertTrue(result.next(), "Expected one row for: " + sql);
            return result.getLong(1);
        }
    }

    private String currentUser() throws SQLException {
        try (Connection connection = dataSource.getConnection();
             Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery("SELECT current_user")) {
            assertTrue(result.next());
            return result.getString(1);
        }
    }

    private <T> T inRoleTransaction(String role, UUID tenantId, SqlFunction<Connection, T> action)
            throws SQLException {
        try (Connection connection = dataSource.getConnection()) {
            connection.setAutoCommit(false);
            try {
                TenantGucSupport.applyRole(connection, role);
                if (tenantId != null) {
                    TenantGucSupport.applyTenant(connection, tenantId);
                }
                T result = action.apply(connection);
                connection.commit();
                return result;
            } catch (SQLException | RuntimeException e) {
                connection.rollback();
                throw e;
            }
        }
    }

    private SQLException expectSqlFailure(String role, SqlAction action) throws SQLException {
        try (Connection connection = dataSource.getConnection()) {
            connection.setAutoCommit(false);
            try {
                TenantGucSupport.applyRole(connection, role);
                return assertThrows(SQLException.class, () -> action.run(connection));
            } finally {
                connection.rollback();
            }
        }
    }

    private long count(Connection connection, String sql) throws SQLException {
        try (Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery(sql)) {
            assertTrue(result.next(), "Expected one row for: " + sql);
            return result.getLong(1);
        }
    }

    private int executeUpdate(Connection connection, String sql) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            return statement.executeUpdate(sql);
        }
    }

    @FunctionalInterface
    private interface SqlFunction<T, R> {
        R apply(T value) throws SQLException;
    }

    @FunctionalInterface
    private interface SqlAction {
        void run(Connection connection) throws SQLException;
    }

    public static class RelayNoopProfile implements QuarkusTestProfile {
        @Override
        public Map<String, String> getConfigOverrides() {
            return Map.of(
                "openerp.outbox.enabled", "true",
                "openerp.outbox.transport", "noop",
                "openerp.outbox.relay-interval-seconds", "3600");
        }
    }
}
