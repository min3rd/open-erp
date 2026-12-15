package com.vn9melody.openerp.plugins.doctpl.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

/** Real framework entity for plugin-owned table {@code plg_doctpl_approval_logs}. Table/column names are
 * fixed compile-time mappings (ADR-S21-004 1.3 section 14.1.4 step 3); no manifest
 * string descriptor and no caller-supplied identifier. Schema is resolved by the
 * SPI persistence unit from the authenticated (tenant, plugin) pair. */
@Entity
@Table(name = "plg_doctpl_approval_logs")
@RegisterEntity(
    entityName = "DoctplApprovalLogs",
    pluginId = "document-template",
    table = "plg_doctpl_approval_logs",
    schemaPattern = "^tenant_[0-9a-f]{8}_document-template$",
    repositorySignature = "com.vn9melody.openerp.plugins.doctpl.repository.DoctplApprovalLogsRepository",
    fields = {"id", "tenantId", "targetType", "targetId", "workflowInstanceId", "action", "makerUserId", "checkerUserId", "comment", "createdAt"},
    publicFields = {"id", "tenantId", "targetType", "targetId", "workflowInstanceId", "action"}
)
public class DoctplApprovalLogsEntity {

    @Id
    @Column(name = "id")
    private UUID id;
    @Column(name = "tenant_id")
    private UUID tenantId;
    @Column(name = "target_type")
    private String targetType;
    @Column(name = "target_id")
    private UUID targetId;
    @Column(name = "workflow_instance_id")
    private UUID workflowInstanceId;
    @Column(name = "action")
    private String action;
    @Column(name = "maker_user_id")
    private UUID makerUserId;
    @Column(name = "checker_user_id")
    private UUID checkerUserId;
    @Column(name = "comment")
    private String comment;
    @Column(name = "created_at")
    private java.time.Instant createdAt;

    public DoctplApprovalLogsEntity() {}

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public UUID getTenantId() { return tenantId; }
    public void setTenantId(UUID tenantId) { this.tenantId = tenantId; }

    public String getTargetType() { return targetType; }
    public void setTargetType(String targetType) { this.targetType = targetType; }

    public UUID getTargetId() { return targetId; }
    public void setTargetId(UUID targetId) { this.targetId = targetId; }

    public UUID getWorkflowInstanceId() { return workflowInstanceId; }
    public void setWorkflowInstanceId(UUID workflowInstanceId) { this.workflowInstanceId = workflowInstanceId; }

    public String getAction() { return action; }
    public void setAction(String action) { this.action = action; }

    public UUID getMakerUserId() { return makerUserId; }
    public void setMakerUserId(UUID makerUserId) { this.makerUserId = makerUserId; }

    public UUID getCheckerUserId() { return checkerUserId; }
    public void setCheckerUserId(UUID checkerUserId) { this.checkerUserId = checkerUserId; }

    public String getComment() { return comment; }
    public void setComment(String comment) { this.comment = comment; }

    public java.time.Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(java.time.Instant createdAt) { this.createdAt = createdAt; }
}
