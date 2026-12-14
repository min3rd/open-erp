package com.vn9melody.openerp.plugin.sdk.data;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Instant;
import java.util.UUID;

/**
 * Backup run descriptor issued by Core {@code POST /api/v1/internal/plugin-db/{pluginKey}/backup-runs}
 * (DES-API-S21-001 section 10.2). One-time secrets in {@code connection} and
 * {@code storage} are always redacted in {@link #toString()}.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record PluginDbBackupRunDescriptor(
        @JsonProperty(PluginDataJson.BACKUP_RUN_ID) UUID backupRunId,
        @JsonProperty(PluginDataJson.BACKUP_ID) UUID backupId,
        @JsonProperty(PluginDataJson.TENANT_ID) UUID tenantId,
        @JsonProperty(PluginDataJson.PLUGIN_KEY) String pluginKey,
        @JsonProperty(PluginDataJson.SCHEMA) String schema,
        @JsonProperty(PluginDataJson.SCOPE) PluginDbBackupScope scope,
        @JsonProperty(PluginDataJson.FORMAT) PluginDbBackupFormat format,
        @JsonProperty(PluginDataJson.COMPRESSION) PluginDbBackupCompression compression,
        @JsonProperty(PluginDataJson.ENCRYPTION) PluginDbBackupEncryption encryption,
        @JsonProperty(PluginDataJson.KEY_ID) String keyId,
        @JsonProperty(PluginDataJson.PUBLIC_KEY) String publicKey,
        @JsonProperty(PluginDataJson.ROLE) String role,
        @JsonProperty(PluginDataJson.CONNECTION) PluginDbEndpoint connection,
        @JsonProperty(PluginDataJson.STORAGE) PluginDbStorageDescriptor storage,
        @JsonProperty(PluginDataJson.SCHEMA_FINGERPRINT) String schemaFingerprint,
        @JsonProperty(PluginDataJson.DEADLINE_AT) Instant deadlineAt,
        @JsonProperty(PluginDataJson.RETENTION_UNTIL) Instant retentionUntil) {

    @Override
    public String toString() {
        return "PluginDbBackupRunDescriptor[backupRunId=" + backupRunId
                + ", backupId=" + backupId
                + ", tenantId=" + tenantId
                + ", pluginKey=" + pluginKey
                + ", schema=" + schema
                + ", role=" + role
                + ", storage=" + storage
                + ", deadlineAt=" + deadlineAt + "]";
    }
}
