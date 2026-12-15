package com.vn9melody.openerp.plugins.organization.repository;

import com.vn9melody.openerp.plugins.organization.entity.OrgOutbox;
import io.quarkus.hibernate.orm.PersistenceUnit;
import io.quarkus.hibernate.orm.panache.PanacheRepositoryBase;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.UUID;

/** Framework Panache repository for the organization outbox. */
@ApplicationScoped
@PersistenceUnit("pu-org-structure")
public class OrgOutboxRepository implements PanacheRepositoryBase<OrgOutbox, UUID> {
}
