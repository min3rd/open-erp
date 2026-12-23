package com.vn9melody.openerp.plugins.crm;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vn9melody.openerp.plugins.crm.support.CrmTestDb;
import com.vn9melody.openerp.plugins.crm.support.CrmTestEnv809;
import com.vn9melody.openerp.plugins.crm.support.CrmTestModuleEventPublisher;
import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.response.Response;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * TASK-809 — Group K Support tickets, SLA pause/resume, warning/breach events
 * and CSAT lifecycle (enabled/disabled tenant) on real PostgreSQL 16 + Redis,
 * plus lead SLA outbox events.
 */
@QuarkusTest
@QuarkusTestResource(value = CrmTestEnv809.class, restrictToAnnotatedClass = true)
class CrmTicketApiIntegrationTest extends CrmFlowTestBase {

    @Test
    @DisplayName("Ticket lifecycle, assign, SLA pause/resume, close triggers CSAT, one-time response, subresources")
    void ticketLifecyclePauseResumeCloseAndCsat() {
        addEmployee(otherActorId, "NV002", "Nguyễn Văn B");
        String accountId = createAccount("Công ty Hỗ Trợ", null);
        Map<String, Object> ticket = assertSingle(allPerms().body(map(
            "account_id", accountId, "subject", "Không kết nối được thiết bị",
            "description", "Thiết bị báo lỗi kết nối", "priority", "HIGH"))
            .post("/api/v1/crm/tickets"), "CRM_TICKET_CREATED");
        String ticketId = String.valueOf(ticket.get("id"));
        assertTrue(String.valueOf(ticket.get("ticket_code")).startsWith("TKT-"));
        assertEquals("NEW", ticket.get("status"));
        assertEquals("ON_TRACK", ticket.get("sla_state"));
        assertNotNull(ticket.get("first_response_due_at"));
        assertNotNull(ticket.get("resolution_due_at"));
        Map<String, Object> slaEvents = assertPaged(allPerms().get("/api/v1/crm/tickets/"
            + ticketId + "/sla-events"), "CRM_TICKET_SLA_EVENT_LIST_SUCCESS");
        assertEquals(1, ((Number) slaEvents.get("total_items")).intValue());

        Map<String, Object> assigned = assertSingle(allPerms().body(map(
            "assignee_employee_id", otherActorId.toString(), "note", "giao xử lý"))
            .post("/api/v1/crm/tickets/" + ticketId + "/assign"), "CRM_TICKET_ASSIGNED");
        assertEquals("OPEN", assigned.get("status"));
        assertEquals(otherActorId.toString(), assigned.get("assignee_employee_id"));
        assertNotNull(assigned.get("assignee_display"));

        Map<String, Object> inProgress = assertSingle(allPerms().body(map(
            "status", "IN_PROGRESS", "note", "đang xử lý"))
            .post("/api/v1/crm/tickets/" + ticketId + "/status"),
            "CRM_TICKET_STATUS_UPDATED");
        assertNotNull(inProgress.get("first_responded_at"));
        Map<String, Object> waiting = assertSingle(allPerms().body(map(
            "status", "WAITING_CUSTOMER")).post("/api/v1/crm/tickets/" + ticketId + "/status"),
            "CRM_TICKET_STATUS_UPDATED");
        assertEquals("PAUSED", waiting.get("sla_state"));
        assertNotNull(waiting.get("paused_at"));
        Map<String, Object> resumed = assertSingle(allPerms().body(map(
            "status", "IN_PROGRESS")).post("/api/v1/crm/tickets/" + ticketId + "/status"),
            "CRM_TICKET_STATUS_UPDATED");
        assertNull(resumed.get("paused_at"));
        assertNotNull(resumed.get("paused_total_seconds"));
        assertError(allPerms().body(map("status", "CLOSED"))
            .post("/api/v1/crm/tickets/" + ticketId + "/status"), 409,
            "CRM_TICKET_INVALID_TRANSITION");
        assertError(allPerms().body(map("status", "BAD"))
            .post("/api/v1/crm/tickets/" + ticketId + "/status"), 400, "CRM_INVALID_ENUM");
        Map<String, Object> events = assertPaged(allPerms().get("/api/v1/crm/tickets/" + ticketId
            + "/sla-events"), "CRM_TICKET_SLA_EVENT_LIST_SUCCESS");
        assertEquals(4, ((Number) events.get("total_items")).intValue());
        List<String> eventTypes = CrmTestDb.queryStrings("SELECT event_type FROM "
            + "crm_ticket_sla_events WHERE tenant_id = ? AND ticket_id = ? ORDER BY occurred_at",
            tenantId, UUID.fromString(ticketId));
        assertTrue(eventTypes.containsAll(List.of("FIRST_RESPONSE_DUE_SET", "RESPONSE_LOG",
            "PAUSE", "RESUME")), "events=" + eventTypes);

        // close requires resolution note; close creates PENDING CSAT + events
        assertError(allPerms().body(map()).post("/api/v1/crm/tickets/" + ticketId + "/close"), 400,
            "CRM_VALIDATION_FAILED");
        Map<String, Object> closed = assertSingle(allPerms().body(map(
            "resolution_note", "Đã hướng dẫn cấu hình lại")).post("/api/v1/crm/tickets/"
            + ticketId + "/close"), "CRM_TICKET_CLOSED");
        assertEquals("CLOSED", closed.get("status"));
        assertEquals("CLOSED", closed.get("sla_state"));
        assertNotNull(closed.get("closed_at"));
        assertEquals("Đã hướng dẫn cấu hình lại", closed.get("resolution_note"));
        assertEquals(1, CrmTestModuleEventPublisher.events(tenantId, "crm.ticket.closed").size());
        assertEquals(1, CrmTestModuleEventPublisher.events(tenantId, "crm.csat.requested").size());
        assertEquals("CLOSED", assertSingle(allPerms().body(map(
            "resolution_note", "Đã hướng dẫn cấu hình lại")).post("/api/v1/crm/tickets/" + ticketId
            + "/close"), "CRM_TICKET_CLOSED").get("status"));
        List<Map<String, Object>> csatList = assertList(allPerms().get("/api/v1/crm/tickets/"
            + ticketId + "/csat"), "CRM_TICKET_CSAT_LIST_SUCCESS");
        assertEquals(1, csatList.size());
        String csatId = String.valueOf(csatList.get(0).get("id"));
        assertEquals("PENDING", csatList.get(0).get("status"));

        Map<String, Object> sent = assertSingle(allPerms().body(map("channel", "EMAIL"))
            .post("/api/v1/crm/tickets/" + ticketId + "/csat/send"), "CRM_CSAT_SENT");
        assertEquals("SENT", sent.get("status"));
        assertNotNull(sent.get("sent_at"));
        assertEquals(2, CrmTestModuleEventPublisher.events(tenantId, "crm.csat.requested").size());
        assertError(allPerms().body(map("score", 6))
            .post("/api/v1/crm/csat/" + csatId + "/responses"), 400, "CRM_VALIDATION_FAILED");
        Map<String, Object> responded = assertSingle(allPerms().body(map(
            "score", 5, "comment", "Hài lòng", "channel", "PHONE"))
            .post("/api/v1/crm/csat/" + csatId + "/responses"),
            "CRM_CSAT_RESPONSE_SUBMITTED");
        assertEquals("RESPONDED", responded.get("status"));
        assertEquals(5, ((Number) responded.get("score")).intValue());
        assertNotNull(responded.get("responded_at"));
        assertEquals(1, CrmTestModuleEventPublisher.events(tenantId, "crm.csat.responded").size());
        assertError(allPerms().body(map("score", 4))
            .post("/api/v1/crm/csat/" + csatId + "/responses"), 409,
            "CRM_CSAT_ALREADY_RESPONDED");
        Map<String, Object> csatResponses = assertPaged(allPerms()
            .queryParam("ticket_id", ticketId).get("/api/v1/crm/csat/responses"),
            "CRM_CSAT_LIST_SUCCESS");
        assertEquals(1, ((Number) csatResponses.get("total_items")).intValue());
        assertError(allPerms().queryParam("status", "BAD").get("/api/v1/crm/csat/responses"), 400,
            "CRM_INVALID_ENUM");

        // ticket list filters / invalid query
        Map<String, Object> list = assertPaged(allPerms().queryParam("priority", "HIGH")
            .queryParam("q", "TKT-").get("/api/v1/crm/tickets"), "CRM_TICKET_LIST_SUCCESS");
        assertEquals(1, ((Number) list.get("total_items")).intValue());
        assertError(allPerms().queryParam("priority", "BAD").get("/api/v1/crm/tickets"), 400,
            "CRM_INVALID_ENUM");
        assertError(allPerms().queryParam("size", 33).get("/api/v1/crm/tickets"), 400,
            "CRM_INVALID_PAGE_SIZE");
        assertError(allPerms().get("/api/v1/crm/tickets/" + UUID.randomUUID()), 404,
            "CRM_TICKET_NOT_FOUND");
        assertPaged(allPerms().get("/api/v1/crm/tickets/" + ticketId + "/sla-events"),
            "CRM_TICKET_SLA_EVENT_LIST_SUCCESS");
    }

