package com.vn9melody.openerp.modules.plugin.db.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.vn9melody.openerp.modules.plugin.api.PluginResponseKey;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbConnectionPurpose;

/**
 * Body of {@code POST /api/v1/internal/plugin-db/{pluginKey}/connections}
 * (DES-API-S21-001 section 4.1).
 */
public record PluginDbConnectionIssueRequest(
        @JsonProperty(PluginResponseKey.Json.CONTRACT_VERSION) String contractVersion,
        @JsonProperty(PluginResponseKey.Json.PURPOSE) PluginDbConnectionPurpose purpose) {

    public PluginDbConnectionPurpose purposeOrDefault() {
        return purpose != null ? purpose : PluginDbConnectionPurpose.READ_WRITE;
    }
}
