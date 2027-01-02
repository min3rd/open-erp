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

/** Accounting entity AccOpeningBalanceBatches -> acc_opening_balance_batches. Registered in Entity Registry (moduleKey="accounting"). */
@Entity
@Table(name = "acc_opening_balance_batches")
@RegisterEntity(
    entityName = "AccOpeningBalanceBatches",
    moduleKey = "accounting",
    table = "acc_opening_balance_batches",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.accounting.repository.AccOpeningBalanceBatchesRepository",
    fields = {"id", "tenantId", "batchCode", "asOfDate", "totalDebit", "totalCredit", "linesJson", "status", "journalEntryId", "postedBy", "postedAt", "isDemoData", "createdAt"}
)
public class AccOpeningBalanceBatches {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "batch_code")
    public String batchCode;
    @Column(name = "as_of_date")
    public LocalDate asOfDate;
    @Column(name = "total_debit")
    public BigDecimal totalDebit;
    @Column(name = "total_credit")
    public BigDecimal totalCredit;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "lines_json")
    public JsonNode linesJson;
    @Column(name = "status")
    public String status;
    @Column(name = "journal_entry_id")
    public UUID journalEntryId;
    @Column(name = "posted_by")
    public UUID postedBy;
    @Column(name = "posted_at")
    public Instant postedAt;
    @Column(name = "is_demo_data")
    public Boolean isDemoData;
    @Column(name = "created_at")
    public Instant createdAt;

    public AccOpeningBalanceBatches() {
    }
}
