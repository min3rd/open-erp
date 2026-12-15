package com.vn9melody.openerp.plugins.doctpl.tenancy;

import com.vn9melody.openerp.plugins.spi.AbstractPuSchemaConnectionResolver;
import io.quarkus.hibernate.orm.PersistenceUnitExtension;
import jakarta.enterprise.context.ApplicationScoped;

/** Binds the shared SPI schema connection resolver to this plugin's persistence unit. */
@ApplicationScoped
@PersistenceUnitExtension("pu-document-template")
public class DocumenttemplatePuSchemaConnectionResolver extends AbstractPuSchemaConnectionResolver {
    public DocumenttemplatePuSchemaConnectionResolver() { super("document-template"); }
}
