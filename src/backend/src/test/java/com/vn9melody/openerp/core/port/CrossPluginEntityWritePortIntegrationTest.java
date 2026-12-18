package com.vn9melody.openerp.core.port;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vn9melody.openerp.core.module.TenantModuleService;
import com.vn9melody.openerp.core.security.TenantGucTransaction;
import com.vn9melody.openerp.core.tenancy.TenantJpaContext;
import com.vn9melody.openerp.modules.iam.model.Tenant;
import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import com.vn9melody.openerp.plugin.sdk.port.EntityWritePort;
import com.vn9melody.openerp.plugin.sdk.runtime.TenantContext;
import com.vn9melody.openerp.support.S2IamFixtures;
import com.vn9melody.openerp.support.S2IamTestProfile;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.TestProfile;
import jakarta.enterprise.inject.Instance;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Sprint 22 / W10 gap coverage for W5 (TASK-692 §3.2): catalog and employee
 * {@code EntityWritePort} implementations keep the compiled producer/entity
 * allowlist, reject unknown fields/producers, and enforce inbox idempotency by
 * {@code event_id} / {@code idempotency_key} without any service token.
 */
@QuarkusTest
@TestProfile(S2IamTestProfile.class)
class CrossPluginEntityWritePortIntegrationTest {

    @Inject
    Instance<EntityWritePort> ports;

    @Inject
    TenantContext tenantContext;

    @Inject
    TenantGucTransaction tenantGucTransaction;

    @Inject
    TenantModuleService tenantModuleService;

    @Inject
    EntityManager entityManager;

    private Tenant tenant;
    private String suffix;

    @BeforeEach
    void setUp() {
        suffix = UUID.randomUUID().toString().substring(0, 8);
        tenant = S2IamFixtures.createTenantTx("w10-xwrite-" + suffix);
        tenantModuleService.enableDefaults(tenant.id);
    }

    @AfterEach
    void cleanUp() {
        QuarkusTransaction.requiringNew().run(S2IamFixtures::cleanup);
    }

    @Test
    @DisplayName("catalog EntityWritePort: allowlist, inbox idempotency, module gate and rejection codes")
    void catalogEntityWritePortAllowlistAndIdempotency() {
        EntityWritePort catalog = portFor("catalog");
        UUID typeId = UUID.randomUUID();
        String code = "S22-ITEM-" + suffix;
        String itemName = "S22 Catalog Item " + suffix;
        inTenant(() -> entityManager.createNativeQuery(
                "INSERT INTO catalog_types (id, tenant_id, code, name_key, hierarchy_mode, status) "
                        + "VALUES (?1, ?2, ?3, ?4, 'FLAT', 'ACTIVE')")
                .setParameter(1, typeId)
                .setParameter(2, tenant.id)
                .setParameter(3, "S22_TYPE_" + suffix)
                .setParameter(4, "S22_TYPE_NAME")
                .executeUpdate());

        UUID eventId = UUID.randomUUID();
        String idempotencyKey = "catalog-apply-" + suffix;
        Map<String, Object> record = new LinkedHashMap<>();
        record.put("type_id", typeId.toString());
        record.put("code", code);
        record.put("name", itemName);
        record.put("version", 1);

        EntityWritePort.Outcome first = inTenant(() -> catalog.apply(
                "form", "CatalogItem", eventId, idempotencyKey, record));
        assertNotNull(first.aggregateId());
        assertFalse(first.duplicate(), "first apply must not be reported as duplicate");

        EntityWritePort.Outcome second = inTenant(() -> catalog.apply(
                "form", "CatalogItem", eventId, idempotencyKey, record));
        assertTrue(second.duplicate(), "same event_id/idempotency_key must be an idempotent no-op");
        assertEquals(first.aggregateId(), second.aggregateId());

        assertEquals("APPLIED", inTenant(() -> catalog.status(eventId)));

        List<?> items = inTenant(() -> entityManager.createNativeQuery(
                "SELECT id, name, tenant_id FROM catalog_items WHERE tenant_id = ?1 AND code = ?2")
                .setParameter(1, tenant.id)
                .setParameter(2, code)
                .getResultList());
        assertEquals(1, items.size(), "idempotent apply must insert exactly one catalog item");
        Object[] item = (Object[]) items.get(0);
        assertEquals(UUID.fromString(first.aggregateId()), item[0]);
        assertEquals(itemName, item[1]);
        assertEquals(tenant.id, item[2]);
        assertEquals(1L, inTenant(() -> ((Number) entityManager.createNativeQuery(
                "SELECT count(*) FROM plg_catalog_cross_plugin_inbox "
                        + "WHERE tenant_id = ?1 AND event_id = ?2")
                .setParameter(1, tenant.id)
                .setParameter(2, eventId)
                .getSingleResult()).longValue()));

        ApiException unknownProducer = inTenant(() -> capture(() -> catalog.apply(
                "employee", "CatalogItem", UUID.randomUUID(), "bad-producer-" + suffix, record)));
        assertEquals(403, unknownProducer.getStatusCode());
        assertEquals("CROSS_PLUGIN_WRITE_TARGET_PRODUCER_FORBIDDEN", unknownProducer.getCode());

        Map<String, Object> extraField = new LinkedHashMap<>(record);
        extraField.put("not_allowed_field", "x");
        ApiException fieldForbidden = inTenant(() -> capture(() -> catalog.apply(
                "form", "CatalogItem", UUID.randomUUID(), "bad-field-" + suffix, extraField)));
        assertEquals(403, fieldForbidden.getStatusCode());
        assertEquals("CROSS_PLUGIN_WRITE_TARGET_FIELD_FORBIDDEN", fieldForbidden.getCode());

        ApiException unknownEntity = inTenant(() -> capture(() -> catalog.apply(
                "form", "UnknownEntity", UUID.randomUUID(), "bad-entity-" + suffix, record)));
        assertEquals(403, unknownEntity.getStatusCode());
        assertEquals("CROSS_PLUGIN_WRITE_TARGET_ENTITY_FORBIDDEN", unknownEntity.getCode());

        // Tenant module disabled -> fail-closed 403 MODULE_DISABLED_FOR_TENANT.
        inTenant(() -> entityManager.createNativeQuery(
                "UPDATE tenant_modules SET status = 'INACTIVE' WHERE tenant_id = ?1 AND module_key = 'catalog'")
                .setParameter(1, tenant.id)
                .executeUpdate());
        try {
            ApiException disabled = inTenant(() -> capture(() -> catalog.apply(
                    "form", "CatalogItem", UUID.randomUUID(), "disabled-" + suffix, record)));
            assertEquals(403, disabled.getStatusCode());
            assertEquals("MODULE_DISABLED_FOR_TENANT", disabled.getCode());
        } finally {
            inTenant(() -> entityManager.createNativeQuery(
                    "UPDATE tenant_modules SET status = 'ACTIVE' WHERE tenant_id = ?1 AND module_key = 'catalog'")
                    .setParameter(1, tenant.id)
                    .executeUpdate());
        }
    }

