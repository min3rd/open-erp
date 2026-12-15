package com.vn9melody.openerp.plugins.doctpl.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.util.UUID;

/** Real framework entity for plugin-owned table {@code plg_doctpl_template_versions}. Table/column names are
 * fixed compile-time mappings (ADR-S21-004 1.3 section 14.1.4 step 3); no manifest
 * string descriptor and no caller-supplied identifier. Schema is resolved by the
 * SPI persistence unit from the authenticated (tenant, plugin) pair. */
@Entity
@Table(name = "plg_doctpl_template_versions")
@RegisterEntity(
    entityName = "DoctplTemplateVersions",
    pluginId = "document-template",
    table = "plg_doctpl_template_versions",
    schemaPattern = "^tenant_[0-9a-f]{8}_document-template$",
    repositorySignature = "com.vn9melody.openerp.plugins.doctpl.repository.DoctplTemplateVersionsRepository",
    fields = {"id", "tenantId", "templateId", "versionNumber", "versionStatus", "sourceFormat", "sourceStorageKey", "sourceSha256", "linkedOfficeDocId", "linkedOfficeDocVersion", "visualLayout", "paperConfig", "signatureConfig", "watermarkPolicy", "emailTemplateConfig", "mergeFieldsUsed", "validationErrors", "blockEditableExportOnDraft", "trackReprintCopy", "enableQrVerification", "changeNote", "isLockedImmutable", "isSystemReadonly", "createdBy", "approvedBy", "publishedAt", "createdAt", "updatedAt"},
    publicFields = {"id", "tenantId", "templateId", "versionNumber", "versionStatus", "sourceFormat"}
)
public class DoctplTemplateVersionsEntity {

    @Id
    @Column(name = "id")
    private UUID id;
    @Column(name = "tenant_id")
    private UUID tenantId;
    @Column(name = "template_id")
    private UUID templateId;
    @Column(name = "version_number")
    private Integer versionNumber;
    @Column(name = "version_status")
    private String versionStatus;
    @Column(name = "source_format")
    private String sourceFormat;
    @Column(name = "source_storage_key")
    private String sourceStorageKey;
    @Column(name = "source_sha256")
    private String sourceSha256;
    @Column(name = "linked_office_doc_id")
    private UUID linkedOfficeDocId;
    @Column(name = "linked_office_doc_version")
    private Integer linkedOfficeDocVersion;
    @Column(name = "visual_layout")
    @JdbcTypeCode(SqlTypes.JSON)
    private String visualLayout;
    @Column(name = "paper_config")
    @JdbcTypeCode(SqlTypes.JSON)
    private String paperConfig;
    @Column(name = "signature_config")
    @JdbcTypeCode(SqlTypes.JSON)
    private String signatureConfig;
    @Column(name = "watermark_policy")
    @JdbcTypeCode(SqlTypes.JSON)
    private String watermarkPolicy;
    @Column(name = "email_template_config")
    @JdbcTypeCode(SqlTypes.JSON)
    private String emailTemplateConfig;
    @Column(name = "merge_fields_used")
    @JdbcTypeCode(SqlTypes.JSON)
    private String mergeFieldsUsed;
    @Column(name = "validation_errors")
    @JdbcTypeCode(SqlTypes.JSON)
    private String validationErrors;
    @Column(name = "block_editable_export_on_draft")
    private Boolean blockEditableExportOnDraft;
    @Column(name = "track_reprint_copy")
    private Boolean trackReprintCopy;
    @Column(name = "enable_qr_verification")
    private Boolean enableQrVerification;
    @Column(name = "change_note")
    private String changeNote;
    @Column(name = "is_locked_immutable")
    private Boolean isLockedImmutable;
    @Column(name = "is_system_readonly")
    private Boolean isSystemReadonly;
    @Column(name = "created_by")
    private UUID createdBy;
    @Column(name = "approved_by")
    private UUID approvedBy;
    @Column(name = "published_at")
    private java.time.Instant publishedAt;
    @Column(name = "created_at")
    private java.time.Instant createdAt;
    @Column(name = "updated_at")
    private java.time.Instant updatedAt;

    public DoctplTemplateVersionsEntity() {}

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public UUID getTenantId() { return tenantId; }
    public void setTenantId(UUID tenantId) { this.tenantId = tenantId; }

