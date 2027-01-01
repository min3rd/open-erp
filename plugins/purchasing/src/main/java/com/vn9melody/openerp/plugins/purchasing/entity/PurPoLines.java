package com.vn9melody.openerp.plugins.purchasing.entity;

import com.fasterxml.jackson.databind.JsonNode;
import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** Purchasing entity PurPoLines -> pur_po_lines. Registered in Entity Registry (moduleKey="purchasing"). */
@Entity
@Table(name = "pur_po_lines")
@RegisterEntity(
    entityName = "PurPoLines",
    moduleKey = "purchasing",
    table = "pur_po_lines",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.purchasing.repository.PurPoLinesRepository",
    fields = {"id", "tenantId", "poId", "lineNo", "itemType", "skuId", "itemName", "uomCode", "baseUomCode", "uomFactor", "orderedQty", "receivedQty", "acceptedQty", "qcFailedQty", "billedQty", "returnedQty", "unitPrice", "discountPct", "taxRate", "lineTotal", "sourcePrLineIds", "isDemoData"}
)
public class PurPoLines {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "po_id")
    public UUID poId;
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
    @Column(name = "base_uom_code")
    public String baseUomCode;
    @Column(name = "uom_factor")
    public BigDecimal uomFactor;
    @Column(name = "ordered_qty")
    public BigDecimal orderedQty;
    @Column(name = "received_qty")
    public BigDecimal receivedQty;
    @Column(name = "accepted_qty")
    public BigDecimal acceptedQty;
    @Column(name = "qc_failed_qty")
    public BigDecimal qcFailedQty;
    @Column(name = "billed_qty")
    public BigDecimal billedQty;
    @Column(name = "returned_qty")
    public BigDecimal returnedQty;
    @Column(name = "unit_price")
    public BigDecimal unitPrice;
    @Column(name = "discount_pct")
    public BigDecimal discountPct;
    @Column(name = "tax_rate")
    public BigDecimal taxRate;
    @Column(name = "line_total")
    public BigDecimal lineTotal;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "source_pr_line_ids")
    public JsonNode sourcePrLineIds;
    @Column(name = "is_demo_data")
    public Boolean isDemoData;

    public PurPoLines() {
    }
}
