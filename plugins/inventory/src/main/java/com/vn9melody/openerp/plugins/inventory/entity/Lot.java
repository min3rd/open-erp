package com.vn9melody.openerp.plugins.inventory.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import com.vn9melody.openerp.plugins.inventory.api.InventoryCostStatus;
import com.vn9melody.openerp.plugins.inventory.api.InventoryLotQcStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** Sprint 13 entity: Lot -> lots. Registered in Entity Registry. */
@Entity
@Table(name = "lots")
@RegisterEntity(
    entityName = "Lot",
    pluginId = "inventory",
    table = "lots",
    schemaPattern = "^tenant_[0-9a-f]{8}_inventory$",
    repositorySignature = "com.vn9melody.openerp.plugins.inventory.repository.LotRepository",
    fields = {"tenantId", "skuId", "lotNo", "mfgDate", "expiryDate", "unitCost", "costStatus", "qcStatus", "isActive", "createdAt"}
)
public class Lot {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;

    @Column(name = "tenant_id")
    public UUID tenantId;

    @Column(name = "sku_id")
    public UUID skuId;

    @Column(name = "lot_no")
    public String lotNo;

    @Column(name = "mfg_date")
    public LocalDate mfgDate;

    @Column(name = "expiry_date")
    public LocalDate expiryDate;

    @Column(name = "unit_cost")
    public BigDecimal unitCost;

    @Enumerated(EnumType.STRING)
        @Column(name = "cost_status")
    public InventoryCostStatus costStatus;

    @Enumerated(EnumType.STRING)
        @Column(name = "qc_status")
    public InventoryLotQcStatus qcStatus;

    @Column(name = "is_active")
    public boolean isActive;

    @Column(name = "created_at")
    public Instant createdAt;

    public Lot() {
    }
}
