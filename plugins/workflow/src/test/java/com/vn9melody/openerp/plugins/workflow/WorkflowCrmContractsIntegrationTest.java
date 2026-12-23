package com.vn9melody.openerp.plugins.workflow;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import com.vn9melody.openerp.plugin.sdk.port.WorkflowCommandPort;
import com.vn9melody.openerp.plugin.sdk.port.WorkflowCommandPort.WorkflowProgressView;
import com.vn9melody.openerp.plugin.sdk.port.WorkflowCommandPort.WorkflowTaskView;
import com.vn9melody.openerp.plugins.workflow.api.WorkflowCrmDefinitions;
import com.vn9melody.openerp.plugins.workflow.service.WorkflowCrmDefinitionSeeder;
import com.vn9melody.openerp.plugins.workflow.service.WorkflowDefinitionService;
import com.vn9melody.openerp.plugins.workflow.service.WorkflowOpsService;
import com.vn9melody.openerp.plugins.workflow.support.TestModuleStatusPort;
import com.vn9melody.openerp.plugins.workflow.support.TestTenantSupport;
import com.vn9melody.openerp.plugins.workflow.support.WorkflowTestEnv;
import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * TASK-807 integration tests for the workflow CRM contracts
 * (ADR-S14-002 1.1 §4) on real PostgreSQL 16 + Redis: 8 CRM definition keys
 * seeded per tenant, open/approve/reject through {@link WorkflowCommandPort},
 * {@code workflow.instance.completed} payload (outcome/status/business_key),
 * missing/unpublished definition errors, module-disabled fail-closed and
 * rollback.
 */
@QuarkusTest
@QuarkusTestResource(WorkflowTestEnv.class)
class WorkflowCrmContractsIntegrationTest {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    @Inject
    WorkflowCommandPort port;

    @Inject
    WorkflowOpsService ops;

    @Inject
    WorkflowCrmDefinitionSeeder seeder;

    @Inject
    WorkflowDefinitionService definitions;

    @Inject
    TestTenantSupport support;

    @AfterEach
    void resetModuleStatus() {
        TestModuleStatusPort.enableAll();
    }

    @Test
    @DisplayName("bootstrapTenant seeds all 8 CRM definitions as PUBLISHED once per tenant (idempotent)")
    void bootstrapSeedsEightCrmDefinitionsIdempotently() {
        UUID tenantId = UUID.randomUUID();
        UUID actor = UUID.randomUUID();

        Map<String, Object> result = support.inTenant(tenantId, actor, () -> ops.bootstrapTenant());
        assertEquals(WorkflowCrmDefinitions.ALL_KEYS, result.get("crm_definition_keys"));
        assertEquals(8, ((List<?>) result.get("crm_definition_keys")).size());

        assertEquals(8L, support.count(
                "SELECT count(*) FROM plg_workflow_definitions "
                        + "WHERE tenant_id = ? AND key LIKE 'crm.%' AND status = 'PUBLISHED'", tenantId));
        for (String key : WorkflowCrmDefinitions.ALL_KEYS) {
            assertEquals(1L, support.count(
                    "SELECT count(*) FROM plg_workflow_definitions "
                            + "WHERE tenant_id = ? AND key = ? AND status = 'PUBLISHED' AND version = 1",
                    tenantId, key), key);
            String document = support.stringValue(
                    "SELECT document::text FROM plg_workflow_definitions "
                            + "WHERE tenant_id = ? AND key = ? AND status = 'PUBLISHED'",
                    tenantId, key);
            assertTrue(document.contains("\"type\":\"APPROVAL\"") || document.contains("\"type\": \"APPROVAL\""),
                    key);
            assertTrue(document.contains(WorkflowCrmDefinitions.APPROVER_ROLES.get(key)), key);
        }
        assertEquals(1L, support.count(
                "SELECT count(*) FROM plg_workflow_definitions "
                        + "WHERE tenant_id = ? AND key = 'employee-profile-change' AND status = 'PUBLISHED'",
                tenantId));

        List<String> secondRun = support.inTenant(tenantId, actor, () -> seeder.ensureForCurrentTenant());
        assertTrue(secondRun.isEmpty(), "second seed run must be a no-op");
        assertEquals(8L, support.count(
                "SELECT count(*) FROM plg_workflow_definitions "
                        + "WHERE tenant_id = ? AND key LIKE 'crm.%' AND status = 'PUBLISHED'", tenantId));
    }

