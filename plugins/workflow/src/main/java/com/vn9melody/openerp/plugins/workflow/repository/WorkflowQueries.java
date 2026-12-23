package com.vn9melody.openerp.plugins.workflow.repository;

import com.vn9melody.openerp.plugins.workflow.entity.WorkflowDefinitionEntity;
import com.vn9melody.openerp.plugins.workflow.entity.WorkflowEventEntity;
import com.vn9melody.openerp.plugins.workflow.entity.WorkflowInstanceEntity;
import com.vn9melody.openerp.plugins.workflow.entity.WorkflowTaskEntity;
import com.vn9melody.openerp.plugins.workflow.entity.WorkflowTriggerEntity;
import com.vn9melody.openerp.plugins.workflow.entity.WorkflowWebhookEndpointEntity;
import com.vn9melody.openerp.plugins.workflow.repository.TypedStore.Predicates;
import com.vn9melody.openerp.plugins.workflow.repository.TypedStore.Read;
import com.vn9melody.openerp.plugins.workflow.repository.TypedStore.Write;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Typed JPQL/entity operation catalogue for the workflow plugin. */
final class WorkflowQueries {

    private WorkflowQueries() {
    }

    static boolean isWrite(WorkflowOperation operation) {
        return switch (operation) {
            case DEFINITION_INSERT, DEFINITION_PUBLISH, INSTANCE_INSERT, INSTANCE_COMPLETE,
                 TASK_INSERT, TASK_UPDATE, EVENT_INSERT, TRIGGER_INSERT, TRIGGER_DELETE,
                 WEBHOOK_INSERT, WEBHOOK_ROTATE -> true;
            default -> false;
        };
    }

    static Read read(WorkflowOperation operation, Map<String, ?> params, UUID tenantId) {
        Predicates tenant = new Predicates().tenant(tenantId);
        return switch (operation) {
            case DEFINITION_LIST -> paged(WorkflowDefinitionEntity.class, tenant,
                    "e.createdAt DESC", params, 100, 100);
            case DEFINITION_GET -> paged(WorkflowDefinitionEntity.class,
                    tenant.eq("id", "id", TypedStore.uuidOrNull(params.get("id"))),
                    "e.id ASC", params, 20, 1);
            case DEFINITION_LATEST -> paged(WorkflowDefinitionEntity.class,
                    tenant.eq("key", "key", params.get("key"))
                            .eq("status", "status", params.get("status")),
                    "e.version DESC", params, 20, 1);
            case INSTANCE_GET -> paged(WorkflowInstanceEntity.class,
                    tenant.eq("id", "id", TypedStore.uuidOrNull(params.get("id"))),
                    "e.id ASC", params, 20, 1);
            case INSTANCE_BY_IDEM -> paged(WorkflowInstanceEntity.class,
                    tenant.eq("idempotencyKey", "idempotencyKey", params.get("idempotency_key")),
                    "e.id ASC", params, 20, 1);
            case INSTANCE_LIST -> paged(WorkflowInstanceEntity.class, tenant,
                    "e.createdAt DESC", params, 100, 100);
            case TASK_GET -> paged(WorkflowTaskEntity.class,
                    tenant.eq("id", "id", TypedStore.uuidOrNull(params.get("id"))),
                    "e.id ASC", params, 20, 1);
            case TASK_INBOX -> taskInbox(params, tenantId);
            case TASK_LIST_BY_INSTANCE -> paged(WorkflowTaskEntity.class,
                    tenant.eq("instanceId", "instanceId", TypedStore.uuidOrNull(params.get("instance_id"))),
                    "e.createdAt ASC", params, 200, 200);
            case EVENT_LIST_BY_INSTANCE -> paged(WorkflowEventEntity.class,
                    tenant.eq("instanceId", "instanceId", TypedStore.uuidOrNull(params.get("instance_id"))),
                    "e.createdAt ASC", params, 500, 500);
            case TRIGGER_LIST -> paged(WorkflowTriggerEntity.class,
                    tenant.eq("enabled", "enabled", params.get("enabled")),
                    "e.id ASC", params, 200, 200);
            case WEBHOOK_GET_BY_PATH -> paged(WorkflowWebhookEndpointEntity.class,
                    tenant.eq("pathToken", "pathToken", params.get("path_token")),
                    "e.id ASC", params, 20, 1);
            case WEBHOOK_LIST -> paged(WorkflowWebhookEndpointEntity.class, tenant,
                    "e.createdAt DESC", params, 100, 100);
            default -> throw new IllegalArgumentException("Not a read operation: " + operation);
        };
    }

