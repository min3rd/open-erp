package com.vn9melody.openerp.plugins.office.tenancy;

import com.vn9melody.openerp.plugins.spi.AbstractPuSchemaTenantResolver;
import io.quarkus.hibernate.orm.PersistenceUnitExtension;
import jakarta.enterprise.context.ApplicationScoped;

/** Tenant id comes from the authenticated request context via the SPI bridge. */
@ApplicationScoped
@PersistenceUnitExtension("pu-office-webapp")
public class OfficewebappPuSchemaTenantResolver extends AbstractPuSchemaTenantResolver {}