    public UUID getTemplateId() { return templateId; }
    public void setTemplateId(UUID templateId) { this.templateId = templateId; }

    public Integer getVersionNumber() { return versionNumber; }
    public void setVersionNumber(Integer versionNumber) { this.versionNumber = versionNumber; }

    public String getVersionStatus() { return versionStatus; }
    public void setVersionStatus(String versionStatus) { this.versionStatus = versionStatus; }

    public String getSourceFormat() { return sourceFormat; }
    public void setSourceFormat(String sourceFormat) { this.sourceFormat = sourceFormat; }

    public String getSourceStorageKey() { return sourceStorageKey; }
    public void setSourceStorageKey(String sourceStorageKey) { this.sourceStorageKey = sourceStorageKey; }

    public String getSourceSha256() { return sourceSha256; }
    public void setSourceSha256(String sourceSha256) { this.sourceSha256 = sourceSha256; }

    public UUID getLinkedOfficeDocId() { return linkedOfficeDocId; }
    public void setLinkedOfficeDocId(UUID linkedOfficeDocId) { this.linkedOfficeDocId = linkedOfficeDocId; }

    public Integer getLinkedOfficeDocVersion() { return linkedOfficeDocVersion; }
    public void setLinkedOfficeDocVersion(Integer linkedOfficeDocVersion) { this.linkedOfficeDocVersion = linkedOfficeDocVersion; }

    public String getVisualLayout() { return visualLayout; }
    public void setVisualLayout(String visualLayout) { this.visualLayout = visualLayout; }

    public String getPaperConfig() { return paperConfig; }
    public void setPaperConfig(String paperConfig) { this.paperConfig = paperConfig; }

    public String getSignatureConfig() { return signatureConfig; }
    public void setSignatureConfig(String signatureConfig) { this.signatureConfig = signatureConfig; }

    public String getWatermarkPolicy() { return watermarkPolicy; }
    public void setWatermarkPolicy(String watermarkPolicy) { this.watermarkPolicy = watermarkPolicy; }

    public String getEmailTemplateConfig() { return emailTemplateConfig; }
    public void setEmailTemplateConfig(String emailTemplateConfig) { this.emailTemplateConfig = emailTemplateConfig; }

    public String getMergeFieldsUsed() { return mergeFieldsUsed; }
    public void setMergeFieldsUsed(String mergeFieldsUsed) { this.mergeFieldsUsed = mergeFieldsUsed; }

    public String getValidationErrors() { return validationErrors; }
    public void setValidationErrors(String validationErrors) { this.validationErrors = validationErrors; }

    public Boolean getBlockEditableExportOnDraft() { return blockEditableExportOnDraft; }
    public void setBlockEditableExportOnDraft(Boolean blockEditableExportOnDraft) { this.blockEditableExportOnDraft = blockEditableExportOnDraft; }

    public Boolean getTrackReprintCopy() { return trackReprintCopy; }
    public void setTrackReprintCopy(Boolean trackReprintCopy) { this.trackReprintCopy = trackReprintCopy; }

    public Boolean getEnableQrVerification() { return enableQrVerification; }
    public void setEnableQrVerification(Boolean enableQrVerification) { this.enableQrVerification = enableQrVerification; }

    public String getChangeNote() { return changeNote; }
    public void setChangeNote(String changeNote) { this.changeNote = changeNote; }

    public Boolean getIsLockedImmutable() { return isLockedImmutable; }
    public void setIsLockedImmutable(Boolean isLockedImmutable) { this.isLockedImmutable = isLockedImmutable; }

    public Boolean getIsSystemReadonly() { return isSystemReadonly; }
    public void setIsSystemReadonly(Boolean isSystemReadonly) { this.isSystemReadonly = isSystemReadonly; }

    public UUID getCreatedBy() { return createdBy; }
    public void setCreatedBy(UUID createdBy) { this.createdBy = createdBy; }

    public UUID getApprovedBy() { return approvedBy; }
    public void setApprovedBy(UUID approvedBy) { this.approvedBy = approvedBy; }

    public java.time.Instant getPublishedAt() { return publishedAt; }
    public void setPublishedAt(java.time.Instant publishedAt) { this.publishedAt = publishedAt; }

    public java.time.Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(java.time.Instant createdAt) { this.createdAt = createdAt; }

    public java.time.Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(java.time.Instant updatedAt) { this.updatedAt = updatedAt; }
}
