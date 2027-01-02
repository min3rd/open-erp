package com.vn9melody.openerp.plugins.accounting.entity;

import com.fasterxml.jackson.databind.JsonNode;
import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** Accounting entity AccProvisionRuns -> acc_provision_runs. Registered in Entity Registry (moduleKey="accounting"). */
@Entity
@Table(name = "acc_provision_runs")
@RegisterEntity(
    entityName = "AccProvisionRuns",
    moduleKey = "accounting",
    table = "acc_provision_runs",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.accounting.repository.AccProvisionRunsRepository",
    fields = {"id", "tenantId", "periodKey", "provisionType", "calcSnapshot", "adjustmentAmount", "journalEntryId", "status", "createdBy", "isDemoData", "createdAt"}
)
public class AccProvisionRuns {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "period_key")
    public String periodKey;
    @Column(name = "provision_type")
    public String provisionType;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "calc_snapshot")
    public JsonNode calcSnapshot;
    @Column(name = "adjustment_amount")
    public BigDecimal adjustmentAmount;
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

    public AccProvisionRuns() {
    }
}
