package com.vn9melody.openerp.modules.plugin.runtime;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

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
 * legacy S-30 target: the retired fixed {@code /api/v1/internal/entity-write}
 * and the D-20 plugin-scoped {@code /api/v1/{pluginId}/internal/entity-write}.</p>
 */
public final class PluginInternalCommandPaths {

    public static final String DISPATCH_SEGMENT = "internal-entity-write";
    private static final String LEGACY_INTERNAL = "internal";
    private static final String LEGACY_ENTITY_WRITE = "entity-write";
    private static final int MAX_DECODE_ROUNDS = 3;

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
