package com.vn9melody.openerp.plugins.crm;

import static io.restassured.RestAssured.given;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vn9melody.openerp.plugin.sdk.port.WorkflowCommandPort;
import com.vn9melody.openerp.plugins.crm.bootstrap.CrmRolePermissionMatrix;
import com.vn9melody.openerp.plugins.crm.service.CrmTx;
import com.vn9melody.openerp.plugins.crm.support.CrmTestDb;
import com.vn9melody.openerp.plugins.crm.support.CrmTestDirectoryStub;
import com.vn9melody.openerp.plugins.crm.support.CrmTestEnv820;
import com.vn9melody.openerp.plugins.crm.support.CrmTestTenantContextFilter;
import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;
import jakarta.inject.Inject;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * TASK-820 — BUG-833 (`IR-07`, High) + BUG-834 (`IR-08`, Medium) on real
 * PostgreSQL 16 + Redis 7 (dedicated {@code openerp_test_s14_820_crm} + Redis
 * index /12):
 * <ul>
 *   <li>workflow task actions derive the actor from the authenticated
 *       {@code TenantContext.userId()} (never from {@code actor_user_id});
 *       spoofing → 403 {@code WORKFLOW_ACTOR_MISMATCH} without mutation;</li>
 *   <li>assignee/candidate/self-approval checks run on the authenticated actor,
 *       with REASSIGN requiring current assignee, CLAIM requiring candidate and
 *       RETURN requiring a valid human target node;</li>
 *   <li>inbox scope enum MINE/CANDIDATE/ALL, invalid → 400
 *       {@code WORKFLOW_SCOPE_INVALID}, ALL requires
 *       {@code workflow:instance:read} or wildcard/platform else 403
 *       {@code WORKFLOW_SCOPE_FORBIDDEN}.</li>
 * </ul>
 */
@QuarkusTest
@QuarkusTestResource(value = CrmTestEnv820.class, restrictToAnnotatedClass = true)
class CrmWorkflowActorScopeIntegrationTest extends CrmFlowTestBase {

    private static final String SINGLE_KEY = "qa.actor.single";
    private static final String RETURN_KEY = "qa.actor.return";
    private static final String TARGET_ROLE = "QA_TARGET";

    @Inject WorkflowCommandPort workflowPort;
    @Inject CrmTx tx;

