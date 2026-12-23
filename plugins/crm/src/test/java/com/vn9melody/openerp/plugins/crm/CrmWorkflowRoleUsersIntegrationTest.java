package com.vn9melody.openerp.plugins.crm;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vn9melody.openerp.plugin.sdk.port.WorkflowCommandPort;
import com.vn9melody.openerp.plugins.crm.service.CrmContextSupport;
import com.vn9melody.openerp.plugins.crm.service.CrmInventoryEventHandler;
import com.vn9melody.openerp.plugins.crm.service.CrmTx;
import com.vn9melody.openerp.plugins.crm.service.CrmWorkflowEventHandler;
import com.vn9melody.openerp.plugins.crm.service.CrmWorkflowSupport;
import com.vn9melody.openerp.plugins.crm.support.CrmTestDb;
import com.vn9melody.openerp.plugins.crm.support.CrmTestDirectoryStub;
import com.vn9melody.openerp.plugins.crm.support.CrmTestEnv;
import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.junit.QuarkusTest;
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
 * BUG-827 / IR-02 — CRM workflow role assignment resolves users actually
 * holding the business role (SALES_MANAGER, CFO, BRANCH_MANAGER, CRM_ADMIN,
 * AR_ACCOUNTANT), merges the record owner's direct manager for manager roles,
 * and only falls back to TENANT_ADMIN/TENANT_OWNER when no role holder exists.
 * Real PostgreSQL 16 + Redis; the IAM directory is the in-process test stub
 * exposing {@code listUsersByRole} (same port contract as Core).
 */
@QuarkusTest
@QuarkusTestResource(value = CrmTestEnv.class, restrictToAnnotatedClass = true)
class CrmWorkflowRoleUsersIntegrationTest extends CrmFlowTestBase {

    @Inject CrmContextSupport ctx;
    @Inject CrmTx tx;
    @Inject CrmWorkflowSupport workflows;
    @Inject WorkflowCommandPort workflowPort;
    @Inject CrmWorkflowEventHandler workflowHandler;
    @Inject CrmInventoryEventHandler inventoryHandler;

