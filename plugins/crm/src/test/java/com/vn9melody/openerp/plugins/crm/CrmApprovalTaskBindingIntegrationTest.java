package com.vn9melody.openerp.plugins.crm;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vn9melody.openerp.plugins.crm.bootstrap.CrmRolePermissionMatrix;
import com.vn9melody.openerp.plugins.crm.service.CrmInventoryEventHandler;
import com.vn9melody.openerp.plugins.crm.support.CrmTestDb;
import com.vn9melody.openerp.plugins.crm.support.CrmTestDirectoryStub;
import com.vn9melody.openerp.plugins.crm.support.CrmTestEnv823;
import com.vn9melody.openerp.plugins.crm.support.CrmTestModuleEventPublisher;
import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.response.Response;
import jakarta.inject.Inject;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * TASK-823 — BUG-841 (`IR-09`, High) on real PostgreSQL 16 + Redis 7 (dedicated
 * {@code openerp_test_s14_823_crm} + Redis index {@code /14}): the four CRM
 * approval-action endpoints must bind the client-supplied {@code task_id} to the
 * open workflow link of the entity being approved, before calling
 * {@code workflows.act}. A caller who holds the approve permission and is the
 * assignee/candidate of a <em>different</em> open task (even of another
 * workflow) must get 400 {@code CRM_VALIDATION_FAILED} with
 * {@code errors[0].field=task_id} / {@code errors[0].code=VALIDATION_INVALID}
 * and no mutation at all (tasks, instances, links, entity status, workflow
 * events, CRM events, approval history, field diffs, processed events).
 * Cross-role scenarios mirror the reviewer: BRANCH_MANAGER using their RMA task
 * on a contract and CFO using their contract task on an RMA.
 */
@QuarkusTest
@QuarkusTestResource(value = CrmTestEnv823.class, restrictToAnnotatedClass = true)
class CrmApprovalTaskBindingIntegrationTest extends CrmFlowTestBase {

    @Inject CrmInventoryEventHandler inventoryHandler;

    @Test
    @DisplayName("BUG-841: contract approval-action rejects task_id from another contract link without mutation")
    void contractApprovalActionRejectsTaskFromAnotherContractLink() {
        bootstrapWorkflow();
        UUID cfo = addRoleHolder(CrmRolePermissionMatrix.CFO, "CFO823A", "CFO Contract Binding");
        String accountId = createAccount("Công ty Binding Hợp Đồng", map("credit_limit", 5000000));

        String contractA = createContract(accountId, "Hợp đồng binding A");
        String contractB = createContract(accountId, "Hợp đồng binding B");
        submitContract(contractA);
        submitContract(contractB);
        String instanceA = openWorkflowInstance("CONTRACT", UUID.fromString(contractA));
        String instanceB = openWorkflowInstance("CONTRACT", UUID.fromString(contractB));
        String taskA = pendingTaskId(instanceA);
        String taskB = pendingTaskId(instanceB);
        assertTaskAssignedTo(taskA, cfo);
        assertTaskAssignedTo(taskB, cfo);

        Map<String, String> taskABefore = taskSnapshot(taskA);
        Map<String, String> taskBBefore = taskSnapshot(taskB);
        Map<String, String> instanceABefore = instanceSnapshot(instanceA);
        Map<String, String> instanceBBefore = instanceSnapshot(instanceB);
        Map<String, String> contractABefore = entitySnapshot("crm_contracts", contractA);
        Map<String, String> contractBBefore = entitySnapshot("crm_contracts", contractB);
        Map<String, Long> auditABefore = entityAuditSnapshot("CONTRACT", contractA);
        Map<String, Long> auditBBefore = entityAuditSnapshot("CONTRACT", contractB);
        Map<String, Long> tenantAuditBefore = tenantAuditSnapshot();

        // APPROVE contract A with contract B's open task (same caller, wrong link).
        assertInvalidTaskBinding(asRole(cfo, CrmRolePermissionMatrix.CFO)
            .body(map("task_id", taskB, "action", "APPROVE",
                "comment", "dùng task hợp đồng khác",
                "idempotency_key", "bug841-ctr-approve-" + UUID.randomUUID()))
            .post("/api/v1/crm/contracts/" + contractA + "/approval-action"));
        // REJECT contract A with contract B's open task (comment present -> still binding first).
        assertInvalidTaskBinding(asRole(cfo, CrmRolePermissionMatrix.CFO)
            .body(map("task_id", taskB, "action", "REJECT",
                "comment", "từ chối bằng task hợp đồng khác"))
            .post("/api/v1/crm/contracts/" + contractA + "/approval-action"));

        assertUnchanged(taskA, taskABefore, taskB, taskBBefore);
        assertEquals(instanceABefore, instanceSnapshot(instanceA));
        assertEquals(instanceBBefore, instanceSnapshot(instanceB));
        assertEquals(contractABefore, entitySnapshot("crm_contracts", contractA));
        assertEquals(contractBBefore, entitySnapshot("crm_contracts", contractB));
        assertEquals(auditABefore, entityAuditSnapshot("CONTRACT", contractA));
        assertEquals(auditBBefore, entityAuditSnapshot("CONTRACT", contractB));
        assertEquals(tenantAuditBefore, tenantAuditSnapshot());

        // Happy path: the entity's own open task still works (uppercase UUID accepted).
        Map<String, Object> approved = assertSingle(asRole(cfo, CrmRolePermissionMatrix.CFO)
            .body(map("task_id", taskA.toUpperCase(Locale.ROOT), "action", "APPROVE",
                "comment", "Đồng ý hợp đồng A"))
            .post("/api/v1/crm/contracts/" + contractA + "/approval-action"),
            "CRM_CONTRACT_APPROVAL_ACTION_SUCCESS");
        assertEquals("ACTIVE", approved.get("status"));
        assertEquals(contractBBefore, entitySnapshot("crm_contracts", contractB));
        assertEquals(auditBBefore, entityAuditSnapshot("CONTRACT", contractB));
    }

