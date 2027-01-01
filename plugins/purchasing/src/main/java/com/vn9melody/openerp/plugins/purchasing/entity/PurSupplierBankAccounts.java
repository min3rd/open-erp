package com.vn9melody.openerp.plugins.purchasing.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** Purchasing entity PurSupplierBankAccounts -> pur_supplier_bank_accounts. Registered in Entity Registry (moduleKey="purchasing"). */
@Entity
@Table(name = "pur_supplier_bank_accounts")
@RegisterEntity(
    entityName = "PurSupplierBankAccounts",
    moduleKey = "purchasing",
    table = "pur_supplier_bank_accounts",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.purchasing.repository.PurSupplierBankAccountsRepository",
    fields = {"id", "tenantId", "supplierId", "bankName", "branchName", "accountNumber", "accountHolder", "isDefault", "status", "approvedBy", "approvedAt", "isDemoData", "createdBy", "createdAt", "updatedBy", "updatedAt"}
)
public class PurSupplierBankAccounts {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "supplier_id")
    public UUID supplierId;
    @Column(name = "bank_name")
    public String bankName;
    @Column(name = "branch_name")
    public String branchName;
    @Column(name = "account_number")
    public String accountNumber;
    @Column(name = "account_holder")
    public String accountHolder;
    @Column(name = "is_default")
    public Boolean isDefault;
    @Column(name = "status")
    public String status;
    @Column(name = "approved_by")
    public UUID approvedBy;
    @Column(name = "approved_at")
    public Instant approvedAt;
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

    public PurSupplierBankAccounts() {
    }
}
