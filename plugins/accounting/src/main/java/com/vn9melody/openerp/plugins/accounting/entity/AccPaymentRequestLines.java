package com.vn9melody.openerp.plugins.accounting.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.UUID;

/** Accounting entity AccPaymentRequestLines -> acc_payment_request_lines. Registered in Entity Registry (moduleKey="accounting"). */
@Entity
@Table(name = "acc_payment_request_lines")
@RegisterEntity(
    entityName = "AccPaymentRequestLines",
    moduleKey = "accounting",
    table = "acc_payment_request_lines",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.accounting.repository.AccPaymentRequestLinesRepository",
    fields = {"id", "tenantId", "requestId", "lineNo", "cashflowCategoryCode", "amount", "branchId", "departmentId", "projectId", "businessSegmentId", "allocationPct", "ipoProceedItemId", "note", "isDemoData"}
)
public class AccPaymentRequestLines {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "request_id")
    public UUID requestId;
    @Column(name = "line_no")
    public Integer lineNo;
    @Column(name = "cashflow_category_code")
    public String cashflowCategoryCode;
    @Column(name = "amount")
    public BigDecimal amount;
    @Column(name = "branch_id")
    public UUID branchId;
    @Column(name = "department_id")
    public UUID departmentId;
    @Column(name = "project_id")
    public UUID projectId;
    @Column(name = "business_segment_id")
    public String businessSegmentId;
    @Column(name = "allocation_pct")
    public BigDecimal allocationPct;
    @Column(name = "ipo_proceed_item_id")
    public UUID ipoProceedItemId;
    @Column(name = "note")
    public String note;
    @Column(name = "is_demo_data")
    public Boolean isDemoData;

    public AccPaymentRequestLines() {
    }
}
