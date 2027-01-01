package com.vn9melody.openerp.plugins.purchasing.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** Purchasing entity PurDebitNotes -> pur_debit_notes. Registered in Entity Registry (moduleKey="purchasing"). */
@Entity
@Table(name = "pur_debit_notes")
@RegisterEntity(
    entityName = "PurDebitNotes",
    moduleKey = "purchasing",
    table = "pur_debit_notes",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.purchasing.repository.PurDebitNotesRepository",
    fields = {"id", "tenantId", "debitNoteCode", "supplierId", "purchaseReturnId", "billId", "amount", "appliedAmount", "status", "reason", "postedAt", "isDemoData", "createdBy", "createdAt"}
)
public class PurDebitNotes {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "debit_note_code")
    public String debitNoteCode;
    @Column(name = "supplier_id")
    public UUID supplierId;
    @Column(name = "purchase_return_id")
    public UUID purchaseReturnId;
    @Column(name = "bill_id")
    public UUID billId;
    @Column(name = "amount")
    public BigDecimal amount;
    @Column(name = "applied_amount")
    public BigDecimal appliedAmount;
    @Column(name = "status")
    public String status;
    @Column(name = "reason")
    public String reason;
    @Column(name = "posted_at")
    public Instant postedAt;
    @Column(name = "is_demo_data")
    public Boolean isDemoData;
    @Column(name = "created_by")
    public UUID createdBy;
    @Column(name = "created_at")
    public Instant createdAt;

    public PurDebitNotes() {
    }
}
