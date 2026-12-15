package com.vn9melody.openerp.plugins.inventory.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import com.vn9melody.openerp.plugins.inventory.api.InventoryMovementType;
import com.vn9melody.openerp.plugins.inventory.api.InventoryVoucherType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** Sprint 13 entity: StockLedgerEntry -> stock_ledger_entries. Registered in Entity Registry. */
@Entity
@Table(name = "stock_ledger_entries")
@RegisterEntity(
    entityName = "StockLedgerEntry",
    pluginId = "inventory",
    table = "stock_ledger_entries",
    schemaPattern = "^tenant_[0-9a-f]{8}_inventory$",
    repositorySignature = "com.vn9melody.openerp.plugins.inventory.repository.StockLedgerEntryRepository",
    fields = {"tenantId", "postingAt", "postedAt", "warehouseId", "binId", "skuId", "lotId", "serialId", "qtyDelta", "qtyAfter", "unitCost", "valueDelta", "movementType", "voucherType", "voucherId", "voucherLineId", "referenceType", "referenceCode", "referenceId", "reversalOfId", "lineageHash", "idempotencyKey", "createdBy"}
)
public class StockLedgerEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    public Long id;

    @Column(name = "tenant_id")
    public UUID tenantId;

    @Column(name = "posting_at")
    public Instant postingAt;

    @Column(name = "posted_at")
    public Instant postedAt;

    @Column(name = "warehouse_id")
    public UUID warehouseId;

    @Column(name = "bin_id")
    public UUID binId;

    @Column(name = "sku_id")
    public UUID skuId;

    @Column(name = "lot_id")
    public UUID lotId;

    @Column(name = "serial_id")
    public UUID serialId;

    @Column(name = "qty_delta")
    public BigDecimal qtyDelta;

    @Column(name = "qty_after")
    public BigDecimal qtyAfter;

    @Column(name = "unit_cost")
    public BigDecimal unitCost;

    @Column(name = "value_delta")
    public BigDecimal valueDelta;

    @Enumerated(EnumType.STRING)
        @Column(name = "movement_type")
    public InventoryMovementType movementType;

    @Enumerated(EnumType.STRING)
        @Column(name = "voucher_type")
    public InventoryVoucherType voucherType;

    @Column(name = "voucher_id")
    public UUID voucherId;

    @Column(name = "voucher_line_id")
    public UUID voucherLineId;

    @Column(name = "reference_type")
    public String referenceType;

    @Column(name = "reference_code")
    public String referenceCode;

    @Column(name = "reference_id")
    public UUID referenceId;

    @Column(name = "reversal_of_id")
    public UUID reversalOfId;

    @Column(name = "lineage_hash")
    public String lineageHash;

    @Column(name = "idempotency_key")
    public String idempotencyKey;

    @Column(name = "created_by")
    public UUID createdBy;

    public StockLedgerEntry() {
    }
}
