package com.vn9melody.openerp.plugins.crm.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import com.vn9melody.openerp.plugins.crm.enums.PaymentMethod;
import com.vn9melody.openerp.plugins.crm.enums.PaymentReceiptStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.lang.String;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** CRM entity CrmPaymentReceipt -> crm_payment_receipts. Registered in Entity Registry (moduleKey="crm"). */
@Entity
@Table(name = "crm_payment_receipts")
@RegisterEntity(
    entityName = "CrmPaymentReceipt",
    moduleKey = "crm",
    table = "crm_payment_receipts",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.crm.repository.CrmPaymentReceiptRepository",
    fields = {"id", "tenantId", "receiptNo", "accountId", "receiptDate", "amount", "currencyCode", "paymentMethod", "bankReference", "status", "note", "idempotencyKey", "createdBy", "createdAt", "updatedBy", "updatedAt", "postedBy", "postedAt", "reversedBy", "reversedAt", "reversalReceiptId"}
)
public class CrmPaymentReceipt {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "receipt_no")
    public String receiptNo;
    @Column(name = "account_id")
    public UUID accountId;
    @Column(name = "receipt_date")
    public LocalDate receiptDate;
    @Column(name = "amount")
    public BigDecimal amount;
    @Column(name = "currency_code")
    public String currencyCode;
    @Enumerated(EnumType.STRING)
    @Column(name = "payment_method")
    public PaymentMethod paymentMethod;
    @Column(name = "bank_reference")
    public String bankReference;
    @Enumerated(EnumType.STRING)
    @Column(name = "status")
    public PaymentReceiptStatus status;
    @Column(name = "note")
    public String note;
    @Column(name = "idempotency_key")
    public String idempotencyKey;
    @Column(name = "created_by")
    public UUID createdBy;
    @Column(name = "created_at")
    public Instant createdAt;
    @Column(name = "updated_by")
    public UUID updatedBy;
    @Column(name = "updated_at")
    public Instant updatedAt;
    @Column(name = "posted_by")
    public UUID postedBy;
    @Column(name = "posted_at")
    public Instant postedAt;
    @Column(name = "reversed_by")
    public UUID reversedBy;
    @Column(name = "reversed_at")
    public Instant reversedAt;
    @Column(name = "reversal_receipt_id")
    public UUID reversalReceiptId;

    public CrmPaymentReceipt() {
    }
}
