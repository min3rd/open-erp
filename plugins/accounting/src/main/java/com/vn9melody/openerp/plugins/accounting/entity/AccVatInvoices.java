package com.vn9melody.openerp.plugins.accounting.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** Accounting entity AccVatInvoices -> acc_vat_invoices. Registered in Entity Registry (moduleKey="accounting"). */
@Entity
@Table(name = "acc_vat_invoices")
@RegisterEntity(
    entityName = "AccVatInvoices",
    moduleKey = "accounting",
    table = "acc_vat_invoices",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.accounting.repository.AccVatInvoicesRepository",
    fields = {"id", "tenantId", "direction", "partnerTaxCode", "partnerName", "invoiceSeries", "invoiceNumber", "invoiceDate", "taxCode", "amountBeforeTax", "vatAmount", "sourceDocId", "refInvoiceId", "adjustmentType", "periodKey", "isDemoData", "createdAt"}
)
public class AccVatInvoices {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "direction")
    public String direction;
    @Column(name = "partner_tax_code")
    public String partnerTaxCode;
    @Column(name = "partner_name")
    public String partnerName;
    @Column(name = "invoice_series")
    public String invoiceSeries;
    @Column(name = "invoice_number")
    public String invoiceNumber;
    @Column(name = "invoice_date")
    public LocalDate invoiceDate;
    @Column(name = "tax_code")
    public String taxCode;
    @Column(name = "amount_before_tax")
    public BigDecimal amountBeforeTax;
    @Column(name = "vat_amount")
    public BigDecimal vatAmount;
    @Column(name = "source_doc_id")
    public UUID sourceDocId;
    @Column(name = "ref_invoice_id")
    public UUID refInvoiceId;
    @Column(name = "adjustment_type")
    public String adjustmentType;
    @Column(name = "period_key")
    public String periodKey;
    @Column(name = "is_demo_data")
    public Boolean isDemoData;
    @Column(name = "created_at")
    public Instant createdAt;

    public AccVatInvoices() {
    }
}
