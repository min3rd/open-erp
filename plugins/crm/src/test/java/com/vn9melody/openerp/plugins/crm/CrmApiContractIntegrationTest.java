package com.vn9melody.openerp.plugins.crm;

import static io.restassured.RestAssured.given;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vn9melody.openerp.plugins.crm.support.CrmApiTestBase;
import com.vn9melody.openerp.plugins.crm.support.CrmTestDb;
import com.vn9melody.openerp.plugins.crm.support.CrmTestEnv809;
import com.vn9melody.openerp.plugins.crm.support.CrmTestModuleStatusPort;
import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * TASK-808 + TASK-809 — Cross-cutting API contract integration tests: 401/403,
 * module disabled 403, 4 response templates, pagination/sort/enum validation,
 * error envelope, overview/context (employees + pipeline stages), activities
 * (incl. GET /activities/{id} and entity_display), tasks, subresources and
 * tenant isolation for all transaction-group endpoints (sales orders, contracts,
 * AR, RMA, tickets/CSAT, reports, documents/emails) on real PostgreSQL 16 +
 * Redis ({@code openerp_test_s14_809} / Redis index {@code /9}).
 */
@QuarkusTest
@QuarkusTestResource(value = CrmTestEnv809.class, restrictToAnnotatedClass = true)
class CrmApiContractIntegrationTest extends CrmApiTestBase {

    @Test
    @DisplayName("401 without gateway context, 403 missing permission, 403 MODULE_DISABLED_FOR_TENANT fail-closed")
    void authPermissionAndModuleGuardContract() {
        // No tenant/user headers -> 401 standard error envelope.
        Response unauthenticated = given().contentType("application/json")
            .accept("application/json").get("/api/v1/crm/overview");
        assertError(unauthenticated, 401, "UNAUTHORIZED");
        assertTrue(unauthenticated.jsonPath().getList("errors").isEmpty());

        // Authenticated but missing the functional permission -> 403 with permission params.
        Response denied = api(tenantId, actorId, "", "").get("/api/v1/crm/overview");
        assertError(denied, 403, "IAM_PERMISSION_DENIED_FUNCTIONAL");
        assertEquals("crm:workspace:read", denied.jsonPath().getString("params.permission"));
        assertEquals("crm:workspace:read", denied.jsonPath().getString("params.required_permission"));

        // A different endpoint requires its own permission.
        assertError(api(tenantId, actorId, "crm:workspace:read", "").get("/api/v1/crm/leads"),
            403, "IAM_PERMISSION_DENIED_FUNCTIONAL");
        assertEquals("crm:lead:read",
            api(tenantId, actorId, "crm:workspace:read", "").get("/api/v1/crm/leads")
                .jsonPath().getString("params.permission"));
        // Workspace read alone still allows /overview.
        assertSingle(api(tenantId, actorId, "crm:workspace:read", "").get("/api/v1/crm/overview"),
            "CRM_WORKSPACE_OVERVIEW_SUCCESS");

        // Module disabled: guard rejects every CRM endpoint before any service call.
        CrmTestModuleStatusPort.disable("crm");
        try {
            Response overviewDisabled = allPerms().get("/api/v1/crm/overview");
            assertError(overviewDisabled, 403, "MODULE_DISABLED_FOR_TENANT");
            assertEquals("crm", overviewDisabled.jsonPath().getString("params.module"));
            assertError(api(tenantId, actorId, "", "").get("/api/v1/crm/leads"), 403,
                "MODULE_DISABLED_FOR_TENANT");
            Response writeDisabled = allPerms().body(map("name", "Không được tạo"))
                .post("/api/v1/crm/leads");
            assertError(writeDisabled, 403, "MODULE_DISABLED_FOR_TENANT");
            assertError(allPerms().get("/api/v1/crm/settings"), 403, "MODULE_DISABLED_FOR_TENANT");
            assertError(allPerms().get("/api/v1/crm/audit/approvals"), 403,
                "MODULE_DISABLED_FOR_TENANT");
            assertError(allPerms().get("/api/v1/crm/forms/CRM_LEAD/schema"), 403,
                "MODULE_DISABLED_FOR_TENANT");
            assertEquals(0L, CrmTestDb.queryLong(
                "SELECT count(*) FROM crm_leads WHERE tenant_id = ?", tenantId));
        } finally {
            CrmTestModuleStatusPort.enable("crm");
        }
        assertSingle(allPerms().get("/api/v1/crm/overview"), "CRM_WORKSPACE_OVERVIEW_SUCCESS");
        assertStatus(allPerms().body(map("name", "Lead sau khi bật lại", "phone", "0909000009"))
            .post("/api/v1/crm/leads"), 200);
        assertEquals(1, ((Number) assertPaged(allPerms().get("/api/v1/crm/leads"),
            "CRM_LEAD_LIST_SUCCESS").get("total_items")).intValue());
    }

