package com.vn9melody.openerp.modules.eventhub.crossplugin;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.vn9melody.openerp.core.api.ApiException;
import com.vn9melody.openerp.core.security.TenantGucSupport;
import com.vn9melody.openerp.core.tenancy.TenantJpaContext;
import com.vn9melody.openerp.modules.deployment.service.DeploymentStateService;
import com.vn9melody.openerp.modules.eventhub.outbox.EventConsumerCheckpoint;
import com.vn9melody.openerp.modules.eventhub.outbox.EventOutbox;
import com.vn9melody.openerp.modules.eventhub.outbox.OutboxEventType;
import com.vn9melody.openerp.modules.eventhub.outbox.OutboxPublisher;
import com.vn9melody.openerp.modules.plugin.model.PluginOperationLog;
import com.vn9melody.openerp.modules.plugin.repository.PluginOperationLogRepository;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import io.quarkus.narayana.jta.QuarkusTransaction;
import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

/**
 * Consumer side of the asynchronous cross-plugin write contract (TASK-610).
 *
 * <p>In-process target appliers registered through {@link CrossPluginWriteTargetHandler}
 * are executed in a tenant-scoped transaction. SaaS target plugins consume the
 * Kafka topic with their own consumer group; when no Core handler exists the
 * event is skipped (not retried) so the owning plugin still receives it.</p>
 *
 * <p>Idempotency uses {@code event_consumer_checkpoint}; failures are persisted
 * in {@code event_consumer_retry} with exponential backoff and a DLQ state, so
 * an at-least-once Kafka redelivery never writes the same record twice.</p>
 */
@ApplicationScoped
public class CrossPluginWriteConsumerService {

    public static final String ACK_CONSUMER_GROUP = "cross-plugin-write-ack";
    public static final String INVALID_CONSUMER_GROUP = "cross-plugin-write-invalid";
    public static final String UNKNOWN_PLUGIN = "cross-plugin-write";
    public static final String STEP_RETRY_SCHEDULED = "RETRY_SCHEDULED";
    public static final String STEP_DLQ = "DLQ";
    public static final String STEP_ACK_APPLIED = "ACK_APPLIED";
    public static final String STEP_ACK_FAILED = "ACK_FAILED";
    public static final String STEP_TENANT_REJECTED = "TENANT_REJECTED";
    public static final String STEP_INVALID = "INVALID_PAYLOAD";

    private static final Logger LOG = Logger.getLogger(CrossPluginWriteConsumerService.class);
    private static final int MAX_GROUP_LENGTH = 80;
    private static final int MAX_ERROR_LENGTH = 2000;
    private static final Set<OutboxEventType> CROSS_PLUGIN_TYPES = Set.of(
            OutboxEventType.FORM_ENTITY_WRITE_REQUESTED,
            OutboxEventType.FORM_ENTITY_WRITE_APPLIED,
            OutboxEventType.FORM_ENTITY_WRITE_FAILED);

    @Inject
    EntityManager entityManager;

    @Inject
    ObjectMapper objectMapper;

    @Inject
    CrossPluginWriteService writeService;

    @Inject
    CrossPluginWriteHandlerRegistry handlerRegistry;

    @Inject
    CrossPluginWriteTargetDispatcher targetDispatcher;

    @Inject
    DeploymentStateService deploymentStateService;

    @Inject
    OutboxPublisher publisher;

    @Inject
    MeterRegistry meterRegistry;

    @Inject
    PluginOperationLogRepository operationLogRepository;

    @ConfigProperty(name = "openerp.cross-plugin-write.enabled", defaultValue = "true")
    boolean featureEnabled;

    @ConfigProperty(name = "openerp.cross-plugin-write.max-attempts", defaultValue = "8")
    int maxAttempts;

    @ConfigProperty(name = "openerp.cross-plugin-write.base-backoff-seconds", defaultValue = "5")
    long baseBackoffSeconds;

    @ConfigProperty(name = "openerp.cross-plugin-write.max-backoff-seconds", defaultValue = "300")
    long maxBackoffSeconds;

