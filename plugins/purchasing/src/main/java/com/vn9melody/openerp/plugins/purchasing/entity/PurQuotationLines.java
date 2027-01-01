package com.vn9melody.openerp.plugins.purchasing.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.UUID;

/** Purchasing entity PurQuotationLines -> pur_quotation_lines. Registered in Entity Registry (moduleKey="purchasing"). */
@Entity
@Table(name = "pur_quotation_lines")
@RegisterEntity(
    entityName = "PurQuotationLines",
    moduleKey = "purchasing",
    table = "pur_quotation_lines",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.purchasing.repository.PurQuotationLinesRepository",
    fields = {"id", "tenantId", "quotationId", "rfqLineId", "quotedUomCode", "uomFactor", "quotedUnitPrice", "baseUnitPrice", "discountPct", "taxRate", "effectiveLandedUnitPrice", "isAwarded", "isDemoData"}
)
public class PurQuotationLines {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "quotation_id")
    public UUID quotationId;
    @Column(name = "rfq_line_id")
    public UUID rfqLineId;
    @Column(name = "quoted_uom_code")
    public String quotedUomCode;
    @Column(name = "uom_factor")
    public BigDecimal uomFactor;
    @Column(name = "quoted_unit_price")
    public BigDecimal quotedUnitPrice;
    @Column(name = "base_unit_price")
    public BigDecimal baseUnitPrice;
    @Column(name = "discount_pct")
    public BigDecimal discountPct;
    @Column(name = "tax_rate")
    public BigDecimal taxRate;
    @Column(name = "effective_landed_unit_price")
    public BigDecimal effectiveLandedUnitPrice;
    @Column(name = "is_awarded")
    public Boolean isAwarded;
    @Column(name = "is_demo_data")
    public Boolean isDemoData;

    public PurQuotationLines() {
    }
}
