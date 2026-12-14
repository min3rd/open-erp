package com.vn9melody.openerp.plugin.sdk.data;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Instant;
import java.util.UUID;

/**
 * Restore/drill run descriptor issued by Core
 * {@code POST /api/v1/internal/plugin-db/{pluginKey}/restore-runs}
 * (DES-API-S21-001 section 11.1, M-06). One-time secrets are redacted in
 * {@link #toString()}.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record PluginDbRestoreRunDescriptor(
        @JsonProperty(PluginDataJson.RESTORE_RUN_ID) UUID restoreRunId,
        @JsonProperty(PluginDataJson.BACKUP_ID) UUID backupId,
        @JsonProperty(PluginDataJson.TENANT_ID) UUID tenantId,
        @JsonProperty(PluginDataJson.PLUGIN_KEY) String pluginKey,
        @JsonProperty(PluginDataJson.MODE) PluginDbRestoreMode mode,
        @JsonProperty(PluginDataJson.RESTORE_STRATEGY) PluginDbRestoreStrategy restoreStrategy,
        @JsonProperty(PluginDataJson.TARGET_DATABASE) String targetDatabase,
        @JsonProperty(PluginDataJson.TARGET_SCHEMA) String targetSchema,
        @JsonProperty(PluginDataJson.TARGET_PREPROVISIONED) boolean targetPreprovisioned,
        @JsonProperty(PluginDataJson.ROLE) String role,
        @JsonProperty(PluginDataJson.CONNECTION) PluginDbEndpoint connection,
        @JsonProperty(PluginDataJson.EXPIRES_AT) Instant expiresAt,
        @JsonProperty(PluginDataJson.DECRYPTION_KEY) SecretString decryptionKey,
        @JsonProperty(PluginDataJson.LOCATION_URI) String locationUri,
        @JsonProperty(PluginDataJson.SCHEMA_FINGERPRINT_BEFORE) String schemaFingerprintBefore,
        @JsonProperty(PluginDataJson.DEADLINE_AT) Instant deadlineAt) {

    @Override
    public String toString() {
        return "PluginDbRestoreRunDescriptor[restoreRunId=" + restoreRunId
                + ", backupId=" + backupId
                + ", tenantId=" + tenantId
                + ", pluginKey=" + pluginKey
                + ", mode=" + mode
                + ", restoreStrategy=" + restoreStrategy
                + ", targetDatabase=" + targetDatabase
                + ", targetSchema=" + targetSchema
                + ", role=" + role
                + ", decryptionKey=<redacted>]";
    }
}
