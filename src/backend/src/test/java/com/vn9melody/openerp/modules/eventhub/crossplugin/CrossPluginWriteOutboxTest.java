package com.vn9melody.openerp.modules.eventhub.crossplugin;

import static com.vn9melody.openerp.modules.eventhub.crossplugin.CrossPluginWriteTestSupport.PRODUCER_PLUGIN;
import static com.vn9melody.openerp.modules.eventhub.crossplugin.CrossPluginWriteTestSupport.TARGET_ENTITY;
import static com.vn9melody.openerp.modules.eventhub.crossplugin.CrossPluginWriteTestSupport.TARGET_ENTITY_ALT;
import static com.vn9melody.openerp.modules.eventhub.crossplugin.CrossPluginWriteTestSupport.TARGET_PLUGIN;
import static com.vn9melody.openerp.modules.eventhub.crossplugin.CrossPluginWriteTestSupport.TENANT_A;
import static com.vn9melody.openerp.modules.eventhub.crossplugin.CrossPluginWriteTestSupport.TENANT_B;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vn9melody.openerp.core.api.ApiException;
import com.vn9melody.openerp.core.security.TenantGucSupport;
import com.vn9melody.openerp.modules.eventhub.outbox.EventOutbox;
import io.agroal.api.AgroalDataSource;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.QuarkusTestProfile;
import io.quarkus.test.junit.TestProfile;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.transaction.Transactional;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * TASK-610 producer on real PostgreSQL: the event row shares the business
 * transaction, duplicate keys are idempotent, target validation is fail-closed
 * and tenant A cannot observe tenant B's outbox rows.
 */
@QuarkusTest
@TestProfile(CrossPluginWriteOutboxTest.OutboxProfile.class)
class CrossPluginWriteOutboxTest {

    @Inject
    CrossPluginWriteService writeService;

    @Inject
    EntityManager entityManager;

    @Inject
    ObjectMapper objectMapper;

    @Inject
    AgroalDataSource dataSource;

    @BeforeEach
    @Transactional
    void setUp() {
        CrossPluginWriteTestSupport.createTargetTable(entityManager);
        CrossPluginWriteTestSupport.cleanup(entityManager);
        CrossPluginWriteTestSupport.seedRegistry(entityManager, TARGET_ENTITY);
        CrossPluginWriteTestSupport.seedRegistry(entityManager, TARGET_ENTITY_ALT);
    }

    @Test
    @DisplayName("form request writes one PENDING outbox row in the business transaction")
    void requestWritesOutboxEventInBusinessTransaction() {
        String key = "request-" + UUID.randomUUID();
        CrossPluginWriteService.Accepted accepted = QuarkusTransaction.requiringNew().call(() ->
                writeService.request(TENANT_A, PRODUCER_PLUGIN, TARGET_PLUGIN, TARGET_ENTITY,
                        CrossPluginWriteTestSupport.record(objectMapper), key));

        assertTrue(accepted.created());
        assertNotNull(accepted.eventId());
        EventOutbox event = QuarkusTransaction.requiringNew().call(() ->
                EventOutbox.findById(accepted.eventId()));
        assertEquals("form.entity.write.requested", event.eventType);
        assertEquals(TENANT_A, event.tenantId);
        assertEquals(EventOutbox.STATUS_PENDING, event.status);
        assertEquals(key, event.idempotencyKey);
        CrossPluginWriteEvent.Request payload = CrossPluginWriteEvent
                .parseRequest(objectMapper, event.payload).orElseThrow();
        assertEquals(TENANT_A, payload.tenantId());
        assertEquals(PRODUCER_PLUGIN, payload.producer());
        assertEquals(TARGET_PLUGIN, payload.targetPlugin());
        assertEquals(TARGET_ENTITY, payload.targetEntity());
        assertEquals(key, payload.idempotencyKey());

        long audited = QuarkusTransaction.requiringNew().call(() ->
                com.vn9melody.openerp.modules.plugin.model.PluginOperationLog.count(
                        "operationId = ?1 and operation = ?2 and step = ?3",
                        accepted.eventId(), CrossPluginWriteService.OPERATION,
                        CrossPluginWriteService.STEP_REQUEST_ACCEPTED));
        assertEquals(1, audited, "Producer must append an audit row");
    }

    @Test
    @DisplayName("business rollback removes the outbox row with the form response")
    void rollbackLeavesNoOutboxEvent() {
        assertThrows(IllegalStateException.class, () ->
                QuarkusTransaction.requiringNew().run(() -> {
                    writeService.request(TENANT_A, PRODUCER_PLUGIN, TARGET_PLUGIN, TARGET_ENTITY,
                            CrossPluginWriteTestSupport.record(objectMapper), "rollback-" + UUID.randomUUID());
                    throw new IllegalStateException("business rollback");
                }));

        assertEquals(0L, countOutbox());
    }

