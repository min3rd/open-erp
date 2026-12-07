package com.vn9melody.openerp.core.tenancy;

import io.agroal.api.AgroalDataSource;
import io.quarkus.hibernate.orm.PersistenceUnitExtension;
import io.quarkus.hibernate.orm.runtime.tenant.TenantConnectionResolver;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.sql.Connection;
import java.sql.SQLException;
import org.hibernate.engine.jdbc.connections.spi.ConnectionProvider;
import org.hibernate.service.UnknownUnwrapTypeException;

/**
 * Hibernate ORM {@code TenantConnectionResolver} for DATABASE multi-tenancy
 * (ADR-S19-005).
 *
 * <p>Quarkus caches one provider per tenant identifier. The returned provider
 * stays dynamic: every connection acquisition re-reads the tenant database
 * registry (with a short cache), so a SHARED→DEDICATED tier change or a
 * DISABLED row is honoured without restarting the application.</p>
 */
@ApplicationScoped
@PersistenceUnitExtension
public class HibernateTenantConnectionResolver implements TenantConnectionResolver {

    @Inject
    TenantDatabaseRoutingService routing;

    @Override
    public ConnectionProvider resolve(String tenantIdentifier) {
        return new RoutingConnectionProvider(tenantIdentifier, routing);
    }

    static final class RoutingConnectionProvider implements ConnectionProvider {

        private final String tenantIdentifier;
        private final TenantDatabaseRoutingService routing;

        private RoutingConnectionProvider(String tenantIdentifier, TenantDatabaseRoutingService routing) {
            this.tenantIdentifier = tenantIdentifier;
            this.routing = routing;
        }

        @Override
        public Connection getConnection() throws SQLException {
            return routing.openConnection(tenantIdentifier);
        }

        @Override
        public void closeConnection(Connection connection) throws SQLException {
            connection.close();
        }

        @Override
        public boolean supportsAggressiveRelease() {
            return true;
        }

        @Override
        public boolean isUnwrappableAs(Class<?> unwrapType) {
            return ConnectionProvider.class.equals(unwrapType)
                || RoutingConnectionProvider.class.isAssignableFrom(unwrapType)
                || javax.sql.DataSource.class.isAssignableFrom(unwrapType)
                || AgroalDataSource.class.isAssignableFrom(unwrapType);
        }

        @Override
        public <T> T unwrap(Class<T> unwrapType) {
            if (ConnectionProvider.class.equals(unwrapType)
                || RoutingConnectionProvider.class.isAssignableFrom(unwrapType)) {
                return unwrapType.cast(this);
            }
            if (javax.sql.DataSource.class.isAssignableFrom(unwrapType)
                || AgroalDataSource.class.isAssignableFrom(unwrapType)) {
                return unwrapType.cast(routing.datasourceFor(tenantIdentifier));
            }
            throw new UnknownUnwrapTypeException(unwrapType);
        }
    }
}
