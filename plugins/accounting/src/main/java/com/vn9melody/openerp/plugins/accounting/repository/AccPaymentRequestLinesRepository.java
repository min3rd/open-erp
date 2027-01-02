package com.vn9melody.openerp.plugins.accounting.repository;

import com.vn9melody.openerp.plugins.accounting.entity.AccPaymentRequestLines;
import io.quarkus.hibernate.orm.PersistenceUnit;
import io.quarkus.hibernate.orm.panache.PanacheRepositoryBase;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.UUID;

@ApplicationScoped
@PersistenceUnit("pu-accounting")
public class AccPaymentRequestLinesRepository implements PanacheRepositoryBase<AccPaymentRequestLines, UUID> {
}