    @Test
    @DisplayName("Overview/context payload, 9-role data scope labels and aggregate counters")
    void overviewContextAndDataScopeContract() {
        Map<String, Object> emptyOverview = assertSingle(allPerms().get("/api/v1/crm/overview"),
            "CRM_WORKSPACE_OVERVIEW_SUCCESS");
        assertNotNull(emptyOverview.get("generated_at"));
        @SuppressWarnings("unchecked")
        Map<String, Object> counts = (Map<String, Object>) emptyOverview.get("lead_counts");
        for (String key : List.of("total", "new", "contacted", "qualified", "unqualified",
            "converted", "reclaimed")) {
            assertEquals(0L, ((Number) counts.get(key)).longValue(), key);
        }
        assertEquals(0L, ((Number) emptyOverview.get("open_opportunity_count")).longValue());
        assertEquals(0, decimal(emptyOverview.get("weighted_pipeline_amount")).signum());
        assertEquals(0L, ((Number) emptyOverview.get("pending_orders")).longValue());
        assertEquals(0, decimal(emptyOverview.get("ar_due_amount")).signum());
        assertEquals(0L, ((Number) emptyOverview.get("tickets_sla")).longValue());
        assertEquals(0L, ((Number) emptyOverview.get("count")).longValue());
        assertTrue(((List<?>) emptyOverview.get("my_tasks")).isEmpty());

        Map<String, Object> context = assertSingle(allPerms().get("/api/v1/crm/context"),
            "CRM_CONTEXT_GET_SUCCESS");
        assertEquals(actorId.toString(), String.valueOf(context.get("user_id")));
        assertEquals(branchId.toString(), String.valueOf(context.get("branch_id")));
        assertEquals(branchId.toString(), String.valueOf(context.get("default_branch_id")));
        assertNull(context.get("default_pipeline_id"));
        assertNull(context.get("default_price_list_id"));
        assertEquals("ALL", context.get("data_scope"));
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> branches = (List<Map<String, Object>>) context.get("branches");
        assertEquals(1, branches.size());
        assertEquals(branchId.toString(), String.valueOf(branches.get(0).get("id")));
        assertEquals("HN", branches.get(0).get("code"));
        assertEquals("Chi nhánh Hà Nội", branches.get(0).get("name"));
        assertEquals(Boolean.TRUE, branches.get(0).get("is_default"));
        assertTrue(((List<?>) context.get("pipelines")).isEmpty());
        assertEquals(63, ((List<?>) context.get("permissions")).size());
        assertTrue(((List<?>) context.get("roles")).isEmpty());

        // Defaults resolve once a pipeline and a STANDARD price list exist.
        PipelineFixture pipeline = createDefaultPipeline("CTX");
        String standardId = idOf(assertStatus(allPerms().body(map(
            "code", "STD", "name", "Bảng giá chuẩn", "applies_to", "STANDARD", "priority", 100))
            .post("/api/v1/crm/price-lists"), 200));
        Map<String, Object> context2 = assertSingle(allPerms().get("/api/v1/crm/context"),
            "CRM_CONTEXT_GET_SUCCESS");
        assertEquals(pipeline.pipelineId(), String.valueOf(context2.get("default_pipeline_id")));
        assertEquals(standardId, String.valueOf(context2.get("default_price_list_id")));
        assertEquals(1, ((List<?>) context2.get("pipelines")).size());
        // TASK-809 gap (a): context carries active employees in scope and pipeline stages.
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> ctxEmployees = (List<Map<String, Object>>) context2.get("employees");
        assertTrue(ctxEmployees.stream().anyMatch(e -> actorId.toString().equals(e.get("id"))
            && "NV001".equals(e.get("code")) && "Nguyễn Văn A".equals(e.get("name"))
            && branchId.toString().equals(e.get("branch_id")) && e.containsKey("team_id")));
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> ctxPipelines = (List<Map<String, Object>>) context2.get("pipelines");
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> ctxStages = (List<Map<String, Object>>) ctxPipelines.get(0)
            .get("stages");
        assertEquals(4, ctxStages.size());
        for (Map<String, Object> stage : ctxStages) {
            for (String key : List.of("id", "code", "name", "stage_type", "win_probability",
                "sort_order", "required_fields")) {
                assertTrue(stage.containsKey(key), "stage missing " + key);
            }
        }

        // Data scope labels for all 9 business roles + fail-closed default.
        UUID roleUser = UUID.randomUUID();
        assertEquals("OWN", assertSingle(asRole(roleUser, "SALES_REP").get("/api/v1/crm/context"),
            "CRM_CONTEXT_GET_SUCCESS").get("data_scope"));
        assertEquals("OWN", assertSingle(asRole(roleUser, "TELESALES").get("/api/v1/crm/context"),
            "CRM_CONTEXT_GET_SUCCESS").get("data_scope"));
        assertEquals("OWN", assertSingle(asRole(roleUser, "CS_STAFF").get("/api/v1/crm/context"),
            "CRM_CONTEXT_GET_SUCCESS").get("data_scope"));
        assertEquals("TEAM", assertSingle(asRole(roleUser, "SALES_MANAGER").get("/api/v1/crm/context"),
            "CRM_CONTEXT_GET_SUCCESS").get("data_scope"));
        assertEquals("BRANCH", assertSingle(asRole(roleUser, "BRANCH_MANAGER").get("/api/v1/crm/context"),
            "CRM_CONTEXT_GET_SUCCESS").get("data_scope"));
        assertEquals("ALL", assertSingle(asRole(roleUser, "CFO").get("/api/v1/crm/context"),
            "CRM_CONTEXT_GET_SUCCESS").get("data_scope"));
        assertEquals("ALL", assertSingle(asRole(roleUser, "AUDITOR").get("/api/v1/crm/context"),
            "CRM_CONTEXT_GET_SUCCESS").get("data_scope"));
        assertEquals("ALL", assertSingle(asRole(roleUser, "CRM_ADMIN").get("/api/v1/crm/context"),
            "CRM_CONTEXT_GET_SUCCESS").get("data_scope"));
        // AR_ACCOUNTANT: ALL when no branch restriction is projected, BRANCH when scoped to a branch.
        assertEquals("ALL", assertSingle(asRole(roleUser, "AR_ACCOUNTANT").get("/api/v1/crm/context"),
            "CRM_CONTEXT_GET_SUCCESS").get("data_scope"));
        Map<String, Object> arBranch = assertSingle(withBranches(asRole(roleUser, "AR_ACCOUNTANT"),
            branchId).get("/api/v1/crm/context"), "CRM_CONTEXT_GET_SUCCESS");
        assertEquals("BRANCH", arBranch.get("data_scope"));
        assertEquals(branchId.toString(), String.valueOf(arBranch.get("branch_id")));
        // No recognised role and no read-heavy permission -> fail-closed OWN.
        assertEquals("OWN", assertSingle(api(tenantId, roleUser, "crm:workspace:read", "")
            .get("/api/v1/crm/context"), "CRM_CONTEXT_GET_SUCCESS").get("data_scope"));

        // Overview aggregates: lead NEW, open opportunity weighted, task assigned to caller.
        assertStatus(allPerms().body(map("name", "Lead Overview", "phone", "0909000001"))
            .post("/api/v1/crm/leads"), 200);
        String accountId = createAccount("Công ty Overview", null);
        Map<String, Object> opportunity = assertSingle(allPerms().body(map(
            "account_id", accountId, "pipeline_id", pipeline.pipelineId(),
            "stage_id", pipeline.openStageId(), "name", "Cơ hội Overview",
            "expected_amount", 1000000, "probability", 20,
            "expected_close_date", LocalDate.now().plusDays(15).toString()))
            .post("/api/v1/crm/opportunities"), "CRM_OPPORTUNITY_CREATED");
        assertNotNull(opportunity.get("id"));
        assertStatus(allPerms().body(map("title", "Gọi khách Overview",
            "assignee_employee_id", actorId.toString(), "due_at", Instant.now().plusSeconds(3600).toString()))
            .post("/api/v1/crm/tasks"), 200);

        Map<String, Object> overview = assertSingle(allPerms().get("/api/v1/crm/overview"),
            "CRM_WORKSPACE_OVERVIEW_SUCCESS");
        @SuppressWarnings("unchecked")
        Map<String, Object> overviewCounts = (Map<String, Object>) overview.get("lead_counts");
        assertEquals(1L, ((Number) overviewCounts.get("total")).longValue());
        assertEquals(1L, ((Number) overviewCounts.get("new")).longValue());
        assertEquals(1L, ((Number) overview.get("open_opportunity_count")).longValue());
        assertEquals(0, decimal(overview.get("weighted_pipeline_amount"))
            .compareTo(new java.math.BigDecimal("200000")));
        assertEquals(1L, ((Number) overview.get("count")).longValue());
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> myTasks = (List<Map<String, Object>>) overview.get("my_tasks");
        assertEquals(1, myTasks.size());
        assertEquals("Gọi khách Overview", myTasks.get(0).get("title"));
        assertEquals("OPEN", myTasks.get(0).get("status"));
    }

