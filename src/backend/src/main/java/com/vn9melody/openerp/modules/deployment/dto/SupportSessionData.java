package com.vn9melody.openerp.modules.deployment.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.vn9melody.openerp.core.enums.ResponseKey;
import java.time.Instant;

/** DES-API-S20-001 §3.6. */
public record SupportSessionData(
    @JsonProperty(ResponseKey.Json.SUPPORT_SESSION_ID) String sessionId,
    @JsonProperty(ResponseKey.Json.ENABLED_BY) String enabledBy,
    @JsonProperty(ResponseKey.Json.REASON) String reason,
    @JsonProperty(ResponseKey.Json.EXPIRES_AT) Instant expiresAt,
    @JsonProperty(ResponseKey.Json.SUPPORT_SESSION_STATE) String state
) {
}
