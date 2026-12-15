package com.vn9melody.openerp.plugins.doctpl.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

/** Real framework entity for plugin-owned table {@code plg_doctpl_templates}. Table/column names are
 * fixed compile-time mappings (ADR-S21-004 1.3 section 14.1.4 step 3); no manifest
 * string descriptor and no caller-supplied identifier. Schema is resolved by the
 * SPI persistence unit from the authenticated (tenant, plugin) pair. */
@Entity
@Table(name = "plg_doctpl_templates")
@RegisterEntity(
    entityName = "DoctplTemplates",
    pluginId = "document-template",
    table = "plg_doctpl_templates",
    schemaPattern = "^tenant_[0-9a-f]{8}_document-template$",
    repositorySignature = "com.vn9melody.openerp.plugins.doctpl.repository.DoctplTemplatesRepository",
    fields = {"id", "tenantId", "templateCode", "name", "moduleCode", "entityType", "formId", "scopeLevel", "branchId", "lang", "designerMode", "paperPreset", "isSystemReadonly", "parentTemplateId", "activeVersionId", "status", "createdBy", "createdAt", "updatedAt"},
    publicFields = {"id", "tenantId", "templateCode", "name", "moduleCode", "entityType"}
)
public class DoctplTemplatesEntity {

    @Id
    @Column(name = "id")
    private UUID id;
    @Column(name = "tenant_id")
    private UUID tenantId;
    @Column(name = "template_code")
    private String templateCode;
    @Column(name = "name")
    private String name;
    @Column(name = "module_code")
    private String moduleCode;
    @Column(name = "entity_type")
    private String entityType;
    @Column(name = "form_id")
    private UUID formId;
    @Column(name = "scope_level")
    private String scopeLevel;
    @Column(name = "branch_id")
    private UUID branchId;
    @Column(name = "lang")
    private String lang;
    @Column(name = "designer_mode")
    private String designerMode;
    @Column(name = "paper_preset")
    private String paperPreset;
    @Column(name = "is_system_readonly")
    private Boolean isSystemReadonly;
    @Column(name = "parent_template_id")
    private UUID parentTemplateId;
    @Column(name = "active_version_id")
    private UUID activeVersionId;
    @Column(name = "status")
    private String status;
    @Column(name = "created_by")
    private UUID createdBy;
    @Column(name = "created_at")
    private java.time.Instant createdAt;
    @Column(name = "updated_at")
    private java.time.Instant updatedAt;

    public DoctplTemplatesEntity() {}

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public UUID getTenantId() { return tenantId; }
    public void setTenantId(UUID tenantId) { this.tenantId = tenantId; }

    public String getTemplateCode() { return templateCode; }
    public void setTemplateCode(String templateCode) { this.templateCode = templateCode; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getModuleCode() { return moduleCode; }
    public void setModuleCode(String moduleCode) { this.moduleCode = moduleCode; }

    public String getEntityType() { return entityType; }
    public void setEntityType(String entityType) { this.entityType = entityType; }

    public UUID getFormId() { return formId; }
    public void setFormId(UUID formId) { this.formId = formId; }

    public String getScopeLevel() { return scopeLevel; }
    public void setScopeLevel(String scopeLevel) { this.scopeLevel = scopeLevel; }

    public UUID getBranchId() { return branchId; }
    public void setBranchId(UUID branchId) { this.branchId = branchId; }

    public String getLang() { return lang; }
    public void setLang(String lang) { this.lang = lang; }

    public String getDesignerMode() { return designerMode; }
    public void setDesignerMode(String designerMode) { this.designerMode = designerMode; }

    public String getPaperPreset() { return paperPreset; }
    public void setPaperPreset(String paperPreset) { this.paperPreset = paperPreset; }

    public Boolean getIsSystemReadonly() { return isSystemReadonly; }
    public void setIsSystemReadonly(Boolean isSystemReadonly) { this.isSystemReadonly = isSystemReadonly; }

    public UUID getParentTemplateId() { return parentTemplateId; }
    public void setParentTemplateId(UUID parentTemplateId) { this.parentTemplateId = parentTemplateId; }

    public UUID getActiveVersionId() { return activeVersionId; }
    public void setActiveVersionId(UUID activeVersionId) { this.activeVersionId = activeVersionId; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public UUID getCreatedBy() { return createdBy; }
    public void setCreatedBy(UUID createdBy) { this.createdBy = createdBy; }

    public java.time.Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(java.time.Instant createdAt) { this.createdAt = createdAt; }

    public java.time.Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(java.time.Instant updatedAt) { this.updatedAt = updatedAt; }
}
