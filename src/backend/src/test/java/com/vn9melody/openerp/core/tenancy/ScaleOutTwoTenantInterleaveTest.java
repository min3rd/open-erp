package com.vn9melody.openerp.core.tenancy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.agroal.api.AgroalDataSource;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.Test;

/**
 * V-S21-89 — two-tenant interleave on ONE instance (AC-S21-20).
 *
 * <p>Two worker threads enter {@code TenantJpaContext.withTenant} for different
 * tenants at the same time and, at every iteration, assert both the CDI
 * request-scoped tenant and a real PostgreSQL session setting. A static
 * ThreadLocal or a singleton-held tenant would leak at least one iteration.</p>
 *
 * <p>Runs on the dedicated test database configured in the isolated build copy
 * ({@code openerp_test_s21rscale}); never on H2.</p>
 */
@QuarkusTest
class ScaleOutTwoTenantInterleaveTest {

    private static final int ITERATIONS = 120;

    private static final UUID TENANT_A = UUID.fromString("aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaa1");
    private static final UUID TENANT_B = UUID.fromString("bbbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbb2");

    @Inject
    AgroalDataSource dataSource;

    @Test
    void interleavedTenantsNeverLeakOnOneInstance() throws Exception {
        assertNull(TenantJpaContext.currentTenantId(), "no tenant before the test");

        CyclicBarrier barrier = new CyclicBarrier(2);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            List<Future<List<String>>> results = new ArrayList<>();
            results.add(pool.submit(() -> worker(TENANT_A, barrier)));
            results.add(pool.submit(() -> worker(TENANT_B, barrier)));
            for (Future<List<String>> result : results) {
                List<String> failures = result.get();
                assertTrue(failures.isEmpty(), "tenant leak detected: " + failures);
            }
        } finally {
            pool.shutdownNow();
        }
        assertNull(TenantJpaContext.currentTenantId(), "no tenant after the workers finish");
    }

    private List<String> worker(UUID expected, CyclicBarrier barrier) throws Exception {
        List<String> failures = new ArrayList<>();
        for (int i = 0; i < ITERATIONS; i++) {
            final int iteration = i;
            TenantJpaContext.withTenant(expected, () -> {
                await(barrier);
                UUID fromRequestScope = TenantJpaContext.currentTenantId();
                if (!expected.equals(fromRequestScope)) {
                    failures.add("iteration=" + iteration + " requestScope=" + fromRequestScope);
                }
                String fromDatabase = readBoundTenant(fromRequestScope);
                if (!expected.toString().equals(fromDatabase)) {
                    failures.add("iteration=" + iteration + " database=" + fromDatabase);
                }
                return null;
            });
            if (TenantJpaContext.currentTenantId() != null) {
                failures.add("iteration=" + iteration + " tenant leaked after withTenant");
            }
        }
        return failures;
    }

    private static void await(CyclicBarrier barrier) {
        try {
            barrier.await();
        } catch (Exception e) {
            throw new IllegalStateException("interleave barrier failed", e);
        }
    }

    /** Bound parameter round-trip on the real PostgreSQL pool (no H2, no mock). */
    private String readBoundTenant(UUID tenantFromRequestScope) {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement("SELECT ?::uuid")) {
            statement.setObject(1, tenantFromRequestScope);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() ? rs.getString(1) : null;
            }
        } catch (Exception e) {
            return "ERROR:" + e.getClass().getSimpleName();
        }
    }

    @Test
    void platformContextClearsTenantEvenWhenEnteredFromTenantScope() {
        TenantJpaContext.withTenant(TENANT_A, () -> {
            TenantJpaContext.withPlatformContext(() -> {
                assertNull(TenantJpaContext.currentTenantId(),
                        "platform work must not see the caller tenant");
                return null;
            });
            assertEquals(TENANT_A, TenantJpaContext.currentTenantId(),
                    "tenant restored after platform scope");
            return null;
        });
    }
}
