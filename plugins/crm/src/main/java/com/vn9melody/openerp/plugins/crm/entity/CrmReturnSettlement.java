package com.vn9melody.openerp.plugins.crm.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import com.vn9melody.openerp.plugins.crm.enums.ReturnSettlementStatus;
import com.vn9melody.openerp.plugins.crm.enums.RmaMethod;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.lang.String;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** CRM entity CrmReturnSettlement -> crm_return_settlements. Registered in Entity Registry (moduleKey="crm"). */
@Entity
@Table(name = "crm_return_settlements")
@RegisterEntity(
    entityName = "CrmReturnSettlement",
    moduleKey = "crm",
    table = "crm_return_settlements",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.crm.repository.CrmReturnSettlementRepository",
    fields = {"id", "tenantId", "rmaId", "method", "ledgerEntryId", "refundReceiptId", "exchangeOrderId", "amount", "status", "idempotencyKey", "createdBy", "createdAt"}
)
public class CrmReturnSettlement {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "rma_id")
    public UUID rmaId;
    @Enumerated(EnumType.STRING)
    @Column(name = "method")
    public RmaMethod method;
    @Column(name = "ledger_entry_id")
    public UUID ledgerEntryId;
    @Column(name = "refund_receipt_id")
    public UUID refundReceiptId;
    @Column(name = "exchange_order_id")
    public UUID exchangeOrderId;
    @Column(name = "amount")
    public BigDecimal amount;
    @Enumerated(EnumType.STRING)
    @Column(name = "status")
    public ReturnSettlementStatus status;
    @Column(name = "idempotency_key")
    public String idempotencyKey;
    @Column(name = "created_by")
    public UUID createdBy;
    @Column(name = "created_at")
    public Instant createdAt;

    public CrmReturnSettlement() {
    }
}
