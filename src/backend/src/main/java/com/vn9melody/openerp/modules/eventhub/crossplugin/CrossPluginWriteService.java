package com.vn9melody.openerp.modules.eventhub.crossplugin;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.vn9melody.openerp.core.api.ApiException;
import com.vn9melody.openerp.core.api.ErrorCode;
import com.vn9melody.openerp.core.registry.EntityRegistryService;
import com.vn9melody.openerp.modules.eventhub.outbox.EventOutbox;
import com.vn9melody.openerp.modules.eventhub.outbox.OutboxEventType;
import com.vn9melody.openerp.modules.eventhub.outbox.OutboxService;
import com.vn9melody.openerp.modules.plugin.model.PluginOperationLog;
import com.vn9melody.openerp.modules.plugin.repository.PluginOperationLogRepository;
import io.micrometer.core.instrument.MeterRegistry;
import io.opentelemetry.api.trace.Span;
import io.opentelemetry.api.trace.SpanContext;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.transaction.Transactional;
import java.sql.SQLException;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Pattern;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

/**
 * Producer side of the asynchronous cross-plugin write contract (TASK-610).
 *
 * <p>The outbox row is written in the caller's business transaction, so a
 * rolled-back form submission never leaves a ghost event. No REST call is made
 * to the target plugin; delivery happens through the outbox relay/Kafka.</p>
 */
@ApplicationScoped
public class CrossPluginWriteService {

    public static final String OPERATION = "CROSS_PLUGIN_WRITE";
    public static final String STEP_REQUEST_ACCEPTED = "REQUEST_ACCEPTED";
    public static final String STEP_REQUEST_DUPLICATE = "REQUEST_DUPLICATE";
    public static final String STEP_REQUEST_DENIED = "REQUEST_DENIED";
    public static final String STEP_APPLIED = "APPLIED";
    public static final String STEP_FAILED = "FAILED";
    public static final String STEP_SETTLE_DUPLICATE = "SETTLE_DUPLICATE";

    /** {@code plugin_operation_logs.result} value for a rejected request. */
    public static final String RESULT_FAILED = "FAILED";
    /** Placeholder used when a denied caller has no authenticated plugin identity. */
    public static final String PLUGIN_KEY_UNAUTHENTICATED = "unauthenticated";
    public static final String DENY_REASON_FANOUT_TOKEN = "FANOUT_TOKEN_FORBIDDEN";
    public static final String DENY_REASON_TENANT_HEADER_MISMATCH = "TENANT_HEADER_MISMATCH";
    public static final String DENY_REASON_SOURCE_HEADER_MISMATCH = "SOURCE_HEADER_MISMATCH";
    public static final String AUDIT_DECISION_KEY = CrossPluginWritePayloadKey.DECISION.wireName();
    public static final String AUDIT_DECISION_DENY = "DENY";
    public static final String AUDIT_REASON_KEY = CrossPluginWritePayloadKey.REASON.wireName();
    public static final String AUDIT_CODE_KEY = CrossPluginWritePayloadKey.CODE.wireName();
    public static final String AUDIT_TRACE_KEY = CrossPluginWritePayloadKey.TRACE.wireName();

    private static final Logger LOG = Logger.getLogger(CrossPluginWriteService.class);
    private static final Pattern PLUGIN_KEY = Pattern.compile("[a-z0-9][a-z0-9-]{0,39}");
    private static final int MAX_IDEMPOTENCY_KEY_LENGTH = 160;

    @Inject
    OutboxService outboxService;

    @Inject
    EntityRegistryService entityRegistryService;

    @Inject
    ObjectMapper objectMapper;

    @Inject
    MeterRegistry meterRegistry;

    @Inject
    PluginOperationLogRepository operationLogRepository;

    @Inject
    EntityManager entityManager;

    @Inject
    CrossPluginWriteSettlementAudit settlementAudit;

    @Inject
    CrossPluginWriteAuthorizationService authorizationService;

    @ConfigProperty(name = "openerp.cross-plugin-write.enabled", defaultValue = "true")
    boolean featureEnabled;

    public record Accepted(UUID eventId, boolean created) {
    }

