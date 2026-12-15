package com.vn9melody.openerp.plugins.doctpl.repository;

import com.vn9melody.openerp.plugins.doctpl.entity.DoctplDataSourcesEntity;
import io.quarkus.hibernate.orm.PersistenceUnit;
import io.quarkus.hibernate.orm.panache.PanacheRepositoryBase;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.UUID;

/** Real framework Panache repository for {@code plg_doctpl_data_sources}, bound to pu-document-template. */
@ApplicationScoped
@PersistenceUnit("pu-document-template")
public class DoctplDataSourcesRepository implements PanacheRepositoryBase<DoctplDataSourcesEntity, UUID> {}
