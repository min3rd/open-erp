package com.vn9melody.openerp.plugins.catalog.repository;

import com.vn9melody.openerp.plugins.catalog.entity.CatalogTypeRelation;
import io.quarkus.hibernate.orm.PersistenceUnit;
import io.quarkus.hibernate.orm.panache.PanacheRepositoryBase;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.UUID;

/** Framework Panache repository for CatalogTypeRelation, bound to {@code pu-catalog}. */
@ApplicationScoped
@PersistenceUnit("pu-catalog")
public class CatalogTypeRelationRepository implements PanacheRepositoryBase<CatalogTypeRelation, UUID> {
}
