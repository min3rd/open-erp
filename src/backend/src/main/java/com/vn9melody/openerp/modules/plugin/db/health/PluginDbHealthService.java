package com.vn9melody.openerp.modules.plugin.db.health;

import com.vn9melody.openerp.core.api.ApiException;
import com.vn9melody.openerp.modules.plugin.api.PluginErrorCode;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDataAccessMode;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbBackupStatus;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbCredentialAction;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbHealthStatus;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbRestoreTestStatus;
import com.vn9melody.openerp.modules.plugin.db.backup.PluginDbControlSupport;
import com.vn9melody.openerp.modules.plugin.db.dto.PluginDbHealthRecorded;
import com.vn9melody.openerp.modules.plugin.db.dto.PluginDbHealthReportRequest;
import com.vn9melody.openerp.modules.plugin.db.dto.PluginDbHealthStatusItem;
import com.vn9melody.openerp.modules.plugin.db.dto.PluginDbHealthSummary;
import com.vn9melody.openerp.modules.plugin.db.metrics.PluginDbMetrics;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * Plugin DB health aggregation (DES-DB-S21-001 0.8 section 3.10 and 11.5;
 * DES-ARCH-S21-001 0.8 section 9.1; DES-API-S21-001 0.8 section 12; Q13).
 *
 * <p>Plugins push reports on their authenticated service token; the tenant is
 * always the token tenant, never a body field. Core upserts the latest report,
 * computes staleness (default 180s) and never reports {@code UP} for a missing
 * or stale report. Plugin DB failures therefore cannot make Core readiness
 * DOWN.</p>
 */
@ApplicationScoped
public class PluginDbHealthService {

    private static final long MAX_REPORT_AGE_SECONDS = 600;

    @Inject
    PluginDbControlSupport support;

    @Inject
    PluginDbMetrics metrics;

    public record HealthPage(List<PluginDbHealthStatusItem> items, int page, int size,
                             long totalItems) {}

    /** Upserts the authenticated plugin's latest health report. */
    public PluginDbHealthRecorded push(UUID tenantId, String pluginKey,
                                       PluginDbHealthReportRequest request, String actor) {
        support.requireTenantAndPlugin(tenantId, pluginKey);
        if (request == null || request.status() == null || request.mode() == null) {
            throw new ApiException(400, PluginErrorCode.PLUGIN_DB_HEALTH_REQUEST_INVALID,
                    "Health status and mode are required", Map.of("field", "status"));
        }
        if (request.poolActive() != null && request.poolActive() < 0
                || request.poolMax() != null && request.poolMax() < 0) {
            throw new ApiException(400, PluginErrorCode.PLUGIN_DB_HEALTH_REQUEST_INVALID,
                    "Pool counters must be non-negative", Map.of("field", "pool_active"));
        }
        Instant now = Instant.now();
        if (request.checkedAt() != null) {
            if (request.checkedAt().isBefore(now.minusSeconds(MAX_REPORT_AGE_SECONDS))
                    || request.checkedAt().isAfter(now.plusSeconds(60))) {
                throw new ApiException(409, PluginErrorCode.PLUGIN_DB_HEALTH_STALE_REPORT,
                        "Health report is stale or in the future", Map.of(
                                "checked_at", request.checkedAt().toString()));
            }
        }
        String auditActor = support.actor(actor);
        long staleSeconds = support.healthStaleSeconds();
        try (Connection connection = support.openAppConnection()) {
            connection.setAutoCommit(false);
            try {
                support.applyTenant(connection, tenantId);
                support.assertPluginActive(connection, tenantId, pluginKey);
                try (PreparedStatement statement = connection.prepareStatement("""
                        INSERT INTO core_meta.plugin_db_health
                            (tenant_id, plugin_key, status, mode, db_reachable, pool_active,
                             pool_max, last_query_at, last_error_code, last_backup_id,
                             last_backup_at, last_backup_status, backup_age_hours,
                             last_restore_drill_at, restore_drill_status, schema_fingerprint,
                             source, reported_at, stale_after, trace_id)
                        VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 'PLUGIN',
                                now(), now() + make_interval(secs => ?), ?)
                        ON CONFLICT (tenant_id, plugin_key) DO UPDATE
                           SET status = EXCLUDED.status,
                               mode = EXCLUDED.mode,
                               db_reachable = EXCLUDED.db_reachable,
                               pool_active = EXCLUDED.pool_active,
                               pool_max = EXCLUDED.pool_max,
                               last_query_at = EXCLUDED.last_query_at,
                               last_error_code = EXCLUDED.last_error_code,
                               last_backup_id = EXCLUDED.last_backup_id,
                               last_backup_at = EXCLUDED.last_backup_at,
                               last_backup_status = EXCLUDED.last_backup_status,
                               backup_age_hours = EXCLUDED.backup_age_hours,
                               last_restore_drill_at = EXCLUDED.last_restore_drill_at,
                               restore_drill_status = EXCLUDED.restore_drill_status,
                               schema_fingerprint = EXCLUDED.schema_fingerprint,
                               source = 'PLUGIN',
                               reported_at = now(),
                               stale_after = now() + make_interval(secs => ?),
                               trace_id = EXCLUDED.trace_id
                        """)) {
                    statement.setObject(1, tenantId);
                    statement.setString(2, pluginKey);
                    statement.setString(3, request.status().name());
                    statement.setString(4, request.mode().name());
                    setBoolean(statement, 5, request.dbReachable());
                    setInteger(statement, 6, request.poolActive());
                    setInteger(statement, 7, request.poolMax());
                    setTimestamp(statement, 8, request.lastQueryAt());
                    statement.setString(9, support.safeCode(request.lastErrorCode(), null));
                    statement.setObject(10, request.lastBackupId());
                    setTimestamp(statement, 11, request.lastBackupAt());
                    statement.setString(12, request.lastBackupStatus() == null ? null
                            : request.lastBackupStatus().name());
                    if (request.backupAgeHours() == null) {
                        statement.setNull(13, java.sql.Types.NUMERIC);
                    } else {
                        statement.setBigDecimal(13, request.backupAgeHours());
                    }
                    setTimestamp(statement, 14, request.lastRestoreDrillAt());
                    statement.setString(15, request.restoreDrillStatus() == null ? null
                            : request.restoreDrillStatus().name());
                    statement.setString(16, request.schemaFingerprint());
                    statement.setInt(17, (int) staleSeconds);
                    statement.setString(18, null);
                    statement.setInt(19, (int) staleSeconds);
                    statement.executeUpdate();
                }
                Instant reportedAt = now;
                Instant staleAfter = now.plusSeconds(staleSeconds);
                support.audit(connection, tenantId, pluginKey,
                        PluginDbCredentialAction.HEALTH_REPORT.name(), auditActor, null,
                        support.map("status", request.status().name(),
                                "mode", request.mode().name(),
                                "source", "PLUGIN",
                                "stale_after", staleAfter.toString()));
                connection.commit();
                if (metrics != null) {
                    metrics.recordHealthReport(pluginKey, request.status().name());
                }
                return new PluginDbHealthRecorded(tenantId, pluginKey, request.status(),
                        reportedAt, staleAfter);
            } catch (SQLException e) {
                support.rollbackQuietly(connection);
                throw support.mapSql(e);
            } catch (ApiException e) {
                support.rollbackQuietly(connection);
                throw e;
            } catch (RuntimeException e) {
                support.rollbackQuietly(connection);
                throw e;
            }
        } catch (SQLException e) {
            throw new ApiException(503, PluginErrorCode.PLUGIN_DB_CONNECTION_UNAVAILABLE,
                    "Plugin database connection is unavailable");
        }
    }

