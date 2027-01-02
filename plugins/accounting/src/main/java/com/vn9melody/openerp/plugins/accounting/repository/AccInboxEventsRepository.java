package com.vn9melody.openerp.plugins.accounting.repository;

import com.vn9melody.openerp.plugins.accounting.entity.AccInboxEvents;
import io.quarkus.hibernate.orm.PersistenceUnit;
import io.quarkus.hibernate.orm.panache.PanacheRepositoryBase;
import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
@PersistenceUnit("pu-accounting")
public class AccInboxEventsRepository implements PanacheRepositoryBase<AccInboxEvents, String> {
}
