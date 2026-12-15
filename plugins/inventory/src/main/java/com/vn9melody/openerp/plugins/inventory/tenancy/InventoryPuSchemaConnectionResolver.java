package com.vn9melody.openerp.plugins.inventory.tenancy;

import com.vn9melody.openerp.plugins.spi.AbstractPuSchemaConnectionResolver;
import io.quarkus.hibernate.orm.PersistenceUnitExtension;
import jakarta.enterprise.context.ApplicationScoped;

/** Binds the Core-owned tenant schema connection resolver to pu-inventory. */
@ApplicationScoped
@PersistenceUnitExtension("pu-inventory")
public class InventoryPuSchemaConnectionResolver extends AbstractPuSchemaConnectionResolver {

    public InventoryPuSchemaConnectionResolver() {
        super("inventory");
    }
}
