package com.vn9melody.openerp.modules.eventhub.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.protobuf.InvalidProtocolBufferException;
import com.google.protobuf.util.JsonFormat;
import com.vn9melody.openerp.core.tenancy.TenantJpaContext;
import com.vn9melody.openerp.modules.eventhub.model.PluginEvent;
import com.vn9melody.openerp.modules.eventhub.model.PluginEventDelivery;
import com.vn9melody.openerp.modules.eventhub.outbox.EventOutbox;
import com.vn9melody.openerp.modules.eventhub.outbox.OutboxEventType;
import com.vn9melody.openerp.plugin.sdk.crossplugin.v1.EventDeliveryEnvelope;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * TASK-645 D2/X4-X6/X11: the event relay writes a typed
 * {@code EventDeliveryEnvelope} to the transactional outbox on real PostgreSQL
 * instead of POSTing business data to a plugin HTTP endpoint. No H2, no mock DB.
 */
@QuarkusTest
class PluginEventHubOutboxTest {

    private static final UUID TENANT = UUID.fromString("bbbbaaaa-8888-4111-8111-111111111111");
    private static final UUID EVENT = UUID.fromString("ccccaaaa-8888-4111-8111-111111111111");
    private static final UUID DELIVERY = UUID.fromString("ddddaaaa-8888-4111-8111-111111111111");
    private static final UUID GENERIC_EVENT = UUID.fromString("eeeeaaaa-8888-4111-8111-111111111111");
    private static final UUID GENERIC_DELIVERY = UUID.fromString("ffffffff-8888-4111-8111-111111111111");

    @Inject
    PluginEventHubService hub;

    @AfterEach
    void cleanUp() {
        TenantJpaContext.runWithPlatformContext(() -> QuarkusTransaction.requiringNew().run(() -> {
            EventOutbox.deleteById(DELIVERY);
            EventOutbox.deleteById(GENERIC_DELIVERY);
            PluginEventDelivery.deleteById(DELIVERY);
            PluginEventDelivery.deleteById(GENERIC_DELIVERY);
            PluginEvent.deleteById(EVENT);
            PluginEvent.deleteById(GENERIC_EVENT);
        }));
    }

    @Test
    @DisplayName("relay delivery persists a typed envelope in the outbox and settles as delivered")
    void deliveryIsWrittenToOutbox() throws InvalidProtocolBufferException {
        Outcome outcome = TenantJpaContext.withPlatformContext(() ->
                QuarkusTransaction.requiringNew().call(() -> {
                    PluginEvent event = event();
                    event.persist();
                    PluginEventDelivery delivery = delivery();
                    delivery.persist();
                    String status = hub.deliverOverOutbox(event, delivery);
                    EventOutbox row = EventOutbox.findById(DELIVERY);
                    assertNotNull(row, "outbox row must be persisted in the caller transaction");
                    return new Outcome(status, row.eventType, row.idempotencyKey, row.payload);
                }));

        assertEquals(PluginEventDelivery.STATUS_DELIVERED, outcome.status());
        assertEquals(OutboxEventType.PLUGIN_BUSINESS_EVENT.wireName(), outcome.eventType());
        assertEquals(DELIVERY.toString(), outcome.idempotencyKey());

        EventDeliveryEnvelope.Builder parsed = EventDeliveryEnvelope.newBuilder();
        JsonFormat.parser().merge(outcome.payload(), parsed);
        EventDeliveryEnvelope envelope = parsed.build();
        assertEquals(DELIVERY.toString(), envelope.getEventDeliveryId());
        assertEquals("workflow.instance.completed", envelope.getEvent());
        assertEquals("employee", envelope.getSourcePlugin());
        assertEquals("employee", envelope.getEntity());
        assertEquals("employee-645", envelope.getAggregateId());
        assertTrue(envelope.hasWorkflowInstanceCompleted());
        assertEquals("CR-645", envelope.getWorkflowInstanceCompleted().getChangeRequestId());
    }

    @Test
    @DisplayName("generic business events keep the typed PluginBusinessEvent oneof branch")
    void genericEventUsesBusinessEnvelope() throws InvalidProtocolBufferException {
        Outcome outcome = TenantJpaContext.withPlatformContext(() ->
                QuarkusTransaction.requiringNew().call(() -> {
                    PluginEvent event = event();
                    event.id = GENERIC_EVENT;
                    event.eventType = "employee.profile.changed";
                    event.idempotencyKey = "s21-645-generic";
                    event.persist();
                    PluginEventDelivery delivery = delivery();
                    delivery.id = GENERIC_DELIVERY;
                    delivery.eventId = GENERIC_EVENT;
                    delivery.persist();
                    String status = hub.deliverOverOutbox(event, delivery);
                    EventOutbox row = EventOutbox.findById(GENERIC_DELIVERY);
                    assertNotNull(row);
                    return new Outcome(status, row.eventType, row.idempotencyKey, row.payload);
                }));

        assertEquals(PluginEventDelivery.STATUS_DELIVERED, outcome.status());
        EventDeliveryEnvelope.Builder parsed = EventDeliveryEnvelope.newBuilder();
        JsonFormat.parser().merge(outcome.payload(), parsed);
        EventDeliveryEnvelope envelope = parsed.build();
        assertTrue(envelope.hasPluginBusinessEvent());
        assertEquals("employee.profile.changed", envelope.getPluginBusinessEvent().getEventType());
        assertTrue(envelope.getPluginBusinessEvent().getTypedPayload().toStringUtf8().contains("CR-645"));
    }

    private static PluginEvent event() {
        PluginEvent event = new PluginEvent();
        event.id = EVENT;
        event.tenantId = TENANT;
        event.sourcePlugin = "employee";
        event.eventType = "workflow.instance.completed";
        event.entity = "employee";
        event.aggregateId = "employee-645";
        event.payload = "{\"change_request_id\":\"CR-645\"}";
        event.idempotencyKey = "s21-645-event";
        return event;
    }

    private static PluginEventDelivery delivery() {
        PluginEventDelivery delivery = new PluginEventDelivery();
        delivery.id = DELIVERY;
        delivery.eventId = EVENT;
        delivery.tenantId = TENANT;
        delivery.targetPlugin = "attendance";
        return delivery;
    }

    private record Outcome(String status, String eventType, String idempotencyKey, String payload) {}
}
