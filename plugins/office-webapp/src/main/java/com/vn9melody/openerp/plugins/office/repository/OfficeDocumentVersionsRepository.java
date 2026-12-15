package com.vn9melody.openerp.plugins.office.repository;

import com.vn9melody.openerp.plugins.office.entity.OfficeDocumentVersionsEntity;
import io.quarkus.hibernate.orm.PersistenceUnit;
import io.quarkus.hibernate.orm.panache.PanacheRepositoryBase;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.UUID;

/** Real framework Panache repository for {@code plg_office_document_versions}, bound to pu-office-webapp. */
@ApplicationScoped
@PersistenceUnit("pu-office-webapp")
public class OfficeDocumentVersionsRepository implements PanacheRepositoryBase<OfficeDocumentVersionsEntity, UUID> {}
