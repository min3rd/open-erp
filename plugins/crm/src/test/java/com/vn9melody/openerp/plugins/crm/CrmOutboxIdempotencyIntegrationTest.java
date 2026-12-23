package com.vn9melody.openerp.plugins.crm;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vn9melody.openerp.plugin.sdk.port.WorkflowCommandPort;
import com.vn9melody.openerp.plugins.crm.service.CrmDoctplEventHandler;
import com.vn9melody.openerp.plugins.crm.service.CrmInventoryEventHandler;
import com.vn9melody.openerp.plugins.crm.service.CrmWorkflowEventHandler;
import com.vn9melody.openerp.plugins.crm.support.CrmTestDb;
import com.vn9melody.openerp.plugins.crm.support.CrmTestEnv809;
import com.vn9melody.openerp.plugins.crm.support.CrmTestModuleEventPublisher;
import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * TASK-809 — outbox handlers and idempotency on real PostgreSQL 16 + Redis:
 * {@code inventory.voucher.reversed}, {@code workflow.instance.completed}
 * (quotation, contract, credit limit, customer merge, payment reversal) and
 * {@code doctpl.output.issued}/{@code doctpl.email.sent}, guarded by
 * {@code crm_processed_events}.
 */
@QuarkusTest
@QuarkusTestResource(value = CrmTestEnv809.class, restrictToAnnotatedClass = true)
class CrmOutboxIdempotencyIntegrationTest extends CrmFlowTestBase {

    @Inject CrmInventoryEventHandler inventoryHandler;
    @Inject CrmWorkflowEventHandler workflowHandler;
    @Inject CrmDoctplEventHandler doctplHandler;
    @Inject WorkflowCommandPort workflowPort;

