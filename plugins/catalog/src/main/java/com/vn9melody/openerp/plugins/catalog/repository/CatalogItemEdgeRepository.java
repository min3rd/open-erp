package com.vn9melody.openerp.plugins.catalog.repository;

import com.vn9melody.openerp.plugins.catalog.entity.CatalogItemEdge;
import io.quarkus.hibernate.orm.PersistenceUnit;
import io.quarkus.hibernate.orm.panache.PanacheRepositoryBase;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.UUID;

/** Framework Panache repository for CatalogItemEdge, bound to {@code pu-catalog}. */
@ApplicationScoped
@PersistenceUnit("pu-catalog")
public class CatalogItemEdgeRepository implements PanacheRepositoryBase<CatalogItemEdge, UUID> {
}
