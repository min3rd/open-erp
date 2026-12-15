package com.vn9melody.openerp.plugins.attendance.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

/** Real framework entity for plugin-owned table {@code plg_attendance_devices}. Table/column names are
 * fixed compile-time mappings (ADR-S21-004 1.3 section 14.1.4 step 3); no manifest
 * string descriptor and no caller-supplied identifier. Schema is resolved by the
 * SPI persistence unit from the authenticated (tenant, plugin) pair. */
@Entity
@Table(name = "plg_attendance_devices")
@RegisterEntity(
    entityName = "AttendanceDevices",
    pluginId = "attendance",
    table = "plg_attendance_devices",
    schemaPattern = "^tenant_[0-9a-f]{8}_attendance$",
    repositorySignature = "com.vn9melody.openerp.plugins.attendance.repository.AttendanceDevicesRepository",
    fields = {"id", "tenantId", "name", "deviceType", "branchId", "deviceCode", "pinHash", "ingestSecretHash", "secretRotatedAt", "lockedUntil", "isActive", "createdAt", "updatedAt", "publicToken"},
    publicFields = {"id", "tenantId", "name", "deviceType", "branchId", "deviceCode"}
)
public class AttendanceDevicesEntity {

    @Id
    @Column(name = "id")
    private UUID id;
    @Column(name = "tenant_id")
    private UUID tenantId;
    @Column(name = "name")
    private String name;
    @Column(name = "device_type")
    private String deviceType;
    @Column(name = "branch_id")
    private UUID branchId;
    @Column(name = "device_code")
    private String deviceCode;
    @Column(name = "pin_hash")
    private String pinHash;
    @Column(name = "ingest_secret_hash")
    private String ingestSecretHash;
    @Column(name = "secret_rotated_at")
    private java.time.Instant secretRotatedAt;
    @Column(name = "locked_until")
    private java.time.Instant lockedUntil;
    @Column(name = "is_active")
    private Boolean isActive;
    @Column(name = "created_at")
    private java.time.Instant createdAt;
    @Column(name = "updated_at")
    private java.time.Instant updatedAt;
    @Column(name = "public_token")
    private String publicToken;

    public AttendanceDevicesEntity() {}

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public UUID getTenantId() { return tenantId; }
    public void setTenantId(UUID tenantId) { this.tenantId = tenantId; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getDeviceType() { return deviceType; }
    public void setDeviceType(String deviceType) { this.deviceType = deviceType; }

    public UUID getBranchId() { return branchId; }
    public void setBranchId(UUID branchId) { this.branchId = branchId; }

    public String getDeviceCode() { return deviceCode; }
    public void setDeviceCode(String deviceCode) { this.deviceCode = deviceCode; }

    public String getPinHash() { return pinHash; }
    public void setPinHash(String pinHash) { this.pinHash = pinHash; }

    public String getIngestSecretHash() { return ingestSecretHash; }
    public void setIngestSecretHash(String ingestSecretHash) { this.ingestSecretHash = ingestSecretHash; }

    public java.time.Instant getSecretRotatedAt() { return secretRotatedAt; }
    public void setSecretRotatedAt(java.time.Instant secretRotatedAt) { this.secretRotatedAt = secretRotatedAt; }

    public java.time.Instant getLockedUntil() { return lockedUntil; }
    public void setLockedUntil(java.time.Instant lockedUntil) { this.lockedUntil = lockedUntil; }

    public Boolean getIsActive() { return isActive; }
    public void setIsActive(Boolean isActive) { this.isActive = isActive; }

    public java.time.Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(java.time.Instant createdAt) { this.createdAt = createdAt; }

    public java.time.Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(java.time.Instant updatedAt) { this.updatedAt = updatedAt; }

    public String getPublicToken() { return publicToken; }
    public void setPublicToken(String publicToken) { this.publicToken = publicToken; }
}
