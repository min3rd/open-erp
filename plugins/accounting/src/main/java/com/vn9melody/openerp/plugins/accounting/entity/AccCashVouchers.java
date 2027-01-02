package com.vn9melody.openerp.plugins.accounting.entity;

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

/** Accounting entity AccCashVouchers -> acc_cash_vouchers. Registered in Entity Registry (moduleKey="accounting"). */
@Entity
@Table(name = "acc_cash_vouchers")
@RegisterEntity(
    entityName = "AccCashVouchers",
    moduleKey = "accounting",
    table = "acc_cash_vouchers",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.accounting.repository.AccCashVouchersRepository",
    fields = {"id", "tenantId", "voucherCode", "voucherType", "requestId", "cashAccountId", "partnerType", "partnerId", "partnerName", "currencyCode", "fxRate", "amount", "baseAmount", "voucherDate", "actualCashDate", "description", "status", "preparerUserId", "approverUserId", "cashierUserId", "reversedVoucherId", "reversalReason", "journalEntryId", "reprintCount", "proofPhotoData", "signatureData", "signatureFileId", "formId", "formVersion", "customFieldsData", "isDemoData", "createdAt", "updatedAt"}
)
public class AccCashVouchers {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "voucher_code")
    public String voucherCode;
    @Column(name = "voucher_type")
    public String voucherType;
    @Column(name = "request_id")
    public UUID requestId;
    @Column(name = "cash_account_id")
    public UUID cashAccountId;
    @Column(name = "partner_type")
    public String partnerType;
    @Column(name = "partner_id")
    public UUID partnerId;
    @Column(name = "partner_name")
    public String partnerName;
    @Column(name = "currency_code")
    public String currencyCode;
    @Column(name = "fx_rate")
    public BigDecimal fxRate;
    @Column(name = "amount")
    public BigDecimal amount;
    @Column(name = "base_amount")
    public BigDecimal baseAmount;
    @Column(name = "voucher_date")
    public LocalDate voucherDate;
    @Column(name = "actual_cash_date")
    public LocalDate actualCashDate;
    @Column(name = "description")
    public String description;
    @Column(name = "status")
    public String status;
    @Column(name = "preparer_user_id")
    public UUID preparerUserId;
    @Column(name = "approver_user_id")
    public UUID approverUserId;
    @Column(name = "cashier_user_id")
    public UUID cashierUserId;
    @Column(name = "reversed_voucher_id")
    public UUID reversedVoucherId;
    @Column(name = "reversal_reason")
    public String reversalReason;
    @Column(name = "journal_entry_id")
    public UUID journalEntryId;
    @Column(name = "reprint_count")
    public Integer reprintCount;
    @Column(name = "proof_photo_data")
    public String proofPhotoData;
    @Column(name = "signature_data")
    public String signatureData;
    @Column(name = "signature_file_id")
    public UUID signatureFileId;
    @Column(name = "form_id")
    public UUID formId;
    @Column(name = "form_version")
    public Integer formVersion;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "custom_fields_data")
    public JsonNode customFieldsData;
    @Column(name = "is_demo_data")
    public Boolean isDemoData;
    @Column(name = "created_at")
    public Instant createdAt;
    @Column(name = "updated_at")
    public Instant updatedAt;

    public AccCashVouchers() {
    }
}
