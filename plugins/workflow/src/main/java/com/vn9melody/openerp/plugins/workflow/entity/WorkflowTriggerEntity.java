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
 * Framework JPA entity for workflow/WorkflowTrigger (ADR-S21-004 1.3 §14.1.4 step 3).
 *
 * <p>Real {@code @Entity}/{@code @Table}/{@code @Column} mapping with fixed
 * compile-time column names and a Core-owned {@code @RegisterEntity} registry
 * record. The physical schema is selected by the Core persistence unit via
 * {@code SET LOCAL search_path = tenant_<id8>_<plugin>}; no table/column is
 * ever derived from a manifest string, request body or header.</p>
 */
@Entity
@Table(name = "plg_workflow_triggers")
@DynamicInsert
@DynamicUpdate
@RegisterEntity(
    entityName = "WorkflowTrigger",
    pluginId = "workflow",
    table = "plg_workflow_triggers",
    schemaPattern = "^tenant_[0-9a-f]{8}_workflow$",
    repositorySignature = "com.vn9melody.openerp.plugins.workflow.repository.WorkflowRepository",
    fields = {"tenant_id", "definition_id", "source_plugin", "entity", "event_type", "filter", "enabled", "created_at"},
    publicFields = {"tenant_id", "definition_id", "source_plugin", "entity", "event_type", "filter", "enabled", "created_at"}
)
public class WorkflowTriggerEntity {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;

    @Column(name = "tenant_id", nullable = false)
    public UUID tenantId;

    @Column(name = "definition_id", nullable = true)
    public UUID definitionId;

    @Column(name = "source_plugin", nullable = true)
    public String sourcePlugin;

    @Column(name = "entity", nullable = true)
    public String entity;

    @Column(name = "event_type", nullable = true)
    public String eventType;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "filter", columnDefinition = "jsonb", nullable = true)
    public String filter;

    @Column(name = "enabled", nullable = true)
    public Boolean enabled;

    @Column(name = "created_at", nullable = true)
    public Instant createdAt;

    public WorkflowTriggerEntity() {
    }

    public static WorkflowTriggerEntity from(Map<String, Object> row) {
        WorkflowTriggerEntity entity = new WorkflowTriggerEntity();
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

    public static final List<String> ALLOWED_FIELDS = List.of("tenant_id", "definition_id", "source_plugin", "entity", "event_type", "filter", "enabled", "created_at");
}
