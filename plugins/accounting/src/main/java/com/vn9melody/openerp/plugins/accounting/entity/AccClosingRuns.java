package com.vn9melody.openerp.plugins.accounting.entity;

import com.fasterxml.jackson.databind.JsonNode;
import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** Accounting entity AccClosingRuns -> acc_closing_runs. Registered in Entity Registry (moduleKey="accounting"). */
@Entity
@Table(name = "acc_closing_runs")
@RegisterEntity(
    entityName = "AccClosingRuns",
    moduleKey = "accounting",
    table = "acc_closing_runs",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.accounting.repository.AccClosingRunsRepository",
    fields = {"id", "tenantId", "periodKey", "checklistJson", "attachmentsJson", "passedCount", "closingEntryId", "status", "updatedBy", "isDemoData", "updatedAt"}
)
public class AccClosingRuns {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "period_key")
    public String periodKey;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "checklist_json")
    public JsonNode checklistJson;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "attachments_json")
    public JsonNode attachmentsJson;
    @Column(name = "passed_count")
    public Integer passedCount;
    @Column(name = "closing_entry_id")
    public UUID closingEntryId;
    @Column(name = "status")
    public String status;
    @Column(name = "updated_by")
    public UUID updatedBy;
    @Column(name = "is_demo_data")
    public Boolean isDemoData;
    @Column(name = "updated_at")
    public Instant updatedAt;

    public AccClosingRuns() {
    }
}
