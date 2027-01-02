package com.vn9melody.openerp.plugins.accounting.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

/** Accounting entity AccBankReconRules -> acc_bank_recon_rules. Registered in Entity Registry (moduleKey="accounting"). */
@Entity
@Table(name = "acc_bank_recon_rules")
@RegisterEntity(
    entityName = "AccBankReconRules",
    moduleKey = "accounting",
    table = "acc_bank_recon_rules",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.accounting.repository.AccBankReconRulesRepository",
    fields = {"id", "tenantId", "ruleName", "keywordPattern", "direction", "targetGlAccount", "cashflowCategoryCode", "priority", "isActive", "isDemoData"}
)
public class AccBankReconRules {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "rule_name")
    public String ruleName;
    @Column(name = "keyword_pattern")
    public String keywordPattern;
    @Column(name = "direction")
    public String direction;
    @Column(name = "target_gl_account")
    public String targetGlAccount;
    @Column(name = "cashflow_category_code")
    public String cashflowCategoryCode;
    @Column(name = "priority")
    public Integer priority;
    @Column(name = "is_active")
    public Boolean isActive;
    @Column(name = "is_demo_data")
    public Boolean isDemoData;

    public AccBankReconRules() {
    }
}
