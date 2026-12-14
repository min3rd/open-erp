package com.vn9melody.openerp.modules.plugin.db.api;

/** Destructive operation bound to a backup proof attestation (DES-DB-S21-001 section 3.12). */
public enum PluginDbProofOperation {
    DROP_SCHEMA,
    ALTER_SCHEMA,
    UNINSTALL,
    MIGRATION_DESTRUCTIVE
}
