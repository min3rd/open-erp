package com.vn9melody.openerp.plugin.sdk.data;

import com.fasterxml.jackson.annotation.JsonProperty;

/** Body of {@code POST /api/v1/internal/plugin-db/{pluginKey}/backup-runs} (DES-API-S21-001 section 10.2). */
public record PluginDbBackupRunRequest(
        @JsonProperty(PluginDataJson.CONTRACT_VERSION) String contractVersion,
        @JsonProperty(PluginDataJson.REASON) String reason) {}
