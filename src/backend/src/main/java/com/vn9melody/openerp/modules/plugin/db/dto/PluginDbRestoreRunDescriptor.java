package com.vn9melody.openerp.modules.plugin.db.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.vn9melody.openerp.modules.plugin.api.PluginResponseKey;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbRestoreMode;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbRestoreStrategy;
import java.time.Instant;
import java.util.UUID;

/**
 * Restore/drill run descriptor returned to the plugin
 * (DES-API-S21-001 section 11.1, M-06). The target database/schema must be
 * pre-provisioned; {@code decryptionKey} and
 * {@code connection.password} are one-time secrets.
 */
public record PluginDbRestoreRunDescriptor(
        @JsonProperty(PluginResponseKey.Json.RESTORE_RUN_ID) UUID restoreRunId,
        @JsonProperty(PluginResponseKey.Json.BACKUP_ID) UUID backupId,
        @JsonProperty(PluginResponseKey.Json.TENANT_ID) UUID tenantId,
        @JsonProperty(PluginResponseKey.Json.PLUGIN_KEY) String pluginKey,
        @JsonProperty(PluginResponseKey.Json.MODE) PluginDbRestoreMode mode,
        @JsonProperty(PluginResponseKey.Json.RESTORE_STRATEGY) PluginDbRestoreStrategy restoreStrategy,
        @JsonProperty(PluginResponseKey.Json.TARGET_DATABASE) String targetDatabase,
        @JsonProperty(PluginResponseKey.Json.TARGET_SCHEMA) String targetSchema,
        @JsonProperty(PluginResponseKey.Json.TARGET_PREPROVISIONED) boolean targetPreprovisioned,
        @JsonProperty(PluginResponseKey.Json.ROLE) String role,
        @JsonProperty(PluginResponseKey.Json.CONNECTION) PluginDbEndpoint connection,
        @JsonProperty(PluginResponseKey.Json.EXPIRES_AT) Instant expiresAt,
        @JsonProperty(PluginResponseKey.Json.DECRYPTION_KEY) SecretString decryptionKey,
        @JsonProperty(PluginResponseKey.Json.LOCATION_URI) String locationUri,
        @JsonProperty(PluginResponseKey.Json.SCHEMA_FINGERPRINT_BEFORE) String schemaFingerprintBefore,
        @JsonProperty(PluginResponseKey.Json.DEADLINE_AT) Instant deadlineAt) {}
