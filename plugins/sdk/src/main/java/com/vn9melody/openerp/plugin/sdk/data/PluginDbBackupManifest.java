package com.vn9melody.openerp.plugin.sdk.data;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Backup manifest JSON sidecar ({@code manifest.json}) uploaded alongside
 * {@code backup.dump} (DES-DB-S21-001 section 11.1, D-19 TOC filter).
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record PluginDbBackupManifest(
        @JsonProperty(PluginDataJson.CONTRACT_VERSION) String contractVersion,
        @JsonProperty(PluginDataJson.BACKUP_ID) UUID backupId,
        @JsonProperty(PluginDataJson.TENANT_ID) UUID tenantId,
        @JsonProperty(PluginDataJson.PLUGIN_KEY) String pluginKey,
        @JsonProperty(PluginDataJson.SCHEMA) String schema,
        @JsonProperty(PluginDataJson.FORMAT) PluginDbBackupFormat format,
        @JsonProperty(PluginDataJson.COMPRESSION) PluginDbBackupCompression compression,
        @JsonProperty(PluginDataJson.ENCRYPTION) PluginDbBackupEncryption encryption,
        @JsonProperty(PluginDataJson.KEY_ID) String keyId,
        @JsonProperty(PluginDataJson.TAKEN_AT) Instant takenAt,
        @JsonProperty(PluginDataJson.SCHEMA_FINGERPRINT) String schemaFingerprint,
        @JsonProperty(PluginDataJson.ARTIFACT_SHA256) String artifactSha256,
        @JsonProperty(PluginDataJson.ARTIFACT_SIZE_BYTES) long artifactSizeBytes,
        @JsonProperty(PluginDataJson.TABLE_COUNT) int tableCount,
        @JsonProperty(PluginDataJson.TOOL) String tool,
        @JsonProperty(PluginDataJson.TOOL_VERSION) String toolVersion,
        @JsonProperty(PluginDataJson.PG_VERSION) String pgVersion,
        @JsonProperty(PluginDataJson.TOC_FILTERED) boolean tocFiltered,
        @JsonProperty(PluginDataJson.EXCLUDED_CONTRACT_VIEWS) List<String> excludedContractViews) {}
