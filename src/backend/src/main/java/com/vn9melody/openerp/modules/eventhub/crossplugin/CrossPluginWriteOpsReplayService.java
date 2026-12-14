package com.vn9melody.openerp.modules.eventhub.crossplugin;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.vn9melody.openerp.core.api.ApiException;
import com.vn9melody.openerp.core.api.ErrorCode;
import com.vn9melody.openerp.core.tenancy.TenantJpaContext;
import com.vn9melody.openerp.modules.eventhub.outbox.EventConsumerCheckpoint;
import com.vn9melody.openerp.modules.eventhub.outbox.EventOutbox;
import com.vn9melody.openerp.modules.eventhub.outbox.OutboxEventType;
import com.vn9melody.openerp.modules.plugin.model.PluginOperationLog;
import com.vn9melody.openerp.modules.plugin.repository.PluginOperationLogRepository;
import io.micrometer.core.instrument.MeterRegistry;
import io.quarkus.narayana.jta.QuarkusTransaction;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.jboss.logging.Logger;

/**
 * Controlled operational replay / reconciliation for failed, timed-out or DLQ
 * cross-plugin write events (CONF-S21-001 1.3 M-12 Option B / DES-ARCH 0.12 §16.11).
 *
 * <p>Under Option B, the settlement state machine keeps its 4 states and never
 * automatically flips {@code FAILED -> APPLIED}. When an alert fires (e.g.
 * {@code CrossPluginWriteAckTimeout} or DLQ), Platform Ops inspects the target
 * plugin's inbox ({@code plg_<target>_cross_plugin_inbox}) and invokes this
 * service:</p>
 * <ul>
 *   <li>If {@code inboxAlreadyApplied=true}, the target already wrote the
 *       business record; Core does <strong>not</strong> re-dispatch and records
 *       a durable reconciliation audit entry ({@code OPS_REPLAY_RECONCILED}).</li>
 *   <li>If {@code inboxAlreadyApplied=false}, Core re-dispatches the original
 *       event payload (preserving the original {@code event_id} and
 *       {@code idempotency_key}) so the target's inbox guarantees at-most-once
 *       application, and records an audit entry ({@code OPS_REPLAY_APPLIED} or
 *       {@code OPS_REPLAY_FAILED}).</li>
 * </ul>
 */
@ApplicationScoped
public class CrossPluginWriteOpsReplayService {

    public static final String STEP_OPS_REPLAY_RECONCILED = "OPS_REPLAY_RECONCILED";
    public static final String STEP_OPS_REPLAY_APPLIED = "OPS_REPLAY_APPLIED";
    public static final String STEP_OPS_REPLAY_FAILED = "OPS_REPLAY_FAILED";

    private static final Logger LOG = Logger.getLogger(CrossPluginWriteOpsReplayService.class);
    private static final int MAX_GROUP_LENGTH = 80;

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
    PluginOperationLogRepository operationLogRepository;

    @Inject
    MeterRegistry meterRegistry;

    public enum OpsReplayOutcome {
        RECONCILED_ALREADY_APPLIED,
        REPLAYED_APPLIED,
        REPLAYED_FAILED
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record OpsReplayResult(
            UUID eventId,
            UUID tenantId,
            String targetPlugin,
            String targetEntity,
            String idempotencyKey,
            boolean inboxAlreadyApplied,
            OpsReplayOutcome outcome,
            String aggregateId,
            String errorCode,
            String actorId,
            String traceId,
            Instant auditedAt) {
    }

