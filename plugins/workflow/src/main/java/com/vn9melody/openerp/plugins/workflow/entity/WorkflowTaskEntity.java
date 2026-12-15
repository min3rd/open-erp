package com.vn9melody.openerp.plugins.workflow.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import org.hibernate.annotations.DynamicInsert;
import org.hibernate.annotations.DynamicUpdate;
import jakarta.persistence.Transient;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Framework JPA entity for workflow/WorkflowTask (ADR-S21-004 1.3 §14.1.4 step 3).
 *
 * <p>Real {@code @Entity}/{@code @Table}/{@code @Column} mapping with fixed
 * compile-time column names and a Core-owned {@code @RegisterEntity} registry
 * record. The physical schema is selected by the Core persistence unit via
 * {@code SET LOCAL search_path = tenant_<id8>_<plugin>}; no table/column is
 * ever derived from a manifest string, request body or header.</p>
 */
@Entity
@Table(name = "plg_workflow_tasks")
@DynamicInsert
@DynamicUpdate
@RegisterEntity(
    entityName = "WorkflowTask",
    pluginId = "workflow",
    table = "plg_workflow_tasks",
    schemaPattern = "^tenant_[0-9a-f]{8}_workflow$",
    repositorySignature = "com.vn9melody.openerp.plugins.workflow.repository.WorkflowRepository",
    fields = {"tenant_id", "instance_id", "node_id", "node_type", "status", "approval_mode", "vote_ratio", "assignees", "candidates", "claimed_by", "action_votes", "due_at", "remind_before_hours", "reminder_slots", "overdue_at", "created_at", "completed_at"},
    publicFields = {"tenant_id", "instance_id", "node_id", "node_type", "status", "approval_mode", "vote_ratio", "assignees", "candidates", "claimed_by", "action_votes", "due_at", "remind_before_hours", "reminder_slots", "overdue_at", "created_at", "completed_at"}
)
public class WorkflowTaskEntity {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;

    @Column(name = "tenant_id", nullable = false)
    public UUID tenantId;

    @Column(name = "instance_id", nullable = true)
    public UUID instanceId;

    @Column(name = "node_id", nullable = true)
    public String nodeId;

    @Column(name = "node_type", nullable = true)
    public String nodeType;

    @Column(name = "status", nullable = true)
    public String status;

    @Column(name = "approval_mode", nullable = true)
    public String approvalMode;

    @Column(name = "vote_ratio", nullable = true)
    public Double voteRatio;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "assignees", columnDefinition = "jsonb", nullable = true)
    public String assignees;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "candidates", columnDefinition = "jsonb", nullable = true)
    public String candidates;

    @Column(name = "claimed_by", nullable = true)
    public UUID claimedBy;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "action_votes", columnDefinition = "jsonb", nullable = true)
    public String actionVotes;

    @Column(name = "due_at", nullable = true)
    public Instant dueAt;

    @Column(name = "remind_before_hours", nullable = true)
    public Integer remindBeforeHours;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "reminder_slots", columnDefinition = "jsonb", nullable = true)
    public String reminderSlots;

    @Column(name = "overdue_at", nullable = true)
    public Instant overdueAt;

    @Column(name = "created_at", nullable = true)
    public Instant createdAt;

    @Column(name = "completed_at", nullable = true)
    public Instant completedAt;

    public WorkflowTaskEntity() {
    }

    public static WorkflowTaskEntity from(Map<String, Object> row) {
        WorkflowTaskEntity entity = new WorkflowTaskEntity();
        if (row == null) {
            return entity;
        }
        Object rawId = row.get("id");
        if (rawId != null) {
            entity.id = rawId instanceof UUID uuid ? uuid : UUID.fromString(String.valueOf(rawId));
        }
        Object rawTenant = row.get("tenant_id");
        if (rawTenant != null) {
            entity.tenantId = rawTenant instanceof UUID u ? u : UUID.fromString(String.valueOf(rawTenant));
        }
        for (String field : ALLOWED_FIELDS) {
            if (row.containsKey(field)) {
                entity.fields.put(field, row.get(field));
            }
        }
        return entity;
    }

    /** Snake_case column map for the tolerant service row readers. */
    public Map<String, Object> toRowMap() {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("id", id);
        row.put("tenant_id", tenantId);
        for (String field : ALLOWED_FIELDS) {
            if (!"tenant_id".equals(field) && fields.containsKey(field)) {
                row.put(field, fields.get(field));
            }
        }
        return row;
    }

    @Transient
    public final Map<String, Object> fields = new LinkedHashMap<>();

    public static final List<String> ALLOWED_FIELDS = List.of("tenant_id", "instance_id", "node_id", "node_type", "status", "approval_mode", "vote_ratio", "assignees", "candidates", "claimed_by", "action_votes", "due_at", "remind_before_hours", "reminder_slots", "overdue_at", "created_at", "completed_at");
}
