package com.vn9melody.openerp.plugins.accounting.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** Accounting entity AccCitTaxRuns -> acc_cit_tax_runs. Registered in Entity Registry (moduleKey="accounting"). */
@Entity
@Table(name = "acc_cit_tax_runs")
@RegisterEntity(
    entityName = "AccCitTaxRuns",
    moduleKey = "accounting",
    table = "acc_cit_tax_runs",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.accounting.repository.AccCitTaxRunsRepository",
    fields = {"id", "tenantId", "periodKey", "accountingProfit", "permAdj", "tempDiff", "citRate", "currentCit", "deferredTaxAsset243", "deferredTaxLiab347", "journalEntryId", "status", "createdBy", "isDemoData", "createdAt"}
)
public class AccCitTaxRuns {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "period_key")
    public String periodKey;
    @Column(name = "accounting_profit")
    public BigDecimal accountingProfit;
    @Column(name = "perm_adj")
    public BigDecimal permAdj;
    @Column(name = "temp_diff")
    public BigDecimal tempDiff;
    @Column(name = "cit_rate")
    public BigDecimal citRate;
    @Column(name = "current_cit")
    public BigDecimal currentCit;
    @Column(name = "deferred_tax_asset_243")
    public BigDecimal deferredTaxAsset243;
    @Column(name = "deferred_tax_liab_347")
    public BigDecimal deferredTaxLiab347;
    @Column(name = "journal_entry_id")
    public UUID journalEntryId;
    @Column(name = "status")
    public String status;
    @Column(name = "created_by")
    public UUID createdBy;
    @Column(name = "is_demo_data")
    public Boolean isDemoData;
    @Column(name = "created_at")
    public Instant createdAt;

    public AccCitTaxRuns() {
    }
}
