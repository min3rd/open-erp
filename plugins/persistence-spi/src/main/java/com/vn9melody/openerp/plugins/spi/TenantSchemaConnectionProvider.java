package com.vn9melody.openerp.plugins.spi;

import io.agroal.api.AgroalDataSource;
import jakarta.transaction.Status;
import jakarta.transaction.TransactionManager;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Objects;
import java.util.UUID;
import org.hibernate.engine.jdbc.connections.spi.ConnectionProvider;
import org.hibernate.service.UnknownUnwrapTypeException;

/**
 * Core-owned Hibernate connection provider that pins a plugin persistence unit
 * to the schema of the authenticated tenant (DES-DB 0.15 §17.1.1 option A).
 *
 * <p>The provider never accepts a schema/table/column from the request. It
 * derives {@code tenant_<id8>_<plugin>} from the tenant identifier supplied by
 * the tenant resolver and the plugin key bound to the persistence unit, then
 * executes {@code SET LOCAL search_path = "<schema>", pg_catalog} while the JTA
 * transaction is active. Outside a transaction it fails closed: a plain
 * {@code SET LOCAL} would be a no-op and the search path could leak to another
 * borrower of the pooled connection.</p>
 */
public class TenantSchemaConnectionProvider implements ConnectionProvider {

    private final String pluginKey;
    private final String tenantIdentifier;
    private final TenantSchemaResolver schemaResolver;
    private final AgroalDataSource dataSource;
    private final TransactionManager transactionManager;

    public TenantSchemaConnectionProvider(String pluginKey, String tenantIdentifier,
                                          TenantSchemaResolver schemaResolver,
                                          AgroalDataSource dataSource,
                                          TransactionManager transactionManager) {
        this.pluginKey = Objects.requireNonNull(pluginKey, "pluginKey is required");
        this.tenantIdentifier = tenantIdentifier;
        this.schemaResolver = Objects.requireNonNull(schemaResolver, "schemaResolver is required");
        this.dataSource = Objects.requireNonNull(dataSource, "dataSource is required");
        this.transactionManager = Objects.requireNonNull(transactionManager, "transactionManager is required");
    }

    /**
     * The exact statement Core executes to bind the search path. Exposed so the
     * PoC interleave test exercises the same SQL the provider uses.
     * {@code search_path} is a list: only the already-validated identifier is
     * quoted, never the whole list (DES-DB M-03).
     */
    public static String searchPathStatement(String validatedSchema) {
        return "SET LOCAL search_path = \"" + validatedSchema + "\", pg_catalog";
    }

    public static String resetSearchPathStatement() {
        return "SET LOCAL search_path TO DEFAULT";
    }

    @Override
    public Connection getConnection() throws SQLException {
        if (!isTransactionActive()) {
            throw new SQLException("Plugin schema routing requires an active JTA transaction");
        }
        UUID tenantId = authenticatedTenantId();
        String schema = schemaResolver.resolve(tenantId, pluginKey);
        Connection connection = dataSource.getConnection();
        boolean ok = false;
        try {
            try (Statement statement = connection.createStatement()) {
                statement.execute(searchPathStatement(schema));
            }
            ok = true;
            return connection;
        } finally {
            if (!ok) {
                closeQuietly(connection);
            }
        }
    }

    @Override
    public void closeConnection(Connection connection) throws SQLException {
        if (connection == null) {
            return;
        }
        try {
            if (isTransactionActive()) {
                try (Statement statement = connection.createStatement()) {
                    statement.execute(resetSearchPathStatement());
                }
            }
        } finally {
            connection.close();
        }
    }

    /** Keep the enlisted connection for the whole transaction; no mid-transaction hand-off. */
    @Override
    public boolean supportsAggressiveRelease() {
        return false;
    }

    @Override
    public boolean isUnwrappableAs(Class<?> unwrapType) {
        return ConnectionProvider.class.equals(unwrapType)
            || TenantSchemaConnectionProvider.class.isAssignableFrom(unwrapType)
            || javax.sql.DataSource.class.isAssignableFrom(unwrapType)
            || AgroalDataSource.class.isAssignableFrom(unwrapType);
    }

    @Override
    public <T> T unwrap(Class<T> unwrapType) {
        if (ConnectionProvider.class.equals(unwrapType)
            || TenantSchemaConnectionProvider.class.isAssignableFrom(unwrapType)) {
            return unwrapType.cast(this);
        }
        if (javax.sql.DataSource.class.isAssignableFrom(unwrapType)
            || AgroalDataSource.class.isAssignableFrom(unwrapType)) {
            return unwrapType.cast(dataSource);
        }
        throw new UnknownUnwrapTypeException(unwrapType);
    }

    /** Tenant source hook: Core overrides this with its request-scoped context. */
    protected UUID currentAuthenticatedTenantId() {
        return TenantContextBridge.currentTenantId();
    }

    private UUID authenticatedTenantId() throws SQLException {
        UUID requested = TenantSchemaResolver.parseTenant(tenantIdentifier);
        UUID current = currentAuthenticatedTenantId();
        if (current != null && !current.equals(requested)) {
            throw new SQLException("Plugin schema tenant does not match the authenticated request context");
        }
        return requested;
    }

    private boolean isTransactionActive() {
        try {
            return transactionManager.getStatus() == Status.STATUS_ACTIVE;
        } catch (RuntimeException | jakarta.transaction.SystemException e) {
            return false;
        }
    }

    private static void closeQuietly(Connection connection) {
        try {
            connection.close();
        } catch (SQLException ignored) {
            // The original failure is the one that matters.
        }
    }
}
