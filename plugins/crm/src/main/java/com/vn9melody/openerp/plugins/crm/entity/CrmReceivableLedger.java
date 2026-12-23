package com.vn9melody.openerp.plugins.crm.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import com.vn9melody.openerp.plugins.crm.enums.ReceivableEntryType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.Immutable;
import java.lang.String;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** CRM entity CrmReceivableLedger -> crm_receivable_ledger. Registered in Entity Registry (moduleKey="crm"). */
@Entity
@Immutable
@Table(name = "crm_receivable_ledger")
@RegisterEntity(
    entityName = "CrmReceivableLedger",
    moduleKey = "crm",
    table = "crm_receivable_ledger",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.crm.repository.CrmReceivableLedgerRepository",
    fields = {"id", "tenantId", "accountId", "orderId", "rmaId", "receiptId", "entryType", "entryDate", "dueDate", "debitAmount", "creditAmount", "currencyCode", "sourceType", "sourceId", "sourceLineId", "description", "reversesEntryId", "idempotencyKey", "createdBy", "createdAt"}
)
public class CrmReceivableLedger {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "account_id")
    public UUID accountId;
    @Column(name = "order_id")
    public UUID orderId;
    @Column(name = "rma_id")
    public UUID rmaId;
    @Column(name = "receipt_id")
    public UUID receiptId;
    @Enumerated(EnumType.STRING)
    @Column(name = "entry_type")
    public ReceivableEntryType entryType;
    @Column(name = "entry_date")
    public LocalDate entryDate;
    @Column(name = "due_date")
    public LocalDate dueDate;
    @Column(name = "debit_amount")
    public BigDecimal debitAmount;
    @Column(name = "credit_amount")
    public BigDecimal creditAmount;
    @Column(name = "currency_code")
    public String currencyCode;
    @Column(name = "source_type")
    public String sourceType;
    @Column(name = "source_id")
    public UUID sourceId;
    @Column(name = "source_line_id")
    public UUID sourceLineId;
    @Column(name = "description")
    public String description;
    @Column(name = "reverses_entry_id")
    public UUID reversesEntryId;
    @Column(name = "idempotency_key")
    public String idempotencyKey;
    @Column(name = "created_by")
    public UUID createdBy;
    @Column(name = "created_at")
    public Instant createdAt;

    public CrmReceivableLedger() {
    }
}