    @Test
    @DisplayName("BUG-827: role holders receive and approve all CRM approval workflows (owner without manager)")
    @SuppressWarnings("unchecked")
    void roleHoldersReceiveAndApproveAllCrmWorkflows() {
        bootstrapWorkflow();
        updateSettings(map("discount_approval_threshold_pct", 10,
            "credit_override_enabled", true, "preorder_backorder_enabled", false));
        UUID salesManager = UUID.randomUUID();
        UUID cfo = UUID.randomUUID();
        UUID branchManager = UUID.randomUUID();
        UUID crmAdmin = UUID.randomUUID();
        UUID arAccountant = UUID.randomUUID();
        CrmTestDirectoryStub.addRoleUser("SALES_MANAGER", salesManager);
        CrmTestDirectoryStub.addRoleUser("CFO", cfo);
        CrmTestDirectoryStub.addRoleUser("BRANCH_MANAGER", branchManager);
        CrmTestDirectoryStub.addRoleUser("CRM_ADMIN", crmAdmin);
        CrmTestDirectoryStub.addRoleUser("AR_ACCOUNTANT", arAccountant);
        // Role holders are active employees in the same branch/team so scoped
        // approval endpoints (e.g. TEAM quotation approval) can resolve them.
        CrmTestDirectoryStub.addEmployee(UUID.randomUUID(), salesManager, "SM901",
            "Sales Manager", "ACTIVE", null, branchId, departmentId, null);
        CrmTestDirectoryStub.addEmployee(UUID.randomUUID(), cfo, "CFO901", "CFO", "ACTIVE",
            null, branchId, departmentId, null);
        CrmTestDirectoryStub.addEmployee(UUID.randomUUID(), branchManager, "BM901",
            "Branch Manager", "ACTIVE", null, branchId, departmentId, null);
        CrmTestDirectoryStub.addEmployee(UUID.randomUUID(), crmAdmin, "ADM901",
            "CRM Admin", "ACTIVE", null, branchId, departmentId, null);
        CrmTestDirectoryStub.addEmployee(UUID.randomUUID(), arAccountant, "AR901",
            "AR Accountant", "ACTIVE", null, branchId, departmentId, null);

        // AR_ACCOUNTANT resolution (no workflow definition maps to it yet).
        List<String> arUsers = ctx.roleUsers("AR_ACCOUNTANT", actorId);
        assertTrue(arUsers.contains(arAccountant.toString()), arUsers.toString());
        assertTrue(!arUsers.contains(adminUserId.toString()), arUsers.toString());

        // --- 1. DISCOUNT_APPROVAL -> SALES_MANAGER
        String accountId = createAccount("Công ty Workflow", map("credit_limit", 5000000));
        UUID sku = UUID.randomUUID();
        Map<String, Object> quote = assertSingle(allPerms().body(map("account_id", accountId,
            "lines", List.of(line(sku, 1, 100000, 20, 0))))
            .post("/api/v1/crm/quotations"), "CRM_QUOTATION_CREATED");
        String quoteId = String.valueOf(quote.get("id"));
        assertStatus(allPerms().body(map("note", "duyệt chiết khấu")).post(
            "/api/v1/crm/quotations/" + quoteId + "/submit"), 200);
        String quoteInstance = openWorkflowInstance("QUOTATION", UUID.fromString(quoteId));
        assertAssignedTo(quoteInstance, salesManager);
        Map<String, Object> approvedQuote = assertSingle(asRole(salesManager, "SALES_MANAGER",
            branchId).body(map("task_id", pendingTaskId(quoteInstance), "action", "APPROVE",
                "comment", "Đồng ý chiết khấu"))
            .post("/api/v1/crm/quotations/" + quoteId + "/approval-action"),
            "CRM_QUOTATION_APPROVAL_ACTION_SUCCESS");
        assertEquals("APPROVED", approvedQuote.get("status"));

        // --- 2. CONTRACT_APPROVAL -> CFO
        Map<String, Object> contract = assertSingle(allPerms().body(map(
            "account_id", accountId, "title", "Hợp đồng duyệt CFO",
            "start_date", "2026-01-01", "end_date", "2027-12-31",
            "contract_value", 10000000, "currency_code", "VND"))
            .post("/api/v1/crm/contracts"), "CRM_CONTRACT_CREATED");
        String contractId = String.valueOf(contract.get("id"));
        assertStatus(allPerms().body(map("note", "trình CFO")).post(
            "/api/v1/crm/contracts/" + contractId + "/submit"), 200);
        String contractInstance = openWorkflowInstance("CONTRACT", UUID.fromString(contractId));
        assertAssignedTo(contractInstance, cfo);
        Map<String, Object> approvedContract = assertSingle(asRole(cfo, "CFO").body(map(
            "task_id", pendingTaskId(contractInstance), "action", "APPROVE", "comment", "Đồng ý"))
            .post("/api/v1/crm/contracts/" + contractId + "/approval-action"),
            "CRM_CONTRACT_APPROVAL_ACTION_SUCCESS");
        assertEquals("ACTIVE", approvedContract.get("status"));

        // --- 3. RMA_APPROVAL -> BRANCH_MANAGER
        StockFixture stock = seedStock("WF-RMA-1", "PCS", "10");
        String rmaAccount = createAccount("Công ty RMA Role", map("credit_limit", 5000000));
        Map<String, Object> rmaOrder = createOrder(rmaAccount,
            List.of(line(stock.skuId(), 5, 100000, 0, 0)), null);
        String rmaOrderId = String.valueOf(rmaOrder.get("id"));
        assertSingle(confirmOrder(rmaOrderId, "wf-rma-confirm-" + UUID.randomUUID()),
            "CRM_SALES_ORDER_CONFIRMED");
        UUID rmaVoucher = UUID.randomUUID();
        inventoryHandler.handle(domainEvent(UUID.randomUUID(), tenantId,
            "inventory.voucher.posted", "inventory", "voucher", rmaVoucher.toString(),
            deliveryPostedPayload(UUID.fromString(rmaOrderId),
                String.valueOf(rmaOrder.get("order_no")), rmaVoucher, "DN-WF-RMA-1",
                List.of(deliveryLine(stock.skuId(), "5")))));
        Map<String, Object> rmaOrderDetail = assertSingle(allPerms()
            .get("/api/v1/crm/sales-orders/" + rmaOrderId), "CRM_SALES_ORDER_GET_SUCCESS");
        String rmaLineId = String.valueOf(((List<Map<String, Object>>)
            rmaOrderDetail.get("lines")).get(0).get("id"));
        Map<String, Object> rma = assertSingle(allPerms().body(map(
            "order_id", rmaOrderId, "method", "CREDIT_NOTE", "reason_code", "DEFECT",
            "reason_note", "Lỗi sản phẩm",
            "lines", List.of(map("order_line_id", rmaLineId, "qty", 1))))
            .post("/api/v1/crm/sales-returns"), "CRM_RMA_CREATED");
        String rmaId = String.valueOf(rma.get("id"));
        assertStatus(allPerms().body(map("note", "trình duyệt RMA")).post(
            "/api/v1/crm/sales-returns/" + rmaId + "/submit"), 200);
        String rmaInstance = openWorkflowInstance("RMA", UUID.fromString(rmaId));
        assertAssignedTo(rmaInstance, branchManager);
        Map<String, Object> approvedRma = assertSingle(asRole(branchManager, "BRANCH_MANAGER",
            branchId).body(map("task_id", pendingTaskId(rmaInstance), "action", "APPROVE",
                "comment", "Đồng ý trả hàng"))
            .post("/api/v1/crm/sales-returns/" + rmaId + "/approval-action"),
            "CRM_RMA_APPROVAL_ACTION_SUCCESS");
        assertEquals("APPROVED_WAIT_INVENTORY", approvedRma.get("status"));

        // --- 4. PAYMENT_REVERSAL -> CFO
        Map<String, Object> receipt = assertSingle(allPerms().body(map(
            "account_id", accountId, "receipt_date", LocalDate.now().toString(),
            "amount", 100000, "payment_method", "CASH"))
            .post("/api/v1/crm/payment-receipts"), "CRM_PAYMENT_RECEIPT_CREATED");
        String receiptId = String.valueOf(receipt.get("id"));
        Map<String, Object> requested = assertSingle(allPerms(tenantId, otherActorId).body(map(
            "reason", "Nhập nhầm phiếu", "idempotency_key", "wf-rev-" + UUID.randomUUID()))
            .post("/api/v1/crm/payment-receipts/" + receiptId + "/reverse"),
            "CRM_PAYMENT_RECEIPT_REVERSAL_REQUESTED");
        assertEquals("REVERSAL_PENDING", requested.get("status"));
        String revInstance = openWorkflowInstance("PAYMENT_RECEIPT", UUID.fromString(receiptId));
        assertAssignedTo(revInstance, cfo);
        Map<String, Object> reversed = assertSingle(asRole(cfo, "CFO").body(map(
            "task_id", pendingTaskId(revInstance), "action", "APPROVE",
            "comment", "Đồng ý hoàn phiếu", "idempotency_key", "wf-rev-act-" + UUID.randomUUID()))
            .post("/api/v1/crm/payment-receipts/" + receiptId + "/reversal-action"),
            "CRM_PAYMENT_RECEIPT_REVERSAL_ACTION_SUCCESS");
        assertEquals("REVERSED", reversed.get("status"));

        // --- 5. CREDIT_OVERRIDE -> CFO
        StockFixture soStock = seedStock("WF-SO-1", "PCS", "10");
        String overrideAccount = createAccount("Công ty Vượt Hạn Mức",
            map("credit_limit", 100000));
        Map<String, Object> order = createOrder(overrideAccount,
            List.of(line(soStock.skuId(), 2, 100000, 0, 0)), null);
        String orderId = String.valueOf(order.get("id"));
        Map<String, Object> pendingOrder = assertSingle(confirmOrder(orderId,
            "wf-so-" + UUID.randomUUID()), "CRM_SALES_ORDER_CONFIRMED");
        assertEquals("PENDING_APPROVAL", pendingOrder.get("status"));
        String soInstance = openWorkflowInstance("SALES_ORDER", UUID.fromString(orderId));
        assertAssignedTo(soInstance, cfo);
        approveViaPort(cfo, "CFO", soInstance);
        completeWorkflowEvent(soInstance, CrmWorkflowSupport.CREDIT_OVERRIDE,
            "Đồng ý vượt hạn mức");
        assertEquals("CONFIRMED", assertSingle(allPerms().get("/api/v1/crm/sales-orders/"
            + orderId), "CRM_SALES_ORDER_GET_SUCCESS").get("status"));

        // --- 6. CUSTOMER_MERGE -> CRM_ADMIN
        String mergeTarget = createAccount("Công ty Đích Merge Role", null);
        String mergeSource = createAccount("Công ty Nguồn Merge Role", null);
        CrmTestDb.executeInTenant(tenantId,
            "INSERT INTO crm_receivable_ledger (id, tenant_id, account_id, entry_type, "
                + "entry_date, due_date, debit_amount, credit_amount, currency_code, "
                + "source_type, created_by, created_at) VALUES (?, ?, ?, 'ORDER_DELIVERED', "
                + "CURRENT_DATE, CURRENT_DATE + 5, 300000, 0, 'VND', 'TEST', ?, now())",
            UUID.randomUUID(), tenantId, UUID.fromString(mergeSource), actorId);
        Map<String, Object> pendingMerge = assertSingle(allPerms(tenantId, adminUserId)
            .body(map("source_account_id", mergeSource))
            .post("/api/v1/crm/accounts/" + mergeTarget + "/merge"), "CRM_ACCOUNT_MERGED");
        assertEquals("PENDING_APPROVAL", pendingMerge.get("status"));
        String mergeInstance = String.valueOf(pendingMerge.get("workflow_instance_id"));
        assertAssignedTo(mergeInstance, crmAdmin);
        approveViaPort(crmAdmin, "CRM_ADMIN", mergeInstance);
        completeWorkflowEvent(mergeInstance, CrmWorkflowSupport.CUSTOMER_MERGE, "Đồng ý gộp");
        assertEquals(mergeTarget, assertSingle(allPerms().get("/api/v1/crm/accounts/"
            + mergeSource), "CRM_ACCOUNT_GET_SUCCESS").get("merged_into_account_id"));

        // --- 7. CREDIT_LIMIT_CHANGE -> CFO
        String limitAccount = createAccount("Công ty Tăng Hạn Mức", map("credit_limit", 0));
        Map<String, Object> limitRequest = assertSingle(allPerms().body(map(
            "new_limit", 5000000, "payment_term_code", "NET45", "reason", "tăng hạn mức"))
            .post("/api/v1/crm/accounts/" + limitAccount + "/credit-limit-requests"),
            "CRM_CREDIT_LIMIT_REQUESTED");
        assertEquals("PENDING_APPROVAL", limitRequest.get("status"));
        String limitInstance = String.valueOf(limitRequest.get("workflow_instance_id"));
        assertAssignedTo(limitInstance, cfo);
        approveViaPort(cfo, "CFO", limitInstance);
        completeWorkflowEvent(limitInstance, CrmWorkflowSupport.CREDIT_LIMIT_CHANGE,
            "Đồng ý tăng hạn mức");
        Map<String, Object> updatedAccount = assertSingle(allPerms()
            .get("/api/v1/crm/accounts/" + limitAccount), "CRM_ACCOUNT_GET_SUCCESS");
        assertEquals(0, decimal(updatedAccount.get("credit_limit"))
            .compareTo(new BigDecimal("5000000")));

        // --- 8. OWNER_REASSIGN -> SALES_MANAGER (opened through CrmWorkflowSupport)
        UUID[] reassignInstance = new UUID[1];
        withCaller(actorId, "SALES_MANAGER", () -> tx.run(tenantId, () -> {
            CrmWorkflowSupport.OpenResult opened = workflows.open(tenantId, actorId,
                CrmWorkflowSupport.OWNER_REASSIGN, "OWNER_REASSIGN", "ACCOUNT",
                UUID.fromString(limitAccount), "OWNER-REASSIGN-WF",
                "wf-owner-reassign-" + UUID.randomUUID(), actorId);
            reassignInstance[0] = opened.instanceId();
            return null;
        }));
        String reassignId = reassignInstance[0].toString();
        assertAssignedTo(reassignId, salesManager);
        approveViaPort(salesManager, "SALES_MANAGER", reassignId);
    }