    @Test
    @DisplayName("BUG-833/TASK-820: actor_user_id spoofing, non-assignee and self-approval rejected without task mutation")
    void actorBindingRejectsSpoofingAndNonAssigneeOnRealPostgres() {
        createSingleDefinition();
        UUID cfo = addRoleHolder(CrmRolePermissionMatrix.CFO, "CFO820A", "CFO Actor QA");
        UUID crmAdmin = addRoleHolder(CrmRolePermissionMatrix.CRM_ADMIN, "ADM820A",
                "CRM Admin Actor QA");
        UUID admin2 = UUID.randomUUID();
        String taskId = createTask(SINGLE_KEY, cfo, otherActorId);
        Map<String, String> before = taskSnapshot(taskId);
        long eventsBefore = taskEventCount(taskId);

        // A. caller sends actor_user_id of another user → 403 WORKFLOW_ACTOR_MISMATCH
        assertFieldError(asRole(crmAdmin, CrmRolePermissionMatrix.CRM_ADMIN)
                .body(map("actor_user_id", cfo.toString(), "action", "APPROVE",
                        "comment", "giả danh CFO"))
                .post(actionsUrl(taskId)),
                403, "WORKFLOW_ACTOR_MISMATCH", "actor_user_id");

        // admin/admin2 cannot impersonate the assignee either.
        assertFieldError(allPermsWithWorkflow(tenantId, admin2)
                .body(map("actor_user_id", cfo.toString(), "action", "APPROVE",
                        "comment", "admin2 giả danh"))
                .post(actionsUrl(taskId)),
                403, "WORKFLOW_ACTOR_MISMATCH", "actor_user_id");
        assertFieldError(allPermsWithWorkflow(tenantId, adminUserId)
                .body(map("actor_user_id", cfo.toString(), "action", "APPROVE",
                        "comment", "admin giả danh"))
                .post(actionsUrl(taskId)),
                403, "WORKFLOW_ACTOR_MISMATCH", "actor_user_id");

        // Even the real assignee cannot send a different actor_user_id.
        assertFieldError(asRole(cfo, CrmRolePermissionMatrix.CFO)
                .body(map("actor_user_id", crmAdmin.toString(), "action", "APPROVE",
                        "comment", "đổi actor_user_id"))
                .post(actionsUrl(taskId)),
                403, "WORKFLOW_ACTOR_MISMATCH", "actor_user_id");

        // B. caller is not an assignee/candidate (with or without actor_user_id=self)
        assertError(asRole(crmAdmin, CrmRolePermissionMatrix.CRM_ADMIN)
                .body(map("action", "APPROVE", "comment", "không phải assignee"))
                .post(actionsUrl(taskId)), 403, "WORKFLOW_TASK_NOT_ASSIGNEE");
        assertError(allPermsWithWorkflow(tenantId, admin2)
                .body(map("actor_user_id", admin2.toString(), "action", "APPROVE",
                        "comment", "admin2 không phải assignee"))
                .post(actionsUrl(taskId)), 403, "WORKFLOW_TASK_NOT_ASSIGNEE");
        assertError(allPermsWithWorkflow(tenantId, adminUserId)
                .body(map("action", "APPROVE", "comment", "admin không phải assignee"))
                .post(actionsUrl(taskId)), 403, "WORKFLOW_TASK_NOT_ASSIGNEE");

        // Failed attempts leave task state, action_votes and event log untouched.
        assertEquals(before, taskSnapshot(taskId),
                "rejected actions must not mutate task status/assignees/candidates/votes");
        assertEquals(eventsBefore, taskEventCount(taskId),
                "rejected actions must not append workflow events");

        // C. unauthenticated caller → 401 UNAUTHORIZED
        Response unauth = given()
                .contentType("application/json")
                .accept("application/json")
                .header(CrmTestTenantContextFilter.TENANT_HEADER, tenantId.toString())
                .body(map("action", "APPROVE"))
                .post(actionsUrl(taskId));
        assertError(unauth, 401, "UNAUTHORIZED");

        // D. real assignee without actor_user_id → 200
        Map<String, Object> approved = assertSingle(asRole(cfo, CrmRolePermissionMatrix.CFO)
                .body(map("action", "APPROVE", "comment", "CFO duyệt thật"))
                .post(actionsUrl(taskId)), "WORKFLOW_TASK_ACTION_SUCCESS");
        assertEquals("COMPLETED", approved.get("status"));

        // E. legacy client sending actor_user_id equal to caller is still accepted.
        String legacyTask = createTask(SINGLE_KEY, cfo, otherActorId);
        Map<String, Object> legacyApproved = assertSingle(asRole(cfo, CrmRolePermissionMatrix.CFO)
                .body(map("actor_user_id", cfo.toString(), "action", "APPROVE",
                        "comment", "tương thích ngược"))
                .post(actionsUrl(legacyTask)), "WORKFLOW_TASK_ACTION_SUCCESS");
        assertEquals("COMPLETED", legacyApproved.get("status"));

        // F. initiator cannot approve their own request (self-approval SoD).
        String selfTask = createTask(SINGLE_KEY, cfo, cfo);
        Map<String, String> selfBefore = taskSnapshot(selfTask);
        assertError(asRole(cfo, CrmRolePermissionMatrix.CFO)
                .body(map("action", "APPROVE", "comment", "tự duyệt"))
                .post(actionsUrl(selfTask)), 403, "WORKFLOW_SELF_APPROVAL_FORBIDDEN");
        assertEquals(selfBefore, taskSnapshot(selfTask));
    }

