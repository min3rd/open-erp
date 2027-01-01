package com.vn9melody.openerp.plugins.purchasing.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** Purchasing entity PurSupplierQuotations -> pur_supplier_quotations. Registered in Entity Registry (moduleKey="purchasing"). */
@Entity
@Table(name = "pur_supplier_quotations")
@RegisterEntity(
    entityName = "PurSupplierQuotations",
    moduleKey = "purchasing",
    table = "pur_supplier_quotations",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.purchasing.repository.PurSupplierQuotationsRepository",
    fields = {"id", "tenantId", "rfqId", "supplierId", "quoteNo", "quoteRound", "currencyCode", "leadTimeDays", "paymentTermCode", "shippingFee", "validUntil", "totalLandedAmount", "status", "isDemoData", "createdBy", "createdAt", "updatedAt"}
)
public class PurSupplierQuotations {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "rfq_id")
    public UUID rfqId;
    @Column(name = "supplier_id")
    public UUID supplierId;
    @Column(name = "quote_no")
    public String quoteNo;
    @Column(name = "quote_round")
    public Integer quoteRound;
    @Column(name = "currency_code")
    public String currencyCode;
    @Column(name = "lead_time_days")
    public Integer leadTimeDays;
    @Column(name = "payment_term_code")
    public String paymentTermCode;
    @Column(name = "shipping_fee")
    public BigDecimal shippingFee;
    @Column(name = "valid_until")
    public LocalDate validUntil;
    @Column(name = "total_landed_amount")
    public BigDecimal totalLandedAmount;
    @Column(name = "status")
    public String status;
    @Column(name = "is_demo_data")
    public Boolean isDemoData;
    @Column(name = "created_by")
    public UUID createdBy;
    @Column(name = "created_at")
    public Instant createdAt;
    @Column(name = "updated_at")
    public Instant updatedAt;

    public PurSupplierQuotations() {
    }
}
