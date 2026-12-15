package com.vn9melody.openerp.plugins.doctpl.tenancy;

import com.vn9melody.openerp.plugins.spi.AbstractPuSchemaTenantResolver;
import io.quarkus.hibernate.orm.PersistenceUnitExtension;
import jakarta.enterprise.context.ApplicationScoped;

/** Tenant id comes from the authenticated request context via the SPI bridge. */
@ApplicationScoped
@PersistenceUnitExtension("pu-document-template")
public class DocumenttemplatePuSchemaTenantResolver extends AbstractPuSchemaTenantResolver {}
