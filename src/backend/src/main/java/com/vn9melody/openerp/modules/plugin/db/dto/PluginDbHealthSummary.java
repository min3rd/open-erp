package com.vn9melody.openerp.modules.plugin.db.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.vn9melody.openerp.modules.plugin.api.PluginResponseKey;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbHealthStatus;
import java.time.Instant;

/**
 * Q13 additive health object of the tenant status response
 * (DES-API-S21-001 section 9): {@code health.status},
 * {@code health.reported_at}, {@code health.stale_after},
 * {@code health.stale}. Stale or missing reports aggregate to {@code UNKNOWN}.
 */
public record PluginDbHealthSummary(
        @JsonProperty(PluginResponseKey.Json.STATUS) PluginDbHealthStatus status,
        @JsonProperty(PluginResponseKey.Json.REPORTED_AT) Instant reportedAt,
        @JsonProperty(PluginResponseKey.Json.STALE_AFTER) Instant staleAfter,
        @JsonProperty(PluginResponseKey.Json.STALE) boolean stale) {}
