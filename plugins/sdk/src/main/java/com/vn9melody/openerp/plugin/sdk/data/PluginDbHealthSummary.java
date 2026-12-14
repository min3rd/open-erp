package com.vn9melody.openerp.plugin.sdk.data;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Duration;
import java.time.Instant;

/**
 * Q13 health object of the tenant status response (DES-API-S21-001 section 9):
 * {@code health.status}, {@code health.reported_at},
 * {@code health.stale_after}, {@code health.stale}. Health is never exposed as
 * a bare scalar string.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record PluginDbHealthSummary(
        @JsonProperty(PluginDataJson.STATUS) PluginDbHealthStatus status,
        @JsonProperty(PluginDataJson.REPORTED_AT) Instant reportedAt,
        @JsonProperty(PluginDataJson.STALE_AFTER) Instant staleAfter,
        @JsonProperty(PluginDataJson.STALE) boolean stale) {

    public PluginDbHealthSummary {
        if (status == null) {
            status = PluginDbHealthStatus.UNKNOWN;
        }
        Instant now = Instant.now();
        if (reportedAt == null) {
            reportedAt = now;
        }
        if (staleAfter == null) {
            staleAfter = reportedAt.plus(Duration.ofSeconds(180));
        }
    }

    public static PluginDbHealthSummary unknown(int staleAfterSeconds) {
        Instant now = Instant.now();
        return new PluginDbHealthSummary(PluginDbHealthStatus.UNKNOWN, now,
                now.plusSeconds(Math.max(1, staleAfterSeconds)), false);
    }
}
