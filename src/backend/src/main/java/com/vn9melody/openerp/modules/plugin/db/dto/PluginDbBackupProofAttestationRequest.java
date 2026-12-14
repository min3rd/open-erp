package com.vn9melody.openerp.modules.plugin.db.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.vn9melody.openerp.modules.plugin.api.PluginResponseKey;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbAttestationVerificationMethod;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbProofOperation;
import java.time.Instant;
import java.util.UUID;

/**
 * Input of the internal proof attestation issuance
 * (DES-API-S21-001 section 10.6, DES-DB-S21-001 section 4.5). This is a CDI
 * contract, not an HTTP endpoint: the raw token never appears here, only its
 * SHA-256 hash, and the verifier must have checked storage/checksum/key first.
 */
public record PluginDbBackupProofAttestationRequest(
        @JsonProperty(PluginResponseKey.Json.BACKUP_ID) UUID backupId,
        @JsonProperty(PluginResponseKey.Json.OPERATION) PluginDbProofOperation operation,
        @JsonProperty(PluginResponseKey.Json.TOKEN_HASH) String tokenHash,
        @JsonProperty(PluginResponseKey.Json.STORAGE_ETAG) String storageEtag,
        @JsonProperty(PluginResponseKey.Json.STORAGE_VERSION_ID) String storageVersionId,
        @JsonProperty(PluginResponseKey.Json.VERIFICATION_METHOD) PluginDbAttestationVerificationMethod verificationMethod,
        @JsonProperty(PluginResponseKey.Json.CHECKED_AT) Instant checkedAt,
        @JsonProperty(PluginResponseKey.Json.TTL_SECONDS) int ttlSeconds,
        @JsonProperty(PluginResponseKey.Json.ISSUED_BY) String issuedBy,
        @JsonProperty(PluginResponseKey.Json.TRACE_ID) String traceId) {}
