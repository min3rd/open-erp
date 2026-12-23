package com.vn9melody.openerp.plugins.crm;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vn9melody.openerp.plugins.crm.support.CrmApiTestBase;
import com.vn9melody.openerp.plugins.crm.support.CrmTestDb;
import com.vn9melody.openerp.plugins.crm.support.CrmTestDirectoryStub;
import com.vn9melody.openerp.plugins.crm.support.CrmTestEnv;
import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.response.Response;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * BUG-810 — CRM data scope with a real directory mapping where the user id and
 * the linked employee id are different (the production shape, reproduced on
 * real PostgreSQL 16 + Redis). Covers OWN/TEAM/BRANCH/ALL and the CS_STAFF
 * assigned-ticket case.
 */
@QuarkusTest
@QuarkusTestResource(value = CrmTestEnv.class, restrictToAnnotatedClass = true)
class CrmOwnDataScopeIntegrationTest extends CrmApiTestBase {

    private record DirectoryPeople(UUID repUser, UUID repEmployee, UUID rep2User, UUID rep2Employee,
                                   UUID otherBranchUser, UUID otherBranchEmployee, UUID managerUser,
                                   UUID managerEmployee, UUID branchManagerUser,
                                   UUID branchManagerEmployee, UUID cfoUser, UUID cfoEmployee,
                                   UUID csUser, UUID csEmployee, UUID otherBranchId) {}

    private DirectoryPeople seedDistinctUserEmployeeDirectory() {
        UUID branch2 = UUID.randomUUID();
        UUID dept2 = UUID.randomUUID();
        CrmTestDirectoryStub.addBranch(branch2, "HCM", "Chi nhánh Hồ Chí Minh", false);

        UUID repUser = UUID.randomUUID();
        UUID repEmployee = UUID.randomUUID();
        UUID rep2User = UUID.randomUUID();
        UUID rep2Employee = UUID.randomUUID();
        UUID otherBranchUser = UUID.randomUUID();
        UUID otherBranchEmployee = UUID.randomUUID();
        UUID managerUser = UUID.randomUUID();
        UUID managerEmployee = UUID.randomUUID();
        UUID branchManagerUser = UUID.randomUUID();
        UUID branchManagerEmployee = UUID.randomUUID();
        UUID cfoUser = UUID.randomUUID();
        UUID cfoEmployee = UUID.randomUUID();
        UUID csUser = UUID.randomUUID();
        UUID csEmployee = UUID.randomUUID();

        add(branchId, departmentId, repUser, repEmployee, "NV010", "Nhân viên bán hàng A");
        add(branchId, departmentId, rep2User, rep2Employee, "NV011", "Nhân viên bán hàng B");
        add(branch2, dept2, otherBranchUser, otherBranchEmployee, "NV012", "Nhân viên chi nhánh HCM");
        add(branchId, departmentId, managerUser, managerEmployee, "MGR10", "Quản lý bán hàng");
        add(branchId, departmentId, branchManagerUser, branchManagerEmployee, "BM10",
            "Giám đốc chi nhánh");
        add(branchId, departmentId, cfoUser, cfoEmployee, "CFO10", "Giám đốc tài chính");
        add(branchId, departmentId, csUser, csEmployee, "CS10", "Nhân viên chăm sóc khách hàng");

        for (UUID[] pair : new UUID[][] {
            {repUser, repEmployee}, {rep2User, rep2Employee},
            {otherBranchUser, otherBranchEmployee}, {managerUser, managerEmployee},
            {branchManagerUser, branchManagerEmployee}, {cfoUser, cfoEmployee},
            {csUser, csEmployee}}) {
            assertNotEquals(pair[0], pair[1], "test fixture must keep user id != employee id");
        }
        return new DirectoryPeople(repUser, repEmployee, rep2User, rep2Employee, otherBranchUser,
            otherBranchEmployee, managerUser, managerEmployee, branchManagerUser,
            branchManagerEmployee, cfoUser, cfoEmployee, csUser, csEmployee, branch2);
    }

    private static void add(UUID branch, UUID department, UUID userId, UUID employeeId, String code,
                            String name) {
        CrmTestDirectoryStub.addEmployee(employeeId, userId, code, name, "ACTIVE", null, branch,
            department, null);
    }

    private String createLeadAs(UUID user, String role, UUID branch, String name) {
        Response response = asRole(user, role, branch)
            .body(map("name", name))
            .post("/api/v1/crm/leads");
        return idOf(assertStatus(response, 200));
    }

