package com.vn9melody.openerp.plugin.sdk.data;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Issued connection descriptor (DES-API-S21-001 sections 4.2 and 14.2).
 *
 * <p>The descriptor intentionally has <strong>no {@code mode} field</strong>:
 * the access mode belongs to the tenant status/health responses
 * (DES-API-S21-001 section 9), not to the credential payload. The record
 * default {@code toString()} delegates to {@link SecretString#toString()}, so
 * passwords stay redacted in logs.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record PluginDbConnectionDescriptor(
        @JsonProperty(PluginDataJson.CONTRACT_VERSION) String contractVersion,
        @JsonProperty(PluginDataJson.CREDENTIAL_ID) UUID credentialId,
        @JsonProperty(PluginDataJson.TENANT_ID) UUID tenantId,
        @JsonProperty(PluginDataJson.PLUGIN_KEY) String pluginKey,
        @JsonProperty(PluginDataJson.SCHEMA) String schema,
        @JsonProperty(PluginDataJson.ROLE) String role,
        @JsonProperty(PluginDataJson.GENERATION) int generation,
        @JsonProperty(PluginDataJson.SETTINGS_STATUS) PluginDbSettingsStatus settingsStatus,
        @JsonProperty(PluginDataJson.EXPIRES_AT) Instant expiresAt,
        @JsonProperty(PluginDataJson.PRIMARY) PluginDbEndpoint primary,
        @JsonProperty(PluginDataJson.REPLICA) PluginDbEndpoint replica,
        @JsonProperty(PluginDataJson.SESSION) PluginDbSessionSettings session,
        @JsonProperty(PluginDataJson.LIMITS) PluginDbLimits limits) {

    private static final Pattern SQL_IDENTIFIER = Pattern.compile("[A-Za-z_][A-Za-z0-9_]{0,62}");

    public PluginDbConnectionDescriptor {
        Objects.requireNonNull(contractVersion, "contractVersion");
        Objects.requireNonNull(credentialId, "credentialId");
        Objects.requireNonNull(tenantId, "tenantId");
        Objects.requireNonNull(pluginKey, "pluginKey");
        Objects.requireNonNull(schema, "schema");
        Objects.requireNonNull(role, "role");
        Objects.requireNonNull(settingsStatus, "settingsStatus");
        Objects.requireNonNull(expiresAt, "expiresAt");
        Objects.requireNonNull(primary, "primary");
        Objects.requireNonNull(session, "session");
        Objects.requireNonNull(limits, "limits");
        if (generation <= 0) {
            throw new IllegalArgumentException("generation must be positive");
        }
        if (!SQL_IDENTIFIER.matcher(schema).matches()) {
            throw new IllegalArgumentException("schema must be a plain SQL identifier");
        }
        if (!SQL_IDENTIFIER.matcher(role).matches()) {
            throw new IllegalArgumentException("role must be a plain SQL identifier");
        }
        if (!role.equals(primary.username())) {
            throw new IllegalArgumentException("role must match primary.username");
        }
        if (replica != null && !role.equals(replica.username())) {
            throw new IllegalArgumentException("role must match replica.username");
        }
    }

    /** True when the credential may no longer be used at {@code now}. */
    public boolean isExpired(Instant now) {
        return !expiresAt.isAfter(now);
    }
}
