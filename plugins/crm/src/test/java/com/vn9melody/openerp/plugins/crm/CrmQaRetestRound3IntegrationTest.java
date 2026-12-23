package com.vn9melody.openerp.plugins.crm;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vn9melody.openerp.plugin.sdk.event.ModuleDomainEvent;
import com.vn9melody.openerp.plugins.crm.bootstrap.CrmRolePermissionMatrix;
import com.vn9melody.openerp.plugins.crm.bootstrap.CrmRolePermissionSeeder;
import com.vn9melody.openerp.plugins.crm.service.CrmInventoryEventHandler;
import com.vn9melody.openerp.plugins.crm.service.CrmWorkflowEventHandler;
import com.vn9melody.openerp.plugins.crm.service.CrmWorkflowSupport;
import com.vn9melody.openerp.plugins.crm.support.CrmTestDb;
import com.vn9melody.openerp.plugins.crm.support.CrmTestDirectoryStub;
import com.vn9melody.openerp.plugins.crm.support.CrmTestEnv;
import com.vn9melody.openerp.plugins.crm.support.CrmTestEnv818;
import com.vn9melody.openerp.plugins.crm.support.CrmTestModuleEventPublisher;
import io.quarkus.redis.datasource.RedisDataSource;
import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.response.Response;
import jakarta.inject.Inject;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * TASK-818 — QA retest round 3 fixes on real PostgreSQL 16 + Redis:
 * BUG-828 / Finding A (workflow:task:action granted to CRM approver roles,
 * role holders approve CREDIT_OVERRIDE / CREDIT_LIMIT_CHANGE / CUSTOMER_MERGE
 * via {@code POST /api/v1/workflow/tasks/{id}/actions}, callback applies the
 * final state) and BUG-829 / Finding B (Contract/RMA/SalesOrder detail exposes
 * {@code approval_task_id} and CRM approval-action succeeds).
 */
@QuarkusTest
@QuarkusTestResource(value = CrmTestEnv818.class, restrictToAnnotatedClass = true)
class CrmQaRetestRound3IntegrationTest extends CrmFlowTestBase {

    private static final String WORKFLOW_COMPLETED = "workflow.instance.completed";

    @Inject CrmRolePermissionSeeder roleSeeder;
    @Inject RedisDataSource redis;
    @Inject CrmWorkflowEventHandler workflowHandler;
    @Inject CrmInventoryEventHandler inventoryHandler;

