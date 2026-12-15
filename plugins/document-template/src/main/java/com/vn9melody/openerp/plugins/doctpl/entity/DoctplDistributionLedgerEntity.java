package com.vn9melody.openerp.plugins.doctpl.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.util.UUID;

/** Real framework entity for plugin-owned table {@code plg_doctpl_distribution_ledger}. Table/column names are
 * fixed compile-time mappings (ADR-S21-004 1.3 section 14.1.4 step 3); no manifest
 * string descriptor and no caller-supplied identifier. Schema is resolved by the
 * SPI persistence unit from the authenticated (tenant, plugin) pair. */
@Entity
@Table(name = "plg_doctpl_distribution_ledger")
@RegisterEntity(
    entityName = "DoctplDistributionLedger",
    pluginId = "document-template",
    table = "plg_doctpl_distribution_ledger",
    schemaPattern = "^tenant_[0-9a-f]{8}_document-template$",
    repositorySignature = "com.vn9melody.openerp.plugins.doctpl.repository.DoctplDistributionLedgerRepository",
    fields = {"id", "tenantId", "branchId", "snapshotId", "batchJobId", "emailLogId", "mailChannelId", "providerEventId", "eventType", "copyNumber", "actorId", "ipAddress", "userAgent", "reason", "metadata", "createdAt"},
    publicFields = {"id", "tenantId", "branchId", "snapshotId", "batchJobId", "emailLogId"}
)
public class DoctplDistributionLedgerEntity {

    @Id
    @Column(name = "id")
    private UUID id;
    @Column(name = "tenant_id")
    private UUID tenantId;
    @Column(name = "branch_id")
    private UUID branchId;
    @Column(name = "snapshot_id")
    private UUID snapshotId;
    @Column(name = "batch_job_id")
    private UUID batchJobId;
    @Column(name = "email_log_id")
    private UUID emailLogId;
    @Column(name = "mail_channel_id")
    private UUID mailChannelId;
    @Column(name = "provider_event_id")
    private String providerEventId;
    @Column(name = "event_type")
    private String eventType;
    @Column(name = "copy_number")
    private Integer copyNumber;
    @Column(name = "actor_id")
    private UUID actorId;
    @Column(name = "ip_address")
    private String ipAddress;
    @Column(name = "user_agent")
    private String userAgent;
    @Column(name = "reason")
    private String reason;
    @Column(name = "metadata")
    @JdbcTypeCode(SqlTypes.JSON)
    private String metadata;
    @Column(name = "created_at")
    private java.time.Instant createdAt;

    public DoctplDistributionLedgerEntity() {}

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public UUID getTenantId() { return tenantId; }
    public void setTenantId(UUID tenantId) { this.tenantId = tenantId; }

    public UUID getBranchId() { return branchId; }
    public void setBranchId(UUID branchId) { this.branchId = branchId; }

    public UUID getSnapshotId() { return snapshotId; }
    public void setSnapshotId(UUID snapshotId) { this.snapshotId = snapshotId; }

    public UUID getBatchJobId() { return batchJobId; }
    public void setBatchJobId(UUID batchJobId) { this.batchJobId = batchJobId; }

    public UUID getEmailLogId() { return emailLogId; }
    public void setEmailLogId(UUID emailLogId) { this.emailLogId = emailLogId; }

    public UUID getMailChannelId() { return mailChannelId; }
    public void setMailChannelId(UUID mailChannelId) { this.mailChannelId = mailChannelId; }

    public String getProviderEventId() { return providerEventId; }
    public void setProviderEventId(String providerEventId) { this.providerEventId = providerEventId; }

    public String getEventType() { return eventType; }
    public void setEventType(String eventType) { this.eventType = eventType; }

    public Integer getCopyNumber() { return copyNumber; }
    public void setCopyNumber(Integer copyNumber) { this.copyNumber = copyNumber; }

    public UUID getActorId() { return actorId; }
    public void setActorId(UUID actorId) { this.actorId = actorId; }

    public String getIpAddress() { return ipAddress; }
    public void setIpAddress(String ipAddress) { this.ipAddress = ipAddress; }

    public String getUserAgent() { return userAgent; }
    public void setUserAgent(String userAgent) { this.userAgent = userAgent; }

    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }

    public String getMetadata() { return metadata; }
    public void setMetadata(String metadata) { this.metadata = metadata; }

    public java.time.Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(java.time.Instant createdAt) { this.createdAt = createdAt; }
}
