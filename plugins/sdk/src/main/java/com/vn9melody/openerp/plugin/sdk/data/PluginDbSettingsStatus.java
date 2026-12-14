package com.vn9melody.openerp.plugin.sdk.data;

/**
 * DBA settings gate of a generated role (DES-API-S21-001 section 14.3).
 * A credential is issued only when the role settings are {@code APPLIED}.
 */
public enum PluginDbSettingsStatus {
    PENDING_DBA,
    APPLIED
}
