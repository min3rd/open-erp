package com.vn9melody.openerp.modules.eventhub.crossplugin;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.vn9melody.openerp.modules.eventhub.grpc.CrossPluginCommandGrpcAdapter;
import com.vn9melody.openerp.modules.eventhub.grpc.CrossPluginCommandGrpcAdapter.EnqueueAck;
import com.vn9melody.openerp.modules.eventhub.grpc.CrossPluginCommandGrpcAdapter.EnqueueCommand;
import com.vn9melody.openerp.modules.eventhub.grpc.CrossPluginCommandGrpcAdapter.GrpcCaller;
import com.vn9melody.openerp.modules.eventhub.grpc.CrossPluginCommandGrpcAdapter.StatusQuery;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.transaction.Transactional;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.QuarkusTestProfile;
import io.quarkus.test.junit.TestProfile;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * TASK-631: typed gRPC adapter replaces the removed REST enqueue/status paths.
 * Runs on the real PostgreSQL outbox with a noop relay so the outbox row is
 * actually persisted and deduplicated by idempotency key (no H2, no mocks).
 */
@QuarkusTest
@TestProfile(CrossPluginCommandGrpcAdapterTest.AdapterProfile.class)
class CrossPluginCommandGrpcAdapterTest {

    @Inject
    @io.quarkus.grpc.GrpcService
    CrossPluginCommandGrpcAdapter adapter;

    @Inject
    EntityManager entityManager;

    @Inject
    ObjectMapper objectMapper;

    @BeforeEach
    @Transactional
    void setUp() {
        CrossPluginWriteTestSupport.createTargetTable(entityManager);
        CrossPluginWriteTestSupport.cleanup(entityManager);
        CrossPluginWriteTestSupport.seedRegistry(entityManager,
                CrossPluginWriteTestSupport.TARGET_ENTITY);
    }

    @Test
    @DisplayName("gRPC Enqueue is idempotent: the same metadata key reuses the original event")
    void enqueueIsIdempotent() {
        GrpcCaller caller = caller("grpc-adapter-idem");
        JsonNode record = CrossPluginWriteTestSupport.record(objectMapper);
        EnqueueCommand command = new EnqueueCommand(
                CrossPluginWriteTestSupport.TARGET_PLUGIN,
                CrossPluginWriteTestSupport.TARGET_ENTITY, record, List.of("code", "name", "note"));

        EnqueueAck first = QuarkusTransaction.requiringNew().call(() -> adapter.enqueue(caller, command));
        EnqueueAck second = QuarkusTransaction.requiringNew().call(() -> adapter.enqueue(caller, command));

        assertTrue(first.accepted());
        assertEquals(first.eventId(), second.eventId());
        assertEquals(1, QuarkusTransaction.requiringNew().call(() ->
                com.vn9melody.openerp.modules.eventhub.outbox.EventOutbox
                        .find("idempotencyKey", "grpc-adapter-idem").count()));
    }

    @Test
    @DisplayName("gRPC GetStatus returns a typed PENDING view without exposing the record")
    void statusReturnsTypedPendingView() {
        GrpcCaller caller = caller("grpc-adapter-status");
        EnqueueAck ack = QuarkusTransaction.requiringNew().call(() -> adapter.enqueue(caller,
                new EnqueueCommand(CrossPluginWriteTestSupport.TARGET_PLUGIN,
                        CrossPluginWriteTestSupport.TARGET_ENTITY,
                        CrossPluginWriteTestSupport.record(objectMapper), List.of("code"))));
        assertNotNull(ack.eventId());

        var views = QuarkusTransaction.requiringNew().call(() ->
                adapter.getStatus(caller, new StatusQuery(List.of("grpc-adapter-status"))));
        assertEquals(1, views.size());
        assertEquals("PENDING", views.get(0).status());
        assertEquals("grpc-adapter-status", views.get(0).idempotencyKey());
        assertTrue(views.get(0).errorCode() == null || views.get(0).errorCode().isBlank());
    }

    private GrpcCaller caller(String idempotencyKey) {
        return new GrpcCaller(CrossPluginWriteTestSupport.TENANT_A,
                CrossPluginWriteTestSupport.PRODUCER_PLUGIN, "trace-" + UUID.randomUUID(),
                idempotencyKey, false, "test");
    }

    public static class AdapterProfile implements QuarkusTestProfile {
        @Override
        public Map<String, String> getConfigOverrides() {
            return Map.of(
                    "openerp.outbox.enabled", "true",
                    "openerp.outbox.transport", "noop",
                    "openerp.outbox.relay-interval-seconds", "3600",
                    "openerp.cross-plugin-write.retry.enabled", "false",
                    "openerp.cross-plugin-write.kafka-consumer.enabled", "false",
                    "openerp.crossplugin.grpc-data-plane-enabled", "true");
        }
    }
}
