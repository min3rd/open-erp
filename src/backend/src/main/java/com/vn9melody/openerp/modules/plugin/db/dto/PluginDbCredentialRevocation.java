package com.vn9melody.openerp.modules.plugin.db.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.vn9melody.openerp.modules.plugin.api.PluginResponseKey;
import java.time.Instant;
import java.util.UUID;

/**
 * Result of revoking a credential, shared by the internal
 * (DES-API-S21-001 section 5) and platform (section 7.2) endpoints.
 */
public record PluginDbCredentialRevocation(
        @JsonProperty(PluginResponseKey.Json.CREDENTIAL_ID) UUID credentialId,
        @JsonProperty(PluginResponseKey.Json.TENANT_ID) UUID tenantId,
        @JsonProperty(PluginResponseKey.Json.PLUGIN_KEY) String pluginKey,
        @JsonProperty(PluginResponseKey.Json.REVOKED_AT) Instant revokedAt,
        @JsonProperty(PluginResponseKey.Json.REVOKE_REASON) String revokeReason) {}
