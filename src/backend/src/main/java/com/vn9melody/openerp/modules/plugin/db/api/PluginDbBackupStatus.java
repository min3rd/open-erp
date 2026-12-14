package com.vn9melody.openerp.modules.plugin.db.api;

/** Backup metadata lifecycle (DES-DB-S21-001 section 3.8). */
public enum PluginDbBackupStatus {
    REQUESTED,
    RUNNING,
    VERIFIED,
    FAILED,
    EXPIRED,
    RESTORED
}
