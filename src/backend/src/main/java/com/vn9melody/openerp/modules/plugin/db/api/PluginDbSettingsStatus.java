package com.vn9melody.openerp.modules.plugin.db.api;

/**
 * DBA settings gate for a credential role binding
 * (DES-DB-S21-001 section 3.3, M-02): the role stays NOLOGIN until DBA applies
 * the SUSET logging settings.
 */
public enum PluginDbSettingsStatus {
    PENDING_DBA,
    APPLIED
}
