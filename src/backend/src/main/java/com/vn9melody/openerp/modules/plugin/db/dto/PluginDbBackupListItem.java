package com.vn9melody.openerp.modules.plugin.db.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.vn9melody.openerp.modules.plugin.api.PluginResponseKey;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbBackupEncryption;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbBackupFormat;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbBackupStatus;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbBackupVerificationMethod;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbRestoreTestStatus;
import java.time.Instant;
import java.util.UUID;

/**
 * Backup/proof metadata row of the platform list endpoint
 * (DES-API-S21-001 section 12.3). The full {@code location_uri} is deliberately
 * omitted; only safe provider/prefix metadata may be exposed and dump content
 * is never returned.
 */
public record PluginDbBackupListItem(
        @JsonProperty(PluginResponseKey.Json.BACKUP_ID) UUID backupId,
        @JsonProperty(PluginResponseKey.Json.TENANT_ID) UUID tenantId,
        @JsonProperty(PluginResponseKey.Json.SCHEMA) String schema,
        @JsonProperty(PluginResponseKey.Json.FORMAT) PluginDbBackupFormat format,
        @JsonProperty(PluginResponseKey.Json.ENCRYPTION) PluginDbBackupEncryption encryption,
        @JsonProperty(PluginResponseKey.Json.KEY_ID) String keyId,
        @JsonProperty(PluginResponseKey.Json.ARTIFACT_SHA256) String artifactSha256,
        @JsonProperty(PluginResponseKey.Json.SIZE_BYTES) long sizeBytes,
        @JsonProperty(PluginResponseKey.Json.TAKEN_AT) Instant takenAt,
        @JsonProperty(PluginResponseKey.Json.RETENTION_UNTIL) Instant retentionUntil,
        @JsonProperty(PluginResponseKey.Json.STATUS) PluginDbBackupStatus status,
        @JsonProperty(PluginResponseKey.Json.VERIFICATION_METHOD) PluginDbBackupVerificationMethod verificationMethod,
        @JsonProperty(PluginResponseKey.Json.VERIFIED_AT) Instant verifiedAt,
        @JsonProperty(PluginResponseKey.Json.RESTORE_TEST_STATUS) PluginDbRestoreTestStatus restoreTestStatus) {}
