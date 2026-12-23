package com.vn9melody.openerp.plugins.crm;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vn9melody.openerp.plugin.sdk.port.WorkflowCommandPort;
import com.vn9melody.openerp.plugins.crm.service.CrmInventoryEventHandler;
import com.vn9melody.openerp.plugins.crm.service.CrmWorkflowEventHandler;
import com.vn9melody.openerp.plugins.crm.support.CrmTestDb;
import com.vn9melody.openerp.plugins.crm.support.CrmTestEnv809;
import com.vn9melody.openerp.plugins.crm.support.CrmTestModuleEventPublisher;
import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.response.Response;
import jakarta.inject.Inject;
import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * TASK-809 — Group G Sales Orders (credit lock, in-process reservation,
 * backorder, cancel/close-remaining, credit override workflow, delivery outbox
 * event) plus the 808↔810 contract gaps on real PostgreSQL 16 + Redis
 * ({@code openerp_test_s14_809} / Redis {@code /9}).
 */
@QuarkusTest
@QuarkusTestResource(value = CrmTestEnv809.class, restrictToAnnotatedClass = true)
class CrmSalesOrderApiIntegrationTest extends CrmFlowTestBase {

    @Inject CrmInventoryEventHandler inventoryHandler;
    @Inject CrmWorkflowEventHandler workflowHandler;
    @Inject WorkflowCommandPort workflowPort;