    /** Feature and outbox must both be enabled; otherwise the producer fails closed. */
    public boolean enabled() {
        return featureEnabled && outboxService.enabled();
    }

    public boolean featureEnabled() {
        return featureEnabled;
    }

    /**
     * Enqueues a {@code form.entity.write.requested} event in the current
     * transaction. Duplicate idempotency keys return the original event.
     */
    @Transactional
    public Accepted request(UUID tenantId, String producerPlugin, String targetPlugin,
            String targetEntity, JsonNode record, String idempotencyKey) {
        requireEnabled();
        requireTenant(tenantId);
        requirePluginKey(producerPlugin, "producer");
        requirePluginKey(targetPlugin, "target_plugin");
        if (producerPlugin.equals(targetPlugin)) {
            throw new ApiException(400, CrossPluginWriteCode.CROSS_PLUGIN_WRITE_SAME_PLUGIN,
                    "Cross-plugin writes must target a different plugin");
        }
        if (targetEntity == null || targetEntity.isBlank()) {
            throw new ApiException(400, CrossPluginWriteCode.CROSS_PLUGIN_WRITE_TARGET_REQUIRED,
                    "target_entity is required");
        }
        if (record == null || !record.isObject() || record.isEmpty()) {
            throw new ApiException(400, CrossPluginWriteCode.CROSS_PLUGIN_WRITE_INVALID_REQUEST,
                    "record must be a non-empty JSON object");
        }
        requireIdempotencyKey(idempotencyKey);
        requireTenantScopedTarget(targetPlugin, targetEntity);
        applyTenantGuc(tenantId);
        // HANDOFF-S21-026 M-11: the target manifest is the authorization
        // source. No grant or an out-of-allowlist field is a 403 with a durable
        // DENY audit row and no outbox event.
        authorizationService.authorize(tenantId, producerPlugin, targetPlugin, targetEntity, record);

        UUID eventId = UUID.randomUUID();
        CrossPluginWriteEvent.Request request = new CrossPluginWriteEvent.Request(
                CrossPluginWriteEvent.CURRENT_EVENT_VERSION, eventId, tenantId,
                producerPlugin, targetPlugin, targetEntity, record, idempotencyKey, currentTraceId());
        // Use the contract event id as the outbox row id: the Kafka header,
        // payload event_id and consumer checkpoint must all agree.
        UUID persistedId = outboxService.enqueue(eventId, tenantId,
                OutboxEventType.FORM_ENTITY_WRITE_REQUESTED, "cross-plugin-write", eventId.toString(),
                CrossPluginWriteEvent.toPayload(objectMapper, request), idempotencyKey);
        if (persistedId != null) {
            audit(persistedId, tenantId, targetPlugin, STEP_REQUEST_ACCEPTED, "OK",
                    detail(persistedId, null, request, null));
            count("openerp.cross_plugin_write.requested", "producer", producerPlugin,
                    "target_plugin", targetPlugin, "status", "accepted");
            return new Accepted(persistedId, true);
        }

        EventOutbox existing = EventOutbox.find("idempotencyKey", idempotencyKey).firstResult();
        if (existing == null || existing.tenantId == null || !existing.tenantId.equals(tenantId)) {
            // RLS/tenant isolation hides a row of another tenant; never reuse it.
            throw new ApiException(409, CrossPluginWriteCode.CROSS_PLUGIN_WRITE_IDEMPOTENCY_CONFLICT,
                    "Idempotency key is already used by another event");
        }
        if (!OutboxEventType.FORM_ENTITY_WRITE_REQUESTED.wireName().equals(existing.eventType)
                || !sameRequest(existing, targetPlugin, targetEntity)) {
            throw new ApiException(409, CrossPluginWriteCode.CROSS_PLUGIN_WRITE_IDEMPOTENCY_CONFLICT,
                    "Idempotency key is already used by a different cross-plugin write");
        }
        audit(existing.id, tenantId, targetPlugin, STEP_REQUEST_DUPLICATE, "OK",
                detail(existing.id, null, request, null));
        count("openerp.cross_plugin_write.requested", "producer", producerPlugin,
                "target_plugin", targetPlugin, "status", "duplicate");
        return new Accepted(existing.id, false);
    }