    @Test
    @DisplayName("BUG-828: workflow:task:action granted to CRM approver roles + existing tenant users, idempotent, stale cache cleared")
    void workflowTaskActionGrantedToApproverRolesOnRealPostgres() throws SQLException {
        try (Connection connection = CrmTestDb.connection()) {
            assertEquals(CrmTestEnv.dbName(),
                stringValue(connection, "SELECT current_database()"),
                "BUG-818 test must run on its dedicated database");

            // Seeded approver roles + tenant fallback roles hold workflow:task:action.
            List<String> grantedRoles = new java.util.ArrayList<>(
                CrmRolePermissionMatrix.WORKFLOW_TASK_ACTION_ROLES);
            grantedRoles.add(CrmRolePermissionMatrix.TENANT_OWNER);
            grantedRoles.add(CrmRolePermissionMatrix.TENANT_ADMIN);
            for (String roleCode : grantedRoles) {
                assertEquals(1L, workflowActionGrants(connection, roleCode),
                    roleCode + " must hold workflow:task:action");
            }
            // Non-approver roles must not be widened.
            for (String roleCode : List.of(CrmRolePermissionMatrix.TELESALES,
                    CrmRolePermissionMatrix.SALES_REP, CrmRolePermissionMatrix.CS_STAFF,
                    CrmRolePermissionMatrix.AUDITOR)) {
                assertEquals(0L, workflowActionGrants(connection, roleCode),
                    roleCode + " must not receive workflow:task:action");
            }

            // Existing tenant user holding CFO role resolves the permission via
            // the same user_roles -> role_permissions -> permissions path Core
            // uses for the security context (no per-tenant role copy needed).
            UUID existingUser = UUID.randomUUID();
            CrmTestDb.execute("INSERT INTO users (id, email, status) VALUES (?, ?, 'ACTIVE')",
                existingUser, "qa818-" + existingUser + "@example.com");
            CrmTestDb.execute("INSERT INTO user_roles (user_id, tenant_id, role_id) "
                + "SELECT ?, ?, id FROM roles WHERE tenant_id IS NULL AND code = 'CFO'",
                existingUser, tenantId);
            List<String> effective = CrmTestDb.queryStrings("""
                    SELECT DISTINCT p.code FROM permissions p
                    JOIN role_permissions rp ON rp.permission_id = p.id
                    JOIN user_roles ur ON ur.role_id = rp.role_id
                    WHERE ur.user_id = ? AND ur.tenant_id = ?
                    """, existingUser, tenantId);
            assertTrue(effective.contains(CrmRolePermissionMatrix.WORKFLOW_TASK_ACTION),
                "existing tenant CFO user must resolve workflow:task:action: " + effective);

            // Re-running the idempotent seed inserts nothing.
            assertEquals(0, roleSeeder.seed(), "idempotent CRM seed must be a no-op");
        }

        // Startup-order independence: simulate workflow:task:action missing when
        // CrmRolePermissionSeeder runs (before ModulePermissionSeeder), and a
        // stale cached security context in Redis.
        String staleKey = "sec:ctx:" + tenantId + ":" + UUID.randomUUID();
        redis.value(String.class).set(staleKey, "{\"stale\":true}");
        try {
            CrmTestDb.execute("DELETE FROM permissions WHERE code = ?",
                CrmRolePermissionMatrix.WORKFLOW_TASK_ACTION);
            int changed = roleSeeder.seed();
            assertTrue(changed > 0, "seed must recreate the workflow permission and grants");
            try (Connection connection = CrmTestDb.connection()) {
                assertEquals(1L, count(connection,
                        "SELECT count(*) FROM permissions WHERE code = ?",
                        CrmRolePermissionMatrix.WORKFLOW_TASK_ACTION),
                    "seed must ensure the workflow:task:action permission row exists");
                for (String roleCode : CrmRolePermissionMatrix.WORKFLOW_TASK_ACTION_ROLES) {
                    assertEquals(1L, workflowActionGrants(connection, roleCode),
                        roleCode + " must be re-granted after seed");
                }
                assertEquals(1L, workflowActionGrants(connection,
                    CrmRolePermissionMatrix.TENANT_ADMIN));
            }
            assertNull(redis.value(String.class).get(staleKey),
                "seed must invalidate stale cached security contexts when grants change");
            assertEquals(0, roleSeeder.seed(), "second seed run must be a no-op");
        } finally {
            redis.key(String.class).del(staleKey);
        }
    }