    @ConfigProperty(name = "openerp.cross-plugin-write.retry-lease-seconds", defaultValue = "60")
    long retryLeaseSeconds;

    @ConfigProperty(name = "openerp.cross-plugin-write.retry-batch-size", defaultValue = "50")
    int retryBatchSize;

    @ConfigProperty(name = "openerp.outbox.relay-role", defaultValue = "openerp_outbox_relay")
    String retryRole;

    private final AtomicLong retryBacklog = new AtomicLong();
    private Counter processedCounter;
    private Counter duplicateCounter;
    private Counter retryCounter;
    private Counter dlqCounter;

    public record ConsumedEvent(UUID eventId, UUID tenantId, String eventType, String payload,
            String idempotencyKey, String traceId, int attempts) {

        public static ConsumedEvent fromOutbox(EventOutbox event) {
            return new ConsumedEvent(event.id, event.tenantId, event.eventType,
                    event.payload, event.idempotencyKey, event.traceId, 0);
        }

        public ConsumedEvent withAttempts(int nextAttempts) {
            return new ConsumedEvent(eventId, tenantId, eventType, payload, idempotencyKey,
                    traceId, nextAttempts);
        }
    }

    public enum ConsumeResult {
        PROCESSED,
        DUPLICATE,
        SKIPPED,
        RETRY_SCHEDULED,
        DEAD_LETTER
    }

    public record ConsumeOutcome(ConsumeResult result, String detail) {
    }

    @PostConstruct
    void registerMetrics() {
        Gauge.builder("openerp.cross_plugin_write.retry_backlog", retryBacklog, AtomicLong::get)
                .description("PENDING cross-plugin write consumer retries")
                .register(meterRegistry);
        processedCounter = Counter.builder("openerp.cross_plugin_write.consumed")
                .description("Cross-plugin write events applied by a Core consumer")
                .register(meterRegistry);
        duplicateCounter = Counter.builder("openerp.cross_plugin_write.duplicates")
                .description("Cross-plugin write events suppressed by the consumer checkpoint")
                .register(meterRegistry);
        retryCounter = Counter.builder("openerp.cross_plugin_write.retries")
                .description("Cross-plugin write consumer retries scheduled")
                .register(meterRegistry);
        dlqCounter = Counter.builder("openerp.cross_plugin_write.dlq")
                .description("Cross-plugin write events moved to the DLQ")
                .register(meterRegistry);
    }

    public boolean enabled() {
        return featureEnabled && writeService.enabled();
    }

    /**
     * Handles one at-least-once delivery. Starts its own transaction so a Kafka
     * redelivery, retry job and HTTP-triggered processing share one path.
     */
    public ConsumeOutcome consume(ConsumedEvent event, String traceparent) {
        if (!enabled() || event == null || event.eventId() == null) {
            return new ConsumeOutcome(ConsumeResult.SKIPPED, "disabled-or-invalid");
        }
        OutboxEventType type = OutboxEventType.fromWireName(event.eventType());
        if (type == null || !CROSS_PLUGIN_TYPES.contains(type)) {
            return new ConsumeOutcome(ConsumeResult.SKIPPED, "not-cross-plugin-write");
        }
        if (event.tenantId() == null) {
            // Tenant must come from the authenticated producer; never guess it.
            countMetric("rejected");
            LOG.errorf("Cross-plugin write event rejected without tenant event_id=%s type=%s",
                    event.eventId(), event.eventType());
            return new ConsumeOutcome(ConsumeResult.DEAD_LETTER, "tenant-missing");
        }
        try {
            if (type == OutboxEventType.FORM_ENTITY_WRITE_REQUESTED) {
                return consumeRequested(event);
            }
            return TenantJpaContext.withTenant(event.tenantId(), () ->
                    QuarkusTransaction.requiringNew().call(() -> processAck(event,
                            type == OutboxEventType.FORM_ENTITY_WRITE_APPLIED)));
        } catch (RuntimeException e) {
            LOG.errorf("Cross-plugin write consumer failed event_id=%s type=%s: %s",
                    event.eventId(), event.eventType(), e.getMessage());
            return scheduleRetryAfterError(event, type, e);
        }
    }

