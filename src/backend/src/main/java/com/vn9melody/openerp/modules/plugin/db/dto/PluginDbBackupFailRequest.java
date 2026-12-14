package com.vn9melody.openerp.modules.plugin.db.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.vn9melody.openerp.modules.plugin.api.PluginResponseKey;

/**
 * Failure report for a backup run (DES-API-S21-001 section 10.4).
 * {@code errorCode} must be a normalized {@code PLUGIN_DB_*} code.
 */
public record PluginDbBackupFailRequest(
        @JsonProperty(PluginResponseKey.Json.ERROR_CODE) String errorCode,
        @JsonProperty(PluginResponseKey.Json.RETRYABLE) boolean retryable) {}
