package com.vn9melody.openerp.plugins.crm;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vn9melody.openerp.plugins.crm.service.CrmInventoryEventHandler;
import com.vn9melody.openerp.plugins.crm.support.CrmTestDb;
import com.vn9melody.openerp.plugins.crm.support.CrmTestEnv809;
import com.vn9melody.openerp.plugins.crm.support.CrmTestModuleEventPublisher;
import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.RestAssured;
import io.restassured.response.Response;
import jakarta.inject.Inject;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * TASK-809 — Groups H/I Contracts, payment milestones, payment receipts,
 * append-only receivable ledger, AR aging 5 buckets, payment reversal workflow
 * and Customer 360 debt subresources on real PostgreSQL 16 + Redis.
 */
@QuarkusTest
@QuarkusTestResource(value = CrmTestEnv809.class, restrictToAnnotatedClass = true)
class CrmContractArApiIntegrationTest extends CrmFlowTestBase {

    @Inject CrmInventoryEventHandler inventoryHandler;

    @Test
    @DisplayName("Contract lifecycle, approval workflow, milestones, linked orders, renewal/expiry evaluation")
    void contractLifecycleMilestonesOrdersAndRenewal() {
        bootstrapWorkflow();
        String accountId = createAccount("Công ty Hợp Đồng", map("credit_limit", 5000000));
        Map<String, Object> createBody = map(
            "account_id", accountId, "title", "Hợp đồng cung cấp 2026",
            "start_date", "2026-01-01", "end_date", "2027-12-31",
            "contract_value", 100000000, "currency_code", "VND", "renewal_notice_days", 30);
        Map<String, Object> contract = assertSingle(allPerms().body(createBody)
            .post("/api/v1/crm/contracts"), "CRM_CONTRACT_CREATED");
        String contractId = String.valueOf(contract.get("id"));
        assertTrue(String.valueOf(contract.get("contract_no")).startsWith("CTR-"));
        assertEquals("DRAFT", contract.get("status"));
        assertError(allPerms().body(map("account_id", accountId, "start_date", "2026-01-01",
            "end_date", "2027-01-01")).post("/api/v1/crm/contracts"), 400,
            "CRM_VALIDATION_FAILED");
        assertError(allPerms().body(map("account_id", accountId, "title", "HĐ sai ngày",
            "start_date", "2027-01-01", "end_date", "2026-01-01"))
            .post("/api/v1/crm/contracts"), 400, "CRM_VALIDATION_FAILED");

        Map<String, Object> pending = assertSingle(allPerms().body(map("note", "trình duyệt"))
            .post("/api/v1/crm/contracts/" + contractId + "/submit"), "CRM_CONTRACT_SUBMITTED");
        assertEquals("PENDING_APPROVAL", pending.get("status"));
        String instanceId = openWorkflowInstance("CONTRACT", UUID.fromString(contractId));
        String taskId = pendingTaskId(instanceId);
        Map<String, Object> active = assertSingle(allPerms(tenantId, adminUserId).body(map(
            "task_id", taskId, "action", "APPROVE", "comment", "Đồng ý"))
            .post("/api/v1/crm/contracts/" + contractId + "/approval-action"),
            "CRM_CONTRACT_APPROVAL_ACTION_SUCCESS");
        assertEquals("ACTIVE", active.get("status"));
        assertNotNull(active.get("signed_date"));
        assertEquals(1, CrmTestModuleEventPublisher.events(tenantId, "crm.contract.activated").size());

        // milestones: create / list / update / delete
        Map<String, Object> m1 = assertSingle(allPerms().body(map(
            "name", "Đợt 1", "due_date", "2027-01-31", "amount", 30000000))
            .post("/api/v1/crm/contracts/" + contractId + "/milestones"),
            "CRM_CONTRACT_MILESTONE_CREATED");
        String milestoneId = String.valueOf(m1.get("id"));
        assertEquals(1, ((Number) m1.get("milestone_no")).intValue());
        assertEquals("PLANNED", m1.get("status"));
        Map<String, Object> m1Updated = assertSingle(allPerms().body(map("amount", 40000000))
            .put("/api/v1/crm/contracts/" + contractId + "/milestones/" + milestoneId),
            "CRM_CONTRACT_MILESTONE_UPDATED");
        assertEquals(0, decimal(m1Updated.get("amount")).compareTo(new BigDecimal("40000000")));
        Map<String, Object> m2 = assertSingle(allPerms().body(map(
            "name", "Đợt 2", "due_date", "2027-06-30", "amount", 20000000))
            .post("/api/v1/crm/contracts/" + contractId + "/milestones"),
            "CRM_CONTRACT_MILESTONE_CREATED");
        assertStatus(allPerms().delete("/api/v1/crm/contracts/" + contractId + "/milestones/"
            + m2.get("id")), 200);
        List<Map<String, Object>> milestones = assertList(allPerms()
            .get("/api/v1/crm/contracts/" + contractId + "/milestones"),
            "CRM_CONTRACT_MILESTONE_LIST_SUCCESS");
        assertEquals(1, milestones.size());
        assertPaged(allPerms().queryParam("account_id", accountId)
            .get("/api/v1/crm/payment-milestones"), "CRM_PAYMENT_MILESTONE_LIST_SUCCESS");

        // linked orders
        String orderId = String.valueOf(createOrder(accountId,
            List.of(line(UUID.randomUUID(), 1, 1000000, 0, 0)), null).get("id"));
        Map<String, Object> linked = assertSingle(allPerms().body(map(
            "sales_order_ids", List.of(orderId)))
            .post("/api/v1/crm/contracts/" + contractId + "/orders"),
            "CRM_CONTRACT_ORDERS_LINKED");
        assertEquals(1, ((List<?>) linked.get("orders")).size());
        Map<String, Object> orders = assertPaged(allPerms()
            .get("/api/v1/crm/contracts/" + contractId + "/orders"),
            "CRM_CONTRACT_ORDER_LIST_SUCCESS");
        assertEquals(1, ((Number) orders.get("total_items")).intValue());

        // invalid enum / sort / filters
        assertError(allPerms().queryParam("status", "BAD").get("/api/v1/crm/contracts"), 400,
            "CRM_INVALID_ENUM");
        assertError(allPerms().queryParam("sort", "title").get("/api/v1/crm/contracts"), 400,
            "CRM_UNSUPPORTED_SORT");
        assertPaged(allPerms().queryParam("account_id", accountId)
            .get("/api/v1/crm/contracts"), "CRM_CONTRACT_LIST_SUCCESS");

        // terminate (milestones preserved)
        Map<String, Object> terminated = assertSingle(allPerms().body(map("reason", "Hết nhu cầu"))
            .post("/api/v1/crm/contracts/" + contractId + "/terminate"), "CRM_CONTRACT_TERMINATED");
        assertEquals("TERMINATED", terminated.get("status"));
        assertEquals(1, ((List<?>) terminated.get("milestones")).size());
        assertEquals("TERMINATED", assertSingle(allPerms().body(map("reason", "lần nữa"))
            .post("/api/v1/crm/contracts/" + contractId + "/terminate"),
            "CRM_CONTRACT_TERMINATED").get("status"));
        assertEquals(1, CrmTestModuleEventPublisher.events(tenantId, "crm.contract.terminated")
            .size());

        // renewal due + expiry evaluation via list (lazy SLA evaluator)
        String expiringId = createAndActivateContract(accountId, "Hợp đồng sắp hết hạn",
            LocalDate.now().minusMonths(6), LocalDate.now().plusDays(10));
        String expiredId = createAndActivateContract(accountId, "Hợp đồng hết hạn",
            LocalDate.now().minusMonths(6), LocalDate.now().minusDays(1));
        assertPaged(allPerms().queryParam("account_id", accountId).get("/api/v1/crm/contracts"),
            "CRM_CONTRACT_LIST_SUCCESS");
        assertEquals("EXPIRING_SOON", assertSingle(allPerms().get("/api/v1/crm/contracts/"
            + expiringId), "CRM_CONTRACT_GET_SUCCESS").get("status"));
        assertEquals("EXPIRED", assertSingle(allPerms().get("/api/v1/crm/contracts/" + expiredId),
            "CRM_CONTRACT_GET_SUCCESS").get("status"));
        assertTrue(CrmTestModuleEventPublisher.events(tenantId, "crm.contract.renewal_due").stream()
            .anyMatch(e -> expiringId.equals(e.aggregateId())));
        assertTrue(CrmTestDb.queryLong("SELECT count(*) FROM crm_field_diffs WHERE tenant_id = ? "
            + "AND entity_type = 'CONTRACT' AND entity_id = ? AND field_name = 'status' "
            + "AND new_value = '\"EXPIRED\"'", tenantId, UUID.fromString(expiredId)) >= 1L);
    }

