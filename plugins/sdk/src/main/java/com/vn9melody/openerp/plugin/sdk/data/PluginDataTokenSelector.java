package com.vn9melody.openerp.plugin.sdk.data;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.util.Base64;

/**
 * Distinguishes Core-minted cross-plugin dispatch JWTs from data-plane service
 * tokens so the SDK never reuses a dispatch credential as a plugin-data
 * credential (DES-ARCH-S21-001 0.12 section 16.4.1: dispatch token
 * {@code aud=plugin-dispatch} is control-plane only and must not be replayed on
 * the data plane).
 *
 * <p>The payload is decoded without verification only to select which token to
 * send; Core still verifies the signature, tenant and plugin of whichever token
 * arrives. No token value is logged.</p>
 */
final class PluginDataTokenSelector {

    static final String DISPATCH_AUDIENCE = "plugin-dispatch";
    static final String DISPATCH_SCOPE_CLAIM = "dispatch_scope";

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private PluginDataTokenSelector() {
    }

    /** Returns true when the JWT payload carries the dispatch audience/scope. */
    static boolean isDispatchToken(String token) {
        if (token == null || token.isBlank()) {
            return false;
        }
        String[] parts = token.split("\\.");
        if (parts.length < 2 || parts[1].isBlank()) {
            return false;
        }
        final JsonNode payload;
        try {
            payload = MAPPER.readTree(Base64.getUrlDecoder().decode(parts[1]));
        } catch (IOException | IllegalArgumentException e) {
            return false;
        }
        if (!payload.path(DISPATCH_SCOPE_CLAIM).asText("").isBlank()) {
            return true;
        }
        JsonNode audience = payload.get("aud");
        if (audience == null) {
            return false;
        }
        if (audience.isArray()) {
            for (JsonNode value : audience) {
                if (DISPATCH_AUDIENCE.equals(value.asText())) {
                    return true;
                }
            }
            return false;
        }
        return DISPATCH_AUDIENCE.equals(audience.asText());
    }
}
