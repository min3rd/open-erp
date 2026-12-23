package com.vn9melody.openerp.plugins.crm.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import com.vn9melody.openerp.plugins.crm.enums.PaymentAllocationType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** CRM entity CrmPaymentAllocation -> crm_payment_allocations. Registered in Entity Registry (moduleKey="crm"). */
@Entity
@Table(name = "crm_payment_allocations")
@RegisterEntity(
    entityName = "CrmPaymentAllocation",
    moduleKey = "crm",
    table = "crm_payment_allocations",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.crm.repository.CrmPaymentAllocationRepository",
    fields = {"id", "tenantId", "receiptId", "accountId", "orderId", "milestoneId", "amount", "allocationType", "createdBy", "createdAt"}
)
public class CrmPaymentAllocation {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "receipt_id")
    public UUID receiptId;
    @Column(name = "account_id")
    public UUID accountId;
    @Column(name = "order_id")
    public UUID orderId;
    @Column(name = "milestone_id")
    public UUID milestoneId;
    @Column(name = "amount")
    public BigDecimal amount;
    @Enumerated(EnumType.STRING)
    @Column(name = "allocation_type")
    public PaymentAllocationType allocationType;
    @Column(name = "created_by")
    public UUID createdBy;
    @Column(name = "created_at")
    public Instant createdAt;

    public CrmPaymentAllocation() {
    }
}
