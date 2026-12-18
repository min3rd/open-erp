package com.vn9melody.openerp.core.event;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Sprint 22 / W5: the outbox unique key {@code (tenant_id, event_id)} makes a
 * deterministic-idempotency-key publish a no-op instead of a second row
 * (ADR-S22-002 §2.5.1 / DES-ARCH-S22-001 §4).
 */
@QuarkusTest
@TestProfile(S2IamTestProfile.class)
class ModuleEventIdempotencyTest {

    @Inject
    ModuleEventPublisher publisher;

    @Inject
    TenantGucTransaction tenantGucTransaction;

    @Inject
    TenantModuleService tenantModuleService;

    @Inject
    EntityManager entityManager;

    private UUID tenantId;

    @BeforeEach
    void setUp() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        Tenant tenant = S2IamFixtures.createTenantTx("w5-idem-" + suffix);
        tenantId = tenant.id;
        tenantModuleService.enableDefaults(tenantId);
    }

    @AfterEach
    void cleanUp() {
        QuarkusTransaction.requiringNew().run(S2IamFixtures::cleanup);
    }

    @Test
    @DisplayName("duplicate (tenant_id, event_id) publish creates exactly one row")
    void duplicatePublishCreatesOneRow() {
        String aggregateId = UUID.randomUUID().toString();
        Map<String, Object> payload = Map.of("response_id", aggregateId);

        boolean first = publisher.publish(tenantId, "s22.outbox.delivered", "S22TestEntity",
                aggregateId, payload, "same-key");
        boolean second = publisher.publish(tenantId, "s22.outbox.delivered", "S22TestEntity",
                aggregateId, payload, "same-key");

        assertTrue(first);
        assertFalse(second);

        long count = inTenant(() -> ((Number) entityManager.createNativeQuery(
                "SELECT count(*) FROM module_outbox_events WHERE tenant_id = ?1 AND event_type = ?2")
                .setParameter(1, tenantId)
                .setParameter(2, "s22.outbox.delivered")
                .getSingleResult()).longValue());
        assertEquals(1L, count);

        long distinctEventIds = inTenant(() -> ((Number) entityManager.createNativeQuery(
                "SELECT count(DISTINCT event_id) FROM module_outbox_events "
                        + "WHERE tenant_id = ?1 AND event_type = ?2")
                .setParameter(1, tenantId)
                .setParameter(2, "s22.outbox.delivered")
                .getSingleResult()).longValue());
        assertEquals(1L, distinctEventIds);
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
}
