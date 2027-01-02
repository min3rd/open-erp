package com.vn9melody.openerp.plugins.accounting.tenancy;

import com.vn9melody.openerp.plugins.spi.AbstractPuSchemaTenantResolver;
import io.quarkus.hibernate.orm.PersistenceUnitExtension;
import jakarta.enterprise.context.ApplicationScoped;

/** Tenant identifier comes strictly from authenticated request context. */
@ApplicationScoped
@PersistenceUnitExtension("pu-accounting")
public class AccountingPuSchemaTenantResolver extends AbstractPuSchemaTenantResolver {
}
