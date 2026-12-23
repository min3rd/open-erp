package com.vn9melody.openerp.plugins.crm.tenancy;

import com.vn9melody.openerp.plugins.spi.AbstractPuSchemaTenantResolver;
import io.quarkus.hibernate.orm.PersistenceUnitExtension;
import jakarta.enterprise.context.ApplicationScoped;

/** Tenant identifier comes from the authenticated request context, never from input. */
@ApplicationScoped
@PersistenceUnitExtension("pu-crm")
public class CrmPuSchemaTenantResolver extends AbstractPuSchemaTenantResolver {
}