    /** Emits {@code form.entity.write.applied} for an already-persisted request. */
    @Transactional
    public Accepted applied(UUID tenantId, String targetPlugin, UUID requestEventId, String aggregateId) {
        return settle(tenantId, targetPlugin, requestEventId, OutboxEventType.FORM_ENTITY_WRITE_APPLIED,
                aggregateId, null);
    }

    /** Emits {@code form.entity.write.failed} for an already-persisted request. */
    @Transactional
    public Accepted failed(UUID tenantId, String targetPlugin, UUID requestEventId, String errorCode) {
        return settle(tenantId, targetPlugin, requestEventId, OutboxEventType.FORM_ENTITY_WRITE_FAILED,
                null, errorCode == null || errorCode.isBlank()
                        ? CrossPluginWriteCode.CROSS_PLUGIN_WRITE_APPLY_FAILED : errorCode);
    }

    /**
     * Emits the applied acknowledgement from an already-consumed event payload.
     * Target plugins (and the Core in-process consumer) must not need the
     * producer's outbox row, which may be purged by retention or live in
     * another deployment's database.
     */
    @Transactional
    public Accepted appliedFromEvent(UUID tenantId, String targetPlugin,
            CrossPluginWriteEvent.Request request, String aggregateId) {
        return settleFromRequest(tenantId, targetPlugin, request,
                OutboxEventType.FORM_ENTITY_WRITE_APPLIED, aggregateId, null);
    }

    /** Failure counterpart of {@link #appliedFromEvent}. */
    @Transactional
    public Accepted failedFromEvent(UUID tenantId, String targetPlugin,
            CrossPluginWriteEvent.Request request, String errorCode) {
        return settleFromRequest(tenantId, targetPlugin, request,
                OutboxEventType.FORM_ENTITY_WRITE_FAILED, null,
                errorCode == null || errorCode.isBlank()
                        ? CrossPluginWriteCode.CROSS_PLUGIN_WRITE_APPLY_FAILED : errorCode);
    }

    /** Fail-closed registry check shared with the consumer. */
    public boolean targetRegistered(String targetPlugin, String targetEntity) {
        return entityRegistryService.lookup("plugin:" + targetPlugin + "." + targetEntity)
                .filter(lookup -> targetPlugin.equals(lookup.pluginId()))
                .filter(lookup -> "TENANT".equalsIgnoreCase(lookup.storageType()))
                .isPresent();
    }

    /**
     * Appends a security DENY row for a rejected internal call (BUG-326).
     *
     * <p>The endpoint throws a 403 immediately after this call and that rolls
     * back the request transaction, so the audit must commit on its own:
     * {@code REQUIRES_NEW} suspends the caller transaction and keeps the deny
     * trail durable. Only authenticated service-token claims may be recorded as
     * tenant/plugin identity; a caller without a valid identity is logged as
     * tenant-less and plugin {@link #PLUGIN_KEY_UNAUTHENTICATED}, never from a
     * spoofable header.</p>
     */
    @Transactional(Transactional.TxType.REQUIRES_NEW)
    public void auditRequestDenied(UUID tenantId, String pluginKey, String reason, String code) {
        ObjectNode detail = objectMapper.createObjectNode();
        detail.put(CrossPluginWritePayloadKey.DECISION.wireName(), AUDIT_DECISION_DENY);
        detail.put(CrossPluginWritePayloadKey.REASON.wireName(), reason);
        detail.put(CrossPluginWritePayloadKey.CODE.wireName(), code);
        // Trace is always present in the denial record; empty means no valid span.
        String traceId = currentTraceId();
        detail.put(CrossPluginWritePayloadKey.TRACE.wireName(), traceId == null ? "" : traceId);

        PluginOperationLog entry = new PluginOperationLog();
        entry.operationId = UUID.randomUUID();
        entry.tenantId = tenantId;
        entry.pluginKey = pluginKey == null || pluginKey.isBlank()
                ? PLUGIN_KEY_UNAUTHENTICATED : pluginKey;
        entry.operation = OPERATION;
        entry.step = STEP_REQUEST_DENIED;
        entry.result = RESULT_FAILED;
        entry.detail = detail;
        entry.createdAt = Instant.now();
        operationLogRepository.persist(entry);
    }

