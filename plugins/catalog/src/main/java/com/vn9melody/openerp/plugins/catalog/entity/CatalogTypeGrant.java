package com.vn9melody.openerp.plugins.catalog.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** Real framework entity for a per-role catalog type grant. */
@Entity
@Table(name = "catalog_type_grants")
@RegisterEntity(
    entityName = "CatalogTypeGrant",
    pluginId = "catalog",
    table = "catalog_type_grants",
    schemaPattern = "^tenant_[0-9a-f]{8}_catalog$",
    repositorySignature = "com.vn9melody.openerp.plugins.catalog.repository.CatalogTypeGrantRepository",
    fields = {"id", "tenantId", "typeId", "roleCode", "canRead", "canWrite", "createdAt", "updatedAt"}
)
public class CatalogTypeGrant {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;

    @Column(name = "tenant_id", nullable = false)
    public UUID tenantId;

    @Column(name = "type_id", nullable = false)
    public UUID typeId;

    @Column(name = "role_code", nullable = false)
    public String roleCode;

    @Column(name = "can_read", nullable = false)
    public boolean canRead;

    @Column(name = "can_write", nullable = false)
    public boolean canWrite;

    @Column(name = "created_at", nullable = false)
    public Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    public Instant updatedAt;

    public CatalogTypeGrant() {
    }
}
