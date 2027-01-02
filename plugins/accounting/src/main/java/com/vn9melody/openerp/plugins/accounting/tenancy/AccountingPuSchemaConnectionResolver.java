package com.vn9melody.openerp.plugins.accounting.tenancy;

import com.vn9melody.openerp.plugins.spi.AbstractPuSchemaConnectionResolver;
import io.quarkus.hibernate.orm.PersistenceUnitExtension;
import jakarta.enterprise.context.ApplicationScoped;

/** Binds the Core-owned tenant schema connection resolver to pu-accounting. */
@ApplicationScoped
@PersistenceUnitExtension("pu-accounting")
public class AccountingPuSchemaConnectionResolver extends AbstractPuSchemaConnectionResolver {

    public AccountingPuSchemaConnectionResolver() {
        super("accounting");
    }
}
