package com.vn9melody.openerp.plugin.sdk.port;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * In-process workflow port implemented by the {@code workflow} module and
 * consumed by other modules (Sprint 22 / ADR-S22-002 §2.5.1 X8; replaces the
 * workflow gRPC command/query services). Tenant comes from the authenticated
 * {@code TenantContext}.
 */
public interface WorkflowCommandPort {

    UUID openInstance(String definitionKey, Map<String, Object> context,
                      String idempotencyKey, UUID initiatedBy);

    WorkflowProgressView progress(UUID instanceId);

    void act(UUID taskId, UUID actor, String action, String comment,
             String targetStepNodeId, UUID targetUserId);

    record WorkflowProgressView(String instanceId, String status, String outcome,
                                List<WorkflowTaskView> tasks) {
    }

    record WorkflowTaskView(String taskId, String nodeId, String status, String approvalMode,
                            List<String> assignees, List<String> candidates,
                            List<Map<String, Object>> actionVotes) {
    }
}
