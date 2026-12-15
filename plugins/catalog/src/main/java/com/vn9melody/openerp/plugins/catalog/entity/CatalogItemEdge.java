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

/** Real framework entity for a catalog parent-child edge. */
@Entity
@Table(name = "catalog_item_edges")
@RegisterEntity(
    entityName = "CatalogItemEdge",
    pluginId = "catalog",
    table = "catalog_item_edges",
    schemaPattern = "^tenant_[0-9a-f]{8}_catalog$",
    repositorySignature = "com.vn9melody.openerp.plugins.catalog.repository.CatalogItemEdgeRepository",
    fields = {"id", "tenantId", "parentItemId", "childItemId", "systemEdgeId", "relationType", "sortOrder", "status", "validFrom", "validTo", "createdBy", "createdAt"}
)
public class CatalogItemEdge {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;

    @Column(name = "tenant_id")
    public UUID tenantId;

    @Column(name = "parent_item_id", nullable = false)
    public UUID parentItemId;

    @Column(name = "child_item_id", nullable = false)
    public UUID childItemId;

    @Column(name = "system_edge_id")
    public UUID systemEdgeId;

    @Enumerated(EnumType.STRING)
    @Column(name = "relation_type", nullable = false)
    public CatalogRelationType relationType;

    @Column(name = "sort_order", nullable = false)
    public int sortOrder;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    public CatalogStatus status;

    @Column(name = "valid_from", nullable = false)
    public Instant validFrom;

    @Column(name = "valid_to")
    public Instant validTo;

    @Column(name = "created_by")
    public UUID createdBy;

    @Column(name = "created_at", nullable = false)
    public Instant createdAt;

    public CatalogItemEdge() {
    }
}