    @Test
    @DisplayName("BUG-833/TASK-820: REASSIGN/CLAIM/RETURN enforce authenticated actor conditions")
    void actionConditionsUseAuthenticatedActor() {
        createSingleDefinition();
        createReturnDefinition();
        UUID cfo = addRoleHolder(CrmRolePermissionMatrix.CFO, "CFO820B", "CFO Condition QA");
        UUID crmAdmin = addRoleHolder(CrmRolePermissionMatrix.CRM_ADMIN, "ADM820B",
                "CRM Admin Condition QA");
        UUID ar = addRoleHolder(CrmRolePermissionMatrix.AR_ACCOUNTANT, "AR820B",
                "AR Accountant QA");

        String taskId = createTask(SINGLE_KEY, cfo, otherActorId);

        // Non-assignee REASSIGN → 403
        assertError(asRole(crmAdmin, CrmRolePermissionMatrix.CRM_ADMIN)
                .body(map("action", "REASSIGN", "target_user_id", ar.toString(),
                        "comment", "không phải assignee"))
                .post(actionsUrl(taskId)), 403, "WORKFLOW_TASK_NOT_ASSIGNEE");

        // Assignee REASSIGN without target_user_id → 400 REASSIGN_TARGET_REQUIRED
        assertFieldError(asRole(cfo, CrmRolePermissionMatrix.CFO)
                .body(map("action", "REASSIGN", "comment", "thiếu người nhận"))
                .post(actionsUrl(taskId)),
                400, "REASSIGN_TARGET_REQUIRED", "target_user_id");

        // Valid REASSIGN by current assignee (no actor_user_id): assignees=[ar],
        // candidates remain [cfo] per contract.
        Map<String, Object> reassigned = assertSingle(asRole(cfo, CrmRolePermissionMatrix.CFO)
                .body(map("action", "REASSIGN", "target_user_id", ar.toString(),
                        "comment", "chuyển AR"))
                .post(actionsUrl(taskId)), "WORKFLOW_TASK_ACTION_SUCCESS");
        assertEquals("IN_PROGRESS", reassigned.get("status"));
        assertTrue(stringList(reassigned.get("assignees")).contains(ar.toString()));
        assertTrue(stringList(reassigned.get("candidates")).contains(cfo.toString()));
        assertFalse(stringList(reassigned.get("candidates")).contains(ar.toString()));

        // Candidate-only (no longer assignee) REASSIGN → 403
        assertError(asRole(cfo, CrmRolePermissionMatrix.CFO)
                .body(map("action", "REASSIGN", "target_user_id", cfo.toString(),
                        "comment", "chỉ là candidate"))
                .post(actionsUrl(taskId)), 403, "WORKFLOW_TASK_NOT_ASSIGNEE");

        // Assignee-only (not candidate) CLAIM → 403
        assertError(asRole(ar, CrmRolePermissionMatrix.AR_ACCOUNTANT)
                .body(map("action", "CLAIM"))
                .post(actionsUrl(taskId)), 403, "WORKFLOW_TASK_NOT_ASSIGNEE");

        // Candidate CLAIM → 200, claimed_by=caller, assignees unchanged
        Map<String, Object> claimed = assertSingle(asRole(cfo, CrmRolePermissionMatrix.CFO)
                .body(map("action", "CLAIM"))
                .post(actionsUrl(taskId)), "WORKFLOW_TASK_ACTION_SUCCESS");
        assertEquals("IN_PROGRESS", claimed.get("status"));
        assertEquals(cfo.toString(), String.valueOf(claimed.get("claimed_by")));
        assertTrue(stringList(claimed.get("assignees")).contains(ar.toString()));

        // The real assignee AR_ACCOUNTANT approves without actor_user_id → 200
        Map<String, Object> arApproved = assertSingle(asRole(ar, CrmRolePermissionMatrix.AR_ACCOUNTANT)
                .body(map("action", "APPROVE", "comment", "AR duyệt"))
                .post(actionsUrl(taskId)), "WORKFLOW_TASK_ACTION_SUCCESS");
        assertEquals("COMPLETED", arApproved.get("status"));

        // RETURN: two human approval nodes; act on step2 and return to step1.
        UUID returnInstance = openInstance(RETURN_KEY, cfo, otherActorId);
        String step1Task = pendingTaskId(returnInstance.toString());
        assertSingle(asRole(cfo, CrmRolePermissionMatrix.CFO)
                .body(map("action", "APPROVE", "comment", "bước 1"))
                .post(actionsUrl(step1Task)), "WORKFLOW_TASK_ACTION_SUCCESS");
        String step2Task = pendingTaskId(returnInstance.toString());
        assertNotEquals(step1Task, step2Task);

        assertError(asRole(crmAdmin, CrmRolePermissionMatrix.CRM_ADMIN)
                .body(map("action", "RETURN", "target_step_node_id", "step1",
                        "comment", "không phải assignee"))
                .post(actionsUrl(step2Task)), 403, "WORKFLOW_TASK_NOT_ASSIGNEE");
        assertFieldError(asRole(cfo, CrmRolePermissionMatrix.CFO)
                .body(map("action", "RETURN", "comment", "thiếu bước"))
                .post(actionsUrl(step2Task)),
                400, "WORKFLOW_RETURN_STEP_INVALID", "target_step_node_id");
        assertFieldError(asRole(cfo, CrmRolePermissionMatrix.CFO)
                .body(map("action", "RETURN", "target_step_node_id", "step2"))
                .post(actionsUrl(step2Task)),
                400, "WORKFLOW_RETURN_STEP_INVALID", "target_step_node_id");
        assertFieldError(asRole(cfo, CrmRolePermissionMatrix.CFO)
                .body(map("action", "RETURN", "target_step_node_id", "start"))
                .post(actionsUrl(step2Task)),
                400, "WORKFLOW_RETURN_STEP_INVALID", "target_step_node_id");
        assertFieldError(asRole(cfo, CrmRolePermissionMatrix.CFO)
                .body(map("action", "RETURN", "target_step_node_id", "missing"))
                .post(actionsUrl(step2Task)),
                400, "WORKFLOW_RETURN_STEP_INVALID", "target_step_node_id");

        Map<String, Object> returned = assertSingle(asRole(cfo, CrmRolePermissionMatrix.CFO)
                .body(map("action", "RETURN", "target_step_node_id", "step1",
                        "comment", "trả lại bước 1"))
                .post(actionsUrl(step2Task)), "WORKFLOW_TASK_ACTION_SUCCESS");
        assertEquals("COMPLETED", returned.get("status"));
        String newStep1Task = pendingTaskId(returnInstance.toString());
        assertNotEquals(step2Task, newStep1Task);
        assertEquals("step1", CrmTestDb.queryString(
                "SELECT node_id FROM plg_workflow_tasks WHERE tenant_id = ? AND id = ?",
                tenantId, UUID.fromString(newStep1Task)));
    }