    @Test
    @DisplayName("BUG-841: quotation approval-action rejects task_id from another quotation link without mutation")
    void quotationApprovalActionRejectsTaskFromAnotherQuotationLink() {
        bootstrapWorkflow();
        updateSettings(map("discount_approval_threshold_pct", 10,
            "credit_override_enabled", true, "preorder_backorder_enabled", false));
        UUID salesManager = addRoleHolder(CrmRolePermissionMatrix.SALES_MANAGER, "SM823A",
            "Sales Manager Quotation Binding");
        String accountId = createAccount("Công ty Binding Báo Giá", map("credit_limit", 5000000));
        String skuId = UUID.randomUUID().toString();

        String quotationA = String.valueOf(createQuotation(accountId,
            List.of(line(UUID.fromString(skuId), 1, 100000, 20, 0))).get("id"));
        String quotationB = String.valueOf(createQuotation(accountId,
            List.of(line(UUID.fromString(skuId), 1, 100000, 20, 0))).get("id"));
        submitQuotation(quotationA);
        submitQuotation(quotationB);
        String instanceA = openWorkflowInstance("QUOTATION", UUID.fromString(quotationA));
        String instanceB = openWorkflowInstance("QUOTATION", UUID.fromString(quotationB));
        String taskA = pendingTaskId(instanceA);
        String taskB = pendingTaskId(instanceB);
        assertTaskAssignedTo(taskA, salesManager);
        assertTaskAssignedTo(taskB, salesManager);

        Map<String, String> taskABefore = taskSnapshot(taskA);
        Map<String, String> taskBBefore = taskSnapshot(taskB);
        Map<String, String> instanceABefore = instanceSnapshot(instanceA);
        Map<String, String> instanceBBefore = instanceSnapshot(instanceB);
        Map<String, String> quotationABefore = entitySnapshot("crm_quotations", quotationA);
        Map<String, String> quotationBBefore = entitySnapshot("crm_quotations", quotationB);
        Map<String, Long> auditABefore = entityAuditSnapshot("QUOTATION", quotationA);
        Map<String, Long> auditBBefore = entityAuditSnapshot("QUOTATION", quotationB);
        Map<String, Long> tenantAuditBefore = tenantAuditSnapshot();

        assertInvalidTaskBinding(asRole(salesManager, CrmRolePermissionMatrix.SALES_MANAGER,
            branchId)
            .body(map("task_id", taskB, "action", "APPROVE",
                "comment", "dùng task báo giá khác"))
            .post("/api/v1/crm/quotations/" + quotationA + "/approval-action"));

        assertUnchanged(taskA, taskABefore, taskB, taskBBefore);
        assertEquals(instanceABefore, instanceSnapshot(instanceA));
        assertEquals(instanceBBefore, instanceSnapshot(instanceB));
        assertEquals(quotationABefore, entitySnapshot("crm_quotations", quotationA));
        assertEquals(quotationBBefore, entitySnapshot("crm_quotations", quotationB));
        assertEquals(auditABefore, entityAuditSnapshot("QUOTATION", quotationA));
        assertEquals(auditBBefore, entityAuditSnapshot("QUOTATION", quotationB));
        assertEquals(tenantAuditBefore, tenantAuditSnapshot());

        Map<String, Object> approved = assertSingle(
            asRole(salesManager, CrmRolePermissionMatrix.SALES_MANAGER, branchId)
                .body(map("task_id", taskA, "action", "APPROVE",
                    "comment", "Đồng ý báo giá A"))
                .post("/api/v1/crm/quotations/" + quotationA + "/approval-action"),
            "CRM_QUOTATION_APPROVAL_ACTION_SUCCESS");
        assertEquals("APPROVED", approved.get("status"));
        assertEquals(quotationBBefore, entitySnapshot("crm_quotations", quotationB));
    }

