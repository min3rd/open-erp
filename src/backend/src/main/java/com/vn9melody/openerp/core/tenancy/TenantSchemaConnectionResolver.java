package com.vn9melody.openerp.core.tenancy;

import io.agroal.api.AgroalDataSource;
import jakarta.transaction.TransactionManager;

/** Core adapter over the shared SPI connection resolver (TASK-643). */
public class TenantSchemaConnectionResolver
        extends com.vn9melody.openerp.plugins.spi.TenantSchemaConnectionResolver {

    public TenantSchemaConnectionResolver(String pluginKey,
                                          com.vn9melody.openerp.plugins.spi.TenantSchemaResolver schemaResolver,
                                          AgroalDataSource dataSource, TransactionManager transactionManager) {
        super(pluginKey, schemaResolver, dataSource, transactionManager);
    }
}
