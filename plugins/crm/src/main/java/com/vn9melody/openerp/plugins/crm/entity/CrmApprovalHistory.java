package com.vn9melody.openerp.plugins.crm.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import com.vn9melody.openerp.plugins.crm.enums.ApprovalDecision;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.Immutable;
import java.lang.Integer;
import java.lang.String;
import java.time.Instant;
import java.util.UUID;

/** CRM entity CrmApprovalHistory -> crm_approval_history. Registered in Entity Registry (moduleKey="crm"). */
@Entity
@Immutable
@Table(name = "crm_approval_history")
@RegisterEntity(
    entityName = "CrmApprovalHistory",
    moduleKey = "crm",
    table = "crm_approval_history",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.crm.repository.CrmApprovalHistoryRepository",
    fields = {"id", "tenantId", "entityType", "entityId", "workflowInstanceId", "stepNo", "decision", "actorId", "actorRole", "comment", "decidedAt", "sourceEventId", "createdAt"}
)
public class CrmApprovalHistory {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "entity_type")
    public String entityType;
    @Column(name = "entity_id")
    public UUID entityId;
    @Column(name = "workflow_instance_id")
    public UUID workflowInstanceId;
    @Column(name = "step_no")
    public Integer stepNo;
    @Enumerated(EnumType.STRING)
    @Column(name = "decision")
    public ApprovalDecision decision;
    @Column(name = "actor_id")
    public UUID actorId;
    @Column(name = "actor_role")
    public String actorRole;
    @Column(name = "comment")
    public String comment;
    @Column(name = "decided_at")
    public Instant decidedAt;
    @Column(name = "source_event_id")
    public UUID sourceEventId;
    @Column(name = "created_at")
    public Instant createdAt;

    public CrmApprovalHistory() {
    }
}
