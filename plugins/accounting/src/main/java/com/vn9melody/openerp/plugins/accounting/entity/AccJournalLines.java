package com.vn9melody.openerp.plugins.accounting.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.UUID;

/** Accounting entity AccJournalLines -> acc_journal_lines. Registered in Entity Registry (moduleKey="accounting"). */
@Entity
@Table(name = "acc_journal_lines")
@RegisterEntity(
    entityName = "AccJournalLines",
    moduleKey = "accounting",
    table = "acc_journal_lines",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.accounting.repository.AccJournalLinesRepository",
    fields = {"id", "tenantId", "entryId", "lineNo", "accountCode", "debitForeign", "creditForeign", "fxRate", "debitBase", "creditBase", "branchId", "departmentId", "projectId", "partnerId", "businessSegmentId", "geographicRegionId", "cashflowB03Code", "isRelatedParty", "isIntercompany", "ipoProceedItemId", "memo", "isDemoData"}
)
public class AccJournalLines {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "entry_id")
    public UUID entryId;
    @Column(name = "line_no")
    public Integer lineNo;
    @Column(name = "account_code")
    public String accountCode;
    @Column(name = "debit_foreign")
    public BigDecimal debitForeign;
    @Column(name = "credit_foreign")
    public BigDecimal creditForeign;
    @Column(name = "fx_rate")
    public BigDecimal fxRate;
    @Column(name = "debit_base")
    public BigDecimal debitBase;
    @Column(name = "credit_base")
    public BigDecimal creditBase;
    @Column(name = "branch_id")
    public UUID branchId;
    @Column(name = "department_id")
    public UUID departmentId;
    @Column(name = "project_id")
    public UUID projectId;
    @Column(name = "partner_id")
    public UUID partnerId;
    @Column(name = "business_segment_id")
    public String businessSegmentId;
    @Column(name = "geographic_region_id")
    public String geographicRegionId;
    @Column(name = "cashflow_b03_code")
    public String cashflowB03Code;
    @Column(name = "is_related_party")
    public Boolean isRelatedParty;
    @Column(name = "is_intercompany")
    public Boolean isIntercompany;
    @Column(name = "ipo_proceed_item_id")
    public UUID ipoProceedItemId;
    @Column(name = "memo")
    public String memo;
    @Column(name = "is_demo_data")
    public Boolean isDemoData;

    public AccJournalLines() {
    }
}
