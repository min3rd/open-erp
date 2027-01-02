package com.vn9melody.openerp.plugins.accounting.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.UUID;

/** Accounting entity AccArApOffsetLines -> acc_ar_ap_offset_lines. Registered in Entity Registry (moduleKey="accounting"). */
@Entity
@Table(name = "acc_ar_ap_offset_lines")
@RegisterEntity(
    entityName = "AccArApOffsetLines",
    moduleKey = "accounting",
    table = "acc_ar_ap_offset_lines",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.accounting.repository.AccArApOffsetLinesRepository",
    fields = {"id", "tenantId", "offsetId", "arItemId", "apItemId", "amount", "isDemoData"}
)
public class AccArApOffsetLines {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "offset_id")
    public UUID offsetId;
    @Column(name = "ar_item_id")
    public UUID arItemId;
    @Column(name = "ap_item_id")
    public UUID apItemId;
    @Column(name = "amount")
    public BigDecimal amount;
    @Column(name = "is_demo_data")
    public Boolean isDemoData;

    public AccArApOffsetLines() {
    }
}