    @Test
    @DisplayName("Activities and tasks CRUD contract: validation, protected types, state transitions and subresources")
    void activitiesAndTasksContract() {
        String leadId = createLead("Lead Activity", "0909000002", null);
        String accountId = createAccount("Công ty Activity", null);

        // Lead-scoped activity endpoint updates first_contact_at.
        Map<String, Object> leadActivity = assertSingle(allPerms().body(map(
            "activity_type", "CALL", "subject", "Gọi lần đầu", "content", "Tư vấn"))
            .post("/api/v1/crm/leads/" + leadId + "/activities"), "CRM_LEAD_ACTIVITY_CREATED");
        assertEquals("LEAD", leadActivity.get("entity_type"));
        assertEquals(leadId, String.valueOf(leadActivity.get("entity_id")));
        assertEquals("CALL", leadActivity.get("activity_type"));
        assertEquals(actorId.toString(), String.valueOf(leadActivity.get("owner_employee_id")));
        assertEquals("Nguyễn Văn A (NV001)", leadActivity.get("owner_display"));
        assertEquals(branchId.toString(), String.valueOf(leadActivity.get("branch_id")));
        assertNotNull(leadActivity.get("happened_at"));
        assertNotNull(assertSingle(allPerms().get("/api/v1/crm/leads/" + leadId),
            "CRM_LEAD_GET_SUCCESS").get("first_contact_at"));
        Map<String, Object> leadActivities = assertPaged(allPerms()
            .get("/api/v1/crm/leads/" + leadId + "/activities"),
            "CRM_LEAD_ACTIVITY_LIST_SUCCESS");
        assertEquals(1, ((Number) leadActivities.get("total_items")).intValue());

        // Generic /activities endpoint.
        Map<String, Object> created = assertSingle(allPerms().body(map(
            "entity_type", "ACCOUNT", "entity_id", accountId, "activity_type", "MEETING",
            "subject", "Họp khách hàng", "content", "follow up next week",
            "happened_at", Instant.now().toString(),
            "location", map("address", "Hà Nội"), "metadata", map("source", "test")))
            .post("/api/v1/crm/activities"), "CRM_ACTIVITY_CREATED");
        String activityId = String.valueOf(created.get("id"));
        assertEquals("ACCOUNT", created.get("entity_type"));
        assertEquals("MEETING", created.get("activity_type"));
        assertEquals("follow up next week", created.get("content"));
        @SuppressWarnings("unchecked")
        Map<String, Object> location = (Map<String, Object>) created.get("location");
        assertEquals("Hà Nội", location.get("address"));
        @SuppressWarnings("unchecked")
        Map<String, Object> metadata = (Map<String, Object>) created.get("metadata");
        assertEquals("test", metadata.get("source"));

        Map<String, Object> list = assertPaged(allPerms()
            .queryParam("entity_type", "ACCOUNT").queryParam("entity_id", accountId)
            .queryParam("activity_type", "MEETING").queryParam("q", "FOLLOW UP")
            .queryParam("owner_employee_id", actorId.toString())
            .queryParam("sort", "happened_at").queryParam("direction", "desc")
            .queryParam("size", 20).get("/api/v1/crm/activities"), "CRM_ACTIVITY_LIST_SUCCESS");
        assertEquals(1, ((Number) list.get("total_items")).intValue());
        assertEquals(20, ((Number) list.get("size")).intValue());
        assertEquals(0, ((Number) assertPaged(allPerms()
            .queryParam("entity_type", "ACCOUNT").queryParam("activity_type", "CALL")
            .get("/api/v1/crm/activities"), "CRM_ACTIVITY_LIST_SUCCESS").get("total_items")).intValue());
        assertError(allPerms().queryParam("activity_type", "BAD").get("/api/v1/crm/activities"),
            400, "CRM_INVALID_ENUM");
        assertError(allPerms().queryParam("entity_type", "BAD").get("/api/v1/crm/activities"),
            400, "CRM_INVALID_ENUM");
        assertError(allPerms().queryParam("owner_employee_id", "bad")
            .get("/api/v1/crm/activities"), 400, "CRM_VALIDATION_FAILED");
        assertError(allPerms().queryParam("happened_from", "bad").get("/api/v1/crm/activities"),
            400, "CRM_VALIDATION_FAILED");
        assertError(allPerms().queryParam("happened_from", "2027-02-01")
            .queryParam("happened_to", "2027-01-01").get("/api/v1/crm/activities"), 400,
            "CRM_DATE_RANGE_INVALID");
        assertError(allPerms().queryParam("sort", "foo").get("/api/v1/crm/activities"), 400,
            "CRM_UNSUPPORTED_SORT");
        assertError(allPerms().queryParam("size", 33).get("/api/v1/crm/activities"), 400,
            "CRM_INVALID_PAGE_SIZE");
        assertError(allPerms().queryParam("page", -1).get("/api/v1/crm/activities"), 400,
            "CRM_VALIDATION_FAILED");

        // Create validation.
        assertError(allPerms().body(map("entity_type", "ACCOUNT", "activity_type", "CALL",
            "subject", "x")).post("/api/v1/crm/activities"), 400, "CRM_VALIDATION_FAILED");
        assertError(allPerms().body(map("entity_id", accountId, "activity_type", "CALL",
            "subject", "x")).post("/api/v1/crm/activities"), 400, "CRM_VALIDATION_FAILED");
        assertError(allPerms().body(map("entity_type", "ACCOUNT", "entity_id", accountId,
            "subject", "x")).post("/api/v1/crm/activities"), 400, "CRM_VALIDATION_FAILED");
        assertError(allPerms().body(map("entity_type", "ACCOUNT", "entity_id", accountId,
            "activity_type", "CALL")).post("/api/v1/crm/activities"), 400,
            "CRM_VALIDATION_FAILED");
        assertError(allPerms().body(map("entity_type", "ACCOUNT", "entity_id", accountId,
            "activity_type", "BAD", "subject", "x")).post("/api/v1/crm/activities"), 400,
            "CRM_INVALID_ENUM");
        assertError(allPerms().body(map("entity_type", "ACCOUNT", "entity_id", UUID.randomUUID(),
            "activity_type", "CALL", "subject", "x")).post("/api/v1/crm/activities"), 404,
            "CRM_ACTIVITY_ENTITY_NOT_FOUND");
        assertError(allPerms().body(map("entity_type", "ACCOUNT", "entity_id", accountId,
            "activity_type", "CALL", "subject", "x", "owner_employee_id", UUID.randomUUID()))
            .post("/api/v1/crm/activities"), 400, "CRM_VALIDATION_FAILED");

        // Update / delete / system-protected types.
        Map<String, Object> updated = assertSingle(allPerms().body(map(
            "subject", "Họp khách hàng (sửa)", "content", "cập nhật"))
            .put("/api/v1/crm/activities/" + activityId), "CRM_ACTIVITY_UPDATED");
        assertEquals("Họp khách hàng (sửa)", updated.get("subject"));
        assertStatus(allPerms().delete("/api/v1/crm/activities/" + activityId), 200);
        assertError(allPerms().delete("/api/v1/crm/activities/" + activityId), 404,
            "CRM_ACTIVITY_NOT_FOUND");
        assertError(allPerms().body(map("subject", "x"))
            .put("/api/v1/crm/activities/" + activityId), 404, "CRM_ACTIVITY_NOT_FOUND");

        Map<String, Object> emailActivity = assertSingle(allPerms().body(map(
            "entity_type", "ACCOUNT", "entity_id", accountId, "activity_type", "EMAIL",
            "subject", "Email tự động")).post("/api/v1/crm/activities"), "CRM_ACTIVITY_CREATED");
        String emailId = String.valueOf(emailActivity.get("id"));
        assertError(allPerms().body(map("subject", "Sửa email"))
            .put("/api/v1/crm/activities/" + emailId), 409, "CRM_ACTIVITY_SYSTEM_PROTECTED");
        assertError(allPerms().delete("/api/v1/crm/activities/" + emailId), 409,
            "CRM_ACTIVITY_SYSTEM_PROTECTED");

        // --- Tasks
        Instant due = Instant.now().plusSeconds(86400);
        Map<String, Object> task = assertSingle(allPerms().body(map(
            "entity_type", "LEAD", "entity_id", leadId, "title", "Gọi lại khách",
            "description", "Chốt hợp đồng", "due_at", due.toString(),
            "assignee_employee_id", actorId.toString(), "priority", "HIGH"))
            .post("/api/v1/crm/tasks"), "CRM_TASK_CREATED");
        String taskId = String.valueOf(task.get("id"));
        assertEquals("OPEN", task.get("status"));
        assertEquals("HIGH", task.get("priority"));
        assertEquals("LEAD", task.get("entity_type"));
        assertEquals(leadId, String.valueOf(task.get("entity_id")));
        assertEquals(actorId.toString(), String.valueOf(task.get("assignee_employee_id")));
        assertEquals("Nguyễn Văn A (NV001)", task.get("assignee_display"));
        assertNull(task.get("completed_at"));

        Map<String, Object> taskList = assertPaged(allPerms()
            .queryParam("status", "OPEN").queryParam("priority", "HIGH")
            .queryParam("assignee_employee_id", actorId.toString())
            .queryParam("entity_type", "LEAD").queryParam("entity_id", leadId)
            .queryParam("due_from", LocalDate.now().toString())
            .queryParam("due_to", LocalDate.now().plusDays(2).toString())
            .queryParam("sort", "due_at").queryParam("direction", "asc")
            .get("/api/v1/crm/tasks"), "CRM_TASK_LIST_SUCCESS");
        assertEquals(1, ((Number) taskList.get("total_items")).intValue());
        assertEquals(100, ((Number) assertPaged(allPerms().get("/api/v1/crm/tasks"),
            "CRM_TASK_LIST_SUCCESS").get("size")).intValue());
        assertError(allPerms().queryParam("status", "BAD").get("/api/v1/crm/tasks"), 400,
            "CRM_INVALID_ENUM");
        assertError(allPerms().queryParam("priority", "URGENT").get("/api/v1/crm/tasks"), 400,
            "CRM_INVALID_ENUM");
        assertError(allPerms().queryParam("entity_type", "BAD").get("/api/v1/crm/tasks"), 400,
            "CRM_INVALID_ENUM");
        assertError(allPerms().queryParam("sort", "foo").get("/api/v1/crm/tasks"), 400,
            "CRM_UNSUPPORTED_SORT");
        assertError(allPerms().queryParam("size", 33).get("/api/v1/crm/tasks"), 400,
            "CRM_INVALID_PAGE_SIZE");
        assertError(allPerms().queryParam("due_from", "bad").get("/api/v1/crm/tasks"), 400,
            "CRM_VALIDATION_FAILED");
        assertError(allPerms().queryParam("due_from", "2027-02-01").queryParam("due_to", "2027-01-01")
            .get("/api/v1/crm/tasks"), 400, "CRM_DATE_RANGE_INVALID");

        assertEquals(taskId, String.valueOf(assertSingle(allPerms().get("/api/v1/crm/tasks/" + taskId),
            "CRM_TASK_GET_SUCCESS").get("id")));
        Map<String, Object> taskUpdated = assertSingle(allPerms().body(map(
            "title", "Gọi lại khách (sửa)", "priority", "MEDIUM", "description", "Đổi nội dung"))
            .put("/api/v1/crm/tasks/" + taskId), "CRM_TASK_UPDATED");
        assertEquals("Gọi lại khách (sửa)", taskUpdated.get("title"));
        assertEquals("MEDIUM", taskUpdated.get("priority"));
        Map<String, Object> completed = assertSingle(allPerms().body(map("note", "Đã gọi"))
            .post("/api/v1/crm/tasks/" + taskId + "/complete"), "CRM_TASK_COMPLETED");
        assertEquals("DONE", completed.get("status"));
        assertNotNull(completed.get("completed_at"));
        assertEquals("DONE", assertSingle(allPerms().body(map()).post("/api/v1/crm/tasks/" + taskId
            + "/complete"), "CRM_TASK_COMPLETED").get("status"));
        assertError(allPerms().delete("/api/v1/crm/tasks/" + taskId), 409,
            "CRM_TASK_INVALID_STATE");

        Map<String, Object> task2 = assertSingle(allPerms().body(map(
            "title", "Task hủy")).post("/api/v1/crm/tasks"), "CRM_TASK_CREATED");
        String task2Id = String.valueOf(task2.get("id"));
        assertEquals(actorId.toString(), String.valueOf(task2.get("assignee_employee_id")));
        assertStatus(allPerms().delete("/api/v1/crm/tasks/" + task2Id), 200);
        assertStatus(allPerms().delete("/api/v1/crm/tasks/" + task2Id), 200);
        assertError(allPerms().body(map()).post("/api/v1/crm/tasks/" + task2Id + "/complete"),
            409, "CRM_TASK_INVALID_STATE");
        assertEquals("CANCELLED", assertSingle(allPerms().get("/api/v1/crm/tasks/" + task2Id),
            "CRM_TASK_GET_SUCCESS").get("status"));

        // Task validation.
        assertError(allPerms().body(map("title", " ")).post("/api/v1/crm/tasks"), 400,
            "CRM_VALIDATION_FAILED");
        assertError(allPerms().body(map("title", "x", "status", "DONE"))
            .post("/api/v1/crm/tasks"), 400, "CRM_VALIDATION_FAILED");
        assertError(allPerms().body(map("title", "x", "status", "BAD"))
            .post("/api/v1/crm/tasks"), 400, "CRM_INVALID_ENUM");
        assertError(allPerms().body(map("title", "x", "priority", "URGENT"))
            .post("/api/v1/crm/tasks"), 400, "CRM_INVALID_ENUM");
        assertError(allPerms().body(map("title", "x", "entity_id", leadId))
            .post("/api/v1/crm/tasks"), 400, "CRM_VALIDATION_FAILED");
        assertError(allPerms().body(map("title", "x", "entity_type", "LEAD",
            "entity_id", UUID.randomUUID())).post("/api/v1/crm/tasks"), 404,
            "CRM_ACTIVITY_ENTITY_NOT_FOUND");
        assertError(allPerms().body(map("title", "x", "assignee_employee_id", UUID.randomUUID()))
            .post("/api/v1/crm/tasks"), 400, "CRM_VALIDATION_FAILED");
        assertError(allPerms().get("/api/v1/crm/tasks/" + UUID.randomUUID()), 404,
            "CRM_TASK_NOT_FOUND");
        assertError(allPerms().body(map("title", "x")).put("/api/v1/crm/tasks/" + UUID.randomUUID()),
            404, "CRM_TASK_NOT_FOUND");
        assertError(allPerms().body(map("note", "x")).post("/api/v1/crm/tasks/" + UUID.randomUUID()
            + "/complete"), 404, "CRM_TASK_NOT_FOUND");

        // Account subresources after creating activities.
        assertStatus(allPerms().body(map("activity_type", "NOTE", "subject", "Ghi chú"))
            .post("/api/v1/crm/accounts/" + accountId + "/activities"), 200);
        assertPaged(allPerms().get("/api/v1/crm/accounts/" + accountId + "/activities"),
            "CRM_ACCOUNT_ACTIVITY_LIST_SUCCESS");
    }

