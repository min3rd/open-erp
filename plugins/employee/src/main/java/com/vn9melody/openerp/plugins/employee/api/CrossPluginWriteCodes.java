package com.vn9melody.openerp.plugins.employee.api;

/**
 * TASK-623 / DES-API-S21-001 1.2 section 3.3: codes returned by the internal
 * employee target applier. These are internal command-plane codes; the message
 * stays English and no Vietnamese text is placed in {@code errors[]}.
 */
public final class CrossPluginWriteCodes {

    private CrossPluginWriteCodes() {
    }

    public static final String TARGET_APPLIED = "CROSS_PLUGIN_WRITE_TARGET_APPLIED";
    public static final String TARGET_INVALID = "CROSS_PLUGIN_WRITE_TARGET_INVALID";
    public static final String TARGET_ENTITY_FORBIDDEN = "CROSS_PLUGIN_WRITE_TARGET_ENTITY_FORBIDDEN";
    public static final String TARGET_TENANT_MISMATCH = "CROSS_PLUGIN_WRITE_TARGET_TENANT_MISMATCH";
    public static final String TARGET_APPLY_FAILED = "CROSS_PLUGIN_WRITE_TARGET_APPLY_FAILED";
    public static final String TARGET_UNAVAILABLE = "CROSS_PLUGIN_WRITE_TARGET_UNAVAILABLE";
    public static final String FANOUT_FORBIDDEN = "CROSS_PLUGIN_WRITE_FANOUT_FORBIDDEN";
    public static final String TARGET_UNAUTHORIZED = "CROSS_PLUGIN_WRITE_TARGET_UNAUTHORIZED";
    public static final String TARGET_DISPATCH_FORBIDDEN =
            "CROSS_PLUGIN_WRITE_TARGET_DISPATCH_FORBIDDEN";
    public static final String TARGET_PRODUCER_FORBIDDEN =
            "CROSS_PLUGIN_WRITE_TARGET_PRODUCER_FORBIDDEN";
    public static final String TARGET_FIELD_FORBIDDEN =
            "CROSS_PLUGIN_WRITE_TARGET_FIELD_FORBIDDEN";
    public static final String ENTITY_WRITE_PROXY_RETIRED =
            "ENTITY_WRITE_PROXY_RETIRED";
    public static final String UNAUTHORIZED = "UNAUTHORIZED";
    public static final String TENANT_CONTEXT_REQUIRED = "TENANT_CONTEXT_REQUIRED";
    public static final String VALIDATION_REQUIRED = "VALIDATION_REQUIRED";
    public static final String VALIDATION_INVALID = "VALIDATION_INVALID";
}
