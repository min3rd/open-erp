package com.vn9melody.openerp.plugins.crm.tenancy;

import com.vn9melody.openerp.plugins.spi.AbstractPuSchemaConnectionResolver;
import io.quarkus.hibernate.orm.PersistenceUnitExtension;
import jakarta.enterprise.context.ApplicationScoped;

/** Binds the Core-owned tenant schema connection resolver to pu-crm. */
@ApplicationScoped
@PersistenceUnitExtension("pu-crm")
public class CrmPuSchemaConnectionResolver extends AbstractPuSchemaConnectionResolver {

    public CrmPuSchemaConnectionResolver() {
        super("crm");
    }
}
