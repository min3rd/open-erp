package com.vn9melody.openerp.core.event;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vn9melody.openerp.core.module.TenantModuleService;
import com.vn9melody.openerp.core.security.TenantGucTransaction;
import com.vn9melody.openerp.core.tenancy.TenantJpaContext;
import com.vn9melody.openerp.modules.iam.model.Tenant;
import com.vn9melody.openerp.plugin.sdk.event.ModuleEventPublisher;
import com.vn9melody.openerp.support.S2IamFixtures;
import com.vn9melody.openerp.support.S2IamTestProfile;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.TestProfile;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Sprint 22 / W5 outbox dispatcher tests on real PostgreSQL 16 + Redis
 * (ADR-S22-002 §2.5.1 X8, X14, X15; AC-S22-06).
 */
@QuarkusTest
@TestProfile(S2IamTestProfile.class)
class ModuleOutboxDispatcherTest {

    @Inject
    ModuleEventPublisher publisher;

    @Inject
    ModuleEventDispatcher dispatcher;

    @Inject
    TenantGucTransaction tenantGucTransaction;

    @Inject
    TenantModuleService tenantModuleService;

    @Inject
    EntityManager entityManager;

    private UUID tenantId;

    @BeforeEach
    void setUp() {
        OutboxTestHandler.reset();
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        Tenant tenant = S2IamFixtures.createTenantTx("w5-outbox-" + suffix);
        tenantId = tenant.id;
        tenantModuleService.enableDefaults(tenantId);
    }

    @AfterEach
    void cleanUp() {
        QuarkusTransaction.requiringNew().run(S2IamFixtures::cleanup);
    }

    @Test
    @DisplayName("publish -> PENDING -> drainOnce delivers to handler with tenant context -> DELIVERED; second drain is a no-op")
    void publishDrainDeliverAndSecondDrainNoop() {
        String aggregateId = UUID.randomUUID().toString();
        boolean accepted = publisher.publish(tenantId, OutboxTestHandler.EVENT_OK,
                "S22TestEntity", aggregateId, Map.of("key", "value", "n", 7), "s22-idem-1");
        assertTrue(accepted);

        OutboxRow pending = singleRow(OutboxTestHandler.EVENT_OK);
        assertEquals("PENDING", pending.status());
        assertEquals(0, pending.attempts());
        assertEquals("core", pending.sourceModule());
        assertNull(pending.lastErrorCode());

        int processed = dispatcher.drainOnce();
        assertTrue(processed >= 1);

        assertEquals(1, OutboxTestHandler.DELIVERED.size());
        OutboxTestHandler.Delivered delivered = OutboxTestHandler.DELIVERED.get(0);
        assertEquals(tenantId, delivered.tenantId());
        assertEquals(tenantId, delivered.contextTenantId());
        assertEquals(aggregateId, delivered.aggregateId());
        assertEquals("value", delivered.payload().get("key"));
        assertEquals(7, ((Number) delivered.payload().get("n")).intValue());

        OutboxRow deliveredRow = singleRow(OutboxTestHandler.EVENT_OK);
        assertEquals("DELIVERED", deliveredRow.status());
        assertNotNull(deliveredRow.processedAt());
        assertEquals("PENDING".equals(deliveredRow.status()), false);

        int second = dispatcher.drainOnce();
        assertEquals(0, second);
        assertEquals(1, OutboxTestHandler.DELIVERED.size());
        assertEquals("DELIVERED", singleRow(OutboxTestHandler.EVENT_OK).status());
    }

    @Test
    @DisplayName("handler failure increments attempts with backoff and marks FAILED after max-attempts")
    void handlerFailureBackoffAndMaxAttempts() {
        boolean accepted = publisher.publish(tenantId, OutboxTestHandler.EVENT_FAIL,
                "S22TestEntity", UUID.randomUUID().toString(), Map.of("secret", "do-not-log"),
                "s22-idem-fail");
        assertTrue(accepted);

        Instant before = Instant.now();
        dispatcher.drainOnce();

        OutboxRow firstFailure = singleRow(OutboxTestHandler.EVENT_FAIL);
        assertEquals("PENDING", firstFailure.status());
        assertEquals(1, firstFailure.attempts());
        assertEquals("TEST_HANDLER_BOOM", firstFailure.lastErrorCode());
        assertNotNull(firstFailure.availableAt());
        assertTrue(firstFailure.availableAt().isAfter(before.plusSeconds(3)),
                "available_at must be pushed by base backoff (5s in test config)");

        // Not due yet -> second immediate drain must not retry.
        assertEquals(0, dispatcher.drainOnce());
        assertEquals(1, singleRow(OutboxTestHandler.EVENT_FAIL).attempts());

        // Simulate that the event has already failed max-attempts - 1 times.
        inTenant(() -> entityManager.createNativeQuery(
                "UPDATE module_outbox_events SET attempts = 7, available_at = NOW() "
                        + "WHERE tenant_id = ?1 AND event_type = ?2")
                .setParameter(1, tenantId)
                .setParameter(2, OutboxTestHandler.EVENT_FAIL)
                .executeUpdate());

        dispatcher.drainOnce();

        OutboxRow failed = singleRow(OutboxTestHandler.EVENT_FAIL);
        assertEquals("FAILED", failed.status());
        assertEquals(8, failed.attempts());
        assertEquals("TEST_HANDLER_BOOM", failed.lastErrorCode());
        assertNotNull(failed.processedAt());
        assertFalse(OutboxTestHandler.DELIVERED.stream()
                .anyMatch(item -> OutboxTestHandler.EVENT_FAIL.equals(item.eventId().toString())));
    }

    private OutboxRow singleRow(String eventType) {
        List<?> rows = inTenant(() -> entityManager.createNativeQuery(
                "SELECT status, attempts, available_at, processed_at, last_error_code, source_module "
                        + "FROM module_outbox_events WHERE tenant_id = ?1 AND event_type = ?2 "
                        + "ORDER BY created_at LIMIT 1")
                .setParameter(1, tenantId)
                .setParameter(2, eventType)
                .getResultList());
        assertFalse(rows.isEmpty(), "outbox row must exist for " + eventType);
        Object[] cells = (Object[]) rows.get(0);
        return new OutboxRow((String) cells[0], ((Number) cells[1]).intValue(),
                instant(cells[2]), instant(cells[3]), (String) cells[4], (String) cells[5]);
    }

    private <T> T inTenant(TenantGucTransaction.TenantAction<T> action) {
        return TenantJpaContext.withTenant(tenantId, () -> {
            try {
                return tenantGucTransaction.execute(tenantId, action);
            } catch (RuntimeException e) {
                throw e;
            } catch (Exception e) {
                throw new IllegalStateException(e);
            }
        });
    }

    private static Instant instant(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Instant instant) {
            return instant;
        }
        if (value instanceof OffsetDateTime odt) {
            return odt.toInstant();
        }
        if (value instanceof Timestamp timestamp) {
            return timestamp.toInstant();
        }
        return Instant.parse(String.valueOf(value));
    }

    private record OutboxRow(String status, int attempts, Instant availableAt, Instant processedAt,
                             String lastErrorCode, String sourceModule) {
    }
}
