package com.vn9melody.openerp.plugins.office.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

/** Real framework entity for plugin-owned table {@code plg_office_document_permissions}. Table/column names are
 * fixed compile-time mappings (ADR-S21-004 1.3 section 14.1.4 step 3); no manifest
 * string descriptor and no caller-supplied identifier. Schema is resolved by the
 * SPI persistence unit from the authenticated (tenant, plugin) pair. */
@Entity
@Table(name = "plg_office_document_permissions")
@RegisterEntity(
    entityName = "OfficeDocumentPermissions",
    pluginId = "office-webapp",
    table = "plg_office_document_permissions",
    schemaPattern = "^tenant_[0-9a-f]{8}_office-webapp$",
    repositorySignature = "com.vn9melody.openerp.plugins.office.repository.OfficeDocumentPermissionsRepository",
    fields = {"id", "tenantId", "documentId", "subjectType", "subjectId", "permission", "createdBy", "createdAt"},
    publicFields = {"id", "tenantId", "documentId", "subjectType", "subjectId", "permission"}
)
public class OfficeDocumentPermissionsEntity {

    @Id
    @Column(name = "id")
    private UUID id;
    @Column(name = "tenant_id")
    private UUID tenantId;
    @Column(name = "document_id")
    private UUID documentId;
    @Column(name = "subject_type")
    private String subjectType;
    @Column(name = "subject_id")
    private UUID subjectId;
    @Column(name = "permission")
    private String permission;
    @Column(name = "created_by")
    private UUID createdBy;
    @Column(name = "created_at")
    private java.time.Instant createdAt;

    public OfficeDocumentPermissionsEntity() {}

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public UUID getTenantId() { return tenantId; }
    public void setTenantId(UUID tenantId) { this.tenantId = tenantId; }

    public UUID getDocumentId() { return documentId; }
    public void setDocumentId(UUID documentId) { this.documentId = documentId; }

    public String getSubjectType() { return subjectType; }
    public void setSubjectType(String subjectType) { this.subjectType = subjectType; }

    public UUID getSubjectId() { return subjectId; }
    public void setSubjectId(UUID subjectId) { this.subjectId = subjectId; }

    public String getPermission() { return permission; }
    public void setPermission(String permission) { this.permission = permission; }

    public UUID getCreatedBy() { return createdBy; }
    public void setCreatedBy(UUID createdBy) { this.createdBy = createdBy; }

    public java.time.Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(java.time.Instant createdAt) { this.createdAt = createdAt; }
}