    @Test
    @DisplayName("BUG-827: roleUsers merges role holders with owner manager and falls back to TENANT_ADMIN/TENANT_OWNER")
    void roleUsersMergesRoleHoldersOwnerManagerAndFallback() {
        UUID salesManager = UUID.randomUUID();
        UUID cfo = UUID.randomUUID();
        UUID branchManager = UUID.randomUUID();
        UUID crmAdmin = UUID.randomUUID();
        UUID arAccountant = UUID.randomUUID();
        CrmTestDirectoryStub.addRoleUser("SALES_MANAGER", salesManager);
        CrmTestDirectoryStub.addRoleUser("CFO", cfo);
        CrmTestDirectoryStub.addRoleUser("BRANCH_MANAGER", branchManager);
        CrmTestDirectoryStub.addRoleUser("CRM_ADMIN", crmAdmin);
        CrmTestDirectoryStub.addRoleUser("AR_ACCOUNTANT", arAccountant);

        UUID managerEmp = UUID.randomUUID();
        UUID managerUser = UUID.randomUUID();
        UUID ownerEmp = UUID.randomUUID();
        UUID ownerUser = UUID.randomUUID();
        UUID noManagerEmp = UUID.randomUUID();
        CrmTestDirectoryStub.addEmployee(managerEmp, managerUser, "MGR901", "Manager", "ACTIVE",
            null, branchId, departmentId, null);
        CrmTestDirectoryStub.addEmployee(ownerEmp, ownerUser, "NV901", "Owner With Manager",
            "ACTIVE", null, branchId, departmentId, managerEmp);
        CrmTestDirectoryStub.addEmployee(noManagerEmp, UUID.randomUUID(), "NV902",
            "Owner Without Manager", "ACTIVE", null, branchId, departmentId, null);

        // Role holders resolve directly; tenant-admin fallback is not mixed in.
        List<String> cfoUsers = ctx.roleUsers("CFO", ownerEmp);
        assertTrue(cfoUsers.contains(cfo.toString()), cfoUsers.toString());
        assertTrue(!cfoUsers.contains(adminUserId.toString()), cfoUsers.toString());
        List<String> arUsers = ctx.roleUsers("AR_ACCOUNTANT", ownerEmp);
        assertTrue(arUsers.contains(arAccountant.toString()), arUsers.toString());
        assertTrue(!arUsers.contains(adminUserId.toString()), arUsers.toString());
        List<String> crmAdmins = ctx.roleUsers("CRM_ADMIN", ownerEmp);
        assertTrue(crmAdmins.contains(crmAdmin.toString()), crmAdmins.toString());
        assertTrue(!crmAdmins.contains(adminUserId.toString()), crmAdmins.toString());

        // Manager roles merge role holders with the direct manager of the owner.
        List<String> branchManagers = ctx.roleUsers("BRANCH_MANAGER", ownerEmp);
        assertTrue(branchManagers.contains(branchManager.toString()), branchManagers.toString());
        assertTrue(branchManagers.contains(managerUser.toString()), branchManagers.toString());
        assertTrue(!branchManagers.contains(adminUserId.toString()), branchManagers.toString());
        List<String> salesManagers = ctx.roleUsers("SALES_MANAGER", ownerEmp);
        assertTrue(salesManagers.contains(salesManager.toString()), salesManagers.toString());
        assertTrue(salesManagers.contains(managerUser.toString()), salesManagers.toString());
        assertTrue(!salesManagers.contains(adminUserId.toString()), salesManagers.toString());

        // Owner without a manager still resolves the role holder (no admin fallback).
        List<String> noManagerManagers = ctx.roleUsers("SALES_MANAGER", noManagerEmp);
        assertTrue(noManagerManagers.contains(salesManager.toString()),
            noManagerManagers.toString());
        assertTrue(!noManagerManagers.contains(adminUserId.toString()),
            noManagerManagers.toString());

        // Fallback applies only when no user holds the role.
        CrmTestDirectoryStub.setRoleUsers("CFO", List.of());
        List<String> fallback = ctx.roleUsers("CFO", ownerEmp);
        assertTrue(fallback.contains(adminUserId.toString()), fallback.toString());
        assertTrue(!fallback.contains(cfo.toString()), fallback.toString());

        // TENANT_OWNER is also a fallback when no tenant admin/role holder exists.
        UUID tenantOwner = UUID.randomUUID();
        CrmTestDirectoryStub.setTenantAdmins(List.of());
        CrmTestDirectoryStub.setRoleUsers("TENANT_OWNER", List.of(tenantOwner.toString()));
        List<String> ownerFallback = ctx.roleUsers("CFO", ownerEmp);
        assertEquals(List.of(tenantOwner.toString()), ownerFallback);
    }