    @Test
    @DisplayName("BUG-828: CFO approves CREDIT_OVERRIDE via workflow API; order CONFIRMED on callback, reject returns DRAFT")
    void cfoApprovesCreditOverrideViaWorkflowApiAndCallbackConfirmsOrder() {
        bootstrapWorkflow();
        updateSettings(map("credit_override_enabled", true, "preorder_backorder_enabled", false));
        UUID cfo = addRoleHolder(CrmRolePermissionMatrix.CFO, "CFO818", "CFO QA");
        UUID admin2 = UUID.randomUUID();

        StockFixture stock = seedStock("QA818-SO", "PCS", "10");
        String accountId = createAccount("Công ty Vượt Hạn Mức QA818",
            map("credit_limit", 100000));
        Map<String, Object> order = createOrder(accountId,
            List.of(line(stock.skuId(), 2, 100000, 0, 0)), null);
        String orderId = String.valueOf(order.get("id"));
        Map<String, Object> pending = assertSingle(confirmOrder(orderId,
            "qa818-ov-" + UUID.randomUUID()), "CRM_SALES_ORDER_CONFIRMED");
        assertEquals("PENDING_APPROVAL", pending.get("status"));
        String instanceId = openWorkflowInstance("SALES_ORDER", UUID.fromString(orderId));
        String taskId = pendingTaskId(instanceId);
        assertAssignedTo(instanceId, cfo);
        Map<String, Object> detailBefore = assertSingle(allPerms().get(
            "/api/v1/crm/sales-orders/" + orderId), "CRM_SALES_ORDER_GET_SUCCESS");
        assertEquals(taskId, detailBefore.get("approval_task_id"),
            "SalesOrderDetailDto must expose approval_task_id while pending");

        // Non-approver role lacking workflow:task:action is denied by permission.
        Response noPermission = asRole(otherActorId, CrmRolePermissionMatrix.SALES_REP)
            .body(map("actor_user_id", otherActorId.toString(), "action", "APPROVE",
                "comment", "thử"))
            .post("/api/v1/workflow/tasks/" + taskId + "/actions");
        assertError(noPermission, 403, "IAM_PERMISSION_DENIED_FUNCTIONAL");
        // admin2 / maker admin are not assignees when a role holder exists.
        assertError(allPermsWithWorkflow(tenantId, admin2)
            .body(map("actor_user_id", admin2.toString(), "action", "APPROVE",
                "comment", "admin2 thử duyệt"))
            .post("/api/v1/workflow/tasks/" + taskId + "/actions"),
            403, "WORKFLOW_TASK_NOT_ASSIGNEE");
        assertError(allPermsWithWorkflow()
            .body(map("actor_user_id", actorId.toString(), "action", "APPROVE",
                "comment", "maker thử duyệt"))
            .post("/api/v1/workflow/tasks/" + taskId + "/actions"),
            403, "WORKFLOW_TASK_NOT_ASSIGNEE");

        // Role holder CFO approves through the workflow HTTP API.
        Map<String, Object> acted = assertSingle(asRole(cfo, CrmRolePermissionMatrix.CFO)
            .body(map("actor_user_id", cfo.toString(), "action", "APPROVE",
                "comment", "CFO duyệt vượt hạn mức"))
            .post("/api/v1/workflow/tasks/" + taskId + "/actions"),
            "WORKFLOW_TASK_ACTION_SUCCESS");
        assertEquals("COMPLETED", String.valueOf(acted.get("status")).toUpperCase());
        assertEquals("APPROVED", CrmTestDb.queryString(
            "SELECT outcome FROM plg_workflow_instances WHERE tenant_id = ? AND id = ?",
            tenantId, UUID.fromString(instanceId)));
        deliverCapturedCompletedEvent(instanceId);
        Map<String, Object> orderAfter = assertSingle(allPerms().get(
            "/api/v1/crm/sales-orders/" + orderId), "CRM_SALES_ORDER_GET_SUCCESS");
        assertEquals("CONFIRMED", orderAfter.get("status"));
        assertNull(orderAfter.get("approval_task_id"));
        assertEquals("APPROVED", CrmTestDb.queryString(
            "SELECT status FROM crm_workflow_links WHERE tenant_id = ? AND workflow_instance_id = ?",
            tenantId, UUID.fromString(instanceId)));

        // Rejection path applies CREDIT_OVERRIDE_REJECTED and returns order to DRAFT.
        String rejectAccount = createAccount("Công ty Từ Chối Vượt Hạn Mức QA818",
            map("credit_limit", 100000));
        Map<String, Object> rejectOrder = createOrder(rejectAccount,
            List.of(line(stock.skuId(), 2, 100000, 0, 0)), null);
        String rejectOrderId = String.valueOf(rejectOrder.get("id"));
        assertSingle(confirmOrder(rejectOrderId, "qa818-ov-rej-" + UUID.randomUUID()),
            "CRM_SALES_ORDER_CONFIRMED");
        String rejectInstance = openWorkflowInstance("SALES_ORDER",
            UUID.fromString(rejectOrderId));
        String rejectTask = pendingTaskId(rejectInstance);
        assertAssignedTo(rejectInstance, cfo);
        assertSingle(asRole(cfo, CrmRolePermissionMatrix.CFO)
            .body(map("actor_user_id", cfo.toString(), "action", "REJECT",
                "comment", "Không đồng ý vượt hạn mức"))
            .post("/api/v1/workflow/tasks/" + rejectTask + "/actions"),
            "WORKFLOW_TASK_ACTION_SUCCESS");
        deliverCapturedCompletedEvent(rejectInstance);
        Map<String, Object> rejectedOrder = assertSingle(allPerms().get(
            "/api/v1/crm/sales-orders/" + rejectOrderId), "CRM_SALES_ORDER_GET_SUCCESS");
        assertEquals("DRAFT", rejectedOrder.get("status"));
        assertNull(rejectedOrder.get("approval_task_id"));
        assertEquals("REJECTED", CrmTestDb.queryString(
            "SELECT status FROM crm_workflow_links WHERE tenant_id = ? AND workflow_instance_id = ?",
            tenantId, UUID.fromString(rejectInstance)));
    }