    @Test
    @DisplayName("all 8 CRM definitions can open instances and resolve role assignees")
    void allEightDefinitionsOpenInstances() {
        UUID tenantId = UUID.randomUUID();
        UUID initiator = UUID.randomUUID();
        UUID approver = UUID.randomUUID();
        int[] opened = new int[1];

        support.inTenant(tenantId, initiator, () -> {
            ops.bootstrapTenant();
            for (String key : WorkflowCrmDefinitions.ALL_KEYS) {
                String role = WorkflowCrmDefinitions.APPROVER_ROLES.get(key);
                Map<String, Object> context = context("BK-" + key, role, approver);
                UUID instanceId = port.openInstance(key, context, "open-" + key + "-" + tenantId, initiator);
                assertNotNull(instanceId);
                WorkflowProgressView progress = port.progress(instanceId);
                assertEquals("RUNNING", progress.status(), key);
                assertEquals(1, progress.tasks().size(), key);
                WorkflowTaskView task = progress.tasks().get(0);
                assertEquals("approve", task.nodeId(), key);
                assertEquals("PENDING", task.status(), key);
                assertTrue(task.assignees().contains(approver.toString()), key);
                opened[0]++;
            }
            return null;
        });
        assertEquals(8, opened[0]);
        assertEquals(8L, support.count(
                "SELECT count(*) FROM plg_workflow_instances WHERE tenant_id = ?", tenantId));
    }

    @Test
    @DisplayName("open is idempotent by idempotencyKey")
    void openIsIdempotentByIdempotencyKey() {
        UUID tenantId = UUID.randomUUID();
        UUID initiator = UUID.randomUUID();
        UUID approver = UUID.randomUUID();
        String idem = "idem-" + UUID.randomUUID();

        UUID[] ids = new UUID[2];
        support.inTenant(tenantId, initiator, () -> {
            ops.bootstrapTenant();
            Map<String, Object> context = context("BK-IDEM", "SALES_MANAGER", approver);
            ids[0] = port.openInstance("crm.discount_approval", context, idem, initiator);
            ids[1] = port.openInstance("crm.discount_approval", context, idem, initiator);
            return null;
        });
        assertEquals(ids[0], ids[1]);
        assertEquals(1L, support.count(
                "SELECT count(*) FROM plg_workflow_instances WHERE tenant_id = ?", tenantId));
    }

    @Test
    @DisplayName("approve completes the instance and publishes workflow.instance.completed with business_key")
    void approvePublishesCompletedCallback() throws Exception {
        UUID tenantId = UUID.randomUUID();
        UUID initiator = UUID.randomUUID();
        UUID approver = UUID.randomUUID();
        UUID instanceId = support.inTenant(tenantId, initiator, () -> {
            ops.bootstrapTenant();
            UUID id = port.openInstance("crm.discount_approval",
                    context("CRM-QUO-1001", "SALES_MANAGER", approver),
                    "approve-" + tenantId, initiator);
            WorkflowTaskView task = port.progress(id).tasks().get(0);
            port.act(UUID.fromString(task.taskId()), approver, "APPROVE", "approved", null, null);
            WorkflowProgressView done = port.progress(id);
            assertEquals("COMPLETED", done.status());
            assertEquals("APPROVED", done.outcome());
            return id;
        });

        assertEquals(1L, support.count(
                "SELECT count(*) FROM module_outbox_events "
                        + "WHERE tenant_id = ? AND event_type = 'workflow.instance.completed'", tenantId));
        JsonNode payload = MAPPER.readTree(support.stringValue(
                "SELECT payload::text FROM module_outbox_events "
                        + "WHERE tenant_id = ? AND event_type = 'workflow.instance.completed'", tenantId));
        assertEquals(instanceId.toString(), payload.path("instance_id").asText());
        assertEquals("APPROVED", payload.path("outcome").asText());
        assertEquals("COMPLETED", payload.path("status").asText());
        assertEquals("crm.discount_approval", payload.path("definition_key").asText());
        assertEquals("CRM-QUO-1001", payload.path("business_key").asText());
        assertEquals("CRM-QUO-1001", payload.path("source_ref").path("business_key").asText());
        assertFalse(payload.path("variables").path("request_id").asText("").isBlank());
    }

