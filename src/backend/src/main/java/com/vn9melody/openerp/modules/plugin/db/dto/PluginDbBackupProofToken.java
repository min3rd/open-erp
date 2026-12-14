package com.vn9melody.openerp.modules.plugin.db.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.vn9melody.openerp.modules.plugin.api.PluginResponseKey;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbProofOperation;
import java.time.Instant;
import java.util.UUID;

/**
 * In-memory result of proof attestation issuance
 * (DES-API-S21-001 section 10.6, M-07). This token is never returned by an
 * HTTP endpoint, never persisted raw and never logged: only its SHA-256 hash
 * is stored, and it is consumed by {@code op_assert_backup_proof} within the
 * DDL transaction. {@link SecretString} redacts it from string output.
 */
public record PluginDbBackupProofToken(
        @JsonProperty(PluginResponseKey.Json.ATTESTATION_ID) UUID attestationId,
        @JsonProperty(PluginResponseKey.Json.BACKUP_ID) UUID backupId,
        @JsonProperty(PluginResponseKey.Json.OPERATION) PluginDbProofOperation operation,
        @JsonProperty(PluginResponseKey.Json.TOKEN) SecretString token,
        @JsonProperty(PluginResponseKey.Json.EXPIRES_AT) Instant expiresAt) {}
