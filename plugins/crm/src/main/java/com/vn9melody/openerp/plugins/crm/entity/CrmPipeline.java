package com.vn9melody.openerp.plugins.crm.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.lang.Boolean;
import java.lang.Integer;
import java.lang.String;
import java.time.Instant;
import java.util.UUID;

/** CRM entity CrmPipeline -> crm_pipelines. Registered in Entity Registry (moduleKey="crm"). */
@Entity
@Table(name = "crm_pipelines")
@RegisterEntity(
    entityName = "CrmPipeline",
    moduleKey = "crm",
    table = "crm_pipelines",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.crm.repository.CrmPipelineRepository",
    fields = {"id", "tenantId", "code", "name", "isDefault", "isActive", "sortOrder", "createdBy", "createdAt", "updatedBy", "updatedAt"}
)
public class CrmPipeline {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "code")
    public String code;
    @Column(name = "name")
    public String name;
    @Column(name = "is_default")
    public Boolean isDefault;
    @Column(name = "is_active")
    public Boolean isActive;
    @Column(name = "sort_order")
    public Integer sortOrder;
    @Column(name = "created_by")
    public UUID createdBy;
    @Column(name = "created_at")
    public Instant createdAt;
    @Column(name = "updated_by")
    public UUID updatedBy;
    @Column(name = "updated_at")
    public Instant updatedAt;

    public CrmPipeline() {
    }
}
