package com.vn9melody.openerp.plugins.crm;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vn9melody.openerp.plugins.crm.service.CrmInventoryEventHandler;
import com.vn9melody.openerp.plugins.crm.support.CrmTestDirectoryStub;
import com.vn9melody.openerp.plugins.crm.support.CrmTestEnv809;
import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.response.Response;
import jakarta.inject.Inject;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * TASK-809 — Group M reports (lead funnel, forecast, win-loss, sales
 * performance, receivables aging, CSAT, tickets SLA) and CSV export with row
 * limit {@code CRM_EXPORT_TOO_LARGE} on real PostgreSQL 16 + Redis.
 */
@QuarkusTest
@QuarkusTestResource(value = CrmTestEnv809.class, restrictToAnnotatedClass = true)
class CrmReportApiIntegrationTest extends CrmFlowTestBase {

    @Inject CrmInventoryEventHandler inventoryHandler;

    @Test
    @DisplayName("Seven reports aggregate real CRM rows with data scope; export CSV + too-large + invalid enum")
    void reportsAndExport() {
        updateSettings(map("credit_override_enabled", false, "preorder_backorder_enabled", false));
        String accountId = createAccount("Công ty Báo Cáo", map("credit_limit", 5000000));
        PipelineFixture pipeline = createDefaultPipeline("RPT-PIPE");
        LocalDate today = LocalDate.now();

        // leads: two NEW
        createLead("Lead BC 1", "0933333331", null);
        createLead("Lead BC 2", "0933333332", null);

        // opportunities: one open (100000, 40%), one WON (200000), one LOST (50000, PRICE)
        Map<String, Object> openOpp = createOpportunity(accountId, pipeline, pipeline.openStageId(),
            "Cơ hội mở", 100000, 40, today.plusDays(10));
        createOpportunity(accountId, pipeline, pipeline.openStageId(), "Cơ hội mở 2", 50000, 20,
            today.plusDays(12));
        Map<String, Object> wonOpp = createOpportunity(accountId, pipeline,
            pipeline.openStageId(), "Cơ hội thắng", 200000, 80, today.plusDays(5));
        Map<String, Object> lostOpp = createOpportunity(accountId, pipeline,
            pipeline.openStageId(), "Cơ hội thua", 50000, 50, today.plusDays(6));
        assertStatus(allPerms().body(map("outcome", "WON"))
            .post("/api/v1/crm/opportunities/" + wonOpp.get("id") + "/close"), 200);
        assertStatus(allPerms().body(map("outcome", "LOST", "lost_reason_code", "PRICE"))
            .post("/api/v1/crm/opportunities/" + lostOpp.get("id") + "/close"), 200);

        // delivered order -> sales performance + receivables aging
        StockFixture stock = seedStock("RPT-SKU-1", "PCS", "5");
        Map<String, Object> order = createOrder(accountId,
            List.of(line(stock.skuId(), 3, 100000, 0, 0)),
            map("expected_delivery_date", today.minusDays(5).toString()));
        String orderId = String.valueOf(order.get("id"));
        assertSingle(confirmOrder(orderId, "rpt-confirm-" + UUID.randomUUID()),
            "CRM_SALES_ORDER_CONFIRMED");
        UUID voucherId = UUID.randomUUID();
        inventoryHandler.handle(domainEvent(UUID.randomUUID(), tenantId,
            "inventory.voucher.posted", "inventory", "voucher", voucherId.toString(),
            deliveryPostedPayload(UUID.fromString(orderId), String.valueOf(order.get("order_no")),
                voucherId, "DN-RPT-1", List.of(deliveryLine(stock.skuId(), "3")))));

        // ticket closed + CSAT response 4
        Map<String, Object> ticket = assertSingle(allPerms().body(map(
            "account_id", accountId, "subject", "Ticket báo cáo", "priority", "HIGH"))
            .post("/api/v1/crm/tickets"), "CRM_TICKET_CREATED");
        String ticketId = String.valueOf(ticket.get("id"));
        assertStatus(allPerms().body(map("status", "IN_PROGRESS"))
            .post("/api/v1/crm/tickets/" + ticketId + "/status"), 200);
        assertStatus(allPerms().body(map("resolution_note", "Đã xử lý"))
            .post("/api/v1/crm/tickets/" + ticketId + "/close"), 200);
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> csat = (List<Map<String, Object>>) assertSingle(allPerms()
            .get("/api/v1/crm/tickets/" + ticketId + "/csat"),
            "CRM_TICKET_CSAT_LIST_SUCCESS").get("items");
        String csatId = String.valueOf(csat.get(0).get("id"));
        assertStatus(allPerms().body(map("score", 4, "comment", "Ổn"))
            .post("/api/v1/crm/csat/" + csatId + "/responses"), 200);

        // lead funnel
        Map<String, Object> funnel = assertSingle(allPerms().get("/api/v1/crm/reports/lead-funnel"),
            "CRM_REPORT_LEAD_FUNNEL_SUCCESS");
        assertEquals(2, ((Number) funnel.get("total_leads")).intValue());
        assertEquals(2, ((Number) funnel.get("new")).intValue());
        assertEquals(0, decimal(funnel.get("conversion_rate")).compareTo(BigDecimal.ZERO));
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> byStatus = (List<Map<String, Object>>) funnel.get("by_status");
        assertEquals(6, byStatus.size());
        // date filter excludes all rows
        assertEquals(0, ((Number) assertSingle(allPerms()
            .queryParam("date_from", today.plusDays(1).toString())
            .get("/api/v1/crm/reports/lead-funnel"), "CRM_REPORT_LEAD_FUNNEL_SUCCESS")
            .get("total_leads")).intValue());

        // forecast
        Map<String, Object> forecast = assertSingle(allPerms().get("/api/v1/crm/reports/forecast"),
            "CRM_REPORT_FORECAST_SUCCESS");
        assertEquals(0, decimal(forecast.get("total_expected")).compareTo(new BigDecimal("150000")));
        assertEquals(0, decimal(forecast.get("total_weighted")).compareTo(new BigDecimal("50000")));
        assertEquals(2, ((Number) forecast.get("open_count")).intValue());
        assertEquals(1, ((List<?>) forecast.get("by_stage")).size());
        assertEquals(1, ((List<?>) forecast.get("by_owner")).size());
        assertEquals(1, ((List<?>) forecast.get("by_branch")).size());

        // win-loss
        Map<String, Object> winLoss = assertSingle(allPerms().get("/api/v1/crm/reports/win-loss"),
            "CRM_REPORT_WIN_LOSS_SUCCESS");
        assertEquals(1, ((Number) winLoss.get("won_count")).intValue());
        assertEquals(1, ((Number) winLoss.get("lost_count")).intValue());
        assertEquals(0, decimal(winLoss.get("win_rate")).compareTo(new BigDecimal("50.00")));
        assertEquals(0, decimal(winLoss.get("total_deal_value"))
            .compareTo(new BigDecimal("200000")));
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> byReason = (List<Map<String, Object>>) winLoss.get("by_reason");
        assertEquals("PRICE", byReason.get(0).get("code"));
        assertEquals(1, ((Number) byReason.get(0).get("count")).intValue());

        // sales performance
        Map<String, Object> sales = assertSingle(allPerms()
            .get("/api/v1/crm/reports/sales-performance"),
            "CRM_REPORT_SALES_PERFORMANCE_SUCCESS");
        assertEquals(1, ((Number) sales.get("total_orders")).intValue());
        assertEquals(0, decimal(sales.get("total_delivered_amount"))
            .compareTo(new BigDecimal("300000.00")));
        assertEquals(1, ((List<?>) sales.get("by_employee")).size());
        assertEquals(1, ((List<?>) sales.get("by_branch")).size());

        // receivables aging
        Map<String, Object> aging = assertSingle(allPerms()
            .queryParam("as_of", today.toString())
            .get("/api/v1/crm/reports/receivables-aging"),
            "CRM_REPORT_RECEIVABLES_AGING_SUCCESS");
        assertEquals(0, decimal(aging.get("total_outstanding"))
            .compareTo(new BigDecimal("300000.00")));
        assertEquals(0, decimal(aging.get("total_overdue"))
            .compareTo(new BigDecimal("300000.00")));
        assertEquals(5, ((List<?>) aging.get("buckets")).size());

        // CSAT
        Map<String, Object> csatReport = assertSingle(allPerms().get("/api/v1/crm/reports/csat"),
            "CRM_REPORT_CSAT_SUCCESS");
        assertEquals(Boolean.TRUE, csatReport.get("csat_enabled"));
        assertEquals(1, ((Number) csatReport.get("responses_count")).intValue());
        assertEquals(1, ((Number) csatReport.get("responded_count")).intValue());
        assertEquals(0, decimal(csatReport.get("average_score")).compareTo(new BigDecimal("4.00")));
        assertEquals(0, decimal(csatReport.get("response_rate")).compareTo(new BigDecimal("100.00")));
        assertEquals(1, ((List<?>) csatReport.get("distribution")).size());

        // tickets SLA
        Map<String, Object> slaReport = assertSingle(allPerms()
            .get("/api/v1/crm/reports/tickets-sla"), "CRM_REPORT_TICKETS_SLA_SUCCESS");
        assertEquals(1, ((Number) slaReport.get("total_tickets")).intValue());
        assertNotNull(slaReport.get("avg_first_response_seconds"));
        assertNotNull(slaReport.get("avg_resolution_seconds"));
        assertEquals(4, ((List<?>) slaReport.get("by_priority")).size());

        // add an open opportunity in a second stage, owned by another employee/branch so the
        // FORECAST export exceeds the test row cap (2 stages + 2 owners + 2 branches = 6 rows)
        UUID branch2 = UUID.randomUUID();
        CrmTestDirectoryStub.addBranch(branch2, "HCM", "Chi nhánh HCM", false);
        CrmTestDirectoryStub.addEmployee(otherActorId, "NV002", "Nguyễn Văn B", branch2,
            departmentId, null);
        assertStatus(allPerms().body(map(
            "account_id", accountId, "pipeline_id", pipeline.pipelineId(),
            "stage_id", pipeline.secondStageId(), "name", "Cơ hội chi nhánh 2",
            "expected_amount", 80000, "currency_code", "VND", "probability", 30,
            "expected_close_date", today.plusDays(15).toString(),
            "owner_employee_id", otherActorId.toString(), "branch_id", branch2.toString()))
            .post("/api/v1/crm/opportunities"), 200);

        // export CSV + download
        Map<String, Object> export = assertSingle(allPerms().body(map(
            "report_code", "LEAD_FUNNEL", "format", "CSV"))
            .post("/api/v1/crm/reports/export"), "CRM_REPORT_EXPORT_SUCCESS");
        assertEquals("CSV", export.get("format"));
        assertTrue(((Number) export.get("row_count")).intValue() >= 1);
        Response csv = allPerms().accept("text/csv").get(String.valueOf(export.get("download_url")));
        assertStatus(csv, 200);
        assertTrue(csv.asString().startsWith("status,count"));
        assertTrue(csv.asString().contains("NEW,2"));
        // forecast export has 6 rows (2 open opps x stage/owner/branch) > test cap 5
        Response tooLarge = allPerms().body(map("report_code", "FORECAST", "format", "CSV"))
            .post("/api/v1/crm/reports/export");
        assertError(tooLarge, 422, "CRM_EXPORT_TOO_LARGE");
        assertEquals(5, tooLarge.jsonPath().getInt("params.max_rows"));
        assertEquals(6, tooLarge.jsonPath().getInt("params.requested_rows"));
        assertError(allPerms().body(map("report_code", "NOPE")).post("/api/v1/crm/reports/export"),
            400, "CRM_INVALID_ENUM");
        assertError(allPerms().body(map("report_code", "LEAD_FUNNEL", "format", "XLSX"))
            .post("/api/v1/crm/reports/export"), 400, "CRM_INVALID_ENUM");
        assertError(allPerms().accept("text/csv")
            .get("/api/v1/crm/reports/export/" + UUID.randomUUID()), 404,
            "CRM_EXPORT_NOT_FOUND");
        assertError(allPerms().queryParam("date_from", "not-a-date")
            .get("/api/v1/crm/reports/lead-funnel"), 400, "CRM_VALIDATION_FAILED");
        assertNotNull(openOpp.get("id"));
    }

    private Map<String, Object> createOpportunity(String accountId, PipelineFixture pipeline,
                                                  String stageId, String name, Number amount,
                                                  Number probability, LocalDate expectedClose) {
        Response response = allPerms().body(map(
            "account_id", accountId, "pipeline_id", pipeline.pipelineId(), "stage_id", stageId,
            "name", name, "expected_amount", amount, "currency_code", "VND",
            "probability", probability, "expected_close_date", expectedClose.toString()))
            .post("/api/v1/crm/opportunities");
        return assertSingle(response, "CRM_OPPORTUNITY_CREATED");
    }
}
