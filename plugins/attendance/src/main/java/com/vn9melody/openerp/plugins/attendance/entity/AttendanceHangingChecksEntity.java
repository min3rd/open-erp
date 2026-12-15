package com.vn9melody.openerp.plugins.attendance.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

/** Real framework entity for plugin-owned table {@code plg_attendance_hanging_checks}. Table/column names are
 * fixed compile-time mappings (ADR-S21-004 1.3 section 14.1.4 step 3); no manifest
 * string descriptor and no caller-supplied identifier. Schema is resolved by the
 * SPI persistence unit from the authenticated (tenant, plugin) pair. */
@Entity
@Table(name = "plg_attendance_hanging_checks")
@RegisterEntity(
    entityName = "AttendanceHangingChecks",
    pluginId = "attendance",
    table = "plg_attendance_hanging_checks",
    schemaPattern = "^tenant_[0-9a-f]{8}_attendance$",
    repositorySignature = "com.vn9melody.openerp.plugins.attendance.repository.AttendanceHangingChecksRepository",
    fields = {"id", "tenantId", "logId", "detectedAt", "handledAt", "handledBy"},
    publicFields = {"id", "tenantId", "logId", "detectedAt", "handledAt", "handledBy"}
)
public class AttendanceHangingChecksEntity {

    @Id
    @Column(name = "id")
    private UUID id;
    @Column(name = "tenant_id")
    private UUID tenantId;
    @Column(name = "log_id")
    private UUID logId;
    @Column(name = "detected_at")
    private java.time.Instant detectedAt;
    @Column(name = "handled_at")
    private java.time.Instant handledAt;
    @Column(name = "handled_by")
    private UUID handledBy;

    public AttendanceHangingChecksEntity() {}

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public UUID getTenantId() { return tenantId; }
    public void setTenantId(UUID tenantId) { this.tenantId = tenantId; }

    public UUID getLogId() { return logId; }
    public void setLogId(UUID logId) { this.logId = logId; }

    public java.time.Instant getDetectedAt() { return detectedAt; }
    public void setDetectedAt(java.time.Instant detectedAt) { this.detectedAt = detectedAt; }

    public java.time.Instant getHandledAt() { return handledAt; }
    public void setHandledAt(java.time.Instant handledAt) { this.handledAt = handledAt; }

    public UUID getHandledBy() { return handledBy; }
    public void setHandledBy(UUID handledBy) { this.handledBy = handledBy; }
}
