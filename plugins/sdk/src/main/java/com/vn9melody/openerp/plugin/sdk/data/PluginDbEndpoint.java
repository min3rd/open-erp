package com.vn9melody.openerp.plugin.sdk.data;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.Objects;

/**
 * Primary or replica PostgreSQL endpoint of a connection descriptor
 * (DES-API-S21-001 section 4.2). {@code password} is a one-time secret and is
 * redacted from every string representation.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record PluginDbEndpoint(
        @JsonProperty(PluginDataJson.HOST) String host,
        @JsonProperty(PluginDataJson.PORT) int port,
        @JsonProperty(PluginDataJson.DATABASE) String database,
        @JsonProperty(PluginDataJson.SSLMODE) String sslmode,
        @JsonProperty(PluginDataJson.USERNAME) String username,
        @JsonProperty(PluginDataJson.PASSWORD) SecretString password,
        @JsonProperty(PluginDataJson.OPTIONS) String options) {

    public PluginDbEndpoint {
        Objects.requireNonNull(host, "host");
        Objects.requireNonNull(database, "database");
        Objects.requireNonNull(username, "username");
        Objects.requireNonNull(password, "password");
        if (port <= 0 || port > 65535) {
            throw new IllegalArgumentException("port must be between 1 and 65535");
        }
    }
}
