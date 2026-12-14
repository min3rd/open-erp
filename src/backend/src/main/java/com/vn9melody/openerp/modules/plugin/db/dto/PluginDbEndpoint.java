package com.vn9melody.openerp.modules.plugin.db.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.vn9melody.openerp.modules.plugin.api.PluginResponseKey;

/**
 * Primary or replica PostgreSQL endpoint of a connection descriptor
 * (DES-API-S21-001 section 4.2). {@code password} is a one-time secret and is
 * redacted from every string representation.
 */
public record PluginDbEndpoint(
        @JsonProperty(PluginResponseKey.Json.HOST) String host,
        @JsonProperty(PluginResponseKey.Json.PORT) int port,
        @JsonProperty(PluginResponseKey.Json.DATABASE) String database,
        @JsonProperty(PluginResponseKey.Json.SSLMODE) String sslmode,
        @JsonProperty(PluginResponseKey.Json.USERNAME) String username,
        @JsonProperty(PluginResponseKey.Json.PASSWORD) SecretString password,
        @JsonProperty(PluginResponseKey.Json.OPTIONS) String options) {}
