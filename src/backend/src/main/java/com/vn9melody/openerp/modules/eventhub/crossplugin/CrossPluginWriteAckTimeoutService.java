package com.vn9melody.openerp.modules.eventhub.crossplugin;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vn9melody.openerp.core.api.ApiException;
import com.vn9melody.openerp.core.security.TenantGucSupport;
import com.vn9melody.openerp.core.tenancy.TenantJpaContext;
import com.vn9melody.openerp.modules.eventhub.outbox.EventOutbox;
import com.vn9melody.openerp.modules.eventhub.outbox.OutboxEventType;
import com.vn9melody.openerp.modules.plugin.model.PluginOperationLog;
import com.vn9melody.openerp.modules.plugin.repository.PluginOperationLogRepository;
import io.micrometer.core.instrument.MeterRegistry;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.runtime.StartupEvent;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

/**
 * Settles cross-plugin write requests that received no acknowledgement within
 * {@code openerp.cross-plugin-write.ack-timeout-seconds} (DES-ARCH 0.9 §16.5).
 *
 * <p>Scanning is platform-wide by design (requests belong to many tenants), so
 * the candidate query runs in the platform context under the least-privilege
 * relay role. Each request is then settled in its own tenant transaction using
 * the tenant runtime role; the unique partial index from V11.0.4 makes the
 * settlement exactly-once even when a late applier races the timeout.</p>
 *
 * <p>The candidate query selects ids/tenants only: payloads can contain PII,
 * so they are read inside the tenant transaction and never logged.</p>
 */
@ApplicationScoped
public class CrossPluginWriteAckTimeoutService {

    public static final String STEP_ACK_TIMEOUT = "ACK_TIMEOUT";
    /** Default ack-timeout under CONF-S21-001 1.3 M-12 Option B (1800s > ~1055s retry/DLQ budget). */
    public static final long DEFAULT_ACK_TIMEOUT_SECONDS = 1800L;

    private static final Logger LOG = Logger.getLogger(CrossPluginWriteAckTimeoutService.class);

    @Inject
    EntityManager entityManager;

    @Inject
    ObjectMapper objectMapper;

    @Inject
    CrossPluginWriteService writeService;

    @Inject
    PluginOperationLogRepository operationLogRepository;

    @Inject
    MeterRegistry meterRegistry;

    @ConfigProperty(name = "openerp.cross-plugin-write.enabled", defaultValue = "true")
    boolean featureEnabled;

    @ConfigProperty(name = "openerp.cross-plugin-write.ack-timeout-seconds", defaultValue = "1800")
    long ackTimeoutSeconds;

    @ConfigProperty(name = "openerp.cross-plugin-write.ack-timeout-batch-size", defaultValue = "50")
    int batchSize;

    @ConfigProperty(name = "openerp.cross-plugin-write.max-attempts", defaultValue = "8")
    int maxAttempts;

    @ConfigProperty(name = "openerp.cross-plugin-write.target-dispatch-timeout-seconds",
            defaultValue = "10")
    long targetDispatchTimeoutSeconds;

    @ConfigProperty(name = "openerp.cross-plugin-write.base-backoff-seconds", defaultValue = "5")
    long baseBackoffSeconds;

    @ConfigProperty(name = "openerp.cross-plugin-write.max-backoff-seconds", defaultValue = "300")
    long maxBackoffSeconds;

    @ConfigProperty(name = "openerp.cross-plugin-write.retry-lease-seconds", defaultValue = "60")
    long retryLeaseSeconds;

    @ConfigProperty(name = "openerp.outbox.relay-role", defaultValue = "openerp_outbox_relay")
    String relayRole;

    public record TimedOutRequest(UUID eventId, UUID tenantId) {
    }

