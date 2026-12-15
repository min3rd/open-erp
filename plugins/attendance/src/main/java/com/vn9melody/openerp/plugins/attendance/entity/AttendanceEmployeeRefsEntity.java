package com.vn9melody.openerp.plugins.attendance.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

/** Real framework entity for plugin-owned table {@code plg_attendance_employee_refs}. Table/column names are
 * fixed compile-time mappings (ADR-S21-004 1.3 section 14.1.4 step 3); no manifest
 * string descriptor and no caller-supplied identifier. Schema is resolved by the
 * SPI persistence unit from the authenticated (tenant, plugin) pair. */
@Entity
@Table(name = "plg_attendance_employee_refs")
@RegisterEntity(
    entityName = "AttendanceEmployeeRefs",
    pluginId = "attendance",
    table = "plg_attendance_employee_refs",
    schemaPattern = "^tenant_[0-9a-f]{8}_attendance$",
    repositorySignature = "com.vn9melody.openerp.plugins.attendance.repository.AttendanceEmployeeRefsRepository",
    fields = {"id", "tenantId", "employeeId", "employeeCode", "fullName", "userId", "primaryBranchId", "primaryDepartmentId", "managerEmployeeId", "employmentStatus", "hireDate", "exitDate", "syncedAt", "kioskPinHash"},
    publicFields = {"id", "tenantId", "employeeId", "employeeCode", "fullName", "userId"}
)
public class AttendanceEmployeeRefsEntity {

    @Id
    @Column(name = "id")
    private UUID id;
    @Column(name = "tenant_id")
    private UUID tenantId;
    @Column(name = "employee_id")
    private UUID employeeId;
    @Column(name = "employee_code")
    private String employeeCode;
    @Column(name = "full_name")
    private String fullName;
    @Column(name = "user_id")
    private UUID userId;
    @Column(name = "primary_branch_id")
    private UUID primaryBranchId;
    @Column(name = "primary_department_id")
    private UUID primaryDepartmentId;
    @Column(name = "manager_employee_id")
    private UUID managerEmployeeId;
    @Column(name = "employment_status")
    private String employmentStatus;
    @Column(name = "hire_date")
    private java.time.LocalDate hireDate;
    @Column(name = "exit_date")
    private java.time.LocalDate exitDate;
    @Column(name = "synced_at")
    private java.time.Instant syncedAt;
    @Column(name = "kiosk_pin_hash")
    private String kioskPinHash;

    public AttendanceEmployeeRefsEntity() {}

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public UUID getTenantId() { return tenantId; }
    public void setTenantId(UUID tenantId) { this.tenantId = tenantId; }

    public UUID getEmployeeId() { return employeeId; }
    public void setEmployeeId(UUID employeeId) { this.employeeId = employeeId; }

    public String getEmployeeCode() { return employeeCode; }
    public void setEmployeeCode(String employeeCode) { this.employeeCode = employeeCode; }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public UUID getUserId() { return userId; }
    public void setUserId(UUID userId) { this.userId = userId; }

    public UUID getPrimaryBranchId() { return primaryBranchId; }
    public void setPrimaryBranchId(UUID primaryBranchId) { this.primaryBranchId = primaryBranchId; }

    public UUID getPrimaryDepartmentId() { return primaryDepartmentId; }
    public void setPrimaryDepartmentId(UUID primaryDepartmentId) { this.primaryDepartmentId = primaryDepartmentId; }

    public UUID getManagerEmployeeId() { return managerEmployeeId; }
    public void setManagerEmployeeId(UUID managerEmployeeId) { this.managerEmployeeId = managerEmployeeId; }

    public String getEmploymentStatus() { return employmentStatus; }
    public void setEmploymentStatus(String employmentStatus) { this.employmentStatus = employmentStatus; }

    public java.time.LocalDate getHireDate() { return hireDate; }
    public void setHireDate(java.time.LocalDate hireDate) { this.hireDate = hireDate; }

    public java.time.LocalDate getExitDate() { return exitDate; }
    public void setExitDate(java.time.LocalDate exitDate) { this.exitDate = exitDate; }

    public java.time.Instant getSyncedAt() { return syncedAt; }
    public void setSyncedAt(java.time.Instant syncedAt) { this.syncedAt = syncedAt; }

    public String getKioskPinHash() { return kioskPinHash; }
    public void setKioskPinHash(String kioskPinHash) { this.kioskPinHash = kioskPinHash; }
}
