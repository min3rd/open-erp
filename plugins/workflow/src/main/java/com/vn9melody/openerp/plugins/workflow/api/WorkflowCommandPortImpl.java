package com.vn9melody.openerp.plugins.workflow.api;

import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import com.vn9melody.openerp.plugin.sdk.port.WorkflowCommandPort;
import com.vn9melody.openerp.plugin.sdk.runtime.TenantContext;
import com.vn9melody.openerp.plugins.workflow.model.WorkflowInstance;
import com.vn9melody.openerp.plugins.workflow.model.WorkflowTask;
import com.vn9melody.openerp.plugins.workflow.repository.WorkflowOperation;
import com.vn9melody.openerp.plugins.workflow.repository.WorkflowRepository;
import com.vn9melody.openerp.plugins.workflow.service.WorkflowEngineService;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * In-process implementation of {@link WorkflowCommandPort} (Sprint 22 / W3).
 * Replaces the former workflow gRPC command/query services: callers in the same
 * JVM invoke the engine directly in the current JTA transaction and tenant GUC
 * context.
 */
@ApplicationScoped
public class WorkflowCommandPortImpl implements WorkflowCommandPort {

    @Inject
    WorkflowEngineService engineService;

    @Inject
    WorkflowRepository repository;

    @Inject
    TenantContext context;

    @Override
    public UUID openInstance(String definitionKey, Map<String, Object> context,
                             String idempotencyKey, UUID initiatedBy) {
        requireTenant();
        WorkflowInstance instance = engineService.open(definitionKey,
                context == null ? Map.of() : context, "API", idempotencyKey,
                Map.of(), initiatedBy);
        return instance.id();
    }

    @Override
    public WorkflowProgressView progress(UUID instanceId) {
        UUID tenant = requireTenant();
        List<Map<String, Object>> instances = repository.query(WorkflowOperation.INSTANCE_GET,
                Map.of("id", instanceId), tenant).rows();
        if (instances.isEmpty()) {
            throw new IllegalStateException("WORKFLOW_INSTANCE_UNAVAILABLE");
        }
        WorkflowInstance instance = WorkflowInstance.from(instances.get(0));
        List<WorkflowTaskView> tasks = new ArrayList<>();
        for (Map<String, Object> row : repository.query(WorkflowOperation.TASK_LIST_BY_INSTANCE,
                Map.of("instance_id", instanceId), tenant).rows()) {
            WorkflowTask task = WorkflowTask.from(row);
            tasks.add(new WorkflowTaskView(
                    String.valueOf(task.id()),
                    task.nodeId(),
                    task.status(),
                    task.approvalMode() == null ? "ANY_ONE" : task.approvalMode(),
                    task.assignees() == null ? List.of() : task.assignees(),
                    task.candidates() == null ? List.of() : task.candidates(),
                    task.actionVotes() == null ? List.of() : task.actionVotes()));
        }
        return new WorkflowProgressView(String.valueOf(instance.id()), instance.status(),
                instance.outcome(), tasks);
    }

    @Override
    public void act(UUID taskId, UUID actor, String action, String comment,
                    String targetStepNodeId, UUID targetUserId) {
        requireTenant();
        engineService.act(taskId, actor, action, comment, targetStepNodeId, targetUserId);
    }

    private UUID requireTenant() {
        UUID tenantId = context == null ? null : context.tenantId();
        if (tenantId == null) {
            throw new ApiException(401, "TENANT_CONTEXT_REQUIRED",
                    "Tenant context is required", Map.of());
        }
        return tenantId;
    }
}
