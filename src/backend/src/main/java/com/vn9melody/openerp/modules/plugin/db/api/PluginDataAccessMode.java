package com.vn9melody.openerp.modules.plugin.db.api;

/**
 * Plugin data access mode for a tenant installation
 * (DES-API-S21-001 section 14.3; also used by {@code tenant_plugins.data_access_mode}).
 */
public enum PluginDataAccessMode {
    GATEWAY,
    DIRECT,
    SHADOW_READ
}