    /** Aggregated health for one (tenant, plugin); missing/stale -> UNKNOWN. */
    public PluginDbHealthSummary aggregate(UUID tenantId, String pluginKey) {
        support.requireTenantAndPlugin(tenantId, pluginKey);
        try (Connection connection = support.openAppConnection()) {
            connection.setAutoCommit(false);
            support.applyTenant(connection, tenantId);
            try (PreparedStatement statement = connection.prepareStatement("""
                    SELECT status, reported_at, stale_after
                      FROM core_meta.plugin_db_health
                     WHERE tenant_id = ? AND plugin_key = ?
                    """)) {
                statement.setObject(1, tenantId);
                statement.setString(2, pluginKey);
                try (ResultSet rows = statement.executeQuery()) {
                    PluginDbHealthSummary summary;
                    if (!rows.next()) {
                        summary = new PluginDbHealthSummary(PluginDbHealthStatus.UNKNOWN, null,
                                null, true);
                    } else {
                        PluginDbHealthStatus raw = PluginDbHealthStatus.valueOf(rows.getString(1));
                        Instant reportedAt = support.instant(rows.getTimestamp(2));
                        Instant staleAfter = support.instant(rows.getTimestamp(3));
                        boolean stale = staleAfter == null || !staleAfter.isAfter(Instant.now());
                        summary = new PluginDbHealthSummary(
                                stale ? PluginDbHealthStatus.UNKNOWN : raw,
                                reportedAt, staleAfter, stale);
                    }
                    connection.commit();
                    if (summary.stale() && metrics != null) {
                        metrics.recordHealthStale(pluginKey);
                    }
                    return summary;
                }
            }
        } catch (SQLException e) {
            throw new ApiException(503, PluginErrorCode.PLUGIN_DB_CONNECTION_UNAVAILABLE,
                    "Plugin database connection is unavailable");
        }
    }

