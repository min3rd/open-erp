package com.vn9melody.openerp.modules.eventhub.crossplugin;

/**
 * Canonical response codes for the internal cross-plugin write contract
 * (TASK-610). Codes are UPPER_SNAKE_CASE and never contain localized text.
 */
public final class CrossPluginWriteCode {

    private CrossPluginWriteCode() {
    }

    // Success
    public static final String CROSS_PLUGIN_WRITE_ACCEPTED = "CROSS_PLUGIN_WRITE_ACCEPTED";
    public static final String CROSS_PLUGIN_WRITE_DUPLICATE = "CROSS_PLUGIN_WRITE_DUPLICATE";
    public static final String CROSS_PLUGIN_WRITE_APPLIED = "CROSS_PLUGIN_WRITE_APPLIED";
    public static final String CROSS_PLUGIN_WRITE_FAILED_REPORTED = "CROSS_PLUGIN_WRITE_FAILED_REPORTED";
    public static final String CROSS_PLUGIN_WRITE_STATUS_SUCCESS = "CROSS_PLUGIN_WRITE_STATUS_SUCCESS";
    public static final String CROSS_PLUGIN_WRITE_TARGET_APPLIED = "CROSS_PLUGIN_WRITE_TARGET_APPLIED";
    /** M-12 Phương án B: controlled ops replay completed (reconciled or re-dispatched). */
    public static final String CROSS_PLUGIN_WRITE_OPS_REPLAY_COMPLETED =
            "CROSS_PLUGIN_WRITE_OPS_REPLAY_COMPLETED";

    // Errors
    public static final String CROSS_PLUGIN_WRITE_DISABLED = "CROSS_PLUGIN_WRITE_DISABLED";
    public static final String CROSS_PLUGIN_WRITE_OUTBOX_DISABLED = "CROSS_PLUGIN_WRITE_OUTBOX_DISABLED";
    public static final String CROSS_PLUGIN_WRITE_INVALID_REQUEST = "CROSS_PLUGIN_WRITE_INVALID_REQUEST";
    public static final String CROSS_PLUGIN_WRITE_IDEMPOTENCY_KEY_REQUIRED =
            "CROSS_PLUGIN_WRITE_IDEMPOTENCY_KEY_REQUIRED";
    public static final String CROSS_PLUGIN_WRITE_IDEMPOTENCY_KEY_TOO_LONG =
            "CROSS_PLUGIN_WRITE_IDEMPOTENCY_KEY_TOO_LONG";
    public static final String CROSS_PLUGIN_WRITE_IDEMPOTENCY_CONFLICT =
            "CROSS_PLUGIN_WRITE_IDEMPOTENCY_CONFLICT";
    public static final String CROSS_PLUGIN_WRITE_SOURCE_REQUIRED = "CROSS_PLUGIN_WRITE_SOURCE_REQUIRED";
    public static final String CROSS_PLUGIN_WRITE_SAME_PLUGIN = "CROSS_PLUGIN_WRITE_SAME_PLUGIN";
    public static final String CROSS_PLUGIN_WRITE_TARGET_REQUIRED = "CROSS_PLUGIN_WRITE_TARGET_REQUIRED";
    public static final String CROSS_PLUGIN_WRITE_TARGET_NOT_FOUND = "CROSS_PLUGIN_WRITE_TARGET_NOT_FOUND";
    public static final String CROSS_PLUGIN_WRITE_TARGET_NOT_TENANT_SCOPED =
            "CROSS_PLUGIN_WRITE_TARGET_NOT_TENANT_SCOPED";
    public static final String CROSS_PLUGIN_WRITE_EVENT_NOT_FOUND = "CROSS_PLUGIN_WRITE_EVENT_NOT_FOUND";
    public static final String CROSS_PLUGIN_WRITE_NOT_TARGET = "CROSS_PLUGIN_WRITE_NOT_TARGET";
    public static final String CROSS_PLUGIN_WRITE_TENANT_MISMATCH = "CROSS_PLUGIN_WRITE_TENANT_MISMATCH";
    public static final String CROSS_PLUGIN_WRITE_SOURCE_MISMATCH = "CROSS_PLUGIN_WRITE_SOURCE_MISMATCH";
    public static final String CROSS_PLUGIN_WRITE_FANOUT_FORBIDDEN =
            "CROSS_PLUGIN_WRITE_FANOUT_FORBIDDEN";
    /** M-11: no manifest grant for this producer/entity. */
    public static final String CROSS_PLUGIN_WRITE_PRODUCER_FORBIDDEN =
            "CROSS_PLUGIN_WRITE_PRODUCER_FORBIDDEN";
    /** M-11: record has a field outside the manifest field allowlist. */
    public static final String CROSS_PLUGIN_WRITE_FIELD_FORBIDDEN =
            "CROSS_PLUGIN_WRITE_FIELD_FORBIDDEN";
    public static final String CROSS_PLUGIN_WRITE_PAYLOAD_INVALID = "CROSS_PLUGIN_WRITE_PAYLOAD_INVALID";
    public static final String CROSS_PLUGIN_WRITE_APPLY_FAILED = "CROSS_PLUGIN_WRITE_APPLY_FAILED";
    public static final String CROSS_PLUGIN_WRITE_STATUS_INVALID = "CROSS_PLUGIN_WRITE_STATUS_INVALID";
    public static final String CROSS_PLUGIN_WRITE_STATUS_TOO_MANY = "CROSS_PLUGIN_WRITE_STATUS_TOO_MANY";
    public static final String CROSS_PLUGIN_WRITE_ALREADY_SETTLED = "CROSS_PLUGIN_WRITE_ALREADY_SETTLED";
    public static final String CROSS_PLUGIN_WRITE_ACK_TIMEOUT = "CROSS_PLUGIN_WRITE_ACK_TIMEOUT";
    public static final String CROSS_PLUGIN_WRITE_OUTBOX_DLQ = "CROSS_PLUGIN_WRITE_OUTBOX_DLQ";
    public static final String CROSS_PLUGIN_WRITE_TARGET_DUPLICATE = "CROSS_PLUGIN_WRITE_TARGET_DUPLICATE";
    public static final String CROSS_PLUGIN_WRITE_TARGET_UNAVAILABLE = "CROSS_PLUGIN_WRITE_TARGET_UNAVAILABLE";
    public static final String CROSS_PLUGIN_WRITE_TARGET_UNAUTHORIZED =
            "CROSS_PLUGIN_WRITE_TARGET_UNAUTHORIZED";
    /** M-12 Phương án B: ops replay refused because the event is not in FAILED/ACK_TIMEOUT/DLQ state. */
    public static final String CROSS_PLUGIN_WRITE_REPLAY_NOT_ELIGIBLE =
            "CROSS_PLUGIN_WRITE_REPLAY_NOT_ELIGIBLE";
}
