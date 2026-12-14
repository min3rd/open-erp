package com.vn9melody.openerp.modules.plugin.db.mode;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.vn9melody.openerp.core.api.ApiException;
import com.vn9melody.openerp.modules.plugin.api.PluginErrorCode;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDataAccessMode;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbApiException;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbCredentialAction;
import com.vn9melody.openerp.modules.plugin.db.backup.PluginDbControlSupport;
import com.vn9melody.openerp.modules.plugin.db.dto.PluginDbDataAccessModeUpdate;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

/**
 * Platform control-plane operation for
 * {@code POST /api/v1/platform/plugins/{pluginKey}/tenants/{tenantId}/data-access-mode}
 * (DES-API-S21-001 section 8, SOL-S21-001 section 8.2).
 *
 * <p>The tenant and plugin are always taken from the path; no body field can
 * override them. {@code GATEWAY} is the rollback path and stays available
 * without prerequisites. Enabling {@code DIRECT}/{@code SHADOW_READ} fails
 * closed unless the installed manifest declares {@code database.access=DIRECT},
 * all declared cross-plugin contracts have an ACTIVE grant, no migration or
 * rotation is in flight, and an {@code ACTIVE}/{@code APPLIED} binding with a
 * live {@code ACTIVE} credential exists. A {@code SHADOW_READ} transition also
 * requires that the legacy gateway (read path) is not retired.</p>
 *
 * <p>Every real transition writes one append-only
 * {@code core_meta.plugin_db_audit} row with action {@code MODE_CHANGE}; an
 * idempotent request returns the current state without writing a new row. The
 * audit detail contains only modes, reason and trace; it never contains a
 * secret or SQL text.</p>
 */
@ApplicationScoped
public class PluginDbDataAccessModeService {

    private static final Logger LOG = Logger.getLogger(PluginDbDataAccessModeService.class);

    @Inject
    PluginDbControlSupport support;

    @Inject
    ObjectMapper objectMapper;

    /** Global legacy data-protocol kill switch; SHADOW_READ needs the gateway. */
    @ConfigProperty(name = "openerp.plugin.data.protocol-retired", defaultValue = "false")
    boolean protocolRetired;

    private record LedgerRow(String status, PluginDataAccessMode mode, Instant updatedAt) {}

    /**
     * Changes the mode for one authenticated (tenant, plugin) ledger row.
     *
     * @param actor display identity written to the audit row
     * @param traceId optional request trace; stored in {@code trace_id} and
     *                the audit detail
     */
    public PluginDbDataAccessModeUpdate update(UUID tenantId, String pluginKey,
                                               PluginDataAccessMode target, String reason,
                                               String actor, String traceId) {
        if (tenantId == null || pluginKey == null || pluginKey.isBlank()) {
            throw new PluginDbApiException(400, PluginErrorCode.PLUGIN_DB_REQUEST_INVALID,
                    "Tenant and plugin are required", Map.of("field", "plugin_key"));
        }
        if (target == null) {
            throw new PluginDbApiException(400, PluginErrorCode.PLUGIN_DB_MODE_INVALID,
                    "mode is required", Map.of("mode", "null"));
        }
        String auditActor = actor == null || actor.isBlank() ? "openerp_app" : actor.trim();
        String trace = traceId == null || traceId.isBlank() ? null : truncate(traceId.trim(), 64);
        try (Connection connection = support.openAppConnection()) {
            connection.setAutoCommit(false);
            try {
                support.applyTenant(connection, tenantId);
                if (!pluginExists(connection, pluginKey)) {
                    throw new PluginDbApiException(404, PluginErrorCode.PLUGIN_NOT_FOUND,
                            "Plugin not found", Map.of("plugin_key", pluginKey));
                }
                LedgerRow ledger = lockLedger(connection, tenantId, pluginKey);
                if (ledger == null) {
                    throw new PluginDbApiException(403, PluginErrorCode.PLUGIN_DB_PLUGIN_NOT_ACTIVE,
                            "Plugin is not active for this tenant", Map.of(
                                    "plugin_key", pluginKey, "status", "MISSING"));
                }
                if (target != PluginDataAccessMode.GATEWAY
                        && !"ACTIVE".equals(ledger.status())) {
                    throw new PluginDbApiException(403, PluginErrorCode.PLUGIN_DB_PLUGIN_NOT_ACTIVE,
                            "Plugin is not active for this tenant", Map.of(
                                    "plugin_key", pluginKey,
                                    "status", ledger.status() == null ? "" : ledger.status()));
                }
                if (target != PluginDataAccessMode.GATEWAY) {
                    // Fail closed even on an idempotent retry: a DIRECT ledger
                    // whose credential/binding was revoked must not look healthy.
                    assertPreflight(connection, tenantId, pluginKey, target);
                }
                if (target == ledger.mode()) {
                    connection.commit();
                    return new PluginDbDataAccessModeUpdate(tenantId, pluginKey, target,
                            ledger.mode(), ledger.updatedAt(), auditActor);
                }
                Instant updatedAt = applyMode(connection, tenantId, pluginKey, target);
                support.audit(connection, tenantId, pluginKey,
                        PluginDbCredentialAction.MODE_CHANGE.name(), auditActor, trace,
                        support.map(
                                "previous_mode", ledger.mode().name(),
                                "mode", target.name(),
                                "reason", safeReason(reason),
                                "trace", trace == null ? "" : trace));
                connection.commit();
                return new PluginDbDataAccessModeUpdate(tenantId, pluginKey, target,
                        ledger.mode(), updatedAt, auditActor);
            } catch (SQLException e) {
                rollbackQuietly(connection);
                throw mapSql(e);
            } catch (ApiException e) {
                rollbackQuietly(connection);
                throw e;
            } catch (RuntimeException e) {
                rollbackQuietly(connection);
                throw e;
            }
        } catch (SQLException e) {
            throw new ApiException(503, PluginErrorCode.PLUGIN_DB_CONNECTION_UNAVAILABLE,
                    "Plugin database connection is unavailable");
        }
    }

