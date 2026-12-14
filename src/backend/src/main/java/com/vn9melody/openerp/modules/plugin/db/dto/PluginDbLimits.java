package com.vn9melody.openerp.modules.plugin.db.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.vn9melody.openerp.modules.plugin.api.PluginResponseKey;

/**
 * Pool/row/read-after-write limits resolved from policy
 * (DES-API-S21-001 section 4.2).
 */
public record PluginDbLimits(
        @JsonProperty(PluginResponseKey.Json.MAX_POOL_SIZE) int maxPoolSize,
        @JsonProperty(PluginResponseKey.Json.MAX_ROWS) int maxRows,
        @JsonProperty(PluginResponseKey.Json.READ_AFTER_WRITE_WINDOW_MS) int readAfterWriteWindowMs) {}
