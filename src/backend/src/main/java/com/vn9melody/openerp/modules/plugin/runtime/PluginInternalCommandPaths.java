package com.vn9melody.openerp.modules.plugin.runtime;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Sprint 21 / HANDOFF-S21-026 (M-10, S-35): the {@code internal-entity-write}
 * command path is dispatch-only. It may only be reached in-process by the Core
 * dispatcher or over the internal HTTP client with a Core-minted dispatch
 * token; the public runtime gateway and the in-process gate must reject it
 * before auth, forwarding or static-asset rewriting.
 *
 * <p>One shared helper is used by both entry points so the two cannot drift.
 * The path is percent-decoded (repeatedly, to catch double encoding), query and
 * fragment are stripped, backslashes are normalised to slashes, and traversal
 * ({@code ..}) or empty (double-slash) segments fail closed. Any segment named
 * {@code internal-entity-write} is blocked, and so is the {@code internal} +
 * {@code entity-write} pair at any depth. That pair covers both shapes of the
 * retired S-30 target: the fixed {@code /api/v1/internal/entity-write} and the
 * plugin-scoped {@code /api/v1/{pluginId}/internal/entity-write}. TASK-641
 * removed both from the data plane (gRPC/Kafka now carry cross-plugin writes),
 * but the denylist stays as A5 allowlist enforcement: the public runtime proxy
 * and the in-process gate still reject these data paths before auth. No path
 * defined here is a data call-site; these are deny patterns only, matching the
 * named control-plane allowlist A1–A9 (which carries no business payload).</p>
 *
 * <p>B6 (HANDOFF-S21-074): the retired S-30 entity-write proxy and the
 * cross-plugin-writes REST families are no longer routed at all. They are
 * reported as {@code 410 ENTITY_WRITE_PROXY_RETIRED}; the other deleted data
 * endpoints from the ADR §4.3 deletion list are reported as {@code 404}. These
 * dispositions are checked before JAX-RS method matching, so an unmatched
 * POST/PUT can no longer degrade into a misleading 405. The patterns below are
 * explicit and do not overlap the control-plane allowlist A1–A9.</p>
 */
public final class PluginInternalCommandPaths {

    public static final String DISPATCH_SEGMENT = "internal-entity-write";
    private static final String LEGACY_INTERNAL = "internal";
    private static final String LEGACY_ENTITY_WRITE = "entity-write";
    private static final int MAX_DECODE_ROUNDS = 3;

    /**
     * How a request path relates to the retired REST data plane.
     * {@code NONE} means the path is not a retired/deleted data endpoint and
     * must keep its existing behaviour (including the A1–A9 allowlist).
     */
    public enum RetiredDataPath { NONE, ENTITY_WRITE_PROXY_RETIRED, REMOVED_ENDPOINT }

    // The 410 family: retired Core entity-write proxy and cross-plugin-writes.
    private static final List<Pattern> RETIRED_PROXY = List.of(
        Pattern.compile("api/v1/internal/entity-write(?:/.*)?"),
        Pattern.compile("api/v1/[^/]+/internal/entity-write(?:/.*)?"),
        Pattern.compile("api/v1/internal/cross-plugin-writes(?:/.*)?"),
        Pattern.compile("api/v1/platform/cross-plugin-writes(?:/.*)?"));

    // The 404 family: the remaining deleted REST data endpoints. Exact shapes
    // keep workflow /sla-scan and */tenant/bootstrap (A7/A9) untouched.
    private static final List<Pattern> REMOVED_ENDPOINTS = List.of(
        Pattern.compile("api/v1/internal/workflow/instances(?:/.*)?"),
        Pattern.compile("api/v1/internal/workflow/tasks/[^/]+/actions"),
        Pattern.compile("api/v1/internal/tenants"),
        Pattern.compile("api/v1/internal/plugin-events"),
        Pattern.compile("api/v1/internal/tenant-admins"),
        Pattern.compile("api/v1/internal/employees/[^/]+/offboarding-check"),
        Pattern.compile("api/v1/internal/scope-projections/[^/]+/[^/]+"),
        Pattern.compile("api/v1/internal/department-closure/[^/]+"),
        Pattern.compile("internal/system-catalog/(?:snapshot|sync|tenant-sync)"),
        Pattern.compile("api/v1/platform/plugins/catalog/fanout"),
        Pattern.compile("api/v1/platform/plugins/catalog/tenants/[^/]+/sync"));

    private PluginInternalCommandPaths() {
    }

