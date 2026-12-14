package com.vn9melody.openerp.plugin.sdk.data;

/** Backup metadata lifecycle (DES-DB-S21-001 section 3.8). */
public enum PluginDbBackupStatus {
    REQUESTED,
    RUNNING,
    VERIFIED,
    FAILED,
    EXPIRED,
    RESTORED
}
