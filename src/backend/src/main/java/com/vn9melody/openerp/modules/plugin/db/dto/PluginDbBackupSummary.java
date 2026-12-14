package com.vn9melody.openerp.modules.plugin.db.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.vn9melody.openerp.modules.plugin.api.PluginResponseKey;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbBackupStatus;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbRestoreTestStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Backup/restore-drill summary embedded in the tenant status response
 * (DES-API-S21-001 section 9, Q13). Contains metadata only: no location,
 * credential or dump.
 */
public record PluginDbBackupSummary(
        @JsonProperty(PluginResponseKey.Json.LAST_BACKUP_ID) UUID lastBackupId,
        @JsonProperty(PluginResponseKey.Json.LAST_BACKUP_AT) Instant lastBackupAt,
        @JsonProperty(PluginResponseKey.Json.LAST_BACKUP_STATUS) PluginDbBackupStatus lastBackupStatus,
        @JsonProperty(PluginResponseKey.Json.BACKUP_AGE_HOURS) BigDecimal backupAgeHours,
        @JsonProperty(PluginResponseKey.Json.LAST_RESTORE_DRILL_AT) Instant lastRestoreDrillAt,
        @JsonProperty(PluginResponseKey.Json.RESTORE_DRILL_STATUS) PluginDbRestoreTestStatus restoreDrillStatus) {}