    @Test
    @DisplayName("BUG-841: RMA approval-action rejects task_id from another RMA link without mutation")
    void rmaApprovalActionRejectsTaskFromAnotherRmaLink() {
        bootstrapWorkflow();
        updateSettings(map("credit_override_enabled", false, "preorder_backorder_enabled", false));
        UUID branchManager = addRoleHolder(CrmRolePermissionMatrix.BRANCH_MANAGER, "BM823A",
            "Branch Manager RMA Binding");
        StockFixture stock = seedStock("BIND-RMA-1", "PCS", "10");
        String accountId = createAccount("Công ty Binding RMA", map("credit_limit", 5000000));
        String orderId = createDeliveredOrder(accountId, stock, 5, "DN-BIND-RMA-1");
        String lineId = orderLineId(orderId);

        String rmaA = createRma(orderId, lineId);
        String rmaB = createRma(orderId, lineId);
        submitRma(rmaA);
        submitRma(rmaB);
        String instanceA = openWorkflowInstance("RMA", UUID.fromString(rmaA));
        String instanceB = openWorkflowInstance("RMA", UUID.fromString(rmaB));
        String taskA = pendingTaskId(instanceA);
        String taskB = pendingTaskId(instanceB);
        assertTaskAssignedTo(taskA, branchManager);
        assertTaskAssignedTo(taskB, branchManager);

        Map<String, String> taskABefore = taskSnapshot(taskA);
        Map<String, String> taskBBefore = taskSnapshot(taskB);
        Map<String, String> instanceABefore = instanceSnapshot(instanceA);
        Map<String, String> instanceBBefore = instanceSnapshot(instanceB);
        Map<String, String> rmaABefore = entitySnapshot("crm_sales_returns", rmaA);
        Map<String, String> rmaBBefore = entitySnapshot("crm_sales_returns", rmaB);
        Map<String, Long> auditABefore = entityAuditSnapshot("RMA", rmaA);
        Map<String, Long> auditBBefore = entityAuditSnapshot("RMA", rmaB);
        Map<String, Long> tenantAuditBefore = tenantAuditSnapshot();

        assertInvalidTaskBinding(asRole(branchManager, CrmRolePermissionMatrix.BRANCH_MANAGER,
            branchId)
            .body(map("task_id", taskB, "action", "APPROVE",
                "comment", "dùng task RMA khác"))
            .post("/api/v1/crm/sales-returns/" + rmaA + "/approval-action"));

        assertUnchanged(taskA, taskABefore, taskB, taskBBefore);
        assertEquals(instanceABefore, instanceSnapshot(instanceA));
        assertEquals(instanceBBefore, instanceSnapshot(instanceB));
        assertEquals(rmaABefore, entitySnapshot("crm_sales_returns", rmaA));
        assertEquals(rmaBBefore, entitySnapshot("crm_sales_returns", rmaB));
        assertEquals(auditABefore, entityAuditSnapshot("RMA", rmaA));
        assertEquals(auditBBefore, entityAuditSnapshot("RMA", rmaB));
        assertEquals(tenantAuditBefore, tenantAuditSnapshot());

        Map<String, Object> approved = assertSingle(
            asRole(branchManager, CrmRolePermissionMatrix.BRANCH_MANAGER, branchId)
                .body(map("task_id", taskA, "action", "APPROVE",
                    "comment", "Đồng ý RMA A"))
                .post("/api/v1/crm/sales-returns/" + rmaA + "/approval-action"),
            "CRM_RMA_APPROVAL_ACTION_SUCCESS");
        assertEquals("APPROVED_WAIT_INVENTORY", approved.get("status"));
        assertEquals(rmaBBefore, entitySnapshot("crm_sales_returns", rmaB));
    }

