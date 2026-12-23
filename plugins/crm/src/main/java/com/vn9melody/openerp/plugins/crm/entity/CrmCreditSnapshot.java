package com.vn9melody.openerp.plugins.crm.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.lang.Boolean;
import java.lang.String;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** CRM entity CrmCreditSnapshot -> crm_credit_snapshots. Registered in Entity Registry (moduleKey="crm"). */
@Entity
@Table(name = "crm_credit_snapshots")
@RegisterEntity(
    entityName = "CrmCreditSnapshot",
    moduleKey = "crm",
    table = "crm_credit_snapshots",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.crm.repository.CrmCreditSnapshotRepository",
    fields = {"id", "tenantId", "accountId", "creditLimit", "creditLimitUnlimited", "openReceivable", "pendingExposure", "remainingCredit", "currencyCode", "asOf", "createdBy", "createdAt", "updatedBy", "updatedAt"}
)
public class CrmCreditSnapshot {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "account_id")
    public UUID accountId;
    @Column(name = "credit_limit")
    public BigDecimal creditLimit;
    @Column(name = "credit_limit_unlimited")
    public Boolean creditLimitUnlimited;
    @Column(name = "open_receivable")
    public BigDecimal openReceivable;
    @Column(name = "pending_exposure")
    public BigDecimal pendingExposure;
    @Column(name = "remaining_credit")
    public BigDecimal remainingCredit;
    @Column(name = "currency_code")
    public String currencyCode;
    @Column(name = "as_of")
    public Instant asOf;
    @Column(name = "created_by")
    public UUID createdBy;
    @Column(name = "created_at")
    public Instant createdAt;
    @Column(name = "updated_by")
    public UUID updatedBy;
    @Column(name = "updated_at")
    public Instant updatedAt;

    public CrmCreditSnapshot() {
    }
}