    @Test
    @DisplayName("BUG-828: CFO approves/rejects CREDIT_LIMIT_CHANGE via workflow API; account limit updated or unchanged")
    void cfoApprovesCreditLimitChangeViaWorkflowApi() {
        bootstrapWorkflow();
        UUID cfo = addRoleHolder(CrmRolePermissionMatrix.CFO, "CFO818L", "CFO Limit QA");
        UUID admin2 = UUID.randomUUID();

        String accountId = createAccount("Công ty Tăng Hạn Mức QA818",
            map("credit_limit", 0));
        Map<String, Object> request = assertSingle(allPerms().body(map(
            "new_limit", 5000000, "payment_term_code", "NET45", "reason", "tăng hạn mức"))
            .post("/api/v1/crm/accounts/" + accountId + "/credit-limit-requests"),
            "CRM_CREDIT_LIMIT_REQUESTED");
        assertEquals("PENDING_APPROVAL", request.get("status"));
        String instanceId = String.valueOf(request.get("workflow_instance_id"));
        String taskId = pendingTaskId(instanceId);
        assertAssignedTo(instanceId, cfo);
        assertError(allPermsWithWorkflow(tenantId, admin2)
            .body(map("actor_user_id", admin2.toString(), "action", "APPROVE",
                "comment", "admin2 thử duyệt"))
            .post("/api/v1/workflow/tasks/" + taskId + "/actions"),
            403, "WORKFLOW_TASK_NOT_ASSIGNEE");

        assertSingle(asRole(cfo, CrmRolePermissionMatrix.CFO)
            .body(map("actor_user_id", cfo.toString(), "action", "APPROVE",
                "comment", "CFO duyệt tăng hạn mức"))
            .post("/api/v1/workflow/tasks/" + taskId + "/actions"),
            "WORKFLOW_TASK_ACTION_SUCCESS");
        deliverCapturedCompletedEvent(instanceId);
        Map<String, Object> accountAfter = assertSingle(allPerms().get(
            "/api/v1/crm/accounts/" + accountId), "CRM_ACCOUNT_GET_SUCCESS");
        assertEquals(0, decimal(accountAfter.get("credit_limit"))
            .compareTo(new BigDecimal("5000000")));
        assertEquals("NET45", accountAfter.get("payment_term_code"));
        assertNull(accountAfter.get("credit_limit_pending"));
        assertEquals("APPROVED", CrmTestDb.queryString(
            "SELECT status FROM crm_workflow_links WHERE tenant_id = ? AND workflow_instance_id = ?",
            tenantId, UUID.fromString(instanceId)));

        // Reject keeps the old limit and clears the pending request.
        String rejectAccount = createAccount("Công ty Từ Chối Hạn Mức QA818",
            map("credit_limit", 100000));
        Map<String, Object> rejectRequest = assertSingle(allPerms().body(map(
            "new_limit", 9000000, "reason", "đề nghị bị từ chối"))
            .post("/api/v1/crm/accounts/" + rejectAccount + "/credit-limit-requests"),
            "CRM_CREDIT_LIMIT_REQUESTED");
        String rejectInstance = String.valueOf(rejectRequest.get("workflow_instance_id"));
        String rejectTask = pendingTaskId(rejectInstance);
        assertAssignedTo(rejectInstance, cfo);
        assertSingle(asRole(cfo, CrmRolePermissionMatrix.CFO)
            .body(map("actor_user_id", cfo.toString(), "action", "REJECT",
                "comment", "Không đồng ý tăng hạn mức"))
            .post("/api/v1/workflow/tasks/" + rejectTask + "/actions"),
            "WORKFLOW_TASK_ACTION_SUCCESS");
        deliverCapturedCompletedEvent(rejectInstance);
        Map<String, Object> rejectedAccount = assertSingle(allPerms().get(
            "/api/v1/crm/accounts/" + rejectAccount), "CRM_ACCOUNT_GET_SUCCESS");
        assertEquals(0, decimal(rejectedAccount.get("credit_limit"))
            .compareTo(new BigDecimal("100000")));
        assertNull(rejectedAccount.get("credit_limit_pending"));
        assertEquals("REJECTED", CrmTestDb.queryString(
            "SELECT status FROM crm_workflow_links WHERE tenant_id = ? AND workflow_instance_id = ?",
            tenantId, UUID.fromString(rejectInstance)));
    }