    @Test
    @DisplayName("BUG-841: payment reversal-action rejects task_id from another receipt link without mutation")
    void reversalActionRejectsTaskFromAnotherReceiptLink() {
        bootstrapWorkflow();
        UUID cfo = addRoleHolder(CrmRolePermissionMatrix.CFO, "CFO823D", "CFO Reversal Binding");
        String accountId = createAccount("Công ty Binding Hoàn Phiếu", map("credit_limit", 5000000));

        String receiptA = createReceipt(accountId, 100000);
        String receiptB = createReceipt(accountId, 100000);
        requestReversal(receiptA);
        requestReversal(receiptB);
        String instanceA = openWorkflowInstance("PAYMENT_RECEIPT", UUID.fromString(receiptA));
        String instanceB = openWorkflowInstance("PAYMENT_RECEIPT", UUID.fromString(receiptB));
        String taskA = pendingTaskId(instanceA);
        String taskB = pendingTaskId(instanceB);
        assertTaskAssignedTo(taskA, cfo);
        assertTaskAssignedTo(taskB, cfo);

        Map<String, String> taskABefore = taskSnapshot(taskA);
        Map<String, String> taskBBefore = taskSnapshot(taskB);
        Map<String, String> instanceABefore = instanceSnapshot(instanceA);
        Map<String, String> instanceBBefore = instanceSnapshot(instanceB);
        Map<String, String> receiptABefore = entitySnapshot("crm_payment_receipts", receiptA);
        Map<String, String> receiptBBefore = entitySnapshot("crm_payment_receipts", receiptB);
        Map<String, Long> auditABefore = entityAuditSnapshot("PAYMENT_RECEIPT", receiptA);
        Map<String, Long> auditBBefore = entityAuditSnapshot("PAYMENT_RECEIPT", receiptB);
        Map<String, Long> tenantAuditBefore = tenantAuditSnapshot();

        assertInvalidTaskBinding(asRole(cfo, CrmRolePermissionMatrix.CFO)
            .body(map("task_id", taskB, "action", "APPROVE",
                "comment", "dùng task hoàn phiếu khác",
                "idempotency_key", "bug841-rev-approve-" + UUID.randomUUID()))
            .post("/api/v1/crm/payment-receipts/" + receiptA + "/reversal-action"));

        assertUnchanged(taskA, taskABefore, taskB, taskBBefore);
        assertEquals(instanceABefore, instanceSnapshot(instanceA));
        assertEquals(instanceBBefore, instanceSnapshot(instanceB));
        assertEquals(receiptABefore, entitySnapshot("crm_payment_receipts", receiptA));
        assertEquals(receiptBBefore, entitySnapshot("crm_payment_receipts", receiptB));
        assertEquals(auditABefore, entityAuditSnapshot("PAYMENT_RECEIPT", receiptA));
        assertEquals(auditBBefore, entityAuditSnapshot("PAYMENT_RECEIPT", receiptB));
        assertEquals(tenantAuditBefore, tenantAuditSnapshot());

        Map<String, Object> reversed = assertSingle(asRole(cfo, CrmRolePermissionMatrix.CFO)
            .body(map("task_id", taskA, "action", "APPROVE",
                "comment", "Đồng ý hoàn phiếu A",
                "idempotency_key", "bug841-rev-approve-ok-" + UUID.randomUUID()))
            .post("/api/v1/crm/payment-receipts/" + receiptA + "/reversal-action"),
            "CRM_PAYMENT_RECEIPT_REVERSAL_ACTION_SUCCESS");
        assertEquals("REVERSED", reversed.get("status"));
        assertEquals(receiptBBefore, entitySnapshot("crm_payment_receipts", receiptB));
    }

