package com.vn9melody.openerp.plugins.doctpl.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.util.UUID;

/** Real framework entity for plugin-owned table {@code plg_doctpl_tenant_policies}. Table/column names are
 * fixed compile-time mappings (ADR-S21-004 1.3 section 14.1.4 step 3); no manifest
 * string descriptor and no caller-supplied identifier. Schema is resolved by the
 * SPI persistence unit from the authenticated (tenant, plugin) pair. */
@Entity
@Table(name = "plg_doctpl_tenant_policies")
@RegisterEntity(
    entityName = "DoctplTenantPolicies",
    pluginId = "document-template",
    table = "plg_doctpl_tenant_policies",
    schemaPattern = "^tenant_[0-9a-f]{8}_document-template$",
    repositorySignature = "com.vn9melody.openerp.plugins.doctpl.repository.DoctplTenantPoliciesRepository",
    fields = {"id", "tenantId", "createdAt", "sodMode", "sodRelaxedReason", "maskPublicVerify", "defaultWatermarkPolicy", "updatedBy", "updatedAt"},
    publicFields = {"id", "tenantId", "createdAt", "sodMode", "sodRelaxedReason", "maskPublicVerify"}
)
public class DoctplTenantPoliciesEntity {

    @Id
    @Column(name = "id")
    private UUID id;
    @Column(name = "tenant_id")
    private UUID tenantId;
    @Column(name = "created_at")
    private java.time.Instant createdAt;
    @Column(name = "sod_mode")
    private String sodMode;
    @Column(name = "sod_relaxed_reason")
    private String sodRelaxedReason;
    @Column(name = "mask_public_verify")
    private Boolean maskPublicVerify;
    @Column(name = "default_watermark_policy")
    @JdbcTypeCode(SqlTypes.JSON)
    private String defaultWatermarkPolicy;
    @Column(name = "updated_by")
    private UUID updatedBy;
    @Column(name = "updated_at")
    private java.time.Instant updatedAt;

    public DoctplTenantPoliciesEntity() {}

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public UUID getTenantId() { return tenantId; }
    public void setTenantId(UUID tenantId) { this.tenantId = tenantId; }

    public java.time.Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(java.time.Instant createdAt) { this.createdAt = createdAt; }

    public String getSodMode() { return sodMode; }
    public void setSodMode(String sodMode) { this.sodMode = sodMode; }

    public String getSodRelaxedReason() { return sodRelaxedReason; }
    public void setSodRelaxedReason(String sodRelaxedReason) { this.sodRelaxedReason = sodRelaxedReason; }

    public Boolean getMaskPublicVerify() { return maskPublicVerify; }
    public void setMaskPublicVerify(Boolean maskPublicVerify) { this.maskPublicVerify = maskPublicVerify; }

    public String getDefaultWatermarkPolicy() { return defaultWatermarkPolicy; }
    public void setDefaultWatermarkPolicy(String defaultWatermarkPolicy) { this.defaultWatermarkPolicy = defaultWatermarkPolicy; }

    public UUID getUpdatedBy() { return updatedBy; }
    public void setUpdatedBy(UUID updatedBy) { this.updatedBy = updatedBy; }

    public java.time.Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(java.time.Instant updatedAt) { this.updatedAt = updatedAt; }
}
