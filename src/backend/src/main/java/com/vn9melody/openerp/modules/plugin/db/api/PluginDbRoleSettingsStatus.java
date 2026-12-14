package com.vn9melody.openerp.modules.plugin.db.api;

/**
 * DBA settings gate for a short-lived backup/restore role
 * (DES-DB-S21-001 section 3.8/3.9). Unlike credential bindings, the
 * backup/restore tables also persist a terminal FAILED state.
 */
public enum PluginDbRoleSettingsStatus {
    PENDING_DBA,
    APPLIED,
    FAILED
}
