package com.vn9melody.openerp.plugins.accounting.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** Accounting entity AccEpsCalculations -> acc_eps_calculations. Registered in Entity Registry (moduleKey="accounting"). */
@Entity
@Table(name = "acc_eps_calculations")
@RegisterEntity(
    entityName = "AccEpsCalculations",
    moduleKey = "accounting",
    table = "acc_eps_calculations",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.accounting.repository.AccEpsCalculationsRepository",
    fields = {"id", "tenantId", "periodKey", "netProfitParent", "bonusWelfare353", "preferredDividends", "weightedAvgShares", "dilutiveShares", "basicEps", "dilutedEps", "isDemoData", "calculatedAt"}
)
public class AccEpsCalculations {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "period_key")
    public String periodKey;
    @Column(name = "net_profit_parent")
    public BigDecimal netProfitParent;
    @Column(name = "bonus_welfare_353")
    public BigDecimal bonusWelfare353;
    @Column(name = "preferred_dividends")
    public BigDecimal preferredDividends;
    @Column(name = "weighted_avg_shares")
    public Long weightedAvgShares;
    @Column(name = "dilutive_shares")
    public Long dilutiveShares;
    @Column(name = "basic_eps")
    public BigDecimal basicEps;
    @Column(name = "diluted_eps")
    public BigDecimal dilutedEps;
    @Column(name = "is_demo_data")
    public Boolean isDemoData;
    @Column(name = "calculated_at")
    public Instant calculatedAt;

    public AccEpsCalculations() {
    }
}
