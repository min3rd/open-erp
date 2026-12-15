package com.vn9melody.openerp.plugins.doctpl.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

/** Real framework entity for plugin-owned table {@code plg_doctpl_output_revocations}. Table/column names are
 * fixed compile-time mappings (ADR-S21-004 1.3 section 14.1.4 step 3); no manifest
 * string descriptor and no caller-supplied identifier. Schema is resolved by the
 * SPI persistence unit from the authenticated (tenant, plugin) pair. */
@Entity
@Table(name = "plg_doctpl_output_revocations")
@RegisterEntity(
    entityName = "DoctplOutputRevocations",
    pluginId = "document-template",
    table = "plg_doctpl_output_revocations",
    schemaPattern = "^tenant_[0-9a-f]{8}_document-template$",
    repositorySignature = "com.vn9melody.openerp.plugins.doctpl.repository.DoctplOutputRevocationsRepository",
    fields = {"id", "tenantId", "snapshotId", "reason", "revokedBy", "revokedAt", "createdAt"},
    publicFields = {"id", "tenantId", "snapshotId", "reason", "revokedBy", "revokedAt"}
)
public class DoctplOutputRevocationsEntity {

    @Id
    @Column(name = "id")
    private UUID id;
    @Column(name = "tenant_id")
    private UUID tenantId;
    @Column(name = "snapshot_id")
    private UUID snapshotId;
    @Column(name = "reason")
    private String reason;
    @Column(name = "revoked_by")
    private UUID revokedBy;
    @Column(name = "revoked_at")
    private java.time.Instant revokedAt;
    @Column(name = "created_at")
    private java.time.Instant createdAt;

    public DoctplOutputRevocationsEntity() {}

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public UUID getTenantId() { return tenantId; }
    public void setTenantId(UUID tenantId) { this.tenantId = tenantId; }

    public UUID getSnapshotId() { return snapshotId; }
    public void setSnapshotId(UUID snapshotId) { this.snapshotId = snapshotId; }

    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }

    public UUID getRevokedBy() { return revokedBy; }
    public void setRevokedBy(UUID revokedBy) { this.revokedBy = revokedBy; }

    public java.time.Instant getRevokedAt() { return revokedAt; }
    public void setRevokedAt(java.time.Instant revokedAt) { this.revokedAt = revokedAt; }

    public java.time.Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(java.time.Instant createdAt) { this.createdAt = createdAt; }
}
