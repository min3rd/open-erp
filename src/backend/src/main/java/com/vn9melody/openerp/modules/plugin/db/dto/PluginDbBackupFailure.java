package com.vn9melody.openerp.modules.plugin.db.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.vn9melody.openerp.modules.plugin.api.PluginResponseKey;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbBackupStatus;
import java.util.UUID;

/**
 * Result of reporting a failed backup run
 * (DES-API-S21-001 section 10.4). {@code errorCode} is a normalized
 * {@code PLUGIN_DB_*} code; no free text is returned.
 */
public record PluginDbBackupFailure(
        @JsonProperty(PluginResponseKey.Json.BACKUP_RUN_ID) UUID backupRunId,
        @JsonProperty(PluginResponseKey.Json.BACKUP_ID) UUID backupId,
        @JsonProperty(PluginResponseKey.Json.STATUS) PluginDbBackupStatus status,
        @JsonProperty(PluginResponseKey.Json.ERROR_CODE) String errorCode) {}
