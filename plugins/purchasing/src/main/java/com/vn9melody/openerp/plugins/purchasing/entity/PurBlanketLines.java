package com.vn9melody.openerp.plugins.purchasing.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.UUID;

/** Purchasing entity PurBlanketLines -> pur_blanket_lines. Registered in Entity Registry (moduleKey="purchasing"). */
@Entity
@Table(name = "pur_blanket_lines")
@RegisterEntity(
    entityName = "PurBlanketLines",
    moduleKey = "purchasing",
    table = "pur_blanket_lines",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.purchasing.repository.PurBlanketLinesRepository",
    fields = {"id", "tenantId", "blanketId", "lineNo", "itemType", "skuId", "itemName", "uomCode", "agreedUnitPrice", "maxQty", "usedQty", "isDemoData"}
)
public class PurBlanketLines {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "blanket_id")
    public UUID blanketId;
    @Column(name = "line_no")
    public Integer lineNo;
    @Column(name = "item_type")
    public String itemType;
    @Column(name = "sku_id")
    public UUID skuId;
    @Column(name = "item_name")
    public String itemName;
    @Column(name = "uom_code")
    public String uomCode;
    @Column(name = "agreed_unit_price")
    public BigDecimal agreedUnitPrice;
    @Column(name = "max_qty")
    public BigDecimal maxQty;
    @Column(name = "used_qty")
    public BigDecimal usedQty;
    @Column(name = "is_demo_data")
    public Boolean isDemoData;

    public PurBlanketLines() {
    }
}
