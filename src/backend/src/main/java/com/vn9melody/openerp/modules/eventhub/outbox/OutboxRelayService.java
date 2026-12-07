package com.vn9melody.openerp.modules.eventhub.outbox;

import com.vn9melody.openerp.core.security.TenantGucSupport;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.transaction.Transactional;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

/**
 * Claims due outbox rows with {@code FOR UPDATE SKIP LOCKED} and publishes them
 * to Kafka. Failed rows get exponential backoff; after the configured attempts
 * they move to the DLQ topic and are marked {@code DLQ} for replay tooling.
 *
 * <p>BUG-301: every pass runs as the dedicated {@code openerp_outbox_relay}
 * role (transaction-local {@code SET LOCAL ROLE}). That role only has
 * SELECT/UPDATE on {@code event_outbox}; tenant roles cannot assume it. If the
 * role cannot be assumed the relay fails closed instead of scanning the whole
 * table with the owner/superuser session.</p>
 */
@ApplicationScoped
public class OutboxRelayService {

    private static final Logger LOG = Logger.getLogger(OutboxRelayService.class);

    /** Event plus the Kafka producer traceparent that links publish -> consume. */
    private record EmailDelivery(EventOutbox event, String traceparent) {}

    @Inject
    EntityManager entityManager;

    @Inject
    OutboxPublisher publisher;

    @Inject
    OutboxEmailDispatcher emailDispatcher;

    @Inject
    MeterRegistry meterRegistry;

    @ConfigProperty(name = "openerp.outbox.enabled", defaultValue = "false")
    boolean enabled;

    @ConfigProperty(name = "openerp.outbox.relay-role", defaultValue = "openerp_outbox_relay")
    String relayRole;

    @ConfigProperty(name = "openerp.outbox.batch-size", defaultValue = "50")
    int batchSize;

    @ConfigProperty(name = "openerp.outbox.max-attempts", defaultValue = "8")
    int maxAttempts;

    @ConfigProperty(name = "openerp.outbox.base-backoff-seconds", defaultValue = "5")
    long baseBackoffSeconds;

    @ConfigProperty(name = "openerp.outbox.max-backoff-seconds", defaultValue = "300")
    long maxBackoffSeconds;

    private final AtomicLong backlog = new AtomicLong();
    private Counter publishedCounter;
    private Counter retryCounter;
    private Counter dlqCounter;

    @PostConstruct
    void registerMetrics() {
        Gauge.builder("openerp.outbox.backlog", backlog, AtomicLong::get)
            .description("PENDING outbox rows after the last relay pass")
            .register(meterRegistry);
        publishedCounter = Counter.builder("openerp.outbox.published")
            .description("Outbox events published to the Kafka topic")
            .register(meterRegistry);
        retryCounter = Counter.builder("openerp.outbox.retry")
            .description("Outbox publish attempts scheduled for retry")
            .register(meterRegistry);
        dlqCounter = Counter.builder("openerp.outbox.dlq")
            .description("Outbox events moved to the DLQ")
            .register(meterRegistry);
    }

    @Transactional
    public int relayBatch() {
        if (!enabled) {
            return 0;
        }
        if (!assumeRelayRole()) {
            return 0;
        }
        @SuppressWarnings("unchecked")
        List<EventOutbox> events = entityManager.createNativeQuery("""
                        SELECT * FROM event_outbox
                         WHERE status = 'PENDING' AND next_attempt_at <= now()
                         ORDER BY created_at
                         FOR UPDATE SKIP LOCKED
                        """, EventOutbox.class)
                .setMaxResults(Math.max(1, batchSize))
                .getResultList();
        if (events.isEmpty()) {
            return 0;
        }
        int published = 0;
        List<EmailDelivery> emailEvents = new ArrayList<>();
        for (EventOutbox event : events) {
            OutboxPublisher.Outcome outcome = publisher.publish(event);
            event.attempts++;
            if (outcome.success()) {
                event.status = EventOutbox.STATUS_PUBLISHED;
                event.publishedAt = OffsetDateTime.now();
                event.lastError = null;
                published++;
                publishedCounter.increment();
                emailEvents.add(new EmailDelivery(event, outcome.traceparent()));
            } else {
                event.lastError = truncate(outcome.error());
                if (event.attempts >= maxAttempts) {
                    moveToDlq(event, outcome.error());
                } else {
                    event.nextAttemptAt = OffsetDateTime.now().plusSeconds(backoff(event.attempts));
                    retryCounter.increment();
                    LOG.warnf("Outbox retry scheduled id=%s type=%s attempts=%d next=%s error=%s",
                            event.id, event.eventType, event.attempts, event.nextAttemptAt, event.lastError);
                }
            }
        }

        // Persist outbox status/attempt changes while still acting as the
        // least-privilege relay role.
        entityManager.flush();
        long pending = EventOutbox.count("status", EventOutbox.STATUS_PENDING);
        backlog.set(pending);
        LOG.debugf("Outbox relay pass: claimed=%d published=%d pending=%d",
                events.size(), published, pending);

        // The email dispatcher records consumer checkpoints in
        // event_consumer_checkpoint, which is outside the relay role's grants.
        // Drop back to the session user for that post-publish side effect; the
        // outbox itself was already flushed under the relay role above.
        resetRole();
        for (EmailDelivery delivery : emailEvents) {
            emailDispatcher.dispatch(delivery.event(), delivery.traceparent());
        }
        return published;
    }

    private boolean assumeRelayRole() {
        if (!TenantGucSupport.isValidRoleIdentifier(relayRole)) {
            LOG.errorf("Outbox relay fail-closed: configured relay role '%s' is not a safe SQL identifier", relayRole);
            return false;
        }
        try {
            entityManager.createNativeQuery("SET LOCAL ROLE \"" + relayRole + "\"").executeUpdate();
            return true;
        } catch (RuntimeException e) {
            LOG.errorf("Outbox relay fail-closed: cannot assume role %s, refusing to scan the outbox as the "
                    + "session superuser/owner: %s", relayRole, e.getMessage());
            return false;
        }
    }

    private void resetRole() {
        try {
            entityManager.createNativeQuery("RESET ROLE").executeUpdate();
        } catch (RuntimeException e) {
            // RESET ROLE cannot strengthen privileges; if it fails the
            // transaction rolls back with the relay role still scoped to it.
            LOG.warnf("Outbox relay could not reset role after flush: %s", e.getMessage());
        }
    }

    private void moveToDlq(EventOutbox event, String reason) {
        event.status = EventOutbox.STATUS_DLQ;
        dlqCounter.increment();
        OutboxPublisher.Outcome dlq = publisher.publishDlq(event, reason);
        if (!dlq.success()) {
            event.lastError = truncate("DLQ publish failed: " + dlq.error()
                    + "; original: " + reason);
        }
        LOG.errorf("Outbox event moved to DLQ id=%s type=%s tenant=%s attempts=%d error=%s",
                event.id, event.eventType, event.tenantId, event.attempts, event.lastError);
    }

    private long backoff(int attempts) {
        long multiplier = 1L << Math.min(Math.max(attempts - 1, 0), 10);
        return Math.min(maxBackoffSeconds, baseBackoffSeconds * multiplier);
    }

    private static String truncate(String value) {
        if (value == null) {
            return null;
        }
        return value.length() > 2000 ? value.substring(0, 2000) : value;
    }
}