    @Test
    @DisplayName("inventory.voucher.reversed reverses delivery and RMA settlement append-only, idempotent by event id")
    void inventoryReversedEventsAreIdempotent() {
        bootstrapWorkflow();
        updateSettings(map("credit_override_enabled", false, "preorder_backorder_enabled", false));
        StockFixture stock = seedStock("OUT-SKU-1", "PCS", "10");
        String accountId = createAccount("Công ty Đảo Bút Toán", map("credit_limit", 5000000));
        Map<String, Object> order = createOrder(accountId,
            List.of(line(stock.skuId(), 3, 100000, 0, 0)), null);
        String orderId = String.valueOf(order.get("id"));
        assertSingle(confirmOrder(orderId, "out-confirm-" + UUID.randomUUID()),
            "CRM_SALES_ORDER_CONFIRMED");
        UUID originalVoucher = UUID.randomUUID();
        inventoryHandler.handle(domainEvent(UUID.randomUUID(), tenantId,
            "inventory.voucher.posted", "inventory", "voucher", originalVoucher.toString(),
            deliveryPostedPayload(UUID.fromString(orderId), String.valueOf(order.get("order_no")),
                originalVoucher, "DN-OUT-1", List.of(deliveryLine(stock.skuId(), "3")))));
        assertEquals(0, snapshot(accountId, "open_receivable")
            .compareTo(new BigDecimal("300000.00")));

        UUID reversalEventId = UUID.randomUUID();
        UUID reversalVoucher = UUID.randomUUID();
        Map<String, Object> reversedPayload = new LinkedHashMap<>();
        reversedPayload.put("voucher_id", reversalVoucher.toString());
        reversedPayload.put("voucher_no", "REV-OUT-1");
        reversedPayload.put("voucher_type", "REVERSAL");
        reversedPayload.put("reference_type", "SALES_ORDER");
        reversedPayload.put("reference_id", orderId);
        reversedPayload.put("reversal_of_id", originalVoucher.toString());
        reversedPayload.put("reversed_at", Instant.now().toString());
        var reversedEvent = domainEvent(reversalEventId, tenantId, "inventory.voucher.reversed",
            "inventory", "voucher", reversalVoucher.toString(), reversedPayload);
        inventoryHandler.handle(reversedEvent);
        Map<String, Object> orderAfter = assertSingle(allPerms().get("/api/v1/crm/sales-orders/"
            + orderId), "CRM_SALES_ORDER_GET_SUCCESS");
        assertEquals(0, decimal(orderAfter.get("delivered_amount")).compareTo(BigDecimal.ZERO));
        assertEquals(1L, CrmTestDb.queryLong("SELECT count(*) FROM crm_receivable_ledger "
            + "WHERE tenant_id = ? AND order_id = ? AND entry_type = 'ADJUSTMENT'", tenantId,
            UUID.fromString(orderId)));
        assertEquals(0, snapshot(accountId, "open_receivable").compareTo(BigDecimal.ZERO));
        assertEquals(1, CrmTestModuleEventPublisher.events(tenantId,
            "crm.sales_order.delivery_reversed").size());
        inventoryHandler.handle(reversedEvent);
        assertEquals(1L, CrmTestDb.queryLong("SELECT count(*) FROM crm_receivable_ledger "
            + "WHERE tenant_id = ? AND order_id = ? AND entry_type = 'ADJUSTMENT'", tenantId,
            UUID.fromString(orderId)));

        // RMA credit note then RETURN_IN reversal
        String lineId = String.valueOf(((List<?>) orderAfter.get("lines")).stream()
            .map(l -> ((Map<?, ?>) l).get("id")).findFirst().orElseThrow());
        Map<String, Object> rma = assertSingle(allPerms().body(map("order_id", orderId,
            "method", "CREDIT_NOTE", "reason_code", "DEFECT",
            "lines", List.of(map("order_line_id", lineId, "qty", 2))))
            .post("/api/v1/crm/sales-returns"), "CRM_RMA_CREATED");
        String rmaId = String.valueOf(rma.get("id"));
        assertStatus(allPerms().body(map("note", "duyệt")).post("/api/v1/crm/sales-returns/"
            + rmaId + "/submit"), 200);
        String taskId = pendingTaskId(openWorkflowInstance("RMA", UUID.fromString(rmaId)));
        Map<String, Object> approved = assertSingle(allPerms(tenantId, adminUserId).body(map(
            "task_id", taskId, "action", "APPROVE", "comment", "ok"))
            .post("/api/v1/crm/sales-returns/" + rmaId + "/approval-action"),
            "CRM_RMA_APPROVAL_ACTION_SUCCESS");
        UUID returnVoucher = UUID.fromString(String.valueOf(approved.get("inventory_voucher_id")));
        inventoryHandler.handle(domainEvent(UUID.randomUUID(), tenantId,
            "inventory.voucher.posted", "inventory", "voucher", returnVoucher.toString(),
            returnPostedPayload(UUID.fromString(rmaId), String.valueOf(approved.get("rma_no")),
                returnVoucher, String.valueOf(approved.get("inventory_voucher_no")),
                List.of(deliveryLine(stock.skuId(), "2")))));
        assertEquals("COMPLETED", assertSingle(allPerms().get("/api/v1/crm/sales-returns/"
            + rmaId), "CRM_RMA_GET_SUCCESS").get("status"));
        assertEquals(1L, CrmTestDb.queryLong("SELECT count(*) FROM crm_receivable_ledger "
            + "WHERE tenant_id = ? AND rma_id = ? AND entry_type = 'RETURN_CREDIT'", tenantId,
            UUID.fromString(rmaId)));

        UUID rmaReversalEvent = UUID.randomUUID();
        Map<String, Object> rmaReversedPayload = new LinkedHashMap<>();
        rmaReversedPayload.put("voucher_id", UUID.randomUUID().toString());
        rmaReversedPayload.put("voucher_no", "REV-RMA-1");
        rmaReversedPayload.put("voucher_type", "REVERSAL");
        rmaReversedPayload.put("reference_type", "SALES_RETURN");
        rmaReversedPayload.put("reference_id", rmaId);
        rmaReversedPayload.put("reversal_of_id", returnVoucher.toString());
        rmaReversedPayload.put("reversed_at", Instant.now().toString());
        var rmaReversed = domainEvent(rmaReversalEvent, tenantId, "inventory.voucher.reversed",
            "inventory", "voucher", UUID.randomUUID().toString(), rmaReversedPayload);
        inventoryHandler.handle(rmaReversed);
        List<Map<String, Object>> settlements = assertList(allPerms()
            .get("/api/v1/crm/sales-returns/" + rmaId + "/settlements"),
            "CRM_RMA_SETTLEMENT_LIST_SUCCESS");
        assertEquals("REVERSED", settlements.get(0).get("status"));
        assertEquals(1L, CrmTestDb.queryLong("SELECT count(*) FROM crm_receivable_ledger "
            + "WHERE tenant_id = ? AND rma_id = ? AND entry_type = 'ADJUSTMENT'", tenantId,
            UUID.fromString(rmaId)));
        assertEquals(1, CrmTestModuleEventPublisher.events(tenantId, "crm.rma.settlement_reversed")
            .size());
        inventoryHandler.handle(rmaReversed);
        assertEquals(1L, CrmTestDb.queryLong("SELECT count(*) FROM crm_receivable_ledger "
            + "WHERE tenant_id = ? AND rma_id = ? AND entry_type = 'ADJUSTMENT'", tenantId,
            UUID.fromString(rmaId)));
    }

