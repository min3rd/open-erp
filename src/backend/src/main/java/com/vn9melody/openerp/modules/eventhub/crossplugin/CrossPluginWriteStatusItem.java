package com.vn9melody.openerp.modules.eventhub.crossplugin;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Instant;
import java.util.UUID;

/**
 * One settlement status row returned to the producer. Deliberately excludes
 * {@code record}/answers and any target business data (DES-API 1.2 §3.2).
 */
public record CrossPluginWriteStatusItem(
        @JsonProperty("idempotency_key") String idempotencyKey,
        @JsonProperty("event_id") UUID eventId,
        @JsonProperty("target_plugin") String targetPlugin,
        @JsonProperty("target_entity") String targetEntity,
        @JsonProperty("status") CrossPluginWriteStatus status,
        @JsonProperty("error_code") String errorCode,
        @JsonProperty("aggregate_id") String aggregateId,
        @JsonProperty("created_at") Instant createdAt,
        @JsonProperty("settled_at") Instant settledAt) {

    static CrossPluginWriteStatusItem notFound(String idempotencyKey) {
        return new CrossPluginWriteStatusItem(idempotencyKey, null, null, null,
                CrossPluginWriteStatus.NOT_FOUND, null, null, null, null);
    }

    static CrossPluginWriteStatusItem pending(String idempotencyKey, UUID eventId,
            CrossPluginWriteEvent.Request request, Instant createdAt) {
        return new CrossPluginWriteStatusItem(idempotencyKey, eventId, request.targetPlugin(),
                request.targetEntity(), CrossPluginWriteStatus.PENDING, null, null, createdAt, null);
    }

    static CrossPluginWriteStatusItem applied(String idempotencyKey, UUID eventId,
            CrossPluginWriteEvent.Request request, CrossPluginWriteEvent.Applied settlement,
            Instant createdAt, Instant settledAt) {
        return new CrossPluginWriteStatusItem(idempotencyKey, eventId, request.targetPlugin(),
                request.targetEntity(), CrossPluginWriteStatus.APPLIED, null,
                settlement == null ? null : settlement.aggregateId(), createdAt, settledAt);
    }

    static CrossPluginWriteStatusItem failed(String idempotencyKey, UUID eventId,
            CrossPluginWriteEvent.Request request, CrossPluginWriteEvent.Failed settlement,
            Instant createdAt, Instant settledAt) {
        return failed(idempotencyKey, eventId, request,
                settlement == null ? null : settlement.errorCode(), createdAt, settledAt);
    }

    static CrossPluginWriteStatusItem failed(String idempotencyKey, UUID eventId,
            CrossPluginWriteEvent.Request request, String errorCode,
            Instant createdAt, Instant settledAt) {
        return new CrossPluginWriteStatusItem(idempotencyKey, eventId, request.targetPlugin(),
                request.targetEntity(), CrossPluginWriteStatus.FAILED, errorCode, null,
                createdAt, settledAt);
    }
}
