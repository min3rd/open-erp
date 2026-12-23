package com.vn9melody.openerp.plugins.crm;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import com.vn9melody.openerp.plugins.crm.support.CrmTestDb;
import com.vn9melody.openerp.plugins.crm.support.CrmTestDirectoryStub;
import com.vn9melody.openerp.plugins.crm.support.CrmTestEnv;
import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.response.Response;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * BUG-821 (TASK-815) — Separation-of-Duties guard with a real directory mapping
 * where the user id and the linked employee id are different (production shape,
 * reproduced on real PostgreSQL 16 + Redis).
 *
 * <p>Covers: owner != creator cannot approve a quotation/contract or request an
 * account merge; reassign cannot target the caller's own employee id; maker
 * (user id) is still blocked; an independent approver still succeeds; callers
 * without an employee profile keep the user-id fallback.</p>
 */
@QuarkusTest
@QuarkusTestResource(value = CrmTestEnv.class, restrictToAnnotatedClass = true)
class CrmSodGuardIntegrationTest extends CrmFlowTestBase {

    private record People(UUID ownerUser, UUID ownerEmployee, UUID creatorUser, UUID creatorEmployee,
                          UUID approverUser, UUID approverEmployee) {}

    private People seedDistinctPeople() {
        UUID ownerUser = UUID.randomUUID();
        UUID ownerEmployee = UUID.randomUUID();
        UUID creatorUser = UUID.randomUUID();
        UUID creatorEmployee = UUID.randomUUID();
        UUID approverUser = UUID.randomUUID();
        UUID approverEmployee = UUID.randomUUID();

        CrmTestDirectoryStub.addEmployee(ownerEmployee, ownerUser, "OWN15", "Chủ sở hữu",
            "ACTIVE", null, branchId, departmentId, null);
        CrmTestDirectoryStub.addEmployee(creatorEmployee, creatorUser, "CRT15", "Người tạo",
            "ACTIVE", null, branchId, departmentId, null);
        CrmTestDirectoryStub.addEmployee(approverEmployee, approverUser, "APR15", "Người duyệt",
            "ACTIVE", null, branchId, departmentId, null);
        CrmTestDirectoryStub.setTenantAdmins(List.of(approverUser.toString()));

        for (UUID[] pair : new UUID[][] {
                {ownerUser, ownerEmployee}, {creatorUser, creatorEmployee},
                {approverUser, approverEmployee}}) {
            assertNotEquals(pair[0], pair[1], "fixture must keep user id != employee id");
        }
        return new People(ownerUser, ownerEmployee, creatorUser, creatorEmployee, approverUser,
            approverEmployee);
    }

    private String createAccountOwnedBy(String name, UUID ownerEmployeeId) {
        Response response = allPerms().body(map("name", name,
            "owner_employee_id", ownerEmployeeId.toString())).post("/api/v1/crm/accounts");
        return idOf(assertStatus(response, 200));
    }

    private static void assertSod(Response response, String expectedAction) {
        assertError(response, 403, "SOD_VIOLATION");
        assertEquals(expectedAction, response.jsonPath().getString("params.action"));
        assertNotNull(response.jsonPath().getString("params.actor_role"),
            "SOD_VIOLATION must expose params.actor_role");
    }

    private void enableDiscountWorkflow() {
        assertStatus(allPerms().body(map("discount_approval_threshold_pct", 10))
            .put("/api/v1/crm/settings"), 200);
    }

    private void insertOpenLedger(UUID accountId) {
        CrmTestDb.executeInTenant(tenantId,
            "INSERT INTO crm_receivable_ledger (id, tenant_id, account_id, entry_type, entry_date, "
                + "due_date, debit_amount, credit_amount, currency_code, source_type, created_by, "
                + "created_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?, 'VND', 'TEST', ?, ?)",
            UUID.randomUUID(), tenantId, accountId, "ORDER_DELIVERED",
            java.sql.Date.valueOf(LocalDate.now()),
            java.sql.Date.valueOf(LocalDate.now().plusDays(5)),
            new BigDecimal("300000"), BigDecimal.ZERO, actorId, OffsetDateTime.now());
    }