    private Accepted settle(UUID tenantId, String targetPlugin, UUID requestEventId,
            OutboxEventType type, String aggregateId, String errorCode) {
        requireEnabled();
        requireTenant(tenantId);
        requirePluginKey(targetPlugin, "target_plugin");
        if (requestEventId == null) {
            throw new ApiException(400, CrossPluginWriteCode.CROSS_PLUGIN_WRITE_EVENT_NOT_FOUND,
                    "request event id is required");
        }
        applyTenantGuc(tenantId);
        EventOutbox requestRow = EventOutbox.findById(requestEventId);
        // Explicit tenant check: the test/dev session user is the schema owner,
        // so RLS alone is not enough to hide another tenant's row.
        if (requestRow == null || requestRow.tenantId == null || !requestRow.tenantId.equals(tenantId)
                || !OutboxEventType.FORM_ENTITY_WRITE_REQUESTED.wireName().equals(requestRow.eventType)) {
            throw new ApiException(404, CrossPluginWriteCode.CROSS_PLUGIN_WRITE_EVENT_NOT_FOUND,
                    "Cross-plugin write request was not found");
        }
        CrossPluginWriteEvent.Request request = CrossPluginWriteEvent
                .parseRequest(objectMapper, requestRow.payload)
                .filter(parsed -> tenantId.equals(parsed.tenantId()))
                .orElseThrow(() -> new ApiException(404, CrossPluginWriteCode.CROSS_PLUGIN_WRITE_EVENT_NOT_FOUND,
                        "Cross-plugin write request was not found"));
        return settleFromRequest(tenantId, targetPlugin, request, type, aggregateId, errorCode);
    }

