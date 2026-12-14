package com.vn9melody.openerp.modules.plugin.db.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.vn9melody.openerp.modules.plugin.api.PluginResponseKey;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbSettingsStatus;
import java.time.Instant;
import java.util.UUID;

/**
 * Issued connection descriptor returned once to the plugin
 * (DES-API-S21-001 section 4.2 and section 14.2). Contains the one-time
 * password inside {@link PluginDbEndpoint}; the record's default
 * {@code toString()} delegates to {@link SecretString#toString()} so secrets
 * stay redacted in logs.
 */
public record PluginDbConnectionDescriptor(
        @JsonProperty(PluginResponseKey.Json.CONTRACT_VERSION) String contractVersion,
        @JsonProperty(PluginResponseKey.Json.CREDENTIAL_ID) UUID credentialId,
        @JsonProperty(PluginResponseKey.Json.TENANT_ID) UUID tenantId,
        @JsonProperty(PluginResponseKey.Json.PLUGIN_KEY) String pluginKey,
        @JsonProperty(PluginResponseKey.Json.SCHEMA) String schema,
        @JsonProperty(PluginResponseKey.Json.ROLE) String role,
        @JsonProperty(PluginResponseKey.Json.GENERATION) int generation,
        @JsonProperty(PluginResponseKey.Json.SETTINGS_STATUS) PluginDbSettingsStatus settingsStatus,
        @JsonProperty(PluginResponseKey.Json.EXPIRES_AT) Instant expiresAt,
        @JsonProperty(PluginResponseKey.Json.PRIMARY) PluginDbEndpoint primary,
        @JsonProperty(PluginResponseKey.Json.REPLICA) PluginDbEndpoint replica,
        @JsonProperty(PluginResponseKey.Json.SESSION) PluginDbSessionSettings session,
        @JsonProperty(PluginResponseKey.Json.LIMITS) PluginDbLimits limits) {}
