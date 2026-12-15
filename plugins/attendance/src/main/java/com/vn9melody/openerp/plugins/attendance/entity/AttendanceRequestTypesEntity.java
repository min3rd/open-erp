package com.vn9melody.openerp.plugins.attendance.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.util.UUID;

/** Real framework entity for plugin-owned table {@code plg_attendance_request_types}. Table/column names are
 * fixed compile-time mappings (ADR-S21-004 1.3 section 14.1.4 step 3); no manifest
 * string descriptor and no caller-supplied identifier. Schema is resolved by the
 * SPI persistence unit from the authenticated (tenant, plugin) pair. */
@Entity
@Table(name = "plg_attendance_request_types")
@RegisterEntity(
    entityName = "AttendanceRequestTypes",
    pluginId = "attendance",
    table = "plg_attendance_request_types",
    schemaPattern = "^tenant_[0-9a-f]{8}_attendance$",
    repositorySignature = "com.vn9melody.openerp.plugins.attendance.repository.AttendanceRequestTypesRepository",
    fields = {"id", "tenantId", "code", "name", "isSystem", "isActive", "formRef", "workflowDefinitionKey", "statusMapping", "windowDays", "sortOrder", "createdAt", "updatedAt"},
    publicFields = {"id", "tenantId", "code", "name", "isSystem", "isActive"}
)
public class AttendanceRequestTypesEntity {

    @Id
    @Column(name = "id")
    private UUID id;
    @Column(name = "tenant_id")
    private UUID tenantId;
    @Column(name = "code")
    private String code;
    @Column(name = "name")
    private String name;
    @Column(name = "is_system")
    private Boolean isSystem;
    @Column(name = "is_active")
    private Boolean isActive;
    @Column(name = "form_ref")
    @JdbcTypeCode(SqlTypes.JSON)
    private String formRef;
    @Column(name = "workflow_definition_key")
    private String workflowDefinitionKey;
    @Column(name = "status_mapping")
    @JdbcTypeCode(SqlTypes.JSON)
    private String statusMapping;
    @Column(name = "window_days")
    private Integer windowDays;
    @Column(name = "sort_order")
    private Integer sortOrder;
    @Column(name = "created_at")
    private java.time.Instant createdAt;
    @Column(name = "updated_at")
    private java.time.Instant updatedAt;

    public AttendanceRequestTypesEntity() {}

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public UUID getTenantId() { return tenantId; }
    public void setTenantId(UUID tenantId) { this.tenantId = tenantId; }

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public Boolean getIsSystem() { return isSystem; }
    public void setIsSystem(Boolean isSystem) { this.isSystem = isSystem; }

    public Boolean getIsActive() { return isActive; }
    public void setIsActive(Boolean isActive) { this.isActive = isActive; }

    public String getFormRef() { return formRef; }
    public void setFormRef(String formRef) { this.formRef = formRef; }

    public String getWorkflowDefinitionKey() { return workflowDefinitionKey; }
    public void setWorkflowDefinitionKey(String workflowDefinitionKey) { this.workflowDefinitionKey = workflowDefinitionKey; }

    public String getStatusMapping() { return statusMapping; }
    public void setStatusMapping(String statusMapping) { this.statusMapping = statusMapping; }

    public Integer getWindowDays() { return windowDays; }
    public void setWindowDays(Integer windowDays) { this.windowDays = windowDays; }

    public Integer getSortOrder() { return sortOrder; }
    public void setSortOrder(Integer sortOrder) { this.sortOrder = sortOrder; }

    public java.time.Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(java.time.Instant createdAt) { this.createdAt = createdAt; }

    public java.time.Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(java.time.Instant updatedAt) { this.updatedAt = updatedAt; }
}
