package com.vn9melody.openerp.plugins.crm;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vn9melody.openerp.plugins.crm.service.CrmInventoryEventHandler;
import com.vn9melody.openerp.plugins.crm.support.CrmTestDb;
import com.vn9melody.openerp.plugins.crm.support.CrmTestEnv809;
import com.vn9melody.openerp.plugins.crm.support.CrmTestModuleEventPublisher;
import com.vn9melody.openerp.plugins.crm.support.CrmTestModuleStatusPort;
import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.response.Response;
import jakarta.inject.Inject;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * TASK-809 — Group J Sales Returns (RMA): return caps, three settlement
 * methods, in-process {@code RETURN_IN} DRAFT creation in the approval
 * transaction and settlement only after {@code inventory.voucher.posted}
 * {@code RETURN_IN}, on real PostgreSQL 16 + Redis.
 */
@QuarkusTest
@QuarkusTestResource(value = CrmTestEnv809.class, restrictToAnnotatedClass = true)
class CrmRmaApiIntegrationTest extends CrmFlowTestBase {

    @Inject CrmInventoryEventHandler inventoryHandler;

    @Test
    @DisplayName("RMA cap, credit note settlement only after RETURN_IN posted event, idempotency and inventory fail-closed")
    void rmaCreditNoteSettlementAfterStockReceived() {
        bootstrapWorkflow();
        updateSettings(map("credit_override_enabled", false, "preorder_backorder_enabled", false));
        StockFixture stock = seedStock("RMA-SKU-1", "PCS", "20");
        String accountId = createAccount("Công ty Trả Hàng", map("credit_limit", 5000000));
        String orderId = createDeliveredOrder(accountId, stock, 5, "DN-RMA-1");
        String lineId = orderLineId(orderId);

        String createKey = "rma-create-" + UUID.randomUUID();
        Map<String, Object> createBody = map(
            "order_id", orderId, "method", "CREDIT_NOTE", "reason_code", "DEFECT",
            "reason_note", "Lỗi nhà sản xuất", "restocking_fee", 10000,
            "lines", List.of(map("order_line_id", lineId, "qty", 2, "condition", "GOOD",
                "restocking_fee", 5000)),
            "idempotency_key", createKey);
        Map<String, Object> rma = assertSingle(allPerms().body(createBody)
            .post("/api/v1/crm/sales-returns"), "CRM_RMA_CREATED");
        String rmaId = String.valueOf(rma.get("id"));
        assertTrue(String.valueOf(rma.get("rma_no")).startsWith("RMA-"));
        assertEquals("DRAFT", rma.get("status"));
        assertEquals(0, decimal(rma.get("restocking_fee")).compareTo(new BigDecimal("10000")));
        assertEquals(0, decimal(rma.get("accepted_return_amount"))
            .compareTo(new BigDecimal("190000.00")));
        assertEquals(rmaId, assertSingle(allPerms().body(createBody)
            .post("/api/v1/crm/sales-returns"), "CRM_RMA_CREATED").get("id"));

        // cap: 2 already requested (non-cancelled) + 4 > 5 delivered
        Response cap = allPerms().body(map("order_id", orderId, "method", "CREDIT_NOTE",
            "reason_code", "DEFECT",
            "lines", List.of(map("order_line_id", lineId, "qty", 4))))
            .post("/api/v1/crm/sales-returns");
        assertError(cap, 422, "CRM_RMA_CAP_EXCEEDED");
        assertEquals(lineId, cap.jsonPath().getString("params.line_id"));
        assertEquals(0, decimal(cap.jsonPath().get("params.max_returnable"))
            .compareTo(new BigDecimal("3")));
        assertEquals(0, decimal(cap.jsonPath().get("params.requested"))
            .compareTo(new BigDecimal("4")));
        assertPaged(allPerms().get("/api/v1/crm/sales-returns/" + rmaId + "/lines"),
            "CRM_RMA_LINE_LIST_SUCCESS");

        Map<String, Object> submitted = assertSingle(allPerms().body(map("note", "đề nghị duyệt"))
            .post("/api/v1/crm/sales-returns/" + rmaId + "/submit"), "CRM_RMA_SUBMITTED");
        assertEquals("PENDING_APPROVAL", submitted.get("status"));
        String instanceId = openWorkflowInstance("RMA", UUID.fromString(rmaId));
        String taskId = pendingTaskId(instanceId);

        // SoD: requester cannot approve own RMA
        assertError(allPerms().body(map("task_id", taskId, "action", "APPROVE",
            "comment", "tự duyệt")).post("/api/v1/crm/sales-returns/" + rmaId
            + "/approval-action"), 403, "SOD_VIOLATION");
        Map<String, Object> approved = assertSingle(allPerms(tenantId, adminUserId).body(map(
            "task_id", taskId, "action", "APPROVE", "comment", "Đồng ý trả hàng"))
            .post("/api/v1/crm/sales-returns/" + rmaId + "/approval-action"),
            "CRM_RMA_APPROVAL_ACTION_SUCCESS");
        assertEquals("APPROVED_WAIT_INVENTORY", approved.get("status"));
        assertNotNull(approved.get("inventory_voucher_id"));
        assertNotNull(approved.get("inventory_voucher_no"));
        assertEquals(1, CrmTestModuleEventPublisher.events(tenantId, "crm.rma.approved").size());
        // no debt reduction before stock is received
        assertEquals(0L, CrmTestDb.queryLong("SELECT count(*) FROM crm_receivable_ledger "
            + "WHERE tenant_id = ? AND rma_id = ?", tenantId, UUID.fromString(rmaId)));
        assertError(allPerms().body(map("idempotency_key", "settle-early-" + UUID.randomUUID()))
            .post("/api/v1/crm/sales-returns/" + rmaId + "/settle"), 409,
            "CRM_RMA_NOT_STOCK_RECEIVED");

        // RETURN_IN posted event -> STOCK_RECEIVED + automatic settlement
        UUID returnEvent = UUID.randomUUID();
        UUID voucherId = UUID.fromString(String.valueOf(approved.get("inventory_voucher_id")));
        var posted = domainEvent(returnEvent, tenantId, "inventory.voucher.posted", "inventory",
            "voucher", voucherId.toString(), returnPostedPayload(UUID.fromString(rmaId),
                String.valueOf(approved.get("rma_no")), voucherId,
                String.valueOf(approved.get("inventory_voucher_no")),
                List.of(deliveryLine(stock.skuId(), "2"))));
        inventoryHandler.handle(posted);
        Map<String, Object> completed = assertSingle(allPerms().get("/api/v1/crm/sales-returns/"
            + rmaId), "CRM_RMA_GET_SUCCESS");
        assertEquals("COMPLETED", completed.get("status"));
        assertNotNull(completed.get("stock_received_at"));
        List<Map<String, Object>> settlements = assertList(allPerms()
            .get("/api/v1/crm/sales-returns/" + rmaId + "/settlements"),
            "CRM_RMA_SETTLEMENT_LIST_SUCCESS");
        assertEquals(1, settlements.size());
        assertEquals("CREDIT_NOTE", settlements.get(0).get("method"));
        assertEquals("POSTED", settlements.get(0).get("status"));
        assertEquals(0, decimal(settlements.get(0).get("amount"))
            .compareTo(new BigDecimal("190000.00")));
        assertEquals(1L, CrmTestDb.queryLong("SELECT count(*) FROM crm_receivable_ledger "
            + "WHERE tenant_id = ? AND rma_id = ? AND entry_type = 'RETURN_CREDIT'", tenantId,
            UUID.fromString(rmaId)));
        assertEquals(1, CrmTestModuleEventPublisher.events(tenantId, "crm.rma.stock_received")
            .size());
        assertEquals(1, CrmTestModuleEventPublisher.events(tenantId, "crm.rma.settled").size());
        inventoryHandler.handle(posted);
        assertEquals(1L, CrmTestDb.queryLong("SELECT count(*) FROM crm_receivable_ledger "
            + "WHERE tenant_id = ? AND rma_id = ? AND entry_type = 'RETURN_CREDIT'", tenantId,
            UUID.fromString(rmaId)));
        assertEquals(String.valueOf(settlements.get(0).get("id")), String.valueOf(assertSingle(
            allPerms().body(map("idempotency_key", "settle-retry-" + UUID.randomUUID()))
                .post("/api/v1/crm/sales-returns/" + rmaId + "/settle"), "CRM_RMA_SETTLED")
            .get("id")));

        // cancel a DRAFT RMA
        Map<String, Object> draft = assertSingle(allPerms().body(map("order_id", orderId,
            "method", "REFUND", "reason_code", "WRONG_ITEM",
            "lines", List.of(map("order_line_id", lineId, "qty", 1))))
            .post("/api/v1/crm/sales-returns"), "CRM_RMA_CREATED");
        Map<String, Object> cancelled = assertSingle(allPerms().body(map("reason", "khách đổi ý"))
            .post("/api/v1/crm/sales-returns/" + draft.get("id") + "/cancel"),
            "CRM_RMA_CANCELLED");
        assertEquals("CANCELLED", cancelled.get("status"));

        // inventory disabled -> approval fails closed (403) and rolls back
        Map<String, Object> guarded = assertSingle(allPerms().body(map("order_id", orderId,
            "method", "CREDIT_NOTE", "reason_code", "DEFECT",
            "lines", List.of(map("order_line_id", lineId, "qty", 1))))
            .post("/api/v1/crm/sales-returns"), "CRM_RMA_CREATED");
        String guardedId = String.valueOf(guarded.get("id"));
        assertStatus(allPerms().body(map("note", "duyệt")).post("/api/v1/crm/sales-returns/"
            + guardedId + "/submit"), 200);
        String guardedTask = pendingTaskId(openWorkflowInstance("RMA", UUID.fromString(guardedId)));
        CrmTestModuleStatusPort.disable("inventory");
        try {
            Response blocked = allPerms(tenantId, adminUserId).body(map("task_id", guardedTask,
                "action", "APPROVE", "comment", "ok")).post("/api/v1/crm/sales-returns/"
                + guardedId + "/approval-action");
            assertError(blocked, 403, "MODULE_DISABLED_FOR_TENANT");
        } finally {
            CrmTestModuleStatusPort.enable("inventory");
        }
        assertEquals("PENDING_APPROVAL", assertSingle(allPerms().get("/api/v1/crm/sales-returns/"
            + guardedId), "CRM_RMA_GET_SUCCESS").get("status"));
        assertStatus(allPerms().body(map("reason", "hủy sau lỗi kho")).post(
            "/api/v1/crm/sales-returns/" + guardedId + "/cancel"), 200);
    }

