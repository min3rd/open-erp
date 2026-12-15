package com.vn9melody.openerp.plugins.catalog.entity;

import com.fasterxml.jackson.databind.JsonNode;
import com.vn9melody.openerp.core.registry.RegisterEntity;
import com.vn9melody.openerp.plugins.catalog.api.CatalogHierarchyMode;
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

/** Real framework entity for a catalog type (ADR-S21-004 1.3 §14.1.4 step 3). */
@Entity
@Table(name = "catalog_types")
@RegisterEntity(
    entityName = "CatalogType",
    pluginId = "catalog",
    table = "catalog_types",
    schemaPattern = "^tenant_[0-9a-f]{8}_catalog$",
    repositorySignature = "com.vn9melody.openerp.plugins.catalog.repository.CatalogTypeRepository",
    fields = {"id", "tenantId", "systemTypeId", "code", "nameKey", "descriptionKey", "hierarchyMode", "allowedRelations", "allowedParentTypes", "maxDepth", "minParents", "allowFreeText", "versioned", "effectiveDated", "attributesSchema", "status", "createdAt", "updatedAt"}
)
public class CatalogType {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;

    @Column(name = "tenant_id")
    public UUID tenantId;

    @Column(name = "system_type_id")
    public UUID systemTypeId;

    @Column(name = "code", nullable = false)
    public String code;

    @Column(name = "name_key", nullable = false)
    public String nameKey;

    @Column(name = "description_key")
    public String descriptionKey;

    @Enumerated(EnumType.STRING)
    @Column(name = "hierarchy_mode", nullable = false)
    public CatalogHierarchyMode hierarchyMode;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "allowed_relations")
    public String[] allowedRelations;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "allowed_parent_types")
    public String[] allowedParentTypes;

    @Column(name = "max_depth")
    public Short maxDepth;

    @Column(name = "min_parents", nullable = false)
    public short minParents;

    @Column(name = "allow_free_text", nullable = false)
    public boolean allowFreeText;

    @Column(name = "versioned", nullable = false)
    public boolean versioned;

    @Column(name = "effective_dated", nullable = false)
    public boolean effectiveDated;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "attributes_schema", columnDefinition = "jsonb")
    public JsonNode attributesSchema;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    public CatalogStatus status;

    @Column(name = "created_at", nullable = false)
    public Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    public Instant updatedAt;

    public CatalogType() {
    }
}
