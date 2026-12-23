package com.vn9melody.openerp.plugins.inappnotification;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vn9melody.openerp.plugin.sdk.event.ModuleDomainEvent;
import com.vn9melody.openerp.plugins.inappnotification.service.CrmNotificationEventHandler;
import com.vn9melody.openerp.plugins.inappnotification.support.NotificationTestEnv;
import com.vn9melody.openerp.plugins.inappnotification.support.TestModuleStatusPort;
import com.vn9melody.openerp.plugins.inappnotification.support.TestTenantSupport;
import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * TASK-807 integration tests for the in-app-notification CRM event consumer
 * (ADR-S14-002 1.1 §6) on real PostgreSQL 16 + Redis: all 7 CRM event types,
 * per-recipient notifications, i18n/business-param rendering without UUIDs or
 * technical labels, idempotent replay by event_id, severity mapping, rollback,
 * and module-disabled skip.
 */
@QuarkusTest
@QuarkusTestResource(NotificationTestEnv.class)
class CrmNotificationEventHandlerIntegrationTest {

    @Inject
    CrmNotificationEventHandler handler;

    @Inject
    TestTenantSupport support;

    @AfterEach
    void resetModuleStatus() {
        TestModuleStatusPort.enableAll();
    }

    @Test
    @DisplayName("all 7 CRM event types create one notification per recipient with i18n copy and business params")
    void handlesAllSevenCrmEventTypes() {
        List<EventCase> cases = List.of(
                new EventCase("crm.lead.sla_warning", "CRM_LEAD_SLA_WARNING", "LEAD-001", "WARNING",
                        Map.of("hours_left", 2), "Cảnh báo SLA tiềm năng", "LEAD-001", "2", "WARN"),
                new EventCase("crm.lead.sla_breached", "CRM_LEAD_SLA_BREACHED", "LEAD-002", "CRITICAL",
                        Map.of(), "Vi phạm SLA tiềm năng", "LEAD-002", null, "ERROR"),
                new EventCase("crm.contract.renewal_due", "CRM_CONTRACT_RENEWAL_DUE", "HD-2026-001", "INFO",
                        Map.of("days_left", 5), "Hợp đồng sắp hết hạn", "HD-2026-001", "5", "INFO"),
                new EventCase("crm.receivable.overdue", "CRM_RECEIVABLE_OVERDUE", "CN-0007", "WARNING",
                        Map.of("aging_bucket", "31-60"), "Công nợ quá hạn", "CN-0007", "31-60", "WARN"),
                new EventCase("crm.ticket.sla_warning", "CRM_TICKET_SLA_WARNING", "TKT-101", "WARNING",
                        Map.of("hours_left", 3), "Cảnh báo SLA ticket", "TKT-101", "3", "WARN"),
                new EventCase("crm.ticket.sla_breached", "CRM_TICKET_SLA_BREACHED", "TKT-102", "CRITICAL",
                        Map.of(), "Vi phạm SLA ticket", "TKT-102", null, "ERROR"),
                new EventCase("crm.csat.requested", "CRM_CSAT_REQUESTED", "TKT-103", "INFO",
                        Map.of("count", 1), "Yêu cầu khảo sát hài lòng", "TKT-103", null, "INFO"));

        for (EventCase item : cases) {
            UUID tenantId = UUID.randomUUID();
            UUID recipientA = UUID.randomUUID();
            UUID recipientB = UUID.randomUUID();
            UUID eventId = UUID.randomUUID();
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("notification_type", item.typeCode());
            payload.put("recipient_user_ids", List.of(recipientA.toString(), recipientB.toString()));
            payload.put("entity_type", "CRM_TEST");
            payload.put("entity_id", UUID.randomUUID().toString());
            payload.put("entity_code", item.entityCode());
            payload.put("severity", item.severity());
            payload.put("due_at", "2026-12-23T09:00:00Z");
            payload.put("params", item.params());

            ModuleDomainEvent event = event(tenantId, eventId, item.eventType(), payload);
            support.inTenant(tenantId, UUID.randomUUID(), () -> {
                assertTrue(handler.supports(event), "handler must support " + item.eventType());
                handler.handle(event);
                return null;
            });

            assertEquals(2L, support.count(
                    "SELECT count(*) FROM plg_in_app_notification_notifications WHERE tenant_id = ?",
                    tenantId), item.eventType());
            for (UUID recipient : List.of(recipientA, recipientB)) {
                String title = support.stringValue(
                        "SELECT title FROM plg_in_app_notification_notifications "
                                + "WHERE tenant_id = ? AND recipient_id = ?", tenantId, recipient);
                String body = support.stringValue(
                        "SELECT body FROM plg_in_app_notification_notifications "
                                + "WHERE tenant_id = ? AND recipient_id = ?", tenantId, recipient);
                String level = support.stringValue(
                        "SELECT level FROM plg_in_app_notification_notifications "
                                + "WHERE tenant_id = ? AND recipient_id = ?", tenantId, recipient);
                String recipientText = support.stringValue(
                        "SELECT recipient_text FROM plg_in_app_notification_notifications "
                                + "WHERE tenant_id = ? AND recipient_id = ?", tenantId, recipient);
                assertEquals(item.expectedTitle(), title, item.eventType());
                assertTrue(body.contains(item.entityCode()), item.eventType());
                if (item.expectedParam() != null) {
                    assertTrue(body.contains(item.expectedParam()), item.eventType());
                }
                assertEquals(item.expectedLevel(), level, item.eventType());
                assertEquals("", recipientText, item.eventType());
                assertNoUuidOrTechnicalLabel(title, item.eventType());
                assertNoUuidOrTechnicalLabel(body, item.eventType());
                assertNull(support.stringValue(
                        "SELECT read_at::text FROM plg_in_app_notification_notifications "
                                + "WHERE tenant_id = ? AND recipient_id = ?", tenantId, recipient));
            }
            assertEquals(2L, support.count(
                    "SELECT count(DISTINCT id) FROM plg_in_app_notification_notifications WHERE tenant_id = ?",
                    tenantId));
        }
    }

