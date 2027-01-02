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

/** Accounting entity AccEmployeeAdvances -> acc_employee_advances. Registered in Entity Registry (moduleKey="accounting"). */
@Entity
@Table(name = "acc_employee_advances")
@RegisterEntity(
    entityName = "AccEmployeeAdvances",
    moduleKey = "accounting",
    table = "acc_employee_advances",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.accounting.repository.AccEmployeeAdvancesRepository",
    fields = {"id", "tenantId", "advanceCode", "employeeId", "employeeName", "requesterUserId", "approverUserId", "projectId", "departmentId", "requestedAmount", "disbursedAmount", "settledAmount", "dueDate", "reason", "status", "disburseVoucherId", "formId", "formVersion", "customFieldsData", "isDemoData", "createdAt", "updatedAt"}
)
public class AccEmployeeAdvances {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "advance_code")
    public String advanceCode;
    @Column(name = "employee_id")
    public UUID employeeId;
    @Column(name = "employee_name")
    public String employeeName;
    @Column(name = "requester_user_id")
    public UUID requesterUserId;
    @Column(name = "approver_user_id")
    public UUID approverUserId;
    @Column(name = "project_id")
    public UUID projectId;
    @Column(name = "department_id")
    public UUID departmentId;
    @Column(name = "requested_amount")
    public BigDecimal requestedAmount;
    @Column(name = "disbursed_amount")
    public BigDecimal disbursedAmount;
    @Column(name = "settled_amount")
    public BigDecimal settledAmount;
    @Column(name = "due_date")
    public LocalDate dueDate;
    @Column(name = "reason")
    public String reason;
    @Column(name = "status")
    public String status;
    @Column(name = "disburse_voucher_id")
    public UUID disburseVoucherId;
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
    @Column(name = "updated_at")
    public Instant updatedAt;

    public AccEmployeeAdvances() {
    }
}
