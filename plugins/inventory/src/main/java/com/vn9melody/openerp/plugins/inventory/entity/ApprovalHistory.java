package com.vn9melody.openerp.plugins.inventory.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** Sprint 13 entity: ApprovalHistory -> approval_history. Registered in Entity Registry. */
@Entity
@Table(name = "approval_history")
@RegisterEntity(
    entityName = "ApprovalHistory",
    pluginId = "inventory",
    table = "approval_history",
    schemaPattern = "^tenant_[0-9a-f]{8}_inventory$",
    repositorySignature = "com.vn9melody.openerp.plugins.inventory.repository.ApprovalHistoryRepository",
    fields = {"tenantId", "targetType", "targetId", "workflowInstanceId", "stepNo", "actorId", "roleCode", "decision", "comment", "decidedAt"}
)
public class ApprovalHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    public Long id;

    @Column(name = "tenant_id")
    public UUID tenantId;

    @Column(name = "target_type")
    public String targetType;

    @Column(name = "target_id")
    public UUID targetId;

    @Column(name = "workflow_instance_id")
    public UUID workflowInstanceId;

    @Column(name = "step_no")
    public int stepNo;

    @Column(name = "actor_id")
    public UUID actorId;

    @Column(name = "role_code")
    public String roleCode;

    @Column(name = "decision")
    public String decision;

    @Column(name = "comment")
    public String comment;

    @Column(name = "decided_at")
    public Instant decidedAt;

    public ApprovalHistory() {
    }
}
