package com.vn9melody.openerp.plugins.doctpl.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

/** Real framework entity for plugin-owned table {@code plg_doctpl_print_counters}. Table/column names are
 * fixed compile-time mappings (ADR-S21-004 1.3 section 14.1.4 step 3); no manifest
 * string descriptor and no caller-supplied identifier. Schema is resolved by the
 * SPI persistence unit from the authenticated (tenant, plugin) pair. */
@Entity
@Table(name = "plg_doctpl_print_counters")
@RegisterEntity(
    entityName = "DoctplPrintCounters",
    pluginId = "document-template",
    table = "plg_doctpl_print_counters",
    schemaPattern = "^tenant_[0-9a-f]{8}_document-template$",
    repositorySignature = "com.vn9melody.openerp.plugins.doctpl.repository.DoctplPrintCountersRepository",
    fields = {"id", "tenantId", "entityType", "recordId", "templateCode", "createdAt", "printCount", "lastPrintedBy", "lastPrintedAt"},
    publicFields = {"id", "tenantId", "entityType", "recordId", "templateCode", "createdAt"}
)
public class DoctplPrintCountersEntity {

    @Id
    @Column(name = "id")
    private UUID id;
    @Column(name = "tenant_id")
    private UUID tenantId;
    @Column(name = "entity_type")
    private String entityType;
    @Column(name = "record_id")
    private UUID recordId;
    @Column(name = "template_code")
    private String templateCode;
    @Column(name = "created_at")
    private java.time.Instant createdAt;
    @Column(name = "print_count")
    private Integer printCount;
    @Column(name = "last_printed_by")
    private UUID lastPrintedBy;
    @Column(name = "last_printed_at")
    private java.time.Instant lastPrintedAt;

    public DoctplPrintCountersEntity() {}

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public UUID getTenantId() { return tenantId; }
    public void setTenantId(UUID tenantId) { this.tenantId = tenantId; }

    public String getEntityType() { return entityType; }
    public void setEntityType(String entityType) { this.entityType = entityType; }

    public UUID getRecordId() { return recordId; }
    public void setRecordId(UUID recordId) { this.recordId = recordId; }

    public String getTemplateCode() { return templateCode; }
    public void setTemplateCode(String templateCode) { this.templateCode = templateCode; }

    public java.time.Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(java.time.Instant createdAt) { this.createdAt = createdAt; }

    public Integer getPrintCount() { return printCount; }
    public void setPrintCount(Integer printCount) { this.printCount = printCount; }

    public UUID getLastPrintedBy() { return lastPrintedBy; }
    public void setLastPrintedBy(UUID lastPrintedBy) { this.lastPrintedBy = lastPrintedBy; }

    public java.time.Instant getLastPrintedAt() { return lastPrintedAt; }
    public void setLastPrintedAt(java.time.Instant lastPrintedAt) { this.lastPrintedAt = lastPrintedAt; }
}
