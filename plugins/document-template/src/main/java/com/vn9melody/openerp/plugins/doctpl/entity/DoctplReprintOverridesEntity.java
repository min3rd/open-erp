package com.vn9melody.openerp.plugins.doctpl.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

/** Real framework entity for plugin-owned table {@code plg_doctpl_reprint_overrides}. Table/column names are
 * fixed compile-time mappings (ADR-S21-004 1.3 section 14.1.4 step 3); no manifest
 * string descriptor and no caller-supplied identifier. Schema is resolved by the
 * SPI persistence unit from the authenticated (tenant, plugin) pair. */
@Entity
@Table(name = "plg_doctpl_reprint_overrides")
@RegisterEntity(
    entityName = "DoctplReprintOverrides",
    pluginId = "document-template",
    table = "plg_doctpl_reprint_overrides",
    schemaPattern = "^tenant_[0-9a-f]{8}_document-template$",
    repositorySignature = "com.vn9melody.openerp.plugins.doctpl.repository.DoctplReprintOverridesRepository",
    fields = {"id", "tenantId", "entityType", "recordId", "templateCode", "reason", "status", "requestedBy", "approvedBy", "workflowInstanceId", "consumedSnapshotId", "createdAt", "decidedAt"},
    publicFields = {"id", "tenantId", "entityType", "recordId", "templateCode", "reason"}
)
public class DoctplReprintOverridesEntity {

    @Id
    @Column(name = "id")
    private UUID id;
    @Column(name = "tenant_id")
    private UUID tenantId;
    @Column(name = "entity_type")
    private String entityType;
    @Column(name = "record_id")
    private UUID recordId;
    @Column(name = "template_code")
    private String templateCode;
    @Column(name = "reason")
    private String reason;
    @Column(name = "status")
    private String status;
    @Column(name = "requested_by")
    private UUID requestedBy;
    @Column(name = "approved_by")
    private UUID approvedBy;
    @Column(name = "workflow_instance_id")
    private UUID workflowInstanceId;
    @Column(name = "consumed_snapshot_id")
    private UUID consumedSnapshotId;
    @Column(name = "created_at")
    private java.time.Instant createdAt;
    @Column(name = "decided_at")
    private java.time.Instant decidedAt;

    public DoctplReprintOverridesEntity() {}

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public UUID getTenantId() { return tenantId; }
    public void setTenantId(UUID tenantId) { this.tenantId = tenantId; }

    public String getEntityType() { return entityType; }
    public void setEntityType(String entityType) { this.entityType = entityType; }

    public UUID getRecordId() { return recordId; }
    public void setRecordId(UUID recordId) { this.recordId = recordId; }

    public String getTemplateCode() { return templateCode; }
    public void setTemplateCode(String templateCode) { this.templateCode = templateCode; }

    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public UUID getRequestedBy() { return requestedBy; }
    public void setRequestedBy(UUID requestedBy) { this.requestedBy = requestedBy; }

    public UUID getApprovedBy() { return approvedBy; }
    public void setApprovedBy(UUID approvedBy) { this.approvedBy = approvedBy; }

    public UUID getWorkflowInstanceId() { return workflowInstanceId; }
    public void setWorkflowInstanceId(UUID workflowInstanceId) { this.workflowInstanceId = workflowInstanceId; }

    public UUID getConsumedSnapshotId() { return consumedSnapshotId; }
    public void setConsumedSnapshotId(UUID consumedSnapshotId) { this.consumedSnapshotId = consumedSnapshotId; }

    public java.time.Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(java.time.Instant createdAt) { this.createdAt = createdAt; }

    public java.time.Instant getDecidedAt() { return decidedAt; }
    public void setDecidedAt(java.time.Instant decidedAt) { this.decidedAt = decidedAt; }
}
