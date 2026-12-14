package com.vn9melody.openerp.modules.plugin.db.api;

/**
 * Hint sent by the plugin when requesting a connection. It is not a security
 * boundary: the issued role always keeps DML inside its own schema
 * (DES-API-S21-001 section 4.1).
 */
public enum PluginDbConnectionPurpose {
    READ_WRITE,
    READ_ONLY
}
