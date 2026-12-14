package com.vn9melody.openerp.plugin.sdk.data;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Instant;
import java.util.UUID;

/** Result of recording a backup proof (DES-API-S21-001 section 10.3). */
@JsonIgnoreProperties(ignoreUnknown = true)
public record PluginDbBackupCompletion(
        @JsonProperty(PluginDataJson.BACKUP_RUN_ID) UUID backupRunId,
        @JsonProperty(PluginDataJson.BACKUP_ID) UUID backupId,
        @JsonProperty(PluginDataJson.STATUS) PluginDbBackupStatus status,
        @JsonProperty(PluginDataJson.VERIFICATION) String verification,
        @JsonProperty(PluginDataJson.RETENTION_UNTIL) Instant retentionUntil) {}
