package com.vn9melody.openerp.plugins.purchasing.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** Purchasing entity PurSupplierScorecards -> pur_supplier_scorecards. Registered in Entity Registry (moduleKey="purchasing"). */
@Entity
@Table(name = "pur_supplier_scorecards")
@RegisterEntity(
    entityName = "PurSupplierScorecards",
    moduleKey = "purchasing",
    table = "pur_supplier_scorecards",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.purchasing.repository.PurSupplierScorecardsRepository",
    fields = {"id", "tenantId", "supplierId", "periodKey", "otdPct", "qualityPct", "matchCompliancePct", "overallScore", "scoreGrade", "sampleCount", "calculatedAt", "isDemoData"}
)
public class PurSupplierScorecards {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "supplier_id")
    public UUID supplierId;
    @Column(name = "period_key")
    public String periodKey;
    @Column(name = "otd_pct")
    public BigDecimal otdPct;
    @Column(name = "quality_pct")
    public BigDecimal qualityPct;
    @Column(name = "match_compliance_pct")
    public BigDecimal matchCompliancePct;
    @Column(name = "overall_score")
    public BigDecimal overallScore;
    @Column(name = "score_grade")
    public String scoreGrade;
    @Column(name = "sample_count")
    public Integer sampleCount;
    @Column(name = "calculated_at")
    public Instant calculatedAt;
    @Column(name = "is_demo_data")
    public Boolean isDemoData;

    public PurSupplierScorecards() {
    }
}