    @Test
    @DisplayName("workflow.instance.completed callbacks: quotation, contract reject, credit limit, customer merge, payment reversal; idempotent")
    void workflowCompletedCallbacksAndIdempotency() {
        bootstrapWorkflow();
        updateSettings(map("discount_approval_threshold_pct", 10, "credit_override_enabled", false));

        // Quotation discount approval completed outside CRM approval endpoint
        String accountId = createAccount("Công ty Workflow", map("credit_limit", 5000000));
        Map<String, Object> quote = createQuotation(accountId,
            List.of(line(UUID.randomUUID(), 1, 100000, 30, 0)));
        String quoteId = String.valueOf(quote.get("id"));
        assertStatus(allPerms().body(map("note", "duyệt 30%"))
            .post("/api/v1/crm/quotations/" + quoteId + "/submit"), 200);
        String quoteInstance = openWorkflowInstance("QUOTATION", UUID.fromString(quoteId));
        String quoteTask = pendingTaskId(quoteInstance);
        withCaller(adminUserId, "SALES_MANAGER", () -> workflowPort.act(UUID.fromString(quoteTask),
            adminUserId, "APPROVE", "Đồng ý", null, null));
        UUID quoteEvent = UUID.randomUUID();
        var quoteCompleted = workflowCompleted(quoteEvent, quoteInstance, "APPROVED", "crm.discount_approval");
        workflowHandler.handle(quoteCompleted);
        assertEquals("APPROVED", assertSingle(allPerms().get("/api/v1/crm/quotations/" + quoteId),
            "CRM_QUOTATION_GET_SUCCESS").get("status"));
        assertEquals("APPROVED", CrmTestDb.queryString("SELECT status FROM crm_workflow_links "
            + "WHERE tenant_id = ? AND workflow_instance_id = ?", tenantId,
            UUID.fromString(quoteInstance)));
        assertEquals(1L, CrmTestDb.queryLong("SELECT count(*) FROM crm_approval_history WHERE "
            + "tenant_id = ? AND entity_type = 'QUOTATION' AND entity_id = ? AND decision = 'APPROVE'",
            tenantId, UUID.fromString(quoteId)));
        workflowHandler.handle(quoteCompleted);
        assertEquals(1L, CrmTestDb.queryLong("SELECT count(*) FROM crm_approval_history WHERE "
            + "tenant_id = ? AND entity_type = 'QUOTATION' AND entity_id = ? AND decision = 'APPROVE'",
            tenantId, UUID.fromString(quoteId)));

        // Contract rejection
        Map<String, Object> contract = assertSingle(allPerms().body(map(
            "account_id", accountId, "title", "HĐ bị từ chối", "start_date", "2026-01-01",
            "end_date", "2027-01-01", "contract_value", 1000000, "currency_code", "VND"))
            .post("/api/v1/crm/contracts"), "CRM_CONTRACT_CREATED");
        String contractId = String.valueOf(contract.get("id"));
        assertStatus(allPerms().body(map("note", "trình")).post("/api/v1/crm/contracts/"
            + contractId + "/submit"), 200);
        String contractInstance = openWorkflowInstance("CONTRACT", UUID.fromString(contractId));
        String contractTask = pendingTaskId(contractInstance);
        withCaller(adminUserId, "CFO", () -> workflowPort.act(UUID.fromString(contractTask),
            adminUserId, "REJECT", "Điều khoản chưa đạt", null, null));
        var contractRejected = workflowCompleted(UUID.randomUUID(), contractInstance, "REJECTED",
            "crm.contract_approval");
        workflowHandler.handle(contractRejected);
        assertEquals("REJECTED", assertSingle(allPerms().get("/api/v1/crm/contracts/" + contractId),
            "CRM_CONTRACT_GET_SUCCESS").get("status"));
        workflowHandler.handle(contractRejected);
        assertEquals(1L, CrmTestDb.queryLong("SELECT count(*) FROM crm_approval_history WHERE "
            + "tenant_id = ? AND entity_type = 'CONTRACT' AND entity_id = ? AND decision = 'REJECT'",
            tenantId, UUID.fromString(contractId)));

        // Credit limit change approval
        String limitAccount = createAccount("Công ty Hạn Mức WF", map("credit_limit", 100000));
        Map<String, Object> limitReq = assertSingle(allPerms().body(map(
            "new_limit", 500000, "payment_term_code", "NET45", "reason", "tăng hạn mức"))
            .post("/api/v1/crm/accounts/" + limitAccount + "/credit-limit-requests"),
            "CRM_CREDIT_LIMIT_REQUESTED");
        String limitInstance = String.valueOf(limitReq.get("workflow_instance_id"));
        String limitTask = pendingTaskId(limitInstance);
        withCaller(adminUserId, "CFO", () -> workflowPort.act(UUID.fromString(limitTask),
            adminUserId, "APPROVE", "ok", null, null));
        var limitCompleted = workflowCompleted(UUID.randomUUID(), limitInstance, "APPROVED",
            "crm.credit_limit_change");
        workflowHandler.handle(limitCompleted);
        Map<String, Object> limitAccountAfter = assertSingle(allPerms().get("/api/v1/crm/accounts/"
            + limitAccount), "CRM_ACCOUNT_GET_SUCCESS");
        assertEquals(0, decimal(limitAccountAfter.get("credit_limit"))
            .compareTo(new BigDecimal("500000")));
        assertEquals("NET45", limitAccountAfter.get("payment_term_code"));
        assertNull(limitAccountAfter.get("credit_limit_pending"));
        assertEquals("500000.00", CrmTestDb.queryString("SELECT credit_limit::text "
            + "FROM crm_credit_snapshots WHERE tenant_id = ? AND account_id = ?", tenantId,
            UUID.fromString(limitAccount)));
        workflowHandler.handle(limitCompleted);

        // Customer merge approval (source has an open receivable)
        addEmployee(otherActorId, "NV002", "Nguyễn Văn B");
        String targetAccount = createAccount("Công ty Đích Merge", null);
        String sourceAccount = createAccount("Công ty Nguồn Merge", null);
        CrmTestDb.executeInTenant(tenantId, "INSERT INTO crm_receivable_ledger (id, tenant_id, "
            + "account_id, entry_type, entry_date, due_date, debit_amount, credit_amount, "
            + "currency_code, created_by, created_at) VALUES (?, ?, ?, 'ORDER_DELIVERED', "
            + "current_date, current_date + 5, 300000, 0, 'VND', ?, now())", UUID.randomUUID(),
            tenantId, UUID.fromString(sourceAccount), actorId);
        Map<String, Object> mergePending = assertSingle(allPerms(tenantId, otherActorId)
            .body(map("source_account_id", sourceAccount))
            .post("/api/v1/crm/accounts/" + targetAccount + "/merge"), "CRM_ACCOUNT_MERGED");
        assertEquals("PENDING_APPROVAL", mergePending.get("status"));
        String mergeInstance = String.valueOf(mergePending.get("workflow_instance_id"));
        String mergeTask = pendingTaskId(mergeInstance);
        withCaller(adminUserId, "CRM_ADMIN", () -> workflowPort.act(UUID.fromString(mergeTask),
            adminUserId, "APPROVE", "ok", null, null));
        var mergeCompleted = workflowCompleted(UUID.randomUUID(), mergeInstance, "APPROVED",
            "crm.customer_merge");
        workflowHandler.handle(mergeCompleted);
        Map<String, Object> sourceAfter = assertSingle(allPerms().get("/api/v1/crm/accounts/"
            + sourceAccount), "CRM_ACCOUNT_GET_SUCCESS");
        assertEquals(targetAccount, sourceAfter.get("merged_into_account_id"));
        assertEquals("INACTIVE", sourceAfter.get("status"));
        workflowHandler.handle(mergeCompleted);

        // Payment reversal approval through workflow completion
        updateSettings(map("preorder_backorder_enabled", false));
        StockFixture stock = seedStock("OUT-SKU-2", "PCS", "5");
        Map<String, Object> order = createOrder(limitAccount,
            List.of(line(stock.skuId(), 3, 100000, 0, 0)), null);
        String orderId = String.valueOf(order.get("id"));
        assertSingle(confirmOrder(orderId, "out-wf-" + UUID.randomUUID()),
            "CRM_SALES_ORDER_CONFIRMED");
        UUID voucherId = UUID.randomUUID();
        inventoryHandler.handle(domainEvent(UUID.randomUUID(), tenantId,
            "inventory.voucher.posted", "inventory", "voucher", voucherId.toString(),
            deliveryPostedPayload(UUID.fromString(orderId), String.valueOf(order.get("order_no")),
                voucherId, "DN-OUT-2", List.of(deliveryLine(stock.skuId(), "3")))));
        Map<String, Object> receipt = assertSingle(allPerms().body(map(
            "account_id", limitAccount, "receipt_date", java.time.LocalDate.now().toString(),
            "amount", 300000, "payment_method", "BANK_TRANSFER",
            "allocations", List.of(map("order_id", orderId, "amount", 300000,
                "allocation_type", "ORDER"))))
            .post("/api/v1/crm/payment-receipts"), "CRM_PAYMENT_RECEIPT_CREATED");
        String receiptId = String.valueOf(receipt.get("id"));
        // maker-checker SoD: another actor requests the reversal of the receipt
        assertStatus(allPerms(tenantId, otherActorId).body(map("reason", "sai sót",
            "idempotency_key", "rev-wf-" + UUID.randomUUID()))
            .post("/api/v1/crm/payment-receipts/" + receiptId + "/reverse"), 200);
        String revInstance = openWorkflowInstance("PAYMENT_RECEIPT", UUID.fromString(receiptId));
        String revTask = pendingTaskId(revInstance);
        withCaller(adminUserId, "CFO", () -> workflowPort.act(UUID.fromString(revTask),
            adminUserId, "APPROVE", "ok", null, null));
        var revCompleted = workflowCompleted(UUID.randomUUID(), revInstance, "APPROVED",
            "crm.payment_reversal");
        workflowHandler.handle(revCompleted);
        assertEquals("REVERSED", assertSingle(allPerms().get("/api/v1/crm/payment-receipts/"
            + receiptId), "CRM_PAYMENT_RECEIPT_GET_SUCCESS").get("status"));
        assertEquals(1L, CrmTestDb.queryLong("SELECT count(*) FROM crm_receivable_ledger WHERE "
            + "tenant_id = ? AND receipt_id = ? AND entry_type = 'REVERSAL'", tenantId,
            UUID.fromString(receiptId)));
        workflowHandler.handle(revCompleted);
        assertEquals(1L, CrmTestDb.queryLong("SELECT count(*) FROM crm_receivable_ledger WHERE "
            + "tenant_id = ? AND receipt_id = ? AND entry_type = 'REVERSAL'", tenantId,
            UUID.fromString(receiptId)));

        // unknown workflow instance is recorded and ignored
        UUID unknownEvent = UUID.randomUUID();
        workflowHandler.handle(workflowCompleted(unknownEvent, UUID.randomUUID().toString(),
            "APPROVED", "crm.unknown"));
        assertEquals("NO_LINK", CrmTestDb.queryString("SELECT result_code FROM "
            + "crm_processed_events WHERE tenant_id = ? AND event_id = ?", tenantId, unknownEvent));
    }

