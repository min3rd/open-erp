package com.vn9melody.openerp.plugins.accounting.entity;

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

/** Accounting entity AccFieldAuditDiffs -> acc_field_audit_diffs. Registered in Entity Registry (moduleKey="accounting"). */
@Entity
@Table(name = "acc_field_audit_diffs")
@RegisterEntity(
    entityName = "AccFieldAuditDiffs",
    moduleKey = "accounting",
    table = "acc_field_audit_diffs",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.accounting.repository.AccFieldAuditDiffsRepository",
    fields = {"id", "tenantId", "entityType", "entityId", "severity", "beforeJson", "afterJson", "reason", "actorUserId", "isDemoData", "createdAt"}
)
public class AccFieldAuditDiffs {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "entity_type")
    public String entityType;
    @Column(name = "entity_id")
    public UUID entityId;
    @Column(name = "severity")
    public String severity;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "before_json")
    public JsonNode beforeJson;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "after_json")
    public JsonNode afterJson;
    @Column(name = "reason")
    public String reason;
    @Column(name = "actor_user_id")
    public UUID actorUserId;
    @Column(name = "is_demo_data")
    public Boolean isDemoData;
    @Column(name = "created_at")
    public Instant createdAt;

    public AccFieldAuditDiffs() {
    }
}