    @Test
    @DisplayName("BUG-833/TASK-820: all five CRM approver roles + admin/admin2 obey actor binding")
    void allFiveCrmRolesAndAdminsRespectActorBinding() {
        createSingleDefinition();
        List<String> roles = List.of(
                CrmRolePermissionMatrix.SALES_MANAGER,
                CrmRolePermissionMatrix.BRANCH_MANAGER,
                CrmRolePermissionMatrix.AR_ACCOUNTANT,
                CrmRolePermissionMatrix.CFO,
                CrmRolePermissionMatrix.CRM_ADMIN);
        Map<String, UUID> users = new LinkedHashMap<>();
        for (String role : roles) {
            users.put(role, addRoleHolder(role, "R-" + role.substring(0, 3), "QA " + role));
        }
        Map<String, String> tasks = new LinkedHashMap<>();
        for (String role : roles) {
            tasks.put(role, createTask(SINGLE_KEY, users.get(role), otherActorId));
        }
        Map<String, Map<String, String>> snapshots = new LinkedHashMap<>();
        for (String role : roles) {
            snapshots.put(role, taskSnapshot(tasks.get(role)));
        }
        UUID admin2 = UUID.randomUUID();

        // Every role: spoofing another user's actor_user_id → 403 mismatch;
        // acting on another role's task → 403 not assignee.
        for (int i = 0; i < roles.size(); i++) {
            String role = roles.get(i);
            String nextRole = roles.get((i + 1) % roles.size());
            UUID user = users.get(role);
            assertFieldError(asRole(user, role)
                    .body(map("actor_user_id", users.get(nextRole).toString(),
                            "action", "APPROVE", "comment", "giả danh " + nextRole))
                    .post(actionsUrl(tasks.get(role))),
                    403, "WORKFLOW_ACTOR_MISMATCH", "actor_user_id");
            assertError(asRole(user, role)
                    .body(map("action", "APPROVE", "comment", "không phải assignee"))
                    .post(actionsUrl(tasks.get(nextRole))),
                    403, "WORKFLOW_TASK_NOT_ASSIGNEE");
        }

        // admin/admin2 cannot impersonate the CFO task or bypass assignee check.
        String cfoTask = tasks.get(CrmRolePermissionMatrix.CFO);
        String cfoId = users.get(CrmRolePermissionMatrix.CFO).toString();
        assertFieldError(allPermsWithWorkflow(tenantId, adminUserId)
                .body(map("actor_user_id", cfoId, "action", "APPROVE",
                        "comment", "admin giả danh CFO"))
                .post(actionsUrl(cfoTask)),
                403, "WORKFLOW_ACTOR_MISMATCH", "actor_user_id");
        assertError(allPermsWithWorkflow(tenantId, adminUserId)
                .body(map("action", "APPROVE", "comment", "admin không phải assignee"))
                .post(actionsUrl(cfoTask)), 403, "WORKFLOW_TASK_NOT_ASSIGNEE");
        assertFieldError(allPermsWithWorkflow(tenantId, admin2)
                .body(map("actor_user_id", cfoId, "action", "APPROVE",
                        "comment", "admin2 giả danh CFO"))
                .post(actionsUrl(cfoTask)),
                403, "WORKFLOW_ACTOR_MISMATCH", "actor_user_id");
        assertError(allPermsWithWorkflow(tenantId, admin2)
                .body(map("actor_user_id", admin2.toString(), "action", "APPROVE",
                        "comment", "admin2 không phải assignee"))
                .post(actionsUrl(cfoTask)), 403, "WORKFLOW_TASK_NOT_ASSIGNEE");

        for (String role : roles) {
            assertEquals(snapshots.get(role), taskSnapshot(tasks.get(role)),
                    role + " task must be unchanged after rejected attempts");
        }

        // Each role holder is the real assignee and approves without actor_user_id.
        for (String role : roles) {
            Map<String, Object> approved = assertSingle(
                    asRole(users.get(role), role)
                            .body(map("action", "APPROVE", "comment", "duyệt " + role))
                            .post(actionsUrl(tasks.get(role))),
                    "WORKFLOW_TASK_ACTION_SUCCESS");
            assertEquals("COMPLETED", approved.get("status"), role);
        }
    }