    @Test
    @DisplayName("doctpl.output.issued / doctpl.email.sent handlers create links and timeline idempotently; non-CRM sources ignored")
    void doctplHandlersAreIdempotent() {
        UUID snapshotId = UUID.randomUUID();
        UUID eventId = UUID.randomUUID();
        Map<String, Object> issuedPayload = new LinkedHashMap<>();
        issuedPayload.put("snapshot_id", snapshotId.toString());
        issuedPayload.put("document_code", "DOC-OUT-1");
        issuedPayload.put("source_entity_type", "CRM_SALES_ORDER");
        issuedPayload.put("source_record_id", UUID.randomUUID().toString());
        issuedPayload.put("format", "PDF");
        issuedPayload.put("issued_at", Instant.now().toString());
        var issuedEvent = domainEvent(eventId, tenantId, "doctpl.output.issued",
            "document-template", "output_snapshot", snapshotId.toString(), issuedPayload);
        doctplHandler.handle(issuedEvent);
        assertEquals(1L, CrmTestDb.queryLong("SELECT count(*) FROM crm_document_links WHERE "
            + "tenant_id = ? AND doctpl_snapshot_id = ? AND entity_type = 'SALES_ORDER' "
            + "AND document_type = 'SALES_ORDER' AND status = 'ISSUED'", tenantId, snapshotId));
        doctplHandler.handle(issuedEvent);
        assertEquals(1L, CrmTestDb.queryLong("SELECT count(*) FROM crm_document_links WHERE "
            + "tenant_id = ? AND doctpl_snapshot_id = ?", tenantId, snapshotId));
        // same snapshot via a new event -> ALREADY, still one link
        doctplHandler.handle(domainEvent(UUID.randomUUID(), tenantId, "doctpl.output.issued",
            "document-template", "output_snapshot", snapshotId.toString(), issuedPayload));
        assertEquals(1L, CrmTestDb.queryLong("SELECT count(*) FROM crm_document_links WHERE "
            + "tenant_id = ? AND doctpl_snapshot_id = ?", tenantId, snapshotId));

        // non-CRM source ignored
        Map<String, Object> foreign = new LinkedHashMap<>(issuedPayload);
        foreign.put("snapshot_id", UUID.randomUUID().toString());
        foreign.put("source_entity_type", "HR_CONTRACT");
        UUID foreignEvent = UUID.randomUUID();
        doctplHandler.handle(domainEvent(foreignEvent, tenantId, "doctpl.output.issued",
            "document-template", "output_snapshot", UUID.randomUUID().toString(), foreign));
        assertEquals("IGNORED_NON_CRM", CrmTestDb.queryString("SELECT result_code FROM "
            + "crm_processed_events WHERE tenant_id = ? AND event_id = ?", tenantId,
            foreignEvent));
        assertEquals(1L, CrmTestDb.queryLong("SELECT count(*) FROM crm_document_links WHERE "
            + "tenant_id = ?", tenantId));

        // doctpl.email.sent creates email log + EMAIL timeline activity once
        UUID emailLogId = UUID.randomUUID();
        UUID sentEventId = UUID.randomUUID();
        Map<String, Object> emailPayload = new LinkedHashMap<>();
        emailPayload.put("email_log_id", emailLogId.toString());
        emailPayload.put("snapshot_id", snapshotId.toString());
        emailPayload.put("source_entity_type", "CRM_QUOTATION");
        emailPayload.put("source_record_id", UUID.randomUUID().toString());
        emailPayload.put("status", "SENT");
        emailPayload.put("sent_at", Instant.now().toString());
        var emailEvent = domainEvent(sentEventId, tenantId, "doctpl.email.sent",
            "document-template", "email_log", emailLogId.toString(), emailPayload);
        doctplHandler.handle(emailEvent);
        assertEquals(1L, CrmTestDb.queryLong("SELECT count(*) FROM crm_email_logs WHERE "
            + "tenant_id = ? AND doctpl_email_log_id = ? AND status = 'SENT'", tenantId,
            emailLogId));
        assertEquals(1L, CrmTestDb.queryLong("SELECT count(*) FROM crm_activities WHERE "
            + "tenant_id = ? AND source_event_id = ? AND activity_type = 'EMAIL'", tenantId,
            sentEventId));
        doctplHandler.handle(emailEvent);
        assertEquals(1L, CrmTestDb.queryLong("SELECT count(*) FROM crm_email_logs WHERE "
            + "tenant_id = ? AND doctpl_email_log_id = ?", tenantId, emailLogId));
        assertEquals(1L, CrmTestDb.queryLong("SELECT count(*) FROM crm_activities WHERE "
            + "tenant_id = ? AND source_event_id = ? AND activity_type = 'EMAIL'", tenantId,
            sentEventId));
        assertTrue(CrmTestDb.queryLong("SELECT count(*) FROM crm_processed_events WHERE "
            + "tenant_id = ? AND event_type = 'doctpl.email.sent'", tenantId) >= 1L);
        assertNotNull(CrmTestDb.queryString("SELECT sent_at::text FROM crm_email_logs WHERE "
            + "tenant_id = ? AND doctpl_email_log_id = ?", tenantId, emailLogId));
    }

