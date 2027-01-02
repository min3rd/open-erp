package com.vn9melody.openerp.plugins.accounting.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** Accounting entity AccArApOffsets -> acc_ar_ap_offsets. Registered in Entity Registry (moduleKey="accounting"). */
@Entity
@Table(name = "acc_ar_ap_offsets")
@RegisterEntity(
    entityName = "AccArApOffsets",
    moduleKey = "accounting",
    table = "acc_ar_ap_offsets",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.accounting.repository.AccArApOffsetsRepository",
    fields = {"id", "tenantId", "offsetCode", "partnerId", "partnerName", "partnerTaxCode", "offsetDate", "totalOffsetAmount", "fxDiffAmount", "status", "makerUserId", "checkerUserId", "journalEntryId", "isDemoData", "createdAt"}
)
public class AccArApOffsets {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "offset_code")
    public String offsetCode;
    @Column(name = "partner_id")
    public UUID partnerId;
    @Column(name = "partner_name")
    public String partnerName;
    @Column(name = "partner_tax_code")
    public String partnerTaxCode;
    @Column(name = "offset_date")
    public LocalDate offsetDate;
    @Column(name = "total_offset_amount")
    public BigDecimal totalOffsetAmount;
    @Column(name = "fx_diff_amount")
    public BigDecimal fxDiffAmount;
    @Column(name = "status")
    public String status;
    @Column(name = "maker_user_id")
    public UUID makerUserId;
    @Column(name = "checker_user_id")
    public UUID checkerUserId;
    @Column(name = "journal_entry_id")
    public UUID journalEntryId;
    @Column(name = "is_demo_data")
    public Boolean isDemoData;
    @Column(name = "created_at")
    public Instant createdAt;

    public AccArApOffsets() {
    }
}