    @Test
    @DisplayName("BUG-834/TASK-820: inbox scope enum, permission gate and candidate filtering")
    void inboxScopeEnforcesPermissionAndFiltersByCaller() {
        createSingleDefinition();
        UUID cfo = addRoleHolder(CrmRolePermissionMatrix.CFO, "CFO820D", "CFO Inbox QA");
        UUID crmAdmin = addRoleHolder(CrmRolePermissionMatrix.CRM_ADMIN, "ADM820D",
                "CRM Admin Inbox QA");
        UUID salesManager = addRoleHolder(CrmRolePermissionMatrix.SALES_MANAGER, "SM820D",
                "Sales Manager Inbox QA");
        UUID ar = addRoleHolder(CrmRolePermissionMatrix.AR_ACCOUNTANT, "AR820D",
                "AR Accountant Inbox QA");
        UUID admin2 = UUID.randomUUID();

        String cfoTask = createTask(SINGLE_KEY, cfo, otherActorId);
        String crmAdminTask = createTask(SINGLE_KEY, crmAdmin, otherActorId);
        String salesTask = createTask(SINGLE_KEY, salesManager, otherActorId);
        String reassignedTask = createTask(SINGLE_KEY, cfo, otherActorId);
        assertSingle(asRole(cfo, CrmRolePermissionMatrix.CFO)
                .body(map("action", "REASSIGN", "target_user_id", ar.toString(),
                        "comment", "chuyển AR"))
                .post(actionsUrl(reassignedTask)), "WORKFLOW_TASK_ACTION_SUCCESS");
        // reassignedTask: assignees=[ar], candidates=[cfo]

        Set<String> allTasks = Set.of(cfoTask, crmAdminTask, salesTask, reassignedTask);

        // Role holders without workflow:instance:read cannot call scope=ALL.
        for (Map.Entry<UUID, String> entry : Map.of(
                cfo, CrmRolePermissionMatrix.CFO,
                crmAdmin, CrmRolePermissionMatrix.CRM_ADMIN,
                salesManager, CrmRolePermissionMatrix.SALES_MANAGER,
                ar, CrmRolePermissionMatrix.AR_ACCOUNTANT).entrySet()) {
            Response forbidden = asRole(entry.getKey(), entry.getValue())
                    .get("/api/v1/workflow/tasks/inbox?scope=ALL");
            assertFieldError(forbidden, 403, "WORKFLOW_SCOPE_FORBIDDEN", "scope");
            assertEquals("ALL", forbidden.jsonPath().getString("params.scope"));
            assertEquals("workflow:instance:read",
                    forbidden.jsonPath().getString("params.required_permission"));
        }
        // admin permission set without workflow:instance:read also gets 403.
        assertFieldError(allPermsWithWorkflow(tenantId, adminUserId)
                .get("/api/v1/workflow/tasks/inbox?scope=ALL"),
                403, "WORKFLOW_SCOPE_FORBIDDEN", "scope");
        assertFieldError(allPermsWithWorkflow(tenantId, admin2)
                .get("/api/v1/workflow/tasks/inbox?scope=ALL"),
                403, "WORKFLOW_SCOPE_FORBIDDEN", "scope");

        // Invalid scope → 400 WORKFLOW_SCOPE_INVALID (validated before ALL permission).
        Response invalid = asRole(cfo, CrmRolePermissionMatrix.CFO)
                .get("/api/v1/workflow/tasks/inbox?scope=NOT_A_SCOPE");
        assertFieldError(invalid, 400, "WORKFLOW_SCOPE_INVALID", "scope");
        assertEquals("NOT_A_SCOPE", invalid.jsonPath().getString("params.scope"));

        // MINE default (missing, explicit, blank, lowercase) = assignees ∪ candidates of caller.
        Set<String> cfoMine = Set.of(cfoTask, reassignedTask);
        assertInboxIds(asRole(cfo, CrmRolePermissionMatrix.CFO)
                .get("/api/v1/workflow/tasks/inbox"), cfoMine);
        assertInboxIds(asRole(cfo, CrmRolePermissionMatrix.CFO)
                .get("/api/v1/workflow/tasks/inbox?scope=MINE"), cfoMine);
        assertInboxIds(asRole(cfo, CrmRolePermissionMatrix.CFO)
                .get("/api/v1/workflow/tasks/inbox?scope="), cfoMine);
        assertInboxIds(asRole(cfo, CrmRolePermissionMatrix.CFO)
                .get("/api/v1/workflow/tasks/inbox?scope=mine"), cfoMine);
        assertInboxIds(asRole(ar, CrmRolePermissionMatrix.AR_ACCOUNTANT)
                .get("/api/v1/workflow/tasks/inbox?scope=MINE"), Set.of(reassignedTask));
        assertInboxIds(asRole(crmAdmin, CrmRolePermissionMatrix.CRM_ADMIN)
                .get("/api/v1/workflow/tasks/inbox?scope=MINE"), Set.of(crmAdminTask));
        assertInboxIds(asRole(salesManager, CrmRolePermissionMatrix.SALES_MANAGER)
                .get("/api/v1/workflow/tasks/inbox?scope=MINE"), Set.of(salesTask));

        // CANDIDATE returns only tasks whose candidates contain the caller.
        // cfo is candidate of cfoTask and reassignedTask; ar is assignee-only there.
        assertInboxIds(asRole(cfo, CrmRolePermissionMatrix.CFO)
                .get("/api/v1/workflow/tasks/inbox?scope=CANDIDATE"), cfoMine);
        assertInboxIds(asRole(ar, CrmRolePermissionMatrix.AR_ACCOUNTANT)
                .get("/api/v1/workflow/tasks/inbox?scope=CANDIDATE"), Set.of());
        assertInboxIds(asRole(crmAdmin, CrmRolePermissionMatrix.CRM_ADMIN)
                .get("/api/v1/workflow/tasks/inbox?scope=CANDIDATE"), Set.of(crmAdminTask));

        // Admin with workflow:instance:read → scope=ALL returns every tenant task
        // (case-insensitive enum).
        RequestSpecification adminRead = api(tenantId, adminUserId,
                allPermissions() + "," + CrmRolePermissionMatrix.WORKFLOW_TASK_ACTION
                        + ",workflow:instance:read", "TENANT_ADMIN");
        assertInboxIds(adminRead.get("/api/v1/workflow/tasks/inbox?scope=ALL"), allTasks);
        assertInboxIds(adminRead.get("/api/v1/workflow/tasks/inbox?scope=all"), allTasks);

        // Wildcard permission sets also unlock scope=ALL.
        RequestSpecification workflowWildcard = api(tenantId, admin2,
                allPermissions() + "," + CrmRolePermissionMatrix.WORKFLOW_TASK_ACTION
                        + ",workflow:*", "");
        assertInboxIds(workflowWildcard.get("/api/v1/workflow/tasks/inbox?scope=ALL"),
                allTasks);
        RequestSpecification allWildcard = api(tenantId, admin2,
                allPermissions() + "," + CrmRolePermissionMatrix.WORKFLOW_TASK_ACTION
                        + ",*", "");
        assertInboxIds(allWildcard.get("/api/v1/workflow/tasks/inbox?scope=ALL"), allTasks);
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private RequestSpecification adminApi() {
        return api(tenantId, adminUserId,
                allPermissions() + "," + CrmRolePermissionMatrix.WORKFLOW_TASK_ACTION
                        + ",workflow:definition:manage,workflow:instance:read",
                "TENANT_ADMIN");
    }

    private void createSingleDefinition() {
        createDefinition(SINGLE_KEY, List.of(
                map("id", "start", "type", "START", "next", "approve"),
                map("id", "approve", "type", "APPROVAL", "name", "Duyệt",
                        "approval_mode", "ANY_ONE",
                        "assignment", map("kind", "ROLE", "role", TARGET_ROLE),
                        "next", "end"),
                map("id", "end", "type", "END", "outcome", "APPROVED")));
    }

    private void createReturnDefinition() {
        createDefinition(RETURN_KEY, List.of(
                map("id", "start", "type", "START", "next", "step1"),
                map("id", "step1", "type", "APPROVAL", "name", "Bước 1",
                        "approval_mode", "ANY_ONE",
                        "assignment", map("kind", "ROLE", "role", TARGET_ROLE),
                        "next", "step2"),
                map("id", "step2", "type", "APPROVAL", "name", "Bước 2",
                        "approval_mode", "ANY_ONE",
                        "assignment", map("kind", "ROLE", "role", TARGET_ROLE),
                        "next", "end"),
                map("id", "end", "type", "END", "outcome", "APPROVED")));
    }

    private void createDefinition(String key, List<Map<String, Object>> nodes) {
        Map<String, Object> created = assertSingle(adminApi()
                .body(map("key", key, "document", map("nodes", nodes)))
                .post("/api/v1/workflow/definitions"), "WORKFLOW_DEFINITION_CREATED");
        String id = String.valueOf(created.get("id"));
        Response published = adminApi().post("/api/v1/workflow/definitions/" + id + "/publish");
        assertStatus(published, 200);
        assertEquals("WORKFLOW_PUBLISHED", published.jsonPath().getString("code"));
    }

    private UUID addRoleHolder(String roleCode, String employeeCode, String fullName) {
        UUID userId = UUID.randomUUID();
        CrmTestDirectoryStub.addRoleUser(roleCode, userId);
        CrmTestDirectoryStub.addEmployee(UUID.randomUUID(), userId, employeeCode, fullName,
                "ACTIVE", null, branchId, departmentId, null);
        return userId;
    }

    private String createTask(String definitionKey, UUID assignee, UUID initiator) {
        String instanceId = openInstance(definitionKey, assignee, initiator).toString();
        return pendingTaskId(instanceId);
    }

    private UUID openInstance(String definitionKey, UUID assignee, UUID initiator) {
        UUID[] holder = new UUID[1];
        withCaller(initiator, CrmRolePermissionMatrix.TENANT_ADMIN, () -> {
            tx.run(tenantId, () -> {
                Map<String, Object> context = new LinkedHashMap<>();
                context.put("business_key", "QA-ACTOR-" + UUID.randomUUID());
                context.put("role_users_" + TARGET_ROLE, List.of(assignee.toString()));
                holder[0] = workflowPort.openInstance(definitionKey, context,
                        "qa-820-" + UUID.randomUUID(), initiator);
                return null;
            });
        });
        return holder[0];
    }

    private String actionsUrl(String taskId) {
        return "/api/v1/workflow/tasks/" + taskId + "/actions";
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

    private long taskEventCount(String taskId) {
        return CrmTestDb.queryLong(
                "SELECT count(*) FROM plg_workflow_events WHERE tenant_id = ? AND task_id = ?",
                tenantId, UUID.fromString(taskId));
    }

    private static void assertFieldError(Response response, int status, String code, String field) {
        assertError(response, status, code);
        assertEquals(field, response.jsonPath().getString("errors[0].field"),
                response.asString());
        assertEquals(code, response.jsonPath().getString("errors[0].code"),
                response.asString());
    }

    private static void assertInboxIds(Response response, Set<String> expectedIds) {
        List<Map<String, Object>> items = assertList(response, "WORKFLOW_INBOX_SUCCESS");
        Set<String> actual = items.stream()
                .map(item -> String.valueOf(item.get("id")))
                .collect(Collectors.toSet());
        assertEquals(expectedIds, actual, response.asString());
    }

    @SuppressWarnings("unchecked")
    private static List<String> stringList(Object value) {
        if (value instanceof List<?> list) {
            return list.stream().map(String::valueOf).toList();
        }
        return List.of();
    }
}
