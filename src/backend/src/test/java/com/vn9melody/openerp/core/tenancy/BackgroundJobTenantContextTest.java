package com.vn9melody.openerp.core.tenancy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anySet;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

import com.vn9melody.openerp.core.api.ApiException;
import com.vn9melody.openerp.core.api.ErrorCode;
import com.vn9melody.openerp.core.enums.TenantPluginStatus;
import com.vn9melody.openerp.core.enums.TenantStatus;
import com.vn9melody.openerp.modules.platform.service.AuditMaintenanceJob;
import com.vn9melody.openerp.modules.platform.service.ImpersonationTimeoutJob;
import com.vn9melody.openerp.modules.platform.service.TenantLifecycleJob;
import com.vn9melody.openerp.modules.plugin.service.PluginOperationRecoveryJob;
import com.vn9melody.openerp.modules.plugin.service.PluginRuntimeGatewayService;
import com.vn9melody.openerp.modules.workflow.WorkflowSlaScanJob;
import io.quarkus.hibernate.orm.PersistenceUnitExtension;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.InjectMock;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.QuarkusTestProfile;
import io.quarkus.test.junit.TestProfile;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Sprint 19 / G2 (ADR-S19-005 §2.1, §4.2b): every background job must activate a
 * CDI request context before opening its Hibernate session, otherwise Hibernate
 * DATABASE multi-tenancy fails with "no tenant identifier specified".
 *
 * <p>Runs with the real {@code dedicated-jpa} multi-tenancy profile on PostgreSQL
 * ({@code openerp_test}) so the failure mode exists. Platform-global jobs run in
 * {@code __shared__}; workflow fan-out runs each forward inside its own tenant,
 * and a failing tenant must not abort the remaining tenants.</p>
 */
@QuarkusTest
@TestProfile(BackgroundJobTenantContextTest.DedicatedJpaProfile.class)
class BackgroundJobTenantContextTest {

    @Inject
    EntityManager entityManager;

    @Inject
    @PersistenceUnitExtension
    HibernateTenantResolver tenantResolver;

    @Inject
    AuditMaintenanceJob auditMaintenanceJob;

    @Inject
    ImpersonationTimeoutJob impersonationTimeoutJob;

    @Inject
    TenantLifecycleJob tenantLifecycleJob;

    @Inject
    PluginOperationRecoveryJob pluginOperationRecoveryJob;

    @Inject
    WorkflowSlaScanJob workflowSlaScanJob;

    @InjectMock
    PluginRuntimeGatewayService gatewayService;

    private final List<UUID> fixtureTenantIds = new ArrayList<>();

    @AfterEach
    void removePluginFixtures() {
        if (fixtureTenantIds.isEmpty()) {
            return;
        }
        runInPlatformTransaction(() -> {
            for (UUID tenantId : fixtureTenantIds) {
                entityManager.createNativeQuery("DELETE FROM tenant_plugins WHERE tenant_id = :id")
                    .setParameter("id", tenantId)
                    .executeUpdate();
                entityManager.createNativeQuery(
                        "DELETE FROM platform_impersonation_logs WHERE target_tenant_id = :id")
                    .setParameter("id", tenantId)
                    .executeUpdate();
            }
        });
        fixtureTenantIds.clear();
    }

    @Test
    @DisplayName("Platform context resolves __shared__ và requireTenantId fail-closed khi thiếu tenant")
    void platformContextResolvesSharedSentinelAndFailsClosed() {
        TenantJpaContext.runWithPlatformContext(() -> {
            assertNull(TenantJpaContext.currentTenantId(), "platform context must not bind a tenant");
            assertEquals(TenantJpaContext.SHARED_TENANT_IDENTIFIER, tenantResolver.resolveTenantId(),
                "Hibernate must resolve the shared datasource sentinel");

            ApiException error = assertThrows(ApiException.class, TenantJpaContext::requireTenantId);
            assertEquals(ErrorCode.TENANT_CONTEXT_REQUIRED.name(), error.getCode());
        });

        assertNull(TenantJpaContext.currentTenantId(), "platform context must not leak after exit");
    }