    /**
     * Startup fail-closed check (CONF-S21-001 1.3 M-12 Option B / DES-ARCH 0.12 §13.3 & §16.11):
     * ensures {@code ack-timeout-seconds} strictly covers the full retry/DLQ budget
     * (~1055s with default 8 attempts, 10s dispatch timeout, 5..300s backoff, 60s lease).
     */
    void onStart(@Observes StartupEvent event) {
        if (!featureEnabled) {
            return;
        }
        validateConfiguration();
    }

    /** Validates the injected configuration against the retry/DLQ budget; throws fail-closed on drift. */
    public void validateConfiguration() {
        try {
            validateBudgetOrThrow(ackTimeoutSeconds, maxAttempts, targetDispatchTimeoutSeconds,
                    baseBackoffSeconds, maxBackoffSeconds, retryLeaseSeconds);
        } catch (IllegalStateException e) {
            recordConfigInvalid("ack_timeout_below_retry_budget");
            LOG.errorf("Cross-plugin write ack-timeout fail-closed (M-12/S-28): %s", e.getMessage());
            throw e;
        }
    }

    /**
     * Computes the retry/DLQ budget in seconds per DES-ARCH 0.12 §13.3:
     * {@code maxAttempts * targetDispatchTimeoutSeconds + sum_{a=1..maxAttempts} backoff(a) + retryLeaseSeconds}.
     * With defaults (8, 10, 5, 300, 60) this yields 80 + 915 + 60 = 1055 seconds.
     */
    public static long computeRetryDlqBudgetSeconds(int maxAttempts,
            long targetDispatchTimeoutSeconds, long baseBackoffSeconds,
            long maxBackoffSeconds, long retryLeaseSeconds) {
        int attempts = Math.max(1, maxAttempts);
        long dispatchTimeout = Math.max(1L, targetDispatchTimeoutSeconds);
        long baseBackoff = Math.max(1L, baseBackoffSeconds);
        long maxBackoff = Math.max(1L, maxBackoffSeconds);
        long lease = Math.max(1L, retryLeaseSeconds);
        long sumBackoff = 0L;
        for (int attempt = 1; attempt <= attempts; attempt++) {
            long multiplier = 1L << Math.min(Math.max(attempt - 1, 0), 10);
            sumBackoff += Math.min(maxBackoff, baseBackoff * multiplier);
        }
        return (attempts * dispatchTimeout) + sumBackoff + lease;
    }

    /**
     * Fail-closed validator verifying {@code ackTimeoutSeconds >= retry/DLQ budget}.
     * Throws {@link IllegalStateException} when configured below budget.
     */
    public static void validateBudgetOrThrow(long ackTimeoutSeconds, int maxAttempts,
            long targetDispatchTimeoutSeconds, long baseBackoffSeconds,
            long maxBackoffSeconds, long retryLeaseSeconds) {
        long budget = computeRetryDlqBudgetSeconds(maxAttempts, targetDispatchTimeoutSeconds,
                baseBackoffSeconds, maxBackoffSeconds, retryLeaseSeconds);
        if (ackTimeoutSeconds < budget) {
            throw new IllegalStateException("openerp.cross-plugin-write.ack-timeout-seconds ("
                    + ackTimeoutSeconds + "s) must be >= retry/DLQ budget (" + budget
                    + "s: maxAttempts=" + maxAttempts + ", dispatchTimeout="
                    + targetDispatchTimeoutSeconds + "s, baseBackoff=" + baseBackoffSeconds
                    + "s, maxBackoff=" + maxBackoffSeconds + "s, retryLease=" + retryLeaseSeconds
                    + "s)");
        }
    }

    public long ackTimeoutSeconds() {
        return ackTimeoutSeconds;
    }

    public long retryDlqBudgetSeconds() {
        return computeRetryDlqBudgetSeconds(maxAttempts, targetDispatchTimeoutSeconds,
                baseBackoffSeconds, maxBackoffSeconds, retryLeaseSeconds);
    }

