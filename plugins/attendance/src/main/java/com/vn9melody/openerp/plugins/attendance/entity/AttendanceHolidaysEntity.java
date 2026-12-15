package com.vn9melody.openerp.plugins.attendance.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

/** Real framework entity for plugin-owned table {@code plg_attendance_holidays}. Table/column names are
 * fixed compile-time mappings (ADR-S21-004 1.3 section 14.1.4 step 3); no manifest
 * string descriptor and no caller-supplied identifier. Schema is resolved by the
 * SPI persistence unit from the authenticated (tenant, plugin) pair. */
@Entity
@Table(name = "plg_attendance_holidays")
@RegisterEntity(
    entityName = "AttendanceHolidays",
    pluginId = "attendance",
    table = "plg_attendance_holidays",
    schemaPattern = "^tenant_[0-9a-f]{8}_attendance$",
    repositorySignature = "com.vn9melody.openerp.plugins.attendance.repository.AttendanceHolidaysRepository",
    fields = {"id", "tenantId", "name", "holidayDate", "recurringAnnual", "createdAt", "updatedAt"},
    publicFields = {"id", "tenantId", "name", "holidayDate", "recurringAnnual", "createdAt"}
)
public class AttendanceHolidaysEntity {

    @Id
    @Column(name = "id")
    private UUID id;
    @Column(name = "tenant_id")
    private UUID tenantId;
    @Column(name = "name")
    private String name;
    @Column(name = "holiday_date")
    private java.time.LocalDate holidayDate;
    @Column(name = "recurring_annual")
    private Boolean recurringAnnual;
    @Column(name = "created_at")
    private java.time.Instant createdAt;
    @Column(name = "updated_at")
    private java.time.Instant updatedAt;

    public AttendanceHolidaysEntity() {}

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public UUID getTenantId() { return tenantId; }
    public void setTenantId(UUID tenantId) { this.tenantId = tenantId; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public java.time.LocalDate getHolidayDate() { return holidayDate; }
    public void setHolidayDate(java.time.LocalDate holidayDate) { this.holidayDate = holidayDate; }

    public Boolean getRecurringAnnual() { return recurringAnnual; }
    public void setRecurringAnnual(Boolean recurringAnnual) { this.recurringAnnual = recurringAnnual; }

    public java.time.Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(java.time.Instant createdAt) { this.createdAt = createdAt; }

    public java.time.Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(java.time.Instant updatedAt) { this.updatedAt = updatedAt; }
}