    private Accepted settleFromRequest(UUID tenantId, String targetPlugin,
            CrossPluginWriteEvent.Request request, OutboxEventType type,
            String aggregateId, String errorCode) {
        requireEnabled();
        requireTenant(tenantId);
        requirePluginKey(targetPlugin, "target_plugin");
        if (request == null || request.eventId() == null || !tenantId.equals(request.tenantId())) {
            throw new ApiException(404, CrossPluginWriteCode.CROSS_PLUGIN_WRITE_EVENT_NOT_FOUND,
                    "Cross-plugin write request was not found");
        }
        if (!targetPlugin.equals(request.targetPlugin())) {
            throw new ApiException(403, CrossPluginWriteCode.CROSS_PLUGIN_WRITE_NOT_TARGET,
                    "Only the target plugin can settle this request");
        }
        applyTenantGuc(tenantId);
        UUID requestEventId = request.eventId();

        // One settlement per request, even when the target applier, the HTTP
        // dispatcher and the ack-timeout job race. Check first so an expected
        // duplicate stays a cheap no-op; the unique partial index added by
        // V11.0.4 is the final arbiter if two writers pass this check together.
        EventOutbox existingSettlement = findSettlement(tenantId, requestEventId);
        if (existingSettlement != null) {
            if (type.wireName().equals(existingSettlement.eventType)) {
                audit(requestEventId, tenantId, targetPlugin, STEP_SETTLE_DUPLICATE, "OK",
                        detail(existingSettlement.id, requestEventId, request, errorCode));
                count("openerp.cross_plugin_write.settled", "target_plugin", targetPlugin,
                        "status", "duplicate");
                return new Accepted(existingSettlement.id, false);
            }
            auditSettlementConflict(requestEventId, tenantId, targetPlugin,
                    request.idempotencyKey(), existingSettlement.eventType, type.wireName());
            throw new ApiException(409, CrossPluginWriteCode.CROSS_PLUGIN_WRITE_ALREADY_SETTLED,
                    "Cross-plugin write request was already settled");
        }

        String idempotencyKey = "cross-plugin-write:" + type.wireName() + ":" + requestEventId;
        ObjectNode payload = type == OutboxEventType.FORM_ENTITY_WRITE_APPLIED
                ? CrossPluginWriteEvent.toPayload(objectMapper, new CrossPluginWriteEvent.Applied(
                        CrossPluginWriteEvent.CURRENT_EVENT_VERSION, requestEventId, tenantId,
                        request.targetPlugin(), request.targetEntity(),
                        aggregateId, request.idempotencyKey()))
                : CrossPluginWriteEvent.toPayload(objectMapper, new CrossPluginWriteEvent.Failed(
                        CrossPluginWriteEvent.CURRENT_EVENT_VERSION, requestEventId, tenantId,
                        request.targetPlugin(), request.targetEntity(),
                        errorCode, request.idempotencyKey()));

        UUID persistedId;
        try {
            // M-13: insert with ON CONFLICT DO NOTHING so two racing writers
            // (target applier vs ack-timeout job) never surface a 23505/500.
            // Zero rows means another settlement already exists; reload it and
            // map same-type to an idempotent 200 and different-type to 409.
            persistedId = insertSettlement(tenantId, type, requestEventId, payload, idempotencyKey);
        } catch (RuntimeException e) {
            if (isSettlementUniqueViolation(e)) {
                EventOutbox raced = findSettlement(tenantId, requestEventId);
                if (raced != null && type.wireName().equals(raced.eventType)) {
                    audit(requestEventId, tenantId, targetPlugin, STEP_SETTLE_DUPLICATE, "OK",
                            detail(raced.id, requestEventId, request, errorCode));
                    count("openerp.cross_plugin_write.settled", "target_plugin", targetPlugin,
                            "status", "duplicate");
                    return new Accepted(raced.id, false);
                }
                auditSettlementConflict(requestEventId, tenantId, targetPlugin,
                        request.idempotencyKey(),
                        raced == null ? null : raced.eventType, type.wireName());
                throw new ApiException(409, CrossPluginWriteCode.CROSS_PLUGIN_WRITE_ALREADY_SETTLED,
                        "Cross-plugin write request was already settled");
            }
            throw e;
        }
        if (persistedId != null) {
            String step = type == OutboxEventType.FORM_ENTITY_WRITE_APPLIED
                    ? STEP_APPLIED : STEP_FAILED;
            audit(requestEventId, tenantId, targetPlugin, step, "OK",
                    detail(persistedId, requestEventId, request, errorCode));
            count("openerp.cross_plugin_write.settled", "target_plugin", targetPlugin,
                    "status", type == OutboxEventType.FORM_ENTITY_WRITE_APPLIED ? "applied" : "failed");
            return new Accepted(persistedId, true);
        }
        EventOutbox existing = findSettlement(tenantId, requestEventId);
        if (existing == null) {
            existing = EventOutbox.find("idempotencyKey", idempotencyKey).firstResult();
        }
        if (existing == null || existing.tenantId == null || !existing.tenantId.equals(tenantId)) {
            throw new ApiException(409, CrossPluginWriteCode.CROSS_PLUGIN_WRITE_IDEMPOTENCY_CONFLICT,
                    "Settlement idempotency key belongs to another tenant");
        }
        if (type.wireName().equals(existing.eventType)) {
            audit(requestEventId, tenantId, targetPlugin, STEP_SETTLE_DUPLICATE, "OK",
                    detail(existing.id, requestEventId, request, errorCode));
            count("openerp.cross_plugin_write.settled", "target_plugin", targetPlugin,
                    "status", "duplicate");
            return new Accepted(existing.id, false);
        }
        auditSettlementConflict(requestEventId, tenantId, targetPlugin,
                request.idempotencyKey(), existing.eventType, type.wireName());
        throw new ApiException(409, CrossPluginWriteCode.CROSS_PLUGIN_WRITE_ALREADY_SETTLED,
                "Cross-plugin write request was already settled");
    }