    @Test
    @DisplayName("BUG-828: CRM_ADMIN approves CUSTOMER_MERGE via workflow API; source account MERGED, reject keeps separate")
    void crmAdminApprovesCustomerMergeViaWorkflowApi() {
        bootstrapWorkflow();
        UUID crmAdmin = addRoleHolder(CrmRolePermissionMatrix.CRM_ADMIN, "ADM818", "CRM Admin QA");
        UUID admin2 = UUID.randomUUID();

        String targetId = createAccount("Công ty Đích Merge QA818", null);
        String sourceId = createAccount("Công ty Nguồn Merge QA818", null);
        insertOpenReceivable(sourceId, 300000);
        Map<String, Object> pending = assertSingle(allPerms(tenantId, otherActorId)
            .body(map("source_account_id", sourceId))
            .post("/api/v1/crm/accounts/" + targetId + "/merge"), "CRM_ACCOUNT_MERGED");
        assertEquals("PENDING_APPROVAL", pending.get("status"));
        String instanceId = String.valueOf(pending.get("workflow_instance_id"));
        String taskId = pendingTaskId(instanceId);
        assertAssignedTo(instanceId, crmAdmin);
        assertError(allPermsWithWorkflow(tenantId, admin2)
            .body(map("actor_user_id", admin2.toString(), "action", "APPROVE",
                "comment", "admin2 thử duyệt"))
            .post("/api/v1/workflow/tasks/" + taskId + "/actions"),
            403, "WORKFLOW_TASK_NOT_ASSIGNEE");

        assertSingle(asRole(crmAdmin, CrmRolePermissionMatrix.CRM_ADMIN)
            .body(map("actor_user_id", crmAdmin.toString(), "action", "APPROVE",
                "comment", "CRM Admin duyệt gộp"))
            .post("/api/v1/workflow/tasks/" + taskId + "/actions"),
            "WORKFLOW_TASK_ACTION_SUCCESS");
        deliverCapturedCompletedEvent(instanceId);
        Map<String, Object> sourceAfter = assertSingle(allPerms().get(
            "/api/v1/crm/accounts/" + sourceId), "CRM_ACCOUNT_GET_SUCCESS");
        assertEquals(targetId, sourceAfter.get("merged_into_account_id"));
        assertEquals("INACTIVE", sourceAfter.get("status"));
        assertEquals("APPROVED", CrmTestDb.queryString(
            "SELECT status FROM crm_workflow_links WHERE tenant_id = ? AND workflow_instance_id = ?",
            tenantId, UUID.fromString(instanceId)));

        // Reject keeps the source account separate and records the rejected link.
        String rejectTarget = createAccount("Công ty Đích Merge Từ Chối QA818", null);
        String rejectSource = createAccount("Công ty Nguồn Merge Từ Chối QA818", null);
        insertOpenReceivable(rejectSource, 250000);
        Map<String, Object> rejectPending = assertSingle(allPerms(tenantId, otherActorId)
            .body(map("source_account_id", rejectSource))
            .post("/api/v1/crm/accounts/" + rejectTarget + "/merge"),
            "CRM_ACCOUNT_MERGED");
        String rejectInstance = String.valueOf(rejectPending.get("workflow_instance_id"));
        String rejectTask = pendingTaskId(rejectInstance);
        assertAssignedTo(rejectInstance, crmAdmin);
        assertSingle(asRole(crmAdmin, CrmRolePermissionMatrix.CRM_ADMIN)
            .body(map("actor_user_id", crmAdmin.toString(), "action", "REJECT",
                "comment", "Không đồng ý gộp"))
            .post("/api/v1/workflow/tasks/" + rejectTask + "/actions"),
            "WORKFLOW_TASK_ACTION_SUCCESS");
        deliverCapturedCompletedEvent(rejectInstance);
        Map<String, Object> rejectedSource = assertSingle(allPerms().get(
            "/api/v1/crm/accounts/" + rejectSource), "CRM_ACCOUNT_GET_SUCCESS");
        assertNull(rejectedSource.get("merged_into_account_id"));
        assertFalse("INACTIVE".equals(String.valueOf(rejectedSource.get("status"))));
        assertEquals("REJECTED", CrmTestDb.queryString(
            "SELECT status FROM crm_workflow_links WHERE tenant_id = ? AND workflow_instance_id = ?",
            tenantId, UUID.fromString(rejectInstance)));
    }

