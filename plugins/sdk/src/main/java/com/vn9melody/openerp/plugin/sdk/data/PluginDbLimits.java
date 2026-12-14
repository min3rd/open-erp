package com.vn9melody.openerp.plugin.sdk.data;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/** Pool/row/read-after-write limits resolved from policy (DES-API-S21-001 section 4.2). */
@JsonIgnoreProperties(ignoreUnknown = true)
public record PluginDbLimits(
        @JsonProperty(PluginDataJson.MAX_POOL_SIZE) int maxPoolSize,
        @JsonProperty(PluginDataJson.MAX_ROWS) int maxRows,
        @JsonProperty(PluginDataJson.READ_AFTER_WRITE_WINDOW_MS) int readAfterWriteWindowMs) {

    public PluginDbLimits {
        if (maxPoolSize <= 0) {
            throw new IllegalArgumentException("max_pool_size must be positive");
        }
        if (maxRows <= 0) {
            throw new IllegalArgumentException("max_rows must be positive");
        }
        if (readAfterWriteWindowMs < 0) {
            throw new IllegalArgumentException("read_after_write_window_ms must not be negative");
        }
    }
}
