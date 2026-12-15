package com.vn9melody.openerp.plugins.doctpl.repository;

import com.vn9melody.openerp.plugins.doctpl.entity.DoctplRuntimeParamBindingsEntity;
import io.quarkus.hibernate.orm.PersistenceUnit;
import io.quarkus.hibernate.orm.panache.PanacheRepositoryBase;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.UUID;

/** Real framework Panache repository for {@code plg_doctpl_runtime_param_bindings}, bound to pu-document-template. */
@ApplicationScoped
@PersistenceUnit("pu-document-template")
public class DoctplRuntimeParamBindingsRepository implements PanacheRepositoryBase<DoctplRuntimeParamBindingsEntity, UUID> {}
