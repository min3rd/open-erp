package com.vn9melody.openerp.plugins.inventory.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import com.vn9melody.openerp.plugins.inventory.api.InventorySerialStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** Sprint 13 entity: Serial -> serials. Registered in Entity Registry. */
@Entity
@Table(name = "serials")
@RegisterEntity(
    entityName = "Serial",
    pluginId = "inventory",
    table = "serials",
    schemaPattern = "^tenant_[0-9a-f]{8}_inventory$",
    repositorySignature = "com.vn9melody.openerp.plugins.inventory.repository.SerialRepository",
    fields = {"tenantId", "skuId", "serialNo", "lotId", "status", "currentWarehouseId", "currentBinId", "voucherId", "createdAt"}
)
public class Serial {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;

    @Column(name = "tenant_id")
    public UUID tenantId;

    @Column(name = "sku_id")
    public UUID skuId;

    @Column(name = "serial_no")
    public String serialNo;

    @Column(name = "lot_id")
    public UUID lotId;

    @Enumerated(EnumType.STRING)
        @Column(name = "status")
    public InventorySerialStatus status;

    @Column(name = "current_warehouse_id")
    public UUID currentWarehouseId;

    @Column(name = "current_bin_id")
    public UUID currentBinId;

    @Column(name = "voucher_id")
    public UUID voucherId;

    @Column(name = "created_at")
    public Instant createdAt;

    public Serial() {
    }
}