    @Test
    @DisplayName("reject completes the instance with REJECTED outcome and business_key callback")
    void rejectPublishesCompletedCallback() throws Exception {
        UUID tenantId = UUID.randomUUID();
        UUID initiator = UUID.randomUUID();
        UUID approver = UUID.randomUUID();
        UUID instanceId = support.inTenant(tenantId, initiator, () -> {
            ops.bootstrapTenant();
            UUID id = port.openInstance("crm.contract_approval",
                    context("HD-2026-77", "CFO", approver),
                    "reject-" + tenantId, initiator);
            WorkflowTaskView task = port.progress(id).tasks().get(0);
            port.act(UUID.fromString(task.taskId()), approver, "REJECT", "missing appendix", null, null);
            WorkflowProgressView done = port.progress(id);
            assertEquals("COMPLETED", done.status());
            assertEquals("REJECTED", done.outcome());
            return id;
        });

        JsonNode payload = MAPPER.readTree(support.stringValue(
                "SELECT payload::text FROM module_outbox_events "
                        + "WHERE tenant_id = ? AND event_type = 'workflow.instance.completed'", tenantId));
        assertEquals(instanceId.toString(), payload.path("instance_id").asText());
        assertEquals("REJECTED", payload.path("outcome").asText());
        assertEquals("COMPLETED", payload.path("status").asText());
        assertEquals("crm.contract_approval", payload.path("definition_key").asText());
        assertEquals("HD-2026-77", payload.path("business_key").asText());
        assertEquals("missing appendix", payload.path("comment").asText());
    }

    @Test
    @DisplayName("missing definition returns 404 WORKFLOW_DEFINITION_NOT_FOUND; unpublished returns WORKFLOW_NOT_PUBLISHED")
    void missingOrUnpublishedDefinitionReturnsClearErrors() {
        UUID tenantId = UUID.randomUUID();
        UUID initiator = UUID.randomUUID();

        ApiException missing = assertThrows(ApiException.class, () -> support.inTenant(tenantId, initiator,
                () -> port.openInstance("crm.not_configured", Map.of(), "missing-" + tenantId, initiator)));
        assertEquals(404, missing.getStatusCode());
        assertEquals("WORKFLOW_DEFINITION_NOT_FOUND", missing.getCode());
        assertEquals("crm.not_configured", missing.getParams().get("definition_key"));

        ApiException unpublished = assertThrows(ApiException.class, () -> support.inTenant(tenantId, initiator, () -> {
            definitions.create("crm.draft_only", WorkflowCrmDefinitions.documentFor("crm.discount_approval"));
            return port.openInstance("crm.draft_only", Map.of(), "draft-" + tenantId, initiator);
        }));
        assertEquals(404, unpublished.getStatusCode());
        assertEquals("WORKFLOW_NOT_PUBLISHED", unpublished.getCode());
        assertEquals("crm.draft_only", unpublished.getParams().get("definition_key"));
    }

