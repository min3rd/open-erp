package com.vn9melody.openerp.plugins.crm.entity;

import com.fasterxml.jackson.databind.JsonNode;
import com.vn9melody.openerp.core.registry.RegisterEntity;
import com.vn9melody.openerp.plugins.crm.enums.ActivityType;
import com.vn9melody.openerp.plugins.crm.enums.CrmEntityType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.lang.String;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** CRM entity CrmActivity -> crm_activities. Registered in Entity Registry (moduleKey="crm"). */
@Entity
@Table(name = "crm_activities")
@RegisterEntity(
    entityName = "CrmActivity",
    moduleKey = "crm",
    table = "crm_activities",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.crm.repository.CrmActivityRepository",
    fields = {"id", "tenantId", "entityType", "entityId", "activityType", "subject", "content", "happenedAt", "ownerEmployeeId", "branchId", "location", "sourceEventId", "metadata", "createdBy", "createdAt"}
)
public class CrmActivity {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Enumerated(EnumType.STRING)
    @Column(name = "entity_type")
    public CrmEntityType entityType;
    @Column(name = "entity_id")
    public UUID entityId;
    @Enumerated(EnumType.STRING)
    @Column(name = "activity_type")
    public ActivityType activityType;
    @Column(name = "subject")
    public String subject;
    @Column(name = "content")
    public String content;
    @Column(name = "happened_at")
    public Instant happenedAt;
    @Column(name = "owner_employee_id")
    public UUID ownerEmployeeId;
    @Column(name = "branch_id")
    public UUID branchId;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "location")
    public JsonNode location;
    @Column(name = "source_event_id")
    public UUID sourceEventId;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "metadata")
    public JsonNode metadata;
    @Column(name = "created_by")
    public UUID createdBy;
    @Column(name = "created_at")
    public Instant createdAt;

    public CrmActivity() {
    }
}