    @Test
    @DisplayName("List/detail envelope contract: default size 100, allowed sizes, invalid enum/sort/size/page, 404 codes")
    void listDetailEnvelopeAndValidationContract() {
        PipelineFixture pipeline = createDefaultPipeline("CNT");
        String standardId = idOf(assertStatus(allPerms().body(map(
            "code", "STD", "name", "Bảng giá chuẩn", "applies_to", "STANDARD", "priority", 100))
            .post("/api/v1/crm/price-lists"), 200));
        String accountId = createAccount("Công ty Contract", null);
        String leadId = createLead("Lead Contract", "0909000003", null);
        String opportunityId = idOf(assertStatus(allPerms().body(map(
            "account_id", accountId, "pipeline_id", pipeline.pipelineId(),
            "stage_id", pipeline.openStageId(), "name", "Cơ hội Contract",
            "expected_amount", 500000, "probability", 50,
            "expected_close_date", LocalDate.now().plusDays(10).toString()))
            .post("/api/v1/crm/opportunities"), 200));
        String contactId = idOf(assertStatus(allPerms().body(map(
            "full_name", "Nguyễn Liên Hệ", "email", "contact@example.com",
            "phone", "0909000004", "is_primary", true))
            .post("/api/v1/crm/accounts/" + accountId + "/contacts"), 200));
        UUID sku = UUID.randomUUID();
        String quotationId = idOf(assertStatus(allPerms().body(map(
            "account_id", accountId, "opportunity_id", opportunityId,
            "lines", List.of(map("sku_id", sku.toString(), "qty", 2, "unit_price", 150000,
                "discount_pct", 0, "tax_rate", 8))))
            .post("/api/v1/crm/quotations"), 200));

        // Every paginated list defaults to size=100 and returns the 5-key envelope.
        Map<String, String> pagedLists = new java.util.LinkedHashMap<>();
        pagedLists.put("/api/v1/crm/leads", "CRM_LEAD_LIST_SUCCESS");
        pagedLists.put("/api/v1/crm/accounts", "CRM_ACCOUNT_LIST_SUCCESS");
        pagedLists.put("/api/v1/crm/contacts", "CRM_CONTACT_LIST_SUCCESS");
        pagedLists.put("/api/v1/crm/opportunities", "CRM_OPPORTUNITY_LIST_SUCCESS");
        pagedLists.put("/api/v1/crm/quotations", "CRM_QUOTATION_LIST_SUCCESS");
        pagedLists.put("/api/v1/crm/price-lists", "CRM_PRICE_LIST_LIST_SUCCESS");
        pagedLists.put("/api/v1/crm/activities", "CRM_ACTIVITY_LIST_SUCCESS");
        pagedLists.put("/api/v1/crm/tasks", "CRM_TASK_LIST_SUCCESS");
        pagedLists.put("/api/v1/crm/audit/approvals", "CRM_AUDIT_APPROVAL_LIST_SUCCESS");
        pagedLists.put("/api/v1/crm/audit/field-diffs", "CRM_AUDIT_FIELD_DIFF_LIST_SUCCESS");
        pagedLists.put("/api/v1/crm/forms/snapshots", "CRM_FORM_SNAPSHOT_LIST_SUCCESS");
        // TASK-809 transaction-group lists
        pagedLists.put("/api/v1/crm/sales-orders", "CRM_SALES_ORDER_LIST_SUCCESS");
        pagedLists.put("/api/v1/crm/contracts", "CRM_CONTRACT_LIST_SUCCESS");
        pagedLists.put("/api/v1/crm/payment-milestones", "CRM_PAYMENT_MILESTONE_LIST_SUCCESS");
        pagedLists.put("/api/v1/crm/payment-receipts", "CRM_PAYMENT_RECEIPT_LIST_SUCCESS");
        pagedLists.put("/api/v1/crm/receivables/ledger", "CRM_RECEIVABLE_LEDGER_LIST_SUCCESS");
        pagedLists.put("/api/v1/crm/receivables/aging/customers",
            "CRM_RECEIVABLE_AGING_CUSTOMERS_SUCCESS");
        pagedLists.put("/api/v1/crm/sales-returns", "CRM_RMA_LIST_SUCCESS");
        pagedLists.put("/api/v1/crm/tickets", "CRM_TICKET_LIST_SUCCESS");
        pagedLists.put("/api/v1/crm/csat/responses", "CRM_CSAT_LIST_SUCCESS");
        pagedLists.put("/api/v1/crm/documents", "CRM_DOCUMENT_LIST_SUCCESS");
        pagedLists.put("/api/v1/crm/emails", "CRM_EMAIL_LIST_SUCCESS");
        for (Map.Entry<String, String> entry : pagedLists.entrySet()) {
            Map<String, Object> page = assertPaged(allPerms().get(entry.getKey()), entry.getValue());
            assertEquals(100, ((Number) page.get("size")).intValue(), entry.getKey());
            assertEquals(0, ((Number) page.get("page")).intValue(), entry.getKey());
            assertError(allPerms().queryParam("size", 33).get(entry.getKey()), 400,
                "CRM_INVALID_PAGE_SIZE");
        }
        for (int allowed : List.of(20, 50, 100, 200)) {
            assertEquals(allowed, ((Number) assertPaged(allPerms().queryParam("size", allowed)
                .get("/api/v1/crm/leads"), "CRM_LEAD_LIST_SUCCESS").get("size")).intValue());
        }
        Map<String, Object> secondPage = assertPaged(allPerms().queryParam("size", 20)
            .queryParam("page", 1).get("/api/v1/crm/leads"), "CRM_LEAD_LIST_SUCCESS");
        assertEquals(1, ((Number) secondPage.get("page")).intValue());
        assertTrue(((List<?>) secondPage.get("items")).isEmpty());
        assertError(allPerms().queryParam("page", -1).get("/api/v1/crm/leads"), 400,
            "CRM_VALIDATION_FAILED");

        // List envelopes (non-paginated).
        assertList(allPerms().get("/api/v1/crm/pipelines"), "CRM_PIPELINE_LIST_SUCCESS");
        assertList(allPerms().get("/api/v1/crm/settings/lead-assignment-rules"),
            "CRM_ASSIGNMENT_RULE_LIST_SUCCESS");
        assertList(allPerms().get("/api/v1/crm/settings/duplicate-rules"),
            "CRM_DUPLICATE_RULE_LIST_SUCCESS");
        assertList(allPerms().get("/api/v1/crm/settings/sla-policies"),
            "CRM_SLA_POLICY_LIST_SUCCESS");

        // Invalid enum / sort filters.
        assertError(allPerms().queryParam("status", "BAD").get("/api/v1/crm/leads"), 400,
            "CRM_INVALID_ENUM");
        assertError(allPerms().queryParam("sla_state", "BAD").get("/api/v1/crm/leads"), 400,
            "CRM_INVALID_ENUM");
        assertError(allPerms().queryParam("referrer_type", "BAD").get("/api/v1/crm/leads"), 400,
            "CRM_INVALID_ENUM");
        assertError(allPerms().queryParam("sort", "foo").get("/api/v1/crm/leads"), 400,
            "CRM_UNSUPPORTED_SORT");
        assertError(allPerms().queryParam("direction", "sideways").get("/api/v1/crm/leads"), 400,
            "CRM_INVALID_ENUM");
        assertError(allPerms().queryParam("owner_employee_id", "bad").get("/api/v1/crm/leads"), 400,
            "CRM_VALIDATION_FAILED");
        assertError(allPerms().queryParam("created_from", "bad").get("/api/v1/crm/leads"), 400,
            "CRM_VALIDATION_FAILED");
        assertError(allPerms().queryParam("created_from", "2027-02-01")
            .queryParam("created_to", "2027-01-01").get("/api/v1/crm/leads"), 400,
            "CRM_DATE_RANGE_INVALID");
        assertError(allPerms().queryParam("customer_type", "BAD").get("/api/v1/crm/accounts"), 400,
            "CRM_INVALID_ENUM");
        assertError(allPerms().queryParam("status", "BAD").get("/api/v1/crm/accounts"), 400,
            "CRM_INVALID_ENUM");
        assertError(allPerms().queryParam("sort", "foo").get("/api/v1/crm/accounts"), 400,
            "CRM_UNSUPPORTED_SORT");
        assertError(allPerms().queryParam("status", "BAD").get("/api/v1/crm/opportunities"), 400,
            "CRM_INVALID_ENUM");
        assertError(allPerms().queryParam("sort", "foo").get("/api/v1/crm/opportunities"), 400,
            "CRM_UNSUPPORTED_SORT");
        assertError(allPerms().queryParam("status", "BAD").get("/api/v1/crm/quotations"), 400,
            "CRM_INVALID_ENUM");
        assertError(allPerms().queryParam("sort", "foo").get("/api/v1/crm/quotations"), 400,
            "CRM_UNSUPPORTED_SORT");
        assertError(allPerms().queryParam("applies_to", "BAD").get("/api/v1/crm/price-lists"), 400,
            "CRM_INVALID_ENUM");
        assertError(allPerms().queryParam("sort", "foo").get("/api/v1/crm/price-lists"), 400,
            "CRM_UNSUPPORTED_SORT");
        // TASK-809 invalid enum / sort / size filters
        assertError(allPerms().queryParam("status", "BAD").get("/api/v1/crm/sales-orders"), 400,
            "CRM_INVALID_ENUM");
        assertError(allPerms().queryParam("sort", "foo").get("/api/v1/crm/sales-orders"), 400,
            "CRM_UNSUPPORTED_SORT");
        assertError(allPerms().queryParam("confirmation_mode", "BAD")
            .get("/api/v1/crm/sales-orders"), 400, "CRM_INVALID_ENUM");
        assertError(allPerms().queryParam("status", "BAD").get("/api/v1/crm/contracts"), 400,
            "CRM_INVALID_ENUM");
        assertError(allPerms().queryParam("sort", "foo").get("/api/v1/crm/contracts"), 400,
            "CRM_UNSUPPORTED_SORT");
        assertError(allPerms().queryParam("status", "BAD").get("/api/v1/crm/payment-receipts"), 400,
            "CRM_INVALID_ENUM");
        assertError(allPerms().queryParam("sort", "foo").get("/api/v1/crm/payment-receipts"), 400,
            "CRM_UNSUPPORTED_SORT");
        assertError(allPerms().queryParam("entry_type", "BAD").get("/api/v1/crm/receivables/ledger"),
            400, "CRM_INVALID_ENUM");
        assertError(allPerms().queryParam("sort", "foo").get("/api/v1/crm/receivables/ledger"), 400,
            "CRM_UNSUPPORTED_SORT");
        assertError(allPerms().queryParam("aging_bucket", "BAD")
            .get("/api/v1/crm/receivables/aging/customers"), 400, "CRM_INVALID_ENUM");
        assertError(allPerms().queryParam("sort", "foo").get("/api/v1/crm/receivables/aging/customers"),
            400, "CRM_UNSUPPORTED_SORT");
        assertError(allPerms().queryParam("method", "BAD").get("/api/v1/crm/sales-returns"), 400,
            "CRM_INVALID_ENUM");
        assertError(allPerms().queryParam("sort", "foo").get("/api/v1/crm/sales-returns"), 400,
            "CRM_UNSUPPORTED_SORT");
        assertError(allPerms().queryParam("priority", "BAD").get("/api/v1/crm/tickets"), 400,
            "CRM_INVALID_ENUM");
        assertError(allPerms().queryParam("sla_state", "BAD").get("/api/v1/crm/tickets"), 400,
            "CRM_INVALID_ENUM");
        assertError(allPerms().queryParam("sort", "foo").get("/api/v1/crm/tickets"), 400,
            "CRM_UNSUPPORTED_SORT");
        assertError(allPerms().queryParam("status", "BAD").get("/api/v1/crm/csat/responses"), 400,
            "CRM_INVALID_ENUM");
        assertError(allPerms().queryParam("document_type", "BAD").get("/api/v1/crm/documents"), 400,
            "CRM_INVALID_ENUM");
        assertError(allPerms().queryParam("sort", "foo").get("/api/v1/crm/documents"), 400,
            "CRM_UNSUPPORTED_SORT");
        assertError(allPerms().queryParam("status", "BAD").get("/api/v1/crm/emails"), 400,
            "CRM_INVALID_ENUM");
        assertError(allPerms().queryParam("sort", "foo").get("/api/v1/crm/emails"), 400,
            "CRM_UNSUPPORTED_SORT");
        assertError(allPerms().queryParam("sort", "foo").get("/api/v1/crm/payment-milestones"), 400,
            "CRM_UNSUPPORTED_SORT");
        // Reports: 7 single-envelope endpoints + validation
        assertSingle(allPerms().get("/api/v1/crm/reports/lead-funnel"),
            "CRM_REPORT_LEAD_FUNNEL_SUCCESS");
        assertSingle(allPerms().get("/api/v1/crm/reports/forecast"), "CRM_REPORT_FORECAST_SUCCESS");
        assertSingle(allPerms().get("/api/v1/crm/reports/win-loss"), "CRM_REPORT_WIN_LOSS_SUCCESS");
        assertSingle(allPerms().get("/api/v1/crm/reports/sales-performance"),
            "CRM_REPORT_SALES_PERFORMANCE_SUCCESS");
        assertSingle(allPerms().get("/api/v1/crm/reports/receivables-aging"),
            "CRM_REPORT_RECEIVABLES_AGING_SUCCESS");
        assertSingle(allPerms().get("/api/v1/crm/reports/csat"), "CRM_REPORT_CSAT_SUCCESS");
        assertSingle(allPerms().get("/api/v1/crm/reports/tickets-sla"),
            "CRM_REPORT_TICKETS_SLA_SUCCESS");
        assertError(allPerms().queryParam("date_from", "bad").get("/api/v1/crm/reports/lead-funnel"),
            400, "CRM_VALIDATION_FAILED");
        assertError(allPerms().queryParam("branch_id", "bad").get("/api/v1/crm/reports/forecast"),
            400, "CRM_VALIDATION_FAILED");
        assertError(allPerms().body(map("report_code", "BAD")).post("/api/v1/crm/reports/export"),
            400, "CRM_INVALID_ENUM");
        assertError(allPerms().body(map("report_code", "LEAD_FUNNEL", "format", "XLSX"))
            .post("/api/v1/crm/reports/export"), 400, "CRM_INVALID_ENUM");

        // Detail endpoints: valid 200 + unknown 404 with specific codes.
        assertSingle(allPerms().get("/api/v1/crm/leads/" + leadId), "CRM_LEAD_GET_SUCCESS");
        assertSingle(allPerms().get("/api/v1/crm/accounts/" + accountId), "CRM_ACCOUNT_GET_SUCCESS");
        assertSingle(allPerms().get("/api/v1/crm/contacts/" + contactId), "CRM_CONTACT_GET_SUCCESS");
        assertSingle(allPerms().get("/api/v1/crm/opportunities/" + opportunityId),
            "CRM_OPPORTUNITY_GET_SUCCESS");
        assertSingle(allPerms().get("/api/v1/crm/quotations/" + quotationId),
            "CRM_QUOTATION_GET_SUCCESS");
        assertSingle(allPerms().get("/api/v1/crm/price-lists/" + standardId),
            "CRM_PRICE_LIST_GET_SUCCESS");
        assertError(allPerms().get("/api/v1/crm/leads/" + UUID.randomUUID()), 404,
            "CRM_LEAD_NOT_FOUND");
        assertError(allPerms().get("/api/v1/crm/accounts/" + UUID.randomUUID()), 404,
            "CRM_ACCOUNT_NOT_FOUND");
        assertError(allPerms().get("/api/v1/crm/contacts/" + UUID.randomUUID()), 404,
            "CRM_CONTACT_NOT_FOUND");
        assertError(allPerms().get("/api/v1/crm/opportunities/" + UUID.randomUUID()), 404,
            "CRM_OPPORTUNITY_NOT_FOUND");
        assertError(allPerms().get("/api/v1/crm/quotations/" + UUID.randomUUID()), 404,
            "CRM_QUOTATION_NOT_FOUND");
        assertError(allPerms().get("/api/v1/crm/price-lists/" + UUID.randomUUID()), 404,
            "CRM_PRICE_LIST_NOT_FOUND");
        assertError(allPerms().get("/api/v1/crm/quotations/" + quotationId + "/versions/"
            + UUID.randomUUID()), 404, "CRM_QUOTATION_VERSION_NOT_FOUND");
        assertError(allPerms().body(map("name", "x"))
            .put("/api/v1/crm/pipelines/" + UUID.randomUUID()), 404, "CRM_PIPELINE_NOT_FOUND");
        assertError(allPerms().body(map("name", "x", "sort_order", 1, "win_probability", 10))
            .put("/api/v1/crm/pipelines/" + pipeline.pipelineId() + "/stages/"
                + UUID.randomUUID()), 404, "CRM_STAGE_NOT_FOUND");
        // TASK-809 detail 404 codes
        assertError(allPerms().get("/api/v1/crm/sales-orders/" + UUID.randomUUID()), 404,
            "CRM_SALES_ORDER_NOT_FOUND");
        assertError(allPerms().get("/api/v1/crm/sales-orders/" + UUID.randomUUID()
            + "/credit-check"), 404, "CRM_SALES_ORDER_NOT_FOUND");
        assertError(allPerms().get("/api/v1/crm/sales-orders/" + UUID.randomUUID() + "/lines"), 404,
            "CRM_SALES_ORDER_NOT_FOUND");
        assertError(allPerms().get("/api/v1/crm/contracts/" + UUID.randomUUID()), 404,
            "CRM_CONTRACT_NOT_FOUND");
        assertError(allPerms().get("/api/v1/crm/contracts/" + UUID.randomUUID() + "/orders"), 404,
            "CRM_CONTRACT_NOT_FOUND");
        assertError(allPerms().get("/api/v1/crm/contracts/" + UUID.randomUUID() + "/milestones"),
            404, "CRM_CONTRACT_NOT_FOUND");
        assertError(allPerms().get("/api/v1/crm/payment-receipts/" + UUID.randomUUID()), 404,
            "CRM_PAYMENT_RECEIPT_NOT_FOUND");
        assertError(allPerms().get("/api/v1/crm/payment-receipts/" + UUID.randomUUID()
            + "/allocations"), 404, "CRM_PAYMENT_RECEIPT_NOT_FOUND");
        assertError(allPerms().get("/api/v1/crm/sales-returns/" + UUID.randomUUID()), 404,
            "CRM_RMA_NOT_FOUND");
        assertError(allPerms().get("/api/v1/crm/sales-returns/" + UUID.randomUUID() + "/lines"), 404,
            "CRM_RMA_NOT_FOUND");
        assertError(allPerms().get("/api/v1/crm/sales-returns/" + UUID.randomUUID()
            + "/settlements"), 404, "CRM_RMA_NOT_FOUND");
        assertError(allPerms().get("/api/v1/crm/tickets/" + UUID.randomUUID()), 404,
            "CRM_TICKET_NOT_FOUND");
        assertError(allPerms().get("/api/v1/crm/tickets/" + UUID.randomUUID() + "/sla-events"), 404,
            "CRM_TICKET_NOT_FOUND");
        assertError(allPerms().get("/api/v1/crm/tickets/" + UUID.randomUUID() + "/csat"), 404,
            "CRM_TICKET_NOT_FOUND");
        assertError(allPerms().body(map("score", 5)).post("/api/v1/crm/csat/" + UUID.randomUUID()
            + "/responses"), 404, "CRM_CSAT_NOT_FOUND");
        assertError(allPerms().get("/api/v1/crm/documents/" + UUID.randomUUID()), 404,
            "CRM_DOCUMENT_NOT_FOUND");
        assertError(allPerms().body(map()).post("/api/v1/crm/documents/" + UUID.randomUUID()
            + "/download-url"), 404, "CRM_DOCUMENT_NOT_FOUND");
        assertError(allPerms().get("/api/v1/crm/emails/" + UUID.randomUUID()), 404,
            "CRM_EMAIL_NOT_FOUND");
        assertError(allPerms().body(map("idempotency_key", "k-" + UUID.randomUUID()))
            .post("/api/v1/crm/emails/" + UUID.randomUUID() + "/resend"), 404,
            "CRM_EMAIL_NOT_FOUND");
        assertError(allPerms().accept("text/csv")
            .get("/api/v1/crm/reports/export/" + UUID.randomUUID()), 404,
            "CRM_EXPORT_NOT_FOUND");
        assertError(allPerms().get("/api/v1/crm/activities/" + UUID.randomUUID()), 404,
            "CRM_ACTIVITY_NOT_FOUND");

        // Subresource envelopes (no bare arrays, no 500).
        assertSingle(allPerms().get("/api/v1/crm/accounts/" + accountId + "/overview"),
            "CRM_ACCOUNT_OVERVIEW_SUCCESS");
        assertPaged(allPerms().get("/api/v1/crm/accounts/" + accountId + "/contacts"),
            "CRM_CONTACT_LIST_SUCCESS");
        assertList(allPerms().get("/api/v1/crm/accounts/" + accountId + "/addresses"),
            "CRM_ACCOUNT_ADDRESS_LIST_SUCCESS");
        assertPaged(allPerms().get("/api/v1/crm/accounts/" + accountId + "/orders"),
            "CRM_ACCOUNT_ORDERS_SUCCESS");
        assertSingle(allPerms().get("/api/v1/crm/accounts/" + accountId + "/receivable-summary"),
            "CRM_RECEIVABLE_SUMMARY_SUCCESS");
        assertPaged(allPerms().get("/api/v1/crm/accounts/" + accountId + "/receivable-ledger"),
            "CRM_RECEIVABLE_LEDGER_SUCCESS");
        assertPaged(allPerms().get("/api/v1/crm/accounts/" + accountId + "/tickets"),
            "CRM_ACCOUNT_TICKETS_SUCCESS");
        assertSingle(allPerms().get("/api/v1/crm/accounts/" + accountId + "/credit"),
            "CRM_ACCOUNT_CREDIT_SUCCESS");
        assertPaged(allPerms().get("/api/v1/crm/opportunities/" + opportunityId + "/quotations"),
            "CRM_OPPORTUNITY_QUOTATION_LIST_SUCCESS");
        assertEquals(1, ((Number) assertPaged(allPerms()
            .get("/api/v1/crm/opportunities/" + opportunityId + "/quotations"),
            "CRM_OPPORTUNITY_QUOTATION_LIST_SUCCESS").get("total_items")).intValue());
        assertPaged(allPerms().get("/api/v1/crm/opportunities/" + opportunityId + "/activities"),
            "CRM_OPPORTUNITY_ACTIVITY_LIST_SUCCESS");
        List<Map<String, Object>> versions = assertList(allPerms()
            .get("/api/v1/crm/quotations/" + quotationId + "/versions"),
            "CRM_QUOTATION_VERSION_LIST_SUCCESS");
        assertEquals(1, versions.size());
        assertEquals(1, ((Number) versions.get(0).get("version_no")).intValue());
        assertPaged(allPerms().get("/api/v1/crm/price-lists/" + standardId + "/items"),
            "CRM_PRICE_LIST_ITEM_LIST_SUCCESS");
        Map<String, Object> board = assertSingle(allPerms()
            .queryParam("pipeline_id", pipeline.pipelineId())
            .get("/api/v1/crm/opportunities/board"), "CRM_OPPORTUNITY_BOARD_SUCCESS");
        assertEquals(pipeline.pipelineId(), String.valueOf(board.get("pipeline_id")));
        assertEquals(4, ((List<?>) board.get("stages")).size());
        assertError(allPerms().queryParam("pipeline_id", UUID.randomUUID().toString())
            .get("/api/v1/crm/opportunities/board"), 404, "CRM_PIPELINE_NOT_FOUND");
        assertError(allPerms().get("/api/v1/crm/opportunities/board"), 400,
            "CRM_VALIDATION_FAILED");
        assertError(allPerms().queryParam("size", 33).queryParam("pipeline_id", pipeline.pipelineId())
            .get("/api/v1/crm/opportunities/board"), 400, "CRM_INVALID_PAGE_SIZE");

        // JSON naming: response keys are snake_case (checked by assertSingle/assertPaged) and
        // error envelopes use UPPER_SNAKE_CASE codes.
        Response error = allPerms().queryParam("status", "BAD").get("/api/v1/crm/leads");
        assertError(error, 400, "CRM_INVALID_ENUM");
        assertTrue(error.jsonPath().getString("code").matches("^[A-Z][A-Z0-9_]*$"));
        Map<String, Object> errorBody = error.jsonPath().getMap("$");
        assertEquals(Boolean.FALSE, errorBody.get("success"));
        for (String key : List.of("code", "message", "params", "errors", "timestamp")) {
            assertTrue(errorBody.containsKey(key), "missing " + key);
        }
        @SuppressWarnings("unchecked")
        Map<String, Object> firstError = ((List<Map<String, Object>>) errorBody.get("errors")).get(0);
        assertTrue(firstError.containsKey("field"));
        assertTrue(firstError.containsKey("code"));
        assertTrue(firstError.containsKey("params"));
        assertFalse(errorBody.containsKey("trace"));
    }

