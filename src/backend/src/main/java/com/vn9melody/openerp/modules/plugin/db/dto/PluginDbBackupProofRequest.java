package com.vn9melody.openerp.modules.plugin.db.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.vn9melody.openerp.modules.plugin.api.PluginResponseKey;
import java.time.Instant;

/**
 * Proof reported by the plugin after uploading a backup artifact
 * (DES-API-S21-001 section 10.3). Core re-verifies storage/checksum/key; this
 * metadata is never trusted on its own (M-07).
 */
public record PluginDbBackupProofRequest(
        @JsonProperty(PluginResponseKey.Json.ARTIFACT_SHA256) String artifactSha256,
        @JsonProperty(PluginResponseKey.Json.MANIFEST_SHA256) String manifestSha256,
        @JsonProperty(PluginResponseKey.Json.ARTIFACT_SIZE_BYTES) long artifactSizeBytes,
        @JsonProperty(PluginResponseKey.Json.TAKEN_AT) Instant takenAt,
        @JsonProperty(PluginResponseKey.Json.SCHEMA_FINGERPRINT) String schemaFingerprint,
        @JsonProperty(PluginResponseKey.Json.TABLE_COUNT) int tableCount,
        @JsonProperty(PluginResponseKey.Json.TOOL) String tool,
        @JsonProperty(PluginResponseKey.Json.TOOL_VERSION) String toolVersion,
        @JsonProperty(PluginResponseKey.Json.PG_VERSION) String pgVersion) {}
