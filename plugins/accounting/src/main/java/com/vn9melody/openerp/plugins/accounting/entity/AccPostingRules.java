package com.vn9melody.openerp.plugins.accounting.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

/** Accounting entity AccPostingRules -> acc_posting_rules. Registered in Entity Registry (moduleKey="accounting"). */
@Entity
@Table(name = "acc_posting_rules")
@RegisterEntity(
    entityName = "AccPostingRules",
    moduleKey = "accounting",
    table = "acc_posting_rules",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.accounting.repository.AccPostingRulesRepository",
    fields = {"id", "tenantId", "ruleCode", "accountingMode", "eventType", "categoryCode", "paymentMethod", "debitAccount", "creditAccount", "taxAccount", "priority", "status", "makerUserId", "checkerUserId", "isActive", "isDemoData"}
)
public class AccPostingRules {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "rule_code")
    public String ruleCode;
    @Column(name = "accounting_mode")
    public String accountingMode;
    @Column(name = "event_type")
    public String eventType;
    @Column(name = "category_code")
    public String categoryCode;
    @Column(name = "payment_method")
    public String paymentMethod;
    @Column(name = "debit_account")
    public String debitAccount;
    @Column(name = "credit_account")
    public String creditAccount;
    @Column(name = "tax_account")
    public String taxAccount;
    @Column(name = "priority")
    public Integer priority;
    @Column(name = "status")
    public String status;
    @Column(name = "maker_user_id")
    public UUID makerUserId;
    @Column(name = "checker_user_id")
    public UUID checkerUserId;
    @Column(name = "is_active")
    public Boolean isActive;
    @Column(name = "is_demo_data")
    public Boolean isDemoData;

    public AccPostingRules() {
    }
}
