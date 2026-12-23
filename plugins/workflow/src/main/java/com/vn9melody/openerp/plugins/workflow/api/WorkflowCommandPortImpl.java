package com.vn9melody.openerp.plugins.workflow.api;

import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import com.vn9melody.openerp.plugin.sdk.api.ErrorCode;
import com.vn9melody.openerp.plugin.sdk.api.ResponseKey;
import com.vn9melody.openerp.plugin.sdk.port.ModuleStatusPort;
import com.vn9melody.openerp.plugin.sdk.port.WorkflowCommandPort;
import com.vn9melody.openerp.plugin.sdk.runtime.TenantContext;
import com.vn9melody.openerp.plugins.workflow.model.WorkflowInstance;
import com.vn9melody.openerp.plugins.workflow.model.WorkflowTask;
import com.vn9melody.openerp.plugins.workflow.repository.WorkflowOperation;
import com.vn9melody.openerp.plugins.workflow.repository.WorkflowRepository;
import com.vn9melody.openerp.plugins.workflow.service.WorkflowEngineService;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Instance;
import jakarta.inject.Inject;
import java.util.ArrayList;
import java.util.LinkedHashMap;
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

    @Inject
    Instance<ModuleStatusPort> moduleStatus;

    @Override
    public UUID openInstance(String definitionKey, Map<String, Object> context,
                             String idempotencyKey, UUID initiatedBy) {
        requireTenant();
        requireActive();
        Map<String, Object> effectiveContext = context == null ? Map.of() : context;
        WorkflowInstance instance = engineService.open(definitionKey,
                effectiveContext, "API", idempotencyKey,
                sourceRefFrom(effectiveContext), initiatedBy);
        return instance.id();
    }

    @Override
    public WorkflowProgressView progress(UUID instanceId) {
        UUID tenant = requireTenant();
        requireActive();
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
        requireActive();
        engineService.act(taskId, actor, action, comment, targetStepNodeId, targetUserId);
    }

    /**
     * Builds the engine {@code source_ref} from the caller context: an explicit
     * {@code source_ref} map wins, otherwise the conventional
     * {@code business_key}/{@code aggregate_id} keys are promoted so the
     * {@code workflow.instance.completed} payload always carries the business
     * key (ADR-S14-002 §4).
     */
    private Map<String, Object> sourceRefFrom(Map<String, Object> context) {
        Map<String, Object> sourceRef = new LinkedHashMap<>();
        Object raw = context.get("source_ref");
        if (raw instanceof Map<?, ?> map) {
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                if (entry.getKey() != null && entry.getValue() != null) {
                    sourceRef.put(String.valueOf(entry.getKey()), entry.getValue());
                }
            }
        }
        if (sourceRef.isEmpty()) {
            for (String key : List.of("business_key", "businessKey", "aggregate_id")) {
                if (context.get(key) != null) {
                    sourceRef.put(key, context.get(key));
                }
            }
            if (context.get("entity_type") != null && context.get("entity_id") != null) {
                sourceRef.put("entity_type", context.get("entity_type"));
                sourceRef.put("entity_id", context.get("entity_id"));
            }
        }
        return sourceRef;
    }

    private void requireActive() {
        if (moduleStatus != null && !moduleStatus.isUnsatisfied()
                && !moduleStatus.get().isActive("workflow")) {
            throw new ApiException(403, ErrorCode.MODULE_DISABLED_FOR_TENANT,
                    "Module is disabled for this tenant.",
                    Map.of(ResponseKey.MODULE.getKey(), "workflow"));
        }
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
