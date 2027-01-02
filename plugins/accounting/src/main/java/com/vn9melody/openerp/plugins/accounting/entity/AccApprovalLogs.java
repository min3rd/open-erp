package com.vn9melody.openerp.plugins.accounting.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** Accounting entity AccApprovalLogs -> acc_approval_logs. Registered in Entity Registry (moduleKey="accounting"). */
@Entity
@Table(name = "acc_approval_logs")
@RegisterEntity(
    entityName = "AccApprovalLogs",
    moduleKey = "accounting",
    table = "acc_approval_logs",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.accounting.repository.AccApprovalLogsRepository",
    fields = {"id", "tenantId", "entityType", "entityId", "stepNo", "action", "actorUserId", "actorRole", "comment", "clientIp", "isDemoData", "createdAt"}
)
public class AccApprovalLogs {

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
    @Column(name = "action")
    public String action;
    @Column(name = "actor_user_id")
    public UUID actorUserId;
    @Column(name = "actor_role")
    public String actorRole;
    @Column(name = "comment")
    public String comment;
    @Column(name = "client_ip")
    public String clientIp;
    @Column(name = "is_demo_data")
    public Boolean isDemoData;
    @Column(name = "created_at")
    public Instant createdAt;

    public AccApprovalLogs() {
    }
}
