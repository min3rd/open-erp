package com.vn9melody.openerp.modules.deployment.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

/** DES-API-S20-001 §3.6 request body. */
public record SupportSessionRequest(
    @JsonProperty("ttl_seconds") Integer ttlSeconds,
    @JsonProperty("reason") String reason,
    @JsonProperty("operator") String operator
) {
}
