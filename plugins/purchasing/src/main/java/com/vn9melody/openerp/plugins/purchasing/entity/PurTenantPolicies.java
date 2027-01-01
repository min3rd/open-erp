package com.vn9melody.openerp.plugins.purchasing.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** Purchasing entity PurTenantPolicies -> pur_tenant_policies. Registered in Entity Registry (moduleKey="purchasing"). */
@Entity
@Table(name = "pur_tenant_policies")
@RegisterEntity(
    entityName = "PurTenantPolicies",
    moduleKey = "purchasing",
    table = "pur_tenant_policies",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.purchasing.repository.PurTenantPoliciesRepository",
    fields = {"id", "tenantId", "strictAvlRequired", "rfqRequiredThreshold", "minRfqSuppliers", "defaultOverBudgetPolicy", "matchQtyTolerancePct", "matchPriceTolerancePct", "matchPriceToleranceAmt", "poChangeReapprovePct", "scoreWeightOtd", "scoreWeightQuality", "scoreWeightMatch", "sodEnforced", "sodRelaxedSmallTeam", "updatedBy", "updatedAt"}
)
public class PurTenantPolicies {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "strict_avl_required")
    public Boolean strictAvlRequired;
    @Column(name = "rfq_required_threshold")
    public BigDecimal rfqRequiredThreshold;
    @Column(name = "min_rfq_suppliers")
    public Integer minRfqSuppliers;
    @Column(name = "default_over_budget_policy")
    public String defaultOverBudgetPolicy;
    @Column(name = "match_qty_tolerance_pct")
    public BigDecimal matchQtyTolerancePct;
    @Column(name = "match_price_tolerance_pct")
    public BigDecimal matchPriceTolerancePct;
    @Column(name = "match_price_tolerance_amt")
    public BigDecimal matchPriceToleranceAmt;
    @Column(name = "po_change_reapprove_pct")
    public BigDecimal poChangeReapprovePct;
    @Column(name = "score_weight_otd")
    public BigDecimal scoreWeightOtd;
    @Column(name = "score_weight_quality")
    public BigDecimal scoreWeightQuality;
    @Column(name = "score_weight_match")
    public BigDecimal scoreWeightMatch;
    @Column(name = "sod_enforced")
    public Boolean sodEnforced;
    @Column(name = "sod_relaxed_small_team")
    public Boolean sodRelaxedSmallTeam;
    @Column(name = "updated_by")
    public UUID updatedBy;
    @Column(name = "updated_at")
    public Instant updatedAt;

    public PurTenantPolicies() {
    }
}
