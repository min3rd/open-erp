package com.vn9melody.openerp.plugin.sdk.data;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Session settings the plugin must apply when opening a direct connection
 * (DES-API-S21-001 section 4.2, ADR-S21-002 section 2.2).
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record PluginDbSessionSettings(
        @JsonProperty(PluginDataJson.SEARCH_PATH) String searchPath,
        @JsonProperty(PluginDataJson.STATEMENT_TIMEOUT_MS) int statementTimeoutMs,
        @JsonProperty(PluginDataJson.IDLE_IN_TRANSACTION_TIMEOUT_MS) int idleInTransactionTimeoutMs,
        @JsonProperty(PluginDataJson.LOCK_TIMEOUT_MS) int lockTimeoutMs,
        @JsonProperty(PluginDataJson.APPLICATION_NAME) String applicationName) {

    public PluginDbSessionSettings {
        if (statementTimeoutMs < 0 || idleInTransactionTimeoutMs < 0 || lockTimeoutMs < 0) {
            throw new IllegalArgumentException("session timeouts must not be negative");
        }
    }
}