    /** @return number of requests settled as timed out in this pass. */
    public int settleDue() {
        if (!writeService.enabled()) {
            return 0;
        }
        List<TimedOutRequest> due = claimDue();
        int settled = 0;
        for (TimedOutRequest request : due) {
            try {
                settled += TenantJpaContext.withTenant(request.tenantId(),
                        () -> QuarkusTransaction.requiringNew().call(() -> settle(request)));
            } catch (ApiException e) {
                if (CrossPluginWriteCode.CROSS_PLUGIN_WRITE_DISABLED.equals(e.getCode())
                        || CrossPluginWriteCode.CROSS_PLUGIN_WRITE_OUTBOX_DISABLED.equals(e.getCode())) {
                    LOG.warnf("Cross-plugin write ack-timeout pass stopped: %s", e.getCode());
                    break;
                }
                LOG.errorf("Cross-plugin write ack-timeout settle failed event_id=%s code=%s",
                        request.eventId(), e.getCode());
            } catch (RuntimeException e) {
                LOG.errorf("Cross-plugin write ack-timeout settle failed event_id=%s: %s",
                        request.eventId(), e.getMessage());
            }
        }
        return settled;
    }

    private List<TimedOutRequest> claimDue() {
        try {
            return TenantJpaContext.withPlatformContext(() -> QuarkusTransaction.requiringNew().call(() -> {
                if (!assumeRelayRole()) {
                    return List.<TimedOutRequest>of();
                }
                @SuppressWarnings("unchecked")
                List<Object[]> rows = entityManager.createNativeQuery("""
                                SELECT r.id, r.tenant_id
                                  FROM public.event_outbox r
                                 WHERE r.event_type = 'form.entity.write.requested'
                                   AND r.tenant_id IS NOT NULL
                                   AND r.status IN ('PENDING', 'PUBLISHED', 'DLQ')
                                   AND r.created_at <= now() - make_interval(secs => ?1)
                                   AND NOT EXISTS (
                                       SELECT 1
                                         FROM public.event_outbox s
                                        WHERE s.aggregate_id = r.id::text
                                          AND s.tenant_id = r.tenant_id
                                          AND s.event_type IN ('form.entity.write.applied',
                                                               'form.entity.write.failed'))
                                 ORDER BY r.created_at
                                 LIMIT ?2
                                """)
                        .setParameter(1, (double) Math.max(1L, ackTimeoutSeconds))
                        .setParameter(2, Math.max(1, batchSize))
                        .getResultList();
                return rows.stream()
                        .map(row -> new TimedOutRequest((UUID) row[0], (UUID) row[1]))
                        .toList();
            }));
        } catch (RuntimeException e) {
            LOG.errorf("Cross-plugin write ack-timeout scan failed: %s", e.getMessage());
            return List.of();
        }
    }

    private int settle(TimedOutRequest candidate) {
        applyTenantGuc(candidate.tenantId());
        EventOutbox row = EventOutbox.findById(candidate.eventId());
        if (row == null || row.tenantId == null || !row.tenantId.equals(candidate.tenantId())
                || !OutboxEventType.FORM_ENTITY_WRITE_REQUESTED.wireName().equals(row.eventType)) {
            return 0;
        }
        CrossPluginWriteEvent.Request request = CrossPluginWriteEvent
                .parseRequest(objectMapper, row.payload)
                .filter(parsed -> candidate.tenantId().equals(parsed.tenantId()))
                .orElse(null);
        if (request == null) {
            // Cannot settle without a typed request; leave the row for an
            // operator/replay tool instead of writing a bogus settlement.
            LOG.errorf("Cross-plugin write ack-timeout skipped malformed payload event_id=%s",
                    candidate.eventId());
            return 0;
        }
        String errorCode = EventOutbox.STATUS_DLQ.equals(row.status)
                ? CrossPluginWriteCode.CROSS_PLUGIN_WRITE_OUTBOX_DLQ
                : CrossPluginWriteCode.CROSS_PLUGIN_WRITE_ACK_TIMEOUT;
        CrossPluginWriteService.Accepted settlement;
        try {
            settlement = writeService.failedFromEvent(candidate.tenantId(), request.targetPlugin(),
                    request, errorCode);
        } catch (ApiException e) {
            if (CrossPluginWriteCode.CROSS_PLUGIN_WRITE_ALREADY_SETTLED.equals(e.getCode())
                    || CrossPluginWriteCode.CROSS_PLUGIN_WRITE_EVENT_NOT_FOUND.equals(e.getCode())) {
                // A late applier won the settlement race; the unique index kept
                // exactly one settlement. Nothing to overwrite.
                return 0;
            }
            throw e;
        }
        if (!settlement.created()) {
            // A duplicate failed settlement for the same request (retry or a
            // concurrent sweep) is a no-op; do not double-audit/count it.
            return 0;
        }
        auditTimeout(candidate.tenantId(), request, errorCode);
        recordAckTimeout(request.targetPlugin());
        LOG.warnf("Cross-plugin write ack timeout settled event_id=%s target=%s code=%s",
                candidate.eventId(), request.targetPlugin(), errorCode);
        return 1;
    }

