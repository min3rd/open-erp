package com.vn9melody.openerp.plugin.sdk.data;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.UUID;

/** Result of marking a backup run failed (DES-API-S21-001 section 10.4). */
@JsonIgnoreProperties(ignoreUnknown = true)
public record PluginDbBackupFailure(
        @JsonProperty(PluginDataJson.BACKUP_RUN_ID) UUID backupRunId,
        @JsonProperty(PluginDataJson.BACKUP_ID) UUID backupId,
        @JsonProperty(PluginDataJson.STATUS) PluginDbBackupStatus status,
        @JsonProperty(PluginDataJson.ERROR_CODE) String errorCode,
        @JsonProperty(PluginDataJson.RETRYABLE) boolean retryable) {}
