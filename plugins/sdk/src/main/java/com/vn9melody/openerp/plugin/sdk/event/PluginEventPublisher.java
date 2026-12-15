package com.vn9melody.openerp.plugin.sdk.event;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.protobuf.ByteString;
import com.vn9melody.openerp.plugin.sdk.crossplugin.v1.EventDeliveryEnvelope;
import com.vn9melody.openerp.plugin.sdk.crossplugin.v1.PluginBusinessEvent;
import com.vn9melody.openerp.plugin.sdk.runtime.TenantContext;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Instance;
import jakarta.inject.Inject;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.UUID;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

/**
 * Typed business-event publisher for plugins (Sprint 21 reopen, TASK-641;
 * ADR-S21-004 1.4 §4.2 X11; DES-API 1.7 §20.3).
 *
 * <p>The former implementation POSTed a free-form JSON body to a Core REST
 * event endpoint with a service/fanout token — a REST data call-site carrying
 * business payload, now removed. This publisher builds
 * a typed {@link EventDeliveryEnvelope} (canonical {@code cross_plugin_v1.proto},
 * {@code plugin_business_event} oneof) and hands it to a {@link PluginEventTransport}
 * that publishes to Kafka topic {@code openerp.events} through the transactional
 * outbox. Tenant/source come from the verified request context, never from a
 * client-declared header, and every envelope carries a deterministic
 * {@code event_delivery_id} so the Core inbox deduplicates redelivery.</p>
 *
 * <p>Publishing stays best-effort: a missing transport or a publish failure is
 * logged and dropped, never propagated into the business action. Logs carry
 * only the event type and delivery id — never the payload (which may contain
 * PII).</p>
 */
@ApplicationScoped
public class PluginEventPublisher {

    private static final Logger LOG = Logger.getLogger(PluginEventPublisher.class);

    /**
     * Transport seam implemented by the plugin runtime's outbox/Kafka adapter.
     * The SDK owns the typed envelope contract; the runtime owns the broker.
     */
    public interface PluginEventTransport {
        /** @return true when a NEW delivery was accepted; false on duplicate/skip. */
        boolean publish(EventDeliveryEnvelope envelope, UUID tenantId);
    }

    @Inject
    ObjectMapper objectMapper;

    @Inject
    TenantContext tenantContext;

    @Inject
    Instance<PluginEventTransport> transports;

    @ConfigProperty(name = "plugin.key", defaultValue = "")
    String pluginKey;

    /** Test seam; production resolves the single CDI transport bean. */
    volatile PluginEventTransport transportOverride;

    public PluginEventPublisher() {
    }

    public PluginEventPublisher(ObjectMapper objectMapper, TenantContext tenantContext,
                                String pluginKey) {
        this.objectMapper = objectMapper;
        this.tenantContext = tenantContext;
        this.pluginKey = pluginKey;
    }

    public void setTransportOverride(PluginEventTransport transportOverride) {
        this.transportOverride = transportOverride;
    }

    /** Returns true when Core accepted a NEW event; false on duplicate/skip/failure. */
    public boolean publish(String eventType, String entity, String aggregateId,
                           Object payload, String idempotencyKey) {
        if (eventType == null || eventType.isBlank()) {
            return false;
        }
        EventDeliveryEnvelope envelope;
        try {
            envelope = envelope(eventType, entity, aggregateId, payload, idempotencyKey);
        } catch (Exception e) {
            LOG.warnf("Event %s could not be serialized as a typed envelope: %s",
                    eventType, e.getMessage());
            return false;
        }
        PluginEventTransport transport = resolveTransport();
        if (transport == null) {
            LOG.debugf("Event %s skipped: no Kafka/outbox transport configured", eventType);
            return false;
        }
        UUID tenantId = tenantContext == null ? null : tenantContext.tenantId();
        try {
            return transport.publish(envelope, tenantId);
        } catch (RuntimeException e) {
            LOG.warnf("Event %s publish failed delivery_id=%s: %s",
                    eventType, envelope.getEventDeliveryId(), e.getMessage());
            return false;
        }
    }

    /** Builds the typed oneof envelope; deterministic delivery id = idempotency. */
    public EventDeliveryEnvelope envelope(String eventType, String entity, String aggregateId,
                                          Object payload, String idempotencyKey) throws Exception {
        byte[] typedPayload = objectMapper.writeValueAsBytes(payload == null ? Map.of() : payload);
        UUID deliveryId = deliveryId(eventType, entity, aggregateId, typedPayload, idempotencyKey);
        PluginBusinessEvent business = PluginBusinessEvent.newBuilder()
                .setEventType(eventType)
                .setEntity(entity == null ? "" : entity)
                .setAggregateId(aggregateId == null ? "" : aggregateId)
                .setTypedPayload(ByteString.copyFrom(typedPayload))
                .build();
        return EventDeliveryEnvelope.newBuilder()
                .setEventDeliveryId(deliveryId.toString())
                .setEvent(eventType)
                .setSourcePlugin(pluginKey == null ? "" : pluginKey)
                .setEntity(entity == null ? "" : entity)
                .setAggregateId(aggregateId == null ? "" : aggregateId)
                .setPluginBusinessEvent(business)
                .build();
    }

    private PluginEventTransport resolveTransport() {
        if (transportOverride != null) {
            return transportOverride;
        }
        return transports == null || transports.isUnsatisfied() ? null : transports.get();
    }

    private static UUID deliveryId(String eventType, String entity, String aggregateId,
                                   byte[] typedPayload, String idempotencyKey) {
        if (idempotencyKey != null && !idempotencyKey.isBlank()) {
            String key = idempotencyKey.trim();
            try {
                return UUID.fromString(key);
            } catch (IllegalArgumentException ignored) {
                return UUID.nameUUIDFromBytes(key.getBytes(StandardCharsets.UTF_8));
            }
        }
        String seed = eventType + "|" + (entity == null ? "" : entity) + "|"
                + (aggregateId == null ? "" : aggregateId) + "|"
                + UUID.nameUUIDFromBytes(typedPayload).toString();
        return UUID.nameUUIDFromBytes(seed.getBytes(StandardCharsets.UTF_8));
    }
}
