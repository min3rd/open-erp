package com.vn9melody.openerp.plugins.purchasing.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.UUID;

/** Purchasing entity PurRequisitionLines -> pur_requisition_lines. Registered in Entity Registry (moduleKey="purchasing"). */
@Entity
@Table(name = "pur_requisition_lines")
@RegisterEntity(
    entityName = "PurRequisitionLines",
    moduleKey = "purchasing",
    table = "pur_requisition_lines",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.purchasing.repository.PurRequisitionLinesRepository",
    fields = {"id", "tenantId", "prId", "lineNo", "itemType", "skuId", "itemName", "uomCode", "baseUomCode", "uomFactor", "qty", "baseQty", "orderedQty", "estimatedUnitPrice", "costCenterCode", "expenseCategoryCode", "suggestedSupplierId", "isDemoData"}
)
public class PurRequisitionLines {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "pr_id")
    public UUID prId;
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
    @Column(name = "qty")
    public BigDecimal qty;
    @Column(name = "base_qty")
    public BigDecimal baseQty;
    @Column(name = "ordered_qty")
    public BigDecimal orderedQty;
    @Column(name = "estimated_unit_price")
    public BigDecimal estimatedUnitPrice;
    @Column(name = "cost_center_code")
    public String costCenterCode;
    @Column(name = "expense_category_code")
    public String expenseCategoryCode;
    @Column(name = "suggested_supplier_id")
    public UUID suggestedSupplierId;
    @Column(name = "is_demo_data")
    public Boolean isDemoData;

    public PurRequisitionLines() {
    }
}
