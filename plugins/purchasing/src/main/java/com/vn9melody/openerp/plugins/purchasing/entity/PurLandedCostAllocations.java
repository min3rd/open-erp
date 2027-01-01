package com.vn9melody.openerp.plugins.purchasing.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.UUID;

/** Purchasing entity PurLandedCostAllocations -> pur_landed_cost_allocations. Registered in Entity Registry (moduleKey="purchasing"). */
@Entity
@Table(name = "pur_landed_cost_allocations")
@RegisterEntity(
    entityName = "PurLandedCostAllocations",
    moduleKey = "purchasing",
    table = "pur_landed_cost_allocations",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.purchasing.repository.PurLandedCostAllocationsRepository",
    fields = {"id", "tenantId", "lcvId", "grVoucherId", "grVoucherCode", "skuId", "baseValue", "allocatedAmount", "stockPortion", "cogsPortion", "isDemoData"}
)
public class PurLandedCostAllocations {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "lcv_id")
    public UUID lcvId;
    @Column(name = "gr_voucher_id")
    public UUID grVoucherId;
    @Column(name = "gr_voucher_code")
    public String grVoucherCode;
    @Column(name = "sku_id")
    public UUID skuId;
    @Column(name = "base_value")
    public BigDecimal baseValue;
    @Column(name = "allocated_amount")
    public BigDecimal allocatedAmount;
    @Column(name = "stock_portion")
    public BigDecimal stockPortion;
    @Column(name = "cogs_portion")
    public BigDecimal cogsPortion;
    @Column(name = "is_demo_data")
    public Boolean isDemoData;

    public PurLandedCostAllocations() {
    }
}
