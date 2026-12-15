package com.vn9melody.openerp.plugins.attendance.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

/** Real framework entity for plugin-owned table {@code plg_attendance_leave_types}. Table/column names are
 * fixed compile-time mappings (ADR-S21-004 1.3 section 14.1.4 step 3); no manifest
 * string descriptor and no caller-supplied identifier. Schema is resolved by the
 * SPI persistence unit from the authenticated (tenant, plugin) pair. */
@Entity
@Table(name = "plg_attendance_leave_types")
@RegisterEntity(
    entityName = "AttendanceLeaveTypes",
    pluginId = "attendance",
    table = "plg_attendance_leave_types",
    schemaPattern = "^tenant_[0-9a-f]{8}_attendance$",
    repositorySignature = "com.vn9melody.openerp.plugins.attendance.repository.AttendanceLeaveTypesRepository",
    fields = {"id", "tenantId", "code", "name", "paid", "countsAsWork", "deductBalance", "allowNegative", "carryOverMaxDays", "validityMonths", "defaultAnnualGrant", "isActive", "createdAt", "updatedAt"},
    publicFields = {"id", "tenantId", "code", "name", "paid", "countsAsWork"}
)
public class AttendanceLeaveTypesEntity {

    @Id
    @Column(name = "id")
    private UUID id;
    @Column(name = "tenant_id")
    private UUID tenantId;
    @Column(name = "code")
    private String code;
    @Column(name = "name")
    private String name;
    @Column(name = "paid")
    private Boolean paid;
    @Column(name = "counts_as_work")
    private Boolean countsAsWork;
    @Column(name = "deduct_balance")
    private Boolean deductBalance;
    @Column(name = "allow_negative")
    private Boolean allowNegative;
    @Column(name = "carry_over_max_days")
    private Integer carryOverMaxDays;
    @Column(name = "validity_months")
    private Integer validityMonths;
    @Column(name = "default_annual_grant")
    private java.math.BigDecimal defaultAnnualGrant;
    @Column(name = "is_active")
    private Boolean isActive;
    @Column(name = "created_at")
    private java.time.Instant createdAt;
    @Column(name = "updated_at")
    private java.time.Instant updatedAt;

    public AttendanceLeaveTypesEntity() {}

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public UUID getTenantId() { return tenantId; }
    public void setTenantId(UUID tenantId) { this.tenantId = tenantId; }

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public Boolean getPaid() { return paid; }
    public void setPaid(Boolean paid) { this.paid = paid; }

    public Boolean getCountsAsWork() { return countsAsWork; }
    public void setCountsAsWork(Boolean countsAsWork) { this.countsAsWork = countsAsWork; }

    public Boolean getDeductBalance() { return deductBalance; }
    public void setDeductBalance(Boolean deductBalance) { this.deductBalance = deductBalance; }

    public Boolean getAllowNegative() { return allowNegative; }
    public void setAllowNegative(Boolean allowNegative) { this.allowNegative = allowNegative; }

    public Integer getCarryOverMaxDays() { return carryOverMaxDays; }
    public void setCarryOverMaxDays(Integer carryOverMaxDays) { this.carryOverMaxDays = carryOverMaxDays; }

    public Integer getValidityMonths() { return validityMonths; }
    public void setValidityMonths(Integer validityMonths) { this.validityMonths = validityMonths; }

    public java.math.BigDecimal getDefaultAnnualGrant() { return defaultAnnualGrant; }
    public void setDefaultAnnualGrant(java.math.BigDecimal defaultAnnualGrant) { this.defaultAnnualGrant = defaultAnnualGrant; }

    public Boolean getIsActive() { return isActive; }
    public void setIsActive(Boolean isActive) { this.isActive = isActive; }

    public java.time.Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(java.time.Instant createdAt) { this.createdAt = createdAt; }

    public java.time.Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(java.time.Instant updatedAt) { this.updatedAt = updatedAt; }
}
