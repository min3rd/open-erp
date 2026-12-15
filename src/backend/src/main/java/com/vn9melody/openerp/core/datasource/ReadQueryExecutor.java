package com.vn9melody.openerp.core.datasource;

import com.vn9melody.openerp.core.api.ApiException;
import com.vn9melody.openerp.core.context.TenantRequestContext;
import com.vn9melody.openerp.core.enums.PluginDbReadFailureCode;
import com.vn9melody.openerp.core.security.TenantGucSupport;
import io.agroal.api.AgroalDataSource;
import io.quarkus.agroal.DataSource;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.transaction.Transactional.TxType;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.jboss.logging.Logger;

/**
 * Explicit JDBC read executor for endpoints allowed to use the {@code read}
 * datasource (ADR-S19-002; reopened AC-S21-10).
 *
 * <p>Hibernate/Panache keep using the write datasource. A replica connection is
 * opened only after {@link ReadWriteRoutingService#routeDecision(String)}
 * returns {@code REPLICA_OK}. A replica failure is a fail-closed error
 * ({@code PLUGIN_DB_READ_REPLICA_UNAVAILABLE}) — it is never silently retried
 * against stale data. Write traffic never touches this class, so a replica
 * outage cannot lose writes. The tenant GUC is applied on the chosen connection
 * so RLS holds on replicas as well.</p>
 */
@ApplicationScoped
public class ReadQueryExecutor {

    private static final Logger LOG = Logger.getLogger(ReadQueryExecutor.class);

    @Inject
    AgroalDataSource writeDataSource;

    @Inject
    @DataSource("read")
    AgroalDataSource readDataSource;

    @Inject
    ReadWriteRoutingService routing;

    @Inject
    TenantRequestContext tenantRequestContext;

    @FunctionalInterface
    public interface RowMapper<T> {
        T map(ResultSet resultSet) throws SQLException;
    }

    public <T> List<T> query(String sql, RowMapper<T> mapper, Object... params) {
        return query(sql, null, mapper, params);
    }

    @Transactional(TxType.NOT_SUPPORTED)
    public <T> List<T> query(String sql, String consistencyHeader, RowMapper<T> mapper, Object... params) {
        // S21-078: the replica connection must not be enlisted in the request's
        // write-side JTA transaction (Agroal/Narayana rejects association of a
        // second local-XA datasource and broke every GET). NOT_SUPPORTED suspends
        // that transaction for this call; the connection manages its own local
        // commit/rollback below. Tenant isolation still holds via the GUC + bound
        // tenant predicate, and WriteTracker/L2 markers were resolved before it.
        RoutingDecision decision = routing.routeDecision(consistencyHeader);
        if (decision.hardError()) {
            throw routing.hardErrorException(decision);
        }
        return execute(decision.datasource(), sql, mapper, params);
    }

    public <T> Optional<T> queryOne(String sql, RowMapper<T> mapper, Object... params) {
        List<T> rows = query(sql, mapper, params);
        return rows.isEmpty() ? Optional.empty() : Optional.of(rows.get(0));
    }

    public ReadWriteRoutingService.RoutedDatasource routeForCurrentRequest() {
        return routing.route(null);
    }

    private UUID currentTenantId() {
        try {
            return tenantRequestContext.getTenantId();
        } catch (RuntimeException e) {
            return null;
        }
    }

    private <T> List<T> execute(ReadWriteRoutingService.RoutedDatasource routed, String sql,
                                RowMapper<T> mapper, Object... params) {
        AgroalDataSource dataSource = routed == ReadWriteRoutingService.RoutedDatasource.READ
            ? readDataSource : writeDataSource;
        UUID tenantId = currentTenantId();
        try (Connection connection = dataSource.getConnection()) {
            boolean originalAutoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);
            try {
                if (tenantId != null) {
                    TenantGucSupport.applyTenant(connection, tenantId);
                }
                TenantGucSupport.applyRuntimeRoleIfAvailable(connection);
                List<T> rows = new ArrayList<>();
                try (PreparedStatement statement = connection.prepareStatement(sql)) {
                    for (int i = 0; i < params.length; i++) {
                        statement.setObject(i + 1, params[i]);
                    }
                    try (ResultSet resultSet = statement.executeQuery()) {
                        while (resultSet.next()) {
                            rows.add(mapper.map(resultSet));
                        }
                    }
                }
                connection.commit();
                return rows;
            } catch (SQLException | RuntimeException e) {
                try {
                    connection.rollback();
                } catch (SQLException rollbackFailure) {
                    LOG.debugf("Read query rollback failed: %s", rollbackFailure.getMessage());
                }
                throw e;
            } finally {
                connection.setAutoCommit(originalAutoCommit);
            }
        } catch (SQLException e) {
            throw routeFailure(routed, e);
        }
    }

    private ApiException routeFailure(ReadWriteRoutingService.RoutedDatasource routed, SQLException cause) {
        PluginDbReadFailureCode code = routed == ReadWriteRoutingService.RoutedDatasource.READ
            ? PluginDbReadFailureCode.PLUGIN_DB_READ_REPLICA_UNAVAILABLE
            : PluginDbReadFailureCode.PLUGIN_DB_ROUTE_FAILED;
        String message = routed == ReadWriteRoutingService.RoutedDatasource.READ
            ? "Read replica unavailable; no stale data was served"
            : "Primary route failed; no replica fallback attempted";
        LOG.debugf("Route execution failure on %s: %s", routed, cause.getMessage());
        return new ApiException(503, code.code(), message, Map.of("route", routed.name()));
    }
}
