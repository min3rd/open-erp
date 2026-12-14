package com.vn9melody.openerp.modules.plugin.db.api;

/** Restore run lifecycle (DES-DB-S21-001 section 3.9). */
public enum PluginDbRestoreStatus {
    REQUESTED,
    RUNNING,
    SUCCEEDED,
    FAILED,
    ABORTED,
    VERIFIED
}
