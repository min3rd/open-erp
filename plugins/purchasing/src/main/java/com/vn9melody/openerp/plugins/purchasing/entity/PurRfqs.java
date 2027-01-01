package com.vn9melody.openerp.plugins.purchasing.entity;

import com.fasterxml.jackson.databind.JsonNode;
import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** Purchasing entity PurRfqs -> pur_rfqs. Registered in Entity Registry (moduleKey="purchasing"). */
@Entity
@Table(name = "pur_rfqs")
@RegisterEntity(
    entityName = "PurRfqs",
    moduleKey = "purchasing",
    table = "pur_rfqs",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.purchasing.repository.PurRfqsRepository",
    fields = {"id", "tenantId", "rfqCode", "title", "quoteRound", "quoteDeadline", "deliveryTerms", "status", "awardJustification", "requiresAwardApproval", "workflowInstanceId", "isDemoData", "formId", "formVersion", "customFieldsData", "createdBy", "createdAt", "updatedBy", "updatedAt"}
)
public class PurRfqs {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "rfq_code")
    public String rfqCode;
    @Column(name = "title")
    public String title;
    @Column(name = "quote_round")
    public Integer quoteRound;
    @Column(name = "quote_deadline")
    public LocalDate quoteDeadline;
    @Column(name = "delivery_terms")
    public String deliveryTerms;
    @Column(name = "status")
    public String status;
    @Column(name = "award_justification")
    public String awardJustification;
    @Column(name = "requires_award_approval")
    public Boolean requiresAwardApproval;
    @Column(name = "workflow_instance_id")
    public UUID workflowInstanceId;
    @Column(name = "is_demo_data")
    public Boolean isDemoData;
    @Column(name = "form_id")
    public UUID formId;
    @Column(name = "form_version")
    public Integer formVersion;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "custom_fields_data")
    public JsonNode customFieldsData;
    @Column(name = "created_by")
    public UUID createdBy;
    @Column(name = "created_at")
    public Instant createdAt;
    @Column(name = "updated_by")
    public UUID updatedBy;
    @Column(name = "updated_at")
    public Instant updatedAt;

    public PurRfqs() {
    }
}
