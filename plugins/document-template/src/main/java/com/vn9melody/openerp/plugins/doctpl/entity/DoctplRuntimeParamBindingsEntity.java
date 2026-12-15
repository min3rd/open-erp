package com.vn9melody.openerp.plugins.doctpl.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.util.UUID;

/** Real framework entity for plugin-owned table {@code plg_doctpl_runtime_param_bindings}. Table/column names are
 * fixed compile-time mappings (ADR-S21-004 1.3 section 14.1.4 step 3); no manifest
 * string descriptor and no caller-supplied identifier. Schema is resolved by the
 * SPI persistence unit from the authenticated (tenant, plugin) pair. */
@Entity
@Table(name = "plg_doctpl_runtime_param_bindings")
@RegisterEntity(
    entityName = "DoctplRuntimeParamBindings",
    pluginId = "document-template",
    table = "plg_doctpl_runtime_param_bindings",
    schemaPattern = "^tenant_[0-9a-f]{8}_document-template$",
    repositorySignature = "com.vn9melody.openerp.plugins.doctpl.repository.DoctplRuntimeParamBindingsRepository",
    fields = {"id", "tenantId", "templateCode", "entityType", "scopeLevel", "createdAt", "branchId", "formId", "pinnedFormVersion", "systemLockedFields", "isActive", "createdBy", "updatedAt"},
    publicFields = {"id", "tenantId", "templateCode", "entityType", "scopeLevel", "createdAt"}
)
public class DoctplRuntimeParamBindingsEntity {

    @Id
    @Column(name = "id")
    private UUID id;
    @Column(name = "tenant_id")
    private UUID tenantId;
    @Column(name = "template_code")
    private String templateCode;
    @Column(name = "entity_type")
    private String entityType;
    @Column(name = "scope_level")
    private String scopeLevel;
    @Column(name = "created_at")
    private java.time.Instant createdAt;
    @Column(name = "branch_id")
    private UUID branchId;
    @Column(name = "form_id")
    private UUID formId;
    @Column(name = "pinned_form_version")
    private Integer pinnedFormVersion;
    @Column(name = "system_locked_fields")
    @JdbcTypeCode(SqlTypes.JSON)
    private String systemLockedFields;
    @Column(name = "is_active")
    private Boolean isActive;
    @Column(name = "created_by")
    private UUID createdBy;
    @Column(name = "updated_at")
    private java.time.Instant updatedAt;

    public DoctplRuntimeParamBindingsEntity() {}

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public UUID getTenantId() { return tenantId; }
    public void setTenantId(UUID tenantId) { this.tenantId = tenantId; }

    public String getTemplateCode() { return templateCode; }
    public void setTemplateCode(String templateCode) { this.templateCode = templateCode; }

    public String getEntityType() { return entityType; }
    public void setEntityType(String entityType) { this.entityType = entityType; }

    public String getScopeLevel() { return scopeLevel; }
    public void setScopeLevel(String scopeLevel) { this.scopeLevel = scopeLevel; }

    public java.time.Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(java.time.Instant createdAt) { this.createdAt = createdAt; }

    public UUID getBranchId() { return branchId; }
    public void setBranchId(UUID branchId) { this.branchId = branchId; }

    public UUID getFormId() { return formId; }
    public void setFormId(UUID formId) { this.formId = formId; }

    public Integer getPinnedFormVersion() { return pinnedFormVersion; }
    public void setPinnedFormVersion(Integer pinnedFormVersion) { this.pinnedFormVersion = pinnedFormVersion; }

    public String getSystemLockedFields() { return systemLockedFields; }
    public void setSystemLockedFields(String systemLockedFields) { this.systemLockedFields = systemLockedFields; }

    public Boolean getIsActive() { return isActive; }
    public void setIsActive(Boolean isActive) { this.isActive = isActive; }

    public UUID getCreatedBy() { return createdBy; }
    public void setCreatedBy(UUID createdBy) { this.createdBy = createdBy; }

    public java.time.Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(java.time.Instant updatedAt) { this.updatedAt = updatedAt; }
}
