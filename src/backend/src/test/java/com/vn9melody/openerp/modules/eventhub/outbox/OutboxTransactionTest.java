package com.vn9melody.openerp.modules.eventhub.outbox;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import io.opentelemetry.api.trace.Span;
import io.opentelemetry.api.trace.SpanContext;
import io.opentelemetry.api.trace.TraceFlags;
import io.opentelemetry.api.trace.TraceState;
import io.opentelemetry.context.Scope;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.transaction.Transactional;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** AC-S19-13: outbox rows share the business transaction (real PostgreSQL). */
@QuarkusTest
class OutboxTransactionTest {

    private static final UUID TENANT_A = UUID.fromString("aaaaaaaa-1111-4111-8111-111111111111");
    private static final UUID TENANT_B = UUID.fromString("bbbbbbbb-2222-4222-8222-222222222222");

    @Inject
    OutboxService outboxService;

    @Inject
    EntityManager entityManager;

    @BeforeEach
    @Transactional
    void cleanup() {
        entityManager.createNativeQuery("DELETE FROM event_consumer_checkpoint").executeUpdate();
        entityManager.createNativeQuery("DELETE FROM event_outbox").executeUpdate();
    }

    @Test
    void rollbackLeavesNoOutboxEvent() {
        assertThrows(IllegalStateException.class, () ->
                QuarkusTransaction.requiringNew().run(() -> {
                    outboxService.enqueue(TENANT_A, OutboxEventType.EMAIL_VERIFICATION_OTP, "user",
                            "u-1", Map.of("email", "a@example.com"), "rollback-key");
                    throw new IllegalStateException("business rollback");
                }));

        assertEquals(0L, count());
    }

    @Test
    void commitWritesExactlyOneOutboxEvent() {
        UUID id = QuarkusTransaction.requiringNew().call(() ->
                outboxService.enqueue(TENANT_A, OutboxEventType.EMAIL_VERIFICATION_OTP, "user",
                        "u-1", Map.of("email", "a@example.com"), "commit-key"));

        assertNotNull(id);
        assertEquals(1L, count());
        EventOutbox event = QuarkusTransaction.requiringNew().call(() -> EventOutbox.findById(id));
        assertEquals(EventOutbox.STATUS_PENDING, event.status);
        assertEquals("email.otp", event.eventType);
        assertEquals(TENANT_A, event.tenantId);
    }

    @Test
    void duplicateIdempotencyKeyDoesNotCreateSecondEvent() {
        QuarkusTransaction.requiringNew().run(() ->
                outboxService.enqueue(TENANT_A, OutboxEventType.EMAIL_PASSWORD_RESET, "user",
                        "u-1", Map.of("email", "a@example.com"), "duplicate-key"));
        QuarkusTransaction.requiringNew().run(() ->
                outboxService.enqueue(TENANT_A, OutboxEventType.EMAIL_PASSWORD_RESET, "user",
                        "u-1", Map.of("email", "a@example.com"), "duplicate-key"));

        assertEquals(1L, count());
    }

    @Test
    void tenantOwnedEventsRemainSeparated() {
        QuarkusTransaction.requiringNew().run(() ->
                outboxService.enqueue(TENANT_A, OutboxEventType.PLUGIN_DATA_CHANGED, "plugin",
                        "catalog", Map.of("tenant", "A"), "tenant-a-key"));
        QuarkusTransaction.requiringNew().run(() ->
                outboxService.enqueue(TENANT_B, OutboxEventType.PLUGIN_DATA_CHANGED, "plugin",
                        "catalog", Map.of("tenant", "B"), "tenant-b-key"));

        assertEquals(1L, QuarkusTransaction.requiringNew().call(() ->
                EventOutbox.count("tenantId", TENANT_A)));
        assertEquals(1L, QuarkusTransaction.requiringNew().call(() ->
                EventOutbox.count("tenantId", TENANT_B)));
    }

    @Test
    void recordsTraceIdFromTheCurrentSpan() {
        SpanContext spanContext = SpanContext.create(
                "0af7651916cd43dd8448eb211c80319c", "b7ad6b7169203331",
                TraceFlags.getSampled(), TraceState.getDefault());
        Span span = Span.wrap(spanContext);
        try (Scope ignored = span.makeCurrent()) {
            UUID id = QuarkusTransaction.requiringNew().call(() ->
                    outboxService.enqueue(TENANT_A, OutboxEventType.PLUGIN_DATA_CHANGED, "plugin",
                            "catalog", Map.of("x", "y"), "trace-key"));
            EventOutbox event = QuarkusTransaction.requiringNew().call(() -> EventOutbox.findById(id));
            assertEquals("0af7651916cd43dd8448eb211c80319c", event.traceId);
        }
    }

    private long count() {
        // Use a lambda, not a method reference: a reference to the inherited
        // static method binds to PanacheEntityBase and bypasses Panache enhancement.
        return QuarkusTransaction.requiringNew().call(() -> EventOutbox.count());
    }
}