    /**
     * Inserts one settlement row, ignoring any unique conflict (settlement
     * partial index or settlement idempotency key) and returning {@code null}
     * when another writer won. Runs as a native statement so the loser is not
     * left with a failed Hibernate persistence context.
     */
    private UUID insertSettlement(UUID tenantId, OutboxEventType type, UUID requestEventId,
            ObjectNode payload, String idempotencyKey) {
        String trace = currentTraceId();
        @SuppressWarnings("unchecked")
        java.util.List<Object> rows = entityManager.createNativeQuery("""
                        INSERT INTO event_outbox
                            (id, tenant_id, event_type, aggregate_type, aggregate_id, payload,
                             idempotency_key, status, attempts, next_attempt_at, created_at, trace_id)
                        VALUES (gen_random_uuid(), ?1, ?2, 'cross-plugin-write', ?3,
                                CAST(?4 AS jsonb), ?5, 'PENDING', 0, CURRENT_TIMESTAMP,
                                CURRENT_TIMESTAMP, ?6)
                        ON CONFLICT DO NOTHING
                        RETURNING id
                        """)
                .setParameter(1, tenantId)
                .setParameter(2, type.wireName())
                .setParameter(3, requestEventId.toString())
                .setParameter(4, payload.toString())
                .setParameter(5, idempotencyKey)
                .setParameter(6, trace == null ? "" : trace)
                .getResultList();
        if (rows.isEmpty()) {
            return null;
        }
        Object value = rows.get(0);
        return value instanceof UUID uuid ? uuid : UUID.fromString(String.valueOf(value));
    }

    /** Settlement row of a request, if any (applied or failed). */
    private EventOutbox findSettlement(UUID tenantId, UUID requestEventId) {
        return EventOutbox.find("tenantId = ?1 and aggregateId = ?2 and (eventType = ?3 or eventType = ?4)",
                        tenantId, requestEventId.toString(),
                        OutboxEventType.FORM_ENTITY_WRITE_APPLIED.wireName(),
                        OutboxEventType.FORM_ENTITY_WRITE_FAILED.wireName())
                .firstResult();
    }

    /**
     * True when the failure chain is the settlement unique-index violation
     * (SQLSTATE 23505 on {@code uq_event_outbox_cross_plugin_settlement}).
     */
    private static boolean isSettlementUniqueViolation(Throwable failure) {
        Throwable cause = failure;
        while (cause != null) {
            if (cause instanceof SQLException sql
                    && "23505".equals(sql.getSQLState())
                    && sql.getMessage() != null
                    && sql.getMessage().contains("uq_event_outbox_cross_plugin_settlement")) {
                return true;
            }
            cause = cause.getCause() == cause ? null : cause.getCause();
        }
        return false;
    }

    /**
     * Conflict audit must never replace the 409 with a 500. In the rare
     * lost-race path the current persistence context is already failed; the
     * REQUIRES_NEW audit usually still commits, but a failure is logged instead
     * of masking the conflict.
     */
    private void auditSettlementConflict(UUID requestEventId, UUID tenantId, String targetPlugin,
            String idempotencyKey, String existingType, String attemptedType) {
        try {
            settlementAudit.settlementConflict(requestEventId, tenantId, targetPlugin,
                    idempotencyKey, existingType, attemptedType);
        } catch (RuntimeException e) {
            LOG.warnf("Cross-plugin write settlement conflict audit failed event_id=%s: %s",
                    requestEventId, e.getMessage());
        }
    }

    /** Feature flag + outbox check; producers and status reads fail closed. */
    public void requireEnabled() {
        if (!featureEnabled) {
            throw new ApiException(503, CrossPluginWriteCode.CROSS_PLUGIN_WRITE_DISABLED,
                    "Cross-plugin write events are disabled");
        }
        if (!outboxService.enabled()) {
            throw new ApiException(503, CrossPluginWriteCode.CROSS_PLUGIN_WRITE_OUTBOX_DISABLED,
                    "The transactional outbox is disabled; cross-plugin writes require it");
        }
    }

    private void requireTenant(UUID tenantId) {
        if (tenantId == null) {
            throw new ApiException(400, ErrorCode.TENANT_CONTEXT_REQUIRED,
                    "An authenticated tenant is required for cross-plugin writes");
        }
    }

    private void requirePluginKey(String pluginKey, String field) {
        if (pluginKey == null || !PLUGIN_KEY.matcher(pluginKey).matches()) {
            throw new ApiException(400, CrossPluginWriteCode.CROSS_PLUGIN_WRITE_INVALID_REQUEST,
                    field + " is not a valid plugin key");
        }
    }

