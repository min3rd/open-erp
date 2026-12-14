package com.vn9melody.openerp.modules.eventhub.crossplugin;

import com.fasterxml.jackson.annotation.JsonValue;

/**
 * Type-safe keys for cross-plugin write event payloads, audit details and
 * internal API DTOs (TASK-610). Wire values are snake_case so producers and
 * consumers never depend on Java field names.
 */
public enum CrossPluginWritePayloadKey {

    EVENT_VERSION("event_version"),
    EVENT_ID("event_id"),
    REQUEST_EVENT_ID("request_event_id"),
    TENANT_ID("tenant_id"),
    PRODUCER("producer"),
    TARGET_PLUGIN("target_plugin"),
    TARGET_ENTITY("target_entity"),
    RECORD("record"),
    IDEMPOTENCY_KEY("idempotency_key"),
    TRACE_ID("trace_id"),
    AGGREGATE_ID("aggregate_id"),
    ERROR_CODE("error_code"),
    ATTEMPTS("attempts"),
    CREATED("created"),
    STATUS("status"),
    SETTLEMENT_TYPE("settlement_type"),
    ATTEMPTED_SETTLEMENT_TYPE("attempted_settlement_type"),
    /** Field names only (never values) for a producer/field authorization deny. */
    FIELDS("fields"),
    /** OBS-05 (DES-API 1.4 §3.1): audit detail keys for DENY and ops replay. */
    DECISION("decision"),
    REASON("reason"),
    CODE("code"),
    TRACE("trace"),
    /** M-12 Phương án B (DES-ARCH 0.12 §16.11): ops replay audit detail keys. */
    ACTOR_ID("actor_id"),
    INBOX_ALREADY_APPLIED("inbox_already_applied"),
    OUTCOME("outcome");

    private final String wireName;

    CrossPluginWritePayloadKey(String wireName) {
        this.wireName = wireName;
    }

    @JsonValue
    public String wireName() {
        return wireName;
    }
}
