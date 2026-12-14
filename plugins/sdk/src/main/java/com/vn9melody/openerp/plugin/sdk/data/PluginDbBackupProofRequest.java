package com.vn9melody.openerp.plugin.sdk.data;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Instant;

/**
 * Backup proof payload sent to Core
 * {@code POST /api/v1/internal/plugin-db/{pluginKey}/backup-runs/{backupRunId}/complete}
 * (DES-API-S21-001 section 10.3).
 */
public record PluginDbBackupProofRequest(
        @JsonProperty(PluginDataJson.ARTIFACT_SHA256) String artifactSha256,
        @JsonProperty(PluginDataJson.MANIFEST_SHA256) String manifestSha256,
        @JsonProperty(PluginDataJson.ARTIFACT_SIZE_BYTES) long artifactSizeBytes,
        @JsonProperty(PluginDataJson.TAKEN_AT) Instant takenAt,
        @JsonProperty(PluginDataJson.SCHEMA_FINGERPRINT) String schemaFingerprint,
        @JsonProperty(PluginDataJson.TABLE_COUNT) int tableCount,
        @JsonProperty(PluginDataJson.TOOL) String tool,
        @JsonProperty(PluginDataJson.TOOL_VERSION) String toolVersion,
        @JsonProperty(PluginDataJson.PG_VERSION) String pgVersion) {}
