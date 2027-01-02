package com.vn9melody.openerp.plugins.accounting.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.UUID;

/** Accounting entity AccExpenseClaimLines -> acc_expense_claim_lines. Registered in Entity Registry (moduleKey="accounting"). */
@Entity
@Table(name = "acc_expense_claim_lines")
@RegisterEntity(
    entityName = "AccExpenseClaimLines",
    moduleKey = "accounting",
    table = "acc_expense_claim_lines",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.accounting.repository.AccExpenseClaimLinesRepository",
    fields = {"id", "tenantId", "claimId", "lineNo", "expenseGroupCode", "amountBeforeTax", "vatRate", "vatAmount", "invoiceNo", "invoiceSeries", "supplierTaxCode", "invoiceFileId", "departmentId", "projectId", "description", "isDemoData"}
)
public class AccExpenseClaimLines {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "claim_id")
    public UUID claimId;
    @Column(name = "line_no")
    public Integer lineNo;
    @Column(name = "expense_group_code")
    public String expenseGroupCode;
    @Column(name = "amount_before_tax")
    public BigDecimal amountBeforeTax;
    @Column(name = "vat_rate")
    public BigDecimal vatRate;
    @Column(name = "vat_amount")
    public BigDecimal vatAmount;
    @Column(name = "invoice_no")
    public String invoiceNo;
    @Column(name = "invoice_series")
    public String invoiceSeries;
    @Column(name = "supplier_tax_code")
    public String supplierTaxCode;
    @Column(name = "invoice_file_id")
    public UUID invoiceFileId;
    @Column(name = "department_id")
    public UUID departmentId;
    @Column(name = "project_id")
    public UUID projectId;
    @Column(name = "description")
    public String description;
    @Column(name = "is_demo_data")
    public Boolean isDemoData;

    public AccExpenseClaimLines() {
    }
}