    @Test
    @DisplayName("withTenant bind tenant A, lồng B rồi trả lại A, thoát scope không rò tenant")
    void tenantScopeBindsNestsRestoresAndDoesNotLeak() throws Exception {
        UUID tenantA = UUID.randomUUID();
        UUID tenantB = UUID.randomUUID();

        TenantJpaContext.runWithPlatformContext(() -> {
            TenantJpaContext.runAsTenant(tenantA, () -> {
                assertEquals(tenantA, TenantJpaContext.currentTenantId());
                assertEquals(tenantA.toString(), tenantResolver.resolveTenantId());

                TenantJpaContext.runAsTenant(tenantB, () -> {
                    assertEquals(tenantB, TenantJpaContext.currentTenantId());
                    assertEquals(tenantB.toString(), tenantResolver.resolveTenantId());
                });

                assertEquals(tenantA, TenantJpaContext.currentTenantId(),
                    "nested scope must restore the outer tenant");
                assertEquals(tenantA.toString(), tenantResolver.resolveTenantId());
            });

            assertNull(TenantJpaContext.currentTenantId(), "tenant must be cleared before platform work resumes");
            assertEquals(TenantJpaContext.SHARED_TENANT_IDENTIFIER, tenantResolver.resolveTenantId());
        });

        assertNull(TenantJpaContext.currentTenantId(), "tenant must not leak to the next scope");
        UUID freshThreadTenant = CompletableFuture.supplyAsync(TenantJpaContext::currentTenantId)
            .get(10, TimeUnit.SECONDS);
        assertNull(freshThreadTenant, "tenant must not leak to a worker thread");
    }

    @Test
    @DisplayName("AuditMaintenanceJob tạo partition qua worker dưới platform context")
    void auditMaintenanceJobCreatesPartitionsInsidePlatformContext() throws Exception {
        String futurePartition = "platform_audit_logs_" + YearMonth.now(ZoneOffset.UTC).plusMonths(2)
            .format(DateTimeFormatter.ofPattern("yyyy_MM"));
        runInPlatformTransaction(() ->
            entityManager.createNativeQuery("DROP TABLE IF EXISTS " + futurePartition).executeUpdate());

        Integer created = await(auditMaintenanceJob.runPartitionMaintenance());
        assertNotNull(created, "partition pass must return a count");
        assertTrue(created >= 1,
            "the job must recreate the dropped future partition, proving shared-DB work under the platform context");

        List<String> partitions = callInPlatformTransaction(() -> auditMaintenanceJob.findPartitions());
        assertTrue(partitions.contains(futurePartition),
            "the job must recreate the future audit partition");

        Integer dropped = await(auditMaintenanceJob.runRetentionMaintenance());
        assertNotNull(dropped, "retention pass must return a count");
        assertTrue(dropped >= 0);
    }

    @Test
    @DisplayName("TenantLifecycleJob chạy dưới platform context, TRIAL hết hạn thành EXPIRED")
    void tenantLifecycleJobRunsInsidePlatformContext() throws Exception {
        UUID tenantId = insertTenant(TenantStatus.TRIAL, Instant.now().minus(2, ChronoUnit.DAYS));

        TenantLifecycleJob.LifecycleResult result = await(tenantLifecycleJob.runOnce());
        assertNotNull(result, "a null result means the job swallowed a tenant-context failure");
        assertTrue(result.expired >= 1, "the expired trial fixture must be processed");

        String status = callInPlatformTransaction(() -> entityManager.createNativeQuery(
                "SELECT status FROM tenants WHERE id = :id")
            .setParameter("id", tenantId)
            .getSingleResult().toString());
        assertEquals(TenantStatus.EXPIRED.name(), status);
    }