    @Test
    @DisplayName("Confirm reserves in-process with credit lock; delivery event posts ledger; insufficient stock rolls back; backorder path")
    void confirmReserveDeliverStockFailureAndBackorder() {
        updateSettings(map("preorder_backorder_enabled", false, "credit_override_enabled", false));
        StockFixture stock = seedStock("SO-SKU-1", "PCS", "5");
        String accountId = createAccount("Công ty SO", map("credit_limit", 1000000));
        Map<String, Object> order = createOrder(accountId,
            List.of(line(stock.skuId(), 3, 100000, 0, 0)), null);
        String orderId = String.valueOf(order.get("id"));
        String orderNo = String.valueOf(order.get("order_no"));
        assertTrue(orderNo.startsWith("SO-"));
        assertEquals("DRAFT", order.get("status"));
        assertEquals(0, decimal(order.get("grand_total")).compareTo(new BigDecimal("300000.00")));

        Map<String, Object> check = assertSingle(allPerms().get("/api/v1/crm/sales-orders/" + orderId
            + "/credit-check"), "CRM_SALES_ORDER_CREDIT_CHECK_SUCCESS");
        assertEquals(Boolean.TRUE, check.get("allowed"));
        assertEquals(0, decimal(check.get("remaining_credit"))
            .compareTo(new BigDecimal("1000000.00")));

        String idem = "so-confirm-" + UUID.randomUUID();
        Map<String, Object> confirmed = assertSingle(confirmOrder(orderId, idem),
            "CRM_SALES_ORDER_CONFIRMED");
        assertEquals("CONFIRMED", confirmed.get("status"));
        assertEquals("STOCK_RESERVED", confirmed.get("confirmation_mode"));
        assertEquals(1, ((List<?>) confirmed.get("reservation_lines")).size());
        assertEquals("CONFIRMED", assertSingle(confirmOrder(orderId, idem),
            "CRM_SALES_ORDER_CONFIRMED").get("status"));
        assertEquals(0, snapshot(accountId, "pending_exposure")
            .compareTo(new BigDecimal("300000.00")));
        assertEquals(0, snapshot(accountId, "remaining_credit")
            .compareTo(new BigDecimal("700000.00")));
        assertEquals(1, CrmTestModuleEventPublisher.events(tenantId, "crm.sales_order.confirmed")
            .size());

        assertPaged(allPerms().get("/api/v1/crm/sales-orders/" + orderId + "/lines"),
            "CRM_SALES_ORDER_LINE_LIST_SUCCESS");
        Map<String, Object> reservations = assertPaged(allPerms()
            .get("/api/v1/crm/sales-orders/" + orderId + "/reservations"),
            "CRM_SALES_ORDER_RESERVATION_LIST_SUCCESS");
        assertEquals(1, ((Number) reservations.get("total_items")).intValue());

        UUID eventId = UUID.randomUUID();
        UUID voucherId = UUID.randomUUID();
        var posted = domainEvent(eventId, tenantId, "inventory.voucher.posted", "inventory",
            "voucher", voucherId.toString(), deliveryPostedPayload(UUID.fromString(orderId),
                orderNo, voucherId, "DN-0001", List.of(deliveryLine(stock.skuId(), "3"))));
        inventoryHandler.handle(posted);
        Map<String, Object> delivered = assertSingle(allPerms().get("/api/v1/crm/sales-orders/"
            + orderId), "CRM_SALES_ORDER_GET_SUCCESS");
        assertEquals("DELIVERED", delivered.get("status"));
        assertEquals(0, decimal(delivered.get("delivered_amount"))
            .compareTo(new BigDecimal("300000.00")));
        assertEquals(1L, CrmTestDb.queryLong(
            "SELECT count(*) FROM crm_receivable_ledger WHERE tenant_id = ? AND order_id = ? "
                + "AND entry_type = 'ORDER_DELIVERED'", tenantId, UUID.fromString(orderId)));
        assertEquals(0, snapshot(accountId, "open_receivable")
            .compareTo(new BigDecimal("300000.00")));
        inventoryHandler.handle(posted);
        assertEquals(1L, CrmTestDb.queryLong(
            "SELECT count(*) FROM crm_receivable_ledger WHERE tenant_id = ? AND order_id = ? "
                + "AND entry_type = 'ORDER_DELIVERED'", tenantId, UUID.fromString(orderId)));
        assertEquals(1, ((Number) assertPaged(allPerms().get("/api/v1/crm/sales-orders/" + orderId
            + "/deliveries"), "CRM_SALES_ORDER_DELIVERY_LIST_SUCCESS").get("total_items"))
            .intValue());

        // insufficient stock (only 2 available left) -> 422 and full rollback
        String account2 = createAccount("Công ty SO Backorder", map("credit_limit", 10000000));
        Map<String, Object> big = createOrder(account2,
            List.of(line(stock.skuId(), 10, 100000, 0, 0)), null);
        String bigId = String.valueOf(big.get("id"));
        Response insufficient = confirmOrder(bigId, "so-big-" + UUID.randomUUID());
        assertError(insufficient, 422, "CRM_ORDER_INSUFFICIENT_STOCK");
        assertNotNull(insufficient.jsonPath().get("params.sku_id"));
        assertEquals("DRAFT", assertSingle(allPerms().get("/api/v1/crm/sales-orders/" + bigId),
            "CRM_SALES_ORDER_GET_SUCCESS").get("status"));
        assertEquals(0, snapshot(account2, "pending_exposure").compareTo(BigDecimal.ZERO));

        // pre-order/backorder: no reservation, no pending exposure
        updateSettings(map("preorder_backorder_enabled", true));
        Map<String, Object> back = assertSingle(confirmOrder(bigId, "so-back-" + UUID.randomUUID()),
            "CRM_SALES_ORDER_CONFIRMED");
        assertEquals("CONFIRMED_BACKORDER", back.get("status"));
        assertEquals("BACKORDER", back.get("confirmation_mode"));
        assertEquals(0, ((List<?>) back.get("reservation_lines")).size());
        assertEquals(0, snapshot(account2, "pending_exposure").compareTo(BigDecimal.ZERO));
        assertError(allPerms().body(map("idempotency_key", "so-res-" + UUID.randomUUID()))
            .post("/api/v1/crm/sales-orders/" + bigId + "/reserve"), 422,
            "CRM_ORDER_INSUFFICIENT_STOCK");
    }

