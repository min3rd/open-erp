package com.vn9melody.openerp.plugins.purchasing.tenancy;

import com.vn9melody.openerp.plugins.spi.AbstractPuSchemaConnectionResolver;
import io.quarkus.hibernate.orm.PersistenceUnitExtension;
import jakarta.enterprise.context.ApplicationScoped;

/** Binds the Core-owned tenant schema connection resolver to pu-purchasing. */
@ApplicationScoped
@PersistenceUnitExtension("pu-purchasing")
public class PurchasingPuSchemaConnectionResolver extends AbstractPuSchemaConnectionResolver {

    public PurchasingPuSchemaConnectionResolver() {
        super("purchasing");
    }
}