    @Test
    @DisplayName("ImpersonationTimeoutJob quét phiên quá hạn dưới platform context")
    void impersonationTimeoutJobSweepsInsidePlatformContext() throws Exception {
        UUID tenantId = insertTenant(TenantStatus.ACTIVE, null);
        UUID adminUserId = UUID.randomUUID();
        UUID targetUserId = UUID.randomUUID();
        UUID logId = UUID.randomUUID();
        Instant startedAt = Instant.now().minusSeconds(7200);

        runInPlatformTransaction(() -> {
            insertUser(adminUserId, "s19-job-admin-" + adminUserId + "@example.com");
            insertUser(targetUserId, "s19-job-target-" + targetUserId + "@example.com");
            entityManager.createNativeQuery("""
                    INSERT INTO platform_impersonation_logs
                        (id, super_admin_user_id, target_tenant_id, target_user_id,
                         reason, support_ticket, ip_address, started_at, status)
                    VALUES (:id, :adminId, :tenantId, :targetUserId,
                            'tenant context job test', 'TCK-S19-JOB', '127.0.0.1', :startedAt, 'STARTED')
                    """)
                .setParameter("id", logId)
                .setParameter("adminId", adminUserId)
                .setParameter("tenantId", tenantId)
                .setParameter("targetUserId", targetUserId)
                .setParameter("startedAt", Timestamp.from(startedAt))
                .executeUpdate();
        });

        Integer swept = await(impersonationTimeoutJob.sweepNow());
        assertNotNull(swept, "sweep must return a count");
        assertTrue(swept >= 1, "the overdue fixture must be closed");

        String status = callInPlatformTransaction(() -> entityManager.createNativeQuery(
                "SELECT status FROM platform_impersonation_logs WHERE id = :id")
            .setParameter("id", logId)
            .getSingleResult().toString());
        assertEquals("TIMEOUT", status);
    }

    @Test
    @DisplayName("PluginOperationRecoveryJob thu hồi saga treo dưới platform context")
    void pluginOperationRecoveryJobSweepsInsidePlatformContext() throws Exception {
        UUID tenantId = insertTenant(TenantStatus.ACTIVE, null);
        Instant staleAt = Instant.now().minus(30, ChronoUnit.MINUTES);
        insertWorkflowLedger(tenantId, TenantPluginStatus.INSTALLING, staleAt);

        Integer recovered = await(pluginOperationRecoveryJob.sweepNow());
        assertNotNull(recovered, "recovery pass must return a count");
        assertTrue(recovered >= 1, "the stale saga fixture must be recovered");

        String status = callInPlatformTransaction(() -> entityManager.createNativeQuery(
                "SELECT status FROM tenant_plugins WHERE tenant_id = :id AND plugin_key = 'workflow'")
            .setParameter("id", tenantId)
            .getSingleResult().toString());
        assertEquals(TenantPluginStatus.INSTALL_FAILED.name(), status);
    }

    @Test
    @DisplayName("WorkflowSlaScanJob forward đúng tenant context và lỗi một tenant không chặn tenant khác")
    void workflowScanForwardsEachTenantInsideItsOwnContext() {
        UUID tenantA = insertTenant(TenantStatus.ACTIVE, null);
        UUID tenantB = insertTenant(TenantStatus.ACTIVE, null);
        insertWorkflowLedger(tenantA, TenantPluginStatus.ACTIVE, Instant.now());
        insertWorkflowLedger(tenantB, TenantPluginStatus.ACTIVE, Instant.now());

        List<UUID> forwardedTenants = new ArrayList<>();
        List<UUID> forwardedContexts = new ArrayList<>();
        when(gatewayService.forward(
                any(UUID.class), any(), anySet(), anySet(), anySet(),
                anyString(), any(), anyString(), anyString(), any(),
                anyString(), any(byte[].class)))
            .thenAnswer(invocation -> {
                UUID tenantId = invocation.getArgument(0, UUID.class);
                forwardedTenants.add(tenantId);
                forwardedContexts.add(TenantJpaContext.currentTenantId());
                if (forwardedTenants.size() == 1) {
                    throw new IllegalStateException("simulated workflow runtime failure");
                }
                return new PluginRuntimeGatewayService.GatewayResponse(200, "application/json", new byte[0]);
            });

        int ticked = workflowSlaScanJob.scanAll();

        assertTrue(forwardedTenants.size() >= 2,
            "the scan must continue after the first tenant failure");
        assertTrue(forwardedTenants.contains(tenantA), "tenant A must be forwarded");
        assertTrue(forwardedTenants.contains(tenantB), "tenant B must be forwarded");
        assertEquals(forwardedTenants.size() - 1, ticked,
            "only the simulated failure may be skipped");
        for (int i = 0; i < forwardedTenants.size(); i++) {
            assertEquals(forwardedTenants.get(i), forwardedContexts.get(i),
                "each gateway forward must run inside its ledger tenant context");
        }
        assertNull(TenantJpaContext.currentTenantId(), "the scan must not leave a tenant bound");
    }

