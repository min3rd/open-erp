package com.vn9melody.openerp.plugins.purchasing.entity;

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

/** Purchasing entity PurServiceEntrySheets -> pur_service_entry_sheets. Registered in Entity Registry (moduleKey="purchasing"). */
@Entity
@Table(name = "pur_service_entry_sheets")
@RegisterEntity(
    entityName = "PurServiceEntrySheets",
    moduleKey = "purchasing",
    table = "pur_service_entry_sheets",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.purchasing.repository.PurServiceEntrySheetsRepository",
    fields = {"id", "tenantId", "sesCode", "poId", "acceptanceDate", "acceptorUserId", "totalAcceptedAmount", "status", "workflowInstanceId", "note", "isDemoData", "formId", "formVersion", "customFieldsData", "createdBy", "createdAt", "updatedBy", "updatedAt"}
)
public class PurServiceEntrySheets {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "ses_code")
    public String sesCode;
    @Column(name = "po_id")
    public UUID poId;
    @Column(name = "acceptance_date")
    public LocalDate acceptanceDate;
    @Column(name = "acceptor_user_id")
    public UUID acceptorUserId;
    @Column(name = "total_accepted_amount")
    public BigDecimal totalAcceptedAmount;
    @Column(name = "status")
    public String status;
    @Column(name = "workflow_instance_id")
    public UUID workflowInstanceId;
    @Column(name = "note")
    public String note;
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

    public PurServiceEntrySheets() {
    }
}