    private void auditTimeout(UUID tenantId, CrossPluginWriteEvent.Request request, String errorCode) {
        var detail = objectMapper.createObjectNode();
        detail.put(CrossPluginWritePayloadKey.REQUEST_EVENT_ID.wireName(), request.eventId().toString());
        detail.put(CrossPluginWritePayloadKey.TARGET_PLUGIN.wireName(), request.targetPlugin());
        detail.put(CrossPluginWritePayloadKey.TARGET_ENTITY.wireName(), request.targetEntity());
        detail.put(CrossPluginWritePayloadKey.IDEMPOTENCY_KEY.wireName(), request.idempotencyKey());
        detail.put(CrossPluginWritePayloadKey.ERROR_CODE.wireName(), errorCode);

        PluginOperationLog entry = new PluginOperationLog();
        entry.operationId = request.eventId();
        entry.tenantId = tenantId;
        entry.pluginKey = request.targetPlugin();
        entry.operation = CrossPluginWriteService.OPERATION;
        entry.step = STEP_ACK_TIMEOUT;
        entry.result = "FAILED";
        entry.detail = detail;
        entry.createdAt = Instant.now();
        operationLogRepository.persist(entry);
    }

    private void recordAckTimeout(String targetPlugin) {
        try {
            String target = targetPlugin == null || targetPlugin.isBlank() ? "unknown" : targetPlugin;
            meterRegistry.counter("openerp.cross_plugin_write.ack_timeout",
                    "target_plugin", target).increment();
        } catch (RuntimeException e) {
            LOG.debugf("Cross-plugin write ack_timeout metric skipped: %s", e.getMessage());
        }
    }

    private void recordConfigInvalid(String reason) {
        if (meterRegistry == null) {
            return;
        }
        try {
            meterRegistry.counter("openerp.cross_plugin_write.config_invalid",
                    "reason", reason).increment();
        } catch (RuntimeException ignored) {
            // best effort
        }
    }

    private boolean assumeRelayRole() {
        if (!TenantGucSupport.isValidRoleIdentifier(relayRole)) {
            LOG.errorf("Cross-plugin write ack-timeout fail-closed: unsafe relay role '%s'", relayRole);
            return false;
        }
        try {
            entityManager.createNativeQuery("SET LOCAL ROLE \"" + relayRole + "\"").executeUpdate();
            return true;
        } catch (RuntimeException e) {
            LOG.errorf("Cross-plugin write ack-timeout fail-closed: cannot assume role %s: %s",
                    relayRole, e.getMessage());
            return false;
        }
    }

    private void applyTenantGuc(UUID tenantId) {
        entityManager.createNativeQuery(
                        "SELECT set_config('app.current_tenant_id', ?1, true), "
                                + "set_config('app.tenant_id', ?1, true)")
                .setParameter(1, tenantId.toString())
                .getSingleResult();
    }
}
