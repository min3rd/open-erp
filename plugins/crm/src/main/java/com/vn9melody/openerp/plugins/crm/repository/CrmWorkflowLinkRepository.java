package com.vn9melody.openerp.plugins.crm.repository;

import com.vn9melody.openerp.plugins.crm.entity.CrmWorkflowLink;
import io.quarkus.hibernate.orm.PersistenceUnit;
import io.quarkus.hibernate.orm.panache.PanacheRepositoryBase;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.UUID;

/** Typed repository for CrmWorkflowLink, bound to pu-crm (no SQL string descriptor). */
@ApplicationScoped
@PersistenceUnit("pu-crm")
public class CrmWorkflowLinkRepository implements PanacheRepositoryBase<CrmWorkflowLink, UUID> {
}
