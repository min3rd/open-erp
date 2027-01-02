package com.vn9melody.openerp.plugins.accounting.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** Accounting entity AccTenantPolicies -> acc_tenant_policies. Registered in Entity Registry (moduleKey="accounting"). */
@Entity
@Table(name = "acc_tenant_policies")
@RegisterEntity(
    entityName = "AccTenantPolicies",
    moduleKey = "accounting",
    table = "acc_tenant_policies",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.accounting.repository.AccTenantPoliciesRepository",
    fields = {"id", "tenantId", "accountingMode", "baseCurrency", "cashLiquidityPolicy", "bankLiquidityPolicy", "maxAdvancePerEmployee", "advanceOverdueDaysAlert", "blockNewAdvanceIfOverdue", "fourEyesCashThreshold", "roundingDiffTolerance", "citRateDefault", "isPublicListedCompany", "sodRelaxedSmallTeam", "sodRelaxedReason", "isDemoData", "updatedBy", "updatedAt"}
)
public class AccTenantPolicies {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "accounting_mode")
    public String accountingMode;
    @Column(name = "base_currency")
    public String baseCurrency;
    @Column(name = "cash_liquidity_policy")
    public String cashLiquidityPolicy;
    @Column(name = "bank_liquidity_policy")
    public String bankLiquidityPolicy;
    @Column(name = "max_advance_per_employee")
    public BigDecimal maxAdvancePerEmployee;
    @Column(name = "advance_overdue_days_alert")
    public Integer advanceOverdueDaysAlert;
    @Column(name = "block_new_advance_if_overdue")
    public Boolean blockNewAdvanceIfOverdue;
    @Column(name = "four_eyes_cash_threshold")
    public BigDecimal fourEyesCashThreshold;
    @Column(name = "rounding_diff_tolerance")
    public BigDecimal roundingDiffTolerance;
    @Column(name = "cit_rate_default")
    public BigDecimal citRateDefault;
    @Column(name = "is_public_listed_company")
    public Boolean isPublicListedCompany;
    @Column(name = "sod_relaxed_small_team")
    public Boolean sodRelaxedSmallTeam;
    @Column(name = "sod_relaxed_reason")
    public String sodRelaxedReason;
    @Column(name = "is_demo_data")
    public Boolean isDemoData;
    @Column(name = "updated_by")
    public UUID updatedBy;
    @Column(name = "updated_at")
    public Instant updatedAt;

    public AccTenantPolicies() {
    }
}