    // ------------------------------------------------------------------
    // Preflight
    // ------------------------------------------------------------------

    private void assertPreflight(Connection connection, UUID tenantId, String pluginKey,
                                 PluginDataAccessMode target) throws SQLException {
        JsonNode manifest = installedManifest(connection, tenantId, pluginKey);
        if (manifest == null || !"DIRECT".equalsIgnoreCase(
                manifest.path("database").path("access").asText(""))) {
            throw preflight("MANIFEST_DIRECT");
        }
        assertContracts(connection, tenantId, pluginKey, manifest);
        if (migrationRunning(connection, tenantId, pluginKey)) {
            throw preflight("MIGRATION_IN_PROGRESS");
        }
        if (rotationInProgress(connection, tenantId, pluginKey)) {
            throw preflight("ROTATION_IN_PROGRESS");
        }
        if (!appliedCredential(connection, tenantId, pluginKey)) {
            throw preflight("CREDENTIAL_BINDING_APPLIED");
        }
        if (target == PluginDataAccessMode.SHADOW_READ && protocolRetired) {
            throw preflight("GATEWAY_UNAVAILABLE");
        }
    }

    private PluginDbApiException preflight(String check) {
        return new PluginDbApiException(409, PluginErrorCode.PLUGIN_DB_PREFLIGHT_FAILED,
                "Plugin data access preflight failed", Map.of("check", check));
    }

    private void assertContracts(Connection connection, UUID tenantId, String pluginKey,
                                  JsonNode manifest) throws SQLException {
        JsonNode reads = manifest.path("cross_plugin_reads");
        if (!reads.isArray() || reads.isEmpty()) {
            return;
        }
        for (JsonNode read : reads) {
            String producer = read.path("producer").asText("");
            // A producer plugin's manifest may list its own exported contract
            // views under cross_plugin_reads; do not block the producer from
            // switching to SHADOW_READ/DIRECT because it owns those tables.
            if (pluginKey.equalsIgnoreCase(producer)) {
                continue;
            }
            // Manifests use underscored contract labels (catalog_type) while the
            // grant catalog uses dotted names (catalog.type); the provisioned
            // view name is the stable join key for the actual SQL privilege.
            String view = read.path("view").asText("");
            if (producer.isBlank() || view.isBlank()
                    || !grantActive(connection, tenantId, pluginKey, producer, view)) {
                throw preflight("CONTRACT_VIEWS");
            }
        }
    }