    private void requireIdempotencyKey(String idempotencyKey) {
        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            throw new ApiException(400, CrossPluginWriteCode.CROSS_PLUGIN_WRITE_IDEMPOTENCY_KEY_REQUIRED,
                    "idempotency_key is required");
        }
        if (idempotencyKey.length() > MAX_IDEMPOTENCY_KEY_LENGTH) {
            throw new ApiException(400, CrossPluginWriteCode.CROSS_PLUGIN_WRITE_IDEMPOTENCY_KEY_TOO_LONG,
                    "idempotency_key is too long");
        }
    }

    private void requireTenantScopedTarget(String targetPlugin, String targetEntity) {
        Optional<EntityRegistryService.Lookup> lookup = entityRegistryService
                .lookup("plugin:" + targetPlugin + "." + targetEntity);
        if (lookup.isEmpty() || !targetPlugin.equals(lookup.get().pluginId())) {
            throw new ApiException(404, CrossPluginWriteCode.CROSS_PLUGIN_WRITE_TARGET_NOT_FOUND,
                    "Target entity is not registered: " + targetPlugin + "." + targetEntity);
        }
        if (!"TENANT".equalsIgnoreCase(lookup.get().storageType())) {
            throw new ApiException(400, CrossPluginWriteCode.CROSS_PLUGIN_WRITE_TARGET_NOT_TENANT_SCOPED,
                    "Cross-plugin writes are only allowed for TENANT-scoped entities");
        }
    }

    private void applyTenantGuc(UUID tenantId) {
        entityManager.createNativeQuery(
                        "SELECT set_config('app.current_tenant_id', ?1, true), "
                                + "set_config('app.tenant_id', ?1, true)")
                .setParameter(1, tenantId.toString())
                .getSingleResult();
    }

    private boolean sameRequest(EventOutbox event, String targetPlugin, String targetEntity) {
        // The payload was persisted by this service in the same tenant scope. A
        // malformed legacy row is never silently reused.
        return CrossPluginWriteEvent.parseRequest(objectMapper, event.payload)
                .map(request -> targetPlugin.equals(request.targetPlugin())
                        && targetEntity.equals(request.targetEntity()))
                .orElse(false);
    }

    private ObjectNode detail(UUID eventId, UUID requestEventId,
            CrossPluginWriteEvent.Request request, String errorCode) {
        ObjectNode detail = objectMapper.createObjectNode();
        detail.put(CrossPluginWritePayloadKey.EVENT_ID.wireName(), eventId.toString());
        if (requestEventId != null) {
            detail.put(CrossPluginWritePayloadKey.REQUEST_EVENT_ID.wireName(), requestEventId.toString());
        }
        detail.put(CrossPluginWritePayloadKey.TARGET_PLUGIN.wireName(), request.targetPlugin());
        detail.put(CrossPluginWritePayloadKey.TARGET_ENTITY.wireName(), request.targetEntity());
        detail.put(CrossPluginWritePayloadKey.IDEMPOTENCY_KEY.wireName(), request.idempotencyKey());
        if (errorCode != null) {
            detail.put(CrossPluginWritePayloadKey.ERROR_CODE.wireName(), errorCode);
        }
        return detail;
    }

    private void audit(UUID operationId, UUID tenantId, String pluginKey, String step,
            String result, JsonNode detail) {
        PluginOperationLog entry = new PluginOperationLog();
        entry.operationId = operationId;
        entry.tenantId = tenantId;
        entry.pluginKey = pluginKey;
        entry.operation = OPERATION;
        entry.step = step;
        entry.result = result;
        entry.detail = detail;
        entry.createdAt = Instant.now();
        operationLogRepository.persist(entry);
    }

    private void count(String name, String... tags) {
        try {
            meterRegistry.counter(name, tags).increment();
        } catch (RuntimeException e) {
            // Metrics must never break the business path.
            LOG.debugf("Cross-plugin write metric skipped: %s", e.getMessage());
        }
    }

    static String currentTraceId() {
        SpanContext spanContext = Span.current().getSpanContext();
        if (!spanContext.isValid()) {
            return null;
        }
        String traceId = spanContext.getTraceId();
        return traceId == null || traceId.isBlank() ? null : traceId;
    }
}
