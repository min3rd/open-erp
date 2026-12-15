package com.vn9melody.openerp.plugins.attendance.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

/** Real framework entity for plugin-owned table {@code plg_attendance_leave_balances}. Table/column names are
 * fixed compile-time mappings (ADR-S21-004 1.3 section 14.1.4 step 3); no manifest
 * string descriptor and no caller-supplied identifier. Schema is resolved by the
 * SPI persistence unit from the authenticated (tenant, plugin) pair. */
@Entity
@Table(name = "plg_attendance_leave_balances")
@RegisterEntity(
    entityName = "AttendanceLeaveBalances",
    pluginId = "attendance",
    table = "plg_attendance_leave_balances",
    schemaPattern = "^tenant_[0-9a-f]{8}_attendance$",
    repositorySignature = "com.vn9melody.openerp.plugins.attendance.repository.AttendanceLeaveBalancesRepository",
    fields = {"id", "tenantId", "employeeId", "leaveTypeId", "granted", "used", "remaining", "expiring", "recomputedAt"},
    publicFields = {"id", "tenantId", "employeeId", "leaveTypeId", "granted", "used"}
)
public class AttendanceLeaveBalancesEntity {

    @Id
    @Column(name = "id")
    private UUID id;
    @Column(name = "tenant_id")
    private UUID tenantId;
    @Column(name = "employee_id")
    private UUID employeeId;
    @Column(name = "leave_type_id")
    private UUID leaveTypeId;
    @Column(name = "granted")
    private java.math.BigDecimal granted;
    @Column(name = "used")
    private java.math.BigDecimal used;
    @Column(name = "remaining")
    private java.math.BigDecimal remaining;
    @Column(name = "expiring")
    private java.math.BigDecimal expiring;
    @Column(name = "recomputed_at")
    private java.time.Instant recomputedAt;

    public AttendanceLeaveBalancesEntity() {}

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public UUID getTenantId() { return tenantId; }
    public void setTenantId(UUID tenantId) { this.tenantId = tenantId; }

    public UUID getEmployeeId() { return employeeId; }
    public void setEmployeeId(UUID employeeId) { this.employeeId = employeeId; }

    public UUID getLeaveTypeId() { return leaveTypeId; }
    public void setLeaveTypeId(UUID leaveTypeId) { this.leaveTypeId = leaveTypeId; }

    public java.math.BigDecimal getGranted() { return granted; }
    public void setGranted(java.math.BigDecimal granted) { this.granted = granted; }

    public java.math.BigDecimal getUsed() { return used; }
    public void setUsed(java.math.BigDecimal used) { this.used = used; }

    public java.math.BigDecimal getRemaining() { return remaining; }
    public void setRemaining(java.math.BigDecimal remaining) { this.remaining = remaining; }

    public java.math.BigDecimal getExpiring() { return expiring; }
    public void setExpiring(java.math.BigDecimal expiring) { this.expiring = expiring; }

    public java.time.Instant getRecomputedAt() { return recomputedAt; }
    public void setRecomputedAt(java.time.Instant recomputedAt) { this.recomputedAt = recomputedAt; }
}
