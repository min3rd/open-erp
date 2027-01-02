package com.vn9melody.openerp.plugins.accounting.entity;

import com.fasterxml.jackson.databind.JsonNode;
import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** Accounting entity AccJournalEntries -> acc_journal_entries. Registered in Entity Registry (moduleKey="accounting"). */
@Entity
@Table(name = "acc_journal_entries")
@RegisterEntity(
    entityName = "AccJournalEntries",
    moduleKey = "accounting",
    table = "acc_journal_entries",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.accounting.repository.AccJournalEntriesRepository",
    fields = {"id", "tenantId", "entryCode", "entryType", "periodId", "periodKey", "postingDate", "currencyCode", "totalDebitBase", "totalCreditBase", "description", "sourceModule", "sourceDocId", "sourceDocCode", "reversedEntryId", "status", "makerUserId", "checkerUserId", "postedAt", "formId", "formVersion", "customFieldsData", "isDemoData", "createdAt"}
)
public class AccJournalEntries {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "entry_code")
    public String entryCode;
    @Column(name = "entry_type")
    public String entryType;
    @Column(name = "period_id")
    public UUID periodId;
    @Column(name = "period_key")
    public String periodKey;
    @Column(name = "posting_date")
    public LocalDate postingDate;
    @Column(name = "currency_code")
    public String currencyCode;
    @Column(name = "total_debit_base")
    public BigDecimal totalDebitBase;
    @Column(name = "total_credit_base")
    public BigDecimal totalCreditBase;
    @Column(name = "description")
    public String description;
    @Column(name = "source_module")
    public String sourceModule;
    @Column(name = "source_doc_id")
    public UUID sourceDocId;
    @Column(name = "source_doc_code")
    public String sourceDocCode;
    @Column(name = "reversed_entry_id")
    public UUID reversedEntryId;
    @Column(name = "status")
    public String status;
    @Column(name = "maker_user_id")
    public UUID makerUserId;
    @Column(name = "checker_user_id")
    public UUID checkerUserId;
    @Column(name = "posted_at")
    public Instant postedAt;
    @Column(name = "form_id")
    public UUID formId;
    @Column(name = "form_version")
    public Integer formVersion;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "custom_fields_data")
    public JsonNode customFieldsData;
    @Column(name = "is_demo_data")
    public Boolean isDemoData;
    @Column(name = "created_at")
    public Instant createdAt;

    public AccJournalEntries() {
    }
}
