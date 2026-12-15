package com.vn9melody.openerp.core.tenancy;

/** Core adapter base over the shared SPI PU connection resolver (TASK-643). */
public abstract class AbstractPuSchemaConnectionResolver
        extends com.vn9melody.openerp.plugins.spi.AbstractPuSchemaConnectionResolver {

    protected AbstractPuSchemaConnectionResolver(String pluginKey) {
        super(pluginKey);
    }
}
