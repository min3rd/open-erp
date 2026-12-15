package com.vn9melody.openerp.plugins.catalog.entity;

import com.fasterxml.jackson.databind.JsonNode;
import com.vn9melody.openerp.core.registry.RegisterEntity;
import com.vn9melody.openerp.plugins.catalog.api.CatalogStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** Real framework entity for a versioned catalog item. */
@Entity
@Table(name = "catalog_items")
@RegisterEntity(
    entityName = "CatalogItem",
    pluginId = "catalog",
    table = "catalog_items",
    schemaPattern = "^tenant_[0-9a-f]{8}_catalog$",
    repositorySignature = "com.vn9melody.openerp.plugins.catalog.repository.CatalogItemRepository",
    fields = {"id", "tenantId", "typeId", "systemItemId", "versionGroupId", "version", "code", "name", "nameEn", "description", "attributes", "sortOrder", "status", "validFrom", "validTo", "supersedesItemId", "createdBy", "createdAt", "updatedBy", "updatedAt"}
)
public class CatalogItem {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;

    @Column(name = "tenant_id")
    public UUID tenantId;

    @Column(name = "type_id", nullable = false)
    public UUID typeId;

    @Column(name = "system_item_id")
    public UUID systemItemId;

    @Column(name = "version_group_id", nullable = false)
    public UUID versionGroupId;

    @Column(name = "version", nullable = false)
    public int version;

    @Column(name = "code", nullable = false)
    public String code;

    @Column(name = "name", nullable = false)
    public String name;

    @Column(name = "name_en")
    public String nameEn;

    @Column(name = "description")
    public String description;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "attributes", columnDefinition = "jsonb")
    public JsonNode attributes;

    @Column(name = "sort_order", nullable = false)
    public int sortOrder;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    public CatalogStatus status;

    @Column(name = "valid_from", nullable = false)
    public Instant validFrom;

    @Column(name = "valid_to")
    public Instant validTo;

    @Column(name = "supersedes_item_id")
    public UUID supersedesItemId;

    @Column(name = "created_by")
    public UUID createdBy;

    @Column(name = "created_at", nullable = false)
    public Instant createdAt;

    @Column(name = "updated_by")
    public UUID updatedBy;

    @Column(name = "updated_at", nullable = false)
    public Instant updatedAt;

    public CatalogItem() {
    }
}
