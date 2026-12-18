package com.vn9melody.openerp.core.module.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.vn9melody.openerp.core.enums.ResponseKey;

/** Short-lived PUBLIC_SURFACE session issued to anonymous module clients. */
public record PublicSessionDto(
        @JsonProperty(ResponseKey.Json.TOKEN) String token,
        @JsonProperty(ResponseKey.Json.TOKEN_TYPE) String tokenType,
        @JsonProperty(ResponseKey.Json.EXPIRES_IN_SECONDS) long expiresInSeconds,
        @JsonProperty(ResponseKey.Json.MODULE_KEY) String moduleKey,
        @JsonProperty(ResponseKey.Json.SCOPE_REF) String scopeRef) {
}