    @Test
    @DisplayName("Credit override workflow, cancel releases reservation, close-remaining after partial delivery")
    void creditOverrideCancelAndCloseRemaining() {
        bootstrapWorkflow();
        updateSettings(map("credit_override_enabled", true, "preorder_backorder_enabled", false));
        StockFixture stock = seedStock("SO-SKU-2", "PCS", "10");
        String accountId = createAccount("Công ty Hạn Mức", map("credit_limit", 100000));
        Map<String, Object> order = createOrder(accountId,
            List.of(line(stock.skuId(), 2, 100000, 0, 0)), null);
        String orderId = String.valueOf(order.get("id"));
        String orderNo = String.valueOf(order.get("order_no"));
        Response confirm = confirmOrder(orderId, "so-credit-" + UUID.randomUUID());
        Map<String, Object> pending = assertSingle(confirm, "CRM_SALES_ORDER_CONFIRMED");
        assertEquals("PENDING_APPROVAL", pending.get("status"));
        assertEquals(Boolean.TRUE, pending.get("override_needed"));
        assertNotNull(pending.get("workflow_instance_id"));
        String instanceId = openWorkflowInstance("SALES_ORDER", UUID.fromString(orderId));
        assertEquals(instanceId, String.valueOf(pending.get("workflow_instance_id")));
        String taskId = pendingTaskId(instanceId);

        withCaller(adminUserId, "CFO", () -> workflowPort.act(UUID.fromString(taskId), adminUserId,
            "APPROVE", "Đồng ý vượt hạn mức", null, null));
        UUID eventId = UUID.randomUUID();
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("instance_id", instanceId);
        payload.put("outcome", "APPROVED");
        payload.put("status", "COMPLETED");
        payload.put("definition_key", "crm.credit_override");
        payload.put("comment", "Đồng ý vượt hạn mức");
        var completed = domainEvent(eventId, tenantId, "workflow.instance.completed", "workflow",
            "WorkflowInstance", instanceId, payload);
        workflowHandler.handle(completed);
        Map<String, Object> approved = assertSingle(allPerms().get("/api/v1/crm/sales-orders/"
            + orderId), "CRM_SALES_ORDER_GET_SUCCESS");
        assertEquals("CONFIRMED", approved.get("status"));
        assertEquals("STOCK_RESERVED", approved.get("confirmation_mode"));
        assertEquals("APPROVED", CrmTestDb.queryString(
            "SELECT status FROM crm_workflow_links WHERE tenant_id = ? AND workflow_instance_id = ?",
            tenantId, UUID.fromString(instanceId)));
        assertEquals(0, snapshot(accountId, "pending_exposure")
            .compareTo(new BigDecimal("200000.00")));
        workflowHandler.handle(completed);

        // cancel releases reservation and pending exposure (delivered_qty = 0)
        String account2 = createAccount("Công ty Hủy Đơn", map("credit_limit", 5000000));
        Map<String, Object> order2 = createOrder(account2,
            List.of(line(stock.skuId(), 3, 100000, 0, 0)), null);
        String order2Id = String.valueOf(order2.get("id"));
        assertSingle(confirmOrder(order2Id, "so-cancel-" + UUID.randomUUID()),
            "CRM_SALES_ORDER_CONFIRMED");
        String cancelKey = "so-cancel-key-" + UUID.randomUUID();
        Map<String, Object> cancelled = assertSingle(allPerms().body(map(
            "reason", "Khách hủy", "idempotency_key", cancelKey))
            .post("/api/v1/crm/sales-orders/" + order2Id + "/cancel"),
            "CRM_SALES_ORDER_CANCELLED");
        assertEquals("CANCELLED", cancelled.get("status"));
        assertEquals("CANCELLED", assertSingle(allPerms().body(map(
            "reason", "Khách hủy", "idempotency_key", cancelKey))
            .post("/api/v1/crm/sales-orders/" + order2Id + "/cancel"),
            "CRM_SALES_ORDER_CANCELLED").get("status"));
        assertEquals(0, snapshot(account2, "pending_exposure").compareTo(BigDecimal.ZERO));
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> refs = (List<Map<String, Object>>) assertPaged(allPerms()
            .get("/api/v1/crm/sales-orders/" + order2Id + "/reservations"),
            "CRM_SALES_ORDER_RESERVATION_LIST_SUCCESS").get("items");
        assertTrue(refs.stream().allMatch(r -> "RELEASED".equals(r.get("status"))));

        // partial delivery then cancel blocked, close-remaining allowed
        Map<String, Object> order3 = createOrder(account2,
            List.of(line(stock.skuId(), 3, 100000, 0, 0)), null);
        String order3Id = String.valueOf(order3.get("id"));
        String order3No = String.valueOf(order3.get("order_no"));
        assertSingle(confirmOrder(order3Id, "so-close-" + UUID.randomUUID()),
            "CRM_SALES_ORDER_CONFIRMED");
        UUID deliveryEvent = UUID.randomUUID();
        UUID voucherId = UUID.randomUUID();
        inventoryHandler.handle(domainEvent(deliveryEvent, tenantId, "inventory.voucher.posted",
            "inventory", "voucher", voucherId.toString(), deliveryPostedPayload(
                UUID.fromString(order3Id), order3No, voucherId, "DN-0003",
                List.of(deliveryLine(stock.skuId(), "1")))));
        assertEquals("PARTIAL_DELIVERED", assertSingle(allPerms().get("/api/v1/crm/sales-orders/"
            + order3Id), "CRM_SALES_ORDER_GET_SUCCESS").get("status"));
        assertError(allPerms().body(map("reason", "hủy", "idempotency_key", "k-" + UUID.randomUUID()))
            .post("/api/v1/crm/sales-orders/" + order3Id + "/cancel"), 409,
            "CRM_ORDER_PARTIALLY_DELIVERED");
        Map<String, Object> closed = assertSingle(allPerms().body(map("reason", "Đóng phần còn lại"))
            .post("/api/v1/crm/sales-orders/" + order3Id + "/close-remaining"),
            "CRM_SALES_ORDER_CLOSED_REMAINING");
        assertEquals("CLOSED_REMAINING", closed.get("status"));
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> closedLines = (List<Map<String, Object>>) closed.get("lines");
        assertEquals(0, decimal(closedLines.get(0).get("closed_remaining_qty"))
            .compareTo(new BigDecimal("2")));
        assertEquals("CLOSED_REMAINING", assertSingle(allPerms().body(map("reason", "lần 2"))
            .post("/api/v1/crm/sales-orders/" + order3Id + "/close-remaining"),
            "CRM_SALES_ORDER_CLOSED_REMAINING").get("status"));
    }

