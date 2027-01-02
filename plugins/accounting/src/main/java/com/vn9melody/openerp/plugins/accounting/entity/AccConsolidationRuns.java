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

/** Accounting entity AccConsolidationRuns -> acc_consolidation_runs. Registered in Entity Registry (moduleKey="accounting"). */
@Entity
@Table(name = "acc_consolidation_runs")
@RegisterEntity(
    entityName = "AccConsolidationRuns",
    moduleKey = "accounting",
    table = "acc_consolidation_runs",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.accounting.repository.AccConsolidationRunsRepository",
    fields = {"id", "tenantId", "periodKey", "eliminationEntriesJson", "separateSummaryJson", "consolidatedSummaryJson", "icDiff", "status", "createdBy", "isDemoData", "createdAt"}
)
public class AccConsolidationRuns {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "period_key")
    public String periodKey;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "elimination_entries_json")
    public JsonNode eliminationEntriesJson;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "separate_summary_json")
    public JsonNode separateSummaryJson;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "consolidated_summary_json")
    public JsonNode consolidatedSummaryJson;
    @Column(name = "ic_diff")
    public BigDecimal icDiff;
    @Column(name = "status")
    public String status;
    @Column(name = "created_by")
    public UUID createdBy;
    @Column(name = "is_demo_data")
    public Boolean isDemoData;
    @Column(name = "created_at")
    public Instant createdAt;

    public AccConsolidationRuns() {
    }
}
