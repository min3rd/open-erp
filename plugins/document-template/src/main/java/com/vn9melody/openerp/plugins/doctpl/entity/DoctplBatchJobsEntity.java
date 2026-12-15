package com.vn9melody.openerp.plugins.doctpl.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.util.UUID;

/** Real framework entity for plugin-owned table {@code plg_doctpl_batch_jobs}. Table/column names are
 * fixed compile-time mappings (ADR-S21-004 1.3 section 14.1.4 step 3); no manifest
 * string descriptor and no caller-supplied identifier. Schema is resolved by the
 * SPI persistence unit from the authenticated (tenant, plugin) pair. */
@Entity
@Table(name = "plg_doctpl_batch_jobs")
@RegisterEntity(
    entityName = "DoctplBatchJobs",
    pluginId = "document-template",
    table = "plg_doctpl_batch_jobs",
    schemaPattern = "^tenant_[0-9a-f]{8}_document-template$",
    repositorySignature = "com.vn9melody.openerp.plugins.doctpl.repository.DoctplBatchJobsRepository",
    fields = {"id", "tenantId", "branchId", "jobType", "entityType", "templateCode", "outputFormat", "duplexPadding", "fileNamePattern", "recordIds", "totalCount", "processedCount", "failedCount", "errorItems", "status", "resultStorageKey", "resultSha256", "resultSizeBytes", "expiresAt", "requestedBy", "createdAt", "completedAt"},
    publicFields = {"id", "tenantId", "branchId", "jobType", "entityType", "templateCode"}
)
public class DoctplBatchJobsEntity {

    @Id
    @Column(name = "id")
    private UUID id;
    @Column(name = "tenant_id")
    private UUID tenantId;
    @Column(name = "branch_id")
    private UUID branchId;
    @Column(name = "job_type")
    private String jobType;
    @Column(name = "entity_type")
    private String entityType;
    @Column(name = "template_code")
    private String templateCode;
    @Column(name = "output_format")
    private String outputFormat;
    @Column(name = "duplex_padding")
    private Boolean duplexPadding;
    @Column(name = "file_name_pattern")
    private String fileNamePattern;
    @Column(name = "record_ids")
    @JdbcTypeCode(SqlTypes.JSON)
    private String recordIds;
    @Column(name = "total_count")
    private Integer totalCount;
    @Column(name = "processed_count")
    private Integer processedCount;
    @Column(name = "failed_count")
    private Integer failedCount;
    @Column(name = "error_items")
    @JdbcTypeCode(SqlTypes.JSON)
    private String errorItems;
    @Column(name = "status")
    private String status;
    @Column(name = "result_storage_key")
    private String resultStorageKey;
    @Column(name = "result_sha256")
    private String resultSha256;
    @Column(name = "result_size_bytes")
    private Long resultSizeBytes;
    @Column(name = "expires_at")
    private java.time.Instant expiresAt;
    @Column(name = "requested_by")
    private UUID requestedBy;
    @Column(name = "created_at")
    private java.time.Instant createdAt;
    @Column(name = "completed_at")
    private java.time.Instant completedAt;

    public DoctplBatchJobsEntity() {}

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public UUID getTenantId() { return tenantId; }
    public void setTenantId(UUID tenantId) { this.tenantId = tenantId; }

    public UUID getBranchId() { return branchId; }
    public void setBranchId(UUID branchId) { this.branchId = branchId; }

    public String getJobType() { return jobType; }
    public void setJobType(String jobType) { this.jobType = jobType; }

    public String getEntityType() { return entityType; }
    public void setEntityType(String entityType) { this.entityType = entityType; }

    public String getTemplateCode() { return templateCode; }
    public void setTemplateCode(String templateCode) { this.templateCode = templateCode; }

    public String getOutputFormat() { return outputFormat; }
    public void setOutputFormat(String outputFormat) { this.outputFormat = outputFormat; }

    public Boolean getDuplexPadding() { return duplexPadding; }
    public void setDuplexPadding(Boolean duplexPadding) { this.duplexPadding = duplexPadding; }

    public String getFileNamePattern() { return fileNamePattern; }
    public void setFileNamePattern(String fileNamePattern) { this.fileNamePattern = fileNamePattern; }

    public String getRecordIds() { return recordIds; }
    public void setRecordIds(String recordIds) { this.recordIds = recordIds; }

    public Integer getTotalCount() { return totalCount; }
    public void setTotalCount(Integer totalCount) { this.totalCount = totalCount; }

    public Integer getProcessedCount() { return processedCount; }
    public void setProcessedCount(Integer processedCount) { this.processedCount = processedCount; }

    public Integer getFailedCount() { return failedCount; }
    public void setFailedCount(Integer failedCount) { this.failedCount = failedCount; }

    public String getErrorItems() { return errorItems; }
    public void setErrorItems(String errorItems) { this.errorItems = errorItems; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getResultStorageKey() { return resultStorageKey; }
    public void setResultStorageKey(String resultStorageKey) { this.resultStorageKey = resultStorageKey; }

    public String getResultSha256() { return resultSha256; }
    public void setResultSha256(String resultSha256) { this.resultSha256 = resultSha256; }

    public Long getResultSizeBytes() { return resultSizeBytes; }
    public void setResultSizeBytes(Long resultSizeBytes) { this.resultSizeBytes = resultSizeBytes; }

    public java.time.Instant getExpiresAt() { return expiresAt; }
    public void setExpiresAt(java.time.Instant expiresAt) { this.expiresAt = expiresAt; }

    public UUID getRequestedBy() { return requestedBy; }
    public void setRequestedBy(UUID requestedBy) { this.requestedBy = requestedBy; }

    public java.time.Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(java.time.Instant createdAt) { this.createdAt = createdAt; }

    public java.time.Instant getCompletedAt() { return completedAt; }
    public void setCompletedAt(java.time.Instant completedAt) { this.completedAt = completedAt; }
}
