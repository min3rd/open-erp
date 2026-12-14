package com.vn9melody.openerp.modules.plugin.db.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.vn9melody.openerp.modules.plugin.api.PluginResponseKey;
import java.util.UUID;

/**
 * Body of the platform manual revoke endpoint
 * (DES-API-S21-001 section 7.2).
 */
public record PluginDbCredentialRevokeRequest(
        @JsonProperty(PluginResponseKey.Json.REASON) String reason,
        @JsonProperty(PluginResponseKey.Json.CREDENTIAL_ID) UUID credentialId) {}
