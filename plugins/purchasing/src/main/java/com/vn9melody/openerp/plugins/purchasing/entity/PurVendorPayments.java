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

/** Purchasing entity PurVendorPayments -> pur_vendor_payments. Registered in Entity Registry (moduleKey="purchasing"). */
@Entity
@Table(name = "pur_vendor_payments")
@RegisterEntity(
    entityName = "PurVendorPayments",
    moduleKey = "purchasing",
    table = "pur_vendor_payments",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.purchasing.repository.PurVendorPaymentsRepository",
    fields = {"id", "tenantId", "paymentCode", "supplierId", "paymentType", "bankAccountId", "paymentDate", "methodCode", "amount", "unallocatedAmount", "reversedPaymentId", "reversalReason", "status", "note", "isDemoData", "createdBy", "createdAt", "updatedAt"}
)
public class PurVendorPayments {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "payment_code")
    public String paymentCode;
    @Column(name = "supplier_id")
    public UUID supplierId;
    @Column(name = "payment_type")
    public String paymentType;
    @Column(name = "bank_account_id")
    public UUID bankAccountId;
    @Column(name = "payment_date")
    public LocalDate paymentDate;
    @Column(name = "method_code")
    public String methodCode;
    @Column(name = "amount")
    public BigDecimal amount;
    @Column(name = "unallocated_amount")
    public BigDecimal unallocatedAmount;
    @Column(name = "reversed_payment_id")
    public UUID reversedPaymentId;
    @Column(name = "reversal_reason")
    public String reversalReason;
    @Column(name = "status")
    public String status;
    @Column(name = "note")
    public String note;
    @Column(name = "is_demo_data")
    public Boolean isDemoData;
    @Column(name = "created_by")
    public UUID createdBy;
    @Column(name = "created_at")
    public Instant createdAt;
    @Column(name = "updated_at")
    public Instant updatedAt;

    public PurVendorPayments() {
    }
}
