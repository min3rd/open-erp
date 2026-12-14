package com.vn9melody.openerp.modules.plugin.db.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.vn9melody.openerp.modules.plugin.api.PluginResponseKey;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbRestoreStatus;
import java.time.Instant;

/**
 * Result reported by the plugin after a restore/drill
 * (DES-API-S21-001 section 11.2). {@code errorCode} must be normalized.
 */
public record PluginDbRestoreResultRequest(
        @JsonProperty(PluginResponseKey.Json.STATUS) PluginDbRestoreStatus status,
        @JsonProperty(PluginResponseKey.Json.RESTORED_AT) Instant restoredAt,
        @JsonProperty(PluginResponseKey.Json.SCHEMA_FINGERPRINT_AFTER) String schemaFingerprintAfter,
        @JsonProperty(PluginResponseKey.Json.TABLE_COUNT) int tableCount,
        @JsonProperty(PluginResponseKey.Json.ERROR_CODE) String errorCode) {}