    @Test
    @DisplayName("BUG-829: Contract/RMA detail exposes approval_task_id and CRM approval-action approves end-to-end")
    void contractAndRmaDetailsExposeApprovalTaskIdAndApprovalActionSucceeds() {
        bootstrapWorkflow();
        UUID cfo = addRoleHolder(CrmRolePermissionMatrix.CFO, "CFO818C", "CFO Contract QA");
        UUID branchManager = addRoleHolder(CrmRolePermissionMatrix.BRANCH_MANAGER,
            "BM818", "Branch Manager QA");
        String accountId = createAccount("Công ty Hợp Đồng QA818", map("credit_limit", 5000000));

        Map<String, Object> contract = assertSingle(allPerms().body(map(
            "account_id", accountId, "title", "Hợp đồng QA818",
            "start_date", "2026-01-01", "end_date", "2027-12-31",
            "contract_value", 10000000, "currency_code", "VND"))
            .post("/api/v1/crm/contracts"), "CRM_CONTRACT_CREATED");
        String contractId = String.valueOf(contract.get("id"));
        Map<String, Object> draftContract = assertSingle(allPerms().get(
            "/api/v1/crm/contracts/" + contractId), "CRM_CONTRACT_GET_SUCCESS");
        assertNull(draftContract.get("approval_task_id"));
        assertStatus(allPerms().body(map("note", "trình CFO")).post(
            "/api/v1/crm/contracts/" + contractId + "/submit"), 200);
        String contractInstance = openWorkflowInstance("CONTRACT", UUID.fromString(contractId));
        String contractTask = pendingTaskId(contractInstance);
        assertAssignedTo(contractInstance, cfo);
        Map<String, Object> pendingContract = assertSingle(asRole(cfo, CrmRolePermissionMatrix.CFO)
            .get("/api/v1/crm/contracts/" + contractId), "CRM_CONTRACT_GET_SUCCESS");
        assertEquals(contractTask, pendingContract.get("approval_task_id"),
            "ContractDetailDto must expose approval_task_id while pending");
        assertSnakeCaseKeys(pendingContract, "contract");
        Map<String, Object> approvedContract = assertSingle(asRole(cfo,
            CrmRolePermissionMatrix.CFO)
            .body(map("task_id", contractTask, "action", "APPROVE",
                "comment", "CFO duyệt hợp đồng",
                "idempotency_key", "qa818-ctr-" + UUID.randomUUID()))
            .post("/api/v1/crm/contracts/" + contractId + "/approval-action"),
            "CRM_CONTRACT_APPROVAL_ACTION_SUCCESS");
        assertEquals("ACTIVE", approvedContract.get("status"));
        assertNull(approvedContract.get("approval_task_id"));

        // RMA pending detail exposes approval_task_id and branch manager approves.
        StockFixture stock = seedStock("QA818-RMA", "PCS", "10");
        String rmaAccount = createAccount("Công ty RMA QA818", map("credit_limit", 5000000));
        Map<String, Object> rmaOrder = createOrder(rmaAccount,
            List.of(line(stock.skuId(), 5, 100000, 0, 0)), null);
        String rmaOrderId = String.valueOf(rmaOrder.get("id"));
        assertSingle(confirmOrder(rmaOrderId, "qa818-rma-confirm-" + UUID.randomUUID()),
            "CRM_SALES_ORDER_CONFIRMED");
        UUID voucher = UUID.randomUUID();
        inventoryHandler.handle(domainEvent(UUID.randomUUID(), tenantId,
            "inventory.voucher.posted", "inventory", "voucher", voucher.toString(),
            deliveryPostedPayload(UUID.fromString(rmaOrderId),
                String.valueOf(rmaOrder.get("order_no")), voucher, "DN-QA818-RMA",
                List.of(deliveryLine(stock.skuId(), "5")))));
        Map<String, Object> rmaOrderDetail = assertSingle(allPerms().get(
            "/api/v1/crm/sales-orders/" + rmaOrderId), "CRM_SALES_ORDER_GET_SUCCESS");
        @SuppressWarnings("unchecked")
        String rmaLineId = String.valueOf(((List<Map<String, Object>>)
            rmaOrderDetail.get("lines")).get(0).get("id"));
        Map<String, Object> rma = assertSingle(allPerms().body(map(
            "order_id", rmaOrderId, "method", "CREDIT_NOTE", "reason_code", "DEFECT",
            "reason_note", "Lỗi sản phẩm QA818",
            "lines", List.of(map("order_line_id", rmaLineId, "qty", 1))))
            .post("/api/v1/crm/sales-returns"), "CRM_RMA_CREATED");
        String rmaId = String.valueOf(rma.get("id"));
        Map<String, Object> draftRma = assertSingle(allPerms().get(
            "/api/v1/crm/sales-returns/" + rmaId), "CRM_RMA_GET_SUCCESS");
        assertNull(draftRma.get("approval_task_id"));
        assertStatus(allPerms().body(map("note", "trình duyệt RMA")).post(
            "/api/v1/crm/sales-returns/" + rmaId + "/submit"), 200);
        String rmaInstance = openWorkflowInstance("RMA", UUID.fromString(rmaId));
        String rmaTask = pendingTaskId(rmaInstance);
        assertAssignedTo(rmaInstance, branchManager);
        Map<String, Object> pendingRma = assertSingle(asRole(branchManager,
            CrmRolePermissionMatrix.BRANCH_MANAGER, branchId)
            .get("/api/v1/crm/sales-returns/" + rmaId), "CRM_RMA_GET_SUCCESS");
        assertEquals(rmaTask, pendingRma.get("approval_task_id"),
            "SalesReturnDetailDto must expose approval_task_id while pending");
        assertSnakeCaseKeys(pendingRma, "rma");
        Map<String, Object> approvedRma = assertSingle(asRole(branchManager,
            CrmRolePermissionMatrix.BRANCH_MANAGER, branchId)
            .body(map("task_id", rmaTask, "action", "APPROVE",
                "comment", "Branch Manager duyệt RMA",
                "idempotency_key", "qa818-rma-" + UUID.randomUUID()))
            .post("/api/v1/crm/sales-returns/" + rmaId + "/approval-action"),
            "CRM_RMA_APPROVAL_ACTION_SUCCESS");
        assertEquals("APPROVED_WAIT_INVENTORY", approvedRma.get("status"));
        assertNull(approvedRma.get("approval_task_id"));
    }

