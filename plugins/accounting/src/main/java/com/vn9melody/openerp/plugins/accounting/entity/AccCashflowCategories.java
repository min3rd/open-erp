package com.vn9melody.openerp.plugins.accounting.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

/** Accounting entity AccCashflowCategories -> acc_cashflow_categories. Registered in Entity Registry (moduleKey="accounting"). */
@Entity
@Table(name = "acc_cashflow_categories")
@RegisterEntity(
    entityName = "AccCashflowCategories",
    moduleKey = "accounting",
    table = "acc_cashflow_categories",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.accounting.repository.AccCashflowCategoriesRepository",
    fields = {"id", "tenantId", "code", "name", "direction", "b03Code", "defaultGlAccount", "isActive", "isDemoData"}
)
public class AccCashflowCategories {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "code")
    public String code;
    @Column(name = "name")
    public String name;
    @Column(name = "direction")
    public String direction;
    @Column(name = "b03_code")
    public String b03Code;
    @Column(name = "default_gl_account")
    public String defaultGlAccount;
    @Column(name = "is_active")
    public Boolean isActive;
    @Column(name = "is_demo_data")
    public Boolean isDemoData;

    public AccCashflowCategories() {
    }
}