    @Test
    @DisplayName("REFUND creates a refund receipt and EXCHANGE creates a replacement order; neither settles before stock received")
    void refundAndExchangeSettlement() {
        bootstrapWorkflow();
        updateSettings(map("credit_override_enabled", false, "preorder_backorder_enabled", false));
        StockFixture stock = seedStock("RMA-SKU-2", "PCS", "20");
        String accountId = createAccount("Công ty Hoàn Tiền", map("credit_limit", 5000000));
        String orderId = createDeliveredOrder(accountId, stock, 4, "DN-RMA-2");
        String lineId = orderLineId(orderId);
        BigDecimal openAfterDelivery = snapshot(accountId, "open_receivable");
        assertEquals(0, openAfterDelivery.compareTo(new BigDecimal("400000.00")));

        // REFUND
        Map<String, Object> refundRma = assertSingle(allPerms().body(map("order_id", orderId,
            "method", "REFUND", "reason_code", "DAMAGED",
            "lines", List.of(map("order_line_id", lineId, "qty", 1))))
            .post("/api/v1/crm/sales-returns"), "CRM_RMA_CREATED");
        String refundId = String.valueOf(refundRma.get("id"));
        assertApprovedAndReceived(refundId, stock, "1", "DN-RMA-2");
        Map<String, Object> refundDetail = assertSingle(allPerms().get("/api/v1/crm/sales-returns/"
            + refundId), "CRM_RMA_GET_SUCCESS");
        assertEquals("COMPLETED", refundDetail.get("status"));
        List<Map<String, Object>> refundSettlements = assertList(allPerms()
            .get("/api/v1/crm/sales-returns/" + refundId + "/settlements"),
            "CRM_RMA_SETTLEMENT_LIST_SUCCESS");
        assertEquals("REFUND", refundSettlements.get(0).get("method"));
        assertNotNull(refundSettlements.get(0).get("refund_receipt_id"));
        String refundReceiptNo = CrmTestDb.queryString(
            "SELECT receipt_no FROM crm_payment_receipts WHERE tenant_id = ? AND id = ?", tenantId,
            UUID.fromString(String.valueOf(refundSettlements.get(0).get("refund_receipt_id"))));
        assertTrue(refundReceiptNo.startsWith("RFD-"));
        assertEquals(0, snapshot(accountId, "open_receivable")
            .compareTo(new BigDecimal("300000.00")));

        // EXCHANGE
        Map<String, Object> exchangeRma = assertSingle(allPerms().body(map("order_id", orderId,
            "method", "EXCHANGE", "reason_code", "WRONG_ITEM",
            "lines", List.of(map("order_line_id", lineId, "qty", 1))))
            .post("/api/v1/crm/sales-returns"), "CRM_RMA_CREATED");
        String exchangeId = String.valueOf(exchangeRma.get("id"));
        assertApprovedAndReceived(exchangeId, stock, "1", "DN-RMA-2");
        List<Map<String, Object>> exchangeSettlements = assertList(allPerms()
            .get("/api/v1/crm/sales-returns/" + exchangeId + "/settlements"),
            "CRM_RMA_SETTLEMENT_LIST_SUCCESS");
        assertEquals("EXCHANGE", exchangeSettlements.get(0).get("method"));
        String exchangeOrderId = String.valueOf(exchangeSettlements.get(0).get("exchange_order_id"));
        assertNotNull(exchangeOrderId);
        Map<String, Object> replacement = assertSingle(allPerms().get("/api/v1/crm/sales-orders/"
            + exchangeOrderId), "CRM_SALES_ORDER_GET_SUCCESS");
        assertEquals("DRAFT", replacement.get("status"));
        assertEquals(1, ((List<?>) replacement.get("lines")).size());
        assertEquals(0L, CrmTestDb.queryLong("SELECT count(*) FROM crm_receivable_ledger "
            + "WHERE tenant_id = ? AND rma_id = ?", tenantId, UUID.fromString(exchangeId)));
        assertEquals(0, snapshot(accountId, "open_receivable")
            .compareTo(new BigDecimal("300000.00")));

        // list / detail / filters
        Map<String, Object> list = assertPaged(allPerms().queryParam("account_id", accountId)
            .get("/api/v1/crm/sales-returns"), "CRM_RMA_LIST_SUCCESS");
        assertEquals(2, ((Number) list.get("total_items")).intValue());
        assertError(allPerms().queryParam("method", "BAD").get("/api/v1/crm/sales-returns"), 400,
            "CRM_INVALID_ENUM");
        assertError(allPerms().get("/api/v1/crm/sales-returns/" + UUID.randomUUID()), 404,
            "CRM_RMA_NOT_FOUND");
    }

