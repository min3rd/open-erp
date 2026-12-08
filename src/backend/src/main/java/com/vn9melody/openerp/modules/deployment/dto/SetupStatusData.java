package com.vn9melody.openerp.modules.deployment.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.vn9melody.openerp.core.enums.ResponseKey;
import java.time.Instant;

/** DES-API-S20-001 §3.1. No secret or full email is exposed. */
public record SetupStatusData(
    @JsonProperty(ResponseKey.Json.MODE) String mode,
    @JsonProperty(ResponseKey.Json.STATE) String state,
    @JsonProperty(ResponseKey.Json.INSTALLED) boolean installed,
    @JsonProperty(ResponseKey.Json.FIRST_RUN_COMPLETED) boolean firstRunCompleted,
    @JsonProperty(ResponseKey.Json.COMPANY_NAME) String companyName,
    @JsonProperty(ResponseKey.Json.COMPANY_SLUG) String companySlug,
    @JsonProperty(ResponseKey.Json.ADMIN_EMAIL_MASKED) String adminEmailMasked,
    @JsonProperty(ResponseKey.Json.APP_VERSION) String appVersion,
    @JsonProperty(ResponseKey.Json.BUNDLE_VERSION) String bundleVersion,
    @JsonProperty(ResponseKey.Json.BUNDLE_DIGEST) String bundleDigest,
    @JsonProperty(ResponseKey.Json.SCHEMA_VERSION) String schemaVersion,
    @JsonProperty(ResponseKey.Json.PLUGINS) PluginSummary plugins,
    @JsonProperty(ResponseKey.Json.SUPPORT_MODE) SupportModeSummary supportMode
) {
    public record PluginSummary(
        @JsonProperty(ResponseKey.Json.TOTAL) long total,
        @JsonProperty(ResponseKey.Json.ACTIVE) long active,
        @JsonProperty(ResponseKey.Json.PENDING) long pending,
        @JsonProperty(ResponseKey.Json.FAILED) long failed
    ) {
    }

    public record SupportModeSummary(
        @JsonProperty(ResponseKey.Json.SUPPORT_MODE_ENABLED) boolean enabled,
        @JsonProperty(ResponseKey.Json.EXPIRES_AT) Instant expiresAt
    ) {
    }
}