    @Test
    @DisplayName("Tenant isolation: tenant B cannot read or mutate tenant A resources")
    void tenantIsolationAcrossResources() {
        PipelineFixture pipeline = createDefaultPipeline("ISO");
        String priceListId = idOf(assertStatus(allPerms().body(map(
            "code", "ISO", "name", "Bảng giá ISO", "applies_to", "STANDARD", "priority", 10))
            .post("/api/v1/crm/price-lists"), 200));
        String accountId = createAccount("Công ty ISO", null);
        String leadId = createLead("Lead ISO", "0909000005", null);
        String opportunityId = idOf(assertStatus(allPerms().body(map(
            "account_id", accountId, "pipeline_id", pipeline.pipelineId(),
            "stage_id", pipeline.openStageId(), "name", "Cơ hội ISO",
            "expected_amount", 100000, "probability", 10,
            "expected_close_date", LocalDate.now().plusDays(5).toString()))
            .post("/api/v1/crm/opportunities"), 200));
        String quotationId = idOf(assertStatus(allPerms().body(map(
            "account_id", accountId,
            "lines", List.of(map("sku_id", UUID.randomUUID().toString(), "qty", 1,
                "unit_price", 100000, "discount_pct", 0, "tax_rate", 0))))
            .post("/api/v1/crm/quotations"), 200));
        String taskId = idOf(assertStatus(allPerms().body(map("title", "Task ISO"))
            .post("/api/v1/crm/tasks"), 200));
        String activityId = idOf(assertStatus(allPerms().body(map(
            "entity_type", "ACCOUNT", "entity_id", accountId, "activity_type", "CALL",
            "subject", "Gọi ISO")).post("/api/v1/crm/activities"), 200));

        UUID tenantB = UUID.randomUUID();
        CrmTestDb.ensureTenant(tenantB);
        UUID actorB = UUID.randomUUID();
        RequestSpecification b = allPerms(tenantB, actorB);

        for (String path : List.of("/api/v1/crm/leads", "/api/v1/crm/accounts",
            "/api/v1/crm/contacts", "/api/v1/crm/opportunities", "/api/v1/crm/quotations",
            "/api/v1/crm/price-lists", "/api/v1/crm/activities", "/api/v1/crm/tasks",
            "/api/v1/crm/pipelines")) {
            Response list = b.get(path);
            assertStatus(list, 200);
            Object items = list.jsonPath().get("data.items");
            assertNotNull(items, path);
            assertEquals(0, ((List<?>) items).size(), path);
        }
        assertError(b.get("/api/v1/crm/leads/" + leadId), 404, "CRM_LEAD_NOT_FOUND");
        assertError(b.body(map("name", "Sửa chéo")).put("/api/v1/crm/leads/" + leadId), 404,
            "CRM_LEAD_NOT_FOUND");
        assertError(b.delete("/api/v1/crm/leads/" + leadId), 404, "CRM_LEAD_NOT_FOUND");
        assertError(b.get("/api/v1/crm/accounts/" + accountId), 404, "CRM_ACCOUNT_NOT_FOUND");
        assertError(b.get("/api/v1/crm/accounts/" + accountId + "/overview"), 404,
            "CRM_ACCOUNT_NOT_FOUND");
        assertError(b.get("/api/v1/crm/opportunities/" + opportunityId), 404,
            "CRM_OPPORTUNITY_NOT_FOUND");
        assertError(b.body(map("stage_id", pipeline.openStageId())).post("/api/v1/crm/opportunities/"
            + opportunityId + "/stage"), 404, "CRM_OPPORTUNITY_NOT_FOUND");
        assertError(b.get("/api/v1/crm/quotations/" + quotationId), 404, "CRM_QUOTATION_NOT_FOUND");
        assertError(b.get("/api/v1/crm/price-lists/" + priceListId), 404,
            "CRM_PRICE_LIST_NOT_FOUND");
        assertError(b.get("/api/v1/crm/tasks/" + taskId), 404, "CRM_TASK_NOT_FOUND");
        assertError(b.delete("/api/v1/crm/activities/" + activityId), 404,
            "CRM_ACTIVITY_NOT_FOUND");
        assertError(b.queryParam("pipeline_id", pipeline.pipelineId())
            .get("/api/v1/crm/opportunities/board"), 404, "CRM_PIPELINE_NOT_FOUND");
        assertError(b.body(map("code", "ISO", "name", "x", "applies_to", "STANDARD"))
            .post("/api/v1/crm/price-lists/" + priceListId + "/items"), 404,
            "CRM_PRICE_LIST_NOT_FOUND");

        // Tenant A data is untouched.
        Map<String, Object> lead = assertSingle(allPerms().get("/api/v1/crm/leads/" + leadId),
            "CRM_LEAD_GET_SUCCESS");
        assertEquals("Lead ISO", lead.get("name"));
        assertEquals(1, ((Number) assertPaged(allPerms().get("/api/v1/crm/leads"),
            "CRM_LEAD_LIST_SUCCESS").get("total_items")).intValue());
    }

