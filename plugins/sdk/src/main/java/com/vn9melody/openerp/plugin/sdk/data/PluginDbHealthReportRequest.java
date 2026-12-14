package com.vn9melody.openerp.plugin.sdk.data;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Health report pushed by the plugin runtime to Core
 * {@code PUT /api/v1/internal/plugin-db/{pluginKey}/health}
 * (DES-API-S21-001 section 12.1, AC-S21-11). Tenant identity comes strictly
 * from the authenticated {@code PLUGIN_SERVICE} JWT; never put secrets or PII
 * into this payload.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record PluginDbHealthReportRequest(
        @JsonProperty(PluginDataJson.STATUS) PluginDbHealthStatus status,
        @JsonProperty(PluginDataJson.MODE) PluginDataAccessMode mode,
        @JsonProperty(PluginDataJson.DB_REACHABLE) Boolean dbReachable,
        @JsonProperty(PluginDataJson.POOL_ACTIVE) Integer poolActive,
        @JsonProperty(PluginDataJson.POOL_MAX) Integer poolMax,
        @JsonProperty(PluginDataJson.LAST_QUERY_AT) Instant lastQueryAt,
        @JsonProperty(PluginDataJson.LAST_ERROR_CODE) String lastErrorCode,
        @JsonProperty(PluginDataJson.LAST_BACKUP_ID) UUID lastBackupId,
        @JsonProperty(PluginDataJson.LAST_BACKUP_AT) Instant lastBackupAt,
        @JsonProperty(PluginDataJson.LAST_BACKUP_STATUS) PluginDbBackupStatus lastBackupStatus,
        @JsonProperty(PluginDataJson.BACKUP_AGE_HOURS) BigDecimal backupAgeHours,
        @JsonProperty(PluginDataJson.LAST_RESTORE_DRILL_AT) Instant lastRestoreDrillAt,
        @JsonProperty(PluginDataJson.RESTORE_DRILL_STATUS) PluginDbRestoreTestStatus restoreDrillStatus,
        @JsonProperty(PluginDataJson.SCHEMA_FINGERPRINT) String schemaFingerprint,
        @JsonProperty(PluginDataJson.CHECKED_AT) Instant checkedAt) {}
