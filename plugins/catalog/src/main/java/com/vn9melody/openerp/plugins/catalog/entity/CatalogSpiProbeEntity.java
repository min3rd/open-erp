package com.vn9melody.openerp.plugins.catalog.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

/**
 * TASK-643 proof-of-concept entity (ADR-S21-004 1.3 §14.1.4 step 3).
 *
 * <p>Real framework {@code @Entity}, with fixed compile-time column names and a
 * registered schema pattern — deliberately NOT the SDK typed-JDBC
 * {@code @PluginEntity} facade used by the earlier tranches. The physical table
 * is created by a Core-managed migration (V11.0.5+); this PoC entity is only
 * compiled here, no runtime DDL is issued.</p>
 */
@Entity
@Table(name = "catalog_spi_probe")
@RegisterEntity(
    entityName = "CatalogSpiProbe",
    pluginId = "catalog",
    table = "catalog_spi_probe",
    schemaPattern = "^tenant_[0-9a-f]{8}_catalog$",
    repositorySignature = "com.vn9melody.openerp.plugins.catalog.repository.CatalogSpiProbeRepository",
    fields = {"id", "tenantId", "marker"},
    publicFields = {"id", "marker"}
)
public class CatalogSpiProbeEntity {

    @Id
    @Column(name = "id", nullable = false)
    private UUID id;

    @Column(name = "tenant_id", nullable = false)
    private UUID tenantId;

    @Column(name = "marker", nullable = false, length = 128)
    private String marker;

    public CatalogSpiProbeEntity() {
    }

    public CatalogSpiProbeEntity(UUID id, UUID tenantId, String marker) {
        this.id = id;
        this.tenantId = tenantId;
        this.marker = marker;
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public UUID getTenantId() {
        return tenantId;
    }

    public void setTenantId(UUID tenantId) {
        this.tenantId = tenantId;
    }

    public String getMarker() {
        return marker;
    }

    public void setMarker(String marker) {
        this.marker = marker;
    }
}
