package com.vn9melody.openerp.modules.plugin.db.api;

/**
 * Verification method persisted on backup metadata
 * (DES-DB-S21-001 section 3.8, DES-API-S21-001 section 14.3).
 */
public enum PluginDbBackupVerificationMethod {
    CHECKSUM_RECOMPUTE,
    STORAGE_DIGEST
}
