package com.vn9melody.openerp.plugins.catalog.tenancy;

import com.vn9melody.openerp.plugins.spi.AbstractPuSchemaTenantResolver;
import io.quarkus.hibernate.orm.PersistenceUnitExtension;
import jakarta.enterprise.context.ApplicationScoped;

/** TASK-643 step 4 adapter: tenant id comes from the authenticated request context. */
@ApplicationScoped
@PersistenceUnitExtension("pu-catalog")
public class CatalogPuSchemaTenantResolver extends AbstractPuSchemaTenantResolver {
}