    private String createDeliveredOrder(String accountId, StockFixture stock, int qty,
                                        String voucherNo) {
        Map<String, Object> order = createOrder(accountId,
            List.of(line(stock.skuId(), qty, 100000, 0, 0)), null);
        String orderId = String.valueOf(order.get("id"));
        assertSingle(confirmOrder(orderId, "rma-confirm-" + UUID.randomUUID()),
            "CRM_SALES_ORDER_CONFIRMED");
        UUID voucherId = UUID.randomUUID();
        inventoryHandler.handle(domainEvent(UUID.randomUUID(), tenantId,
            "inventory.voucher.posted", "inventory", "voucher", voucherId.toString(),
            deliveryPostedPayload(UUID.fromString(orderId), String.valueOf(order.get("order_no")),
                voucherId, voucherNo, List.of(deliveryLine(stock.skuId(), String.valueOf(qty))))));
        assertEquals("DELIVERED", assertSingle(allPerms().get("/api/v1/crm/sales-orders/"
            + orderId), "CRM_SALES_ORDER_GET_SUCCESS").get("status"));
        return orderId;
    }

    private String orderLineId(String orderId) {
        Map<String, Object> detail = assertSingle(allPerms().get("/api/v1/crm/sales-orders/"
            + orderId), "CRM_SALES_ORDER_GET_SUCCESS");
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> lines = (List<Map<String, Object>>) detail.get("lines");
        return String.valueOf(lines.get(0).get("id"));
    }