    /**
     * Processes due retry rows. Rows are claimed with the least-privilege relay
     * role, then each event is retried in its own tenant-scoped transaction.
     */
    public int retryDue() {
        if (!enabled()) {
            return 0;
        }
        List<EventConsumerRetry> due = claimDueRetries();
        int processed = 0;
        for (EventConsumerRetry row : due) {
            ConsumedEvent event = new ConsumedEvent(row.eventId, row.tenantId, row.eventType,
                    row.payload, row.idempotencyKey, null, row.attempts);
            consume(event, null);
            processed++;
        }
        updateBacklog();
        return processed;
    }

    /**
     * Request events are prepared in a short tenant transaction, dispatched
     * outside any Core transaction (SaaS HTTP can take seconds), then settled
     * in a fresh tenant transaction (DES-ARCH 0.9 §16.4).
     */
    private ConsumeOutcome consumeRequested(ConsumedEvent event) {
        RequestPlan plan = TenantJpaContext.withTenant(event.tenantId(),
                () -> QuarkusTransaction.requiringNew().call(() -> prepareRequested(event)));
        if (plan.outcome() != null) {
            return plan.outcome();
        }
        CrossPluginWriteDispatchResult dispatch = targetDispatcher.dispatch(plan.request());
        return TenantJpaContext.withTenant(event.tenantId(),
                () -> QuarkusTransaction.requiringNew().call(
                        () -> settleDispatch(event, plan.request(), dispatch)));
    }

    /** @param outcome non-null when the event is already finished in-process */
    private record RequestPlan(CrossPluginWriteEvent.Request request, ConsumeOutcome outcome) {

        static RequestPlan done(ConsumeOutcome outcome) {
            return new RequestPlan(null, outcome);
        }

        static RequestPlan dispatch(CrossPluginWriteEvent.Request request) {
            return new RequestPlan(request, null);
        }
    }

    private RequestPlan prepareRequested(ConsumedEvent event) {
        applyTenantGuc(event.tenantId());
        CrossPluginWriteEvent.Request request = CrossPluginWriteEvent
                .parseRequest(objectMapper, event.payload())
                .orElse(null);
        if (request == null) {
            return RequestPlan.done(terminalFailure(event, INVALID_CONSUMER_GROUP, UNKNOWN_PLUGIN,
                    CrossPluginWriteCode.CROSS_PLUGIN_WRITE_PAYLOAD_INVALID, null, false));
        }
        if (!event.tenantId().equals(request.tenantId())) {
            return RequestPlan.done(terminalFailure(event, consumerGroup(request.targetPlugin()),
                    request.targetPlugin(), CrossPluginWriteCode.CROSS_PLUGIN_WRITE_TENANT_MISMATCH,
                    request, false));
        }
        if (!writeService.targetRegistered(request.targetPlugin(), request.targetEntity())) {
            return RequestPlan.done(terminalFailure(event, consumerGroup(request.targetPlugin()),
                    request.targetPlugin(), CrossPluginWriteCode.CROSS_PLUGIN_WRITE_TARGET_NOT_FOUND,
                    request, true));
        }
        String group = consumerGroup(request.targetPlugin());
        if (EventConsumerCheckpoint.processed(group, event.eventId())) {
            deleteRetry(group, event.eventId());
            duplicateCounter.increment();
            return RequestPlan.done(new ConsumeOutcome(ConsumeResult.DUPLICATE, "checkpoint"));
        }
        Optional<CrossPluginWriteTargetHandler> handler = handlerRegistry.find(request.targetPlugin());
        if (handler.isEmpty()) {
            if (deploymentStateService.isSingleCompany()) {
                // In-process deployment but the target registered no applier:
                // there is no container base URL to call, so fail terminally.
                return RequestPlan.done(terminalFailure(event, group, request.targetPlugin(),
                        CrossPluginWriteCode.CROSS_PLUGIN_WRITE_TARGET_UNAVAILABLE, request, true));
            }
            // SaaS: Core dispatches the command to the target container endpoint.
            return RequestPlan.dispatch(request);
        }

        CrossPluginWriteCommand command = new CrossPluginWriteCommand(event.eventId(), event.tenantId(),
                request.producer(), request.targetPlugin(), request.targetEntity(), request.record(),
                request.idempotencyKey(), request.traceId());
        long dispatchStart = System.nanoTime();
        try {
            Optional<String> aggregateId = handler.get().apply(command);
            recordInProcessDispatch(request.targetPlugin(), "applied",
                    System.nanoTime() - dispatchStart);
            // The producer's settlement path also appends the APPLIED audit row.
            // Settle from the consumed payload so producer outbox retention or
            // a separate producer database cannot block the target write.
            writeService.appliedFromEvent(event.tenantId(), request.targetPlugin(), request,
                    aggregateId.orElse(null));
            EventConsumerCheckpoint.markProcessed(group, event.eventId());
            deleteRetry(group, event.eventId());
            processedCounter.increment();
            return RequestPlan.done(new ConsumeOutcome(ConsumeResult.PROCESSED, null));
        } catch (CrossPluginWriteException e) {
            recordInProcessDispatch(request.targetPlugin(),
                    e.retryable() ? "retryable" : "failed", System.nanoTime() - dispatchStart);
            return RequestPlan.done(settleFailure(event, group, request, e.code(), e.retryable(),
                    e.getMessage()));
        } catch (ApiException e) {
            if (CrossPluginWriteCode.CROSS_PLUGIN_WRITE_ALREADY_SETTLED.equals(e.getCode())) {
                return RequestPlan.done(alreadySettled(group, event, request));
            }
            throw e;
        } catch (RuntimeException e) {
            recordInProcessDispatch(request.targetPlugin(), "retryable",
                    System.nanoTime() - dispatchStart);
            return RequestPlan.done(settleFailure(event, group, request,
                    CrossPluginWriteCode.CROSS_PLUGIN_WRITE_APPLY_FAILED, true, e.getMessage()));
        }
    }

