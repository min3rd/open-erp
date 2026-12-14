package com.vn9melody.openerp.modules.plugin.db.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.vn9melody.openerp.modules.plugin.api.PluginResponseKey;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbCredentialStatus;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbSettingsStatus;
import java.time.Instant;
import java.util.UUID;

/**
 * Masked credential row of the platform list endpoint
 * (DES-API-S21-001 section 6). Never contains password, ciphertext or
 * {@code secret_ref}.
 */
public record PluginDbCredentialListItem(
        @JsonProperty(PluginResponseKey.Json.CREDENTIAL_ID) UUID credentialId,
        @JsonProperty(PluginResponseKey.Json.TENANT_ID) UUID tenantId,
        @JsonProperty(PluginResponseKey.Json.PLUGIN_KEY) String pluginKey,
        @JsonProperty(PluginResponseKey.Json.ROLE) String role,
        @JsonProperty(PluginResponseKey.Json.SCHEMA) String schema,
        @JsonProperty(PluginResponseKey.Json.GENERATION) int generation,
        @JsonProperty(PluginResponseKey.Json.SETTINGS_STATUS) PluginDbSettingsStatus settingsStatus,
        @JsonProperty(PluginResponseKey.Json.STATUS) PluginDbCredentialStatus status,
        @JsonProperty(PluginResponseKey.Json.ISSUED_AT) Instant issuedAt,
        @JsonProperty(PluginResponseKey.Json.EXPIRES_AT) Instant expiresAt,
        @JsonProperty(PluginResponseKey.Json.LAST_USED_AT) Instant lastUsedAt,
        @JsonProperty(PluginResponseKey.Json.REVOKED_AT) Instant revokedAt,
        @JsonProperty(PluginResponseKey.Json.REVOKE_REASON) String revokeReason) {}