    private JsonNode installedManifest(Connection connection, UUID tenantId, String pluginKey)
            throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("""
                SELECT pv.manifest::text
                  FROM public.tenant_plugins tp
                  JOIN public.plugin_versions pv
                    ON pv.catalog_id = tp.catalog_id
                   AND pv.version = tp.installed_version
                 WHERE tp.tenant_id = ? AND tp.plugin_key = ?
                 LIMIT 1
                """)) {
            statement.setObject(1, tenantId);
            statement.setString(2, pluginKey);
            try (ResultSet rows = statement.executeQuery()) {
                if (!rows.next()) {
                    return null;
                }
                String json = rows.getString(1);
                if (json == null || json.isBlank()) {
                    return null;
                }
                try {
                    return objectMapper.readTree(json);
                } catch (Exception e) {
                    LOG.debugf("Installed manifest is not valid JSON tenant=%s plugin=%s",
                            tenantId, pluginKey);
                    return null;
                }
            }
        }
    }

    private boolean pluginExists(Connection connection, String pluginKey) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT 1 FROM public.plugin_catalog WHERE plugin_key = ?")) {
            statement.setString(1, pluginKey);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next();
            }
        }
    }

    private boolean grantActive(Connection connection, UUID tenantId, String consumer,
                                String producer, String viewName) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("""
                SELECT 1
                  FROM core_meta.plugin_cross_plugin_grant
                 WHERE tenant_id = ? AND consumer_plugin = ? AND producer_plugin = ?
                   AND view_name = ? AND status = 'ACTIVE'
                 LIMIT 1
                """)) {
            statement.setObject(1, tenantId);
            statement.setString(2, consumer);
            statement.setString(3, producer);
            statement.setString(4, viewName);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next();
            }
        }
    }

    private boolean migrationRunning(Connection connection, UUID tenantId, String pluginKey)
            throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("""
                SELECT 1 FROM core_meta.plugin_migration_run
                 WHERE tenant_id = ? AND plugin_key = ? AND status = 'STARTED'
                 LIMIT 1
                """)) {
            statement.setObject(1, tenantId);
            statement.setString(2, pluginKey);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next();
            }
        }
    }

    private boolean rotationInProgress(Connection connection, UUID tenantId, String pluginKey)
            throws SQLException {
        // Only ROTATING credentials mean a rotation; a PENDING binding without
        // one is the first issue still waiting for DBA settings and falls
        // through to the clearer CREDENTIAL_BINDING_APPLIED preflight.
        try (PreparedStatement statement = connection.prepareStatement("""
                SELECT 1 FROM core_meta.plugin_db_credential
                 WHERE tenant_id = ? AND plugin_key = ? AND status = 'ROTATING'
                 LIMIT 1
                """)) {
            statement.setObject(1, tenantId);
            statement.setString(2, pluginKey);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next();
            }
        }
    }

    private boolean appliedCredential(Connection connection, UUID tenantId, String pluginKey)
            throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("""
                SELECT 1
                  FROM core_meta.plugin_db_role_binding b
                  JOIN core_meta.plugin_db_credential c ON c.id = b.credential_id
                 WHERE b.tenant_id = ? AND b.plugin_key = ?
                   AND b.status = 'ACTIVE' AND b.settings_status = 'APPLIED'
                   AND c.status = 'ACTIVE' AND c.expires_at > now()
                 LIMIT 1
                """)) {
            statement.setObject(1, tenantId);
            statement.setString(2, pluginKey);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next();
            }
        }
    }

    // ------------------------------------------------------------------
    // Ledger update
    // ------------------------------------------------------------------

    private LedgerRow lockLedger(Connection connection, UUID tenantId, String pluginKey)
            throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("""
                SELECT status, data_access_mode, updated_at
                  FROM public.tenant_plugins
                 WHERE tenant_id = ? AND plugin_key = ?
                 FOR UPDATE
                """)) {
            statement.setObject(1, tenantId);
            statement.setString(2, pluginKey);
            try (ResultSet rows = statement.executeQuery()) {
                if (!rows.next()) {
                    return null;
                }
                return new LedgerRow(rows.getString(1), modeOf(rows.getString(2)),
                        instant(rows.getTimestamp(3)));
            }
        }
    }

    private Instant applyMode(Connection connection, UUID tenantId, String pluginKey,
                              PluginDataAccessMode target) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("""
                UPDATE public.tenant_plugins
                   SET data_access_mode = ?, updated_at = now()
                 WHERE tenant_id = ? AND plugin_key = ?
                 RETURNING updated_at
                """)) {
            statement.setString(1, target.name());
            statement.setObject(2, tenantId);
            statement.setString(3, pluginKey);
            try (ResultSet rows = statement.executeQuery()) {
                if (!rows.next()) {
                    throw new PluginDbApiException(409, PluginErrorCode.PLUGIN_DB_MODE_CONFLICT,
                            "Plugin data access mode changed concurrently",
                            Map.of("mode", target.name()));
                }
                return instant(rows.getTimestamp(1));
            }
        }
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private PluginDataAccessMode modeOf(String value) {
        if (value == null || value.isBlank()) {
            return PluginDataAccessMode.GATEWAY;
        }
        try {
            return PluginDataAccessMode.valueOf(value);
        } catch (IllegalArgumentException e) {
            LOG.debugf("Unknown data_access_mode value %s; treating as GATEWAY", value);
            return PluginDataAccessMode.GATEWAY;
        }
    }

    private Instant instant(Timestamp timestamp) {
        return timestamp == null ? Instant.now() : timestamp.toInstant();
    }

    private String safeReason(String reason) {
        if (reason == null || reason.isBlank()) {
            return "UNSPECIFIED";
        }
        return truncate(reason, 255);
    }

    private String truncate(String value, int max) {
        return value.length() > max ? value.substring(0, max) : value;
    }

    private ApiException mapSql(SQLException e) {
        LOG.debugf("Plugin data access mode SQL failure state=%s", e.getSQLState());
        if (e.getSQLState() != null && e.getSQLState().startsWith("08")) {
            return new ApiException(503, PluginErrorCode.PLUGIN_DB_CONNECTION_UNAVAILABLE,
                    "Plugin database connection is unavailable");
        }
        return new ApiException(500, PluginErrorCode.PLUGIN_DB_INTERNAL_ERROR,
                "Plugin data access mode update failed");
    }

    private void rollbackQuietly(Connection connection) {
        try {
            connection.rollback();
        } catch (SQLException ignored) {
            // best effort
        }
    }
}
