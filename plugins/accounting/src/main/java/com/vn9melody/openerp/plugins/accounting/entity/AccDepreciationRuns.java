package com.vn9melody.openerp.plugins.accounting.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** Accounting entity AccDepreciationRuns -> acc_depreciation_runs. Registered in Entity Registry (moduleKey="accounting"). */
@Entity
@Table(name = "acc_depreciation_runs")
@RegisterEntity(
    entityName = "AccDepreciationRuns",
    moduleKey = "accounting",
    table = "acc_depreciation_runs",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.accounting.repository.AccDepreciationRunsRepository",
    fields = {"id", "tenantId", "periodKey", "assetCount", "totalAmount", "journalEntryId", "status", "createdBy", "isDemoData", "createdAt"}
)
public class AccDepreciationRuns {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "period_key")
    public String periodKey;
    @Column(name = "asset_count")
    public Integer assetCount;
    @Column(name = "total_amount")
    public BigDecimal totalAmount;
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

    public AccDepreciationRuns() {
    }
}
