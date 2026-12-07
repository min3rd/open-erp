package com.vn9melody.openerp.modules.eventhub.outbox;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.InjectMock;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.QuarkusTestProfile;
import io.quarkus.test.junit.TestProfile;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.transaction.Transactional;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import com.vn9melody.openerp.modules.iam.service.EmailNotificationService;

/**
 * AC-S19-15: with the outbox relay enabled (noop transport for local CI), the
 * verification OTP email is sent exactly once after the business commit.
 */
@QuarkusTest
@TestProfile(OutboxRelayNoopTest.NoopProfile.class)
class OutboxRelayNoopTest {

    @Inject
    OutboxService outboxService;

    @Inject
    OutboxRelayService relayService;

    @Inject
    EntityManager entityManager;

    @InjectMock
    EmailNotificationService emailNotificationService;

    @BeforeEach
    @Transactional
    void cleanup() {
        entityManager.createNativeQuery("DELETE FROM event_consumer_checkpoint").executeUpdate();
        entityManager.createNativeQuery("DELETE FROM event_outbox").executeUpdate();
    }

    @Test
    void relayPublishesAndSendsOtpOnce() {
        UUID id = QuarkusTransaction.requiringNew().call(() ->
                outboxService.enqueue(null, OutboxEventType.EMAIL_VERIFICATION_OTP, "user",
                        "user-1", Map.of("user_id", userOne().toString(), "email", "otp@example.com"),
                        "otp-key"));

        int published = QuarkusTransaction.requiringNew().call(() -> relayService.relayBatch());

        assertEquals(1, published);
        EventOutbox event = QuarkusTransaction.requiringNew().call(() -> EventOutbox.findById(id));
        assertEquals(EventOutbox.STATUS_PUBLISHED, event.status);
        assertEquals(1, event.attempts);
        verify(emailNotificationService, times(1))
                .sendVerificationOtp(eq("otp@example.com"), anyString());

        // A second pass must not send a duplicate email.
        QuarkusTransaction.requiringNew().call(() -> relayService.relayBatch());
        verify(emailNotificationService, times(1))
                .sendVerificationOtp(eq("otp@example.com"), anyString());
    }

    @Test
    void welcomeEmailIsDispatchedFromOutbox() {
        QuarkusTransaction.requiringNew().run(() ->
                outboxService.enqueue(UUID.randomUUID(), OutboxEventType.EMAIL_BUSINESS_WELCOME,
                        "tenant", "tenant-1",
                        Map.of("email", "welcome@example.com", "tenant_name", "Demo",
                                "tenant_slug", "demo"),
                        "welcome-key"));

        QuarkusTransaction.requiringNew().call(() -> relayService.relayBatch());

        verify(emailNotificationService, times(1))
                .sendBusinessWelcomeEmail("welcome@example.com", "Demo", "demo");
    }

    private static UUID userOne() {
        return UUID.fromString("aaaaaaaa-3333-4333-8333-333333333333");
    }

    public static class NoopProfile implements QuarkusTestProfile {
        @Override
        public Map<String, String> getConfigOverrides() {
            return Map.of(
                    "openerp.outbox.enabled", "true",
                    "openerp.outbox.transport", "noop",
                    "openerp.outbox.relay-interval-seconds", "3600");
        }
    }
}
