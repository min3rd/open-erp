package com.vn9melody.openerp.core.security;

import java.util.List;

/**
 * Reviewed endpoint allowlist for tenant GUC binding (ADR-S19-001 section 2.6).
 *
 * <p>These surfaces authenticate before a tenant context exists (auth,
 * platform, public), are service-to-service (internal, plugin runtime,
 * attendance ingest), or expose global CLI metadata. They must not read
 * tenant-scoped tables without an explicit GUC of their own.</p>
 */
public final class TenantRequestPolicy {

    private static final List<String> ALLOWLIST = List.of(
        "api/v1/auth",
        "api/v1/platform",
        "api/v1/public",
        "api/v1/internal",
        // Sprint 20 / BUG-316: public first-run/status and deployment context.
        "api/v1/setup",
        "api/v1/deployment",
        "api/v1/attendance-ingest",
        "api/v1/plugins/runtime",
        // Sprint 20 / FEAT-68: in-process static plugin UI assets (no tenant data).
        "plugins-runtime",
        "api/v1/plugins/public-session",
        "api/v1/plugins/entity-registry",
        "api/v1/plugins/ui-slots",
        "q"
    );

    /**
     * Public GET surfaces that intentionally have no tenant token. Avatar
     * serving is public by design; avatar upload stays tenant-protected.
     */
    private static final List<String> PUBLIC_GET_PATHS = List.of(
        "api/v1/account/avatar"
    );

    /**
     * TASK-294 / BUG-77: the only account self-service endpoints a platform
     * token may reach. A platform admin confined by {@code must_change_password}
     * needs the profile lookup and the password change; both run without a
     * tenant context (platform admins have no tenant). Every other account
     * endpoint stays fail-closed.
     */
    private static final String ACCOUNT_PROFILE = "api/v1/account/profile";
    private static final String ACCOUNT_CHANGE_PASSWORD = "api/v1/account/change-password";

    private TenantRequestPolicy() {
    }

    public static boolean isWhitelisted(String path, String method) {
        if (path == null || path.isBlank()) {
            return false;
        }
        String normalized = normalize(path);
        for (String prefix : ALLOWLIST) {
            if (normalized.equals(prefix) || normalized.startsWith(prefix + "/")) {
                return true;
            }
        }
        if ("GET".equalsIgnoreCase(method)) {
            for (String publicPath : PUBLIC_GET_PATHS) {
                if (normalized.equals(publicPath)) {
                    return true;
                }
            }
        }
        return false;
    }

    public static boolean isWhitelisted(String path) {
        return isWhitelisted(path, "GET");
    }

    /**
     * Whether a platform token may continue without a tenant GUC for this exact
     * account self-service path. Deliberately narrow: tenant-token handling does
     * not consult this method and the tenant allowlist is unchanged.
     */
    public static boolean isPlatformSelfService(String path, String method) {
        if (path == null || method == null) {
            return false;
        }
        String normalized = normalize(path);
        while (normalized.endsWith("/")) {
            normalized = normalized.substring(0, normalized.length() - 1);
        }
        return ("GET".equalsIgnoreCase(method) && ACCOUNT_PROFILE.equals(normalized))
            || ("POST".equalsIgnoreCase(method) && ACCOUNT_CHANGE_PASSWORD.equals(normalized));
    }

    public static List<String> allowlist() {
        return ALLOWLIST;
    }

    public static String normalize(String path) {
        String value = path.trim();
        while (value.startsWith("/")) {
            value = value.substring(1);
        }
        return value;
    }
}
