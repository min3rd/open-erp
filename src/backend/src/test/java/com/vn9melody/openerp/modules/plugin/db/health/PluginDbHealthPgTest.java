package com.vn9melody.openerp.modules.plugin.db.health;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vn9melody.openerp.core.api.ApiException;
import com.vn9melody.openerp.modules.plugin.api.PluginErrorCode;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDataAccessMode;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbCredentialAction;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbHealthStatus;
import com.vn9melody.openerp.modules.plugin.db.dto.PluginDbHealthRecorded;
import com.vn9melody.openerp.modules.plugin.db.dto.PluginDbHealthReportRequest;
import com.vn9melody.openerp.modules.plugin.db.dto.PluginDbHealthSummary;
import com.vn9melody.openerp.modules.plugin.db.proof.S21gTestDatabase;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.time.Instant;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * TASK-617 evidence on the real PostgreSQL 16.16 disposable database
 * {@code s21_dev_g}: health upsert, aggregation, staleness and tenant spoof
 * isolation (Q13-13/Q13-14).
 */
class PluginDbHealthPgTest {

    private S21gTestDatabase.Fixture scope;
    private S21gTestDatabase.Fixture other;

    @BeforeEach
    void setUp() throws Exception {
        S21gTestDatabase.assumeAvailable();
        S21gTestDatabase.ensure();
        scope = S21gTestDatabase.createFixture("health");
        other = S21gTestDatabase.createFixture("health");
    }

    @AfterEach
    void tearDown() {
        S21gTestDatabase.cleanup(scope);
        S21gTestDatabase.cleanup(other);
    }

    @Test
    @DisplayName("Fresh report aggregates UP; stale report aggregates UNKNOWN")
    void freshAndStaleAggregation() throws Exception {
        PluginDbHealthService health = S21gTestDatabase.services().health();
        PluginDbHealthReportRequest report = report(PluginDbHealthStatus.UP);

        PluginDbHealthRecorded recorded = health.push(scope.tenantId, scope.pluginKey, report,
                "plugin-service:test");
        assertEquals(PluginDbHealthStatus.UP, recorded.status());
        assertTrue(recorded.staleAfter().isAfter(Instant.now()));

        PluginDbHealthSummary fresh = health.aggregate(scope.tenantId, scope.pluginKey);
        assertEquals(PluginDbHealthStatus.UP, fresh.status());
        assertFalse(fresh.stale());

        try (Connection admin = S21gTestDatabase.adminConnection();
             PreparedStatement statement = admin.prepareStatement(
                     "UPDATE core_meta.plugin_db_health SET stale_after = now() - interval '1 minute'"
                             + " WHERE tenant_id = ? AND plugin_key = ?")) {
            statement.setObject(1, scope.tenantId);
            statement.setString(2, scope.pluginKey);
            assertEquals(1, statement.executeUpdate());
        }

        PluginDbHealthSummary stale = health.aggregate(scope.tenantId, scope.pluginKey);
        assertEquals(PluginDbHealthStatus.UNKNOWN, stale.status());
        assertTrue(stale.stale());
        PluginDbHealthService.HealthPage page = health.list(scope.tenantId, scope.pluginKey,
                null, null, 0, 20, null);
        assertEquals(1, page.items().size());
        assertEquals(PluginDbHealthStatus.UNKNOWN, page.items().get(0).status(),
                "the platform list exposes the effective UNKNOWN status");
        assertEquals(1L, auditCount(scope.tenantId, scope.pluginKey,
                PluginDbCredentialAction.HEALTH_REPORT));
    }

    @Test
    @DisplayName("Tenant A cannot write tenant B health; other row stays untouched")
    void tenantSpoofDoesNotOverwriteOtherTenant() throws Exception {
        PluginDbHealthService health = S21gTestDatabase.services().health();
        health.push(scope.tenantId, scope.pluginKey, report(PluginDbHealthStatus.UP),
                "plugin-service:test");
        health.push(other.tenantId, other.pluginKey, report(PluginDbHealthStatus.DOWN),
                "plugin-service:test");

        ApiException denied = assertThrows(ApiException.class, () -> health.push(scope.tenantId,
                other.pluginKey, report(PluginDbHealthStatus.UP), "plugin-service:test"));
        assertEquals(403, denied.getStatusCode());
        assertEquals(PluginErrorCode.PLUGIN_DB_PLUGIN_NOT_ACTIVE, denied.getCode());

        PluginDbHealthSummary otherSummary = health.aggregate(other.tenantId, other.pluginKey);
        assertEquals(PluginDbHealthStatus.DOWN, otherSummary.status());
        PluginDbHealthSummary ownSummary = health.aggregate(scope.tenantId, scope.pluginKey);
        assertEquals(PluginDbHealthStatus.UP, ownSummary.status());
        assertEquals(1L, auditCount(other.tenantId, other.pluginKey,
                PluginDbCredentialAction.HEALTH_REPORT));
    }

    @Test
    @DisplayName("Stale or future checked_at is rejected without upsert")
    void staleReportRejected() throws Exception {
        PluginDbHealthService health = S21gTestDatabase.services().health();
        PluginDbHealthReportRequest old = new PluginDbHealthReportRequest(
                PluginDbHealthStatus.UP, PluginDataAccessMode.DIRECT, true, 1, 5, null, null,
                null, null, null, null, null, null, null, Instant.now().minusSeconds(3600));
        ApiException stale = assertThrows(ApiException.class, () -> health.push(scope.tenantId,
                scope.pluginKey, old, "plugin-service:test"));
        assertEquals(409, stale.getStatusCode());
        assertEquals(PluginErrorCode.PLUGIN_DB_HEALTH_STALE_REPORT, stale.getCode());
        assertEquals(PluginDbHealthStatus.UNKNOWN,
                health.aggregate(scope.tenantId, scope.pluginKey).status());
    }

    private PluginDbHealthReportRequest report(PluginDbHealthStatus status) {
        return new PluginDbHealthReportRequest(status, PluginDataAccessMode.DIRECT, true, 2, 5,
                Instant.now().minusSeconds(5), null, null, null, null, null, null, null,
                scope.schema, Instant.now());
    }

    private long auditCount(java.util.UUID tenantId, String pluginKey,
                            PluginDbCredentialAction action) throws Exception {
        try (Connection admin = S21gTestDatabase.adminConnection();
             PreparedStatement statement = admin.prepareStatement(
                     "SELECT count(*) FROM core_meta.plugin_db_audit"
                             + " WHERE tenant_id = ? AND plugin_key = ? AND action = ?")) {
            statement.setObject(1, tenantId);
            statement.setString(2, pluginKey);
            statement.setString(3, action.name());
            try (java.sql.ResultSet rows = statement.executeQuery()) {
                rows.next();
                return rows.getLong(1);
            }
        }
    }
}
