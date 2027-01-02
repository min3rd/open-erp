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

/** Accounting entity AccEquityEvents -> acc_equity_events. Registered in Entity Registry (moduleKey="accounting"). */
@Entity
@Table(name = "acc_equity_events")
@RegisterEntity(
    entityName = "AccEquityEvents",
    moduleKey = "accounting",
    table = "acc_equity_events",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.accounting.repository.AccEquityEventsRepository",
    fields = {"id", "tenantId", "eventCode", "eventType", "effectiveDate", "shareDelta", "parValue", "issuePrice", "issueCost", "resolutionNo", "resolutionFileId", "journalEntryId", "status", "isDemoData", "createdAt"}
)
public class AccEquityEvents {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "event_code")
    public String eventCode;
    @Column(name = "event_type")
    public String eventType;
    @Column(name = "effective_date")
    public LocalDate effectiveDate;
    @Column(name = "share_delta")
    public Long shareDelta;
    @Column(name = "par_value")
    public BigDecimal parValue;
    @Column(name = "issue_price")
    public BigDecimal issuePrice;
    @Column(name = "issue_cost")
    public BigDecimal issueCost;
    @Column(name = "resolution_no")
    public String resolutionNo;
    @Column(name = "resolution_file_id")
    public UUID resolutionFileId;
    @Column(name = "journal_entry_id")
    public UUID journalEntryId;
    @Column(name = "status")
    public String status;
    @Column(name = "is_demo_data")
    public Boolean isDemoData;
    @Column(name = "created_at")
    public Instant createdAt;

    public AccEquityEvents() {
    }
}
