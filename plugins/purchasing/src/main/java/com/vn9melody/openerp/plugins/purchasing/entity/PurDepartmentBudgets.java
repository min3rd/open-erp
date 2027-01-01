package com.vn9melody.openerp.plugins.purchasing.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** Purchasing entity PurDepartmentBudgets -> pur_department_budgets. Registered in Entity Registry (moduleKey="purchasing"). */
@Entity
@Table(name = "pur_department_budgets")
@RegisterEntity(
    entityName = "PurDepartmentBudgets",
    moduleKey = "purchasing",
    table = "pur_department_budgets",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.purchasing.repository.PurDepartmentBudgetsRepository",
    fields = {"id", "tenantId", "branchId", "departmentId", "costCenterCode", "expenseCategoryCode", "periodType", "periodKey", "budgetLimit", "committedAmount", "actualSpent", "overBudgetPolicy", "status", "isDemoData", "createdBy", "createdAt", "updatedBy", "updatedAt"}
)
public class PurDepartmentBudgets {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "branch_id")
    public UUID branchId;
    @Column(name = "department_id")
    public UUID departmentId;
    @Column(name = "cost_center_code")
    public String costCenterCode;
    @Column(name = "expense_category_code")
    public String expenseCategoryCode;
    @Column(name = "period_type")
    public String periodType;
    @Column(name = "period_key")
    public String periodKey;
    @Column(name = "budget_limit")
    public BigDecimal budgetLimit;
    @Column(name = "committed_amount")
    public BigDecimal committedAmount;
    @Column(name = "actual_spent")
    public BigDecimal actualSpent;
    @Column(name = "over_budget_policy")
    public String overBudgetPolicy;
    @Column(name = "status")
    public String status;
    @Column(name = "is_demo_data")
    public Boolean isDemoData;
    @Column(name = "created_by")
    public UUID createdBy;
    @Column(name = "created_at")
    public Instant createdAt;
    @Column(name = "updated_by")
    public UUID updatedBy;
    @Column(name = "updated_at")
    public Instant updatedAt;

    public PurDepartmentBudgets() {
    }
}