    @Test
    @DisplayName("BUG-824: doctpl.* events require source_module=document-template; email timeline + link idempotent; non-CRM ignored")
    void doctplSourceModuleSupportsAndTimelineIdempotency() {
        UUID quotationId = UUID.randomUUID();
        UUID snapshotId = UUID.randomUUID();
        UUID emailLogId = UUID.randomUUID();
        UUID sentEventId = UUID.randomUUID();
        Map<String, Object> emailPayload = new LinkedHashMap<>();
        emailPayload.put("email_log_id", emailLogId.toString());
        emailPayload.put("snapshot_id", snapshotId.toString());
        emailPayload.put("source_entity_type", "CRM_QUOTATION");
        emailPayload.put("source_record_id", quotationId.toString());
        emailPayload.put("status", "SENT");
        emailPayload.put("sent_at", Instant.now().toString());
        var mappedEmail = domainEvent(sentEventId, tenantId, "doctpl.email.sent",
            "document-template", "email_log", emailLogId.toString(), emailPayload);
        UUID outputEventId = UUID.randomUUID();
        Map<String, Object> outputPayload = new LinkedHashMap<>();
        outputPayload.put("snapshot_id", snapshotId.toString());
        outputPayload.put("document_code", "DOC-824");
        outputPayload.put("source_entity_type", "CRM_QUOTATION");
        outputPayload.put("source_record_id", quotationId.toString());
        outputPayload.put("format", "PDF");
        outputPayload.put("issued_at", Instant.now().toString());
        var mappedOutput = domainEvent(outputEventId, tenantId, "doctpl.output.issued",
            "document-template", "output_snapshot", snapshotId.toString(), outputPayload);
        var legacyCoreEmail = domainEvent(UUID.randomUUID(), tenantId, "doctpl.email.sent",
            "core", "email_log", emailLogId.toString(), emailPayload);

        assertTrue(doctplHandler.supports(mappedEmail));
        assertTrue(doctplHandler.supports(mappedOutput));
        assertFalse(doctplHandler.supports(legacyCoreEmail),
            "source_module=core must not match the CRM document-template consumer");

        doctplHandler.handle(mappedEmail);
        assertEquals(1L, CrmTestDb.queryLong("SELECT count(*) FROM crm_email_logs WHERE "
            + "tenant_id = ? AND doctpl_email_log_id = ? AND entity_type = 'QUOTATION' "
            + "AND status = 'SENT'", tenantId, emailLogId));
        assertEquals(1L, CrmTestDb.queryLong("SELECT count(*) FROM crm_activities WHERE "
            + "tenant_id = ? AND source_event_id = ? AND entity_type = 'QUOTATION' "
            + "AND entity_id = ? AND activity_type = 'EMAIL' AND subject = 'EMAIL_SENT'",
            tenantId, sentEventId, quotationId));
        assertEquals("APPLIED", CrmTestDb.queryString("SELECT result_code FROM "
            + "crm_processed_events WHERE tenant_id = ? AND event_id = ?", tenantId,
            sentEventId));

        // Replay of the same event keeps one email log + one EMAIL activity.
        doctplHandler.handle(mappedEmail);
        assertEquals(1L, CrmTestDb.queryLong("SELECT count(*) FROM crm_email_logs WHERE "
            + "tenant_id = ? AND doctpl_email_log_id = ?", tenantId, emailLogId));
        assertEquals(1L, CrmTestDb.queryLong("SELECT count(*) FROM crm_activities WHERE "
            + "tenant_id = ? AND entity_id = ? AND activity_type = 'EMAIL'", tenantId,
            quotationId));

        // Non-CRM source is recorded as ignored and never touches CRM rows.
        UUID foreignEventId = UUID.randomUUID();
        Map<String, Object> foreignPayload = new LinkedHashMap<>(emailPayload);
        foreignPayload.put("source_entity_type", "HR_CONTRACT");
        foreignPayload.put("email_log_id", UUID.randomUUID().toString());
        doctplHandler.handle(domainEvent(foreignEventId, tenantId, "doctpl.email.sent",
            "document-template", "email_log", UUID.randomUUID().toString(), foreignPayload));
        assertEquals("IGNORED_NON_CRM", CrmTestDb.queryString("SELECT result_code FROM "
            + "crm_processed_events WHERE tenant_id = ? AND event_id = ?", tenantId,
            foreignEventId));
        assertEquals(1L, CrmTestDb.queryLong("SELECT count(*) FROM crm_email_logs WHERE "
            + "tenant_id = ?", tenantId));
        assertEquals(1L, CrmTestDb.queryLong("SELECT count(*) FROM crm_activities WHERE "
            + "tenant_id = ? AND activity_type = 'EMAIL'", tenantId));

        // doctpl.output.issued with document-template source creates the link once.
        doctplHandler.handle(mappedOutput);
        assertEquals(1L, CrmTestDb.queryLong("SELECT count(*) FROM crm_document_links WHERE "
            + "tenant_id = ? AND doctpl_snapshot_id = ? AND document_code = 'DOC-824'",
            tenantId, snapshotId));
        assertEquals("CREATED", CrmTestDb.queryString("SELECT result_code FROM "
            + "crm_processed_events WHERE tenant_id = ? AND event_id = ?", tenantId,
            outputEventId));
        doctplHandler.handle(mappedOutput);
        assertEquals(1L, CrmTestDb.queryLong("SELECT count(*) FROM crm_document_links WHERE "
            + "tenant_id = ? AND doctpl_snapshot_id = ?", tenantId, snapshotId));
    }

    private com.vn9melody.openerp.plugin.sdk.event.ModuleDomainEvent workflowCompleted(
            UUID eventId, String instanceId, String outcome, String definitionKey) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("instance_id", instanceId);
        payload.put("outcome", outcome);
        payload.put("status", "COMPLETED");
        payload.put("definition_key", definitionKey);
        payload.put("comment", "workflow comment");
        return domainEvent(eventId, tenantId, "workflow.instance.completed", "workflow",
            "WorkflowInstance", instanceId, payload);
    }

    private BigDecimal snapshot(String accountId, String column) {
        String value = CrmTestDb.queryString("SELECT " + column + "::text FROM crm_credit_snapshots "
            + "WHERE tenant_id = ? AND account_id = ?", tenantId, UUID.fromString(accountId));
        return value == null ? BigDecimal.ZERO : new BigDecimal(value);
    }
}