    private ConsumeOutcome settleDispatch(ConsumedEvent event, CrossPluginWriteEvent.Request request,
            CrossPluginWriteDispatchResult dispatch) {
        applyTenantGuc(event.tenantId());
        String group = consumerGroup(request.targetPlugin());
        return switch (dispatch.kind()) {
            case APPLIED -> {
                try {
                    writeService.appliedFromEvent(event.tenantId(), request.targetPlugin(), request,
                            dispatch.aggregateId());
                } catch (ApiException e) {
                    if (CrossPluginWriteCode.CROSS_PLUGIN_WRITE_ALREADY_SETTLED.equals(e.getCode())) {
                        yield alreadySettled(group, event, request);
                    }
                    throw e;
                }
                EventConsumerCheckpoint.markProcessed(group, event.eventId());
                deleteRetry(group, event.eventId());
                processedCounter.increment();
                yield new ConsumeOutcome(ConsumeResult.PROCESSED, "target-applied");
            }
            case FAILED -> {
                try {
                    writeService.failedFromEvent(event.tenantId(), request.targetPlugin(), request,
                            dispatch.errorCode());
                } catch (ApiException e) {
                    if (CrossPluginWriteCode.CROSS_PLUGIN_WRITE_ALREADY_SETTLED.equals(e.getCode())) {
                        yield alreadySettled(group, event, request);
                    }
                    throw e;
                }
                // A deterministic business rejection is terminal: suppress
                // redelivery but do not create a retry/DLQ row.
                EventConsumerCheckpoint.markProcessed(group, event.eventId());
                deleteRetry(group, event.eventId());
                yield new ConsumeOutcome(ConsumeResult.PROCESSED, "target-rejected");
            }
            case UNAVAILABLE -> deadLetter(event, group, request.targetPlugin(), request,
                    dispatch.errorCode() == null
                            ? CrossPluginWriteCode.CROSS_PLUGIN_WRITE_TARGET_UNAVAILABLE
                            : dispatch.errorCode(),
                    dispatch.errorCode(), true);
            case RETRYABLE -> settleFailure(event, group, request,
                    dispatch.errorCode() == null
                            ? CrossPluginWriteCode.CROSS_PLUGIN_WRITE_TARGET_UNAVAILABLE
                            : dispatch.errorCode(),
                    true, dispatch.errorCode());
        };
    }

