package com.vn9melody.openerp.plugin.sdk.data;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.UUID;

/** Body of {@code POST /api/v1/internal/plugin-db/{pluginKey}/restore-runs} (DES-API-S21-001 section 11.1). */
public record PluginDbRestoreRunRequest(
        @JsonProperty(PluginDataJson.BACKUP_ID) UUID backupId,
        @JsonProperty(PluginDataJson.MODE) PluginDbRestoreMode mode,
        @JsonProperty(PluginDataJson.REASON) String reason) {}