    @Test
    @DisplayName("BUG-821: quotation approval blocks owner (user id != employee id) and maker, allows independent approver")
    void quotationApprovalSodWithDistinctUserAndEmployeeIds() {
        People people = seedDistinctPeople();
        bootstrapWorkflow();
        enableDiscountWorkflow();
        UUID sku = UUID.randomUUID();
        String accountId = createAccountOwnedBy("Công ty SoD Báo Giá", people.ownerEmployee());

        Map<String, Object> quote = assertSingle(allPerms(tenantId, people.creatorUser())
            .body(map("account_id", accountId,
                "owner_employee_id", people.ownerEmployee().toString(),
                "lines", List.of(line(sku, 1, 100000, 20, 0))))
            .post("/api/v1/crm/quotations"), "CRM_QUOTATION_CREATED");
        String quoteId = String.valueOf(quote.get("id"));
        assertEquals(people.ownerEmployee().toString(), quote.get("owner_employee_id"));

        Map<String, Object> submitted = assertSingle(allPerms(tenantId, people.creatorUser())
            .body(map("note", "trình duyệt chiết khấu"))
            .post("/api/v1/crm/quotations/" + quoteId + "/submit"), "CRM_QUOTATION_SUBMITTED");
        assertEquals("PENDING_APPROVAL", submitted.get("status"));
        String taskId = pendingTaskId(openWorkflowInstance("QUOTATION", UUID.fromString(quoteId)));

        // Owner != creator: owner's employee id differs from the actor user id -> still 403.
        assertSod(allPerms(tenantId, people.ownerUser())
            .body(map("task_id", taskId, "action", "APPROVE", "comment", "tự duyệt"))
            .post("/api/v1/crm/quotations/" + quoteId + "/approval-action"),
            "QUOTATION_APPROVE");

        // Maker (created_by user id) is still blocked.
        assertSod(allPerms(tenantId, people.creatorUser())
            .body(map("task_id", taskId, "action", "APPROVE", "comment", "người tạo tự duyệt"))
            .post("/api/v1/crm/quotations/" + quoteId + "/approval-action"),
            "QUOTATION_APPROVE");

        // Independent approver (not owner/maker) approves successfully.
        Map<String, Object> approved = assertSingle(allPerms(tenantId, people.approverUser())
            .body(map("task_id", taskId, "action", "APPROVE", "comment", "Đồng ý chiết khấu"))
            .post("/api/v1/crm/quotations/" + quoteId + "/approval-action"),
            "CRM_QUOTATION_APPROVAL_ACTION_SUCCESS");
        assertEquals("APPROVED", approved.get("status"));
        assertEquals(1L, CrmTestDb.queryLong(
            "SELECT count(*) FROM crm_approval_history WHERE tenant_id = ? AND entity_type = 'QUOTATION' "
                + "AND entity_id = ? AND decision = 'APPROVE' AND actor_id = ?",
            tenantId, UUID.fromString(quoteId), people.approverUser()));
    }

    @Test
    @DisplayName("BUG-821: contract approval blocks owner (user id != employee id) and maker, allows independent approver")
    void contractApprovalSodWithDistinctUserAndEmployeeIds() {
        People people = seedDistinctPeople();
        bootstrapWorkflow();
        String accountId = createAccountOwnedBy("Công ty SoD Hợp Đồng", people.ownerEmployee());

        Map<String, Object> contract = assertSingle(allPerms(tenantId, people.creatorUser())
            .body(map("account_id", accountId,
                "title", "Hợp đồng SoD",
                "owner_employee_id", people.ownerEmployee().toString(),
                "start_date", "2026-01-01",
                "end_date", "2027-12-31",
                "contract_value", 1000000,
                "currency_code", "VND"))
            .post("/api/v1/crm/contracts"), "CRM_CONTRACT_CREATED");
        String contractId = String.valueOf(contract.get("id"));
        assertEquals(people.ownerEmployee().toString(), contract.get("owner_employee_id"));

        Map<String, Object> submitted = assertSingle(allPerms(tenantId, people.creatorUser())
            .body(map("note", "trình duyệt hợp đồng"))
            .post("/api/v1/crm/contracts/" + contractId + "/submit"), "CRM_CONTRACT_SUBMITTED");
        assertEquals("PENDING_APPROVAL", submitted.get("status"));
        String taskId = pendingTaskId(openWorkflowInstance("CONTRACT",
            UUID.fromString(contractId)));

        assertSod(allPerms(tenantId, people.ownerUser())
            .body(map("task_id", taskId, "action", "APPROVE", "comment", "tự duyệt"))
            .post("/api/v1/crm/contracts/" + contractId + "/approval-action"),
            "CONTRACT_APPROVE");
        assertSod(allPerms(tenantId, people.creatorUser())
            .body(map("task_id", taskId, "action", "APPROVE", "comment", "người tạo tự duyệt"))
            .post("/api/v1/crm/contracts/" + contractId + "/approval-action"),
            "CONTRACT_APPROVE");

        Map<String, Object> active = assertSingle(allPerms(tenantId, people.approverUser())
            .body(map("task_id", taskId, "action", "APPROVE", "comment", "Đồng ý"))
            .post("/api/v1/crm/contracts/" + contractId + "/approval-action"),
            "CRM_CONTRACT_APPROVAL_ACTION_SUCCESS");
        assertEquals("ACTIVE", active.get("status"));
        assertEquals(1L, CrmTestDb.queryLong(
            "SELECT count(*) FROM crm_approval_history WHERE tenant_id = ? AND entity_type = 'CONTRACT' "
                + "AND entity_id = ? AND decision = 'APPROVE' AND actor_id = ?",
            tenantId, UUID.fromString(contractId), people.approverUser()));
    }

