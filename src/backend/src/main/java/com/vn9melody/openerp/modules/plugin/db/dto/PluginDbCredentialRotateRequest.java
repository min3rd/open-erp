package com.vn9melody.openerp.modules.plugin.db.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.vn9melody.openerp.modules.plugin.api.PluginResponseKey;

/**
 * Body of the platform manual rotation endpoint
 * (DES-API-S21-001 section 7.1).
 */
public record PluginDbCredentialRotateRequest(
        @JsonProperty(PluginResponseKey.Json.REASON) String reason) {}
