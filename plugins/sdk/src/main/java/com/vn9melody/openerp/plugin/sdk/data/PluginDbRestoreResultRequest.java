package com.vn9melody.openerp.plugin.sdk.data;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Instant;

/**
 * Restore completion payload sent to Core
 * {@code POST /api/v1/internal/plugin-db/{pluginKey}/restore-runs/{restoreRunId}/complete}
 * (DES-API-S21-001 section 11.2).
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record PluginDbRestoreResultRequest(
        @JsonProperty(PluginDataJson.STATUS) PluginDbRestoreStatus status,
        @JsonProperty(PluginDataJson.RESTORED_AT) Instant restoredAt,
        @JsonProperty(PluginDataJson.SCHEMA_FINGERPRINT_AFTER) String schemaFingerprintAfter,
        @JsonProperty(PluginDataJson.TABLE_COUNT) int tableCount,
        @JsonProperty(PluginDataJson.ERROR_CODE) String errorCode) {}
