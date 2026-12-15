package com.vn9melody.openerp.core.enums;

import com.fasterxml.jackson.annotation.JsonValue;
import java.util.Map;

/**
 * Canonical fail-closed / routing-decision catalog for plugin read routing
 * (ADR-S21-004 1.2 §7.1.1, ADR-S21-002 §2.8.1, DES-DB 0.14 §17.2,
 * DES-API 1.7 §20.4, REV-S21-003 1.2 §6).
 *
 * <p>The enum constant name is the wire {@code code}. Frontend consumes the same
 * names via the TypeScript enum {@code PluginDbReadFailureCode} and resolves
 * {@link #i18nKey()} from {@code vi.json}/{@code en.json}. Pre-reopen names are
 * accepted by {@link #fromCode(String)} as historical aliases only; they are
 * never emitted.</p>
 *
 * <p>Thresholds behind the TRIGGER codes are proposed (TTL 2s / lag 5s /
 * probe 1s) and still pending O-R21-05 confirmation. No number here is an
 * approved value.</p>
 */
public enum PluginDbReadFailureCode {

    // Triggers — the replica read was requested but is not safe to serve.
    PLUGIN_DB_READ_REPLICA_LAG("plugin.db.read.failure.replica_lag", Kind.TRIGGER),
    PLUGIN_DB_READ_REPLICA_UNAVAILABLE("plugin.db.read.failure.replica_unavailable", Kind.TRIGGER),
    PLUGIN_DB_READ_REPLICA_LAG_UNKNOWN("plugin.db.read.failure.replica_lag_unknown", Kind.TRIGGER),

    // Decisions — explicit, audited outcomes (never silent stale reads).
    PLUGIN_DB_READ_FALLBACK_PRIMARY("plugin.db.read.decision.fallback_primary", Kind.DECISION),
    PLUGIN_DB_READ_HARD_ERROR("plugin.db.read.decision.hard_error", Kind.DECISION),

    // Terminal — even the primary could not serve the route.
    PLUGIN_DB_ROUTE_FAILED("plugin.db.read.failure.route_failed", Kind.TERMINAL);

    /** Classification of the code in the routing state machine. */
    public enum Kind { TRIGGER, DECISION, TERMINAL }

    private static final Map<String, PluginDbReadFailureCode> LEGACY_ALIASES = Map.ofEntries(
        Map.entry("PLUGIN_DB_READ_UNAVAILABLE", PLUGIN_DB_READ_REPLICA_UNAVAILABLE),
        Map.entry("PLUGIN_DB_REPLICA_UNAVAILABLE", PLUGIN_DB_READ_REPLICA_UNAVAILABLE),
        Map.entry("PLUGIN_READ_REPLICA_UNAVAILABLE", PLUGIN_DB_READ_REPLICA_UNAVAILABLE),
        Map.entry("PLUGIN_READ_REPLICA_LAG_FORBIDDEN", PLUGIN_DB_READ_REPLICA_LAG)
    );

    private final String i18nKey;
    private final Kind kind;

    PluginDbReadFailureCode(String i18nKey, Kind kind) {
        this.i18nKey = i18nKey;
        this.kind = kind;
    }

    /** UPPER_SNAKE_CASE wire code; serialized directly to the API envelope. */
    @JsonValue
    public String code() {
        return name();
    }

    /** Frontend i18n lookup key (vi/en dictionaries). */
    public String i18nKey() {
        return i18nKey;
    }

    public Kind kind() {
        return kind;
    }

    /** Lenient lookup; resolves historical aliases to the canonical constant. */
    public static PluginDbReadFailureCode fromCode(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String normalized = value.trim();
        PluginDbReadFailureCode canonical = LEGACY_ALIASES.get(normalized);
        if (canonical != null) {
            return canonical;
        }
        try {
            return valueOf(normalized);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    /** True when {@code value} is a canonical code or a known legacy alias. */
    public static boolean isKnown(String value) {
        return fromCode(value) != null;
    }
}