    /**
     * Executes controlled ops replay or reconciliation for one event.
     *
     * @param tenantId            owning tenant (required; verified against the event row)
     * @param eventId             original {@code form.entity.write.requested} event id
     * @param inboxAlreadyApplied result of operator check against {@code plg_<target>_cross_plugin_inbox}
     * @param existingAggregateId optional aggregate id found in target inbox when reconciled
     * @param reason              operator reason/ticket reference (non-PII)
     * @param actorId             authenticated platform operator identity
     * @param traceId             request/trace correlation id
     */
    public OpsReplayResult replay(UUID tenantId, UUID eventId, boolean inboxAlreadyApplied,
            String existingAggregateId, String reason, String actorId, String traceId) {
        writeService.requireEnabled();
        if (tenantId == null) {
            throw new ApiException(400, ErrorCode.TENANT_CONTEXT_REQUIRED.name(),
                    "tenant_id is required for cross-plugin write ops replay");
        }
        if (eventId == null) {
            throw new ApiException(400, CrossPluginWriteCode.CROSS_PLUGIN_WRITE_EVENT_NOT_FOUND,
                    "event_id is required");
        }
        String normalizedActor = actorId == null || actorId.isBlank() ? "platform:ops" : actorId.trim();
        String effectiveTrace = traceId != null && !traceId.isBlank()
                ? traceId.trim() : CrossPluginWriteService.currentTraceId();
        String safeReason = reason == null || reason.isBlank() ? "OPS_REPLAY" : truncate(reason.trim(), 255);

        // Phase 1: short tenant transaction to load and verify eligibility (no network I/O).
        CrossPluginWriteEvent.Request request = TenantJpaContext.withTenant(tenantId,
                () -> QuarkusTransaction.requiringNew().call(() -> loadEligibleRequest(tenantId, eventId)));

        if (inboxAlreadyApplied) {
            Instant auditedAt = Instant.now();
            TenantJpaContext.withTenant(tenantId, () -> QuarkusTransaction.requiringNew().call(() -> {
                applyTenantGuc(tenantId);
                String group = consumerGroup(request.targetPlugin());
                EventConsumerCheckpoint.markProcessed(group, request.eventId());
                EventConsumerRetry.delete("consumerGroup = ?1 and eventId = ?2",
                        group, request.eventId());
                auditOpsReplay(tenantId, request, STEP_OPS_REPLAY_RECONCILED, "OK",
                        OpsReplayOutcome.RECONCILED_ALREADY_APPLIED, true,
                        existingAggregateId, null, normalizedActor, effectiveTrace, safeReason, auditedAt);
                return null;
            }));
            recordMetric(request.targetPlugin(), "reconciled");
            LOG.infof("Cross-plugin write ops reconciled (inbox already applied) event_id=%s target=%s actor=%s",
                    request.eventId(), request.targetPlugin(), normalizedActor);
            return new OpsReplayResult(request.eventId(), tenantId, request.targetPlugin(),
                    request.targetEntity(), request.idempotencyKey(), true,
                    OpsReplayOutcome.RECONCILED_ALREADY_APPLIED, existingAggregateId, null,
                    normalizedActor, effectiveTrace, auditedAt);
        }

        // Phase 2: dispatch using the original event_id and idempotency_key.
        // In-process handler runs inside a tenant transaction; SaaS HTTP dispatch
        // runs outside any Core DB transaction.
        Optional<CrossPluginWriteTargetHandler> inProcessHandler = handlerRegistry.find(request.targetPlugin());
        CrossPluginWriteDispatchResult dispatchResult;
        if (inProcessHandler.isPresent()) {
            dispatchResult = TenantJpaContext.withTenant(tenantId,
                    () -> QuarkusTransaction.requiringNew().call(() ->
                            dispatchInProcess(request, inProcessHandler.get())));
        } else {
            dispatchResult = targetDispatcher.dispatch(request);
        }

        // Phase 3: record durable ops replay audit (never auto-flip FAILED -> APPLIED settlement).
        boolean applied = dispatchResult.kind() == CrossPluginWriteDispatchResult.Kind.APPLIED;
        OpsReplayOutcome outcome = applied
                ? OpsReplayOutcome.REPLAYED_APPLIED : OpsReplayOutcome.REPLAYED_FAILED;
        String step = applied ? STEP_OPS_REPLAY_APPLIED : STEP_OPS_REPLAY_FAILED;
        String result = applied ? "OK" : CrossPluginWriteService.RESULT_FAILED;
        String errorCode = applied ? null
                : (dispatchResult.errorCode() == null
                        ? CrossPluginWriteCode.CROSS_PLUGIN_WRITE_APPLY_FAILED
                        : dispatchResult.errorCode());
        Instant auditedAt = Instant.now();

        TenantJpaContext.withTenant(tenantId, () -> QuarkusTransaction.requiringNew().call(() -> {
            applyTenantGuc(tenantId);
            if (applied) {
                String group = consumerGroup(request.targetPlugin());
                EventConsumerCheckpoint.markProcessed(group, request.eventId());
                EventConsumerRetry.delete("consumerGroup = ?1 and eventId = ?2",
                        group, request.eventId());
            }
            auditOpsReplay(tenantId, request, step, result, outcome, false,
                    dispatchResult.aggregateId(), errorCode, normalizedActor, effectiveTrace,
                    safeReason, auditedAt);
            return null;
        }));

        recordMetric(request.targetPlugin(), applied ? "replayed_applied" : "replayed_failed");
        LOG.infof("Cross-plugin write ops replay finished event_id=%s target=%s outcome=%s actor=%s",
                request.eventId(), request.targetPlugin(), outcome, normalizedActor);
        return new OpsReplayResult(request.eventId(), tenantId, request.targetPlugin(),
                request.targetEntity(), request.idempotencyKey(), false, outcome,
                dispatchResult.aggregateId(), errorCode, normalizedActor, effectiveTrace, auditedAt);
    }

