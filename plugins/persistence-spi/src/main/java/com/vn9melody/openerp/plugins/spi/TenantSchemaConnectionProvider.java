package com.vn9melody.openerp.plugins.spi;

import io.agroal.api.AgroalDataSource;
import jakarta.transaction.Status;
import jakarta.transaction.TransactionManager;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Objects;
import java.util.UUID;
import org.hibernate.engine.jdbc.connections.spi.ConnectionProvider;
import org.hibernate.service.UnknownUnwrapTypeException;

/**
 * Unified tenant connection provider for module persistence units
 * (Sprint 22 / ADR-S22-003 §2.4, DES-DB-S22-001 §4.1).
 *
 * <p>All data lives in the single {@code public} schema. Instead of switching
 * {@code search_path}, every connection obtained inside an active JTA
 * transaction sets the transaction-local tenant GUC
 * ({@code app.current_tenant_id}/{@code app.tenant_id}) and switches to the
 * non-owner runtime role {@code openerp_app}, so PostgreSQL RLS policies apply
 * fail-closed. Outside an active transaction (or with no tenant context) the
 * provider throws instead of borrowing a connection: a pooled connection must
 * never leak tenant state between requests.</p>
 */
public class TenantSchemaConnectionProvider implements ConnectionProvider {

    private final String moduleKey;
    private final String tenantIdentifier;
    private final TenantSchemaResolver schemaResolver;
    private final AgroalDataSource dataSource;
    private final TransactionManager transactionManager;

    public TenantSchemaConnectionProvider(String moduleKey, String tenantIdentifier,
                                          TenantSchemaResolver schemaResolver,
                                          AgroalDataSource dataSource,
                                          TransactionManager transactionManager) {
        this.moduleKey = Objects.requireNonNull(moduleKey, "moduleKey is required");
        this.tenantIdentifier = tenantIdentifier;
        this.schemaResolver = Objects.requireNonNull(schemaResolver, "schemaResolver is required");
        this.dataSource = Objects.requireNonNull(dataSource, "dataSource is required");
        this.transactionManager = Objects.requireNonNull(transactionManager, "transactionManager is required");
    }

    /** The exact statement that binds the transaction-local tenant GUC. */
    public static String setTenantContextStatement() {
        return "SELECT set_config('app.current_tenant_id', ?, true), "
            + "set_config('app.tenant_id', ?, true)";
    }

    @Override
    public Connection getConnection() throws SQLException {
        if (!isTransactionActive()) {
            throw new SQLException("Tenant-scoped connection requires an active JTA transaction");
        }
        UUID tenantId = authenticatedTenantId();
        String schema;
        try {
            schema = schemaResolver.resolve(tenantId, moduleKey);
        } catch (SchemaResolutionException e) {
            throw new SQLException(e.getMessage(), e);
        }
        if (!"public".equals(schema)) {
            throw new SQLException("Unified tenant schema must be public");
        }
        Connection connection = dataSource.getConnection();
        boolean ok = false;
        try {
            if (connection.getAutoCommit()) {
                throw new SQLException(
                    "Tenant-scoped connection requires an active JTA transaction (autoCommit=true)");
            }
            applyTenantContext(connection, tenantId);
            applyRuntimeRoleIfAvailable(connection);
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
        // GUC and SET LOCAL ROLE are transaction-local; they disappear with the
        // transaction. Just return the connection to the pool.
        connection.close();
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
        UUID current = currentAuthenticatedTenantId();
        boolean sentinel = tenantIdentifier == null || tenantIdentifier.isBlank()
            || TenantContextBridge.SHARED_TENANT_IDENTIFIER.equals(tenantIdentifier);
        if (current != null) {
            if (!sentinel) {
                UUID requested;
                try {
                    requested = TenantSchemaResolver.parseTenant(tenantIdentifier);
                } catch (SchemaResolutionException e) {
                    throw new SQLException(e.getMessage(), e);
                }
                if (!requested.equals(current)) {
                    throw new SQLException("Tenant does not match the authenticated request context");
                }
            }
            return current;
        }
        try {
            return TenantSchemaResolver.parseTenant(tenantIdentifier);
        } catch (SchemaResolutionException e) {
            throw new SQLException(e.getMessage(), e);
        }
    }

    private static void applyTenantContext(Connection connection, UUID tenantId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(setTenantContextStatement())) {
            String value = tenantId.toString();
            statement.setString(1, value);
            statement.setString(2, value);
            statement.execute();
        }
    }

    private static void applyRuntimeRoleIfAvailable(Connection connection) throws SQLException {
        if (!canSetRuntimeRole(connection)) {
            return;
        }
        try (Statement statement = connection.createStatement()) {
            statement.execute("SET LOCAL ROLE openerp_app");
        }
    }

    private static boolean canSetRuntimeRole(Connection connection) throws SQLException {
        try (Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery(
                 "SELECT r.rolsuper, "
                     + "EXISTS (SELECT 1 FROM pg_roles app WHERE app.rolname = 'openerp_app') AS app_exists, "
                     + "pg_has_role(current_user, 'openerp_app', 'MEMBER') AS app_member "
                     + "FROM pg_roles r WHERE r.rolname = current_user")) {
            if (!result.next()) {
                return false;
            }
            return result.getBoolean("app_exists")
                && (result.getBoolean("rolsuper") || result.getBoolean("app_member"));
        }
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