    private ConsumeOutcome alreadySettled(String group, ConsumedEvent event,
            CrossPluginWriteEvent.Request request) {
        // A late settlement lost to the unique index (for example the ack
        // timeout already failed the request). Do not overwrite; converge the
        // consumer so at-least-once redelivery stops retrying.
        EventConsumerCheckpoint.markProcessed(group, event.eventId());
        deleteRetry(group, event.eventId());
        duplicateCounter.increment();
        LOG.warnf("Cross-plugin write settlement race event_id=%s target=%s: already settled",
                event.eventId(), request.targetPlugin());
        return new ConsumeOutcome(ConsumeResult.DUPLICATE, "already-settled");
    }

    private ConsumeOutcome processAck(ConsumedEvent event, boolean applied) {
        CrossPluginWriteEvent.Applied appliedEvent = applied
                ? CrossPluginWriteEvent.parseApplied(objectMapper, event.payload()).orElse(null)
                : null;
        CrossPluginWriteEvent.Failed failedEvent = applied
                ? null
                : CrossPluginWriteEvent.parseFailed(objectMapper, event.payload()).orElse(null);
        String targetPlugin = applied
                ? (appliedEvent == null ? null : appliedEvent.targetPlugin())
                : (failedEvent == null ? null : failedEvent.targetPlugin());
        UUID payloadTenant = applied
                ? (appliedEvent == null ? null : appliedEvent.tenantId())
                : (failedEvent == null ? null : failedEvent.tenantId());
        if (targetPlugin == null || payloadTenant == null) {
            return terminalFailure(event, ACK_CONSUMER_GROUP, UNKNOWN_PLUGIN,
                    CrossPluginWriteCode.CROSS_PLUGIN_WRITE_PAYLOAD_INVALID, null, false);
        }
        if (!event.tenantId().equals(payloadTenant)) {
            return terminalFailure(event, ACK_CONSUMER_GROUP, targetPlugin,
                    CrossPluginWriteCode.CROSS_PLUGIN_WRITE_TENANT_MISMATCH, null, false);
        }
        if (EventConsumerCheckpoint.processed(ACK_CONSUMER_GROUP, event.eventId())) {
            deleteRetry(ACK_CONSUMER_GROUP, event.eventId());
            duplicateCounter.increment();
            return new ConsumeOutcome(ConsumeResult.DUPLICATE, "checkpoint");
        }
        String step = applied ? STEP_ACK_APPLIED : STEP_ACK_FAILED;
        String errorCode = applied ? null : failedEvent.errorCode();
        audit(event.eventId(), event.tenantId(), targetPlugin, step, "OK",
                detail(event.eventId(), null, errorCode));
        EventConsumerCheckpoint.markProcessed(ACK_CONSUMER_GROUP, event.eventId());
        deleteRetry(ACK_CONSUMER_GROUP, event.eventId());
        processedCounter.increment();
        return new ConsumeOutcome(ConsumeResult.PROCESSED, applied ? "applied" : "failed");
    }

    private ConsumeOutcome settleFailure(ConsumedEvent event, String group,
            CrossPluginWriteEvent.Request request, String errorCode, boolean retryable, String message) {
        int attempts = event.attempts() + 1;
        String error = truncate(errorCode + (message == null || message.isBlank() ? "" : ": " + message));
        if (retryable && attempts < Math.max(1, maxAttempts)) {
            upsertRetry(event, group, attempts, EventConsumerRetry.STATUS_RETRY,
                    OffsetDateTime.now().plusSeconds(backoff(attempts)), error);
            audit(event.eventId(), event.tenantId(), request.targetPlugin(),
                    STEP_RETRY_SCHEDULED, "FAILED", detail(event.eventId(), request, errorCode));
            retryCounter.increment();
            LOG.warnf("Cross-plugin write retry scheduled event_id=%s target=%s attempts=%d code=%s",
                    event.eventId(), request.targetPlugin(), attempts, errorCode);
            return new ConsumeOutcome(ConsumeResult.RETRY_SCHEDULED, errorCode);
        }
        return deadLetter(event, group, request.targetPlugin(), request, errorCode, error, true);
    }