    @Test
    @DisplayName("SLA warning/breach events, CSAT disabled tenant does not send or block close, lead SLA events")
    void slaWarningBreachAndCsatDisabled() {
        String accountId = createAccount("Công ty SLA", null);
        Map<String, Object> breachTicket = assertSingle(allPerms().body(map(
            "account_id", accountId, "subject", "Ticket quá hạn", "priority", "MEDIUM"))
            .post("/api/v1/crm/tickets"), "CRM_TICKET_CREATED");
        String breachId = String.valueOf(breachTicket.get("id"));
        CrmTestDb.executeInTenant(tenantId, "UPDATE crm_support_tickets SET "
            + "first_response_due_at = now() - interval '5 minutes', "
            + "resolution_due_at = now() + interval '1 day' WHERE tenant_id = ? AND id = ?",
            tenantId, UUID.fromString(breachId));
        Map<String, Object> breachDetail = assertSingle(allPerms().get("/api/v1/crm/tickets/"
            + breachId), "CRM_TICKET_GET_SUCCESS");
        assertEquals("BREACHED", breachDetail.get("sla_state"));
        assertTrue(CrmTestModuleEventPublisher.events(tenantId, "crm.ticket.sla_breached").stream()
            .anyMatch(e -> breachId.equals(e.payload().get("ticket_id"))));
        assertTrue(CrmTestDb.queryLong("SELECT count(*) FROM crm_ticket_sla_events WHERE "
            + "tenant_id = ? AND ticket_id = ? AND event_type = 'BREACH_100'", tenantId,
            UUID.fromString(breachId)) >= 1L);

        Map<String, Object> warnTicket = assertSingle(allPerms().body(map(
            "account_id", accountId, "subject", "Ticket sắp quá hạn", "priority", "LOW"))
            .post("/api/v1/crm/tickets"), "CRM_TICKET_CREATED");
        String warnId = String.valueOf(warnTicket.get("id"));
        CrmTestDb.executeInTenant(tenantId, "UPDATE crm_support_tickets SET "
            + "created_at = now() - interval '2 hours', "
            + "first_response_due_at = now() + interval '15 minutes', "
            + "resolution_due_at = now() + interval '1 day' WHERE tenant_id = ? AND id = ?",
            tenantId, UUID.fromString(warnId));
        Map<String, Object> warnDetail = assertSingle(allPerms().get("/api/v1/crm/tickets/"
            + warnId), "CRM_TICKET_GET_SUCCESS");
        assertEquals("WARNING", warnDetail.get("sla_state"));
        assertTrue(CrmTestModuleEventPublisher.events(tenantId, "crm.ticket.sla_warning").stream()
            .anyMatch(e -> warnId.equals(e.payload().get("ticket_id"))));
        assertTrue(CrmTestDb.queryLong("SELECT count(*) FROM crm_ticket_sla_events WHERE "
            + "tenant_id = ? AND ticket_id = ? AND event_type = 'WARNING_75'", tenantId,
            UUID.fromString(warnId)) >= 1L);

        // tenant disables CSAT: close still succeeds, no CSAT row / request event
        updateSettings(map("csat_enabled", false));
        Map<String, Object> noCsatTicket = assertSingle(allPerms().body(map(
            "account_id", accountId, "subject", "Ticket tắt CSAT", "priority", "LOW"))
            .post("/api/v1/crm/tickets"), "CRM_TICKET_CREATED");
        String noCsatId = String.valueOf(noCsatTicket.get("id"));
        int requestsBefore = CrmTestModuleEventPublisher.events(tenantId, "crm.csat.requested")
            .size();
        Map<String, Object> closed = assertSingle(allPerms().body(map(
            "resolution_note", "Đã xử lý xong")).post("/api/v1/crm/tickets/" + noCsatId
            + "/close"), "CRM_TICKET_CLOSED");
        assertEquals("CLOSED", closed.get("status"));
        assertEquals(0, assertList(allPerms().get("/api/v1/crm/tickets/" + noCsatId + "/csat"),
            "CRM_TICKET_CSAT_LIST_SUCCESS").size());
        assertEquals(requestsBefore, CrmTestModuleEventPublisher.events(tenantId,
            "crm.csat.requested").size());
        assertError(allPerms().body(map("channel", "IN_APP"))
            .post("/api/v1/crm/tickets/" + noCsatId + "/csat/send"), 409, "CRM_CSAT_DISABLED");
        assertEquals(0L, CrmTestDb.queryLong("SELECT count(*) FROM crm_csat_responses "
            + "WHERE tenant_id = ? AND ticket_id = ?", tenantId, UUID.fromString(noCsatId)));

        // lead SLA events (lazy evaluation on list)
        updateSettings(map("lead_sla_hours", 1));
        String breachLead = createLead("Lead quá hạn", "0911111111", null);
        CrmTestDb.executeInTenant(tenantId, "UPDATE crm_leads SET "
            + "sla_deadline_at = now() - interval '10 minutes' WHERE tenant_id = ? AND id = ?",
            tenantId, UUID.fromString(breachLead));
        assertPaged(allPerms().get("/api/v1/crm/leads"), "CRM_LEAD_LIST_SUCCESS");
        assertTrue(CrmTestModuleEventPublisher.events(tenantId, "crm.lead.sla_breached").stream()
            .anyMatch(e -> breachLead.equals(e.payload().get("lead_id"))));
        String warnLead = createLead("Lead sắp quá hạn", "0922222222", null);
        CrmTestDb.executeInTenant(tenantId, "UPDATE crm_leads SET "
            + "created_at = now() - interval '1 hour', "
            + "sla_deadline_at = now() + interval '5 minutes' WHERE tenant_id = ? AND id = ?",
            tenantId, UUID.fromString(warnLead));
        assertPaged(allPerms().get("/api/v1/crm/leads"), "CRM_LEAD_LIST_SUCCESS");
        assertTrue(CrmTestModuleEventPublisher.events(tenantId, "crm.lead.sla_warning").stream()
            .anyMatch(e -> warnLead.equals(e.payload().get("lead_id"))));
    }
}
