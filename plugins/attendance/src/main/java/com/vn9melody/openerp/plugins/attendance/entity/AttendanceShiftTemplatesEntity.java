package com.vn9melody.openerp.plugins.attendance.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.util.UUID;

/** Real framework entity for plugin-owned table {@code plg_attendance_shift_templates}. Table/column names are
 * fixed compile-time mappings (ADR-S21-004 1.3 section 14.1.4 step 3); no manifest
 * string descriptor and no caller-supplied identifier. Schema is resolved by the
 * SPI persistence unit from the authenticated (tenant, plugin) pair. */
@Entity
@Table(name = "plg_attendance_shift_templates")
@RegisterEntity(
    entityName = "AttendanceShiftTemplates",
    pluginId = "attendance",
    table = "plg_attendance_shift_templates",
    schemaPattern = "^tenant_[0-9a-f]{8}_attendance$",
    repositorySignature = "com.vn9melody.openerp.plugins.attendance.repository.AttendanceShiftTemplatesRepository",
    fields = {"id", "tenantId", "scopeType", "scopeId", "name", "effectiveFrom", "effectiveTo", "week", "isActive", "createdAt", "updatedAt"},
    publicFields = {"id", "tenantId", "scopeType", "scopeId", "name", "effectiveFrom"}
)
public class AttendanceShiftTemplatesEntity {

    @Id
    @Column(name = "id")
    private UUID id;
    @Column(name = "tenant_id")
    private UUID tenantId;
    @Column(name = "scope_type")
    private String scopeType;
    @Column(name = "scope_id")
    private UUID scopeId;
    @Column(name = "name")
    private String name;
    @Column(name = "effective_from")
    private java.time.LocalDate effectiveFrom;
    @Column(name = "effective_to")
    private java.time.LocalDate effectiveTo;
    @Column(name = "week")
    @JdbcTypeCode(SqlTypes.JSON)
    private String week;
    @Column(name = "is_active")
    private Boolean isActive;
    @Column(name = "created_at")
    private java.time.Instant createdAt;
    @Column(name = "updated_at")
    private java.time.Instant updatedAt;

    public AttendanceShiftTemplatesEntity() {}

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public UUID getTenantId() { return tenantId; }
    public void setTenantId(UUID tenantId) { this.tenantId = tenantId; }

    public String getScopeType() { return scopeType; }
    public void setScopeType(String scopeType) { this.scopeType = scopeType; }

    public UUID getScopeId() { return scopeId; }
    public void setScopeId(UUID scopeId) { this.scopeId = scopeId; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public java.time.LocalDate getEffectiveFrom() { return effectiveFrom; }
    public void setEffectiveFrom(java.time.LocalDate effectiveFrom) { this.effectiveFrom = effectiveFrom; }

    public java.time.LocalDate getEffectiveTo() { return effectiveTo; }
    public void setEffectiveTo(java.time.LocalDate effectiveTo) { this.effectiveTo = effectiveTo; }

    public String getWeek() { return week; }
    public void setWeek(String week) { this.week = week; }

    public Boolean getIsActive() { return isActive; }
    public void setIsActive(Boolean isActive) { this.isActive = isActive; }

    public java.time.Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(java.time.Instant createdAt) { this.createdAt = createdAt; }

    public java.time.Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(java.time.Instant updatedAt) { this.updatedAt = updatedAt; }
}
