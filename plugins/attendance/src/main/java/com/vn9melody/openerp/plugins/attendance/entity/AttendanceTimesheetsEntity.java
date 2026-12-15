package com.vn9melody.openerp.plugins.attendance.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.util.UUID;

/** Real framework entity for plugin-owned table {@code plg_attendance_timesheets}. Table/column names are
 * fixed compile-time mappings (ADR-S21-004 1.3 section 14.1.4 step 3); no manifest
 * string descriptor and no caller-supplied identifier. Schema is resolved by the
 * SPI persistence unit from the authenticated (tenant, plugin) pair. */
@Entity
@Table(name = "plg_attendance_timesheets")
@RegisterEntity(
    entityName = "AttendanceTimesheets",
    pluginId = "attendance",
    table = "plg_attendance_timesheets",
    schemaPattern = "^tenant_[0-9a-f]{8}_attendance$",
    repositorySignature = "com.vn9melody.openerp.plugins.attendance.repository.AttendanceTimesheetsRepository",
    fields = {"id", "tenantId", "periodYear", "periodMonth", "scopeType", "scopeId", "wageCalcMode", "step", "lockedAt", "lockedBy", "unlockedAt", "unlockedBy", "unlockReason", "snapshot", "createdBy", "createdAt", "updatedAt"},
    publicFields = {"id", "tenantId", "periodYear", "periodMonth", "scopeType", "scopeId"}
)
public class AttendanceTimesheetsEntity {

    @Id
    @Column(name = "id")
    private UUID id;
    @Column(name = "tenant_id")
    private UUID tenantId;
    @Column(name = "period_year")
    private Integer periodYear;
    @Column(name = "period_month")
    private Integer periodMonth;
    @Column(name = "scope_type")
    private String scopeType;
    @Column(name = "scope_id")
    private UUID scopeId;
    @Column(name = "wage_calc_mode")
    private String wageCalcMode;
    @Column(name = "step")
    private String step;
    @Column(name = "locked_at")
    private java.time.Instant lockedAt;
    @Column(name = "locked_by")
    private UUID lockedBy;
    @Column(name = "unlocked_at")
    private java.time.Instant unlockedAt;
    @Column(name = "unlocked_by")
    private UUID unlockedBy;
    @Column(name = "unlock_reason")
    private String unlockReason;
    @Column(name = "snapshot")
    @JdbcTypeCode(SqlTypes.JSON)
    private String snapshot;
    @Column(name = "created_by")
    private UUID createdBy;
    @Column(name = "created_at")
    private java.time.Instant createdAt;
    @Column(name = "updated_at")
    private java.time.Instant updatedAt;

    public AttendanceTimesheetsEntity() {}

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public UUID getTenantId() { return tenantId; }
    public void setTenantId(UUID tenantId) { this.tenantId = tenantId; }

    public Integer getPeriodYear() { return periodYear; }
    public void setPeriodYear(Integer periodYear) { this.periodYear = periodYear; }

    public Integer getPeriodMonth() { return periodMonth; }
    public void setPeriodMonth(Integer periodMonth) { this.periodMonth = periodMonth; }

    public String getScopeType() { return scopeType; }
    public void setScopeType(String scopeType) { this.scopeType = scopeType; }

    public UUID getScopeId() { return scopeId; }
    public void setScopeId(UUID scopeId) { this.scopeId = scopeId; }

    public String getWageCalcMode() { return wageCalcMode; }
    public void setWageCalcMode(String wageCalcMode) { this.wageCalcMode = wageCalcMode; }

    public String getStep() { return step; }
    public void setStep(String step) { this.step = step; }

    public java.time.Instant getLockedAt() { return lockedAt; }
    public void setLockedAt(java.time.Instant lockedAt) { this.lockedAt = lockedAt; }

    public UUID getLockedBy() { return lockedBy; }
    public void setLockedBy(UUID lockedBy) { this.lockedBy = lockedBy; }

    public java.time.Instant getUnlockedAt() { return unlockedAt; }
    public void setUnlockedAt(java.time.Instant unlockedAt) { this.unlockedAt = unlockedAt; }

    public UUID getUnlockedBy() { return unlockedBy; }
    public void setUnlockedBy(UUID unlockedBy) { this.unlockedBy = unlockedBy; }

    public String getUnlockReason() { return unlockReason; }
    public void setUnlockReason(String unlockReason) { this.unlockReason = unlockReason; }

    public String getSnapshot() { return snapshot; }
    public void setSnapshot(String snapshot) { this.snapshot = snapshot; }

    public UUID getCreatedBy() { return createdBy; }
    public void setCreatedBy(UUID createdBy) { this.createdBy = createdBy; }

    public java.time.Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(java.time.Instant createdAt) { this.createdAt = createdAt; }

    public java.time.Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(java.time.Instant updatedAt) { this.updatedAt = updatedAt; }
}
