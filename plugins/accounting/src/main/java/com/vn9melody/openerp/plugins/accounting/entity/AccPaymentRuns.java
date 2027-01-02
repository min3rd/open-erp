package com.vn9melody.openerp.plugins.accounting.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** Accounting entity AccPaymentRuns -> acc_payment_runs. Registered in Entity Registry (moduleKey="accounting"). */
@Entity
@Table(name = "acc_payment_runs")
@RegisterEntity(
    entityName = "AccPaymentRuns",
    moduleKey = "accounting",
    table = "acc_payment_runs",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.accounting.repository.AccPaymentRunsRepository",
    fields = {"id", "tenantId", "runCode", "bankAccountId", "scheduledDate", "totalAmount", "bankExportTemplate", "status", "approverUserId", "workflowInstanceId", "createdBy", "isDemoData", "createdAt"}
)
public class AccPaymentRuns {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "run_code")
    public String runCode;
    @Column(name = "bank_account_id")
    public UUID bankAccountId;
    @Column(name = "scheduled_date")
    public LocalDate scheduledDate;
    @Column(name = "total_amount")
    public BigDecimal totalAmount;
    @Column(name = "bank_export_template")
    public String bankExportTemplate;
    @Column(name = "status")
    public String status;
    @Column(name = "approver_user_id")
    public UUID approverUserId;
    @Column(name = "workflow_instance_id")
    public UUID workflowInstanceId;
    @Column(name = "created_by")
    public UUID createdBy;
    @Column(name = "is_demo_data")
    public Boolean isDemoData;
    @Column(name = "created_at")
    public Instant createdAt;

    public AccPaymentRuns() {
    }
}
