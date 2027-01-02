package com.vn9melody.openerp.plugins.accounting.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** Accounting entity AccCashAccounts -> acc_cash_accounts. Registered in Entity Registry (moduleKey="accounting"). */
@Entity
@Table(name = "acc_cash_accounts")
@RegisterEntity(
    entityName = "AccCashAccounts",
    moduleKey = "accounting",
    table = "acc_cash_accounts",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.accounting.repository.AccCashAccountsRepository",
    fields = {"id", "tenantId", "code", "name", "accountType", "branchId", "currencyCode", "glAccountCode", "custodianEmployeeId", "custodianUserId", "bankName", "bankBin", "bankAccountNo", "openingBalance", "physicalBalance", "committedOutflow", "pendingInflow", "isIpoProceedAccount", "isActive", "isDemoData", "createdAt", "updatedAt"}
)
public class AccCashAccounts {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "code")
    public String code;
    @Column(name = "name")
    public String name;
    @Column(name = "account_type")
    public String accountType;
    @Column(name = "branch_id")
    public UUID branchId;
    @Column(name = "currency_code")
    public String currencyCode;
    @Column(name = "gl_account_code")
    public String glAccountCode;
    @Column(name = "custodian_employee_id")
    public UUID custodianEmployeeId;
    @Column(name = "custodian_user_id")
    public UUID custodianUserId;
    @Column(name = "bank_name")
    public String bankName;
    @Column(name = "bank_bin")
    public String bankBin;
    @Column(name = "bank_account_no")
    public String bankAccountNo;
    @Column(name = "opening_balance")
    public BigDecimal openingBalance;
    @Column(name = "physical_balance")
    public BigDecimal physicalBalance;
    @Column(name = "committed_outflow")
    public BigDecimal committedOutflow;
    @Column(name = "pending_inflow")
    public BigDecimal pendingInflow;
    @Column(name = "is_ipo_proceed_account")
    public Boolean isIpoProceedAccount;
    @Column(name = "is_active")
    public Boolean isActive;
    @Column(name = "is_demo_data")
    public Boolean isDemoData;
    @Column(name = "created_at")
    public Instant createdAt;
    @Column(name = "updated_at")
    public Instant updatedAt;

    public AccCashAccounts() {
    }
}
