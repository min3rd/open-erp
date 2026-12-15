package com.vn9melody.openerp.plugins.attendance.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

/** Real framework entity for plugin-owned table {@code plg_attendance_shift_definitions}. Table/column names are
 * fixed compile-time mappings (ADR-S21-004 1.3 section 14.1.4 step 3); no manifest
 * string descriptor and no caller-supplied identifier. Schema is resolved by the
 * SPI persistence unit from the authenticated (tenant, plugin) pair. */
@Entity
@Table(name = "plg_attendance_shift_definitions")
@RegisterEntity(
    entityName = "AttendanceShiftDefinitions",
    pluginId = "attendance",
    table = "plg_attendance_shift_definitions",
    schemaPattern = "^tenant_[0-9a-f]{8}_attendance$",
    repositorySignature = "com.vn9melody.openerp.plugins.attendance.repository.AttendanceShiftDefinitionsRepository",
    fields = {"id", "tenantId", "code", "name", "catalogShiftId", "startTime", "endTime", "graceInMinutes", "graceOutMinutes", "breakMinutes", "otGraceMinutes", "minOtMinutes", "workingMinutes", "isActive", "createdAt", "updatedAt"},
    publicFields = {"id", "tenantId", "code", "name", "catalogShiftId", "startTime"}
)
public class AttendanceShiftDefinitionsEntity {

    @Id
    @Column(name = "id")
    private UUID id;
    @Column(name = "tenant_id")
    private UUID tenantId;
    @Column(name = "code")
    private String code;
    @Column(name = "name")
    private String name;
    @Column(name = "catalog_shift_id")
    private UUID catalogShiftId;
    @Column(name = "start_time")
    private String startTime;
    @Column(name = "end_time")
    private String endTime;
    @Column(name = "grace_in_minutes")
    private Integer graceInMinutes;
    @Column(name = "grace_out_minutes")
    private Integer graceOutMinutes;
    @Column(name = "break_minutes")
    private Integer breakMinutes;
    @Column(name = "ot_grace_minutes")
    private Integer otGraceMinutes;
    @Column(name = "min_ot_minutes")
    private Integer minOtMinutes;
    @Column(name = "working_minutes")
    private Integer workingMinutes;
    @Column(name = "is_active")
    private Boolean isActive;
    @Column(name = "created_at")
    private java.time.Instant createdAt;
    @Column(name = "updated_at")
    private java.time.Instant updatedAt;

    public AttendanceShiftDefinitionsEntity() {}

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public UUID getTenantId() { return tenantId; }
    public void setTenantId(UUID tenantId) { this.tenantId = tenantId; }

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public UUID getCatalogShiftId() { return catalogShiftId; }
    public void setCatalogShiftId(UUID catalogShiftId) { this.catalogShiftId = catalogShiftId; }

    public String getStartTime() { return startTime; }
    public void setStartTime(String startTime) { this.startTime = startTime; }

    public String getEndTime() { return endTime; }
    public void setEndTime(String endTime) { this.endTime = endTime; }

    public Integer getGraceInMinutes() { return graceInMinutes; }
    public void setGraceInMinutes(Integer graceInMinutes) { this.graceInMinutes = graceInMinutes; }

    public Integer getGraceOutMinutes() { return graceOutMinutes; }
    public void setGraceOutMinutes(Integer graceOutMinutes) { this.graceOutMinutes = graceOutMinutes; }

    public Integer getBreakMinutes() { return breakMinutes; }
    public void setBreakMinutes(Integer breakMinutes) { this.breakMinutes = breakMinutes; }

    public Integer getOtGraceMinutes() { return otGraceMinutes; }
    public void setOtGraceMinutes(Integer otGraceMinutes) { this.otGraceMinutes = otGraceMinutes; }

    public Integer getMinOtMinutes() { return minOtMinutes; }
    public void setMinOtMinutes(Integer minOtMinutes) { this.minOtMinutes = minOtMinutes; }

    public Integer getWorkingMinutes() { return workingMinutes; }
    public void setWorkingMinutes(Integer workingMinutes) { this.workingMinutes = workingMinutes; }

    public Boolean getIsActive() { return isActive; }
    public void setIsActive(Boolean isActive) { this.isActive = isActive; }

    public java.time.Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(java.time.Instant createdAt) { this.createdAt = createdAt; }

    public java.time.Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(java.time.Instant updatedAt) { this.updatedAt = updatedAt; }
}