    @Test
    @DisplayName("replaying the same event_id is idempotent and creates no duplicate notification")
    void replayByEventIdIsIdempotent() {
        UUID tenantId = UUID.randomUUID();
        UUID recipient = UUID.randomUUID();
        UUID eventId = UUID.randomUUID();
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("notification_type", "CRM_TICKET_SLA_BREACHED");
        payload.put("recipient_user_ids", List.of(recipient.toString()));
        payload.put("entity_code", "TKT-500");
        payload.put("severity", "CRITICAL");
        ModuleDomainEvent event = event(tenantId, eventId, "crm.ticket.sla_breached", payload);

        for (int i = 0; i < 3; i++) {
            support.inTenant(tenantId, UUID.randomUUID(), () -> {
                handler.handle(event);
                return null;
            });
        }
        assertEquals(1L, support.count(
                "SELECT count(*) FROM plg_in_app_notification_notifications WHERE tenant_id = ?",
                tenantId));
        assertEquals(1L, support.count(
                "SELECT count(*) FROM plg_in_app_notification_notifications WHERE tenant_id = ? AND recipient_id = ?",
                tenantId, recipient));

        UUID secondRecipient = UUID.randomUUID();
        Map<String, Object> payload2 = new LinkedHashMap<>(payload);
        payload2.put("recipient_user_ids", List.of(secondRecipient.toString()));
        support.inTenant(tenantId, UUID.randomUUID(), () -> {
            handler.handle(event(tenantId, eventId, "crm.ticket.sla_breached", payload2));
            return null;
        });
        assertEquals(2L, support.count(
                "SELECT count(*) FROM plg_in_app_notification_notifications WHERE tenant_id = ?",
                tenantId));
    }

    @Test
    @DisplayName("English payload renders English copy; UUID-like entity_code/entity_id never appear in copy")
    void rendersEnglishAndNeverLeaksUuids() {
        UUID tenantId = UUID.randomUUID();
        UUID recipient = UUID.randomUUID();
        UUID recordId = UUID.randomUUID();
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("notification_type", "CRM_LEAD_SLA_WARNING");
        payload.put("recipient_user_ids", List.of(recipient.toString()));
        payload.put("entity_type", "CRM_LEAD");
        payload.put("entity_id", recordId.toString());
        payload.put("entity_code", UUID.randomUUID().toString());
        payload.put("severity", "WARNING");
        payload.put("language", "en");
        payload.put("params", Map.of("hours_left", 4));

        ModuleDomainEvent event = event(tenantId, UUID.randomUUID(), "crm.lead.sla_warning", payload);
        support.inTenant(tenantId, UUID.randomUUID(), () -> {
            handler.handle(event);
            return null;
        });
        String title = support.stringValue(
                "SELECT title FROM plg_in_app_notification_notifications WHERE tenant_id = ? AND recipient_id = ?",
                tenantId, recipient);
        String body = support.stringValue(
                "SELECT body FROM plg_in_app_notification_notifications WHERE tenant_id = ? AND recipient_id = ?",
                tenantId, recipient);
        assertEquals("Lead SLA warning", title);
        assertTrue(body.contains("Lead - is approaching its response deadline (4 hours left)."));
        assertFalse(body.contains(recordId.toString()));
        assertFalse(body.contains("crm."));
        assertFalse(body.contains("notification."));
    }