    @Test
    @DisplayName("Receipt allocation, append-only ledger, aging buckets, reversal workflow, export and Customer 360 debt")
    void paymentReceiptAllocationReversalAgingAndDebt() {
        bootstrapWorkflow();
        updateSettings(map("credit_override_enabled", false, "preorder_backorder_enabled", false));
        StockFixture stock = seedStock("AR-SKU-1", "PCS", "5");
        String accountId = createAccount("Công ty Công Nợ", map("credit_limit", 5000000));
        LocalDate today = LocalDate.now();
        Map<String, Object> order = createOrder(accountId,
            List.of(line(stock.skuId(), 3, 100000, 0, 0)),
            map("expected_delivery_date", today.minusDays(10).toString()));
        String orderId = String.valueOf(order.get("id"));
        String orderNo = String.valueOf(order.get("order_no"));
        assertSingle(confirmOrder(orderId, "ar-confirm-" + UUID.randomUUID()),
            "CRM_SALES_ORDER_CONFIRMED");
        UUID voucherId = UUID.randomUUID();
        inventoryHandler.handle(domainEvent(UUID.randomUUID(), tenantId,
            "inventory.voucher.posted", "inventory", "voucher", voucherId.toString(),
            deliveryPostedPayload(UUID.fromString(orderId), orderNo, voucherId, "DN-AR-1",
                List.of(deliveryLine(stock.skuId(), "3")))));

        Map<String, Object> ledger = assertPaged(allPerms().queryParam("account_id", accountId)
            .queryParam("entry_type", "ORDER_DELIVERED").get("/api/v1/crm/receivables/ledger"),
            "CRM_RECEIVABLE_LEDGER_LIST_SUCCESS");
        assertEquals(1, ((Number) ledger.get("total_items")).intValue());

        Map<String, Object> summary = assertSingle(allPerms()
            .queryParam("as_of", today.toString())
            .get("/api/v1/crm/receivables/aging/summary"),
            "CRM_RECEIVABLE_AGING_SUMMARY_SUCCESS");
        assertEquals(0, decimal(summary.get("total_outstanding"))
            .compareTo(new BigDecimal("300000.00")));
        assertEquals(0, decimal(summary.get("total_overdue"))
            .compareTo(new BigDecimal("300000.00")));
        assertEquals(5, ((List<?>) summary.get("buckets")).size());
        Map<String, Object> agingCustomers = assertPaged(allPerms()
            .queryParam("as_of", today.toString()).queryParam("aging_bucket", "DAYS_1_30")
            .get("/api/v1/crm/receivables/aging/customers"),
            "CRM_RECEIVABLE_AGING_CUSTOMERS_SUCCESS");
        assertEquals(1, ((Number) agingCustomers.get("total_items")).intValue());
        assertTrue(CrmTestModuleEventPublisher.events(tenantId, "crm.receivable.overdue").stream()
            .anyMatch(e -> accountId.equals(e.payload().get("account_id"))));

        // receipt with allocation to the order
        String receiptKey = "rcpt-" + UUID.randomUUID();
        Map<String, Object> receiptBody = map("account_id", accountId,
            "receipt_date", today.toString(), "amount", 300000, "payment_method", "BANK_TRANSFER",
            "bank_reference", "FT-001",
            "allocations", List.of(map("order_id", orderId, "amount", 300000,
                "allocation_type", "ORDER")),
            "idempotency_key", receiptKey);
        Map<String, Object> receipt = assertSingle(allPerms().body(receiptBody)
            .post("/api/v1/crm/payment-receipts"), "CRM_PAYMENT_RECEIPT_CREATED");
        String receiptId = String.valueOf(receipt.get("id"));
        assertTrue(String.valueOf(receipt.get("receipt_no")).startsWith("RCPT-"));
        assertEquals("POSTED", receipt.get("status"));
        assertEquals(1, ((List<?>) receipt.get("allocations")).size());
        assertEquals(receiptId, assertSingle(allPerms().body(receiptBody)
            .post("/api/v1/crm/payment-receipts"), "CRM_PAYMENT_RECEIPT_CREATED").get("id"));
        assertEquals(0, snapshot(accountId, "open_receivable").compareTo(BigDecimal.ZERO));
        assertEquals(1, CrmTestModuleEventPublisher.events(tenantId, "crm.payment.recorded").size());

        // over-allocation rejected
        assertError(allPerms().body(map("account_id", accountId, "receipt_date", today.toString(),
            "amount", 50000, "payment_method", "CASH",
            "allocations", List.of(map("order_id", orderId, "amount", 50000,
                "allocation_type", "ORDER"))))
            .post("/api/v1/crm/payment-receipts"), 422, "CRM_ALLOCATION_EXCEEDS_RECEIVABLE");

        // reversal workflow with maker-checker SoD
        addEmployee(otherActorId, "NV002", "Nguyễn Văn B");
        assertError(allPerms().body(map("reason", "tự hoàn phiếu của mình",
            "idempotency_key", "rev-sod-" + UUID.randomUUID()))
            .post("/api/v1/crm/payment-receipts/" + receiptId + "/reverse"), 403,
            "SOD_VIOLATION");
        Map<String, Object> requested = assertSingle(allPerms(tenantId, otherActorId).body(map(
            "reason", "Nhập nhầm phiếu", "idempotency_key", "rev-" + UUID.randomUUID()))
            .post("/api/v1/crm/payment-receipts/" + receiptId + "/reverse"),
            "CRM_PAYMENT_RECEIPT_REVERSAL_REQUESTED");
        assertEquals("REVERSAL_PENDING", requested.get("status"));
        String revInstance = openWorkflowInstance("PAYMENT_RECEIPT", UUID.fromString(receiptId));
        String revTask = pendingTaskId(revInstance);
        assertError(allPerms(tenantId, otherActorId).body(map("task_id", revTask,
            "action", "APPROVE", "comment", "tự duyệt"))
            .post("/api/v1/crm/payment-receipts/" + receiptId + "/reversal-action"), 403,
            "SOD_VIOLATION");
        Map<String, Object> reversed = assertSingle(allPerms(tenantId, adminUserId).body(map(
            "task_id", revTask, "action", "APPROVE", "comment", "Đồng ý hoàn", "idempotency_key",
            "rev-act-" + UUID.randomUUID())).post("/api/v1/crm/payment-receipts/" + receiptId
            + "/reversal-action"), "CRM_PAYMENT_RECEIPT_REVERSAL_ACTION_SUCCESS");
        assertEquals("REVERSED", reversed.get("status"));
        assertEquals(1, CrmTestModuleEventPublisher.events(tenantId, "crm.payment.reversed").size());
        assertEquals(1L, CrmTestDb.queryLong("SELECT count(*) FROM crm_receivable_ledger "
            + "WHERE tenant_id = ? AND receipt_id = ? AND entry_type = 'REVERSAL'", tenantId,
            UUID.fromString(receiptId)));
        assertEquals(0, snapshot(accountId, "open_receivable")
            .compareTo(new BigDecimal("300000.00")));

        // aging export CSV + download + invalid format
        Map<String, Object> export = assertSingle(allPerms().body(map(
            "as_of", today.toString(), "format", "CSV"))
            .post("/api/v1/crm/receivables/aging/export"),
            "CRM_RECEIVABLE_AGING_EXPORT_SUCCESS");
        String downloadUrl = String.valueOf(export.get("download_url"));
        Response csv = allPerms().accept("text/csv").get(downloadUrl);
        assertStatus(csv, 200);
        assertTrue(csv.asString().contains("account_code"));
        assertTrue(csv.asString().contains("Công ty Công Nợ"));
        assertError(allPerms().body(map("format", "XLSX"))
            .post("/api/v1/crm/receivables/aging/export"), 400, "CRM_INVALID_ENUM");

        // Customer 360 debt subresources
        Map<String, Object> accountOrders = assertPaged(allPerms()
            .get("/api/v1/crm/accounts/" + accountId + "/orders"), "CRM_ACCOUNT_ORDERS_SUCCESS");
        assertEquals(1, ((Number) accountOrders.get("total_items")).intValue());
        Map<String, Object> accountSummary = assertSingle(allPerms()
            .get("/api/v1/crm/accounts/" + accountId + "/receivable-summary"),
            "CRM_RECEIVABLE_SUMMARY_SUCCESS");
        assertEquals(0, decimal(accountSummary.get("open_amount"))
            .compareTo(new BigDecimal("300000.00")));
        assertPaged(allPerms().get("/api/v1/crm/accounts/" + accountId + "/receivable-ledger"),
            "CRM_RECEIVABLE_LEDGER_SUCCESS");

        // milestone payment via receipt allocation; paid milestone cannot be deleted
        Map<String, Object> contract = assertSingle(allPerms().body(map(
            "account_id", accountId, "title", "HĐ đợt thanh toán",
            "start_date", today.toString(), "end_date", today.plusYears(1).toString(),
            "contract_value", 1000000, "currency_code", "VND"))
            .post("/api/v1/crm/contracts"), "CRM_CONTRACT_CREATED");
        String contractId = String.valueOf(contract.get("id"));
        Map<String, Object> milestone = assertSingle(allPerms().body(map(
            "name", "Đợt 1", "due_date", today.plusDays(15).toString(), "amount", 100000))
            .post("/api/v1/crm/contracts/" + contractId + "/milestones"),
            "CRM_CONTRACT_MILESTONE_CREATED");
        String milestoneId = String.valueOf(milestone.get("id"));
        Map<String, Object> milestoneReceipt = assertSingle(allPerms().body(map(
            "account_id", accountId, "receipt_date", today.toString(), "amount", 100000,
            "payment_method", "CASH",
            "allocations", List.of(map("milestone_id", milestoneId, "amount", 100000,
                "allocation_type", "MILESTONE"))))
            .post("/api/v1/crm/payment-receipts"), "CRM_PAYMENT_RECEIPT_CREATED");
        assertNotNull(milestoneReceipt.get("id"));
        List<Map<String, Object>> milestones = assertList(allPerms()
            .get("/api/v1/crm/contracts/" + contractId + "/milestones"),
            "CRM_CONTRACT_MILESTONE_LIST_SUCCESS");
        assertEquals("PAID", milestones.get(0).get("status"));
        assertError(allPerms().delete("/api/v1/crm/contracts/" + contractId + "/milestones/"
            + milestoneId), 409, "CRM_MILESTONE_IN_USE");
    }

