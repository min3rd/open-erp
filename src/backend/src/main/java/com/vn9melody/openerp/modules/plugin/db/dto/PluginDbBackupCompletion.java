package com.vn9melody.openerp.modules.plugin.db.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.vn9melody.openerp.modules.plugin.api.PluginResponseKey;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbBackupStatus;
import java.time.Instant;
import java.util.UUID;

/**
 * Result of recording a backup proof
 * (DES-API-S21-001 section 10.3). {@code verification} is the verifier state
 * (for example {@code PENDING}); only {@code VERIFIED} after a real storage
 * HEAD/checksum/key check may be used by the proof gate.
 */
public record PluginDbBackupCompletion(
        @JsonProperty(PluginResponseKey.Json.BACKUP_RUN_ID) UUID backupRunId,
        @JsonProperty(PluginResponseKey.Json.BACKUP_ID) UUID backupId,
        @JsonProperty(PluginResponseKey.Json.STATUS) PluginDbBackupStatus status,
        @JsonProperty(PluginResponseKey.Json.VERIFICATION) String verification,
        @JsonProperty(PluginResponseKey.Json.RETENTION_UNTIL) Instant retentionUntil) {}
