package com.vn9melody.openerp.plugins.catalog.repository;

import com.vn9melody.openerp.plugins.catalog.entity.CatalogSpiProbeEntity;
import io.quarkus.hibernate.orm.PersistenceUnit;
import io.quarkus.hibernate.orm.panache.PanacheRepositoryBase;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.List;
import java.util.UUID;

/**
 * TASK-643 proof-of-concept repository: a real framework
 * {@code PanacheRepositoryBase<Entity, ID>} bound to the catalog persistence
 * unit. Field/column names and the repository signature are compile-time
 * checked by Hibernate/Panache; no string table/column descriptor is used.
 */
@ApplicationScoped
@PersistenceUnit("pu-catalog")
public class CatalogSpiProbeRepository implements PanacheRepositoryBase<CatalogSpiProbeEntity, UUID> {

    public List<CatalogSpiProbeEntity> listByTenant(UUID tenantId) {
        return list("tenantId", tenantId);
    }
}