    private void insertOwnerlessLead(UUID id, String code, UUID branch, UUID createdBy) {
        CrmTestDb.executeInTenant(tenantId,
            "INSERT INTO crm_leads (id, tenant_id, lead_code, name, status, owner_employee_id, "
                + "branch_id, created_by) VALUES (?, ?, ?, ?, 'NEW', NULL, ?, ?)",
            id, tenantId, code, "Lead không có người phụ trách " + code, branch, createdBy);
    }

    @SuppressWarnings("unchecked")
    private static List<String> ids(Map<String, Object> paged) {
        List<Map<String, Object>> items = (List<Map<String, Object>>) paged.get("items");
        return items.stream().map(item -> String.valueOf(item.get("id"))).toList();
    }

    @Test
    @DisplayName("OWN scope matches owner_employee_id with caller employee id (user id != employee id); created_by fallback; CS ticket assigned")
    void ownScopeMatchesEmployeeIdNotUserId() {
        DirectoryPeople people = seedDistinctUserEmployeeDirectory();

        Map<String, Object> created = assertSingle(asRole(people.repUser(), "SALES_REP", branchId)
            .body(map("name", "Lead của nhân viên A")).post("/api/v1/crm/leads"),
            "CRM_LEAD_CREATED");
        String repLeadId = String.valueOf(created.get("id"));
        assertEquals(people.repEmployee().toString(), created.get("owner_employee_id"),
            "Lead owner must be the caller's employee id");
        assertNotEquals(people.repUser().toString(), created.get("owner_employee_id"),
            "Lead owner must not be the caller's user id");

        // OWN: the freshly created lead is listed and readable.
        Map<String, Object> repList = assertPaged(asRole(people.repUser(), "SALES_REP", branchId)
            .get("/api/v1/crm/leads"), "CRM_LEAD_LIST_SUCCESS");
        List<String> repIds = ids(repList);
        assertTrue(repIds.contains(repLeadId), "OWN list must include the caller's lead: " + repIds);
        assertEquals(200, asRole(people.repUser(), "SALES_REP", branchId)
            .get("/api/v1/crm/leads/" + repLeadId).statusCode());

        // Another rep's lead is not visible in the OWN list or detail.
        String rep2LeadId = createLeadAs(people.rep2User(), "SALES_REP", branchId,
            "Lead của nhân viên B");
        Map<String, Object> repListAfter = assertPaged(asRole(people.repUser(), "SALES_REP",
            branchId).get("/api/v1/crm/leads"), "CRM_LEAD_LIST_SUCCESS");
        assertFalse(ids(repListAfter).contains(rep2LeadId),
            "OWN list must not include another rep's lead");
        assertError(asRole(people.repUser(), "SALES_REP", branchId)
            .get("/api/v1/crm/leads/" + rep2LeadId), 404, "CRM_LEAD_NOT_FOUND");

        // Legacy row without an owner: visible when created_by == caller user id.
        UUID ownOwnerless = UUID.randomUUID();
        insertOwnerlessLead(ownOwnerless, "LEAD-OWN-" + ownOwnerless.toString().substring(0, 8),
            branchId, people.repUser());
        UUID foreignOwnerless = UUID.randomUUID();
        insertOwnerlessLead(foreignOwnerless,
            "LEAD-OWN-" + foreignOwnerless.toString().substring(0, 8), branchId, people.rep2User());
        Map<String, Object> repListWithOwnerless = assertPaged(asRole(people.repUser(),
            "SALES_REP", branchId).get("/api/v1/crm/leads"), "CRM_LEAD_LIST_SUCCESS");
        List<String> ownerlessIds = ids(repListWithOwnerless);
        assertTrue(ownerlessIds.contains(ownOwnerless.toString()),
            "OWN scope must keep created_by fallback for ownerless rows");
        assertFalse(ownerlessIds.contains(foreignOwnerless.toString()),
            "created_by fallback must only match the caller's user id");
        assertEquals(200, asRole(people.repUser(), "SALES_REP", branchId)
            .get("/api/v1/crm/leads/" + ownOwnerless).statusCode());

        // CS_STAFF (OWN): assigned ticket is visible even when assignee id != user id.
        String accountId = createAccount("Công ty Hỗ Trợ CS", null);
        Map<String, Object> csTicket = assertSingle(allPerms().body(map(
            "account_id", accountId,
            "subject", "Ticket giao cho CS",
            "priority", "HIGH",
            "assignee_employee_id", people.csEmployee().toString()))
            .post("/api/v1/crm/tickets"), "CRM_TICKET_CREATED");
        String csTicketId = String.valueOf(csTicket.get("id"));
        Map<String, Object> otherTicket = assertSingle(allPerms().body(map(
            "account_id", accountId,
            "subject", "Ticket giao cho nhân viên bán hàng",
            "priority", "MEDIUM",
            "assignee_employee_id", people.repEmployee().toString()))
            .post("/api/v1/crm/tickets"), "CRM_TICKET_CREATED");
        String otherTicketId = String.valueOf(otherTicket.get("id"));

        Map<String, Object> csList = assertPaged(asRole(people.csUser(), "CS_STAFF", branchId)
            .get("/api/v1/crm/tickets"), "CRM_TICKET_LIST_SUCCESS");
        List<String> csIds = ids(csList);
        assertTrue(csIds.contains(csTicketId),
            "CS_STAFF OWN list must include the assigned ticket: " + csIds);
        assertFalse(csIds.contains(otherTicketId),
            "CS_STAFF OWN list must not include tickets assigned to others");
        assertEquals(200, asRole(people.csUser(), "CS_STAFF", branchId)
            .get("/api/v1/crm/tickets/" + csTicketId).statusCode());
        assertError(asRole(people.csUser(), "CS_STAFF", branchId)
            .get("/api/v1/crm/tickets/" + otherTicketId), 404, "CRM_TICKET_NOT_FOUND");
    }

