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

/** Purchasing entity PurApLedger -> pur_ap_ledger. Registered in Entity Registry (moduleKey="purchasing"). */
@Entity
@Table(name = "pur_ap_ledger")
@RegisterEntity(
    entityName = "PurApLedger",
    moduleKey = "purchasing",
    table = "pur_ap_ledger",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.purchasing.repository.PurApLedgerRepository",
    fields = {"id", "tenantId", "supplierId", "entryType", "creditAmount", "debitAmount", "runningBalance", "refDocType", "refDocId", "refDocCode", "dueDate", "note", "isDemoData", "createdBy", "createdAt"}
)
public class PurApLedger {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "supplier_id")
    public UUID supplierId;
    @Column(name = "entry_type")
    public String entryType;
    @Column(name = "credit_amount")
    public BigDecimal creditAmount;
    @Column(name = "debit_amount")
    public BigDecimal debitAmount;
    @Column(name = "running_balance")
    public BigDecimal runningBalance;
    @Column(name = "ref_doc_type")
    public String refDocType;
    @Column(name = "ref_doc_id")
    public UUID refDocId;
    @Column(name = "ref_doc_code")
    public String refDocCode;
    @Column(name = "due_date")
    public LocalDate dueDate;
    @Column(name = "note")
    public String note;
    @Column(name = "is_demo_data")
    public Boolean isDemoData;
    @Column(name = "created_by")
    public UUID createdBy;
    @Column(name = "created_at")
    public Instant createdAt;

    public PurApLedger() {
    }
}
