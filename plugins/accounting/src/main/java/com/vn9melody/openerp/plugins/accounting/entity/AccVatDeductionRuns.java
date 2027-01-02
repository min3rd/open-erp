package com.vn9melody.openerp.plugins.accounting.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** Accounting entity AccVatDeductionRuns -> acc_vat_deduction_runs. Registered in Entity Registry (moduleKey="accounting"). */
@Entity
@Table(name = "acc_vat_deduction_runs")
@RegisterEntity(
    entityName = "AccVatDeductionRuns",
    moduleKey = "accounting",
    table = "acc_vat_deduction_runs",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.accounting.repository.AccVatDeductionRunsRepository",
    fields = {"id", "tenantId", "periodKey", "inputVat", "outputVat", "deductedAmount", "carryForwardInput", "payableAmount", "journalEntryId", "status", "createdBy", "isDemoData", "createdAt"}
)
public class AccVatDeductionRuns {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "period_key")
    public String periodKey;
    @Column(name = "input_vat")
    public BigDecimal inputVat;
    @Column(name = "output_vat")
    public BigDecimal outputVat;
    @Column(name = "deducted_amount")
    public BigDecimal deductedAmount;
    @Column(name = "carry_forward_input")
    public BigDecimal carryForwardInput;
    @Column(name = "payable_amount")
    public BigDecimal payableAmount;
    @Column(name = "journal_entry_id")
    public UUID journalEntryId;
    @Column(name = "status")
    public String status;
    @Column(name = "created_by")
    public UUID createdBy;
    @Column(name = "is_demo_data")
    public Boolean isDemoData;
    @Column(name = "created_at")
    public Instant createdAt;

    public AccVatDeductionRuns() {
    }
}
