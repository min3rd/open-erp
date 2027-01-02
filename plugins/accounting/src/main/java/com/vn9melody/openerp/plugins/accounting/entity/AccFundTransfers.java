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

/** Accounting entity AccFundTransfers -> acc_fund_transfers. Registered in Entity Registry (moduleKey="accounting"). */
@Entity
@Table(name = "acc_fund_transfers")
@RegisterEntity(
    entityName = "AccFundTransfers",
    moduleKey = "accounting",
    table = "acc_fund_transfers",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.accounting.repository.AccFundTransfersRepository",
    fields = {"id", "tenantId", "transferCode", "sourceAccountId", "targetAccountId", "amount", "currencyCode", "fxRate", "transferDate", "description", "status", "makerUserId", "checkerUserId", "journalEntryId", "isDemoData", "createdAt"}
)
public class AccFundTransfers {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "transfer_code")
    public String transferCode;
    @Column(name = "source_account_id")
    public UUID sourceAccountId;
    @Column(name = "target_account_id")
    public UUID targetAccountId;
    @Column(name = "amount")
    public BigDecimal amount;
    @Column(name = "currency_code")
    public String currencyCode;
    @Column(name = "fx_rate")
    public BigDecimal fxRate;
    @Column(name = "transfer_date")
    public LocalDate transferDate;
    @Column(name = "description")
    public String description;
    @Column(name = "status")
    public String status;
    @Column(name = "maker_user_id")
    public UUID makerUserId;
    @Column(name = "checker_user_id")
    public UUID checkerUserId;
    @Column(name = "journal_entry_id")
    public UUID journalEntryId;
    @Column(name = "is_demo_data")
    public Boolean isDemoData;
    @Column(name = "created_at")
    public Instant createdAt;

    public AccFundTransfers() {
    }
}
