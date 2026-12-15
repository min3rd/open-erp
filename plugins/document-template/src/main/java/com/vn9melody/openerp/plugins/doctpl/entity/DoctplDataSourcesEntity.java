package com.vn9melody.openerp.plugins.doctpl.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.util.UUID;

/** Real framework entity for plugin-owned table {@code plg_doctpl_data_sources}. Table/column names are
 * fixed compile-time mappings (ADR-S21-004 1.3 section 14.1.4 step 3); no manifest
 * string descriptor and no caller-supplied identifier. Schema is resolved by the
 * SPI persistence unit from the authenticated (tenant, plugin) pair. */
@Entity
@Table(name = "plg_doctpl_data_sources")
@RegisterEntity(
    entityName = "DoctplDataSources",
    pluginId = "document-template",
    table = "plg_doctpl_data_sources",
    schemaPattern = "^tenant_[0-9a-f]{8}_document-template$",
    repositorySignature = "com.vn9melody.openerp.plugins.doctpl.repository.DoctplDataSourcesRepository",
    fields = {"id", "tenantId", "templateId", "templateVersionId", "sourceKey", "createdAt", "sourceKind", "pluginKey", "entityType", "namedQueryId", "queryVersion", "schemaHash", "cardinality", "joinType", "joinPath", "fieldAliases", "fieldSchema", "defaultSort", "maxRows", "timeoutMs", "isRequired", "onMissing", "status", "validationErrors", "provenancePolicy", "isSystemReadonly", "rowVersion", "createdBy", "updatedAt"},
    publicFields = {"id", "tenantId", "templateId", "templateVersionId", "sourceKey", "createdAt"}
)
public class DoctplDataSourcesEntity {

    @Id
    @Column(name = "id")
    private UUID id;
    @Column(name = "tenant_id")
    private UUID tenantId;
    @Column(name = "template_id")
    private UUID templateId;
    @Column(name = "template_version_id")
    private UUID templateVersionId;
    @Column(name = "source_key")
    private String sourceKey;
    @Column(name = "created_at")
    private java.time.Instant createdAt;
    @Column(name = "source_kind")
    private String sourceKind;
    @Column(name = "plugin_key")
    private String pluginKey;
    @Column(name = "entity_type")
    private String entityType;
    @Column(name = "named_query_id")
    private String namedQueryId;
    @Column(name = "query_version")
    private Integer queryVersion;
    @Column(name = "schema_hash")
    private String schemaHash;
    @Column(name = "cardinality")
    private String cardinality;
    @Column(name = "join_type")
    private String joinType;
    @Column(name = "join_path")
    @JdbcTypeCode(SqlTypes.JSON)
    private String joinPath;
    @Column(name = "field_aliases")
    @JdbcTypeCode(SqlTypes.JSON)
    private String fieldAliases;
    @Column(name = "field_schema")
    @JdbcTypeCode(SqlTypes.JSON)
    private String fieldSchema;
    @Column(name = "default_sort")
    @JdbcTypeCode(SqlTypes.JSON)
    private String defaultSort;
    @Column(name = "max_rows")
    private Integer maxRows;
    @Column(name = "timeout_ms")
    private Integer timeoutMs;
    @Column(name = "is_required")
    private Boolean isRequired;
    @Column(name = "on_missing")
    private String onMissing;
    @Column(name = "status")
    private String status;
    @Column(name = "validation_errors")
    @JdbcTypeCode(SqlTypes.JSON)
    private String validationErrors;
    @Column(name = "provenance_policy")
    @JdbcTypeCode(SqlTypes.JSON)
    private String provenancePolicy;
    @Column(name = "is_system_readonly")
    private Boolean isSystemReadonly;
    @Column(name = "row_version")
    private Integer rowVersion;
    @Column(name = "created_by")
    private UUID createdBy;
    @Column(name = "updated_at")
    private java.time.Instant updatedAt;

    public DoctplDataSourcesEntity() {}

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public UUID getTenantId() { return tenantId; }
    public void setTenantId(UUID tenantId) { this.tenantId = tenantId; }

    public UUID getTemplateId() { return templateId; }
    public void setTemplateId(UUID templateId) { this.templateId = templateId; }

    public UUID getTemplateVersionId() { return templateVersionId; }
    public void setTemplateVersionId(UUID templateVersionId) { this.templateVersionId = templateVersionId; }

    public String getSourceKey() { return sourceKey; }
    public void setSourceKey(String sourceKey) { this.sourceKey = sourceKey; }

    public java.time.Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(java.time.Instant createdAt) { this.createdAt = createdAt; }

    public String getSourceKind() { return sourceKind; }
    public void setSourceKind(String sourceKind) { this.sourceKind = sourceKind; }

    public String getPluginKey() { return pluginKey; }
    public void setPluginKey(String pluginKey) { this.pluginKey = pluginKey; }

    public String getEntityType() { return entityType; }
    public void setEntityType(String entityType) { this.entityType = entityType; }

    public String getNamedQueryId() { return namedQueryId; }
    public void setNamedQueryId(String namedQueryId) { this.namedQueryId = namedQueryId; }

    public Integer getQueryVersion() { return queryVersion; }
    public void setQueryVersion(Integer queryVersion) { this.queryVersion = queryVersion; }

    public String getSchemaHash() { return schemaHash; }
    public void setSchemaHash(String schemaHash) { this.schemaHash = schemaHash; }

    public String getCardinality() { return cardinality; }
    public void setCardinality(String cardinality) { this.cardinality = cardinality; }

    public String getJoinType() { return joinType; }
    public void setJoinType(String joinType) { this.joinType = joinType; }

    public String getJoinPath() { return joinPath; }
    public void setJoinPath(String joinPath) { this.joinPath = joinPath; }

    public String getFieldAliases() { return fieldAliases; }
    public void setFieldAliases(String fieldAliases) { this.fieldAliases = fieldAliases; }

    public String getFieldSchema() { return fieldSchema; }
    public void setFieldSchema(String fieldSchema) { this.fieldSchema = fieldSchema; }

    public String getDefaultSort() { return defaultSort; }
    public void setDefaultSort(String defaultSort) { this.defaultSort = defaultSort; }

    public Integer getMaxRows() { return maxRows; }
    public void setMaxRows(Integer maxRows) { this.maxRows = maxRows; }

    public Integer getTimeoutMs() { return timeoutMs; }
    public void setTimeoutMs(Integer timeoutMs) { this.timeoutMs = timeoutMs; }

    public Boolean getIsRequired() { return isRequired; }
    public void setIsRequired(Boolean isRequired) { this.isRequired = isRequired; }

    public String getOnMissing() { return onMissing; }
    public void setOnMissing(String onMissing) { this.onMissing = onMissing; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getValidationErrors() { return validationErrors; }
    public void setValidationErrors(String validationErrors) { this.validationErrors = validationErrors; }

    public String getProvenancePolicy() { return provenancePolicy; }
    public void setProvenancePolicy(String provenancePolicy) { this.provenancePolicy = provenancePolicy; }

    public Boolean getIsSystemReadonly() { return isSystemReadonly; }
    public void setIsSystemReadonly(Boolean isSystemReadonly) { this.isSystemReadonly = isSystemReadonly; }

    public Integer getRowVersion() { return rowVersion; }
    public void setRowVersion(Integer rowVersion) { this.rowVersion = rowVersion; }

    public UUID getCreatedBy() { return createdBy; }
    public void setCreatedBy(UUID createdBy) { this.createdBy = createdBy; }

    public java.time.Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(java.time.Instant updatedAt) { this.updatedAt = updatedAt; }
}