    @Test
    @DisplayName("BUG-827: owner without manager falls back to tenant admins only when no role holder exists")
    void fallbackTenantAdminApprovesWhenNoRoleHolder() {
        bootstrapWorkflow();
        String accountId = createAccount("Công ty Fallback", null);
        Map<String, Object> contract = assertSingle(allPerms().body(map(
            "account_id", accountId, "title", "Hợp đồng fallback",
            "start_date", "2026-01-01", "end_date", "2027-12-31",
            "contract_value", 1000000, "currency_code", "VND"))
            .post("/api/v1/crm/contracts"), "CRM_CONTRACT_CREATED");
        String contractId = String.valueOf(contract.get("id"));
        assertStatus(allPerms().body(map("note", "trình duyệt")).post(
            "/api/v1/crm/contracts/" + contractId + "/submit"), 200);
        String instanceId = openWorkflowInstance("CONTRACT", UUID.fromString(contractId));
        String assignees = taskAssignees(instanceId);
        assertNotNull(assignees, "pending task must exist");
        assertTrue(assignees.contains(adminUserId.toString()), assignees);
        Map<String, Object> approved = assertSingle(allPerms(tenantId, adminUserId).body(map(
            "task_id", pendingTaskId(instanceId), "action", "APPROVE", "comment", "Đồng ý"))
            .post("/api/v1/crm/contracts/" + contractId + "/approval-action"),
            "CRM_CONTRACT_APPROVAL_ACTION_SUCCESS");
        assertEquals("ACTIVE", approved.get("status"));
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private String taskAssignees(String instanceId) {
        return CrmTestDb.queryString(
            "SELECT assignees::text FROM plg_workflow_tasks WHERE tenant_id = ? "
                + "AND instance_id = ? AND status = 'PENDING' ORDER BY created_at LIMIT 1",
            tenantId, UUID.fromString(instanceId));
    }

    private void assertAssignedTo(String instanceId, UUID roleHolder) {
        String assignees = taskAssignees(instanceId);
        assertNotNull(assignees, "pending workflow task must exist for " + instanceId);
        assertTrue(assignees.contains(roleHolder.toString()),
            "role holder must be an assignee; assignees=" + assignees);
        assertTrue(!assignees.contains(adminUserId.toString()),
            "tenant-admin fallback must not replace an existing role holder; assignees="
                + assignees);
    }

    private String instanceColumn(String instanceId, String column) {
        return CrmTestDb.queryString(
            "SELECT " + column + " FROM plg_workflow_instances WHERE tenant_id = ? AND id = ?",
            tenantId, UUID.fromString(instanceId));
    }

    private void approveViaPort(UUID actor, String role, String instanceId) {
        String taskId = pendingTaskId(instanceId);
        withCaller(actor, role, () -> workflowPort.act(UUID.fromString(taskId), actor,
            "APPROVE", "Đồng ý", null, null));
        assertEquals("COMPLETED", instanceColumn(instanceId, "status"));
        assertEquals("APPROVED", instanceColumn(instanceId, "outcome"));
    }

    private void completeWorkflowEvent(String instanceId, String definitionKey, String comment) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("instance_id", instanceId);
        payload.put("outcome", "APPROVED");
        payload.put("status", "COMPLETED");
        payload.put("definition_key", definitionKey);
        payload.put("comment", comment);
        workflowHandler.handle(domainEvent(UUID.randomUUID(), tenantId,
            "workflow.instance.completed", "workflow", "WorkflowInstance", instanceId, payload));
    }
}
