package com.vn9melody.openerp.plugin.sdk.port;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * In-process workflow instance query port implemented by {@code workflow} and
 * consumed by document-template / attendance (Sprint 22 / ADR-S22-002 §2.5.2
 * X3, X6). Replaces {@code api_workflow_instance_v}. Tenant is always the
 * authenticated {@code TenantContext}.
 */
public interface WorkflowInstanceQueryPort {

    /**
     * Lists instances ordered by {@code created_at DESC}; any filter may be
     * null. {@code sourceRef} matches either the JSON {@code aggregate_id}
     * field or the textual {@code source_ref} value (legacy view semantics).
     */
    PageResult<WorkflowInstanceView> listInstances(UUID id, UUID definitionId, String sourceRef,
                                                   String status, int page, int size);

    /** Contract columns of {@code api_workflow_instance_v}. */
    record WorkflowInstanceView(UUID id, UUID definitionId, Integer definitionVersion,
                                String status, String outcome, String triggerType,
                                Object sourceRef, UUID initiatedBy, Instant createdAt,
                                Instant completedAt) {
        public Map<String, Object> toRow() {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", id);
            row.put("definition_id", definitionId);
            row.put("definition_version", definitionVersion);
            row.put("status", status);
            row.put("outcome", outcome);
            row.put("trigger_type", triggerType);
            row.put("source_ref", sourceRef);
            row.put("initiated_by", initiatedBy);
            row.put("created_at", createdAt);
            row.put("completed_at", completedAt);
            return row;
        }
    }
}