    @Test
    @DisplayName("BUG-841/IR-09: BRANCH_MANAGER RMA task cannot approve/reject contract; CFO contract task cannot approve/reject RMA")
    void crossRoleWorkflowTaskSubstitutionIsRejected() {
        bootstrapWorkflow();
        updateSettings(map("credit_override_enabled", false, "preorder_backorder_enabled", false));
        UUID cfo = addRoleHolder(CrmRolePermissionMatrix.CFO, "CFO823X", "CFO Cross Role");
        UUID branchManager = addRoleHolder(CrmRolePermissionMatrix.BRANCH_MANAGER, "BM823X",
            "Branch Manager Cross Role");
        String accountId = createAccount("Công ty Cross Role", map("credit_limit", 5000000));

        // Contract pending approval -> task assigned CFO.
        String contractId = createContract(accountId, "Hợp đồng cross role");
        submitContract(contractId);
        String contractInstance = openWorkflowInstance("CONTRACT", UUID.fromString(contractId));
        String contractTask = pendingTaskId(contractInstance);
        assertTaskAssignedTo(contractTask, cfo);

        // RMA pending approval -> task assigned BRANCH_MANAGER.
        StockFixture stock = seedStock("BIND-X-RMA", "PCS", "10");
        String rmaAccount = createAccount("Công ty RMA Cross Role", map("credit_limit", 5000000));
        String orderId = createDeliveredOrder(rmaAccount, stock, 5, "DN-BIND-X-RMA");
        String rmaId = createRma(orderId, orderLineId(orderId));
        submitRma(rmaId);
        String rmaInstance = openWorkflowInstance("RMA", UUID.fromString(rmaId));
        String rmaTask = pendingTaskId(rmaInstance);
        assertTaskAssignedTo(rmaTask, branchManager);

        Map<String, String> contractTaskBefore = taskSnapshot(contractTask);
        Map<String, String> rmaTaskBefore = taskSnapshot(rmaTask);
        Map<String, String> contractInstanceBefore = instanceSnapshot(contractInstance);
        Map<String, String> rmaInstanceBefore = instanceSnapshot(rmaInstance);
        Map<String, String> contractBefore = entitySnapshot("crm_contracts", contractId);
        Map<String, String> rmaBefore = entitySnapshot("crm_sales_returns", rmaId);
        Map<String, Long> contractAuditBefore = entityAuditSnapshot("CONTRACT", contractId);
        Map<String, Long> rmaAuditBefore = entityAuditSnapshot("RMA", rmaId);
        Map<String, Long> tenantAuditBefore = tenantAuditSnapshot();

        // BRANCH_MANAGER (has crm:contract:approve + crm:rma:approve) uses their
        // own open RMA task to approve/reject the CFO-assigned contract.
        assertInvalidTaskBinding(asRole(branchManager, CrmRolePermissionMatrix.BRANCH_MANAGER,
            branchId)
            .body(map("task_id", rmaTask, "action", "APPROVE",
                "comment", "dùng task RMA duyệt hợp đồng"))
            .post("/api/v1/crm/contracts/" + contractId + "/approval-action"));
        assertInvalidTaskBinding(asRole(branchManager, CrmRolePermissionMatrix.BRANCH_MANAGER,
            branchId)
            .body(map("task_id", rmaTask, "action", "REJECT",
                "comment", "dùng task RMA từ chối hợp đồng"))
            .post("/api/v1/crm/contracts/" + contractId + "/approval-action"));

        // CFO (has crm:rma:approve + crm:contract:approve) uses their own open
        // contract task to approve/reject the BRANCH_MANAGER-assigned RMA.
        assertInvalidTaskBinding(asRole(cfo, CrmRolePermissionMatrix.CFO)
            .body(map("task_id", contractTask, "action", "APPROVE",
                "comment", "dùng task hợp đồng duyệt RMA"))
            .post("/api/v1/crm/sales-returns/" + rmaId + "/approval-action"));
        assertInvalidTaskBinding(asRole(cfo, CrmRolePermissionMatrix.CFO)
            .body(map("task_id", contractTask, "action", "REJECT",
                "comment", "dùng task hợp đồng từ chối RMA"))
            .post("/api/v1/crm/sales-returns/" + rmaId + "/approval-action"));

        assertUnchanged(contractTask, contractTaskBefore, rmaTask, rmaTaskBefore);
        assertEquals(contractInstanceBefore, instanceSnapshot(contractInstance));
        assertEquals(rmaInstanceBefore, instanceSnapshot(rmaInstance));
        assertEquals(contractBefore, entitySnapshot("crm_contracts", contractId));
        assertEquals(rmaBefore, entitySnapshot("crm_sales_returns", rmaId));
        assertEquals(contractAuditBefore, entityAuditSnapshot("CONTRACT", contractId));
        assertEquals(rmaAuditBefore, entityAuditSnapshot("RMA", rmaId));
        assertEquals(tenantAuditBefore, tenantAuditSnapshot());
    }

