package com.vn9melody.openerp.modules.plugin.db.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.vn9melody.openerp.modules.plugin.api.PluginResponseKey;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbBackupCompression;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbBackupEncryption;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbBackupFormat;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbBackupScope;
import java.time.Instant;
import java.util.UUID;

/**
 * Backup run descriptor returned to the plugin
 * (DES-API-S21-001 section 10.2): connection for {@code pbk_*}, storage
 * handoff, fingerprint and deadlines. Contains no dump content.
 */
public record PluginDbBackupRunDescriptor(
        @JsonProperty(PluginResponseKey.Json.BACKUP_RUN_ID) UUID backupRunId,
        @JsonProperty(PluginResponseKey.Json.BACKUP_ID) UUID backupId,
        @JsonProperty(PluginResponseKey.Json.TENANT_ID) UUID tenantId,
        @JsonProperty(PluginResponseKey.Json.PLUGIN_KEY) String pluginKey,
        @JsonProperty(PluginResponseKey.Json.SCHEMA) String schema,
        @JsonProperty(PluginResponseKey.Json.SCOPE) PluginDbBackupScope scope,
        @JsonProperty(PluginResponseKey.Json.FORMAT) PluginDbBackupFormat format,
        @JsonProperty(PluginResponseKey.Json.COMPRESSION) PluginDbBackupCompression compression,
        @JsonProperty(PluginResponseKey.Json.ENCRYPTION) PluginDbBackupEncryption encryption,
        @JsonProperty(PluginResponseKey.Json.KEY_ID) String keyId,
        @JsonProperty(PluginResponseKey.Json.PUBLIC_KEY) String publicKey,
        @JsonProperty(PluginResponseKey.Json.ROLE) String role,
        @JsonProperty(PluginResponseKey.Json.CONNECTION) PluginDbEndpoint connection,
        @JsonProperty(PluginResponseKey.Json.STORAGE) PluginDbStorageDescriptor storage,
        @JsonProperty(PluginResponseKey.Json.SCHEMA_FINGERPRINT) String schemaFingerprint,
        @JsonProperty(PluginResponseKey.Json.DEADLINE_AT) Instant deadlineAt,
        @JsonProperty(PluginResponseKey.Json.RETENTION_UNTIL) Instant retentionUntil) {}
