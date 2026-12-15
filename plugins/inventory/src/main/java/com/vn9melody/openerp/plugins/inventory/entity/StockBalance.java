package com.vn9melody.openerp.plugins.inventory.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** Sprint 13 entity: StockBalance -> stock_balances. Registered in Entity Registry. */
@Entity
@Table(name = "stock_balances")
@RegisterEntity(
    entityName = "StockBalance",
    pluginId = "inventory",
    table = "stock_balances",
    schemaPattern = "^tenant_[0-9a-f]{8}_inventory$",
    repositorySignature = "com.vn9melody.openerp.plugins.inventory.repository.StockBalanceRepository",
    fields = {"tenantId", "warehouseId", "binId", "skuId", "lotId", "onHandQty", "reservedQty", "availableQty", "inTransitQty", "incomingQty", "avcoCost", "stockValue", "updatedAt"}
)
public class StockBalance {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;

    @Column(name = "tenant_id")
    public UUID tenantId;

    @Column(name = "warehouse_id")
    public UUID warehouseId;

    @Column(name = "bin_id")
    public UUID binId;

    @Column(name = "sku_id")
    public UUID skuId;

    @Column(name = "lot_id")
    public UUID lotId;

    @Column(name = "on_hand_qty")
    public BigDecimal onHandQty;

    @Column(name = "reserved_qty")
    public BigDecimal reservedQty;

    @Column(name = "available_qty")
    public BigDecimal availableQty;

    @Column(name = "in_transit_qty")
    public BigDecimal inTransitQty;

    @Column(name = "incoming_qty")
    public BigDecimal incomingQty;

    @Column(name = "avco_cost")
    public BigDecimal avcoCost;

    @Column(name = "stock_value")
    public BigDecimal stockValue;

    @Column(name = "updated_at")
    public Instant updatedAt;

    public StockBalance() {
    }
}
