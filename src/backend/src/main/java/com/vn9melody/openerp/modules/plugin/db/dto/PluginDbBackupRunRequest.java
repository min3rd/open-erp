package com.vn9melody.openerp.modules.plugin.db.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.vn9melody.openerp.modules.plugin.api.PluginResponseKey;

/**
 * Body of {@code POST /api/v1/internal/plugin-db/{pluginKey}/backup-runs}
 * (DES-API-S21-001 section 10.2).
 */
public record PluginDbBackupRunRequest(
        @JsonProperty(PluginResponseKey.Json.CONTRACT_VERSION) String contractVersion,
        @JsonProperty(PluginResponseKey.Json.REASON) String reason) {}
