package com.vn9melody.openerp.plugins.accounting.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** Accounting entity AccAccounts -> acc_accounts. Registered in Entity Registry (moduleKey="accounting"). */
@Entity
@Table(name = "acc_accounts")
@RegisterEntity(
    entityName = "AccAccounts",
    moduleKey = "accounting",
    table = "acc_accounts",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.accounting.repository.AccAccountsRepository",
    fields = {"id", "tenantId", "accountCode", "name", "parentCode", "normalSide", "trackPartner", "trackCurrency", "trackProject", "status", "makerUserId", "checkerUserId", "isActive", "isDemoData", "createdAt", "updatedAt"}
)
public class AccAccounts {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "account_code")
    public String accountCode;
    @Column(name = "name")
    public String name;
    @Column(name = "parent_code")
    public String parentCode;
    @Column(name = "normal_side")
    public String normalSide;
    @Column(name = "track_partner")
    public Boolean trackPartner;
    @Column(name = "track_currency")
    public Boolean trackCurrency;
    @Column(name = "track_project")
    public Boolean trackProject;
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
    @Column(name = "created_at")
    public Instant createdAt;
    @Column(name = "updated_at")
    public Instant updatedAt;

    public AccAccounts() {
    }
}
