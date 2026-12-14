package com.vn9melody.openerp.modules.plugin.db.api;

/** Aggregated plugin database health (DES-API-S21-001 section 12). */
public enum PluginDbHealthStatus {
    UP,
    DEGRADED,
    DOWN,
    UNKNOWN
}
