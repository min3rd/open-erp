package com.vn9melody.openerp.plugins.attendance.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

/** Real framework entity for plugin-owned table {@code plg_attendance_timesheet_confirmations}. Table/column names are
 * fixed compile-time mappings (ADR-S21-004 1.3 section 14.1.4 step 3); no manifest
 * string descriptor and no caller-supplied identifier. Schema is resolved by the
 * SPI persistence unit from the authenticated (tenant, plugin) pair. */
@Entity
@Table(name = "plg_attendance_timesheet_confirmations")
@RegisterEntity(
    entityName = "AttendanceTimesheetConfirmations",
    pluginId = "attendance",
    table = "plg_attendance_timesheet_confirmations",
    schemaPattern = "^tenant_[0-9a-f]{8}_attendance$",
    repositorySignature = "com.vn9melody.openerp.plugins.attendance.repository.AttendanceTimesheetConfirmationsRepository",
    fields = {"id", "tenantId", "timesheetId", "employeeId", "status", "comment", "sentAt", "actedAt", "actedBy"},
    publicFields = {"id", "tenantId", "timesheetId", "employeeId", "status", "comment"}
)
public class AttendanceTimesheetConfirmationsEntity {

    @Id
    @Column(name = "id")
    private UUID id;
    @Column(name = "tenant_id")
    private UUID tenantId;
    @Column(name = "timesheet_id")
    private UUID timesheetId;
    @Column(name = "employee_id")
    private UUID employeeId;
    @Column(name = "status")
    private String status;
    @Column(name = "comment")
    private String comment;
    @Column(name = "sent_at")
    private java.time.Instant sentAt;
    @Column(name = "acted_at")
    private java.time.Instant actedAt;
    @Column(name = "acted_by")
    private UUID actedBy;

    public AttendanceTimesheetConfirmationsEntity() {}

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public UUID getTenantId() { return tenantId; }
    public void setTenantId(UUID tenantId) { this.tenantId = tenantId; }

    public UUID getTimesheetId() { return timesheetId; }
    public void setTimesheetId(UUID timesheetId) { this.timesheetId = timesheetId; }

    public UUID getEmployeeId() { return employeeId; }
    public void setEmployeeId(UUID employeeId) { this.employeeId = employeeId; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getComment() { return comment; }
    public void setComment(String comment) { this.comment = comment; }

    public java.time.Instant getSentAt() { return sentAt; }
    public void setSentAt(java.time.Instant sentAt) { this.sentAt = sentAt; }

    public java.time.Instant getActedAt() { return actedAt; }
    public void setActedAt(java.time.Instant actedAt) { this.actedAt = actedAt; }

    public UUID getActedBy() { return actedBy; }
    public void setActedBy(UUID actedBy) { this.actedBy = actedBy; }
}
