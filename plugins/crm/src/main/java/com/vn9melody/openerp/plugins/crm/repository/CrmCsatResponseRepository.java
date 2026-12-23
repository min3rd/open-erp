package com.vn9melody.openerp.plugins.crm.repository;

import com.vn9melody.openerp.plugins.crm.entity.CrmCsatResponse;
import io.quarkus.hibernate.orm.PersistenceUnit;
import io.quarkus.hibernate.orm.panache.PanacheRepositoryBase;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.UUID;

/** Typed repository for CrmCsatResponse, bound to pu-crm (no SQL string descriptor). */
@ApplicationScoped
@PersistenceUnit("pu-crm")
public class CrmCsatResponseRepository implements PanacheRepositoryBase<CrmCsatResponse, UUID> {
}
