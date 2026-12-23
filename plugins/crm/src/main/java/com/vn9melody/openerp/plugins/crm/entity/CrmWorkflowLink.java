package com.vn9melody.openerp.plugins.crm.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import com.vn9melody.openerp.plugins.crm.enums.WorkflowLinkStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.lang.String;
import java.time.Instant;
import java.util.UUID;

/** CRM entity CrmWorkflowLink -> crm_workflow_links. Registered in Entity Registry (moduleKey="crm"). */
@Entity
@Table(name = "crm_workflow_links")
@RegisterEntity(
    entityName = "CrmWorkflowLink",
    moduleKey = "crm",
    table = "crm_workflow_links",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.crm.repository.CrmWorkflowLinkRepository",
    fields = {"id", "tenantId", "entityType", "entityId", "triggerCode", "definitionKey", "workflowInstanceId", "status", "requestedBy", "requestedAt", "completedAt", "updatedAt"}
)
public class CrmWorkflowLink {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "entity_type")
    public String entityType;
    @Column(name = "entity_id")
    public UUID entityId;
    @Column(name = "trigger_code")
    public String triggerCode;
    @Column(name = "definition_key")
    public String definitionKey;
    @Column(name = "workflow_instance_id")
    public UUID workflowInstanceId;
    @Enumerated(EnumType.STRING)
    @Column(name = "status")
    public WorkflowLinkStatus status;
    @Column(name = "requested_by")
    public UUID requestedBy;
    @Column(name = "requested_at")
    public Instant requestedAt;
    @Column(name = "completed_at")
    public Instant completedAt;
    @Column(name = "updated_at")
    public Instant updatedAt;

    public CrmWorkflowLink() {
    }
}
