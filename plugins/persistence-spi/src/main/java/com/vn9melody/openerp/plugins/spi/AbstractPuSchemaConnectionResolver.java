package com.vn9melody.openerp.plugins.spi;

import io.agroal.api.AgroalDataSource;
import io.quarkus.hibernate.orm.PersistenceUnitExtension;
import io.quarkus.hibernate.orm.runtime.tenant.TenantConnectionResolver;
import jakarta.inject.Inject;
import jakarta.transaction.TransactionManager;
import java.util.Objects;
import org.hibernate.engine.jdbc.connections.spi.ConnectionProvider;

/**
 * CDI adapter base for a plugin persistence unit's connection resolver.
 *
 * <p>Not a bean on its own (see {@link AbstractPuSchemaTenantResolver}). A
 * plugin tranche contributes one subclass per {@code pu-<plugin>} annotated
 * {@code @ApplicationScoped} and {@code @PersistenceUnitExtension("pu-<plugin>")},
 * calling {@code super("<plugin>")}. The plugin key is therefore fixed by the
 * persistence unit configuration and cannot be influenced by request data.</p>
 */
public abstract class AbstractPuSchemaConnectionResolver implements TenantConnectionResolver {

    @Inject
    protected TenantSchemaResolver schemaResolver;

    @Inject
    protected AgroalDataSource dataSource;

    @Inject
    protected TransactionManager transactionManager;

    private final String pluginKey;

    protected AbstractPuSchemaConnectionResolver(String pluginKey) {
        this.pluginKey = Objects.requireNonNull(pluginKey, "pluginKey is required");
    }

    @Override
    public ConnectionProvider resolve(String tenantIdentifier) {
        return new TenantSchemaConnectionResolver(
            pluginKey, schemaResolver, dataSource, transactionManager).resolve(tenantIdentifier);
    }
}
