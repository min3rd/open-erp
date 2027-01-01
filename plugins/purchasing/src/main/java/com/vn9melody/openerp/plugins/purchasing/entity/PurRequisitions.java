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

/** Purchasing entity PurRequisitions -> pur_requisitions. Registered in Entity Registry (moduleKey="purchasing"). */
@Entity
@Table(name = "pur_requisitions")
@RegisterEntity(
    entityName = "PurRequisitions",
    moduleKey = "purchasing",
    table = "pur_requisitions",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.purchasing.repository.PurRequisitionsRepository",
    fields = {"id", "tenantId", "prCode", "sourceType", "refType", "refId", "refCode", "branchId", "departmentId", "requesterUserId", "requiredDate", "totalEstimated", "budgetStatus", "status", "workflowInstanceId", "note", "isDemoData", "formId", "formVersion", "customFieldsData", "createdBy", "createdAt", "updatedBy", "updatedAt"}
)
public class PurRequisitions {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "pr_code")
    public String prCode;
    @Column(name = "source_type")
    public String sourceType;
    @Column(name = "ref_type")
    public String refType;
    @Column(name = "ref_id")
    public UUID refId;
    @Column(name = "ref_code")
    public String refCode;
    @Column(name = "branch_id")
    public UUID branchId;
    @Column(name = "department_id")
    public UUID departmentId;
    @Column(name = "requester_user_id")
    public UUID requesterUserId;
    @Column(name = "required_date")
    public LocalDate requiredDate;
    @Column(name = "total_estimated")
    public BigDecimal totalEstimated;
    @Column(name = "budget_status")
    public String budgetStatus;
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

    public PurRequisitions() {
    }
}
