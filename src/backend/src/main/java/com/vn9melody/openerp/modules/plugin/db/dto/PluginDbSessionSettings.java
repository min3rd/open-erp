package com.vn9melody.openerp.modules.plugin.db.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.vn9melody.openerp.modules.plugin.api.PluginResponseKey;

/**
 * Session settings the plugin must apply when opening a direct connection
 * (DES-API-S21-001 section 4.2, ADR-S21-002 section 2.2).
 */
public record PluginDbSessionSettings(
        @JsonProperty(PluginResponseKey.Json.SEARCH_PATH) String searchPath,
        @JsonProperty(PluginResponseKey.Json.STATEMENT_TIMEOUT_MS) int statementTimeoutMs,
        @JsonProperty(PluginResponseKey.Json.IDLE_IN_TRANSACTION_TIMEOUT_MS) int idleInTransactionTimeoutMs,
        @JsonProperty(PluginResponseKey.Json.LOCK_TIMEOUT_MS) int lockTimeoutMs,
        @JsonProperty(PluginResponseKey.Json.APPLICATION_NAME) String applicationName) {}
