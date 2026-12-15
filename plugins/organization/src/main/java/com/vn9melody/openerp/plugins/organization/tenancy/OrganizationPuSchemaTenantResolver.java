package com.vn9melody.openerp.plugins.organization.tenancy;

import com.vn9melody.openerp.plugins.spi.AbstractPuSchemaTenantResolver;
import io.quarkus.hibernate.orm.PersistenceUnitExtension;
import jakarta.enterprise.context.ApplicationScoped;

/** Tenant id for the organization PU comes from the authenticated request context. */
@ApplicationScoped
@PersistenceUnitExtension("pu-org-structure")
public class OrganizationPuSchemaTenantResolver extends AbstractPuSchemaTenantResolver {
}
