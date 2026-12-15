package com.vn9melody.openerp.plugins.catalog.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import com.vn9melody.openerp.plugins.catalog.api.CatalogRelationType;
import com.vn9melody.openerp.plugins.catalog.api.CatalogStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** Real framework entity for a parent/child relation between catalog types. */
@Entity
@Table(name = "catalog_type_relations")
@RegisterEntity(
    entityName = "CatalogTypeRelation",
    pluginId = "catalog",
    table = "catalog_type_relations",
    schemaPattern = "^tenant_[0-9a-f]{8}_catalog$",
    repositorySignature = "com.vn9melody.openerp.plugins.catalog.repository.CatalogTypeRelationRepository",
    fields = {"id", "tenantId", "parentTypeId", "childTypeId", "systemRelationId", "relationType", "sortOrder", "status", "createdAt", "updatedAt"}
)
public class CatalogTypeRelation {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;

    @Column(name = "tenant_id")
    public UUID tenantId;

    @Column(name = "parent_type_id", nullable = false)
    public UUID parentTypeId;

    @Column(name = "child_type_id", nullable = false)
    public UUID childTypeId;

    @Column(name = "system_relation_id")
    public UUID systemRelationId;

    @Enumerated(EnumType.STRING)
    @Column(name = "relation_type", nullable = false)
    public CatalogRelationType relationType;

    @Column(name = "sort_order", nullable = false)
    public int sortOrder;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    public CatalogStatus status;

    @Column(name = "created_at", nullable = false)
    public Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    public Instant updatedAt;

    public CatalogTypeRelation() {
    }
}
