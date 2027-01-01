package com.vn9melody.openerp.plugins.purchasing.entity;

import com.fasterxml.jackson.databind.JsonNode;
import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** Purchasing entity PurFieldAuditDiffs -> pur_field_audit_diffs. Registered in Entity Registry (moduleKey="purchasing"). */
@Entity
@Table(name = "pur_field_audit_diffs")
@RegisterEntity(
    entityName = "PurFieldAuditDiffs",
    moduleKey = "purchasing",
    table = "pur_field_audit_diffs",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.purchasing.repository.PurFieldAuditDiffsRepository",
    fields = {"id", "tenantId", "entityType", "entityId", "fieldName", "oldValueJson", "newValueJson", "reason", "isDemoData", "changedBy", "changedAt"}
)
public class PurFieldAuditDiffs {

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
    @Column(name = "old_value_json")
    public JsonNode oldValueJson;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "new_value_json")
    public JsonNode newValueJson;
    @Column(name = "reason")
    public String reason;
    @Column(name = "is_demo_data")
    public Boolean isDemoData;
    @Column(name = "changed_by")
    public UUID changedBy;
    @Column(name = "changed_at")
    public Instant changedAt;

    public PurFieldAuditDiffs() {
    }
}
