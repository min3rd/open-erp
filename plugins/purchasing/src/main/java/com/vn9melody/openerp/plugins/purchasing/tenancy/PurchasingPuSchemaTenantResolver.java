package com.vn9melody.openerp.plugins.purchasing.tenancy;

import com.vn9melody.openerp.plugins.spi.AbstractPuSchemaTenantResolver;
import io.quarkus.hibernate.orm.PersistenceUnitExtension;
import jakarta.enterprise.context.ApplicationScoped;

/** Tenant identifier comes strictly from authenticated request context. */
@ApplicationScoped
@PersistenceUnitExtension("pu-purchasing")
public class PurchasingPuSchemaTenantResolver extends AbstractPuSchemaTenantResolver {
}