    @Test
    @DisplayName("BUG-821: reassign blocks assigning an account to the caller's own employee id")
    void reassignBlocksSelfAssignmentByEmployeeId() {
        People people = seedDistinctPeople();
        String accountId = createAccountOwnedBy("Công ty SoD Phân Công", people.creatorEmployee());

        // Caller user id != caller employee id: assigning to own employee id -> 403.
        assertSod(allPerms(tenantId, people.ownerUser())
            .body(map("owner_employee_id", people.ownerEmployee().toString(), "reason", "tự gán"))
            .post("/api/v1/crm/accounts/" + accountId + "/reassign"), "ACCOUNT_REASSIGN");

        // Reassigning to a different employee still succeeds.
        Map<String, Object> reassigned = assertSingle(allPerms(tenantId, people.ownerUser())
            .body(map("owner_employee_id", people.creatorEmployee().toString(),
                "reason", "điều phối lại"))
            .post("/api/v1/crm/accounts/" + accountId + "/reassign"), "CRM_ACCOUNT_REASSIGNED");
        assertEquals(people.creatorEmployee().toString(), reassigned.get("owner_employee_id"));
    }

    @Test
    @DisplayName("BUG-821: account merge with open receivable blocks owner (user id != employee id)")
    void accountMergeSodWithDistinctUserAndEmployeeIds() {
        People people = seedDistinctPeople();
        String targetId = createAccountOwnedBy("Công ty Đích SoD", people.creatorEmployee());
        String sourceId = createAccountOwnedBy("Công ty Nguồn SoD", people.ownerEmployee());
        insertOpenLedger(UUID.fromString(sourceId));

        assertSod(allPerms(tenantId, people.ownerUser())
            .body(map("source_account_id", sourceId))
            .post("/api/v1/crm/accounts/" + targetId + "/merge"), "ACCOUNT_MERGE");
    }

    @Test
    @DisplayName("BUG-821: caller without employee profile keeps the user-id fallback for owner and reassign guards")
    void fallsBackToUserIdWhenCallerHasNoEmployeeProfile() {
        People people = seedDistinctPeople();
        UUID fallbackUser = UUID.randomUUID();
        UUID linkedOtherUser = UUID.randomUUID();
        // Employee row id == fallbackUser, but its linked user id is another user:
        // fallbackUser has NO employee profile, so callerEmployeeId() falls back to the user id.
        CrmTestDirectoryStub.addEmployee(fallbackUser, linkedOtherUser, "FB15",
            "Hồ sơ không liên kết", "ACTIVE", null, branchId, departmentId, null);

        bootstrapWorkflow();
        enableDiscountWorkflow();
        String accountId = createAccountOwnedBy("Công ty Fallback", people.creatorEmployee());
        Map<String, Object> quote = assertSingle(allPerms(tenantId, people.creatorUser())
            .body(map("account_id", accountId,
                "owner_employee_id", fallbackUser.toString(),
                "lines", List.of(line(UUID.randomUUID(), 1, 100000, 20, 0))))
            .post("/api/v1/crm/quotations"), "CRM_QUOTATION_CREATED");
        String quoteId = String.valueOf(quote.get("id"));
        assertSingle(allPerms(tenantId, people.creatorUser())
            .body(map("note", "trình duyệt fallback"))
            .post("/api/v1/crm/quotations/" + quoteId + "/submit"), "CRM_QUOTATION_SUBMITTED");
        String taskId = pendingTaskId(openWorkflowInstance("QUOTATION", UUID.fromString(quoteId)));

        // Owner check falls back to the user id -> still blocked.
        assertSod(allPerms(tenantId, fallbackUser)
            .body(map("task_id", taskId, "action", "APPROVE", "comment", "tự duyệt"))
            .post("/api/v1/crm/quotations/" + quoteId + "/approval-action"),
            "QUOTATION_APPROVE");

        // Reassign check falls back to the user id -> still blocked.
        String reassignAccount = createAccountOwnedBy("Công ty Fallback Phân Công",
            people.creatorEmployee());
        assertSod(allPerms(tenantId, fallbackUser)
            .body(map("owner_employee_id", fallbackUser.toString(), "reason", "tự gán fallback"))
            .post("/api/v1/crm/accounts/" + reassignAccount + "/reassign"), "ACCOUNT_REASSIGN");
    }
}
