package com.vn9melody.openerp.plugins.doctpl.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.util.UUID;

/** Real framework entity for plugin-owned table {@code plg_doctpl_email_logs}. Table/column names are
 * fixed compile-time mappings (ADR-S21-004 1.3 section 14.1.4 step 3); no manifest
 * string descriptor and no caller-supplied identifier. Schema is resolved by the
 * SPI persistence unit from the authenticated (tenant, plugin) pair. */
@Entity
@Table(name = "plg_doctpl_email_logs")
@RegisterEntity(
    entityName = "DoctplEmailLogs",
    pluginId = "document-template",
    table = "plg_doctpl_email_logs",
    schemaPattern = "^tenant_[0-9a-f]{8}_document-template$",
    repositorySignature = "com.vn9melody.openerp.plugins.doctpl.repository.DoctplEmailLogsRepository",
    fields = {"id", "tenantId", "branchId", "mailChannelId", "snapshotId", "parentEmailLogId", "triggerMode", "sourceEntityType", "sourceRecordId", "toAddresses", "ccAddresses", "bccAddresses", "subject", "bodyHtml", "extraAttachments", "status", "retryCount", "providerMessageId", "errorCode", "errorDetail", "bounceType", "bounceReason", "deliveredAt", "bouncedAt", "lastProviderEventAt", "providerEventCount", "idempotencyKey", "sentBy", "sentAt", "createdAt"},
    publicFields = {"id", "tenantId", "branchId", "mailChannelId", "snapshotId", "parentEmailLogId"}
)
public class DoctplEmailLogsEntity {

    @Id
    @Column(name = "id")
    private UUID id;
    @Column(name = "tenant_id")
    private UUID tenantId;
    @Column(name = "branch_id")
    private UUID branchId;
    @Column(name = "mail_channel_id")
    private UUID mailChannelId;
    @Column(name = "snapshot_id")
    private UUID snapshotId;
    @Column(name = "parent_email_log_id")
    private UUID parentEmailLogId;
    @Column(name = "trigger_mode")
    private String triggerMode;
    @Column(name = "source_entity_type")
    private String sourceEntityType;
    @Column(name = "source_record_id")
    private UUID sourceRecordId;
    @Column(name = "to_addresses")
    @JdbcTypeCode(SqlTypes.JSON)
    private String toAddresses;
    @Column(name = "cc_addresses")
    @JdbcTypeCode(SqlTypes.JSON)
    private String ccAddresses;
    @Column(name = "bcc_addresses")
    @JdbcTypeCode(SqlTypes.JSON)
    private String bccAddresses;
    @Column(name = "subject")
    private String subject;
    @Column(name = "body_html")
    private String bodyHtml;
    @Column(name = "extra_attachments")
    @JdbcTypeCode(SqlTypes.JSON)
    private String extraAttachments;
    @Column(name = "status")
    private String status;
    @Column(name = "retry_count")
    private Integer retryCount;
    @Column(name = "provider_message_id")
    private String providerMessageId;
    @Column(name = "error_code")
    private String errorCode;
    @Column(name = "error_detail")
    private String errorDetail;
    @Column(name = "bounce_type")
    private String bounceType;
    @Column(name = "bounce_reason")
    private String bounceReason;
    @Column(name = "delivered_at")
    private java.time.Instant deliveredAt;
    @Column(name = "bounced_at")
    private java.time.Instant bouncedAt;
    @Column(name = "last_provider_event_at")
    private java.time.Instant lastProviderEventAt;
    @Column(name = "provider_event_count")
    private Integer providerEventCount;
    @Column(name = "idempotency_key")
    private String idempotencyKey;
    @Column(name = "sent_by")
    private UUID sentBy;
    @Column(name = "sent_at")
    private java.time.Instant sentAt;
    @Column(name = "created_at")
    private java.time.Instant createdAt;

    public DoctplEmailLogsEntity() {}

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public UUID getTenantId() { return tenantId; }
    public void setTenantId(UUID tenantId) { this.tenantId = tenantId; }

