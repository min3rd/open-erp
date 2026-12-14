package com.vn9melody.openerp.modules.plugin.db.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.vn9melody.openerp.modules.plugin.api.PluginResponseKey;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDataAccessMode;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbBackupStatus;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbHealthStatus;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbRestoreTestStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Row of the platform aggregated health list
 * (DES-API-S21-001 section 12.2). Read-only metadata; no secret or connection
 * string.
 */
public record PluginDbHealthStatusItem(
        @JsonProperty(PluginResponseKey.Json.TENANT_ID) UUID tenantId,
        @JsonProperty(PluginResponseKey.Json.PLUGIN_KEY) String pluginKey,
        @JsonProperty(PluginResponseKey.Json.STATUS) PluginDbHealthStatus status,
        @JsonProperty(PluginResponseKey.Json.MODE) PluginDataAccessMode mode,
        @JsonProperty(PluginResponseKey.Json.DB_REACHABLE) Boolean dbReachable,
        @JsonProperty(PluginResponseKey.Json.BACKUP_AGE_HOURS) BigDecimal backupAgeHours,
        @JsonProperty(PluginResponseKey.Json.LAST_BACKUP_STATUS) PluginDbBackupStatus lastBackupStatus,
        @JsonProperty(PluginResponseKey.Json.LAST_RESTORE_DRILL_AT) Instant lastRestoreDrillAt,
        @JsonProperty(PluginResponseKey.Json.RESTORE_DRILL_STATUS) PluginDbRestoreTestStatus restoreDrillStatus,
        @JsonProperty(PluginResponseKey.Json.REPORTED_AT) Instant reportedAt,
        @JsonProperty(PluginResponseKey.Json.STALE_AFTER) Instant staleAfter,
        @JsonProperty(PluginResponseKey.Json.STALE) boolean stale) {}
