package com.vn9melody.openerp.plugins.form.support;

import com.vn9melody.openerp.plugin.sdk.runtime.TenantContext;
import com.vn9melody.openerp.plugins.spi.TenantContextBridge;
import io.agroal.api.AgroalDataSource;
import io.quarkus.arc.Arc;
import io.quarkus.narayana.jta.QuarkusTransaction;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

/**
 * Test helper that activates the request-scoped SDK {@link TenantContext},
 * binds the persistence SPI tenant bridge and wraps each unit of work in a JTA
 * transaction required by the tenant-scoped connection provider.
 */
@ApplicationScoped
public class TestTenantSupport {

    private static final Set<UUID> ENSURED_TENANTS = ConcurrentHashMap.newKeySet();

    @Inject
    TenantContext tenantContext;

    @Inject
    AgroalDataSource dataSource;

    public <T> T inTenant(UUID tenantId, UUID userId, Supplier<T> work) {
        ensureTenant(tenantId);
        Arc.container().requestContext().activate();
        try {
            tenantContext.set(tenantId, userId, Set.of(), Set.of(), Set.of(), false);
            return QuarkusTransaction.requiringNew().call(
                    () -> TenantContextBridge.withTenant(tenantId, work));
        } finally {
            Arc.container().requestContext().terminate();
        }
    }

    public void inTenantRollback(UUID tenantId, UUID userId, Runnable work) {
        try {
            inTenant(tenantId, userId, () -> {
                work.run();
                throw new RollbackSignal();
            });
        } catch (RollbackSignal expected) {
            // transaction rolled back as intended
        }
    }

    /** Creates the real core {@code tenants} row required by outbox FK constraints. */
    public void ensureTenant(UUID tenantId) {
        if (tenantId == null || !ENSURED_TENANTS.add(tenantId)) {
            return;
        }
        String slug = "t807-" + tenantId.toString().replace("-", "").substring(0, 20);
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "INSERT INTO public.tenants (id, slug, name, type, status) "
                             + "VALUES (?, ?, ?, 'ORGANIZATION', 'ACTIVE') ON CONFLICT (id) DO NOTHING")) {
            statement.setObject(1, tenantId);
            statement.setString(2, slug);
            statement.setString(3, "TASK-807 test tenant " + slug);
            statement.executeUpdate();
        } catch (Exception e) {
            ENSURED_TENANTS.remove(tenantId);
            throw new IllegalStateException("Cannot ensure test tenant row", e);
        }
    }

    public int execute(String sql, Object... params) {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            bind(statement, params);
            return statement.executeUpdate();
        } catch (Exception e) {
            throw new IllegalStateException("Test statement failed: " + sql, e);
        }
    }

    public long count(String sql, Object... params) {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            bind(statement, params);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() ? ((Number) rs.getObject(1)).longValue() : 0L;
            }
        } catch (Exception e) {
            throw new IllegalStateException("Test query failed: " + sql, e);
        }
    }

    public String stringValue(String sql, Object... params) {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            bind(statement, params);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() ? rs.getString(1) : null;
            }
        } catch (Exception e) {
            throw new IllegalStateException("Test query failed: " + sql, e);
        }
    }

    private static void bind(PreparedStatement statement, Object... params) throws Exception {
        if (params == null) {
            return;
        }
        for (int i = 0; i < params.length; i++) {
            statement.setObject(i + 1, params[i]);
        }
    }

    private static final class RollbackSignal extends RuntimeException {
    }
}