    static Write write(WorkflowOperation operation, Map<String, ?> params, UUID tenantId) {
        return switch (operation) {
            case DEFINITION_INSERT -> insert(WorkflowDefinitionEntity.class, tenantId, params,
                    List.of("key", "version", "status", "document", "created_by"),
                    List.of("key", "version", "document"),
                    List.of("key", "version", "status", "created_at"));
            case DEFINITION_PUBLISH -> update(WorkflowDefinitionEntity.class, tenantId, params,
                    List.of("status", "published_at"), List.of("id"),
                    List.of("key", "version", "status", "published_at"), TypedStore.expected(params));
            case INSTANCE_INSERT -> insert(WorkflowInstanceEntity.class, tenantId, params,
                    List.of("definition_id", "definition_version", "status", "trigger_type", "source_ref",
                            "context", "idempotency_key", "initiated_by"),
                    List.of("definition_id", "definition_version", "trigger_type", "idempotency_key"),
                    List.of("definition_id", "definition_version", "status", "created_at"));
            case INSTANCE_COMPLETE -> update(WorkflowInstanceEntity.class, tenantId, params,
                    List.of("status", "outcome", "completed_at"), List.of("id"),
                    List.of("status", "outcome", "completed_at"), Map.of());
            case TASK_INSERT -> insert(WorkflowTaskEntity.class, tenantId, params,
                    List.of("instance_id", "node_id", "node_type", "status", "approval_mode", "vote_ratio",
                            "assignees", "candidates", "action_votes", "reminder_slots",
                            "due_at", "remind_before_hours"),
                    List.of("instance_id", "node_id", "node_type", "assignees", "candidates"),
                    List.of("instance_id", "node_id", "status", "approval_mode", "due_at", "created_at"));
            case TASK_UPDATE -> update(WorkflowTaskEntity.class, tenantId, params,
                    List.of("status", "claimed_by", "action_votes", "assignees", "overdue_at",
                            "reminder_slots", "completed_at"), List.of("id"),
                    List.of("instance_id", "node_id", "status", "claimed_by", "completed_at"), Map.of());
            case EVENT_INSERT -> insert(WorkflowEventEntity.class, tenantId, params,
                    List.of("instance_id", "task_id", "event", "actor_user_id", "payload"),
                    List.of("instance_id", "event"),
                    List.of("instance_id", "event", "created_at"));
            case TRIGGER_INSERT -> insert(WorkflowTriggerEntity.class, tenantId, params,
                    List.of("definition_id", "source_plugin", "entity", "event_type", "filter", "enabled"),
                    List.of("definition_id", "source_plugin", "entity", "event_type"),
                    List.of("definition_id", "source_plugin", "entity", "event_type", "created_at"));
            case TRIGGER_DELETE -> delete(WorkflowTriggerEntity.class, tenantId, params,
                    List.of("id"), List.of("id"));
            case WEBHOOK_INSERT -> insert(WorkflowWebhookEndpointEntity.class, tenantId, params,
                    List.of("name", "path_token", "secret_hash", "enabled"),
                    List.of("name", "path_token", "secret_hash"),
                    List.of("name", "path_token", "created_at"));
            case WEBHOOK_ROTATE -> update(WorkflowWebhookEndpointEntity.class, tenantId, params,
                    List.of("secret_hash", "rotated_at"), List.of("id"),
                    List.of("id", "rotated_at"), Map.of());
            default -> throw new IllegalArgumentException("Not a write operation: " + operation);
        };
    }

    private static Read taskInbox(Map<String, ?> params, UUID tenantId) {
        Object raw = TypedStore.require(params, "statuses");
        List<String> statuses = new ArrayList<>();
        if (raw instanceof Collection<?> items) {
            for (Object item : items) {
                if (item != null) {
                    statuses.add(String.valueOf(item));
                }
            }
        } else if (raw != null) {
            statuses.add(String.valueOf(raw));
        }
        Predicates where = new Predicates().tenant(tenantId);
        if (statuses.isEmpty()) {
            where.raw("1 = 0", Map.of());
        } else {
            where.raw("e.status IN :statuses", Map.of("statuses", statuses));
        }
        return paged(WorkflowTaskEntity.class, where, "e.dueAt ASC", params, 100, 100);
    }

    private static Read paged(Class<?> type, Predicates where, String order,
                              Map<String, ?> params, int defaultSize, int maxSize) {
        return TypedStore.read(type, where, order, params, defaultSize, maxSize);
    }

    private static Write insert(Class<?> type, UUID tenantId, Map<String, ?> params,
                                List<String> fields, List<String> required, List<String> returning) {
        Map<String, Object> effective = new LinkedHashMap<>(params);
        if (effective.get("aggregate_id") != null && fields.contains("id")) {
            effective.put("id", effective.get("aggregate_id"));
        }
        return new Write(type, Write.Kind.INSERT, tenantId,
                TypedStore.values(effective, fields, required), Map.of(), Map.of(), returning);
    }

    private static Write update(Class<?> type, UUID tenantId, Map<String, ?> params,
                                List<String> fields, List<String> whereKeys, List<String> returning,
                                Map<String, Object> expected) {
        Map<String, Object> values = TypedStore.values(params, fields, List.of());
        if (values.isEmpty()) {
            throw new IllegalArgumentException("Update has no typed values");
        }
        return new Write(type, Write.Kind.UPDATE, tenantId, values,
                TypedStore.where(tenantId, params, whereKeys), expected, returning);
    }

    private static Write delete(Class<?> type, UUID tenantId, Map<String, ?> params,
                                List<String> whereKeys, List<String> returning) {
        return new Write(type, Write.Kind.DELETE, tenantId, Map.of(),
                TypedStore.where(tenantId, params, whereKeys), Map.of(), returning);
    }
}
