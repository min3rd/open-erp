package com.vn9melody.openerp.plugin.sdk.data;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Instant;
import java.util.UUID;

/**
 * Acknowledgement returned by Core {@code PUT /api/v1/internal/plugin-db/{pluginKey}/health}
 * (DES-API-S21-001 section 12.1).
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record PluginDbHealthRecorded(
        @JsonProperty(PluginDataJson.TENANT_ID) UUID tenantId,
        @JsonProperty(PluginDataJson.PLUGIN_KEY) String pluginKey,
        @JsonProperty(PluginDataJson.STATUS) PluginDbHealthStatus status,
        @JsonProperty(PluginDataJson.REPORTED_AT) Instant reportedAt,
        @JsonProperty(PluginDataJson.STALE_AFTER) Instant staleAfter) {

    public PluginDbHealthSummary toSummary() {
        boolean stale = staleAfter != null && Instant.now().isAfter(staleAfter);
        PluginDbHealthStatus effective = stale ? PluginDbHealthStatus.UNKNOWN : status;
        return new PluginDbHealthSummary(effective, reportedAt, staleAfter, stale);
    }
}
