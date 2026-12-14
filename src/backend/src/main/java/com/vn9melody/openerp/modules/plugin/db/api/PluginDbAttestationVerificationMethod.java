package com.vn9melody.openerp.modules.plugin.db.api;

/**
 * Verification method recorded on a backup proof attestation
 * (DES-DB-S21-001 section 3.12; internal verifier only).
 */
public enum PluginDbAttestationVerificationMethod {
    STORAGE_HEAD_SHA256,
    STORAGE_DIGEST_HEAD
}
