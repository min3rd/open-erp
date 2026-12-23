package com.vn9melody.openerp.plugins.crm.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import com.vn9melody.openerp.plugins.crm.enums.MilestoneStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.lang.Integer;
import java.lang.String;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** CRM entity CrmPaymentMilestone -> crm_payment_milestones. Registered in Entity Registry (moduleKey="crm"). */
@Entity
@Table(name = "crm_payment_milestones")
@RegisterEntity(
    entityName = "CrmPaymentMilestone",
    moduleKey = "crm",
    table = "crm_payment_milestones",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.crm.repository.CrmPaymentMilestoneRepository",
    fields = {"id", "tenantId", "contractId", "salesOrderId", "milestoneNo", "name", "dueDate", "amount", "paidAmount", "status", "createdBy", "createdAt", "updatedBy", "updatedAt"}
)
public class CrmPaymentMilestone {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "contract_id")
    public UUID contractId;
    @Column(name = "sales_order_id")
    public UUID salesOrderId;
    @Column(name = "milestone_no")
    public Integer milestoneNo;
    @Column(name = "name")
    public String name;
    @Column(name = "due_date")
    public LocalDate dueDate;
    @Column(name = "amount")
    public BigDecimal amount;
    @Column(name = "paid_amount")
    public BigDecimal paidAmount;
    @Enumerated(EnumType.STRING)
    @Column(name = "status")
    public MilestoneStatus status;
    @Column(name = "created_by")
    public UUID createdBy;
    @Column(name = "created_at")
    public Instant createdAt;
    @Column(name = "updated_by")
    public UUID updatedBy;
    @Column(name = "updated_at")
    public Instant updatedAt;

    public CrmPaymentMilestone() {
    }
}
