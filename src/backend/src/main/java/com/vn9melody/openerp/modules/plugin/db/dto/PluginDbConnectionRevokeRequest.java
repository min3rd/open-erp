package com.vn9melody.openerp.modules.plugin.db.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.vn9melody.openerp.modules.plugin.api.PluginResponseKey;

/**
 * Body of {@code DELETE /api/v1/internal/plugin-db/{pluginKey}/connections/{credentialId}}
 * (DES-API-S21-001 section 5).
 */
public record PluginDbConnectionRevokeRequest(
        @JsonProperty(PluginResponseKey.Json.REASON) String reason) {}
