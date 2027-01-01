package com.vn9melody.openerp.plugins.purchasing.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.UUID;

/** Purchasing entity PurVendorPricelistTiers -> pur_vendor_pricelist_tiers. Registered in Entity Registry (moduleKey="purchasing"). */
@Entity
@Table(name = "pur_vendor_pricelist_tiers")
@RegisterEntity(
    entityName = "PurVendorPricelistTiers",
    moduleKey = "purchasing",
    table = "pur_vendor_pricelist_tiers",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.purchasing.repository.PurVendorPricelistTiersRepository",
    fields = {"id", "tenantId", "pricelistId", "minQty", "maxQty", "unitPrice", "discountPct", "isDemoData"}
)
public class PurVendorPricelistTiers {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "pricelist_id")
    public UUID pricelistId;
    @Column(name = "min_qty")
    public BigDecimal minQty;
    @Column(name = "max_qty")
    public BigDecimal maxQty;
    @Column(name = "unit_price")
    public BigDecimal unitPrice;
    @Column(name = "discount_pct")
    public BigDecimal discountPct;
    @Column(name = "is_demo_data")
    public Boolean isDemoData;

    public PurVendorPricelistTiers() {
    }
}
