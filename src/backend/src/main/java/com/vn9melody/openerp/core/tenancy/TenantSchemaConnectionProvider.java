package com.vn9melody.openerp.core.tenancy;

import io.agroal.api.AgroalDataSource;
import jakarta.transaction.TransactionManager;
import java.util.UUID;

/**
 * Core adapter over the shared SPI connection provider (TASK-643). The SPI
 * class owns the {@code SET LOCAL search_path} logic; this adapter exists only
 * so backend call sites keep using the canonical Core type name.
 */
public class TenantSchemaConnectionProvider
        extends com.vn9melody.openerp.plugins.spi.TenantSchemaConnectionProvider {

    public TenantSchemaConnectionProvider(String pluginKey, String tenantIdentifier,
                                          com.vn9melody.openerp.plugins.spi.TenantSchemaResolver schemaResolver,
                                          AgroalDataSource dataSource, TransactionManager transactionManager) {
        super(pluginKey, tenantIdentifier, schemaResolver, dataSource, transactionManager);
    }

    @Override
    protected UUID currentAuthenticatedTenantId() {
        return TenantJpaContext.currentTenantId();
    }
}
