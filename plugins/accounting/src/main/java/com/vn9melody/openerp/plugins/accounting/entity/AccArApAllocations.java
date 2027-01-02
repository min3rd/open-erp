package com.vn9melody.openerp.plugins.accounting.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** Accounting entity AccArApAllocations -> acc_ar_ap_allocations. Registered in Entity Registry (moduleKey="accounting"). */
@Entity
@Table(name = "acc_ar_ap_allocations")
@RegisterEntity(
    entityName = "AccArApAllocations",
    moduleKey = "accounting",
    table = "acc_ar_ap_allocations",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.accounting.repository.AccArApAllocationsRepository",
    fields = {"id", "tenantId", "openItemId", "voucherId", "prepaymentItemId", "settledAmount", "discountAmount", "fxDiffAmount", "allocatedBy", "isDemoData", "allocatedAt"}
)
public class AccArApAllocations {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "open_item_id")
    public UUID openItemId;
    @Column(name = "voucher_id")
    public UUID voucherId;
    @Column(name = "prepayment_item_id")
    public UUID prepaymentItemId;
    @Column(name = "settled_amount")
    public BigDecimal settledAmount;
    @Column(name = "discount_amount")
    public BigDecimal discountAmount;
    @Column(name = "fx_diff_amount")
    public BigDecimal fxDiffAmount;
    @Column(name = "allocated_by")
    public UUID allocatedBy;
    @Column(name = "is_demo_data")
    public Boolean isDemoData;
    @Column(name = "allocated_at")
    public Instant allocatedAt;

    public AccArApAllocations() {
    }
}