    /**
     * Returns true when the request must be rejected with
     * {@code 403 PLUGIN_RUNTIME_PATH_FORBIDDEN}: it either targets the
     * dispatch-only command path or uses a traversal/double-slash shape that
     * could bypass the segment check.
     */
    public static boolean isForbidden(String pluginKey, String rawPath) {
        if (rawPath == null || rawPath.isBlank()) {
            return false;
        }
        String decoded = rawPath;
        for (int round = 0; round < MAX_DECODE_ROUNDS; round++) {
            String next = percentDecode(decoded);
            if (next == null) {
                // Malformed encoding is never forwarded: fail closed.
                return true;
            }
            if (next.equals(decoded)) {
                break;
            }
            decoded = next;
        }
        if (decoded == null) {
            return false;
        }
        decoded = decoded.replace('\\', '/');
        int query = decoded.indexOf('?');
        if (query >= 0) {
            decoded = decoded.substring(0, query);
        }
        int fragment = decoded.indexOf('#');
        if (fragment >= 0) {
            decoded = decoded.substring(0, fragment);
        }
        int start = 0;
        int end = decoded.length();
        while (start < end && decoded.charAt(start) == '/') {
            start++;
        }
        while (end > start && decoded.charAt(end - 1) == '/') {
            end--;
        }
        decoded = decoded.substring(start, end);
        if (decoded.isEmpty()) {
            return false;
        }
        if (decoded.contains("//")) {
            return true;
        }
        String[] segments = decoded.split("/", -1);
        for (int index = 0; index < segments.length; index++) {
            String segment = stripMatrixParams(segments[index]);
            if (segment.isEmpty() || ".".equals(segment) || "..".equals(segment)) {
                return true;
            }
            String lower = segment.toLowerCase(Locale.ROOT);
            if (DISPATCH_SEGMENT.equals(lower)) {
                return true;
            }
            // D-20: the pair is matched at any depth on purpose, so both the
            // retired fixed path (/api/v1/internal/entity-write) and the
            // plugin-scoped target (/api/v1/{pluginId}/internal/entity-write)
            // are rejected from the public gateway and the in-process gate.
            if (LEGACY_INTERNAL.equals(lower) && index + 1 < segments.length
                    && LEGACY_ENTITY_WRITE.equals(stripMatrixParams(segments[index + 1])
                            .toLowerCase(Locale.ROOT))) {
                return true;
            }
        }
        return false;
    }

    /** Normalised path used for logging/tests; never used to build a URL. */
    public static String normalize(String rawPath) {
        String decoded = rawPath;
        for (int round = 0; round < MAX_DECODE_ROUNDS; round++) {
            String next = percentDecode(decoded);
            if (next == null || next.equals(decoded)) {
                break;
            }
            decoded = next;
        }
        return decoded == null ? "" : decoded.replace('\\', '/');
    }

    /**
     * B6: classifies a request path against the retired REST data plane. The
     * canonical form reuses the same decode rounds as the 403 denylist, so a
     * percent-encoded or backslash variant cannot slip past the 404/410 gate.
     * Unsafe shapes (traversal, double slash, malformed encoding) return
     * {@link RetiredDataPath#NONE}: {@link #isForbidden(String, String)} still
     * rejects them with 403 before any route is selected.
     */
    public static RetiredDataPath retiredDataDisposition(String rawPath) {
        String canonical = canonicalForMatch(rawPath);
        if (canonical == null) {
            return RetiredDataPath.NONE;
        }
        if (RETIRED_PROXY.stream().anyMatch(pattern -> pattern.matcher(canonical).matches())) {
            return RetiredDataPath.ENTITY_WRITE_PROXY_RETIRED;
        }
        if (REMOVED_ENDPOINTS.stream().anyMatch(pattern -> pattern.matcher(canonical).matches())) {
            return RetiredDataPath.REMOVED_ENDPOINT;
        }
        return RetiredDataPath.NONE;
    }

    private static String canonicalForMatch(String rawPath) {
        String decoded = normalize(rawPath);
        if (decoded == null || decoded.isBlank()) {
            return null;
        }
        int query = decoded.indexOf('?');
        if (query >= 0) {
            decoded = decoded.substring(0, query);
        }
        int fragment = decoded.indexOf('#');
        if (fragment >= 0) {
            decoded = decoded.substring(0, fragment);
        }
        int start = 0;
        int end = decoded.length();
        while (start < end && decoded.charAt(start) == '/') {
            start++;
        }
        while (end > start && decoded.charAt(end - 1) == '/') {
            end--;
        }
        decoded = decoded.substring(start, end);
        if (decoded.isEmpty() || decoded.contains("//")) {
            return null;
        }
        StringBuilder canonical = new StringBuilder();
        for (String segment : decoded.split("/", -1)) {
            String clean = stripMatrixParams(segment).toLowerCase(Locale.ROOT);
            if (clean.isEmpty() || ".".equals(clean) || "..".equals(clean)) {
                return null;
            }
            if (canonical.length() > 0) {
                canonical.append('/');
            }
            canonical.append(clean);
        }
        return canonical.toString();
    }

    private static String stripMatrixParams(String segment) {
        int semicolon = segment.indexOf(';');
        return semicolon >= 0 ? segment.substring(0, semicolon) : segment;
    }

    /**
     * Decodes {@code %XX} sequences without treating {@code +} as a space (a
     * plus is legal in a path segment). Returns {@code null} for a malformed
     * escape.
     */
    private static String percentDecode(String value) {
        if (value == null || value.indexOf('%') < 0) {
            return value;
        }
        ByteArrayOutputStream bytes = new ByteArrayOutputStream(value.length());
        for (int index = 0; index < value.length(); index++) {
            char current = value.charAt(index);
            if (current == '%') {
                if (index + 2 >= value.length()) {
                    return null;
                }
                int high = Character.digit(value.charAt(index + 1), 16);
                int low = Character.digit(value.charAt(index + 2), 16);
                if (high < 0 || low < 0) {
                    return null;
                }
                bytes.write((high << 4) + low);
                index += 2;
            } else {
                byte[] encoded = String.valueOf(current).getBytes(StandardCharsets.UTF_8);
                bytes.write(encoded, 0, encoded.length);
            }
        }
        return bytes.toString(StandardCharsets.UTF_8);
    }
}