    private ConsumeOutcome terminalFailure(ConsumedEvent event, String group, String targetPlugin,
            String errorCode, CrossPluginWriteEvent.Request request, boolean notifyProducer) {
        return deadLetter(event, group, targetPlugin, request, errorCode, truncate(errorCode),
                notifyProducer);
    }

    private ConsumeOutcome deadLetter(ConsumedEvent event, String group, String targetPlugin,
            CrossPluginWriteEvent.Request request, String errorCode, String error,
            boolean notifyProducer) {
        upsertRetry(event, group, Math.max(1, event.attempts() + 1),
                EventConsumerRetry.STATUS_DLQ, OffsetDateTime.now(), error);
        if (notifyProducer && request != null) {
            try {
                writeService.failedFromEvent(event.tenantId(), request.targetPlugin(), request, errorCode);
            } catch (ApiException e) {
                if (!CrossPluginWriteCode.CROSS_PLUGIN_WRITE_ALREADY_SETTLED.equals(e.getCode())) {
                    throw e;
                }
            }
        }
        OutboxPublisher.Outcome dlq = publisher.publishDlq(event.eventId(), event.tenantId(),
                event.eventType(), event.idempotencyKey(), event.payload(), event.traceId(), error);
        audit(event.eventId(), event.tenantId(), targetPlugin, STEP_DLQ, "FAILED",
                detail(event.eventId(), request, errorCode));
        dlqCounter.increment();
        LOG.errorf("Cross-plugin write moved to DLQ event_id=%s target=%s code=%s dlq_published=%s",
                event.eventId(), targetPlugin, errorCode, dlq.success());
        return new ConsumeOutcome(ConsumeResult.DEAD_LETTER, errorCode);
    }

    private ConsumeOutcome scheduleRetryAfterError(ConsumedEvent event, OutboxEventType type,
            RuntimeException failure) {
        try {
            return TenantJpaContext.withTenant(event.tenantId(), () ->
                    QuarkusTransaction.requiringNew().call(() -> {
                        applyTenantGuc(event.tenantId());
                        String group = groupFor(event, type);
                        int attempts = event.attempts() + 1;
                        String error = truncate(failure.getMessage());
                        CrossPluginWriteEvent.Request request = type
                                == OutboxEventType.FORM_ENTITY_WRITE_REQUESTED
                                ? CrossPluginWriteEvent.parseRequest(objectMapper, event.payload())
                                        .orElse(null)
                                : null;
                        if (attempts >= Math.max(1, maxAttempts)) {
                            upsertRetry(event, group, attempts, EventConsumerRetry.STATUS_DLQ,
                                    OffsetDateTime.now(), error);
                            if (request != null) {
                                try {
                                    writeService.failedFromEvent(event.tenantId(), request.targetPlugin(),
                                            request, CrossPluginWriteCode.CROSS_PLUGIN_WRITE_APPLY_FAILED);
                                } catch (ApiException e) {
                                    if (!CrossPluginWriteCode.CROSS_PLUGIN_WRITE_ALREADY_SETTLED
                                            .equals(e.getCode())) {
                                        throw e;
                                    }
                                }
                            }
                            publisher.publishDlq(event.eventId(), event.tenantId(), event.eventType(),
                                    event.idempotencyKey(), event.payload(), event.traceId(), error);
                            audit(event.eventId(), event.tenantId(), group, STEP_DLQ, "FAILED",
                                    detail(event.eventId(), request, null));
                            dlqCounter.increment();
                            return new ConsumeOutcome(ConsumeResult.DEAD_LETTER, error);
                        }
                        upsertRetry(event, group, attempts, EventConsumerRetry.STATUS_RETRY,
                                OffsetDateTime.now().plusSeconds(backoff(attempts)), error);
                        audit(event.eventId(), event.tenantId(), group, STEP_RETRY_SCHEDULED, "FAILED",
                                detail(event.eventId(), request, null));
                        retryCounter.increment();
                        return new ConsumeOutcome(ConsumeResult.RETRY_SCHEDULED, error);
                    }));
        } catch (RuntimeException nested) {
            LOG.errorf("Cross-plugin write retry state could not be persisted event_id=%s: %s",
                    event.eventId(), nested.getMessage());
            return new ConsumeOutcome(ConsumeResult.RETRY_SCHEDULED, "retry-state-persist-failed");
        }
    }

