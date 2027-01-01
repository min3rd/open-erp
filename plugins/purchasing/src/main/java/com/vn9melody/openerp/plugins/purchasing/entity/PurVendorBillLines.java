package com.vn9melody.openerp.plugins.purchasing.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.UUID;

/** Purchasing entity PurVendorBillLines -> pur_vendor_bill_lines. Registered in Entity Registry (moduleKey="purchasing"). */
@Entity
@Table(name = "pur_vendor_bill_lines")
@RegisterEntity(
    entityName = "PurVendorBillLines",
    moduleKey = "purchasing",
    table = "pur_vendor_bill_lines",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.purchasing.repository.PurVendorBillLinesRepository",
    fields = {"id", "tenantId", "billId", "poLineId", "skuId", "itemName", "billedUomCode", "uomFactor", "billedQty", "baseBilledQty", "billedUnitPrice", "baseUnitPrice", "poUnitPriceSnapshot", "acceptedQtySnapshot", "qtyVariance", "priceVariancePct", "lineMatchResult", "taxRate", "lineTotal", "isDemoData"}
)
public class PurVendorBillLines {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "bill_id")
    public UUID billId;
    @Column(name = "po_line_id")
    public UUID poLineId;
    @Column(name = "sku_id")
    public UUID skuId;
    @Column(name = "item_name")
    public String itemName;
    @Column(name = "billed_uom_code")
    public String billedUomCode;
    @Column(name = "uom_factor")
    public BigDecimal uomFactor;
    @Column(name = "billed_qty")
    public BigDecimal billedQty;
    @Column(name = "base_billed_qty")
    public BigDecimal baseBilledQty;
    @Column(name = "billed_unit_price")
    public BigDecimal billedUnitPrice;
    @Column(name = "base_unit_price")
    public BigDecimal baseUnitPrice;
    @Column(name = "po_unit_price_snapshot")
    public BigDecimal poUnitPriceSnapshot;
    @Column(name = "accepted_qty_snapshot")
    public BigDecimal acceptedQtySnapshot;
    @Column(name = "qty_variance")
    public BigDecimal qtyVariance;
    @Column(name = "price_variance_pct")
    public BigDecimal priceVariancePct;
    @Column(name = "line_match_result")
    public String lineMatchResult;
    @Column(name = "tax_rate")
    public BigDecimal taxRate;
    @Column(name = "line_total")
    public BigDecimal lineTotal;
    @Column(name = "is_demo_data")
    public Boolean isDemoData;

    public PurVendorBillLines() {
    }
}
