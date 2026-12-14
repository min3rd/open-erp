package com.vn9melody.openerp.modules.plugin.db.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.vn9melody.openerp.modules.plugin.api.PluginResponseKey;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDataAccessMode;
import java.time.Instant;
import java.util.UUID;

/**
 * Result of changing {@code data_access_mode}
 * (DES-API-S21-001 section 8).
 */
public record PluginDbDataAccessModeUpdate(
        @JsonProperty(PluginResponseKey.Json.TENANT_ID) UUID tenantId,
        @JsonProperty(PluginResponseKey.Json.PLUGIN_KEY) String pluginKey,
        @JsonProperty(PluginResponseKey.Json.MODE) PluginDataAccessMode mode,
        @JsonProperty(PluginResponseKey.Json.PREVIOUS_MODE) PluginDataAccessMode previousMode,
        @JsonProperty(PluginResponseKey.Json.UPDATED_AT) Instant updatedAt,
        @JsonProperty(PluginResponseKey.Json.UPDATED_BY) String updatedBy) {}