    private String groupFor(ConsumedEvent event, OutboxEventType type) {
        if (type == OutboxEventType.FORM_ENTITY_WRITE_APPLIED
                || type == OutboxEventType.FORM_ENTITY_WRITE_FAILED) {
            return ACK_CONSUMER_GROUP;
        }
        return CrossPluginWriteEvent.parseRequest(objectMapper, event.payload())
                .map(request -> consumerGroup(request.targetPlugin()))
                .orElse(INVALID_CONSUMER_GROUP);
    }

    private List<EventConsumerRetry> claimDueRetries() {
        try {
            return TenantJpaContext.withPlatformContext(() -> QuarkusTransaction.requiringNew().call(() -> {
                if (!assumeRetryRole()) {
                    return List.<EventConsumerRetry>of();
                }
                @SuppressWarnings("unchecked")
                List<EventConsumerRetry> rows = entityManager.createNativeQuery("""
                                SELECT * FROM event_consumer_retry
                                 WHERE status = 'RETRY' AND next_attempt_at <= now()
                                 ORDER BY next_attempt_at
                                 FOR UPDATE SKIP LOCKED
                                """, EventConsumerRetry.class)
                        .setMaxResults(Math.max(1, retryBatchSize))
                        .getResultList();
                OffsetDateTime lease = OffsetDateTime.now().plusSeconds(Math.max(1, retryLeaseSeconds));
                for (EventConsumerRetry row : rows) {
                    row.nextAttemptAt = lease;
                    row.updatedAt = OffsetDateTime.now();
                }
                entityManager.flush();
                updateBacklogWithinRole();
                return rows;
            }));
        } catch (RuntimeException e) {
            LOG.errorf("Cross-plugin write retry claim failed: %s", e.getMessage());
            return List.of();
        }
    }

    private boolean assumeRetryRole() {
        if (!TenantGucSupport.isValidRoleIdentifier(retryRole)) {
            LOG.errorf("Cross-plugin write retry fail-closed: unsafe relay role '%s'", retryRole);
            return false;
        }
        try {
            entityManager.createNativeQuery("SET LOCAL ROLE \"" + retryRole + "\"").executeUpdate();
            return true;
        } catch (RuntimeException e) {
            LOG.errorf("Cross-plugin write retry fail-closed: cannot assume role %s: %s",
                    retryRole, e.getMessage());
            return false;
        }
    }

    private void upsertRetry(ConsumedEvent event, String group, int attempts, String status,
            OffsetDateTime nextAttemptAt, String lastError) {
        EventConsumerRetry row = EventConsumerRetry.find("consumerGroup = ?1 and eventId = ?2",
                group, event.eventId()).firstResult();
        boolean created = false;
        if (row == null) {
            row = new EventConsumerRetry();
            row.consumerGroup = group;
            row.eventId = event.eventId();
            row.createdAt = OffsetDateTime.now();
            created = true;
        }
        row.tenantId = event.tenantId();
        row.eventType = event.eventType();
        row.payload = event.payload() == null ? "{}" : event.payload();
        row.idempotencyKey = event.idempotencyKey();
        row.attempts = attempts;
        row.status = status;
        row.nextAttemptAt = nextAttemptAt == null ? OffsetDateTime.now() : nextAttemptAt;
        row.lastError = lastError;
        row.updatedAt = OffsetDateTime.now();
        if (created) {
            row.persist();
        }
    }

    private void deleteRetry(String group, UUID eventId) {
        EventConsumerRetry.delete("consumerGroup = ?1 and eventId = ?2", group, eventId);
    }