    private void assertApprovedAndReceived(String rmaId, StockFixture stock, String qty,
                                           String voucherNo) {
        assertStatus(allPerms().body(map("note", "duyệt")).post("/api/v1/crm/sales-returns/"
            + rmaId + "/submit"), 200);
        String instanceId = openWorkflowInstance("RMA", UUID.fromString(rmaId));
        String taskId = pendingTaskId(instanceId);
        Map<String, Object> approved = assertSingle(allPerms(tenantId, adminUserId).body(map(
            "task_id", taskId, "action", "APPROVE", "comment", "ok"))
            .post("/api/v1/crm/sales-returns/" + rmaId + "/approval-action"),
            "CRM_RMA_APPROVAL_ACTION_SUCCESS");
        assertEquals("APPROVED_WAIT_INVENTORY", approved.get("status"));
        assertNull(approved.get("stock_received_at"));
        UUID voucherId = UUID.fromString(String.valueOf(approved.get("inventory_voucher_id")));
        inventoryHandler.handle(domainEvent(UUID.randomUUID(), tenantId,
            "inventory.voucher.posted", "inventory", "voucher", voucherId.toString(),
            returnPostedPayload(UUID.fromString(rmaId), String.valueOf(approved.get("rma_no")),
                voucherId, String.valueOf(approved.get("inventory_voucher_no")),
                List.of(deliveryLine(stock.skuId(), qty)))));
    }

    private BigDecimal snapshot(String accountId, String column) {
        String value = CrmTestDb.queryString("SELECT " + column + "::text FROM crm_credit_snapshots "
            + "WHERE tenant_id = ? AND account_id = ?", tenantId, UUID.fromString(accountId));
        return value == null ? BigDecimal.ZERO : new BigDecimal(value);
    }
}
