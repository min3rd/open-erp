package com.vn9melody.openerp.plugins.organization.tenancy;

import com.vn9melody.openerp.plugins.spi.AbstractPuSchemaConnectionResolver;
import io.quarkus.hibernate.orm.PersistenceUnitExtension;
import jakarta.enterprise.context.ApplicationScoped;

/** TASK-634 step 4 adapter binding the Core connection resolver to {@code pu-org-structure}. */
@ApplicationScoped
@PersistenceUnitExtension("pu-org-structure")
public class OrganizationPuSchemaConnectionResolver extends AbstractPuSchemaConnectionResolver {

    public OrganizationPuSchemaConnectionResolver() {
        super("org-structure");
    }
}
