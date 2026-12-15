package com.vn9melody.openerp.plugins.catalog.tenancy;

import com.vn9melody.openerp.plugins.spi.AbstractPuSchemaConnectionResolver;
import io.quarkus.hibernate.orm.PersistenceUnitExtension;
import jakarta.enterprise.context.ApplicationScoped;

/**
 * TASK-643 step 4 adapter: binds the shared Core connection resolver to this
 * plugin's persistence unit. The plugin key is fixed by {@code super("catalog")}
 * and the PU configuration — never read from a request body or header.
 */
@ApplicationScoped
@PersistenceUnitExtension("pu-catalog")
public class CatalogPuSchemaConnectionResolver extends AbstractPuSchemaConnectionResolver {

    public CatalogPuSchemaConnectionResolver() {
        super("catalog");
    }
}
