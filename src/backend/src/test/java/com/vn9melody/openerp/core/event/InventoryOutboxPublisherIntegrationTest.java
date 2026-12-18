package com.vn9melody.openerp.core.event;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vn9melody.openerp.core.module.TenantModuleService;
import com.vn9melody.openerp.core.security.TenantGucTransaction;
import com.vn9melody.openerp.core.tenancy.TenantJpaContext;
import com.vn9melody.openerp.modules.iam.model.Tenant;
import com.vn9melody.openerp.plugins.inventory.service.InventoryOutboxPublisher;
import com.vn9melody.openerp.support.S2IamFixtures;
import com.vn9melody.openerp.support.S2IamTestProfile;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.TestProfile;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Sprint 22 / W10 gap coverage for W5 (TASK-692 §3.2): the inventory
 * {@link InventoryOutboxPublisher} writes through the SDK
 * {@code ModuleEventPublisher} into Core's {@code module_outbox_events} inside
 * the tenant-scoped transaction, with idempotency by idempotency key.
 */
@QuarkusTest
@TestProfile(S2IamTestProfile.class)
class InventoryOutboxPublisherIntegrationTest {

    @Inject
    InventoryOutboxPublisher inventoryOutbox;

    @Inject
    TenantGucTransaction tenantGucTransaction;

    @Inject
    TenantModuleService tenantModuleService;

    @Inject
    EntityManager entityManager;

    private Tenant tenant;

    @BeforeEach
    void setUp() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        tenant = S2IamFixtures.createTenantTx("w10-invout-" + suffix);
        tenantModuleService.enableDefaults(tenant.id);
    }

    @AfterEach
    void cleanUp() {
        QuarkusTransaction.requiringNew().run(S2IamFixtures::cleanup);
    }

    @Test
    @DisplayName("InventoryOutboxPublisher writes module_outbox_events rows and dedupes by idempotency key")
    void inventoryEventsLandInCoreOutboxIdempotently() {
        UUID warehouseId = UUID.randomUUID();
        UUID skuId = UUID.randomUUID();
        UUID aggregateId = UUID.randomUUID();
        String idempotencyKey = "inv-voucher-posted-" + UUID.randomUUID();
        Map<String, Object> payload = InventoryOutboxPublisher.payload(tenant.id, warehouseId, skuId);

        inTenant(() -> {
            inventoryOutbox.publish(tenant.id, InventoryOutboxPublisher.VOUCHER_POSTED,
                    "VOUCHER", aggregateId, idempotencyKey, payload);
            return null;
        });

        List<?> rows = outboxRows(InventoryOutboxPublisher.VOUCHER_POSTED);
        assertEquals(1, rows.size(), "one vocabulary event row expected");
        Object[] row = (Object[]) rows.get(0);
        assertEquals("inventory", row[0], "source_module derived from event type");
        assertEquals("VOUCHER", row[1]);
        assertEquals(aggregateId.toString(), row[2]);
        assertEquals("PENDING", row[3]);
        String storedPayload = String.valueOf(row[4]);
        assertTrue(storedPayload.contains(warehouseId.toString()), storedPayload);
        assertTrue(storedPayload.contains(skuId.toString()), storedPayload);
        assertTrue(storedPayload.contains(tenant.id.toString()), storedPayload);

        // Same idempotency key maps to the same deterministic event_id -> no second row.
        inTenant(() -> {
            inventoryOutbox.publish(tenant.id, InventoryOutboxPublisher.VOUCHER_POSTED,
                    "VOUCHER", aggregateId, idempotencyKey, payload);
            return null;
        });
        assertEquals(1, outboxRows(InventoryOutboxPublisher.VOUCHER_POSTED).size(),
                "duplicate idempotency key must not create a second outbox row");

        // A different idempotency key creates a distinct event row.
        inTenant(() -> {
            inventoryOutbox.publish(tenant.id, InventoryOutboxPublisher.LOW_STOCK,
                    "STOCK_BALANCE", UUID.randomUUID(), "inv-low-stock-" + UUID.randomUUID(),
                    InventoryOutboxPublisher.payload(tenant.id, warehouseId, skuId));
            return null;
        });
        List<?> lowStock = outboxRows(InventoryOutboxPublisher.LOW_STOCK);
        assertEquals(1, lowStock.size());
        assertNotNull(((Object[]) lowStock.get(0))[2]);
    }

    private List<?> outboxRows(String eventType) {
        return inTenant(() -> entityManager.createNativeQuery(
                "SELECT source_module, aggregate_type, aggregate_id, status, payload::text "
                        + "FROM module_outbox_events WHERE tenant_id = ?1 AND event_type = ?2 "
                        + "ORDER BY created_at")
                .setParameter(1, tenant.id)
                .setParameter(2, eventType)
                .getResultList());
    }

    private <T> T inTenant(TenantGucTransaction.TenantAction<T> action) {
        return TenantJpaContext.withTenant(tenant.id, () -> {
            try {
                return tenantGucTransaction.execute(tenant.id, action);
            } catch (RuntimeException e) {
                throw e;
            } catch (Exception e) {
                throw new IllegalStateException(e);
            }
        });
    }
}
