package com.vn9melody.openerp.modules.iam.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * ADR-S13-009 D5 — additive fields for rotating refresh tokens:
 * {@code refresh_token}, {@code refresh_expires_in} (seconds left until the
 * session absolute deadline) and {@code session_id}. Legacy fields stay first.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record RefreshTokenResponse(
    @JsonProperty("access_token") String accessToken,
    @JsonProperty("expires_in") Integer expiresIn,
    @JsonProperty("refresh_token") String refreshToken,
    @JsonProperty("refresh_expires_in") Integer refreshExpiresIn,
    @JsonProperty("session_id") String sessionId
) {
    public RefreshTokenResponse(String accessToken, Integer expiresIn) {
        this(accessToken, expiresIn, null, null, null);
    }
}
