package com.vn9melody.openerp.plugins.crm.entity;

import com.fasterxml.jackson.databind.JsonNode;
import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.Immutable;
import java.lang.String;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** CRM entity CrmFieldDiff -> crm_field_diffs. Registered in Entity Registry (moduleKey="crm"). */
@Entity
@Immutable
@Table(name = "crm_field_diffs")
@RegisterEntity(
    entityName = "CrmFieldDiff",
    moduleKey = "crm",
    table = "crm_field_diffs",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.crm.repository.CrmFieldDiffRepository",
    fields = {"id", "tenantId", "entityType", "entityId", "fieldName", "oldValue", "newValue", "reason", "changedBy", "changedAt", "workflowInstanceId", "sourceEventId"}
)
public class CrmFieldDiff {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "entity_type")
    public String entityType;
    @Column(name = "entity_id")
    public UUID entityId;
    @Column(name = "field_name")
    public String fieldName;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "old_value")
    public JsonNode oldValue;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "new_value")
    public JsonNode newValue;
    @Column(name = "reason")
    public String reason;
    @Column(name = "changed_by")
    public UUID changedBy;
    @Column(name = "changed_at")
    public Instant changedAt;
    @Column(name = "workflow_instance_id")
    public UUID workflowInstanceId;
    @Column(name = "source_event_id")
    public UUID sourceEventId;

    public CrmFieldDiff() {
    }
}
