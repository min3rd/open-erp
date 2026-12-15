package com.vn9melody.openerp.plugins.inventory.repository;

import com.vn9melody.openerp.plugins.inventory.entity.AvcoCostHistory;
import io.quarkus.hibernate.orm.PersistenceUnit;
import io.quarkus.hibernate.orm.panache.PanacheRepositoryBase;
import jakarta.enterprise.context.ApplicationScoped;

/** Typed repository for AvcoCostHistory, bound to pu-inventory (no SQL string descriptor). */
@ApplicationScoped
@PersistenceUnit("pu-inventory")
public class AvcoCostHistoryRepository implements PanacheRepositoryBase<AvcoCostHistory, Long> {
}
