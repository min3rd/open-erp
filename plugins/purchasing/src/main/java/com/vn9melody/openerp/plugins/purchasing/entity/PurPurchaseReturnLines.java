package com.vn9melody.openerp.plugins.purchasing.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.UUID;

/** Purchasing entity PurPurchaseReturnLines -> pur_purchase_return_lines. Registered in Entity Registry (moduleKey="purchasing"). */
@Entity
@Table(name = "pur_purchase_return_lines")
@RegisterEntity(
    entityName = "PurPurchaseReturnLines",
    moduleKey = "purchasing",
    table = "pur_purchase_return_lines",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.purchasing.repository.PurPurchaseReturnLinesRepository",
    fields = {"id", "tenantId", "returnId", "poLineId", "skuId", "returnQty", "unitPriceSnapshot", "lineAmount", "conditionCode", "isDemoData"}
)
public class PurPurchaseReturnLines {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "return_id")
    public UUID returnId;
    @Column(name = "po_line_id")
    public UUID poLineId;
    @Column(name = "sku_id")
    public UUID skuId;
    @Column(name = "return_qty")
    public BigDecimal returnQty;
    @Column(name = "unit_price_snapshot")
    public BigDecimal unitPriceSnapshot;
    @Column(name = "line_amount")
    public BigDecimal lineAmount;
    @Column(name = "condition_code")
    public String conditionCode;
    @Column(name = "is_demo_data")
    public Boolean isDemoData;

    public PurPurchaseReturnLines() {
    }
}
