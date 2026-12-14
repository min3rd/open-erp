package com.vn9melody.openerp.modules.plugin.db.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.vn9melody.openerp.modules.plugin.api.PluginResponseKey;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbHealthStatus;
import java.time.Instant;
import java.util.UUID;

/**
 * Acknowledgement of a health report
 * (DES-API-S21-001 section 12.1). Tenant comes from the authenticated service
 * token; a report for tenant A can never write tenant B.
 */
public record PluginDbHealthRecorded(
        @JsonProperty(PluginResponseKey.Json.TENANT_ID) UUID tenantId,
        @JsonProperty(PluginResponseKey.Json.PLUGIN_KEY) String pluginKey,
        @JsonProperty(PluginResponseKey.Json.STATUS) PluginDbHealthStatus status,
        @JsonProperty(PluginResponseKey.Json.REPORTED_AT) Instant reportedAt,
        @JsonProperty(PluginResponseKey.Json.STALE_AFTER) Instant staleAfter) {}