    private CrossPluginWriteEvent.Request loadEligibleRequest(UUID tenantId, UUID eventId) {
        applyTenantGuc(tenantId);
        EventOutbox row = EventOutbox.findById(eventId);
        if (row == null || row.tenantId == null || !row.tenantId.equals(tenantId)
                || !OutboxEventType.FORM_ENTITY_WRITE_REQUESTED.wireName().equals(row.eventType)) {
            throw new ApiException(404, CrossPluginWriteCode.CROSS_PLUGIN_WRITE_EVENT_NOT_FOUND,
                    "Cross-plugin write request event was not found");
        }
        CrossPluginWriteEvent.Request request = CrossPluginWriteEvent
                .parseRequest(objectMapper, row.payload)
                .filter(parsed -> tenantId.equals(parsed.tenantId()))
                .orElseThrow(() -> new ApiException(404,
                        CrossPluginWriteCode.CROSS_PLUGIN_WRITE_EVENT_NOT_FOUND,
                        "Cross-plugin write request payload is invalid"));

        EventOutbox settlement = EventOutbox.find(
                        "tenantId = ?1 and aggregateId = ?2 and (eventType = ?3 or eventType = ?4)",
                        tenantId, eventId.toString(),
                        OutboxEventType.FORM_ENTITY_WRITE_APPLIED.wireName(),
                        OutboxEventType.FORM_ENTITY_WRITE_FAILED.wireName())
                .firstResult();

        if (settlement != null && OutboxEventType.FORM_ENTITY_WRITE_APPLIED.wireName()
                .equals(settlement.eventType)) {
            throw new ApiException(409, CrossPluginWriteCode.CROSS_PLUGIN_WRITE_REPLAY_NOT_ELIGIBLE,
                    "Cross-plugin write request is already APPLIED and cannot be replayed",
                    Map.of(CrossPluginWritePayloadKey.EVENT_ID.wireName(), eventId.toString(),
                            CrossPluginWritePayloadKey.STATUS.wireName(),
                            CrossPluginWriteStatus.APPLIED.name()));
        }

        boolean failedSettlement = settlement != null
                && OutboxEventType.FORM_ENTITY_WRITE_FAILED.wireName().equals(settlement.eventType);
        boolean requestDlq = EventOutbox.STATUS_DLQ.equals(row.status);
        boolean retryDlq = EventConsumerRetry.count("eventId = ?1 and status = ?2",
                eventId, EventConsumerRetry.STATUS_DLQ) > 0L;

        if (!failedSettlement && !requestDlq && !retryDlq) {
            throw new ApiException(409, CrossPluginWriteCode.CROSS_PLUGIN_WRITE_REPLAY_NOT_ELIGIBLE,
                    "Only FAILED, ACK_TIMEOUT or DLQ cross-plugin write events can be replayed",
                    Map.of(CrossPluginWritePayloadKey.EVENT_ID.wireName(), eventId.toString(),
                            CrossPluginWritePayloadKey.STATUS.wireName(),
                            CrossPluginWriteStatus.PENDING.name()));
        }
        return request;
    }

