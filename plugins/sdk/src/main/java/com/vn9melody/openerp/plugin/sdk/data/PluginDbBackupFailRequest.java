package com.vn9melody.openerp.plugin.sdk.data;

import com.fasterxml.jackson.annotation.JsonProperty;

/** Body of {@code POST /api/v1/internal/plugin-db/{pluginKey}/backup-runs/{backupRunId}/fail} (DES-API-S21-001 section 10.4). */
public record PluginDbBackupFailRequest(
        @JsonProperty(PluginDataJson.ERROR_CODE) String errorCode,
        @JsonProperty(PluginDataJson.RETRYABLE) boolean retryable) {}
