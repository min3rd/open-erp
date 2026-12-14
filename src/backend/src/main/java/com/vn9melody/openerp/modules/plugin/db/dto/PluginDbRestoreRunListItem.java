package com.vn9melody.openerp.modules.plugin.db.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.vn9melody.openerp.modules.plugin.api.PluginResponseKey;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbRestoreMode;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbRestoreStatus;
import java.time.Instant;
import java.util.UUID;

/**
 * Restore/drill run row of the platform list endpoint
 * (DES-API-S21-001 section 12.3). No key, secret or target credential.
 */
public record PluginDbRestoreRunListItem(
        @JsonProperty(PluginResponseKey.Json.RESTORE_RUN_ID) UUID restoreRunId,
        @JsonProperty(PluginResponseKey.Json.BACKUP_ID) UUID backupId,
        @JsonProperty(PluginResponseKey.Json.TENANT_ID) UUID tenantId,
        @JsonProperty(PluginResponseKey.Json.MODE) PluginDbRestoreMode mode,
        @JsonProperty(PluginResponseKey.Json.STATUS) PluginDbRestoreStatus status,
        @JsonProperty(PluginResponseKey.Json.REQUESTED_AT) Instant requestedAt,
        @JsonProperty(PluginResponseKey.Json.FINISHED_AT) Instant finishedAt,
        @JsonProperty(PluginResponseKey.Json.ERROR_CODE) String errorCode) {}
