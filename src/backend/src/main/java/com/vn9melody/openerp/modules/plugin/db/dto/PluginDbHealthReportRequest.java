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
 * Health report pushed by the plugin
 * (DES-API-S21-001 section 12.1). The tenant is taken from the authenticated
 * service token, never from the body, and the payload must not contain
 * secrets or PII.
 */
public record PluginDbHealthReportRequest(
        @JsonProperty(PluginResponseKey.Json.STATUS) PluginDbHealthStatus status,
        @JsonProperty(PluginResponseKey.Json.MODE) PluginDataAccessMode mode,
        @JsonProperty(PluginResponseKey.Json.DB_REACHABLE) Boolean dbReachable,
        @JsonProperty(PluginResponseKey.Json.POOL_ACTIVE) Integer poolActive,
        @JsonProperty(PluginResponseKey.Json.POOL_MAX) Integer poolMax,
        @JsonProperty(PluginResponseKey.Json.LAST_QUERY_AT) Instant lastQueryAt,
        @JsonProperty(PluginResponseKey.Json.LAST_ERROR_CODE) String lastErrorCode,
        @JsonProperty(PluginResponseKey.Json.LAST_BACKUP_ID) UUID lastBackupId,
        @JsonProperty(PluginResponseKey.Json.LAST_BACKUP_AT) Instant lastBackupAt,
        @JsonProperty(PluginResponseKey.Json.LAST_BACKUP_STATUS) PluginDbBackupStatus lastBackupStatus,
        @JsonProperty(PluginResponseKey.Json.BACKUP_AGE_HOURS) BigDecimal backupAgeHours,
        @JsonProperty(PluginResponseKey.Json.LAST_RESTORE_DRILL_AT) Instant lastRestoreDrillAt,
        @JsonProperty(PluginResponseKey.Json.RESTORE_DRILL_STATUS) PluginDbRestoreTestStatus restoreDrillStatus,
        @JsonProperty(PluginResponseKey.Json.SCHEMA_FINGERPRINT) String schemaFingerprint,
        @JsonProperty(PluginResponseKey.Json.CHECKED_AT) Instant checkedAt) {}
