package com.vn9melody.openerp.core.datasource;

import com.vn9melody.openerp.core.context.TenantRequestContext;
import com.vn9melody.openerp.core.security.TenantGucSupport;
import io.agroal.api.AgroalDataSource;
import io.quarkus.agroal.DataSource;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.jboss.logging.Logger;

/**
 * Explicit JDBC read executor for endpoints that are allowed to use the
 * {@code read} datasource (ADR-S19-002). Hibernate/Panache keep using the
 * write datasource by default; this class never decides to read from a replica
 * implicitly.
 *
 * <p>The tenant GUC is set on the read connection inside its transaction, so
 * RLS applies on replicas too. When the process runs as a superuser/owner it
 * also switches to {@code openerp_app} for the duration of the transaction.</p>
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

    public <T> List<T> query(String sql, String consistencyHeader, RowMapper<T> mapper, Object... params) {
        ReadWriteRoutingService.RoutedDatasource routed = routing.route(consistencyHeader);
        return execute(routed, sql, mapper, params);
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

    private <T> List<T> execute(ReadWriteRoutingService.RoutedDatasource routed, String sql, RowMapper<T> mapper, Object... params) {
        AgroalDataSource dataSource = routed == ReadWriteRoutingService.RoutedDatasource.READ ? readDataSource : writeDataSource;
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
            throw new IllegalStateException("Read query failed on " + routed + " datasource", e);
        }
    }
}