    @Test
    @DisplayName("BUG-828 fallback: TENANT_ADMIN approves via workflow API only when no role holder exists")
    void fallbackTenantAdminApprovesViaWorkflowApiWhenNoRoleHolder() {
        bootstrapWorkflow();
        String accountId = createAccount("Công ty Fallback QA818", null);
        Map<String, Object> contract = assertSingle(allPerms().body(map(
            "account_id", accountId, "title", "Hợp đồng fallback QA818",
            "start_date", "2026-01-01", "end_date", "2027-12-31",
            "contract_value", 1000000, "currency_code", "VND"))
            .post("/api/v1/crm/contracts"), "CRM_CONTRACT_CREATED");
        String contractId = String.valueOf(contract.get("id"));
        assertStatus(allPerms().body(map("note", "trình duyệt fallback")).post(
            "/api/v1/crm/contracts/" + contractId + "/submit"), 200);
        String instanceId = openWorkflowInstance("CONTRACT", UUID.fromString(contractId));
        String taskId = pendingTaskId(instanceId);
        String assignees = CrmTestDb.queryString(
            "SELECT assignees::text FROM plg_workflow_tasks WHERE tenant_id = ? "
                + "AND instance_id = ? AND status = 'PENDING' ORDER BY created_at LIMIT 1",
            tenantId, UUID.fromString(instanceId));
        assertNotNull(assignees);
        assertTrue(assignees.contains(adminUserId.toString()),
            "fallback tenant admin must be assignee when no role holder exists: " + assignees);
        assertSingle(allPermsWithWorkflow(tenantId, adminUserId)
            .body(map("actor_user_id", adminUserId.toString(), "action", "APPROVE",
                "comment", "TENANT_ADMIN fallback duyệt"))
            .post("/api/v1/workflow/tasks/" + taskId + "/actions"),
            "WORKFLOW_TASK_ACTION_SUCCESS");
        deliverCapturedCompletedEvent(instanceId);
        assertEquals("ACTIVE", assertSingle(allPerms().get(
            "/api/v1/crm/contracts/" + contractId), "CRM_CONTRACT_GET_SUCCESS").get("status"));
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private UUID addRoleHolder(String roleCode, String employeeCode, String fullName) {
        UUID userId = UUID.randomUUID();
        CrmTestDirectoryStub.addRoleUser(roleCode, userId);
        CrmTestDirectoryStub.addEmployee(UUID.randomUUID(), userId, employeeCode, fullName,
            "ACTIVE", null, branchId, departmentId, null);
        return userId;
    }

    private void insertOpenReceivable(String accountId, long amount) {
        CrmTestDb.executeInTenant(tenantId, "INSERT INTO crm_receivable_ledger (id, tenant_id, "
                + "account_id, entry_type, entry_date, due_date, debit_amount, credit_amount, "
                + "currency_code, source_type, created_by, created_at) VALUES (?, ?, ?, "
                + "'ORDER_DELIVERED', CURRENT_DATE, CURRENT_DATE + 5, ?, 0, 'VND', 'TEST', ?, now())",
            UUID.randomUUID(), tenantId, UUID.fromString(accountId), amount, actorId);
    }

    private void assertAssignedTo(String instanceId, UUID roleHolder) {
        String assignees = CrmTestDb.queryString(
            "SELECT assignees::text FROM plg_workflow_tasks WHERE tenant_id = ? "
                + "AND instance_id = ? AND status = 'PENDING' ORDER BY created_at LIMIT 1",
            tenantId, UUID.fromString(instanceId));
        assertNotNull(assignees, "pending workflow task must exist for " + instanceId);
        assertTrue(assignees.contains(roleHolder.toString()),
            "role holder must be an assignee; assignees=" + assignees);
        assertFalse(assignees.contains(adminUserId.toString()),
            "tenant-admin fallback must not replace an existing role holder; assignees="
                + assignees);
    }

    /**
     * Delivers the real {@code workflow.instance.completed} event emitted by the
     * workflow engine (captured by the test event publisher) to the CRM outbox
     * handler, mirroring the Core dispatcher.
     */
    private void deliverCapturedCompletedEvent(String instanceId) {
        List<CrmTestModuleEventPublisher.Event> events =
            CrmTestModuleEventPublisher.events(tenantId, WORKFLOW_COMPLETED);
        CrmTestModuleEventPublisher.Event captured = null;
        for (CrmTestModuleEventPublisher.Event event : events) {
            if (event.payload() != null
                && instanceId.equals(String.valueOf(event.payload().get("instance_id")))) {
                captured = event;
            }
        }
        assertNotNull(captured, "workflow engine must publish " + WORKFLOW_COMPLETED
            + " for instance " + instanceId);
        Map<String, Object> payload = new LinkedHashMap<>(captured.payload());
        ModuleDomainEvent event = domainEvent(UUID.randomUUID(), tenantId, WORKFLOW_COMPLETED,
            "workflow", "WorkflowInstance", instanceId, payload);
        workflowHandler.handle(event);
    }

    private static long workflowActionGrants(Connection connection, String roleCode)
            throws SQLException {
        return count(connection, """
                SELECT count(*) FROM role_permissions rp
                JOIN roles r ON r.id = rp.role_id
                JOIN permissions p ON p.id = rp.permission_id
                WHERE r.tenant_id IS NULL AND r.code = ? AND p.code = ?
                """, roleCode, CrmRolePermissionMatrix.WORKFLOW_TASK_ACTION);
    }

    private static long count(Connection connection, String sql, Object... params)
            throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                statement.setObject(i + 1, params[i]);
            }
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() ? resultSet.getLong(1) : 0L;
            }
        }
    }

    private static String stringValue(Connection connection, String sql) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {
            return resultSet.next() ? resultSet.getString(1) : null;
        }
    }
}
