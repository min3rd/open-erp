package com.vn9melody.openerp.plugins.crm.entity;

import com.fasterxml.jackson.databind.JsonNode;
import com.vn9melody.openerp.core.registry.RegisterEntity;
import com.vn9melody.openerp.plugins.crm.enums.AccountStatus;
import com.vn9melody.openerp.plugins.crm.enums.CustomerType;
import com.vn9melody.openerp.plugins.crm.enums.ReferrerType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.lang.Boolean;
import java.lang.String;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** CRM entity CrmAccount -> crm_accounts. Registered in Entity Registry (moduleKey="crm"). */
@Entity
@Table(name = "crm_accounts")
@RegisterEntity(
    entityName = "CrmAccount",
    moduleKey = "crm",
    table = "crm_accounts",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.crm.repository.CrmAccountRepository",
    fields = {"id", "tenantId", "accountCode", "name", "customerType", "parentAccountId", "taxCode", "phone", "email", "tier", "paymentTermCode", "creditLimit", "creditLimitUnlimited", "creditLimitPending", "referrerType", "referrerEmployeeId", "referrerAccountId", "referrerName", "referrerPhone", "referrerNote", "ownerEmployeeId", "branchId", "teamId", "priceListId", "currencyCode", "status", "blacklistReason", "mergedIntoAccountId", "customFieldsData", "formVersion", "archivedAt", "createdBy", "createdAt", "updatedBy", "updatedAt"}
)
public class CrmAccount {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "account_code")
    public String accountCode;
    @Column(name = "name")
    public String name;
    @Enumerated(EnumType.STRING)
    @Column(name = "customer_type")
    public CustomerType customerType;
    @Column(name = "parent_account_id")
    public UUID parentAccountId;
    @Column(name = "tax_code")
    public String taxCode;
    @Column(name = "phone")
    public String phone;
    @Column(name = "email")
    public String email;
    @Column(name = "tier")
    public String tier;
    @Column(name = "payment_term_code")
    public String paymentTermCode;
    @Column(name = "credit_limit")
    public BigDecimal creditLimit;
    @Column(name = "credit_limit_unlimited")
    public Boolean creditLimitUnlimited;
    @Column(name = "credit_limit_pending")
    public BigDecimal creditLimitPending;
    @Enumerated(EnumType.STRING)
    @Column(name = "referrer_type")
    public ReferrerType referrerType;
    @Column(name = "referrer_employee_id")
    public UUID referrerEmployeeId;
    @Column(name = "referrer_account_id")
    public UUID referrerAccountId;
    @Column(name = "referrer_name")
    public String referrerName;
    @Column(name = "referrer_phone")
    public String referrerPhone;
    @Column(name = "referrer_note")
    public String referrerNote;
    @Column(name = "owner_employee_id")
    public UUID ownerEmployeeId;
    @Column(name = "branch_id")
    public UUID branchId;
    @Column(name = "team_id")
    public UUID teamId;
    @Column(name = "price_list_id")
    public UUID priceListId;
    @Column(name = "currency_code")
    public String currencyCode;
    @Enumerated(EnumType.STRING)
    @Column(name = "status")
    public AccountStatus status;
    @Column(name = "blacklist_reason")
    public String blacklistReason;
    @Column(name = "merged_into_account_id")
    public UUID mergedIntoAccountId;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "custom_fields_data")
    public JsonNode customFieldsData;
    @Column(name = "form_version")
    public String formVersion;
    @Column(name = "archived_at")
    public Instant archivedAt;
    @Column(name = "created_by")
    public UUID createdBy;
    @Column(name = "created_at")
    public Instant createdAt;
    @Column(name = "updated_by")
    public UUID updatedBy;
    @Column(name = "updated_at")
    public Instant updatedAt;

    public CrmAccount() {
    }
}
