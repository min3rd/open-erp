package com.vn9melody.openerp.core.tenancy;

import com.vn9melody.openerp.core.enums.TenantDatabaseStatus;
import com.vn9melody.openerp.core.enums.TenantDatabaseTier;
import com.vn9melody.openerp.core.security.TenantGucSupport;
import io.agroal.api.AgroalDataSource;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Status;
import jakarta.transaction.TransactionManager;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.UUID;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

/**
 * Opens the correct physical connection for a Hibernate tenant identifier
 * (ADR-S19-005).
 *
 * <ul>
 *   <li>No tenant / SHARED registry row → the Quarkus default (write) pool.</li>
 *   <li>DEDICATED + ACTIVE registry row → the tenant's own Agroal pool.</li>
 *   <li>DEDICATED but PROVISIONING/DISABLED or missing coordinates → fail
 *       closed; never silently fall back to the shared database.</li>
 *   <li>{@code openerp.datasource.dedicated.enabled=false} → shared pool for
 *       every tenant, which is the documented rollback switch.</li>
 * </ul>
 *
 * <p>Every dedicated connection gets the transaction-local tenant GUC (and the
 * non-owner runtime role when available), so RLS applies even on a dedicated
 * database inside the same cluster. The GUC is only set while a JTA transaction
 * is active; outside a transaction RLS fails closed.</p>
 */
@ApplicationScoped
public class TenantDatabaseRoutingService {

    private static final Logger LOG = Logger.getLogger(TenantDatabaseRoutingService.class);

    @Inject
    AgroalDataSource sharedDataSource;

    @Inject
    TenantDatabaseRegistryReader registryReader;

    @Inject
    DedicatedTenantDatasourceFactory dedicatedFactory;

    @Inject
    TransactionManager transactionManager;

    @ConfigProperty(name = "openerp.datasource.dedicated.enabled", defaultValue = "false")
    boolean dedicatedEnabled;

    /** Opens a connection for the Hibernate tenant identifier (null/sentinel = shared). */
    public Connection openConnection(String tenantIdentifier) throws SQLException {
        UUID tenantId = parseTenantIdentifier(tenantIdentifier);
        if (tenantId == null || !dedicatedEnabled) {
            return sharedDataSource.getConnection();
        }
        TenantDatabaseRegistryReader.TenantDatabaseRoute route = registryReader.find(tenantId);
        if (route == null || route.tier() == TenantDatabaseTier.SHARED) {
            dedicatedFactory.evict(tenantId);
            return sharedDataSource.getConnection();
        }
        if (route.status() != TenantDatabaseStatus.ACTIVE) {
            dedicatedFactory.evict(tenantId);
            throw new SQLException("Dedicated database for tenant " + tenantId
                + " is " + route.status() + "; refusing to fall back to the shared database");
        }
        AgroalDataSource dedicated = dedicatedFactory.pool(
            tenantId, route.jdbcUrl(), route.usernameSecretRef());
        Connection connection = dedicated.getConnection();
        try {
            applyTenantBootstrap(connection, tenantId);
            return connection;
        } catch (SQLException | RuntimeException e) {
            try {
                connection.close();
            } catch (SQLException closeFailure) {
                LOG.debugf("Could not release a failed dedicated connection for tenant %s", tenantId);
            }
            throw e;
        }
    }

    /** Datasource for Hibernate {@code unwrap(DataSource.class)} calls. */
    public AgroalDataSource datasourceFor(String tenantIdentifier) {
        UUID tenantId = parseTenantIdentifierUnchecked(tenantIdentifier);
        if (tenantId == null || !dedicatedEnabled) {
            return sharedDataSource;
        }
        TenantDatabaseRegistryReader.TenantDatabaseRoute route = registryReader.find(tenantId);
        if (route == null || route.tier() == TenantDatabaseTier.SHARED) {
            return sharedDataSource;
        }
        if (route.status() != TenantDatabaseStatus.ACTIVE) {
            throw new IllegalStateException("Dedicated tenant database is not active");
        }
        try {
            return dedicatedFactory.pool(tenantId, route.jdbcUrl(), route.usernameSecretRef());
        } catch (SQLException e) {
            throw new IllegalStateException("Dedicated tenant datasource is unavailable", e);
        }
    }

    private void applyTenantBootstrap(Connection connection, UUID tenantId) throws SQLException {
        if (!isTransactionActive()) {
            // RLS is the enforcement layer: a dedicated query outside a
            // transaction has no tenant GUC and therefore sees no tenant rows.
            LOG.debugf("Dedicated connection for tenant %s opened outside a JTA transaction", tenantId);
            return;
        }
        TenantGucSupport.applyTenant(connection, tenantId);
        TenantGucSupport.applyRuntimeRoleIfAvailable(connection);
    }

    private boolean isTransactionActive() {
        try {
            return transactionManager.getStatus() == Status.STATUS_ACTIVE;
        } catch (RuntimeException | jakarta.transaction.SystemException e) {
            return false;
        }
    }

    private static UUID parseTenantIdentifier(String tenantIdentifier) throws SQLException {
        if (tenantIdentifier == null || tenantIdentifier.isBlank()
            || TenantJpaContext.SHARED_TENANT_IDENTIFIER.equals(tenantIdentifier)) {
            return null;
        }
        try {
            return UUID.fromString(tenantIdentifier);
        } catch (IllegalArgumentException e) {
            throw new SQLException("Invalid tenant identifier for database routing");
        }
    }

    private static UUID parseTenantIdentifierUnchecked(String tenantIdentifier) {
        try {
            return parseTenantIdentifier(tenantIdentifier);
        } catch (SQLException e) {
            throw new IllegalStateException(e.getMessage(), e);
        }
    }
}