    public UUID getBranchId() { return branchId; }
    public void setBranchId(UUID branchId) { this.branchId = branchId; }

    public UUID getMailChannelId() { return mailChannelId; }
    public void setMailChannelId(UUID mailChannelId) { this.mailChannelId = mailChannelId; }

    public UUID getSnapshotId() { return snapshotId; }
    public void setSnapshotId(UUID snapshotId) { this.snapshotId = snapshotId; }

    public UUID getParentEmailLogId() { return parentEmailLogId; }
    public void setParentEmailLogId(UUID parentEmailLogId) { this.parentEmailLogId = parentEmailLogId; }

    public String getTriggerMode() { return triggerMode; }
    public void setTriggerMode(String triggerMode) { this.triggerMode = triggerMode; }

    public String getSourceEntityType() { return sourceEntityType; }
    public void setSourceEntityType(String sourceEntityType) { this.sourceEntityType = sourceEntityType; }

    public UUID getSourceRecordId() { return sourceRecordId; }
    public void setSourceRecordId(UUID sourceRecordId) { this.sourceRecordId = sourceRecordId; }

    public String getToAddresses() { return toAddresses; }
    public void setToAddresses(String toAddresses) { this.toAddresses = toAddresses; }

    public String getCcAddresses() { return ccAddresses; }
    public void setCcAddresses(String ccAddresses) { this.ccAddresses = ccAddresses; }

    public String getBccAddresses() { return bccAddresses; }
    public void setBccAddresses(String bccAddresses) { this.bccAddresses = bccAddresses; }

    public String getSubject() { return subject; }
    public void setSubject(String subject) { this.subject = subject; }

    public String getBodyHtml() { return bodyHtml; }
    public void setBodyHtml(String bodyHtml) { this.bodyHtml = bodyHtml; }

    public String getExtraAttachments() { return extraAttachments; }
    public void setExtraAttachments(String extraAttachments) { this.extraAttachments = extraAttachments; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public Integer getRetryCount() { return retryCount; }
    public void setRetryCount(Integer retryCount) { this.retryCount = retryCount; }

    public String getProviderMessageId() { return providerMessageId; }
    public void setProviderMessageId(String providerMessageId) { this.providerMessageId = providerMessageId; }

    public String getErrorCode() { return errorCode; }
    public void setErrorCode(String errorCode) { this.errorCode = errorCode; }

    public String getErrorDetail() { return errorDetail; }
    public void setErrorDetail(String errorDetail) { this.errorDetail = errorDetail; }

    public String getBounceType() { return bounceType; }
    public void setBounceType(String bounceType) { this.bounceType = bounceType; }

    public String getBounceReason() { return bounceReason; }
    public void setBounceReason(String bounceReason) { this.bounceReason = bounceReason; }

    public java.time.Instant getDeliveredAt() { return deliveredAt; }
    public void setDeliveredAt(java.time.Instant deliveredAt) { this.deliveredAt = deliveredAt; }

    public java.time.Instant getBouncedAt() { return bouncedAt; }
    public void setBouncedAt(java.time.Instant bouncedAt) { this.bouncedAt = bouncedAt; }

    public java.time.Instant getLastProviderEventAt() { return lastProviderEventAt; }
    public void setLastProviderEventAt(java.time.Instant lastProviderEventAt) { this.lastProviderEventAt = lastProviderEventAt; }

    public Integer getProviderEventCount() { return providerEventCount; }
    public void setProviderEventCount(Integer providerEventCount) { this.providerEventCount = providerEventCount; }

    public String getIdempotencyKey() { return idempotencyKey; }
    public void setIdempotencyKey(String idempotencyKey) { this.idempotencyKey = idempotencyKey; }

    public UUID getSentBy() { return sentBy; }
    public void setSentBy(UUID sentBy) { this.sentBy = sentBy; }

    public java.time.Instant getSentAt() { return sentAt; }
    public void setSentAt(java.time.Instant sentAt) { this.sentAt = sentAt; }

    public java.time.Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(java.time.Instant createdAt) { this.createdAt = createdAt; }
}
