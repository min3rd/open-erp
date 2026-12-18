package com.vn9melody.openerp.plugins.spi;

import io.agroal.api.AgroalDataSource;
import io.quarkus.hibernate.orm.runtime.tenant.TenantConnectionResolver;
import jakarta.transaction.TransactionManager;
import java.util.Objects;
import org.hibernate.engine.jdbc.connections.spi.ConnectionProvider;

/**
 * Returns the {@link TenantSchemaConnectionProvider} for a module persistence
 * unit. One instance is bound per {@code pu-<module>} by a thin CDI adapter;
 * the module key is configured once and cannot be overridden by a request.
 */
public class TenantSchemaConnectionResolver implements TenantConnectionResolver {

    private final String moduleKey;
    private final TenantSchemaResolver schemaResolver;
    private final AgroalDataSource dataSource;
    private final TransactionManager transactionManager;

    public TenantSchemaConnectionResolver(String moduleKey, TenantSchemaResolver schemaResolver,
                                          AgroalDataSource dataSource, TransactionManager transactionManager) {
        this.moduleKey = Objects.requireNonNull(moduleKey, "moduleKey is required");
        this.schemaResolver = Objects.requireNonNull(schemaResolver, "schemaResolver is required");
        this.dataSource = Objects.requireNonNull(dataSource, "dataSource is required");
        this.transactionManager = Objects.requireNonNull(transactionManager, "transactionManager is required");
    }

    @Override
    public ConnectionProvider resolve(String tenantIdentifier) {
        return new TenantSchemaConnectionProvider(
            moduleKey, tenantIdentifier, schemaResolver, dataSource, transactionManager);
    }
}
