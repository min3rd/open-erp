package com.vn9melody.openerp.plugins.doctpl.repository;

import com.vn9melody.openerp.plugins.doctpl.entity.DoctplTemplateDiffsEntity;
import io.quarkus.hibernate.orm.PersistenceUnit;
import io.quarkus.hibernate.orm.panache.PanacheRepositoryBase;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.UUID;

/** Real framework Panache repository for {@code plg_doctpl_template_diffs}, bound to pu-document-template. */
@ApplicationScoped
@PersistenceUnit("pu-document-template")
public class DoctplTemplateDiffsRepository implements PanacheRepositoryBase<DoctplTemplateDiffsEntity, UUID> {}
