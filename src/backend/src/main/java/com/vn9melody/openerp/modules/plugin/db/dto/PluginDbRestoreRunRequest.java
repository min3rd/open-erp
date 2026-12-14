package com.vn9melody.openerp.modules.plugin.db.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.vn9melody.openerp.modules.plugin.api.PluginResponseKey;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbRestoreMode;
import java.util.UUID;

/**
 * Body of {@code POST /api/v1/internal/plugin-db/{pluginKey}/restore-runs}
 * (DES-API-S21-001 section 11.1).
 */
public record PluginDbRestoreRunRequest(
        @JsonProperty(PluginResponseKey.Json.BACKUP_ID) UUID backupId,
        @JsonProperty(PluginResponseKey.Json.MODE) PluginDbRestoreMode mode,
        @JsonProperty(PluginResponseKey.Json.REASON) String reason) {}
