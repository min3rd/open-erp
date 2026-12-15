package com.vn9melody.openerp.plugins.attendance.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.util.UUID;

/** Real framework entity for plugin-owned table {@code plg_attendance_outbox}. Table/column names are
 * fixed compile-time mappings (ADR-S21-004 1.3 section 14.1.4 step 3); no manifest
 * string descriptor and no caller-supplied identifier. Schema is resolved by the
 * SPI persistence unit from the authenticated (tenant, plugin) pair. */
@Entity
@Table(name = "plg_attendance_outbox")
@RegisterEntity(
    entityName = "AttendanceOutbox",
    pluginId = "attendance",
    table = "plg_attendance_outbox",
    schemaPattern = "^tenant_[0-9a-f]{8}_attendance$",
    repositorySignature = "com.vn9melody.openerp.plugins.attendance.repository.AttendanceOutboxRepository",
    fields = {"id", "tenantId", "eventType", "aggregateId", "payload", "status", "retryCount", "nextRetryAt", "sentAt", "createdAt"},
    publicFields = {"id", "tenantId", "eventType", "aggregateId", "payload", "status"}
)
public class AttendanceOutboxEntity {

    @Id
    @Column(name = "id")
    private UUID id;
    @Column(name = "tenant_id")
    private UUID tenantId;
    @Column(name = "event_type")
    private String eventType;
    @Column(name = "aggregate_id")
    private UUID aggregateId;
    @Column(name = "payload")
    @JdbcTypeCode(SqlTypes.JSON)
    private String payload;
    @Column(name = "status")
    private String status;
    @Column(name = "retry_count")
    private Integer retryCount;
    @Column(name = "next_retry_at")
    private java.time.Instant nextRetryAt;
    @Column(name = "sent_at")
    private java.time.Instant sentAt;
    @Column(name = "created_at")
    private java.time.Instant createdAt;

    public AttendanceOutboxEntity() {}

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public UUID getTenantId() { return tenantId; }
    public void setTenantId(UUID tenantId) { this.tenantId = tenantId; }

    public String getEventType() { return eventType; }
    public void setEventType(String eventType) { this.eventType = eventType; }

    public UUID getAggregateId() { return aggregateId; }
    public void setAggregateId(UUID aggregateId) { this.aggregateId = aggregateId; }

    public String getPayload() { return payload; }
    public void setPayload(String payload) { this.payload = payload; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public Integer getRetryCount() { return retryCount; }
    public void setRetryCount(Integer retryCount) { this.retryCount = retryCount; }

    public java.time.Instant getNextRetryAt() { return nextRetryAt; }
    public void setNextRetryAt(java.time.Instant nextRetryAt) { this.nextRetryAt = nextRetryAt; }

    public java.time.Instant getSentAt() { return sentAt; }
    public void setSentAt(java.time.Instant sentAt) { this.sentAt = sentAt; }

    public java.time.Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(java.time.Instant createdAt) { this.createdAt = createdAt; }
}
