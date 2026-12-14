package com.vn9melody.openerp.modules.plugin.db.api;

import java.util.Set;

/**
 * Version and transport constants of the internal plugin database connection
 * contract (DES-API-S21-001 sections 4, 17 and 18).
 */
public final class PluginDbContract {

    /** Current contract version; additive changes keep this value. */
    public static final String VERSION = "1.0";

    /** Versions this Core instance can serve. */
    public static final Set<String> SUPPORTED_VERSIONS = Set.of(VERSION);

    public static final String HEADER_CONTRACT = "X-Plugin-DB-Contract";
    public static final String HEADER_IDEMPOTENCY_KEY = "Idempotency-Key";
    public static final String HEADER_CACHE_CONTROL = "Cache-Control";
    public static final String HEADER_PRAGMA = "Pragma";
    public static final String HEADER_CONTENT_TYPE_OPTIONS = "X-Content-Type-Options";

    public static final String CACHE_CONTROL_NO_STORE = "no-store";
    public static final String PRAGMA_NO_CACHE = "no-cache";
    public static final String CONTENT_TYPE_OPTIONS_NOSNIFF = "nosniff";

    private PluginDbContract() {}

    public static boolean isSupported(String contractVersion) {
        return contractVersion != null && SUPPORTED_VERSIONS.contains(contractVersion);
    }
}
