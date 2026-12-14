package com.vn9melody.openerp.modules.eventhub.crossplugin;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.Optional;
import java.util.UUID;

/**
 * Event contract for asynchronous cross-plugin writes (ADR-S21-003 §2.2.3,
 * TASK-610). A form response mapped to another plugin emits
 * {@code form.entity.write.requested}; the target plugin applies the record in
 * its own schema and emits {@code form.entity.write.applied} or
 * {@code form.entity.write.failed}.
 *
 * <p>Payloads are built/parsed explicitly through {@link CrossPluginWritePayloadKey}
 * instead of Jackson field-name reflection so wire keys stay stable and typed.</p>
 */
public final class CrossPluginWriteEvent {

    /** Current envelope version; messages without the field are legacy 1.0. */
    public static final String CURRENT_EVENT_VERSION = "1.0";

    /** Kafka header names emitted by the outbox relay. */
    public static final String HEADER_EVENT_ID = "event_id";
    public static final String HEADER_EVENT_TYPE = "event_type";
    public static final String HEADER_TENANT_ID = "tenant_id";
    public static final String HEADER_IDEMPOTENCY_KEY = "idempotency_key";
    public static final String HEADER_TRACEPARENT = "traceparent";
    public static final String HEADER_DLQ_REASON = "dlq_reason";

    private CrossPluginWriteEvent() {
    }

    public record Request(
            String eventVersion,
            UUID eventId,
            UUID tenantId,
            String producer,
            String targetPlugin,
            String targetEntity,
            JsonNode record,
            String idempotencyKey,
            String traceId) {
    }

    public record Applied(
            String eventVersion,
            UUID requestEventId,
            UUID tenantId,
            String targetPlugin,
            String targetEntity,
            String aggregateId,
            String idempotencyKey) {
    }

    public record Failed(
            String eventVersion,
            UUID requestEventId,
            UUID tenantId,
            String targetPlugin,
            String targetEntity,
            String errorCode,
            String idempotencyKey) {
    }

    public static ObjectNode toPayload(ObjectMapper mapper, Request request) {
        ObjectNode node = mapper.createObjectNode();
        node.put(CrossPluginWritePayloadKey.EVENT_VERSION.wireName(), eventVersion(request.eventVersion()));
        node.put(CrossPluginWritePayloadKey.EVENT_ID.wireName(), request.eventId().toString());
        node.put(CrossPluginWritePayloadKey.TENANT_ID.wireName(), request.tenantId().toString());
        node.put(CrossPluginWritePayloadKey.PRODUCER.wireName(), request.producer());
        node.put(CrossPluginWritePayloadKey.TARGET_PLUGIN.wireName(), request.targetPlugin());
        node.put(CrossPluginWritePayloadKey.TARGET_ENTITY.wireName(), request.targetEntity());
        node.set(CrossPluginWritePayloadKey.RECORD.wireName(),
                request.record() == null ? mapper.createObjectNode() : request.record());
        node.put(CrossPluginWritePayloadKey.IDEMPOTENCY_KEY.wireName(), request.idempotencyKey());
        if (request.traceId() != null && !request.traceId().isBlank()) {
            node.put(CrossPluginWritePayloadKey.TRACE_ID.wireName(), request.traceId());
        }
        return node;
    }

    public static ObjectNode toPayload(ObjectMapper mapper, Applied applied) {
        ObjectNode node = mapper.createObjectNode();
        node.put(CrossPluginWritePayloadKey.EVENT_VERSION.wireName(), eventVersion(applied.eventVersion()));
        node.put(CrossPluginWritePayloadKey.REQUEST_EVENT_ID.wireName(),
                applied.requestEventId().toString());
        node.put(CrossPluginWritePayloadKey.TENANT_ID.wireName(), applied.tenantId().toString());
        node.put(CrossPluginWritePayloadKey.TARGET_PLUGIN.wireName(), applied.targetPlugin());
        node.put(CrossPluginWritePayloadKey.TARGET_ENTITY.wireName(), applied.targetEntity());
        if (applied.aggregateId() != null && !applied.aggregateId().isBlank()) {
            node.put(CrossPluginWritePayloadKey.AGGREGATE_ID.wireName(), applied.aggregateId());
        }
        node.put(CrossPluginWritePayloadKey.IDEMPOTENCY_KEY.wireName(), applied.idempotencyKey());
        return node;
    }

    public static ObjectNode toPayload(ObjectMapper mapper, Failed failed) {
        ObjectNode node = mapper.createObjectNode();
        node.put(CrossPluginWritePayloadKey.EVENT_VERSION.wireName(), eventVersion(failed.eventVersion()));
        node.put(CrossPluginWritePayloadKey.REQUEST_EVENT_ID.wireName(), failed.requestEventId().toString());
        node.put(CrossPluginWritePayloadKey.TENANT_ID.wireName(), failed.tenantId().toString());
        node.put(CrossPluginWritePayloadKey.TARGET_PLUGIN.wireName(), failed.targetPlugin());
        node.put(CrossPluginWritePayloadKey.TARGET_ENTITY.wireName(), failed.targetEntity());
        node.put(CrossPluginWritePayloadKey.ERROR_CODE.wireName(), failed.errorCode());
        node.put(CrossPluginWritePayloadKey.IDEMPOTENCY_KEY.wireName(), failed.idempotencyKey());
        return node;
    }

