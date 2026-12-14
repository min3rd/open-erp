package com.vn9melody.openerp.modules.plugin.db.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.vn9melody.openerp.modules.plugin.api.PluginResponseKey;
import java.time.Instant;
import java.util.UUID;

/**
 * Result of manual rotation (DES-API-S21-001 section 7.1). The old generation
 * stays usable until {@code graceUntil}.
 */
public record PluginDbCredentialRotation(
        @JsonProperty(PluginResponseKey.Json.CREDENTIAL_ID) UUID credentialId,
        @JsonProperty(PluginResponseKey.Json.TENANT_ID) UUID tenantId,
        @JsonProperty(PluginResponseKey.Json.PLUGIN_KEY) String pluginKey,
        @JsonProperty(PluginResponseKey.Json.GENERATION) int generation,
        @JsonProperty(PluginResponseKey.Json.PREVIOUS_CREDENTIAL_ID) UUID previousCredentialId,
        @JsonProperty(PluginResponseKey.Json.EXPIRES_AT) Instant expiresAt,
        @JsonProperty(PluginResponseKey.Json.GRACE_UNTIL) Instant graceUntil) {}
