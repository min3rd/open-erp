package com.vn9melody.openerp.plugins.doctpl.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.util.UUID;

/** Real framework entity for plugin-owned table {@code plg_doctpl_output_snapshots}. Table/column names are
 * fixed compile-time mappings (ADR-S21-004 1.3 section 14.1.4 step 3); no manifest
 * string descriptor and no caller-supplied identifier. Schema is resolved by the
 * SPI persistence unit from the authenticated (tenant, plugin) pair. */
@Entity
@Table(name = "plg_doctpl_output_snapshots")
@RegisterEntity(
    entityName = "DoctplOutputSnapshots",
    pluginId = "document-template",
    table = "plg_doctpl_output_snapshots",
    schemaPattern = "^tenant_[0-9a-f]{8}_document-template$",
    repositorySignature = "com.vn9melody.openerp.plugins.doctpl.repository.DoctplOutputSnapshotsRepository",
    fields = {"id", "tenantId", "branchId", "sourcePluginKey", "sourceEntityType", "sourceRecordId", "sourceDocCode", "sourceStatus", "sourceFingerprintSha256", "templateId", "templateVersionId", "templateVersionNumber", "formId", "formVersion", "runtimeParamsData", "outputFormat", "actionMode", "watermarkApplied", "copyNumber", "isOfficialOriginal", "pageCount", "fileSizeBytes", "sha256Hash", "storageKey", "qrVerifyTokenHash", "reprintOverrideId", "executionPlanHash", "provenanceManifest", "createdBy", "createdAt"},
    publicFields = {"id", "tenantId", "branchId", "sourcePluginKey", "sourceEntityType", "sourceRecordId"}
)
public class DoctplOutputSnapshotsEntity {

    @Id
    @Column(name = "id")
    private UUID id;
    @Column(name = "tenant_id")
    private UUID tenantId;
    @Column(name = "branch_id")
    private UUID branchId;
    @Column(name = "source_plugin_key")
    private String sourcePluginKey;
    @Column(name = "source_entity_type")
    private String sourceEntityType;
    @Column(name = "source_record_id")
    private UUID sourceRecordId;
    @Column(name = "source_doc_code")
    private String sourceDocCode;
    @Column(name = "source_status")
    private String sourceStatus;
    @Column(name = "source_fingerprint_sha256")
    private String sourceFingerprintSha256;
    @Column(name = "template_id")
    private UUID templateId;
    @Column(name = "template_version_id")
    private UUID templateVersionId;
    @Column(name = "template_version_number")
    private Integer templateVersionNumber;
    @Column(name = "form_id")
    private UUID formId;
    @Column(name = "form_version")
    private Integer formVersion;
    @Column(name = "runtime_params_data")
    @JdbcTypeCode(SqlTypes.JSON)
    private String runtimeParamsData;
    @Column(name = "output_format")
    private String outputFormat;
    @Column(name = "action_mode")
    private String actionMode;
    @Column(name = "watermark_applied")
    private String watermarkApplied;
    @Column(name = "copy_number")
    private Integer copyNumber;
    @Column(name = "is_official_original")
    private Boolean isOfficialOriginal;
    @Column(name = "page_count")
    private Integer pageCount;
    @Column(name = "file_size_bytes")
    private Long fileSizeBytes;
    @Column(name = "sha256_hash")
    private String sha256Hash;
    @Column(name = "storage_key")
    private String storageKey;
    @Column(name = "qr_verify_token_hash")
    private String qrVerifyTokenHash;
    @Column(name = "reprint_override_id")
    private UUID reprintOverrideId;
    @Column(name = "execution_plan_hash")
    private String executionPlanHash;
    @Column(name = "provenance_manifest")
    @JdbcTypeCode(SqlTypes.JSON)
    private String provenanceManifest;
    @Column(name = "created_by")
    private UUID createdBy;
    @Column(name = "created_at")
    private java.time.Instant createdAt;

    public DoctplOutputSnapshotsEntity() {}

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public UUID getTenantId() { return tenantId; }
    public void setTenantId(UUID tenantId) { this.tenantId = tenantId; }

    public UUID getBranchId() { return branchId; }
    public void setBranchId(UUID branchId) { this.branchId = branchId; }

