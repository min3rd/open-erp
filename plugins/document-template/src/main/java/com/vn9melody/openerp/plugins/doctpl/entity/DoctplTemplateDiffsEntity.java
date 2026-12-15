package com.vn9melody.openerp.plugins.doctpl.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.util.UUID;

/** Real framework entity for plugin-owned table {@code plg_doctpl_template_diffs}. Table/column names are
 * fixed compile-time mappings (ADR-S21-004 1.3 section 14.1.4 step 3); no manifest
 * string descriptor and no caller-supplied identifier. Schema is resolved by the
 * SPI persistence unit from the authenticated (tenant, plugin) pair. */
@Entity
@Table(name = "plg_doctpl_template_diffs")
@RegisterEntity(
    entityName = "DoctplTemplateDiffs",
    pluginId = "document-template",
    table = "plg_doctpl_template_diffs",
    schemaPattern = "^tenant_[0-9a-f]{8}_document-template$",
    repositorySignature = "com.vn9melody.openerp.plugins.doctpl.repository.DoctplTemplateDiffsRepository",
    fields = {"id", "tenantId", "templateId", "fromVersionId", "toVersionId", "changedFields", "beforeJson", "afterJson", "beforeBlobSha256", "afterBlobSha256", "actorId", "createdAt"},
    publicFields = {"id", "tenantId", "templateId", "fromVersionId", "toVersionId", "changedFields"}
)
public class DoctplTemplateDiffsEntity {

    @Id
    @Column(name = "id")
    private UUID id;
    @Column(name = "tenant_id")
    private UUID tenantId;
    @Column(name = "template_id")
    private UUID templateId;
    @Column(name = "from_version_id")
    private UUID fromVersionId;
    @Column(name = "to_version_id")
    private UUID toVersionId;
    @Column(name = "changed_fields")
    @JdbcTypeCode(SqlTypes.JSON)
    private String changedFields;
    @Column(name = "before_json")
    @JdbcTypeCode(SqlTypes.JSON)
    private String beforeJson;
    @Column(name = "after_json")
    @JdbcTypeCode(SqlTypes.JSON)
    private String afterJson;
    @Column(name = "before_blob_sha256")
    private String beforeBlobSha256;
    @Column(name = "after_blob_sha256")
    private String afterBlobSha256;
    @Column(name = "actor_id")
    private UUID actorId;
    @Column(name = "created_at")
    private java.time.Instant createdAt;

    public DoctplTemplateDiffsEntity() {}

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public UUID getTenantId() { return tenantId; }
    public void setTenantId(UUID tenantId) { this.tenantId = tenantId; }

    public UUID getTemplateId() { return templateId; }
    public void setTemplateId(UUID templateId) { this.templateId = templateId; }

    public UUID getFromVersionId() { return fromVersionId; }
    public void setFromVersionId(UUID fromVersionId) { this.fromVersionId = fromVersionId; }

    public UUID getToVersionId() { return toVersionId; }
    public void setToVersionId(UUID toVersionId) { this.toVersionId = toVersionId; }

    public String getChangedFields() { return changedFields; }
    public void setChangedFields(String changedFields) { this.changedFields = changedFields; }

    public String getBeforeJson() { return beforeJson; }
    public void setBeforeJson(String beforeJson) { this.beforeJson = beforeJson; }

    public String getAfterJson() { return afterJson; }
    public void setAfterJson(String afterJson) { this.afterJson = afterJson; }

    public String getBeforeBlobSha256() { return beforeBlobSha256; }
    public void setBeforeBlobSha256(String beforeBlobSha256) { this.beforeBlobSha256 = beforeBlobSha256; }

    public String getAfterBlobSha256() { return afterBlobSha256; }
    public void setAfterBlobSha256(String afterBlobSha256) { this.afterBlobSha256 = afterBlobSha256; }

    public UUID getActorId() { return actorId; }
    public void setActorId(UUID actorId) { this.actorId = actorId; }

    public java.time.Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(java.time.Instant createdAt) { this.createdAt = createdAt; }
}