    @Test
    @DisplayName("events without recipients or with unknown type are ignored; supports() filters event types")
    void ignoresUnknownEventsAndMissingRecipients() {
        UUID tenantId = UUID.randomUUID();
        UUID recipient = UUID.randomUUID();
        Map<String, Object> noRecipient = new LinkedHashMap<>();
        noRecipient.put("notification_type", "CRM_CSAT_REQUESTED");
        noRecipient.put("entity_code", "TKT-1");
        support.inTenant(tenantId, UUID.randomUUID(), () -> {
            handler.handle(event(tenantId, UUID.randomUUID(), "crm.csat.requested", noRecipient));
            return null;
        });
        assertEquals(0L, support.count(
                "SELECT count(*) FROM plg_in_app_notification_notifications WHERE tenant_id = ?",
                tenantId));

        ModuleDomainEvent unknown = event(tenantId, UUID.randomUUID(), "crm.unknown.event",
                Map.of("recipient_user_ids", List.of(recipient.toString())));
        assertFalse(handler.supports(unknown));
        support.inTenant(tenantId, UUID.randomUUID(), () -> {
            handler.handle(unknown);
            return null;
        });
        assertEquals(0L, support.count(
                "SELECT count(*) FROM plg_in_app_notification_notifications WHERE tenant_id = ?",
                tenantId));
    }

    @Test
    @DisplayName("module disabled skips notification creation; rollback leaves no notification")
    void moduleDisabledAndRollback() {
        UUID tenantId = UUID.randomUUID();
        UUID recipient = UUID.randomUUID();
        UUID eventId = UUID.randomUUID();
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("notification_type", "CRM_CONTRACT_RENEWAL_DUE");
        payload.put("recipient_user_ids", List.of(recipient.toString()));
        payload.put("entity_code", "HD-9");
        payload.put("params", Map.of("days_left", 7));
        ModuleDomainEvent event = event(tenantId, eventId, "crm.contract.renewal_due", payload);

        TestModuleStatusPort.disable("in-app-notification");
        try {
            support.inTenant(tenantId, UUID.randomUUID(), () -> {
                handler.handle(event);
                return null;
            });
            assertEquals(0L, support.count(
                    "SELECT count(*) FROM plg_in_app_notification_notifications WHERE tenant_id = ?",
                    tenantId));
        } finally {
            TestModuleStatusPort.enableAll();
        }

        support.inTenantRollback(tenantId, UUID.randomUUID(), () -> handler.handle(event));
        assertEquals(0L, support.count(
                "SELECT count(*) FROM plg_in_app_notification_notifications WHERE tenant_id = ?",
                tenantId));

        support.inTenant(tenantId, UUID.randomUUID(), () -> {
            handler.handle(event);
            return null;
        });
        assertEquals(1L, support.count(
                "SELECT count(*) FROM plg_in_app_notification_notifications WHERE tenant_id = ?",
                tenantId));
    }

    private static void assertNoUuidOrTechnicalLabel(String text, String eventType) {
        assertFalse(text == null || text.isBlank(), eventType);
        assertFalse(text.matches(".*[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}.*"),
                "copy must not expose UUIDs: " + text);
        assertFalse(text.contains("crm."), "copy must not expose event type: " + text);
        assertFalse(text.contains("notification."), "copy must not expose i18n keys: " + text);
        assertFalse(text.contains("{{"), "copy must not expose template placeholders: " + text);
    }

    private static ModuleDomainEvent event(UUID tenantId, UUID eventId, String eventType,
                                           Map<String, Object> payload) {
        return new ModuleDomainEvent(UUID.randomUUID(), tenantId, eventId, eventType, "crm",
                "CRM", UUID.randomUUID().toString(), payload, 0);
    }

    private record EventCase(String eventType, String typeCode, String entityCode, String severity,
                             Map<String, Object> params, String expectedTitle, String expectedEntity,
                             String expectedParam, String expectedLevel) {
    }
}
