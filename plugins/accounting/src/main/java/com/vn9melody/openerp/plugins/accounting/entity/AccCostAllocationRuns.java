package com.vn9melody.openerp.plugins.accounting.entity;

import com.fasterxml.jackson.databind.JsonNode;
import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** Accounting entity AccCostAllocationRuns -> acc_cost_allocation_runs. Registered in Entity Registry (moduleKey="accounting"). */
@Entity
@Table(name = "acc_cost_allocation_runs")
@RegisterEntity(
    entityName = "AccCostAllocationRuns",
    moduleKey = "accounting",
    table = "acc_cost_allocation_runs",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.accounting.repository.AccCostAllocationRunsRepository",
    fields = {"id", "tenantId", "periodKey", "allocationBasis", "total627Allocated", "summaryJson", "journalEntryId", "status", "createdBy", "isDemoData", "createdAt"}
)
public class AccCostAllocationRuns {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "period_key")
    public String periodKey;
    @Column(name = "allocation_basis")
    public String allocationBasis;
    @Column(name = "total_627_allocated")
    public BigDecimal total627Allocated;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "summary_json")
    public JsonNode summaryJson;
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

    public AccCostAllocationRuns() {
    }
}
