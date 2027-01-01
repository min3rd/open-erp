package com.vn9melody.openerp.plugins.purchasing.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** Purchasing entity PurPaymentAllocations -> pur_payment_allocations. Registered in Entity Registry (moduleKey="purchasing"). */
@Entity
@Table(name = "pur_payment_allocations")
@RegisterEntity(
    entityName = "PurPaymentAllocations",
    moduleKey = "purchasing",
    table = "pur_payment_allocations",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.purchasing.repository.PurPaymentAllocationsRepository",
    fields = {"id", "tenantId", "paymentId", "billId", "poId", "debitNoteId", "allocatedAmount", "isDemoData", "createdAt"}
)
public class PurPaymentAllocations {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "payment_id")
    public UUID paymentId;
    @Column(name = "bill_id")
    public UUID billId;
    @Column(name = "po_id")
    public UUID poId;
    @Column(name = "debit_note_id")
    public UUID debitNoteId;
    @Column(name = "allocated_amount")
    public BigDecimal allocatedAmount;
    @Column(name = "is_demo_data")
    public Boolean isDemoData;
    @Column(name = "created_at")
    public Instant createdAt;

    public PurPaymentAllocations() {
    }
}