    @Test
    @DisplayName("TASK-809 groups: permission mapping, module guard fail-closed, tenant isolation and context employee scope")
    void transactionGroupAuthModuleAndTenantIsolationContract() {
        RequestSpecification workspaceOnly = api(tenantId, actorId, "crm:workspace:read", "");
        Map<String, String> permissionChecks = new java.util.LinkedHashMap<>();
        permissionChecks.put("/api/v1/crm/sales-orders", "crm:sales-order:read");
        permissionChecks.put("/api/v1/crm/contracts", "crm:contract:read");
        permissionChecks.put("/api/v1/crm/payment-receipts", "crm:payment:read");
        permissionChecks.put("/api/v1/crm/receivables/ledger", "crm:receivable:read");
        permissionChecks.put("/api/v1/crm/sales-returns", "crm:rma:read");
        permissionChecks.put("/api/v1/crm/tickets", "crm:ticket:read");
        permissionChecks.put("/api/v1/crm/csat/responses", "crm:csat:read");
        permissionChecks.put("/api/v1/crm/documents", "crm:document:read");
        permissionChecks.put("/api/v1/crm/emails", "crm:document:read");
        permissionChecks.put("/api/v1/crm/reports/lead-funnel", "crm:report:read");
        for (Map.Entry<String, String> entry : permissionChecks.entrySet()) {
            Response denied = workspaceOnly.get(entry.getKey());
            assertError(denied, 403, "IAM_PERMISSION_DENIED_FUNCTIONAL");
            assertEquals(entry.getValue(), denied.jsonPath().getString("params.permission"),
                entry.getKey());
        }
        Response writeDenied = workspaceOnly.body(map("report_code", "LEAD_FUNNEL"))
            .post("/api/v1/crm/reports/export");
        assertError(writeDenied, 403, "IAM_PERMISSION_DENIED_FUNCTIONAL");
        assertEquals("crm:report:export", writeDenied.jsonPath().getString("params.permission"));

        // Module disabled: guard rejects the new groups before any service call.
        CrmTestModuleStatusPort.disable("crm");
        try {
            for (String path : List.of("/api/v1/crm/sales-orders", "/api/v1/crm/contracts",
                "/api/v1/crm/payment-receipts", "/api/v1/crm/sales-returns", "/api/v1/crm/tickets",
                "/api/v1/crm/csat/responses", "/api/v1/crm/documents", "/api/v1/crm/emails",
                "/api/v1/crm/reports/lead-funnel")) {
                Response blocked = allPerms().get(path);
                assertError(blocked, 403, "MODULE_DISABLED_FOR_TENANT");
                assertEquals("crm", blocked.jsonPath().getString("params.module"), path);
            }
            assertError(allPerms().body(map("report_code", "LEAD_FUNNEL"))
                .post("/api/v1/crm/reports/export"), 403, "MODULE_DISABLED_FOR_TENANT");
        } finally {
            CrmTestModuleStatusPort.enable("crm");
        }

        // Context employees: ALL scope sees both directory employees, OWN scope sees none for an
        // employee without a directory profile.
        Map<String, Object> allContext = assertSingle(allPerms().get("/api/v1/crm/context"),
            "CRM_CONTEXT_GET_SUCCESS");
        assertEquals(2, ((List<?>) allContext.get("employees")).size());
        UUID roleUser = UUID.randomUUID();
        Map<String, Object> ownContext = assertSingle(asRole(roleUser, "SALES_REP")
            .get("/api/v1/crm/context"), "CRM_CONTEXT_GET_SUCCESS");
        assertEquals("OWN", ownContext.get("data_scope"));
        assertTrue(((List<?>) ownContext.get("employees")).isEmpty());

        // Tenant isolation for the new groups.
        String accountId = createAccount("Công ty Iso 809", null);
        String contractId = idOf(assertStatus(allPerms().body(map(
            "account_id", accountId, "title", "HĐ ISO 809", "start_date", "2026-01-01",
            "end_date", "2027-01-01", "contract_value", 1000000, "currency_code", "VND"))
            .post("/api/v1/crm/contracts"), 200));
        String ticketId = idOf(assertStatus(allPerms().body(map(
            "account_id", accountId, "subject", "Ticket ISO 809", "priority", "LOW"))
            .post("/api/v1/crm/tickets"), 200));
        String orderId = idOf(assertStatus(allPerms().body(map(
            "account_id", accountId,
            "lines", List.of(map("sku_id", UUID.randomUUID().toString(), "qty", 1,
                "unit_price", 100000, "discount_pct", 0, "tax_rate", 0))))
            .post("/api/v1/crm/sales-orders"), 200));
        UUID tenantB = UUID.randomUUID();
        CrmTestDb.ensureTenant(tenantB);
        RequestSpecification b = allPerms(tenantB, UUID.randomUUID());
        for (String path : List.of("/api/v1/crm/sales-orders", "/api/v1/crm/contracts",
            "/api/v1/crm/payment-receipts", "/api/v1/crm/receivables/ledger",
            "/api/v1/crm/sales-returns", "/api/v1/crm/tickets", "/api/v1/crm/csat/responses",
            "/api/v1/crm/documents", "/api/v1/crm/emails")) {
            Response list = b.get(path);
            assertStatus(list, 200);
            assertEquals(0, ((List<?>) list.jsonPath().get("data.items")).size(), path);
        }
        assertError(b.get("/api/v1/crm/sales-orders/" + orderId), 404, "CRM_SALES_ORDER_NOT_FOUND");
        assertError(b.get("/api/v1/crm/contracts/" + contractId), 404, "CRM_CONTRACT_NOT_FOUND");
        assertError(b.get("/api/v1/crm/tickets/" + ticketId), 404, "CRM_TICKET_NOT_FOUND");
        assertError(b.body(map("idempotency_key", "iso-" + UUID.randomUUID()))
            .post("/api/v1/crm/sales-orders/" + orderId + "/confirm"), 404,
            "CRM_SALES_ORDER_NOT_FOUND");
        Map<String, Object> tenantBReport = assertSingle(b.get("/api/v1/crm/reports/lead-funnel"),
            "CRM_REPORT_LEAD_FUNNEL_SUCCESS");
        assertEquals(0, ((Number) tenantBReport.get("total_leads")).intValue());
        Map<String, Object> tenantBSla = assertSingle(b.get("/api/v1/crm/reports/tickets-sla"),
            "CRM_REPORT_TICKETS_SLA_SUCCESS");
        assertEquals(0, ((Number) tenantBSla.get("total_tickets")).intValue());
        assertError(b.body(map("entity_type", "QUOTATION", "entity_id", UUID.randomUUID().toString(),
            "format", "HTML")).post("/api/v1/crm/documents/render"), 404,
            "CRM_QUOTATION_NOT_FOUND");
    }
}
