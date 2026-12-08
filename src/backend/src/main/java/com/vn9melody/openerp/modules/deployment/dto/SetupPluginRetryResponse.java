package com.vn9melody.openerp.modules.deployment.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.vn9melody.openerp.core.enums.ResponseKey;

/** DES-API-S20-001 §3.3. */
public record SetupPluginRetryResponse(
    @JsonProperty(ResponseKey.Json.STATE) String state,
    @JsonProperty(ResponseKey.Json.PLUGINS_PENDING) boolean pluginsPending,
    @JsonProperty(ResponseKey.Json.RETRY_AFTER_SECONDS) int retryAfterSeconds
) {
}
