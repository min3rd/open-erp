package com.vn9melody.openerp.modules.plugin.db.api;

/** Lifecycle state of a plugin database credential (DES-DB-S21-001 section 3.1). */
public enum PluginDbCredentialStatus {
    ACTIVE,
    ROTATING,
    REVOKED,
    EXPIRED
}