    @Test
    @DisplayName("TEAM/BRANCH/ALL scopes stay correct when user id != employee id")
    void teamBranchAllScopesWithDistinctUserAndEmployeeIds() {
        DirectoryPeople people = seedDistinctUserEmployeeDirectory();

        String repLeadId = createLeadAs(people.repUser(), "SALES_REP", branchId,
            "Lead nhân viên A");
        String rep2LeadId = createLeadAs(people.rep2User(), "SALES_REP", branchId,
            "Lead nhân viên B");
        String otherBranchLeadId = createLeadAs(people.otherBranchUser(), "SALES_REP",
            people.otherBranchId(), "Lead chi nhánh HCM");

        // SALES_MANAGER (TEAM): same department employees (rep, rep2) visible, branch2 not.
        Map<String, Object> teamList = assertPaged(asRole(people.managerUser(), "SALES_MANAGER",
            branchId).get("/api/v1/crm/leads"), "CRM_LEAD_LIST_SUCCESS");
        List<String> teamIds = ids(teamList);
        assertTrue(teamIds.contains(repLeadId), "TEAM scope must include same-department rep A");
        assertTrue(teamIds.contains(rep2LeadId), "TEAM scope must include same-department rep B");
        assertFalse(teamIds.contains(otherBranchLeadId),
            "TEAM scope must not include another branch/department");
        assertEquals(200, asRole(people.managerUser(), "SALES_MANAGER", branchId)
            .get("/api/v1/crm/leads/" + repLeadId).statusCode());
        assertError(asRole(people.managerUser(), "SALES_MANAGER", branchId)
            .get("/api/v1/crm/leads/" + otherBranchLeadId), 404, "CRM_LEAD_NOT_FOUND");

        // BRANCH_MANAGER (BRANCH): branch1 records visible, branch2 not.
        Map<String, Object> branchList = assertPaged(asRole(people.branchManagerUser(),
            "BRANCH_MANAGER", branchId).get("/api/v1/crm/leads"), "CRM_LEAD_LIST_SUCCESS");
        List<String> branchIds = ids(branchList);
        assertTrue(branchIds.contains(repLeadId), "BRANCH scope must include branch1 rep A");
        assertTrue(branchIds.contains(rep2LeadId), "BRANCH scope must include branch1 rep B");
        assertFalse(branchIds.contains(otherBranchLeadId),
            "BRANCH scope must not include branch2 records");
        assertError(asRole(people.branchManagerUser(), "BRANCH_MANAGER", branchId)
            .get("/api/v1/crm/leads/" + otherBranchLeadId), 404, "CRM_LEAD_NOT_FOUND");

        // CFO (ALL): every record visible regardless of user/employee id mapping.
        Map<String, Object> allList = assertPaged(asRole(people.cfoUser(), "CFO")
            .get("/api/v1/crm/leads"), "CRM_LEAD_LIST_SUCCESS");
        List<String> allIds = ids(allList);
        assertTrue(allIds.contains(repLeadId));
        assertTrue(allIds.contains(rep2LeadId));
        assertTrue(allIds.contains(otherBranchLeadId));
        assertEquals(200, asRole(people.cfoUser(), "CFO")
            .get("/api/v1/crm/leads/" + otherBranchLeadId).statusCode());
    }
}
