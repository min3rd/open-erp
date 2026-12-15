package com.vn9melody.openerp.plugins.attendance.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.util.UUID;

/** Real framework entity for plugin-owned table {@code plg_attendance_settings}. Table/column names are
 * fixed compile-time mappings (ADR-S21-004 1.3 section 14.1.4 step 3); no manifest
 * string descriptor and no caller-supplied identifier. Schema is resolved by the
 * SPI persistence unit from the authenticated (tenant, plugin) pair. */
@Entity
@Table(name = "plg_attendance_settings")
@RegisterEntity(
    entityName = "AttendanceSettings",
    pluginId = "attendance",
    table = "plg_attendance_settings",
    schemaPattern = "^tenant_[0-9a-f]{8}_attendance$",
    repositorySignature = "com.vn9melody.openerp.plugins.attendance.repository.AttendanceSettingsRepository",
    fields = {"id", "tenantId", "hangingThresholdHours", "geofenceRadiusM", "defaultShiftDefinitionId", "mobileRequireGps", "kioskEnabled", "pushEnabled", "workWeek", "timezone", "updatedAt"},
    publicFields = {"id", "tenantId", "hangingThresholdHours", "geofenceRadiusM", "defaultShiftDefinitionId", "mobileRequireGps"}
)
public class AttendanceSettingsEntity {

    @Id
    @Column(name = "id")
    private UUID id;
    @Column(name = "tenant_id")
    private UUID tenantId;
    @Column(name = "hanging_threshold_hours")
    private Integer hangingThresholdHours;
    @Column(name = "geofence_radius_m")
    private Integer geofenceRadiusM;
    @Column(name = "default_shift_definition_id")
    private UUID defaultShiftDefinitionId;
    @Column(name = "mobile_require_gps")
    private Boolean mobileRequireGps;
    @Column(name = "kiosk_enabled")
    private Boolean kioskEnabled;
    @Column(name = "push_enabled")
    private Boolean pushEnabled;
    @Column(name = "work_week")
    @JdbcTypeCode(SqlTypes.JSON)
    private String workWeek;
    @Column(name = "timezone")
    private String timezone;
    @Column(name = "updated_at")
    private java.time.Instant updatedAt;

    public AttendanceSettingsEntity() {}

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public UUID getTenantId() { return tenantId; }
    public void setTenantId(UUID tenantId) { this.tenantId = tenantId; }

    public Integer getHangingThresholdHours() { return hangingThresholdHours; }
    public void setHangingThresholdHours(Integer hangingThresholdHours) { this.hangingThresholdHours = hangingThresholdHours; }

    public Integer getGeofenceRadiusM() { return geofenceRadiusM; }
    public void setGeofenceRadiusM(Integer geofenceRadiusM) { this.geofenceRadiusM = geofenceRadiusM; }

    public UUID getDefaultShiftDefinitionId() { return defaultShiftDefinitionId; }
    public void setDefaultShiftDefinitionId(UUID defaultShiftDefinitionId) { this.defaultShiftDefinitionId = defaultShiftDefinitionId; }

    public Boolean getMobileRequireGps() { return mobileRequireGps; }
    public void setMobileRequireGps(Boolean mobileRequireGps) { this.mobileRequireGps = mobileRequireGps; }

    public Boolean getKioskEnabled() { return kioskEnabled; }
    public void setKioskEnabled(Boolean kioskEnabled) { this.kioskEnabled = kioskEnabled; }

    public Boolean getPushEnabled() { return pushEnabled; }
    public void setPushEnabled(Boolean pushEnabled) { this.pushEnabled = pushEnabled; }

    public String getWorkWeek() { return workWeek; }
    public void setWorkWeek(String workWeek) { this.workWeek = workWeek; }

    public String getTimezone() { return timezone; }
    public void setTimezone(String timezone) { this.timezone = timezone; }

    public java.time.Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(java.time.Instant updatedAt) { this.updatedAt = updatedAt; }
}