    @Test
    @DisplayName("BUG-841: missing task_id keeps VALIDATION_REQUIRED; non-open task of same link is rejected")
    void missingTaskIdAndClosedTaskKeepExistingValidation() {
        bootstrapWorkflow();
        UUID cfo = addRoleHolder(CrmRolePermissionMatrix.CFO, "CFO823Z", "CFO Validation Binding");
        String accountId = createAccount("Công ty Binding Validation", map("credit_limit", 5000000));
        String contractId = createContract(accountId, "Hợp đồng binding validation");
        submitContract(contractId);
        String instance = openWorkflowInstance("CONTRACT", UUID.fromString(contractId));
        String task = pendingTaskId(instance);
        assertTaskAssignedTo(task, cfo);

        // Missing task_id keeps the existing 400 VALIDATION_REQUIRED on task_id.
        Response missing = asRole(cfo, CrmRolePermissionMatrix.CFO)
            .body(map("action", "APPROVE", "comment", "thiếu task"))
            .post("/api/v1/crm/contracts/" + contractId + "/approval-action");
        assertError(missing, 400, "CRM_VALIDATION_FAILED");
        assertEquals("task_id", missing.jsonPath().getString("errors[0].field"));
        assertEquals("VALIDATION_REQUIRED", missing.jsonPath().getString("errors[0].code"));

        // Happy path approves the task; replaying the same (now COMPLETED) task
        // on a second pending contract must be rejected by the binding check.
        String contractB = createContract(accountId, "Hợp đồng binding validation B");
        submitContract(contractB);
        String instanceB = openWorkflowInstance("CONTRACT", UUID.fromString(contractB));
        String taskB = pendingTaskId(instanceB);

        assertSingle(asRole(cfo, CrmRolePermissionMatrix.CFO)
            .body(map("task_id", task, "action", "APPROVE", "comment", "Đồng ý"))
            .post("/api/v1/crm/contracts/" + contractId + "/approval-action"),
            "CRM_CONTRACT_APPROVAL_ACTION_SUCCESS");
        assertEquals("COMPLETED", taskSnapshot(task).get("status"));

        Map<String, String> taskBBefore = taskSnapshot(taskB);
        Map<String, String> instanceBBefore = instanceSnapshot(instanceB);
        Map<String, String> contractBBefore = entitySnapshot("crm_contracts", contractB);
        Map<String, Long> auditBBefore = entityAuditSnapshot("CONTRACT", contractB);
        Map<String, Long> tenantAuditBefore = tenantAuditSnapshot();
        assertInvalidTaskBinding(asRole(cfo, CrmRolePermissionMatrix.CFO)
            .body(map("task_id", task, "action", "APPROVE",
                "comment", "dùng lại task đã đóng"))
            .post("/api/v1/crm/contracts/" + contractB + "/approval-action"));
        assertEquals(taskBBefore, taskSnapshot(taskB));
        assertEquals(instanceBBefore, instanceSnapshot(instanceB));
        assertEquals(contractBBefore, entitySnapshot("crm_contracts", contractB));
        assertEquals(auditBBefore, entityAuditSnapshot("CONTRACT", contractB));
        assertEquals(tenantAuditBefore, tenantAuditSnapshot());
    }

    @Test
    @DisplayName("BUG-841: entity without an open workflow link fails closed with 409 CRM_WORKFLOW_LINK_NOT_FOUND")
    void missingOpenLinkFailsClosedWithWorkflowLinkNotFound() {
        bootstrapWorkflow();
        UUID cfo = addRoleHolder(CrmRolePermissionMatrix.CFO, "CFO823E", "CFO Missing Link");
        String accountId = createAccount("Công ty Binding Missing Link",
            map("credit_limit", 5000000));
        String contractId = createContract(accountId, "Hợp đồng binding missing link");
        submitContract(contractId);
        String instance = openWorkflowInstance("CONTRACT", UUID.fromString(contractId));
        String task = pendingTaskId(instance);
        assertTaskAssignedTo(task, cfo);

        // Simulate a stale PENDING_APPROVAL entity without any OPEN workflow link.
        CrmTestDb.executeInTenant(tenantId,
            "UPDATE crm_workflow_links SET status = 'CANCELLED' WHERE tenant_id = ? "
                + "AND entity_type = 'CONTRACT' AND entity_id = ? AND status = 'OPEN'",
            tenantId, UUID.fromString(contractId));

        Map<String, String> taskBefore = taskSnapshot(task);
        Map<String, String> contractBefore = entitySnapshot("crm_contracts", contractId);
        Map<String, Long> auditBefore = entityAuditSnapshot("CONTRACT", contractId);
        Map<String, Long> tenantAuditBefore = tenantAuditSnapshot();

        Response missingLink = asRole(cfo, CrmRolePermissionMatrix.CFO)
            .body(map("task_id", task, "action", "APPROVE", "comment", "không có link mở"))
            .post("/api/v1/crm/contracts/" + contractId + "/approval-action");
        assertError(missingLink, 409, "CRM_WORKFLOW_LINK_NOT_FOUND");
        assertEquals(contractId, missingLink.jsonPath().getString("params.contract_id"));

        assertEquals(taskBefore, taskSnapshot(task));
        assertEquals(contractBefore, entitySnapshot("crm_contracts", contractId));
        assertEquals(auditBefore, entityAuditSnapshot("CONTRACT", contractId));
        assertEquals(tenantAuditBefore, tenantAuditSnapshot());
    }

    // ------------------------------------------------------------------
    // Fixtures
    // ------------------------------------------------------------------

    private UUID addRoleHolder(String roleCode, String employeeCode, String fullName) {
        UUID userId = UUID.randomUUID();
        CrmTestDirectoryStub.addRoleUser(roleCode, userId);
        CrmTestDirectoryStub.addEmployee(UUID.randomUUID(), userId, employeeCode, fullName,
            "ACTIVE", null, branchId, departmentId, null);
        return userId;
    }