    @Test
    @DisplayName("Gaps: context employees/stages, approval_task_id, price list sku_code/sku_name, GET activity, entity_display, overview keys, convert-to-order")
    void contractGapsAndQuotationConversion() {
        bootstrapWorkflow();
        updateSettings(map("discount_approval_threshold_pct", 10));
        StockFixture stock = seedStock("SO-SKU-3", "PCS", "5");
        String accountId = createAccount("Công ty Gap", map("credit_limit", 1000000));

        // (a) /context employees + pipelines[].stages
        PipelineFixture pipeline = createDefaultPipeline("GAP-PIPE");
        Map<String, Object> context = assertSingle(allPerms().get("/api/v1/crm/context"),
            "CRM_CONTEXT_GET_SUCCESS");
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> employees = (List<Map<String, Object>>) context.get("employees");
        assertTrue(employees.stream().anyMatch(e -> actorId.toString().equals(e.get("id"))
            && "NV001".equals(e.get("code")) && e.containsKey("branch_id")
            && e.containsKey("team_id")));
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> pipelines = (List<Map<String, Object>>) context.get("pipelines");
        Map<String, Object> pipe = pipelines.stream()
            .filter(p -> pipeline.pipelineId().equals(p.get("id"))).findFirst().orElseThrow();
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> stages = (List<Map<String, Object>>) pipe.get("stages");
        assertEquals(4, stages.size());
        Map<String, Object> firstStage = stages.stream()
            .filter(s -> "OPEN".equals(s.get("code"))).findFirst().orElseThrow();
        assertEquals("OPEN", firstStage.get("stage_type"));
        assertEquals(1, ((Number) firstStage.get("sort_order")).intValue());
        assertTrue(firstStage.containsKey("required_fields"));
        assertTrue(firstStage.containsKey("win_probability"));

        // (c) PriceListItemDto sku_code / sku_name via InventoryAvailabilityApi
        String priceListId = createPriceList(map(
            "code", "GAP-PL", "name", "Bảng giá Gap", "applies_to", "STANDARD", "priority", 1));
        Map<String, Object> item = assertSingle(allPerms().body(map(
            "sku_id", stock.skuId().toString(), "uom_code", "PCS", "unit_price", 100000))
            .post("/api/v1/crm/price-lists/" + priceListId + "/items"),
            "CRM_PRICE_LIST_ITEM_CREATED");
        assertEquals(stock.skuCode(), item.get("sku_code"));
        assertEquals("SKU " + stock.skuCode(), item.get("sku_name"));
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> items = (List<Map<String, Object>>) assertPaged(allPerms()
            .get("/api/v1/crm/price-lists/" + priceListId + "/items"),
            "CRM_PRICE_LIST_ITEM_LIST_SUCCESS").get("items");
        assertEquals(stock.skuCode(), items.get(0).get("sku_code"));

        // (d)+(e) GET /activities/{id} and entity_display
        Map<String, Object> activity = assertSingle(allPerms().body(map(
            "entity_type", "ACCOUNT", "entity_id", accountId, "activity_type", "CALL",
            "subject", "Gọi khách xác nhận đơn")).post("/api/v1/crm/activities"),
            "CRM_ACTIVITY_CREATED");
        String activityId = String.valueOf(activity.get("id"));
        String display = String.valueOf(activity.get("entity_display"));
        assertTrue(display.contains("Công ty Gap"), "entity_display must include name: " + display);
        assertFalse(display.contains(accountId), "entity_display must not leak UUID");
        Map<String, Object> fetched = assertSingle(allPerms().get("/api/v1/crm/activities/"
            + activityId), "CRM_ACTIVITY_GET_SUCCESS");
        assertEquals(activityId, fetched.get("id"));
        assertEquals(display, fetched.get("entity_display"));
        assertError(allPerms().get("/api/v1/crm/activities/" + UUID.randomUUID()), 404,
            "CRM_ACTIVITY_NOT_FOUND");

        // (f) Customer360OverviewDto exact keys
        Map<String, Object> overview = assertSingle(allPerms().get("/api/v1/crm/accounts/"
            + accountId + "/overview"), "CRM_ACCOUNT_OVERVIEW_SUCCESS");
        assertEquals(Set.of("profile", "contacts", "open_opportunities", "orders_summary",
            "ar_summary", "tickets_summary", "recent_activities"), overview.keySet());

        // (g) PUT lead does not change status
        String leadId = createLead("Lead Gap", "0900000001", null);
        assertStatus(allPerms().body(map("name", "Lead Gap 2", "status", "CONVERTED"))
            .put("/api/v1/crm/leads/" + leadId), 200);
        Map<String, Object> lead = assertSingle(allPerms().get("/api/v1/crm/leads/" + leadId),
            "CRM_LEAD_GET_SUCCESS");
        assertEquals("Lead Gap 2", lead.get("name"));
        assertEquals("NEW", lead.get("status"));

        // (h) quotation create/update ignore note (no note column in schema)
        Map<String, Object> quoteBody = map("account_id", accountId, "note", "ghi chú ngoài schema",
            "lines", List.of(line(stock.skuId(), 1, 100000, 0, 0)));
        Map<String, Object> quote = assertSingle(allPerms().body(quoteBody)
            .post("/api/v1/crm/quotations"), "CRM_QUOTATION_CREATED");
        String quoteId = String.valueOf(quote.get("id"));
        assertFalse(quote.containsKey("note"));
        Map<String, Object> updated = assertSingle(allPerms().body(map("note", "vẫn không có",
            "valid_until", "2027-06-30")).put("/api/v1/crm/quotations/" + quoteId),
            "CRM_QUOTATION_UPDATED");
        assertFalse(updated.containsKey("note"));

        // (b) approval_task_id on QuotationDetailDto
        Map<String, Object> highQuote = createQuotation(accountId,
            List.of(line(stock.skuId(), 1, 100000, 30, 0)));
        String highId = String.valueOf(highQuote.get("id"));
        assertNull(assertSingle(allPerms().get("/api/v1/crm/quotations/" + highId),
            "CRM_QUOTATION_GET_SUCCESS").get("approval_task_id"));
        assertStatus(allPerms().body(map("note", "cần duyệt 30%"))
            .post("/api/v1/crm/quotations/" + highId + "/submit"), 200);
        Map<String, Object> pendingQuote = assertSingle(allPerms().get("/api/v1/crm/quotations/"
            + highId), "CRM_QUOTATION_GET_SUCCESS");
        String instanceId = openWorkflowInstance("QUOTATION", UUID.fromString(highId));
        assertEquals(pendingTaskId(instanceId), pendingQuote.get("approval_task_id"));

        // convert-to-order from an approved quotation
        Map<String, Object> lowQuote = createQuotation(accountId,
            List.of(line(stock.skuId(), 2, 100000, 0, 0)));
        String lowId = String.valueOf(lowQuote.get("id"));
        assertStatus(allPerms().body(map("note", "ok"))
            .post("/api/v1/crm/quotations/" + lowId + "/submit"), 200);
        String convertKey = "conv-" + UUID.randomUUID();
        Map<String, Object> converted = assertSingle(allPerms().body(map(
            "expected_delivery_date", "2027-01-15", "idempotency_key", convertKey))
            .post("/api/v1/crm/quotations/" + lowId + "/convert-to-order"),
            "CRM_QUOTATION_CONVERTED");
        String soId = String.valueOf(converted.get("id"));
        assertEquals("DRAFT", converted.get("status"));
        assertEquals(lowId, converted.get("quotation_id"));
        assertEquals(0, decimal(converted.get("grand_total")).compareTo(new BigDecimal("200000.00")));
        assertEquals(1, ((List<?>) converted.get("lines")).size());
        Map<String, Object> replay = assertSingle(allPerms().body(map(
            "expected_delivery_date", "2027-01-15", "idempotency_key", convertKey))
            .post("/api/v1/crm/quotations/" + lowId + "/convert-to-order"),
            "CRM_QUOTATION_CONVERTED");
        assertEquals(soId, replay.get("id"));
        assertError(allPerms().body(map("idempotency_key", "conv2-" + UUID.randomUUID()))
            .post("/api/v1/crm/quotations/" + lowId + "/convert-to-order"), 409,
            "CRM_QUOTATION_ALREADY_CONVERTED");
        assertEquals("CONVERTED", assertSingle(allPerms().get("/api/v1/crm/quotations/" + lowId),
            "CRM_QUOTATION_GET_SUCCESS").get("status"));
        assertEquals(1, CrmTestModuleEventPublisher.events(tenantId, "crm.quotation.converted")
            .size());
    }

    private BigDecimal snapshot(String accountId, String column) {
        String value = CrmTestDb.queryString("SELECT " + column + "::text FROM crm_credit_snapshots "
            + "WHERE tenant_id = ? AND account_id = ?", tenantId, UUID.fromString(accountId));
        return value == null ? BigDecimal.ZERO : new BigDecimal(value);
    }
}
