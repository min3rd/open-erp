package com.vn9melody.openerp.plugins.form.tenancy;

import com.vn9melody.openerp.plugins.spi.AbstractPuSchemaConnectionResolver;
import io.quarkus.hibernate.orm.PersistenceUnitExtension;
import jakarta.enterprise.context.ApplicationScoped;

/**
 * TASK-635 step 4: binds the shared Core connection resolver to the
 * form persistence unit. The plugin key is fixed by {@code super("form")}
 * and the PU configuration; it is never read from a request body or header.
 */
@ApplicationScoped
@PersistenceUnitExtension("pu-form")
public class FormPuSchemaConnectionResolver extends AbstractPuSchemaConnectionResolver {

    public FormPuSchemaConnectionResolver() {
        super("form");
    }
}
