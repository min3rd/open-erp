package com.vn9melody.openerp.plugins.office.repository;

import com.vn9melody.openerp.plugins.office.entity.OfficeDocumentPermissionsEntity;
import io.quarkus.hibernate.orm.PersistenceUnit;
import io.quarkus.hibernate.orm.panache.PanacheRepositoryBase;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.UUID;

/** Real framework Panache repository for {@code plg_office_document_permissions}, bound to pu-office-webapp. */
@ApplicationScoped
@PersistenceUnit("pu-office-webapp")
public class OfficeDocumentPermissionsRepository implements PanacheRepositoryBase<OfficeDocumentPermissionsEntity, UUID> {}
