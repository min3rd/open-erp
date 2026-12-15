package com.vn9melody.openerp.plugins.inventory.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** Sprint 13 entity: AvcoCostHistory -> avco_cost_history. Registered in Entity Registry. */
@Entity
@Table(name = "avco_cost_history")
@RegisterEntity(
    entityName = "AvcoCostHistory",
    pluginId = "inventory",
    table = "avco_cost_history",
    schemaPattern = "^tenant_[0-9a-f]{8}_inventory$",
    repositorySignature = "com.vn9melody.openerp.plugins.inventory.repository.AvcoCostHistoryRepository",
    fields = {"tenantId", "skuId", "ledgerId", "voucherId", "movementAt", "qtyBefore", "costBefore", "qtyDelta", "costIn", "avcoAfter", "valueAfter", "createdAt"}
)
public class AvcoCostHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    public Long id;

    @Column(name = "tenant_id")
    public UUID tenantId;

    @Column(name = "sku_id")
    public UUID skuId;

    @Column(name = "ledger_id")
    public Long ledgerId;

    @Column(name = "voucher_id")
    public UUID voucherId;

    @Column(name = "movement_at")
    public Instant movementAt;

    @Column(name = "qty_before")
    public BigDecimal qtyBefore;

    @Column(name = "cost_before")
    public BigDecimal costBefore;

    @Column(name = "qty_delta")
    public BigDecimal qtyDelta;

    @Column(name = "cost_in")
    public BigDecimal costIn;

    @Column(name = "avco_after")
    public BigDecimal avcoAfter;

    @Column(name = "value_after")
    public BigDecimal valueAfter;

    @Column(name = "created_at")
    public Instant createdAt;

    public AvcoCostHistory() {
    }
}
