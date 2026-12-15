package com.vn9melody.openerp.plugins.inventory.repository;

import com.vn9melody.openerp.plugins.inventory.entity.StocktakeSession;
import io.quarkus.hibernate.orm.PersistenceUnit;
import io.quarkus.hibernate.orm.panache.PanacheRepositoryBase;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.UUID;

/** Typed repository for StocktakeSession, bound to pu-inventory (no SQL string descriptor). */
@ApplicationScoped
@PersistenceUnit("pu-inventory")
public class StocktakeSessionRepository implements PanacheRepositoryBase<StocktakeSession, UUID> {
}