    private CrossPluginWriteDispatchResult dispatchInProcess(CrossPluginWriteEvent.Request request,
            CrossPluginWriteTargetHandler handler) {
        applyTenantGuc(request.tenantId());
        CrossPluginWriteCommand command = new CrossPluginWriteCommand(
                request.eventId(), request.tenantId(), request.producer(),
                request.targetPlugin(), request.targetEntity(), request.record(),
                request.idempotencyKey(), request.traceId());
        try {
            Optional<String> aggregateId = handler.apply(command);
            return CrossPluginWriteDispatchResult.applied(aggregateId.orElse(null));
        } catch (CrossPluginWriteException e) {
            return e.retryable()
                    ? CrossPluginWriteDispatchResult.retryable(e.code())
                    : CrossPluginWriteDispatchResult.failed(e.code());
        } catch (RuntimeException e) {
            LOG.warnf("Cross-plugin write ops in-process replay failed event_id=%s target=%s: %s",
                    request.eventId(), request.targetPlugin(), e.getMessage());
            return CrossPluginWriteDispatchResult.retryable(
                    CrossPluginWriteCode.CROSS_PLUGIN_WRITE_APPLY_FAILED);
        }
    }

    private void auditOpsReplay(UUID tenantId, CrossPluginWriteEvent.Request request, String step,
            String result, OpsReplayOutcome outcome, boolean inboxAlreadyApplied,
            String aggregateId, String errorCode, String actorId, String traceId,
            String reason, Instant createdAt) {
        ObjectNode detail = objectMapper.createObjectNode();
        detail.put(CrossPluginWritePayloadKey.EVENT_ID.wireName(), request.eventId().toString());
        detail.put(CrossPluginWritePayloadKey.TARGET_PLUGIN.wireName(), request.targetPlugin());
        detail.put(CrossPluginWritePayloadKey.TARGET_ENTITY.wireName(), request.targetEntity());
        detail.put(CrossPluginWritePayloadKey.IDEMPOTENCY_KEY.wireName(), request.idempotencyKey());
        detail.put(CrossPluginWritePayloadKey.ACTOR_ID.wireName(), actorId);
        detail.put(CrossPluginWritePayloadKey.TRACE_ID.wireName(), traceId == null ? "" : traceId);
        detail.put(CrossPluginWritePayloadKey.INBOX_ALREADY_APPLIED.wireName(), inboxAlreadyApplied);
        detail.put(CrossPluginWritePayloadKey.OUTCOME.wireName(), outcome.name());
        detail.put(CrossPluginWritePayloadKey.REASON.wireName(), reason);
        if (aggregateId != null && !aggregateId.isBlank()) {
            detail.put(CrossPluginWritePayloadKey.AGGREGATE_ID.wireName(), aggregateId);
        }
        if (errorCode != null && !errorCode.isBlank()) {
            detail.put(CrossPluginWritePayloadKey.ERROR_CODE.wireName(), errorCode);
        }

        PluginOperationLog entry = new PluginOperationLog();
        entry.operationId = request.eventId();
        entry.tenantId = tenantId;
        entry.pluginKey = request.targetPlugin();
        entry.operation = CrossPluginWriteService.OPERATION;
        entry.step = step;
        entry.result = result;
        entry.detail = detail;
        entry.createdAt = createdAt;
        operationLogRepository.persist(entry);
    }

    private void recordMetric(String targetPlugin, String outcome) {
        if (meterRegistry == null) {
            return;
        }
        try {
            String target = targetPlugin == null || targetPlugin.isBlank() ? "unknown" : targetPlugin;
            meterRegistry.counter("openerp.cross_plugin_write.ops_replay",
                    "target_plugin", target, "outcome", outcome).increment();
        } catch (RuntimeException e) {
            LOG.debugf("Cross-plugin write ops_replay metric skipped: %s", e.getMessage());
        }
    }

    private void applyTenantGuc(UUID tenantId) {
        entityManager.createNativeQuery(
                        "SELECT set_config('app.current_tenant_id', ?1, true), "
                                + "set_config('app.tenant_id', ?1, true)")
                .setParameter(1, tenantId.toString())
                .getSingleResult();
    }

    private static String consumerGroup(String targetPlugin) {
        String group = "cross-plugin-write-" + (targetPlugin == null ? "unknown" : targetPlugin);
        return group.length() <= MAX_GROUP_LENGTH ? group : group.substring(0, MAX_GROUP_LENGTH);
    }

    private static String truncate(String value, int max) {
        return value.length() > max ? value.substring(0, max) : value;
    }
}
