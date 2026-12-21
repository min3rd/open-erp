package com.vn9melody.openerp.plugins.inventory.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** Sprint 13 entity: WarehouseBin -> warehouse_bins. Registered in Entity Registry. */
@Entity
@Table(name = "warehouse_bins")
@RegisterEntity(
    entityName = "WarehouseBin",
    moduleKey = "inventory",
    table = "warehouse_bins",
    repositorySignature = "com.vn9melody.openerp.plugins.inventory.repository.WarehouseBinRepository",
    fields = {"tenantId", "warehouseId", "zoneId", "rackId", "code", "name", "isDefault", "isFrozen", "isActive", "gridRow", "gridCol", "gridLevel", "createdAt"}
)
public class WarehouseBin {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;

    @Column(name = "tenant_id")
    public UUID tenantId;

    @Column(name = "warehouse_id")
    public UUID warehouseId;

    @Column(name = "zone_id")
    public UUID zoneId;

    @Column(name = "rack_id")
    public UUID rackId;

    @Column(name = "code")
    public String code;

    @Column(name = "name")
    public String name;

    @Column(name = "is_default")
    public boolean isDefault;

    @Column(name = "is_frozen")
    public boolean isFrozen;

    @Column(name = "is_active")
    public boolean isActive;

    /** Rework 5 / DES-DB-S13-004: 2D grid slot inside zone (nullable, paired row/col). */
    @Column(name = "grid_row")
    public Integer gridRow;

    @Column(name = "grid_col")
    public Integer gridCol;

    @Column(name = "grid_level")
    public Integer gridLevel;

    @Column(name = "created_at")
    public Instant createdAt;

    public WarehouseBin() {
    }
}
