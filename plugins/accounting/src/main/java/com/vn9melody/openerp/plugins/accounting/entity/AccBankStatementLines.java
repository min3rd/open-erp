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

/** Accounting entity AccBankStatementLines -> acc_bank_statement_lines. Registered in Entity Registry (moduleKey="accounting"). */
@Entity
@Table(name = "acc_bank_statement_lines")
@RegisterEntity(
    entityName = "AccBankStatementLines",
    moduleKey = "accounting",
    table = "acc_bank_statement_lines",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.accounting.repository.AccBankStatementLinesRepository",
    fields = {"id", "tenantId", "importId", "bankAccountId", "sourceType", "txDate", "amount", "description", "bankRefNo", "txHash", "matchStatus", "matchedRefs", "matchedBy", "matchedAt", "isDemoData"}
)
public class AccBankStatementLines {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "import_id")
    public UUID importId;
    @Column(name = "bank_account_id")
    public UUID bankAccountId;
    @Column(name = "source_type")
    public String sourceType;
    @Column(name = "tx_date")
    public LocalDate txDate;
    @Column(name = "amount")
    public BigDecimal amount;
    @Column(name = "description")
    public String description;
    @Column(name = "bank_ref_no")
    public String bankRefNo;
    @Column(name = "tx_hash")
    public String txHash;
    @Column(name = "match_status")
    public String matchStatus;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "matched_refs")
    public JsonNode matchedRefs;
    @Column(name = "matched_by")
    public UUID matchedBy;
    @Column(name = "matched_at")
    public Instant matchedAt;
    @Column(name = "is_demo_data")
    public Boolean isDemoData;

    public AccBankStatementLines() {
    }
}
