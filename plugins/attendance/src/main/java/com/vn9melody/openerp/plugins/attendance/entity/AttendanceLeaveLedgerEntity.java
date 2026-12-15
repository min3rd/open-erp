package com.vn9melody.openerp.plugins.attendance.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

/** Real framework entity for plugin-owned table {@code plg_attendance_leave_ledger}. Table/column names are
 * fixed compile-time mappings (ADR-S21-004 1.3 section 14.1.4 step 3); no manifest
 * string descriptor and no caller-supplied identifier. Schema is resolved by the
 * SPI persistence unit from the authenticated (tenant, plugin) pair. */
@Entity
@Table(name = "plg_attendance_leave_ledger")
@RegisterEntity(
    entityName = "AttendanceLeaveLedger",
    pluginId = "attendance",
    table = "plg_attendance_leave_ledger",
    schemaPattern = "^tenant_[0-9a-f]{8}_attendance$",
    repositorySignature = "com.vn9melody.openerp.plugins.attendance.repository.AttendanceLeaveLedgerRepository",
    fields = {"id", "tenantId", "employeeId", "leaveTypeId", "entryType", "days", "validUntil", "sourceRequestId", "source", "note", "createdBy", "createdAt"},
    publicFields = {"id", "tenantId", "employeeId", "leaveTypeId", "entryType", "days"}
)
public class AttendanceLeaveLedgerEntity {

    @Id
    @Column(name = "id")
    private UUID id;
    @Column(name = "tenant_id")
    private UUID tenantId;
    @Column(name = "employee_id")
    private UUID employeeId;
    @Column(name = "leave_type_id")
    private UUID leaveTypeId;
    @Column(name = "entry_type")
    private String entryType;
    @Column(name = "days")
    private java.math.BigDecimal days;
    @Column(name = "valid_until")
    private java.time.LocalDate validUntil;
    @Column(name = "source_request_id")
    private UUID sourceRequestId;
    @Column(name = "source")
    private String source;
    @Column(name = "note")
    private String note;
    @Column(name = "created_by")
    private UUID createdBy;
    @Column(name = "created_at")
    private java.time.Instant createdAt;

    public AttendanceLeaveLedgerEntity() {}

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public UUID getTenantId() { return tenantId; }
    public void setTenantId(UUID tenantId) { this.tenantId = tenantId; }

    public UUID getEmployeeId() { return employeeId; }
    public void setEmployeeId(UUID employeeId) { this.employeeId = employeeId; }

    public UUID getLeaveTypeId() { return leaveTypeId; }
    public void setLeaveTypeId(UUID leaveTypeId) { this.leaveTypeId = leaveTypeId; }

    public String getEntryType() { return entryType; }
    public void setEntryType(String entryType) { this.entryType = entryType; }

    public java.math.BigDecimal getDays() { return days; }
    public void setDays(java.math.BigDecimal days) { this.days = days; }

    public java.time.LocalDate getValidUntil() { return validUntil; }
    public void setValidUntil(java.time.LocalDate validUntil) { this.validUntil = validUntil; }

    public UUID getSourceRequestId() { return sourceRequestId; }
    public void setSourceRequestId(UUID sourceRequestId) { this.sourceRequestId = sourceRequestId; }

    public String getSource() { return source; }
    public void setSource(String source) { this.source = source; }

    public String getNote() { return note; }
    public void setNote(String note) { this.note = note; }

    public UUID getCreatedBy() { return createdBy; }
    public void setCreatedBy(UUID createdBy) { this.createdBy = createdBy; }

    public java.time.Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(java.time.Instant createdAt) { this.createdAt = createdAt; }
}
