package com.vn9melody.openerp.plugins.purchasing.entity;

import com.fasterxml.jackson.databind.JsonNode;
import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** Purchasing entity PurVendorBills -> pur_vendor_bills. Registered in Entity Registry (moduleKey="purchasing"). */
@Entity
@Table(name = "pur_vendor_bills")
@RegisterEntity(
    entityName = "PurVendorBills",
    moduleKey = "purchasing",
    table = "pur_vendor_bills",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.purchasing.repository.PurVendorBillsRepository",
    fields = {"id", "tenantId", "billCode", "supplierId", "poId", "invoiceSeries", "invoiceNumber", "invoiceDate", "dueDate", "subtotal", "taxTotal", "grandTotal", "paidAmount", "matchStatus", "status", "overrideReason", "overrideByUserId", "isDemoData", "formId", "formVersion", "customFieldsData", "createdBy", "createdAt", "updatedBy", "updatedAt"}
)
public class PurVendorBills {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "bill_code")
    public String billCode;
    @Column(name = "supplier_id")
    public UUID supplierId;
    @Column(name = "po_id")
    public UUID poId;
    @Column(name = "invoice_series")
    public String invoiceSeries;
    @Column(name = "invoice_number")
    public String invoiceNumber;
    @Column(name = "invoice_date")
    public LocalDate invoiceDate;
    @Column(name = "due_date")
    public LocalDate dueDate;
    @Column(name = "subtotal")
    public BigDecimal subtotal;
    @Column(name = "tax_total")
    public BigDecimal taxTotal;
    @Column(name = "grand_total")
    public BigDecimal grandTotal;
    @Column(name = "paid_amount")
    public BigDecimal paidAmount;
    @Column(name = "match_status")
    public String matchStatus;
    @Column(name = "status")
    public String status;
    @Column(name = "override_reason")
    public String overrideReason;
    @Column(name = "override_by_user_id")
    public UUID overrideByUserId;
    @Column(name = "is_demo_data")
    public Boolean isDemoData;
    @Column(name = "form_id")
    public UUID formId;
    @Column(name = "form_version")
    public Integer formVersion;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "custom_fields_data")
    public JsonNode customFieldsData;
    @Column(name = "created_by")
    public UUID createdBy;
    @Column(name = "created_at")
    public Instant createdAt;
    @Column(name = "updated_by")
    public UUID updatedBy;
    @Column(name = "updated_at")
    public Instant updatedAt;

    public PurVendorBills() {
    }
}
