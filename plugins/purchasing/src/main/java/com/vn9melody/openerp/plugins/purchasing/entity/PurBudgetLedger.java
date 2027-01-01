package com.vn9melody.openerp.plugins.purchasing.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** Purchasing entity PurBudgetLedger -> pur_budget_ledger. Registered in Entity Registry (moduleKey="purchasing"). */
@Entity
@Table(name = "pur_budget_ledger")
@RegisterEntity(
    entityName = "PurBudgetLedger",
    moduleKey = "purchasing",
    table = "pur_budget_ledger",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.purchasing.repository.PurBudgetLedgerRepository",
    fields = {"id", "tenantId", "budgetId", "entryType", "amountDelta", "balanceAfter", "refDocType", "refDocId", "refDocCode", "reason", "isDemoData", "createdBy", "createdAt"}
)
public class PurBudgetLedger {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "budget_id")
    public UUID budgetId;
    @Column(name = "entry_type")
    public String entryType;
    @Column(name = "amount_delta")
    public BigDecimal amountDelta;
    @Column(name = "balance_after")
    public BigDecimal balanceAfter;
    @Column(name = "ref_doc_type")
    public String refDocType;
    @Column(name = "ref_doc_id")
    public UUID refDocId;
    @Column(name = "ref_doc_code")
    public String refDocCode;
    @Column(name = "reason")
    public String reason;
    @Column(name = "is_demo_data")
    public Boolean isDemoData;
    @Column(name = "created_by")
    public UUID createdBy;
    @Column(name = "created_at")
    public Instant createdAt;

    public PurBudgetLedger() {
    }
}