    @Test
    @DisplayName("duplicate idempotency key returns the original event, not a second row")
    void duplicateIdempotencyReturnsOriginal() {
        String key = "duplicate-" + UUID.randomUUID();
        CrossPluginWriteService.Accepted first = QuarkusTransaction.requiringNew().call(() ->
                writeService.request(TENANT_A, PRODUCER_PLUGIN, TARGET_PLUGIN, TARGET_ENTITY,
                        CrossPluginWriteTestSupport.record(objectMapper), key));
        CrossPluginWriteService.Accepted second = QuarkusTransaction.requiringNew().call(() ->
                writeService.request(TENANT_A, PRODUCER_PLUGIN, TARGET_PLUGIN, TARGET_ENTITY,
                        CrossPluginWriteTestSupport.record(objectMapper), key));

        assertTrue(first.created());
        assertFalse(second.created());
        assertEquals(first.eventId(), second.eventId());
        assertEquals(1L, countOutbox());
    }

    @Test
    @DisplayName("reusing an idempotency key for a different target is rejected")
    void idempotencyConflictRejected() {
        String key = "conflict-" + UUID.randomUUID();
        QuarkusTransaction.requiringNew().run(() ->
                writeService.request(TENANT_A, PRODUCER_PLUGIN, TARGET_PLUGIN, TARGET_ENTITY,
                        CrossPluginWriteTestSupport.record(objectMapper), key));

        ApiException failure = assertThrows(ApiException.class, () ->
                QuarkusTransaction.requiringNew().run(() ->
                        writeService.request(TENANT_A, PRODUCER_PLUGIN, TARGET_PLUGIN, TARGET_ENTITY_ALT,
                                CrossPluginWriteTestSupport.record(objectMapper), key)));
        assertEquals(409, failure.getStatusCode());
        assertEquals(CrossPluginWriteCode.CROSS_PLUGIN_WRITE_IDEMPOTENCY_CONFLICT, failure.getCode());
    }

    @Test
    @DisplayName("unregistered target entity fails closed with a typed code")
    void unknownTargetRejected() {
        ApiException failure = assertThrows(ApiException.class, () ->
                QuarkusTransaction.requiringNew().run(() ->
                        writeService.request(TENANT_A, PRODUCER_PLUGIN, TARGET_PLUGIN, "MissingEntity",
                                CrossPluginWriteTestSupport.record(objectMapper), "unknown-" + UUID.randomUUID())));
        assertEquals(404, failure.getStatusCode());
        assertEquals(CrossPluginWriteCode.CROSS_PLUGIN_WRITE_TARGET_NOT_FOUND, failure.getCode());
        assertEquals(0L, countOutbox());
    }

    @Test
    @DisplayName("writing to the producer's own plugin requires direct DB, not an event")
    void samePluginRejected() {
        ApiException failure = assertThrows(ApiException.class, () ->
                QuarkusTransaction.requiringNew().run(() ->
                        writeService.request(TENANT_A, TARGET_PLUGIN, TARGET_PLUGIN, TARGET_ENTITY,
                                CrossPluginWriteTestSupport.record(objectMapper), "same-" + UUID.randomUUID())));
        assertEquals(400, failure.getStatusCode());
        assertEquals(CrossPluginWriteCode.CROSS_PLUGIN_WRITE_SAME_PLUGIN, failure.getCode());
    }

    @Test
    @DisplayName("tenant A cannot read tenant B outbox rows through the runtime role")
    void tenantIsolationOnOutbox() throws Exception {
        QuarkusTransaction.requiringNew().run(() ->
                writeService.request(TENANT_A, PRODUCER_PLUGIN, TARGET_PLUGIN, TARGET_ENTITY,
                        CrossPluginWriteTestSupport.record(objectMapper), "iso-a-" + UUID.randomUUID()));
        QuarkusTransaction.requiringNew().run(() ->
                writeService.request(TENANT_B, PRODUCER_PLUGIN, TARGET_PLUGIN, TARGET_ENTITY,
                        CrossPluginWriteTestSupport.record(objectMapper), "iso-b-" + UUID.randomUUID()));

        assertEquals(1L, countVisibleAsTenant(TENANT_A, TENANT_A));
        assertEquals(0L, countVisibleAsTenant(TENANT_A, TENANT_B));
        assertEquals(1L, countVisibleAsTenant(TENANT_B, TENANT_B));
        assertEquals(2L, QuarkusTransaction.requiringNew().call(() -> EventOutbox.count()));
    }

    private long countOutbox() {
        return QuarkusTransaction.requiringNew().call(() -> EventOutbox.count());
    }

    private long countVisibleAsTenant(UUID sessionTenant, UUID rowTenant) throws Exception {
        try (Connection connection = dataSource.getConnection()) {
            connection.setAutoCommit(false);
            try {
                TenantGucSupport.applyRole(connection, "openerp_app");
                TenantGucSupport.applyTenant(connection, sessionTenant);
                try (Statement statement = connection.createStatement();
                     ResultSet result = statement.executeQuery(
                             "SELECT count(*) FROM event_outbox WHERE tenant_id = '" + rowTenant + "'")) {
                    assertTrue(result.next());
                    long count = result.getLong(1);
                    connection.commit();
                    return count;
                }
            } catch (Exception e) {
                connection.rollback();
                throw e;
            }
        }
    }

    public static class OutboxProfile implements QuarkusTestProfile {
        @Override
        public Map<String, String> getConfigOverrides() {
            return Map.of(
                    "openerp.outbox.enabled", "true",
                    "openerp.outbox.transport", "noop",
                    "openerp.outbox.relay-interval-seconds", "3600",
                    "openerp.cross-plugin-write.retry.enabled", "false",
                    "openerp.cross-plugin-write.kafka-consumer.enabled", "false");
        }
    }
}
