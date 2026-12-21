package com.vn9melody.openerp.plugins.inventory.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** Sprint 13 entity: WarehouseRack -> warehouse_racks. Registered in Entity Registry. */
@Entity
@Table(name = "warehouse_racks")
@RegisterEntity(
    entityName = "WarehouseRack",
    moduleKey = "inventory",
    table = "warehouse_racks",
    repositorySignature = "com.vn9melody.openerp.plugins.inventory.repository.WarehouseRackRepository",
    fields = {"tenantId", "warehouseId", "zoneId", "code", "name", "sortOrder", "gridRow", "createdAt"}
)
public class WarehouseRack {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;

    @Column(name = "tenant_id")
    public UUID tenantId;

    @Column(name = "warehouse_id")
    public UUID warehouseId;

    @Column(name = "zone_id")
    public UUID zoneId;

    @Column(name = "code")
    public String code;

    @Column(name = "name")
    public String name;

    @Column(name = "sort_order")
    public int sortOrder;

    /** Rework 5 / DES-DB-S13-004: 1-based rack row inside zone grid (nullable). */
    @Column(name = "grid_row")
    public Integer gridRow;

    @Column(name = "created_at")
    public Instant createdAt;

    public WarehouseRack() {
    }
}
