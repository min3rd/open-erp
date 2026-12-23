package com.vn9melody.openerp.plugins.crm.repository;

import com.vn9melody.openerp.plugins.crm.entity.CrmReturnSettlement;
import io.quarkus.hibernate.orm.PersistenceUnit;
import io.quarkus.hibernate.orm.panache.PanacheRepositoryBase;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.UUID;

/** Typed repository for CrmReturnSettlement, bound to pu-crm (no SQL string descriptor). */
@ApplicationScoped
@PersistenceUnit("pu-crm")
public class CrmReturnSettlementRepository implements PanacheRepositoryBase<CrmReturnSettlement, UUID> {
}
