package com.vn9melody.openerp.modules.plugin.db.api;

/** Client-side backup encryption (DES-DB-S21-001 section 3.8). */
public enum PluginDbBackupEncryption {
    AGE_X25519,
    AES_256_GCM
}
