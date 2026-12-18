package com.vn9melody.openerp.plugins.employee.service;

import com.vn9melody.openerp.plugin.sdk.port.IamDirectoryPort;
import com.vn9melody.openerp.plugin.sdk.port.WorkflowCommandPort;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Instance;
import jakarta.inject.Inject;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.jboss.logging.Logger;

/**
 * Workflow delegation via the in-process workflow port (Sprint 22 /
 * ADR-S22-002 §2.5.1 X8). Replaces the former workflow command/query and
 * tenant-admin gRPC clients; calls run in the same JVM and transaction as the
 * employee request.
 */
@ApplicationScoped
public class WorkflowApprovalClient {

    private static final Logger LOG = Logger.getLogger(WorkflowApprovalClient.class);

    @Inject
    Instance<WorkflowCommandPort> workflow;

    @Inject
    Instance<IamDirectoryPort> directory;

    public record Progress(WorkflowInstanceView instance, List<TaskView> tasks) {}
    public record WorkflowInstanceView(String id, String status, String outcome) {}
    public record TaskView(String id, String nodeId, String status, String approvalMode,
                           List<String> assignees, List<String> candidates,
                           List<Map<String, Object>> actionVotes) {}

    public UUID openInstance(UUID initiatedBy, Map<String, Object> context,
            String idempotencyKey, Map<String, Object> sourceRef) {
        if (workflow == null || workflow.isUnsatisfied()) {
            throw new IllegalStateException("WORKFLOW_INSTANCE_UNAVAILABLE");
        }
        try {
            UUID instanceId = workflow.get().openInstance("employee-profile-change",
                    context == null ? Map.of() : context, idempotencyKey, initiatedBy);
            if (instanceId == null) {
                throw new IllegalStateException("WORKFLOW_INSTANCE_UNAVAILABLE");
            }
            return instanceId;
        } catch (IllegalStateException e) {
            throw e;
        } catch (RuntimeException e) {
            LOG.warnf("Workflow instance opening failed: %s", e.getMessage());
            throw new IllegalStateException("WORKFLOW_INSTANCE_UNAVAILABLE", e);
        }
    }

    public Progress progress(UUID instanceId) {
        if (workflow == null || workflow.isUnsatisfied()) {
            throw new IllegalStateException("WORKFLOW_INSTANCE_UNAVAILABLE");
        }
        WorkflowCommandPort.WorkflowProgressView snapshot;
        try {
            snapshot = workflow.get().progress(instanceId);
        } catch (RuntimeException e) {
            throw new IllegalStateException("WORKFLOW_INSTANCE_UNAVAILABLE", e);
        }
        if (snapshot == null) {
            throw new IllegalStateException("WORKFLOW_INSTANCE_UNAVAILABLE");
        }
        List<TaskView> tasks = new ArrayList<>();
        for (WorkflowCommandPort.WorkflowTaskView task : snapshot.tasks()) {
            tasks.add(new TaskView(
                    task.taskId(),
                    task.nodeId(),
                    task.status(),
                    task.approvalMode() == null ? "ANY_ONE" : task.approvalMode(),
                    task.assignees() == null ? List.of() : task.assignees(),
                    task.candidates() == null ? List.of() : task.candidates(),
                    task.actionVotes() == null ? List.of() : task.actionVotes()));
        }
        return new Progress(new WorkflowInstanceView(snapshot.instanceId(),
                snapshot.status(), snapshot.outcome()), tasks);
    }

    public void act(UUID taskId, UUID actor, String action, String comment,
            String targetStepNodeId, UUID targetUserId) {
        if (workflow == null || workflow.isUnsatisfied()) {
            throw new IllegalStateException("WORKFLOW_INSTANCE_UNAVAILABLE");
        }
        workflow.get().act(taskId, actor, action, comment, targetStepNodeId, targetUserId);
    }

    public List<String> tenantAdmins() {
        if (directory == null || directory.isUnsatisfied()) {
            LOG.warn("Cannot resolve tenant admins: directory port unavailable");
            return List.of();
        }
        try {
            List<String> admins = directory.get().listTenantAdmins();
            return admins == null ? List.of() : List.copyOf(admins);
        } catch (RuntimeException e) {
            LOG.warnf("Cannot resolve tenant admins: %s", e.getMessage());
            return List.of();
        }
    }
}
