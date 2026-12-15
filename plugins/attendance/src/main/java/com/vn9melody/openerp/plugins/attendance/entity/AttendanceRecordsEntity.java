package com.vn9melody.openerp.plugins.attendance.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

/** Real framework entity for plugin-owned table {@code plg_attendance_records}. Table/column names are
 * fixed compile-time mappings (ADR-S21-004 1.3 section 14.1.4 step 3); no manifest
 * string descriptor and no caller-supplied identifier. Schema is resolved by the
 * SPI persistence unit from the authenticated (tenant, plugin) pair. */
@Entity
@Table(name = "plg_attendance_records")
@RegisterEntity(
    entityName = "AttendanceRecords",
    pluginId = "attendance",
    table = "plg_attendance_records",
    schemaPattern = "^tenant_[0-9a-f]{8}_attendance$",
    repositorySignature = "com.vn9melody.openerp.plugins.attendance.repository.AttendanceRecordsRepository",
    fields = {"id", "tenantId", "employeeId", "workDate", "shiftDefinitionId", "shiftNameSnapshot", "status", "effectiveIn", "effectiveOut", "workedMinutes", "lateMinutes", "earlyLeaveMinutes", "otMinutes", "calcVersion", "isOverride", "overrideReason", "overrideBy", "needsReview", "reviewNote", "timesheetId", "lockVersion", "createdAt", "updatedAt"},
    publicFields = {"id", "tenantId", "employeeId", "workDate", "shiftDefinitionId", "shiftNameSnapshot"}
)
public class AttendanceRecordsEntity {

    @Id
    @Column(name = "id")
    private UUID id;
    @Column(name = "tenant_id")
    private UUID tenantId;
    @Column(name = "employee_id")
    private UUID employeeId;
    @Column(name = "work_date")
    private java.time.LocalDate workDate;
    @Column(name = "shift_definition_id")
    private UUID shiftDefinitionId;
    @Column(name = "shift_name_snapshot")
    private String shiftNameSnapshot;
    @Column(name = "status")
    private String status;
    @Column(name = "effective_in")
    private java.time.Instant effectiveIn;
    @Column(name = "effective_out")
    private java.time.Instant effectiveOut;
    @Column(name = "worked_minutes")
    private Integer workedMinutes;
    @Column(name = "late_minutes")
    private Integer lateMinutes;
    @Column(name = "early_leave_minutes")
    private Integer earlyLeaveMinutes;
    @Column(name = "ot_minutes")
    private Integer otMinutes;
    @Column(name = "calc_version")
    private Integer calcVersion;
    @Column(name = "is_override")
    private Boolean isOverride;
    @Column(name = "override_reason")
    private String overrideReason;
    @Column(name = "override_by")
    private UUID overrideBy;
    @Column(name = "needs_review")
    private Boolean needsReview;
    @Column(name = "review_note")
    private String reviewNote;
    @Column(name = "timesheet_id")
    private UUID timesheetId;
    @Column(name = "lock_version")
    private Integer lockVersion;
    @Column(name = "created_at")
    private java.time.Instant createdAt;
    @Column(name = "updated_at")
    private java.time.Instant updatedAt;

    public AttendanceRecordsEntity() {}

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public UUID getTenantId() { return tenantId; }
    public void setTenantId(UUID tenantId) { this.tenantId = tenantId; }

    public UUID getEmployeeId() { return employeeId; }
    public void setEmployeeId(UUID employeeId) { this.employeeId = employeeId; }

    public java.time.LocalDate getWorkDate() { return workDate; }
    public void setWorkDate(java.time.LocalDate workDate) { this.workDate = workDate; }

    public UUID getShiftDefinitionId() { return shiftDefinitionId; }
    public void setShiftDefinitionId(UUID shiftDefinitionId) { this.shiftDefinitionId = shiftDefinitionId; }

    public String getShiftNameSnapshot() { return shiftNameSnapshot; }
    public void setShiftNameSnapshot(String shiftNameSnapshot) { this.shiftNameSnapshot = shiftNameSnapshot; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public java.time.Instant getEffectiveIn() { return effectiveIn; }
    public void setEffectiveIn(java.time.Instant effectiveIn) { this.effectiveIn = effectiveIn; }

    public java.time.Instant getEffectiveOut() { return effectiveOut; }
    public void setEffectiveOut(java.time.Instant effectiveOut) { this.effectiveOut = effectiveOut; }

    public Integer getWorkedMinutes() { return workedMinutes; }
    public void setWorkedMinutes(Integer workedMinutes) { this.workedMinutes = workedMinutes; }

    public Integer getLateMinutes() { return lateMinutes; }
    public void setLateMinutes(Integer lateMinutes) { this.lateMinutes = lateMinutes; }

    public Integer getEarlyLeaveMinutes() { return earlyLeaveMinutes; }
    public void setEarlyLeaveMinutes(Integer earlyLeaveMinutes) { this.earlyLeaveMinutes = earlyLeaveMinutes; }

    public Integer getOtMinutes() { return otMinutes; }
    public void setOtMinutes(Integer otMinutes) { this.otMinutes = otMinutes; }

    public Integer getCalcVersion() { return calcVersion; }
    public void setCalcVersion(Integer calcVersion) { this.calcVersion = calcVersion; }

    public Boolean getIsOverride() { return isOverride; }
    public void setIsOverride(Boolean isOverride) { this.isOverride = isOverride; }

    public String getOverrideReason() { return overrideReason; }
    public void setOverrideReason(String overrideReason) { this.overrideReason = overrideReason; }

    public UUID getOverrideBy() { return overrideBy; }
    public void setOverrideBy(UUID overrideBy) { this.overrideBy = overrideBy; }

    public Boolean getNeedsReview() { return needsReview; }
    public void setNeedsReview(Boolean needsReview) { this.needsReview = needsReview; }

    public String getReviewNote() { return reviewNote; }
    public void setReviewNote(String reviewNote) { this.reviewNote = reviewNote; }

    public UUID getTimesheetId() { return timesheetId; }
    public void setTimesheetId(UUID timesheetId) { this.timesheetId = timesheetId; }

    public Integer getLockVersion() { return lockVersion; }
    public void setLockVersion(Integer lockVersion) { this.lockVersion = lockVersion; }

    public java.time.Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(java.time.Instant createdAt) { this.createdAt = createdAt; }

    public java.time.Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(java.time.Instant updatedAt) { this.updatedAt = updatedAt; }
}
