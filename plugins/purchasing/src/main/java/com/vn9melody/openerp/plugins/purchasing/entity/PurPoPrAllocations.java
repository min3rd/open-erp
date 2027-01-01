package com.vn9melody.openerp.plugins.purchasing.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.UUID;

/** Purchasing entity PurPoPrAllocations -> pur_po_pr_allocations. Registered in Entity Registry (moduleKey="purchasing"). */
@Entity
@Table(name = "pur_po_pr_allocations")
@RegisterEntity(
    entityName = "PurPoPrAllocations",
    moduleKey = "purchasing",
    table = "pur_po_pr_allocations",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.purchasing.repository.PurPoPrAllocationsRepository",
    fields = {"id", "tenantId", "poLineId", "prId", "prLineId", "departmentId", "budgetId", "allocatedQty", "allocatedRatioPct", "allocatedAmount", "isDemoData"}
)
public class PurPoPrAllocations {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "po_line_id")
    public UUID poLineId;
    @Column(name = "pr_id")
    public UUID prId;
    @Column(name = "pr_line_id")
    public UUID prLineId;
    @Column(name = "department_id")
    public UUID departmentId;
    @Column(name = "budget_id")
    public UUID budgetId;
    @Column(name = "allocated_qty")
    public BigDecimal allocatedQty;
    @Column(name = "allocated_ratio_pct")
    public BigDecimal allocatedRatioPct;
    @Column(name = "allocated_amount")
    public BigDecimal allocatedAmount;
    @Column(name = "is_demo_data")
    public Boolean isDemoData;

    public PurPoPrAllocations() {
    }
}
