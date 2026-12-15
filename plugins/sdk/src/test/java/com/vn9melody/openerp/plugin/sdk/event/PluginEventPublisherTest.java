package com.vn9melody.openerp.plugin.sdk.event;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vn9melody.openerp.plugin.sdk.crossplugin.v1.EventDeliveryEnvelope;
import com.vn9melody.openerp.plugin.sdk.runtime.TenantContext;
import java.lang.reflect.Field;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;

/**
 * TASK-641 / X11: the plugin event publisher produces a typed
 * {@link EventDeliveryEnvelope} for the Kafka/outbox data plane. No HTTP client,
 * no fanout token — verified by source grep in the handoff. Real broker delivery
 * is covered by the Core outbox integration test.
 */
class PluginEventPublisherTest {

    private static final TenantContext CONTEXT = tenantContext(
            UUID.fromString("00000000-0000-4000-a000-000000000001"));

    private PluginEventPublisher publisher() {
        return new PluginEventPublisher(new ObjectMapper(), CONTEXT, "form");
    }

    @Test
    void envelopeIsTypedWithBusinessEventOneof() throws Exception {
        EventDeliveryEnvelope envelope = publisher().envelope(
                "workflow.instance.completed", "WorkflowInstance", "inst-1",
                Map.of("change_request_id", "cr-1"), "idem-1");

        assertNotNull(envelope);
        assertTrue(envelope.hasPluginBusinessEvent());
        assertEquals(EventDeliveryEnvelope.PayloadCase.PLUGIN_BUSINESS_EVENT,
                envelope.getPayloadCase());
        assertEquals("workflow.instance.completed", envelope.getEvent());
        assertEquals("form", envelope.getSourcePlugin());
        assertEquals("WorkflowInstance", envelope.getEntity());
        assertEquals("inst-1", envelope.getAggregateId());
        assertArrayEquals(new ObjectMapper().writeValueAsBytes(Map.of("change_request_id", "cr-1")),
                envelope.getPluginBusinessEvent().getTypedPayload().toByteArray());
    }

    @Test
    void deliveryIdIsDeterministicForIdempotency() throws Exception {
        PluginEventPublisher publisher = publisher();
        EventDeliveryEnvelope first = publisher.envelope("e", "Entity", "a", Map.of("k", "v"), "idem-key");
        EventDeliveryEnvelope replay = publisher.envelope("e", "Entity", "a", Map.of("k", "v"), "idem-key");
        EventDeliveryEnvelope other = publisher.envelope("e", "Entity", "a", Map.of("k", "v"), "other-key");
        assertEquals(first.getEventDeliveryId(), replay.getEventDeliveryId());
        assertFalse(first.getEventDeliveryId().equals(other.getEventDeliveryId()));
        assertNotNull(UUID.fromString(first.getEventDeliveryId()));
    }

    @Test
    void missingIdempotencyKeyStillYieldsStableDeliveryId() throws Exception {
        PluginEventPublisher publisher = publisher();
        String one = publisher.envelope("e", "E", "a", Map.of("x", 1), null).getEventDeliveryId();
        String two = publisher.envelope("e", "E", "a", Map.of("x", 1), "  ").getEventDeliveryId();
        assertEquals(one, two);
    }

    @Test
    void publishDelegatesToKafkaOutboxTransportWithVerifiedTenant() {
        PluginEventPublisher publisher = publisher();
        AtomicReference<EventDeliveryEnvelope> delivered = new AtomicReference<>();
        AtomicReference<UUID> tenant = new AtomicReference<>();
        publisher.setTransportOverride((envelope, tenantId) -> {
            delivered.set(envelope);
            tenant.set(tenantId);
            return true;
        });

        assertTrue(publisher.publish("e", "E", "a", Map.of("k", "v"), "idem-1"));
        assertNotNull(delivered.get());
        assertEquals("e", delivered.get().getEvent());
        assertEquals(CONTEXT.tenantId(), tenant.get());
    }

    @Test
    void duplicateAndMissingTransportAreBestEffort() {
        PluginEventPublisher publisher = publisher();
        publisher.setTransportOverride((envelope, tenantId) -> false);
        assertFalse(publisher.publish("e", "E", "a", Map.of(), "idem-2"),
                "duplicate delivery returns false");
        assertFalse(publisher.publish(null, "E", "a", Map.of(), "x"),
                "blank event type is rejected without a transport call");

        // No transport configured: publish is skipped, never throws.
        PluginEventPublisher noTransport = publisher();
        assertFalse(noTransport.publish("e", "E", "a", Map.of(), "idem-4"));
    }

    private static TenantContext tenantContext(UUID tenantId) {
        TenantContext context = new TenantContext();
        try {
            Field field = TenantContext.class.getDeclaredField("tenantId");
            field.setAccessible(true);
            field.set(context, tenantId);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
        return context;
    }
}