    @Test
    @DisplayName("module disabled: open/progress/act fail closed with 403 MODULE_DISABLED_FOR_TENANT")
    void moduleDisabledFailsClosed() {
        UUID tenantId = UUID.randomUUID();
        UUID initiator = UUID.randomUUID();
        UUID approver = UUID.randomUUID();
        UUID[] instanceAndTask = new UUID[2];
        support.inTenant(tenantId, initiator, () -> {
            ops.bootstrapTenant();
            UUID instanceId = port.openInstance("crm.rma_approval",
                    context("RMA-9", "BRANCH_MANAGER", approver), "disabled-" + tenantId, initiator);
            instanceAndTask[0] = instanceId;
            instanceAndTask[1] = UUID.fromString(port.progress(instanceId).tasks().get(0).taskId());
            return null;
        });

        TestModuleStatusPort.disable("workflow");
        try {
            ApiException openError = assertThrows(ApiException.class, () -> support.inTenant(tenantId, initiator,
                    () -> port.openInstance("crm.rma_approval", Map.of(), "disabled2-" + tenantId, initiator)));
            assertEquals(403, openError.getStatusCode());
            assertEquals("MODULE_DISABLED_FOR_TENANT", openError.getCode());
            assertEquals("workflow", openError.getParams().get("module"));

            ApiException progressError = assertThrows(ApiException.class,
                    () -> support.inTenant(tenantId, initiator, () -> port.progress(instanceAndTask[0])));
            assertEquals(403, progressError.getStatusCode());
            assertEquals("MODULE_DISABLED_FOR_TENANT", progressError.getCode());
            assertEquals("workflow", progressError.getParams().get("module"));

            ApiException actError = assertThrows(ApiException.class,
                    () -> support.inTenant(tenantId, approver, () -> {
                        port.act(instanceAndTask[1], approver, "APPROVE", "ok", null, null);
                        return null;
                    }));
            assertEquals(403, actError.getStatusCode());
            assertEquals("MODULE_DISABLED_FOR_TENANT", actError.getCode());
            assertEquals("workflow", actError.getParams().get("module"));
        } finally {
            TestModuleStatusPort.enableAll();
        }
        assertEquals(0L, support.count(
                "SELECT count(*) FROM module_outbox_events WHERE tenant_id = ?", tenantId));
    }

    @Test
    @DisplayName("rollback of approval leaves instance RUNNING and publishes no completion event")
    void rollbackApprovalLeavesNoEvent() {
        UUID tenantId = UUID.randomUUID();
        UUID initiator = UUID.randomUUID();
        UUID approver = UUID.randomUUID();
        UUID[] ids = new UUID[2];
        support.inTenant(tenantId, initiator, () -> {
            ops.bootstrapTenant();
            UUID instanceId = port.openInstance("crm.credit_limit_change",
                    context("KH-01", "CFO", approver), "rollback-" + tenantId, initiator);
            ids[0] = instanceId;
            ids[1] = UUID.fromString(port.progress(instanceId).tasks().get(0).taskId());
            return null;
        });

        support.inTenantRollback(tenantId, approver, () ->
                port.act(ids[1], approver, "APPROVE", "ok", null, null));

        assertEquals("RUNNING", support.stringValue(
                "SELECT status FROM plg_workflow_instances WHERE tenant_id = ? AND id = ?",
                tenantId, ids[0]));
        assertEquals(0L, support.count(
                "SELECT count(*) FROM module_outbox_events "
                        + "WHERE tenant_id = ? AND event_type = 'workflow.instance.completed'", tenantId));
    }

    private static Map<String, Object> context(String businessKey, String role, UUID approver) {
        Map<String, Object> context = new LinkedHashMap<>();
        context.put("business_key", businessKey);
        context.put("entity_type", "CRM_TEST");
        context.put("entity_id", UUID.randomUUID().toString());
        context.put("role_users_" + role, List.of(approver.toString()));
        return context;
    }
}
