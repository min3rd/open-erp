package com.vn9melody.openerp.plugins.crm.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import com.vn9melody.openerp.plugins.crm.enums.PriceListAppliesTo;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.lang.Boolean;
import java.lang.Integer;
import java.lang.String;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** CRM entity CrmPriceList -> crm_price_lists. Registered in Entity Registry (moduleKey="crm"). */
@Entity
@Table(name = "crm_price_lists")
@RegisterEntity(
    entityName = "CrmPriceList",
    moduleKey = "crm",
    table = "crm_price_lists",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.crm.repository.CrmPriceListRepository",
    fields = {"id", "tenantId", "code", "name", "appliesTo", "customerId", "tier", "branchId", "currencyCode", "validFrom", "validTo", "priority", "isActive", "createdBy", "createdAt", "updatedBy", "updatedAt"}
)
public class CrmPriceList {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "code")
    public String code;
    @Column(name = "name")
    public String name;
    @Enumerated(EnumType.STRING)
    @Column(name = "applies_to")
    public PriceListAppliesTo appliesTo;
    @Column(name = "customer_id")
    public UUID customerId;
    @Column(name = "tier")
    public String tier;
    @Column(name = "branch_id")
    public UUID branchId;
    @Column(name = "currency_code")
    public String currencyCode;
    @Column(name = "valid_from")
    public LocalDate validFrom;
    @Column(name = "valid_to")
    public LocalDate validTo;
    @Column(name = "priority")
    public Integer priority;
    @Column(name = "is_active")
    public Boolean isActive;
    @Column(name = "created_by")
    public UUID createdBy;
    @Column(name = "created_at")
    public Instant createdAt;
    @Column(name = "updated_by")
    public UUID updatedBy;
    @Column(name = "updated_at")
    public Instant updatedAt;

    public CrmPriceList() {
    }
}