    public static Optional<Request> parseRequest(ObjectMapper mapper, String payload) {
        JsonNode node = read(mapper, payload);
        if (node == null) {
            return Optional.empty();
        }
        try {
            UUID eventId = uuid(node, CrossPluginWritePayloadKey.EVENT_ID);
            UUID tenantId = uuid(node, CrossPluginWritePayloadKey.TENANT_ID);
            String producer = text(node, CrossPluginWritePayloadKey.PRODUCER);
            String targetPlugin = text(node, CrossPluginWritePayloadKey.TARGET_PLUGIN);
            String targetEntity = text(node, CrossPluginWritePayloadKey.TARGET_ENTITY);
            String idempotencyKey = text(node, CrossPluginWritePayloadKey.IDEMPOTENCY_KEY);
            if (eventId == null || tenantId == null || isBlank(producer) || isBlank(targetPlugin)
                    || isBlank(targetEntity) || isBlank(idempotencyKey)) {
                return Optional.empty();
            }
            JsonNode record = node.get(CrossPluginWritePayloadKey.RECORD.wireName());
            String traceId = text(node, CrossPluginWritePayloadKey.TRACE_ID);
            return Optional.of(new Request(parsedVersion(node), eventId, tenantId, producer,
                    targetPlugin, targetEntity, record, idempotencyKey, traceId));
        } catch (RuntimeException e) {
            return Optional.empty();
        }
    }

    public static Optional<Applied> parseApplied(ObjectMapper mapper, String payload) {
        JsonNode node = read(mapper, payload);
        if (node == null) {
            return Optional.empty();
        }
        try {
            UUID requestEventId = uuid(node, CrossPluginWritePayloadKey.REQUEST_EVENT_ID);
            UUID tenantId = uuid(node, CrossPluginWritePayloadKey.TENANT_ID);
            String targetPlugin = text(node, CrossPluginWritePayloadKey.TARGET_PLUGIN);
            String targetEntity = text(node, CrossPluginWritePayloadKey.TARGET_ENTITY);
            String idempotencyKey = text(node, CrossPluginWritePayloadKey.IDEMPOTENCY_KEY);
            if (requestEventId == null || tenantId == null || isBlank(targetPlugin)
                    || isBlank(targetEntity) || isBlank(idempotencyKey)) {
                return Optional.empty();
            }
            return Optional.of(new Applied(parsedVersion(node), requestEventId, tenantId, targetPlugin,
                    targetEntity, text(node, CrossPluginWritePayloadKey.AGGREGATE_ID), idempotencyKey));
        } catch (RuntimeException e) {
            return Optional.empty();
        }
    }

    public static Optional<Failed> parseFailed(ObjectMapper mapper, String payload) {
        JsonNode node = read(mapper, payload);
        if (node == null) {
            return Optional.empty();
        }
        try {
            UUID requestEventId = uuid(node, CrossPluginWritePayloadKey.REQUEST_EVENT_ID);
            UUID tenantId = uuid(node, CrossPluginWritePayloadKey.TENANT_ID);
            String targetPlugin = text(node, CrossPluginWritePayloadKey.TARGET_PLUGIN);
            String targetEntity = text(node, CrossPluginWritePayloadKey.TARGET_ENTITY);
            String errorCode = text(node, CrossPluginWritePayloadKey.ERROR_CODE);
            String idempotencyKey = text(node, CrossPluginWritePayloadKey.IDEMPOTENCY_KEY);
            if (requestEventId == null || tenantId == null || isBlank(targetPlugin)
                    || isBlank(targetEntity) || isBlank(errorCode) || isBlank(idempotencyKey)) {
                return Optional.empty();
            }
            return Optional.of(new Failed(parsedVersion(node), requestEventId, tenantId, targetPlugin,
                    targetEntity, errorCode, idempotencyKey));
        } catch (RuntimeException e) {
            return Optional.empty();
        }
    }

    /** Legacy messages without {@code event_version} are read as 1.0. */
    private static String parsedVersion(JsonNode node) {
        String version = text(node, CrossPluginWritePayloadKey.EVENT_VERSION);
        return isBlank(version) ? CURRENT_EVENT_VERSION : version;
    }

    private static String eventVersion(String version) {
        return isBlank(version) ? CURRENT_EVENT_VERSION : version;
    }

    private static JsonNode read(ObjectMapper mapper, String payload) {
        if (payload == null || payload.isBlank()) {
            return null;
        }
        try {
            return mapper.readTree(payload);
        } catch (Exception e) {
            return null;
        }
    }

    private static UUID uuid(JsonNode node, CrossPluginWritePayloadKey key) {
        String value = text(node, key);
        return isBlank(value) ? null : UUID.fromString(value);
    }

    private static String text(JsonNode node, CrossPluginWritePayloadKey key) {
        JsonNode value = node.get(key.wireName());
        return value == null || value.isNull() ? null : value.asText();
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
