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

/** Accounting entity AccDisclosureFilings -> acc_disclosure_filings. Registered in Entity Registry (moduleKey="accounting"). */
@Entity
@Table(name = "acc_disclosure_filings")
@RegisterEntity(
    entityName = "AccDisclosureFilings",
    moduleKey = "accounting",
    table = "acc_disclosure_filings",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.accounting.repository.AccDisclosureFilingsRepository",
    fields = {"id", "tenantId", "filingCode", "periodKey", "filingType", "dueDate", "triggerReasons", "varianceYoyPct", "varianceAuditPct", "explanationText", "status", "docOutputId", "filedAt", "isDemoData", "createdAt"}
)
public class AccDisclosureFilings {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "filing_code")
    public String filingCode;
    @Column(name = "period_key")
    public String periodKey;
    @Column(name = "filing_type")
    public String filingType;
    @Column(name = "due_date")
    public LocalDate dueDate;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "trigger_reasons")
    public JsonNode triggerReasons;
    @Column(name = "variance_yoy_pct")
    public BigDecimal varianceYoyPct;
    @Column(name = "variance_audit_pct")
    public BigDecimal varianceAuditPct;
    @Column(name = "explanation_text")
    public String explanationText;
    @Column(name = "status")
    public String status;
    @Column(name = "doc_output_id")
    public UUID docOutputId;
    @Column(name = "filed_at")
    public Instant filedAt;
    @Column(name = "is_demo_data")
    public Boolean isDemoData;
    @Column(name = "created_at")
    public Instant createdAt;

    public AccDisclosureFilings() {
    }
}