    @Test
    @DisplayName("employee EntityWritePort: allowlist, inbox idempotency and rejection codes")
    void employeeEntityWritePortAllowlistAndIdempotency() {
        EntityWritePort employee = portFor("employee");
        String employeeCode = "S22-EMP-" + suffix;
        String fullName = "S22 Employee " + suffix;
        UUID eventId = UUID.randomUUID();
        String idempotencyKey = "employee-apply-" + suffix;
        Map<String, Object> record = new LinkedHashMap<>();
        record.put("employee_code", employeeCode);
        record.put("full_name", fullName);

        EntityWritePort.Outcome first = inTenant(() -> employee.apply(
                "form", "Employee", eventId, idempotencyKey, record));
        assertNotNull(first.aggregateId());
        assertFalse(first.duplicate());

        EntityWritePort.Outcome second = inTenant(() -> employee.apply(
                "form", "Employee", eventId, idempotencyKey, record));
        assertTrue(second.duplicate());
        assertEquals(first.aggregateId(), second.aggregateId());
        assertEquals("APPLIED", inTenant(() -> employee.status(eventId)));

        List<?> profiles = inTenant(() -> entityManager.createNativeQuery(
                "SELECT id, full_name, tenant_id FROM plg_employee_profiles "
                        + "WHERE tenant_id = ?1 AND employee_code = ?2")
                .setParameter(1, tenant.id)
                .setParameter(2, employeeCode)
                .getResultList());
        assertEquals(1, profiles.size(), "idempotent apply must insert exactly one employee profile");
        Object[] profile = (Object[]) profiles.get(0);
        assertEquals(UUID.fromString(first.aggregateId()), profile[0]);
        assertEquals(fullName, profile[1]);
        assertEquals(tenant.id, profile[2]);
        assertEquals(1L, inTenant(() -> ((Number) entityManager.createNativeQuery(
                "SELECT count(*) FROM plg_employee_cross_plugin_inbox "
                        + "WHERE tenant_id = ?1 AND event_id = ?2")
                .setParameter(1, tenant.id)
                .setParameter(2, eventId)
                .getSingleResult()).longValue()));

        ApiException unknownProducer = inTenant(() -> capture(() -> employee.apply(
                "catalog", "Employee", UUID.randomUUID(), "bad-producer-" + suffix, record)));
        assertEquals(403, unknownProducer.getStatusCode());
        assertEquals("CROSS_PLUGIN_WRITE_TARGET_PRODUCER_FORBIDDEN", unknownProducer.getCode());

        Map<String, Object> extraField = new LinkedHashMap<>(record);
        extraField.put("not_allowed_field", "x");
        ApiException fieldForbidden = inTenant(() -> capture(() -> employee.apply(
                "form", "Employee", UUID.randomUUID(), "bad-field-" + suffix, extraField)));
        assertEquals(403, fieldForbidden.getStatusCode());
        assertEquals("CROSS_PLUGIN_WRITE_TARGET_FIELD_FORBIDDEN", fieldForbidden.getCode());

        ApiException unknownEntity = inTenant(() -> capture(() -> employee.apply(
                "form", "UnknownEntity", UUID.randomUUID(), "bad-entity-" + suffix, record)));
        assertEquals(403, unknownEntity.getStatusCode());
        assertEquals("CROSS_PLUGIN_WRITE_TARGET_ENTITY_FORBIDDEN", unknownEntity.getCode());
    }

    private EntityWritePort portFor(String moduleKey) {
        return ports.stream()
                .filter(port -> moduleKey.equals(port.moduleKey()))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("No EntityWritePort for " + moduleKey));
    }

    private static ApiException capture(ThrowingOperation operation) {
        try {
            operation.run();
            return null;
        } catch (ApiException e) {
            return e;
        }
    }

    @FunctionalInterface
    private interface ThrowingOperation {
        void run();
    }

    private <T> T inTenant(TenantGucTransaction.TenantAction<T> action) {
        return TenantJpaContext.withTenant(tenant.id, () -> {
            tenantContext.set(tenant.id, null, Set.of(), Set.of(), Set.of(), Set.of(), false);
            tenantContext.setPublic(false);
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