    private void applyTenantGuc(UUID tenantId) {
        entityManager.createNativeQuery(
                        "SELECT set_config('app.current_tenant_id', ?1, true), "
                                + "set_config('app.tenant_id', ?1, true)")
                .setParameter(1, tenantId.toString())
                .getSingleResult();
    }

    private void audit(UUID eventId, UUID tenantId, String targetPlugin, String step,
            String result, JsonNode detail) {
        PluginOperationLog entry = new PluginOperationLog();
        entry.operationId = eventId;
        entry.tenantId = tenantId;
        entry.pluginKey = targetPlugin == null || targetPlugin.isBlank() ? UNKNOWN_PLUGIN : targetPlugin;
        entry.operation = CrossPluginWriteService.OPERATION;
        entry.step = step;
        entry.result = result;
        entry.detail = detail;
        entry.createdAt = java.time.Instant.now();
        operationLogRepository.persist(entry);
    }

    private ObjectNode detail(UUID eventId, CrossPluginWriteEvent.Request request, String errorCode) {
        ObjectNode detail = objectMapper.createObjectNode();
        detail.put(CrossPluginWritePayloadKey.EVENT_ID.wireName(), eventId.toString());
        if (request != null) {
            detail.put(CrossPluginWritePayloadKey.PRODUCER.wireName(), request.producer());
            detail.put(CrossPluginWritePayloadKey.TARGET_PLUGIN.wireName(), request.targetPlugin());
            detail.put(CrossPluginWritePayloadKey.TARGET_ENTITY.wireName(), request.targetEntity());
            detail.put(CrossPluginWritePayloadKey.IDEMPOTENCY_KEY.wireName(), request.idempotencyKey());
        }
        if (errorCode != null) {
            detail.put(CrossPluginWritePayloadKey.ERROR_CODE.wireName(), errorCode);
        }
        return detail;
    }

    private String consumerGroup(String targetPlugin) {
        String group = "cross-plugin-write-" + (targetPlugin == null ? "unknown" : targetPlugin);
        return group.length() <= MAX_GROUP_LENGTH ? group : group.substring(0, MAX_GROUP_LENGTH);
    }

    private long backoff(int attempts) {
        long multiplier = 1L << Math.min(Math.max(attempts - 1, 0), 10);
        return Math.min(Math.max(1, maxBackoffSeconds), Math.max(1, baseBackoffSeconds) * multiplier);
    }

    private void updateBacklog() {
        try {
            TenantJpaContext.runWithPlatformContext(() -> QuarkusTransaction.requiringNew().run(() -> {
                if (assumeRetryRole()) {
                    updateBacklogWithinRole();
                }
            }));
        } catch (RuntimeException e) {
            LOG.debugf("Cross-plugin write backlog gauge update skipped: %s", e.getMessage());
        }
    }

    private void updateBacklogWithinRole() {
        long pending = EventConsumerRetry.count("status", EventConsumerRetry.STATUS_RETRY);
        retryBacklog.set(pending);
    }

    private void recordInProcessDispatch(String targetPlugin, String status, long durationNanos) {
        try {
            String target = targetPlugin == null || targetPlugin.isBlank() ? "unknown" : targetPlugin;
            meterRegistry.counter("openerp.cross_plugin_write.dispatch",
                    "target_plugin", target, "mode", "in_process", "status", status).increment();
            meterRegistry.timer("openerp.cross_plugin_write.dispatch_duration_seconds",
                    "target_plugin", target, "mode", "in_process")
                    .record(Math.max(0L, durationNanos), java.util.concurrent.TimeUnit.NANOSECONDS);
        } catch (RuntimeException e) {
            LOG.debugf("Cross-plugin write in-process dispatch metric skipped: %s", e.getMessage());
        }
    }

    private void countMetric(String status) {
        try {
            meterRegistry.counter("openerp.cross_plugin_write.rejected", "status", status).increment();
        } catch (RuntimeException e) {
            LOG.debugf("Cross-plugin write metric skipped: %s", e.getMessage());
        }
    }

    private static String truncate(String value) {
        if (value == null) {
            return null;
        }
        return value.length() > MAX_ERROR_LENGTH ? value.substring(0, MAX_ERROR_LENGTH) : value;
    }
}
