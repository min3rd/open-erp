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

/** Accounting entity AccFxRevaluationRuns -> acc_fx_revaluation_runs. Registered in Entity Registry (moduleKey="accounting"). */
@Entity
@Table(name = "acc_fx_revaluation_runs")
@RegisterEntity(
    entityName = "AccFxRevaluationRuns",
    moduleKey = "accounting",
    table = "acc_fx_revaluation_runs",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.accounting.repository.AccFxRevaluationRunsRepository",
    fields = {"id", "tenantId", "periodKey", "ratesJson", "totalGain", "totalLoss", "journalEntryId", "status", "createdBy", "isDemoData", "createdAt"}
)
public class AccFxRevaluationRuns {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "period_key")
    public String periodKey;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "rates_json")
    public JsonNode ratesJson;
    @Column(name = "total_gain")
    public BigDecimal totalGain;
    @Column(name = "total_loss")
    public BigDecimal totalLoss;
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

    public AccFxRevaluationRuns() {
    }
}