    public String getSourcePluginKey() { return sourcePluginKey; }
    public void setSourcePluginKey(String sourcePluginKey) { this.sourcePluginKey = sourcePluginKey; }

    public String getSourceEntityType() { return sourceEntityType; }
    public void setSourceEntityType(String sourceEntityType) { this.sourceEntityType = sourceEntityType; }

    public UUID getSourceRecordId() { return sourceRecordId; }
    public void setSourceRecordId(UUID sourceRecordId) { this.sourceRecordId = sourceRecordId; }

    public String getSourceDocCode() { return sourceDocCode; }
    public void setSourceDocCode(String sourceDocCode) { this.sourceDocCode = sourceDocCode; }

    public String getSourceStatus() { return sourceStatus; }
    public void setSourceStatus(String sourceStatus) { this.sourceStatus = sourceStatus; }

    public String getSourceFingerprintSha256() { return sourceFingerprintSha256; }
    public void setSourceFingerprintSha256(String sourceFingerprintSha256) { this.sourceFingerprintSha256 = sourceFingerprintSha256; }

    public UUID getTemplateId() { return templateId; }
    public void setTemplateId(UUID templateId) { this.templateId = templateId; }

    public UUID getTemplateVersionId() { return templateVersionId; }
    public void setTemplateVersionId(UUID templateVersionId) { this.templateVersionId = templateVersionId; }

    public Integer getTemplateVersionNumber() { return templateVersionNumber; }
    public void setTemplateVersionNumber(Integer templateVersionNumber) { this.templateVersionNumber = templateVersionNumber; }

    public UUID getFormId() { return formId; }
    public void setFormId(UUID formId) { this.formId = formId; }

    public Integer getFormVersion() { return formVersion; }
    public void setFormVersion(Integer formVersion) { this.formVersion = formVersion; }

    public String getRuntimeParamsData() { return runtimeParamsData; }
    public void setRuntimeParamsData(String runtimeParamsData) { this.runtimeParamsData = runtimeParamsData; }

    public String getOutputFormat() { return outputFormat; }
    public void setOutputFormat(String outputFormat) { this.outputFormat = outputFormat; }

    public String getActionMode() { return actionMode; }
    public void setActionMode(String actionMode) { this.actionMode = actionMode; }

    public String getWatermarkApplied() { return watermarkApplied; }
    public void setWatermarkApplied(String watermarkApplied) { this.watermarkApplied = watermarkApplied; }

    public Integer getCopyNumber() { return copyNumber; }
    public void setCopyNumber(Integer copyNumber) { this.copyNumber = copyNumber; }

    public Boolean getIsOfficialOriginal() { return isOfficialOriginal; }
    public void setIsOfficialOriginal(Boolean isOfficialOriginal) { this.isOfficialOriginal = isOfficialOriginal; }

    public Integer getPageCount() { return pageCount; }
    public void setPageCount(Integer pageCount) { this.pageCount = pageCount; }

    public Long getFileSizeBytes() { return fileSizeBytes; }
    public void setFileSizeBytes(Long fileSizeBytes) { this.fileSizeBytes = fileSizeBytes; }

    public String getSha256Hash() { return sha256Hash; }
    public void setSha256Hash(String sha256Hash) { this.sha256Hash = sha256Hash; }

    public String getStorageKey() { return storageKey; }
    public void setStorageKey(String storageKey) { this.storageKey = storageKey; }

    public String getQrVerifyTokenHash() { return qrVerifyTokenHash; }
    public void setQrVerifyTokenHash(String qrVerifyTokenHash) { this.qrVerifyTokenHash = qrVerifyTokenHash; }

    public UUID getReprintOverrideId() { return reprintOverrideId; }
    public void setReprintOverrideId(UUID reprintOverrideId) { this.reprintOverrideId = reprintOverrideId; }

    public String getExecutionPlanHash() { return executionPlanHash; }
    public void setExecutionPlanHash(String executionPlanHash) { this.executionPlanHash = executionPlanHash; }

    public String getProvenanceManifest() { return provenanceManifest; }
    public void setProvenanceManifest(String provenanceManifest) { this.provenanceManifest = provenanceManifest; }

    public UUID getCreatedBy() { return createdBy; }
    public void setCreatedBy(UUID createdBy) { this.createdBy = createdBy; }

    public java.time.Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(java.time.Instant createdAt) { this.createdAt = createdAt; }
}
