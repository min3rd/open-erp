package com.vn9melody.openerp.plugin.sdk.data;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.UUID;

/** Result returned by Core after verifying and repairing a restore/drill run (DES-API-S21-001 section 11.2). */
@JsonIgnoreProperties(ignoreUnknown = true)
public record PluginDbRestoreVerification(
        @JsonProperty(PluginDataJson.RESTORE_RUN_ID) UUID restoreRunId,
        @JsonProperty(PluginDataJson.BACKUP_ID) UUID backupId,
        @JsonProperty(PluginDataJson.MODE) PluginDbRestoreMode mode,
        @JsonProperty(PluginDataJson.STATUS) PluginDbRestoreStatus status,
        @JsonProperty(PluginDataJson.CREDENTIAL_REISSUED) boolean credentialReissued,
        @JsonProperty(PluginDataJson.PLUGIN_STATUS) String pluginStatus) {}
