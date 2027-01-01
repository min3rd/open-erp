package com.vn9melody.openerp.plugins.purchasing.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** Purchasing entity PurApprovalLogs -> pur_approval_logs. Registered in Entity Registry (moduleKey="purchasing"). */
@Entity
@Table(name = "pur_approval_logs")
@RegisterEntity(
    entityName = "PurApprovalLogs",
    moduleKey = "purchasing",
    table = "pur_approval_logs",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.purchasing.repository.PurApprovalLogsRepository",
    fields = {"id", "tenantId", "entityType", "entityId", "stepNo", "actorUserId", "actorRole", "decision", "comment", "deviceChannel", "isDemoData", "decidedAt"}
)
public class PurApprovalLogs {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "entity_type")
    public String entityType;
    @Column(name = "entity_id")
    public UUID entityId;
    @Column(name = "step_no")
    public Integer stepNo;
    @Column(name = "actor_user_id")
    public UUID actorUserId;
    @Column(name = "actor_role")
    public String actorRole;
    @Column(name = "decision")
    public String decision;
    @Column(name = "comment")
    public String comment;
    @Column(name = "device_channel")
    public String deviceChannel;
    @Column(name = "is_demo_data")
    public Boolean isDemoData;
    @Column(name = "decided_at")
    public Instant decidedAt;

    public PurApprovalLogs() {
    }
}
