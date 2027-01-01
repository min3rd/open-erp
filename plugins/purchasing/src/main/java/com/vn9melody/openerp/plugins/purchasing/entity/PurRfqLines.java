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

/** Purchasing entity PurRfqLines -> pur_rfq_lines. Registered in Entity Registry (moduleKey="purchasing"). */
@Entity
@Table(name = "pur_rfq_lines")
@RegisterEntity(
    entityName = "PurRfqLines",
    moduleKey = "purchasing",
    table = "pur_rfq_lines",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.purchasing.repository.PurRfqLinesRepository",
    fields = {"id", "tenantId", "rfqId", "lineNo", "itemType", "skuId", "itemName", "baseUomCode", "qty", "sourcePrLineIds", "awardedSupplierId", "awardedQuotationLineId", "isDemoData"}
)
public class PurRfqLines {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "rfq_id")
    public UUID rfqId;
    @Column(name = "line_no")
    public Integer lineNo;
    @Column(name = "item_type")
    public String itemType;
    @Column(name = "sku_id")
    public UUID skuId;
    @Column(name = "item_name")
    public String itemName;
    @Column(name = "base_uom_code")
    public String baseUomCode;
    @Column(name = "qty")
    public BigDecimal qty;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "source_pr_line_ids")
    public JsonNode sourcePrLineIds;
    @Column(name = "awarded_supplier_id")
    public UUID awardedSupplierId;
    @Column(name = "awarded_quotation_line_id")
    public UUID awardedQuotationLineId;
    @Column(name = "is_demo_data")
    public Boolean isDemoData;

    public PurRfqLines() {
    }
}
