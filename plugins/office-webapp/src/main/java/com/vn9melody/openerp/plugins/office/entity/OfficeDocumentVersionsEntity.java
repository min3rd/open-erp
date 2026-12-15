package com.vn9melody.openerp.plugins.office.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

/** Real framework entity for plugin-owned table {@code plg_office_document_versions}. Table/column names are
 * fixed compile-time mappings (ADR-S21-004 1.3 section 14.1.4 step 3); no manifest
 * string descriptor and no caller-supplied identifier. Schema is resolved by the
 * SPI persistence unit from the authenticated (tenant, plugin) pair. */
@Entity
@Table(name = "plg_office_document_versions")
@RegisterEntity(
    entityName = "OfficeDocumentVersions",
    pluginId = "office-webapp",
    table = "plg_office_document_versions",
    schemaPattern = "^tenant_[0-9a-f]{8}_office-webapp$",
    repositorySignature = "com.vn9melody.openerp.plugins.office.repository.OfficeDocumentVersionsRepository",
    fields = {"id", "tenantId", "documentId", "versionNumber", "sizeBytes", "storageKey", "checksumSha256", "changeNote", "createdBy", "createdAt"},
    publicFields = {"id", "tenantId", "documentId", "versionNumber", "sizeBytes", "storageKey"}
)
public class OfficeDocumentVersionsEntity {

    @Id
    @Column(name = "id")
    private UUID id;
    @Column(name = "tenant_id")
    private UUID tenantId;
    @Column(name = "document_id")
    private UUID documentId;
    @Column(name = "version_number")
    private Integer versionNumber;
    @Column(name = "size_bytes")
    private Long sizeBytes;
    @Column(name = "storage_key")
    private String storageKey;
    @Column(name = "checksum_sha256")
    private String checksumSha256;
    @Column(name = "change_note")
    private String changeNote;
    @Column(name = "created_by")
    private UUID createdBy;
    @Column(name = "created_at")
    private java.time.Instant createdAt;

    public OfficeDocumentVersionsEntity() {}

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public UUID getTenantId() { return tenantId; }
    public void setTenantId(UUID tenantId) { this.tenantId = tenantId; }

    public UUID getDocumentId() { return documentId; }
    public void setDocumentId(UUID documentId) { this.documentId = documentId; }

    public Integer getVersionNumber() { return versionNumber; }
    public void setVersionNumber(Integer versionNumber) { this.versionNumber = versionNumber; }

    public Long getSizeBytes() { return sizeBytes; }
    public void setSizeBytes(Long sizeBytes) { this.sizeBytes = sizeBytes; }

    public String getStorageKey() { return storageKey; }
    public void setStorageKey(String storageKey) { this.storageKey = storageKey; }

    public String getChecksumSha256() { return checksumSha256; }
    public void setChecksumSha256(String checksumSha256) { this.checksumSha256 = checksumSha256; }

    public String getChangeNote() { return changeNote; }
    public void setChangeNote(String changeNote) { this.changeNote = changeNote; }

    public UUID getCreatedBy() { return createdBy; }
    public void setCreatedBy(UUID createdBy) { this.createdBy = createdBy; }

    public java.time.Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(java.time.Instant createdAt) { this.createdAt = createdAt; }
}