    private String createAndActivateContract(String accountId, String title, LocalDate start,
                                             LocalDate end) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("account_id", accountId);
        body.put("title", title);
        body.put("start_date", start.toString());
        body.put("end_date", end.toString());
        body.put("contract_value", 1000000);
        body.put("currency_code", "VND");
        body.put("renewal_notice_days", 30);
        Map<String, Object> created = assertSingle(allPerms().body(body)
            .post("/api/v1/crm/contracts"), "CRM_CONTRACT_CREATED");
        String id = String.valueOf(created.get("id"));
        assertStatus(allPerms().body(map("note", "duyệt")).post("/api/v1/crm/contracts/" + id
            + "/submit"), 200);
        String instanceId = openWorkflowInstance("CONTRACT", UUID.fromString(id));
        String taskId = pendingTaskId(instanceId);
        assertSingle(allPerms(tenantId, adminUserId).body(map("task_id", taskId,
            "action", "APPROVE", "comment", "ok"))
            .post("/api/v1/crm/contracts/" + id + "/approval-action"),
            "CRM_CONTRACT_APPROVAL_ACTION_SUCCESS");
        return id;
    }

    private BigDecimal snapshot(String accountId, String column) {
        String value = CrmTestDb.queryString("SELECT " + column + "::text FROM crm_credit_snapshots "
            + "WHERE tenant_id = ? AND account_id = ?", tenantId, UUID.fromString(accountId));
        return value == null ? BigDecimal.ZERO : new BigDecimal(value);
    }
}
