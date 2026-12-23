package com.vn9melody.openerp.plugins.crm.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import com.vn9melody.openerp.plugins.crm.enums.AssignmentStrategy;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.lang.Boolean;
import java.lang.Integer;
import java.lang.String;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** CRM entity CrmLeadAssignmentRule -> crm_lead_assignment_rules. Registered in Entity Registry (moduleKey="crm"). */
@Entity
@Table(name = "crm_lead_assignment_rules")
@RegisterEntity(
    entityName = "CrmLeadAssignmentRule",
    moduleKey = "crm",
    table = "crm_lead_assignment_rules",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.crm.repository.CrmLeadAssignmentRuleRepository",
    fields = {"id", "tenantId", "branchId", "teamId", "sourceCode", "strategy", "targetEmployeeIds", "nextPointer", "priority", "slaFirstContactHours", "autoReclaim", "isActive", "createdBy", "createdAt", "updatedBy", "updatedAt"}
)
public class CrmLeadAssignmentRule {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "branch_id")
    public UUID branchId;
    @Column(name = "team_id")
    public UUID teamId;
    @Column(name = "source_code")
    public String sourceCode;
    @Enumerated(EnumType.STRING)
    @Column(name = "strategy")
    public AssignmentStrategy strategy;
    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "target_employee_ids")
    public UUID[] targetEmployeeIds;
    @Column(name = "next_pointer")
    public Integer nextPointer;
    @Column(name = "priority")
    public Integer priority;
    @Column(name = "sla_first_contact_hours")
    public Integer slaFirstContactHours;
    @Column(name = "auto_reclaim")
    public Boolean autoReclaim;
    @Column(name = "is_active")
    public Boolean isActive;
    @Column(name = "created_by")
    public UUID createdBy;
    @Column(name = "created_at")
    public Instant createdAt;
    @Column(name = "updated_by")
    public UUID updatedBy;
    @Column(name = "updated_at")
    public Instant updatedAt;

    public CrmLeadAssignmentRule() {
    }
}
