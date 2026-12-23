package com.vn9melody.openerp.plugins.crm.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import com.vn9melody.openerp.plugins.crm.enums.CrmEntityType;
import com.vn9melody.openerp.plugins.crm.enums.TaskPriority;
import com.vn9melody.openerp.plugins.crm.enums.TaskStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.lang.String;
import java.time.Instant;
import java.util.UUID;

/** CRM entity CrmTask -> crm_tasks. Registered in Entity Registry (moduleKey="crm"). */
@Entity
@Table(name = "crm_tasks")
@RegisterEntity(
    entityName = "CrmTask",
    moduleKey = "crm",
    table = "crm_tasks",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.crm.repository.CrmTaskRepository",
    fields = {"id", "tenantId", "entityType", "entityId", "title", "description", "dueAt", "assigneeEmployeeId", "status", "priority", "completedAt", "createdBy", "createdAt", "updatedBy", "updatedAt"}
)
public class CrmTask {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Enumerated(EnumType.STRING)
    @Column(name = "entity_type")
    public CrmEntityType entityType;
    @Column(name = "entity_id")
    public UUID entityId;
    @Column(name = "title")
    public String title;
    @Column(name = "description")
    public String description;
    @Column(name = "due_at")
    public Instant dueAt;
    @Column(name = "assignee_employee_id")
    public UUID assigneeEmployeeId;
    @Enumerated(EnumType.STRING)
    @Column(name = "status")
    public TaskStatus status;
    @Enumerated(EnumType.STRING)
    @Column(name = "priority")
    public TaskPriority priority;
    @Column(name = "completed_at")
    public Instant completedAt;
    @Column(name = "created_by")
    public UUID createdBy;
    @Column(name = "created_at")
    public Instant createdAt;
    @Column(name = "updated_by")
    public UUID updatedBy;
    @Column(name = "updated_at")
    public Instant updatedAt;

    public CrmTask() {
    }
}
