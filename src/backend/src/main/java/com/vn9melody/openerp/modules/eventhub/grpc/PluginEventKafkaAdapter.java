package com.vn9melody.openerp.modules.eventhub.grpc;

import com.fasterxml.jackson.databind.JsonNode;
import com.vn9melody.openerp.core.api.ApiException;
import com.vn9melody.openerp.modules.eventhub.outbox.OutboxEventType;
import com.vn9melody.openerp.modules.eventhub.outbox.OutboxService;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import java.util.UUID;

/**
 * X11 replacement for the removed HTTP plugin-event publish path (ADR-S21-004
 * 1.2 §4.2.1/§4.3; DES-API 1.7 §20.3). Plugins publish typed business events to
 * {@code openerp.events} through the transactional outbox instead of POSTing a
 * payload to a Core REST resource. Payload is a typed DTO, never a free-form
 * table/column/SQL descriptor; tenant/source come from verified metadata.
 */
@ApplicationScoped
public class PluginEventKafkaAdapter {

    /** Verified metadata supplied by the gRPC identity interceptor. */
    public record GrpcCaller(UUID tenantId, String pluginKey, String traceId) {
        public GrpcCaller {
            if (tenantId == null) {
                throw new ApiException(401, "TENANT_CONTEXT_REQUIRED", "tenant metadata is required");
            }
            if (pluginKey == null || pluginKey.isBlank()) {
                throw new ApiException(401, "UNAUTHORIZED", "plugin_key metadata is required");
            }
        }
    }

    /** Mirrors proto {@code PluginBusinessEvent} plus envelope delivery id. */
    public record BusinessEvent(UUID eventDeliveryId, String eventType, String entity,
                                String aggregateId, JsonNode typedPayload) {}

    /** Mirrors the old publish result: idempotent duplicate returns the original id. */
    public record PublishAck(UUID eventId, boolean created) {}

    @Inject
    OutboxService outboxService;

    @Transactional
    public PublishAck publish(GrpcCaller caller, BusinessEvent event) {
        if (event == null || event.eventType() == null || event.eventType().isBlank()) {
            throw new ApiException(400, "EVENT_TYPE_REQUIRED", "event_type is required");
        }
        if (event.eventDeliveryId() == null) {
            throw new ApiException(400, "EVENT_DELIVERY_ID_REQUIRED", "event_delivery_id is required");
        }
        UUID eventId = event.eventDeliveryId();
        UUID persisted = outboxService.enqueue(eventId, caller.tenantId(),
                OutboxEventType.PLUGIN_BUSINESS_EVENT, event.entity(),
                event.aggregateId(), event,
                event.eventDeliveryId().toString());
        return new PublishAck(eventId, persisted != null);
    }
}
