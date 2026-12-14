package com.vn9melody.openerp.modules.plugin.db.api;

/** Backup artifact compression (DES-DB-S21-001 section 3.8). */
public enum PluginDbBackupCompression {
    ZSTD,
    GZIP,
    NONE
}