    /** Platform aggregated list with effective status/staleness filters. */
    public HealthPage list(UUID tenantId, String pluginKey, String status, Boolean stale,
                           int page, int size, String sort) {
        support.requireTenantAndPlugin(tenantId, pluginKey);
        if (page < 0 || size <= 0 || size > 200) {
            throw new ApiException(400, PluginErrorCode.PLUGIN_DB_REQUEST_INVALID,
                    "page must be >= 0 and size must be between 1 and 200");
        }
        String statusFilter = normalizeStatus(status);
        String order = orderBy(sort);
        try (Connection connection = support.openAppConnection()) {
            connection.setAutoCommit(false);
            support.applyTenant(connection, tenantId);
            String where = " WHERE tenant_id = ? AND plugin_key = ?"
                    + (statusFilter != null
                    ? " AND (CASE WHEN now() > stale_after THEN 'UNKNOWN' ELSE status END) = ?"
                    : "")
                    + (stale != null
                    ? " AND (now() > stale_after) = ?" : "");
            long total;
            try (PreparedStatement statement = connection.prepareStatement(
                    "SELECT count(*) FROM core_meta.plugin_db_health" + where)) {
                bindFilters(statement, tenantId, pluginKey, statusFilter, stale);
                try (ResultSet rows = statement.executeQuery()) {
                    rows.next();
                    total = rows.getLong(1);
                }
            }
            List<PluginDbHealthStatusItem> items = new ArrayList<>();
            try (PreparedStatement statement = connection.prepareStatement("""
                    SELECT tenant_id, plugin_key,
                           CASE WHEN now() > stale_after THEN 'UNKNOWN' ELSE status END,
                           mode, db_reachable, backup_age_hours, last_backup_status,
                           last_restore_drill_at, restore_drill_status, reported_at,
                           stale_after, (now() > stale_after)
                      FROM core_meta.plugin_db_health
                    """ + where + " ORDER BY " + order + " LIMIT ? OFFSET ?")) {
                int index = bindFilters(statement, tenantId, pluginKey, statusFilter, stale);
                statement.setInt(index++, size);
                statement.setLong(index, (long) page * size);
                try (ResultSet rows = statement.executeQuery()) {
                    while (rows.next()) {
                        items.add(new PluginDbHealthStatusItem(
                                (UUID) rows.getObject(1), rows.getString(2),
                                PluginDbHealthStatus.valueOf(rows.getString(3)),
                                PluginDataAccessMode.valueOf(rows.getString(4)),
                                (Boolean) rows.getObject(5), rows.getBigDecimal(6),
                                support.enumOrNull(PluginDbBackupStatus.class, rows.getString(7)),
                                support.instant(rows.getTimestamp(8)),
                                support.enumOrNull(PluginDbRestoreTestStatus.class,
                                        rows.getString(9)),
                                support.instant(rows.getTimestamp(10)),
                                support.instant(rows.getTimestamp(11)),
                                rows.getBoolean(12)));
                    }
                }
            }
            connection.commit();
            if (metrics != null) {
                for (PluginDbHealthStatusItem item : items) {
                    if (item.stale()) {
                        metrics.recordHealthStale(pluginKey);
                    }
                }
            }
            return new HealthPage(items, page, size, total);
        } catch (SQLException e) {
            throw new ApiException(503, PluginErrorCode.PLUGIN_DB_CONNECTION_UNAVAILABLE,
                    "Plugin database connection is unavailable");
        }
    }

    private int bindFilters(PreparedStatement statement, UUID tenantId, String pluginKey,
                            String status, Boolean stale) throws SQLException {
        int index = 1;
        statement.setObject(index++, tenantId);
        statement.setString(index++, pluginKey);
        if (status != null) {
            statement.setString(index++, status);
        }
        if (stale != null) {
            statement.setBoolean(index++, stale);
        }
        return index;
    }

    private void setBoolean(PreparedStatement statement, int index, Boolean value)
            throws SQLException {
        if (value == null) {
            statement.setNull(index, java.sql.Types.BOOLEAN);
        } else {
            statement.setBoolean(index, value);
        }
    }

    private void setInteger(PreparedStatement statement, int index, Integer value)
            throws SQLException {
        if (value == null) {
            statement.setNull(index, java.sql.Types.INTEGER);
        } else {
            statement.setInt(index, value);
        }
    }

    private void setTimestamp(PreparedStatement statement, int index, Instant value)
            throws SQLException {
        if (value == null) {
            statement.setNull(index, java.sql.Types.TIMESTAMP);
        } else {
            statement.setTimestamp(index, Timestamp.from(value));
        }
    }

    private String normalizeStatus(String status) {
        if (status == null || status.isBlank()) {
            return null;
        }
        try {
            return PluginDbHealthStatus.valueOf(status.trim().toUpperCase(Locale.ROOT)).name();
        } catch (IllegalArgumentException e) {
            throw new ApiException(400, PluginErrorCode.PLUGIN_DB_REQUEST_INVALID,
                    "Health status filter is invalid");
        }
    }

    private String orderBy(String sort) {
        if (sort == null || sort.isBlank()) {
            return "reported_at DESC";
        }
        String[] parts = sort.split(",");
        String column = parts[0].trim().toLowerCase(Locale.ROOT);
        String direction = parts.length > 1 && "asc".equalsIgnoreCase(parts[1].trim())
                ? "ASC" : "DESC";
        return switch (column) {
            case "reported_at" -> "reported_at " + direction;
            case "status" -> "status " + direction;
            case "tenant_id" -> "tenant_id " + direction;
            default -> throw new ApiException(400, PluginErrorCode.PLUGIN_DB_REQUEST_INVALID,
                    "Health sort field is invalid");
        };
    }
}