    private String createContract(String accountId, String title) {
        Map<String, Object> contract = assertSingle(allPerms().body(map(
            "account_id", accountId, "title", title,
            "start_date", "2026-01-01", "end_date", "2027-12-31",
            "contract_value", 10000000, "currency_code", "VND"))
            .post("/api/v1/crm/contracts"), "CRM_CONTRACT_CREATED");
        return String.valueOf(contract.get("id"));
    }

    private void submitContract(String contractId) {
        assertSingle(allPerms().body(map("note", "trình duyệt hợp đồng binding"))
            .post("/api/v1/crm/contracts/" + contractId + "/submit"),
            "CRM_CONTRACT_SUBMITTED");
    }

    private void submitQuotation(String quotationId) {
        assertSingle(allPerms().body(map("note", "trình duyệt báo giá binding"))
            .post("/api/v1/crm/quotations/" + quotationId + "/submit"),
            "CRM_QUOTATION_SUBMITTED");
    }

    private String createDeliveredOrder(String accountId, StockFixture stock, int qty,
                                        String voucherNo) {
        Map<String, Object> order = createOrder(accountId,
            List.of(line(stock.skuId(), qty, 100000, 0, 0)), null);
        String orderId = String.valueOf(order.get("id"));
        assertSingle(confirmOrder(orderId, "bind-confirm-" + UUID.randomUUID()),
            "CRM_SALES_ORDER_CONFIRMED");
        UUID voucherId = UUID.randomUUID();
        inventoryHandler.handle(domainEvent(UUID.randomUUID(), tenantId,
            "inventory.voucher.posted", "inventory", "voucher", voucherId.toString(),
            deliveryPostedPayload(UUID.fromString(orderId), String.valueOf(order.get("order_no")),
                voucherId, voucherNo, List.of(deliveryLine(stock.skuId(), String.valueOf(qty))))));
        return orderId;
    }

    private String orderLineId(String orderId) {
        Map<String, Object> detail = assertSingle(allPerms().get("/api/v1/crm/sales-orders/"
            + orderId), "CRM_SALES_ORDER_GET_SUCCESS");
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> lines = (List<Map<String, Object>>) detail.get("lines");
        return String.valueOf(lines.get(0).get("id"));
    }

    private String createRma(String orderId, String lineId) {
        Map<String, Object> rma = assertSingle(allPerms().body(map(
            "order_id", orderId, "method", "CREDIT_NOTE", "reason_code", "DEFECT",
            "reason_note", "Lỗi sản phẩm binding",
            "lines", List.of(map("order_line_id", lineId, "qty", 1))))
            .post("/api/v1/crm/sales-returns"), "CRM_RMA_CREATED");
        return String.valueOf(rma.get("id"));
    }

    private void submitRma(String rmaId) {
        assertSingle(allPerms().body(map("note", "trình duyệt RMA binding"))
            .post("/api/v1/crm/sales-returns/" + rmaId + "/submit"),
            "CRM_RMA_SUBMITTED");
    }

    private String createReceipt(String accountId, int amount) {
        Map<String, Object> receipt = assertSingle(allPerms().body(map(
            "account_id", accountId, "receipt_date", LocalDate.now().toString(),
            "amount", amount, "payment_method", "CASH"))
            .post("/api/v1/crm/payment-receipts"), "CRM_PAYMENT_RECEIPT_CREATED");
        return String.valueOf(receipt.get("id"));
    }

    private void requestReversal(String receiptId) {
        assertSingle(allPerms(tenantId, otherActorId).body(map(
            "reason", "Nhập nhầm phiếu binding",
            "idempotency_key", "bind-rev-" + UUID.randomUUID()))
            .post("/api/v1/crm/payment-receipts/" + receiptId + "/reverse"),
            "CRM_PAYMENT_RECEIPT_REVERSAL_REQUESTED");
    }

    // ------------------------------------------------------------------
    // Snapshots & assertions
    // ------------------------------------------------------------------

    private static void assertInvalidTaskBinding(Response response) {
        assertError(response, 400, "CRM_VALIDATION_FAILED");
        assertEquals("task_id", response.jsonPath().getString("errors[0].field"),
            response.asString());
        assertEquals("VALIDATION_INVALID", response.jsonPath().getString("errors[0].code"),
            response.asString());
    }

