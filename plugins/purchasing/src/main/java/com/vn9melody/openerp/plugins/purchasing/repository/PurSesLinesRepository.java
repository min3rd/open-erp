package com.vn9melody.openerp.plugins.purchasing.repository;

import com.vn9melody.openerp.plugins.purchasing.entity.PurSesLines;
import io.quarkus.hibernate.orm.PersistenceUnit;
import io.quarkus.hibernate.orm.panache.PanacheRepositoryBase;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.UUID;

@ApplicationScoped
@PersistenceUnit("pu-purchasing")
public class PurSesLinesRepository implements PanacheRepositoryBase<PurSesLines, UUID> {
}
