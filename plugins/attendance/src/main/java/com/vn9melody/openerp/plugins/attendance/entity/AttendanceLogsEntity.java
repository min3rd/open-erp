package com.vn9melody.openerp.plugins.attendance.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.util.UUID;

/** Real framework entity for plugin-owned table {@code plg_attendance_logs}. Table/column names are
 * fixed compile-time mappings (ADR-S21-004 1.3 section 14.1.4 step 3); no manifest
 * string descriptor and no caller-supplied identifier. Schema is resolved by the
 * SPI persistence unit from the authenticated (tenant, plugin) pair. */
@Entity
@Table(name = "plg_attendance_logs")
@RegisterEntity(
    entityName = "AttendanceLogs",
    pluginId = "attendance",
    table = "plg_attendance_logs",
    schemaPattern = "^tenant_[0-9a-f]{8}_attendance$",
    repositorySignature = "com.vn9melody.openerp.plugins.attendance.repository.AttendanceLogsRepository",
    fields = {"id", "tenantId", "employeeId", "eventType", "occurredAt", "workDate", "source", "deviceId", "meta", "deletedBy", "deletedReason", "deletedAt", "createdAt"},
    publicFields = {"id", "tenantId", "employeeId", "eventType", "occurredAt", "workDate"}
)
public class AttendanceLogsEntity {

    @Id
    @Column(name = "id")
    private UUID id;
    @Column(name = "tenant_id")
    private UUID tenantId;
    @Column(name = "employee_id")
    private UUID employeeId;
    @Column(name = "event_type")
    private String eventType;
    @Column(name = "occurred_at")
    private java.time.Instant occurredAt;
    @Column(name = "work_date")
    private java.time.LocalDate workDate;
    @Column(name = "source")
    private String source;
    @Column(name = "device_id")
    private UUID deviceId;
    @Column(name = "meta")
    @JdbcTypeCode(SqlTypes.JSON)
    private String meta;
    @Column(name = "deleted_by")
    private UUID deletedBy;
    @Column(name = "deleted_reason")
    private String deletedReason;
    @Column(name = "deleted_at")
    private java.time.Instant deletedAt;
    @Column(name = "created_at")
    private java.time.Instant createdAt;

    public AttendanceLogsEntity() {}

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public UUID getTenantId() { return tenantId; }
    public void setTenantId(UUID tenantId) { this.tenantId = tenantId; }

    public UUID getEmployeeId() { return employeeId; }
    public void setEmployeeId(UUID employeeId) { this.employeeId = employeeId; }

    public String getEventType() { return eventType; }
    public void setEventType(String eventType) { this.eventType = eventType; }

    public java.time.Instant getOccurredAt() { return occurredAt; }
    public void setOccurredAt(java.time.Instant occurredAt) { this.occurredAt = occurredAt; }

    public java.time.LocalDate getWorkDate() { return workDate; }
    public void setWorkDate(java.time.LocalDate workDate) { this.workDate = workDate; }

    public String getSource() { return source; }
    public void setSource(String source) { this.source = source; }

    public UUID getDeviceId() { return deviceId; }
    public void setDeviceId(UUID deviceId) { this.deviceId = deviceId; }

    public String getMeta() { return meta; }
    public void setMeta(String meta) { this.meta = meta; }

    public UUID getDeletedBy() { return deletedBy; }
    public void setDeletedBy(UUID deletedBy) { this.deletedBy = deletedBy; }

    public String getDeletedReason() { return deletedReason; }
    public void setDeletedReason(String deletedReason) { this.deletedReason = deletedReason; }

    public java.time.Instant getDeletedAt() { return deletedAt; }
    public void setDeletedAt(java.time.Instant deletedAt) { this.deletedAt = deletedAt; }

    public java.time.Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(java.time.Instant createdAt) { this.createdAt = createdAt; }
}
