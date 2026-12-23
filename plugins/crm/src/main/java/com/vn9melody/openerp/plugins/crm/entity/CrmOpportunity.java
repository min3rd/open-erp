package com.vn9melody.openerp.plugins.crm.entity;

import com.fasterxml.jackson.databind.JsonNode;
import com.vn9melody.openerp.core.registry.RegisterEntity;
import com.vn9melody.openerp.plugins.crm.enums.OpportunityStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.lang.String;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** CRM entity CrmOpportunity -> crm_opportunities. Registered in Entity Registry (moduleKey="crm"). */
@Entity
@Table(name = "crm_opportunities")
@RegisterEntity(
    entityName = "CrmOpportunity",
    moduleKey = "crm",
    table = "crm_opportunities",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.crm.repository.CrmOpportunityRepository",
    fields = {"id", "tenantId", "opportunityCode", "accountId", "contactId", "pipelineId", "stageId", "name", "expectedAmount", "currencyCode", "probability", "weightedAmount", "expectedCloseDate", "status", "lostReasonCode", "ownerEmployeeId", "branchId", "teamId", "sourceLeadId", "stageEnteredAt", "customFieldsData", "formVersion", "archivedAt", "createdBy", "createdAt", "updatedBy", "updatedAt"}
)
public class CrmOpportunity {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "opportunity_code")
    public String opportunityCode;
    @Column(name = "account_id")
    public UUID accountId;
    @Column(name = "contact_id")
    public UUID contactId;
    @Column(name = "pipeline_id")
    public UUID pipelineId;
    @Column(name = "stage_id")
    public UUID stageId;
    @Column(name = "name")
    public String name;
    @Column(name = "expected_amount")
    public BigDecimal expectedAmount;
    @Column(name = "currency_code")
    public String currencyCode;
    @Column(name = "probability")
    public BigDecimal probability;
    @Column(name = "weighted_amount")
    public BigDecimal weightedAmount;
    @Column(name = "expected_close_date")
    public LocalDate expectedCloseDate;
    @Enumerated(EnumType.STRING)
    @Column(name = "status")
    public OpportunityStatus status;
    @Column(name = "lost_reason_code")
    public String lostReasonCode;
    @Column(name = "owner_employee_id")
    public UUID ownerEmployeeId;
    @Column(name = "branch_id")
    public UUID branchId;
    @Column(name = "team_id")
    public UUID teamId;
    @Column(name = "source_lead_id")
    public UUID sourceLeadId;
    @Column(name = "stage_entered_at")
    public Instant stageEnteredAt;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "custom_fields_data")
    public JsonNode customFieldsData;
    @Column(name = "form_version")
    public String formVersion;
    @Column(name = "archived_at")
    public Instant archivedAt;
    @Column(name = "created_by")
    public UUID createdBy;
    @Column(name = "created_at")
    public Instant createdAt;
    @Column(name = "updated_by")
    public UUID updatedBy;
    @Column(name = "updated_at")
    public Instant updatedAt;

    public CrmOpportunity() {
    }
}