    private void assertTaskAssignedTo(String taskId, UUID userId) {
        String assignees = CrmTestDb.queryString(
            "SELECT assignees::text FROM plg_workflow_tasks WHERE tenant_id = ? AND id = ?",
            tenantId, UUID.fromString(taskId));
        assertNotNull(assignees, "assignees must be present for task " + taskId);
        assertTrue(assignees.contains(userId.toString()),
            "task " + taskId + " must be assigned to " + userId + ": " + assignees);
    }

    private void assertUnchanged(String taskA, Map<String, String> taskABefore,
                                 String taskB, Map<String, String> taskBBefore) {
        assertEquals(taskABefore, taskSnapshot(taskA), "task A must be unchanged");
        assertEquals(taskBBefore, taskSnapshot(taskB), "task B must be unchanged");
    }

    private Map<String, String> taskSnapshot(String taskId) {
        Map<String, String> snapshot = new LinkedHashMap<>();
        for (String column : List.of("status", "assignees::text", "candidates::text",
                "action_votes::text", "claimed_by::text", "completed_at::text")) {
            snapshot.put(column, CrmTestDb.queryString(
                "SELECT " + column + " FROM plg_workflow_tasks "
                    + "WHERE tenant_id = ? AND id = ?",
                tenantId, UUID.fromString(taskId)));
        }
        return snapshot;
    }

    private Map<String, String> instanceSnapshot(String instanceId) {
        Map<String, String> snapshot = new LinkedHashMap<>();
        for (String column : List.of("status", "outcome", "completed_at::text")) {
            snapshot.put(column, CrmTestDb.queryString(
                "SELECT " + column + " FROM plg_workflow_instances "
                    + "WHERE tenant_id = ? AND id = ?",
                tenantId, UUID.fromString(instanceId)));
        }
        snapshot.put("workflow_events", String.valueOf(CrmTestDb.queryLong(
            "SELECT count(*) FROM plg_workflow_events WHERE tenant_id = ? AND instance_id = ?",
            tenantId, UUID.fromString(instanceId))));
        snapshot.put("link_status", CrmTestDb.queryString(
            "SELECT status FROM crm_workflow_links "
                + "WHERE tenant_id = ? AND workflow_instance_id = ?",
            tenantId, UUID.fromString(instanceId)));
        snapshot.put("link_completed_at", CrmTestDb.queryString(
            "SELECT completed_at::text FROM crm_workflow_links "
                + "WHERE tenant_id = ? AND workflow_instance_id = ?",
            tenantId, UUID.fromString(instanceId)));
        return snapshot;
    }

    private Map<String, String> entitySnapshot(String table, String entityId) {
        Map<String, String> snapshot = new LinkedHashMap<>();
        snapshot.put("status", CrmTestDb.queryString(
            "SELECT status FROM " + table + " WHERE tenant_id = ? AND id = ?",
            tenantId, UUID.fromString(entityId)));
        snapshot.put("updated_at", CrmTestDb.queryString(
            "SELECT updated_at::text FROM " + table + " WHERE tenant_id = ? AND id = ?",
            tenantId, UUID.fromString(entityId)));
        return snapshot;
    }

    private Map<String, Long> entityAuditSnapshot(String entityType, String entityId) {
        Map<String, Long> snapshot = new LinkedHashMap<>();
        snapshot.put("approval_history", CrmTestDb.queryLong(
            "SELECT count(*) FROM crm_approval_history "
                + "WHERE tenant_id = ? AND entity_type = ? AND entity_id = ?",
            tenantId, entityType, UUID.fromString(entityId)));
        snapshot.put("field_diffs", CrmTestDb.queryLong(
            "SELECT count(*) FROM crm_field_diffs "
                + "WHERE tenant_id = ? AND entity_type = ? AND entity_id = ?",
            tenantId, entityType, UUID.fromString(entityId)));
        return snapshot;
    }

    private Map<String, Long> tenantAuditSnapshot() {
        Map<String, Long> snapshot = new LinkedHashMap<>();
        snapshot.put("approval_history", CrmTestDb.queryLong(
            "SELECT count(*) FROM crm_approval_history WHERE tenant_id = ?", tenantId));
        snapshot.put("field_diffs", CrmTestDb.queryLong(
            "SELECT count(*) FROM crm_field_diffs WHERE tenant_id = ?", tenantId));
        snapshot.put("processed_events", CrmTestDb.queryLong(
            "SELECT count(*) FROM crm_processed_events WHERE tenant_id = ?", tenantId));
        snapshot.put("module_events", CrmTestModuleEventPublisher.events().stream()
            .filter(event -> tenantId.equals(event.tenantId())).count());
        snapshot.put("outbox_events", CrmTestDb.queryLong(
            "SELECT count(*) FROM module_outbox_events WHERE tenant_id = ?", tenantId));
        return snapshot;
    }
}