    private UUID insertTenant(TenantStatus status, Instant trialEndsAt) {
        UUID tenantId = UUID.randomUUID();
        String suffix = tenantId.toString().substring(0, 8);
        runInPlatformTransaction(() -> {
            if (trialEndsAt == null) {
                entityManager.createNativeQuery("""
                        INSERT INTO tenants (id, slug, name, type, status)
                        VALUES (:id, :slug, :name, 'BUSINESS', :status)
                        """)
                    .setParameter("id", tenantId)
                    .setParameter("slug", "s19-job-" + suffix)
                    .setParameter("name", "S19 job tenant " + suffix)
                    .setParameter("status", status.name())
                    .executeUpdate();
            } else {
                entityManager.createNativeQuery("""
                        INSERT INTO tenants (id, slug, name, type, status, trial_ends_at)
                        VALUES (:id, :slug, :name, 'BUSINESS', :status, :trialEndsAt)
                        """)
                    .setParameter("id", tenantId)
                    .setParameter("slug", "s19-job-" + suffix)
                    .setParameter("name", "S19 job tenant " + suffix)
                    .setParameter("status", status.name())
                    .setParameter("trialEndsAt", Timestamp.from(trialEndsAt))
                    .executeUpdate();
            }
        });
        fixtureTenantIds.add(tenantId);
        return tenantId;
    }

    private void insertUser(UUID userId, String email) {
        entityManager.createNativeQuery(
                "INSERT INTO users (id, email, status) VALUES (:id, :email, 'ACTIVE')")
            .setParameter("id", userId)
            .setParameter("email", email)
            .executeUpdate();
    }

    private void insertWorkflowLedger(UUID tenantId, TenantPluginStatus status, Instant updatedAt) {
        runInPlatformTransaction(() -> {
            int inserted = entityManager.createNativeQuery("""
                    INSERT INTO tenant_plugins
                        (id, tenant_id, catalog_id, plugin_key, status, storage_model,
                         deploy_ref, created_at, updated_at)
                    SELECT :id, :tenantId, c.id, 'workflow', :status, 'DEDICATED_SCHEMA',
                           '{}'::jsonb, :createdAt, :updatedAt
                    FROM plugin_catalog c WHERE c.plugin_key = 'workflow'
                    """)
                .setParameter("id", UUID.randomUUID())
                .setParameter("tenantId", tenantId)
                .setParameter("status", status.name())
                .setParameter("createdAt", Timestamp.from(updatedAt))
                .setParameter("updatedAt", Timestamp.from(updatedAt))
                .executeUpdate();
            assertEquals(1, inserted, "fixture requires the seeded workflow catalog entry");
        });
    }

    private void runInPlatformTransaction(Runnable work) {
        TenantJpaContext.runWithPlatformContext(() -> QuarkusTransaction.requiringNew().run(work));
    }

    private <T> T callInPlatformTransaction(Supplier<T> work) {
        return TenantJpaContext.withPlatformContext(() -> QuarkusTransaction.requiringNew().call(work::get));
    }

    private static <T> T await(io.vertx.core.Future<T> future) throws Exception {
        return future.toCompletionStage().toCompletableFuture().get(30, TimeUnit.SECONDS);
    }

    /**
     * Enables Hibernate DATABASE multi-tenancy only for this test, matching the
     * {@code dedicated-jpa} production profile that exposes the missing-context bug.
     */
    public static class DedicatedJpaProfile implements QuarkusTestProfile {
        @Override
        public Map<String, String> getConfigOverrides() {
            return Map.of(
                "quarkus.hibernate-orm.multitenant", "DATABASE",
                "openerp.workflow.sla.scan-enabled", "false");
        }
    }
}
