package com.vn9melody.openerp.plugins.attendance.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

/** Real framework entity for plugin-owned table {@code plg_attendance_ot_windows}. Table/column names are
 * fixed compile-time mappings (ADR-S21-004 1.3 section 14.1.4 step 3); no manifest
 * string descriptor and no caller-supplied identifier. Schema is resolved by the
 * SPI persistence unit from the authenticated (tenant, plugin) pair. */
@Entity
@Table(name = "plg_attendance_ot_windows")
@RegisterEntity(
    entityName = "AttendanceOtWindows",
    pluginId = "attendance",
    table = "plg_attendance_ot_windows",
    schemaPattern = "^tenant_[0-9a-f]{8}_attendance$",
    repositorySignature = "com.vn9melody.openerp.plugins.attendance.repository.AttendanceOtWindowsRepository",
    fields = {"id", "tenantId", "employeeId", "requestId", "workDate", "startAt", "endAt", "status", "createdAt", "updatedAt"},
    publicFields = {"id", "tenantId", "employeeId", "requestId", "workDate", "startAt"}
)
public class AttendanceOtWindowsEntity {

    @Id
    @Column(name = "id")
    private UUID id;
    @Column(name = "tenant_id")
    private UUID tenantId;
    @Column(name = "employee_id")
    private UUID employeeId;
    @Column(name = "request_id")
    private UUID requestId;
    @Column(name = "work_date")
    private java.time.LocalDate workDate;
    @Column(name = "start_at")
    private java.time.Instant startAt;
    @Column(name = "end_at")
    private java.time.Instant endAt;
    @Column(name = "status")
    private String status;
    @Column(name = "created_at")
    private java.time.Instant createdAt;
    @Column(name = "updated_at")
    private java.time.Instant updatedAt;

    public AttendanceOtWindowsEntity() {}

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public UUID getTenantId() { return tenantId; }
    public void setTenantId(UUID tenantId) { this.tenantId = tenantId; }

    public UUID getEmployeeId() { return employeeId; }
    public void setEmployeeId(UUID employeeId) { this.employeeId = employeeId; }

    public UUID getRequestId() { return requestId; }
    public void setRequestId(UUID requestId) { this.requestId = requestId; }

    public java.time.LocalDate getWorkDate() { return workDate; }
    public void setWorkDate(java.time.LocalDate workDate) { this.workDate = workDate; }

    public java.time.Instant getStartAt() { return startAt; }
    public void setStartAt(java.time.Instant startAt) { this.startAt = startAt; }

    public java.time.Instant getEndAt() { return endAt; }
    public void setEndAt(java.time.Instant endAt) { this.endAt = endAt; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public java.time.Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(java.time.Instant createdAt) { this.createdAt = createdAt; }

    public java.time.Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(java.time.Instant updatedAt) { this.updatedAt = updatedAt; }
}
