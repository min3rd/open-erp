package com.vn9melody.openerp.modules.eventhub.crossplugin;

import com.fasterxml.jackson.databind.JsonNode;
import io.micrometer.core.instrument.MeterRegistry;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Instance;
import jakarta.inject.Inject;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;
import org.jboss.logging.Logger;

/**
 * Typed data-plane dispatch for cross-plugin writes (DES-API 1.7 §20.1/§20.3,
 * TASK-641 / ADR-S21-004 1.4 §4.2 #24).
 *
 * <p>The old implementation relayed the command over HTTP to the target's
 * internal entity-write resource. That REST data call-site is removed with the
 * zero-REST data plane. This dispatcher now hands a typed {@link DispatchCommand}
 * to a {@link DispatchTransport} (the gRPC {@code PluginCrossPluginCommandService.Dispatch}
 * contract derived from the canonical {@code cross_plugin_v1.proto}): tenant,
 * producer/target plugin, event id, idempotency key and trace come from the
 * already-verified request, never from a body field or a self-declared header,
 * and no user identity is forwarded.</p>
 *
 * <p>Settlement is unchanged: 2xx-equivalent/duplicate is applied, a structured
 * business rejection is terminal, an unavailable transport is terminal with DLQ,
 * and a transient transport failure is retryable. As required by A1 (M-12
 * Phương án B), a dispatched write is never auto-flipped from {@code FAILED}
 * to {@code OK}; the ack-timeout stays 1800s and idempotency stays per
 * {@code event_id}/{@code idempotency_key}.</p>
 */
@ApplicationScoped
public class CrossPluginWriteTargetDispatcher {

    private static final Logger LOG = Logger.getLogger(CrossPluginWriteTargetDispatcher.class);
    private static final Pattern PLUGIN_KEY = Pattern.compile("[a-z0-9][a-z0-9-]{0,39}");

    /**
     * Typed transport seam. {@code GrpcDispatchTransport} (TASK-644) is the
     * production {@code @ApplicationScoped} bean: it maps {@link DispatchCommand}
     * onto the canonical {@code DispatchRequest} proto and reads a typed
     * {@link DispatchAck} back over the generated gRPC blocking stub. The seam
     * stays transport-agnostic so no REST proxy can be reintroduced.
     */
    public interface DispatchTransport {
        DispatchAck dispatch(DispatchCommand command);
    }

    /** Mirrors proto {@code PluginCrossPluginCommandService.Dispatch} fields. */
    public record DispatchCommand(UUID tenantId, String producerPlugin, String targetPlugin,
                                  String targetEntity, UUID eventId, JsonNode typedRecord,
                                  String idempotencyKey, String traceId) {}

    /**
     * Typed result: no HTTP status/body parsing, no free-form payload map.
     * The {@code failed} flag makes a deterministic business rejection distinct
     * from an applied ack with a null aggregate id (both otherwise carry no
     * status flag), so it cannot be swallowed by the applied branch.
     */
    public record DispatchAck(String code, String aggregateId, boolean duplicate,
                              boolean retryable, boolean unavailable, boolean failed) {
        public static DispatchAck applied(String aggregateId) {
            return new DispatchAck(CrossPluginWriteCode.CROSS_PLUGIN_WRITE_TARGET_APPLIED,
                    aggregateId, false, false, false, false);
        }

        public static DispatchAck duplicate(String aggregateId) {
            return new DispatchAck(CrossPluginWriteCode.CROSS_PLUGIN_WRITE_TARGET_DUPLICATE,
                    aggregateId, true, false, false, false);
        }

        public static DispatchAck failed(String code) {
            return new DispatchAck(code, null, false, false, false, true);
        }

        public static DispatchAck retryable(String code) {
            return new DispatchAck(code, null, false, true, false, false);
        }

        public static DispatchAck unavailable(String code) {
            return new DispatchAck(code, null, false, false, true, false);
        }
    }

    @Inject
    Instance<DispatchTransport> transports;

    @Inject
    MeterRegistry meterRegistry;

    /** Test seam (mirrors the catalog consumers' setters); production uses CDI. */
    volatile DispatchTransport transportOverride;

    public void setTransportOverride(DispatchTransport transportOverride) {
        this.transportOverride = transportOverride;
    }

    public CrossPluginWriteDispatchResult dispatch(CrossPluginWriteEvent.Request request) {
        if (request == null || request.targetPlugin() == null
                || !PLUGIN_KEY.matcher(request.targetPlugin()).matches()) {
            recordDispatch("unknown", "unavailable", 0L);
            return CrossPluginWriteDispatchResult.unavailable(
                    CrossPluginWriteCode.CROSS_PLUGIN_WRITE_TARGET_NOT_FOUND);
        }
        String targetPlugin = request.targetPlugin();
        long startNanos = System.nanoTime();
        DispatchTransport transport = resolveTransport();
        if (transport == null) {
            // Fail closed: no gRPC data plane, never fall back to REST.
            LOG.warnf("Cross-plugin gRPC dispatch unavailable event_id=%s target=%s",
                    request.eventId(), targetPlugin);
            CrossPluginWriteDispatchResult result = CrossPluginWriteDispatchResult.retryable(
                    CrossPluginWriteCode.CROSS_PLUGIN_WRITE_TARGET_UNAVAILABLE);
            recordDispatch(targetPlugin, result.kind().name().toLowerCase(),
                    System.nanoTime() - startNanos);
            return result;
        }
        DispatchCommand command = new DispatchCommand(
                request.tenantId(), request.producer(), targetPlugin, request.targetEntity(),
                request.eventId(), request.record(), request.idempotencyKey(), request.traceId());
        CrossPluginWriteDispatchResult result;
        try {
            result = classify(transport.dispatch(command));
        } catch (RuntimeException e) {
            LOG.warnf("Cross-plugin write target dispatch failed event_id=%s target=%s: %s",
                    request.eventId(), targetPlugin, e.getMessage());
            result = CrossPluginWriteDispatchResult.retryable(
                    CrossPluginWriteCode.CROSS_PLUGIN_WRITE_TARGET_UNAVAILABLE);
        }
        recordDispatch(targetPlugin, result.kind().name().toLowerCase(),
                System.nanoTime() - startNanos);
        return result;
    }

    private DispatchTransport resolveTransport() {
        if (transportOverride != null) {
            return transportOverride;
        }
        return transports == null || transports.isUnsatisfied() ? null : transports.get();
    }

    private void recordDispatch(String targetPlugin, String status, long durationNanos) {
        if (meterRegistry == null) {
            return;
        }
        try {
            meterRegistry.counter("openerp.cross_plugin_write.dispatch",
                    "target_plugin", targetPlugin, "mode", "grpc", "status", status).increment();
            meterRegistry.timer("openerp.cross_plugin_write.dispatch_duration_seconds",
                    "target_plugin", targetPlugin, "mode", "grpc")
                    .record(Math.max(0L, durationNanos), TimeUnit.NANOSECONDS);
        } catch (RuntimeException e) {
            LOG.debugf("Cross-plugin write dispatch metric skipped: %s", e.getMessage());
        }
    }

    private CrossPluginWriteDispatchResult classify(DispatchAck ack) {
        if (ack == null) {
            return CrossPluginWriteDispatchResult.retryable(
                    CrossPluginWriteCode.CROSS_PLUGIN_WRITE_TARGET_UNAVAILABLE);
        }
        if (ack.duplicate()) {
            return CrossPluginWriteDispatchResult.applied(ack.aggregateId());
        }
        if (ack.retryable()) {
            return CrossPluginWriteDispatchResult.retryable(
                    ack.code() == null ? CrossPluginWriteCode.CROSS_PLUGIN_WRITE_TARGET_UNAVAILABLE
                            : ack.code());
        }
        if (ack.unavailable()) {
            return CrossPluginWriteDispatchResult.unavailable(
                    ack.code() == null ? CrossPluginWriteCode.CROSS_PLUGIN_WRITE_TARGET_UNAVAILABLE
                            : ack.code());
        }
        if (ack.failed()) {
            // Terminal business rejection: settle FAILED, no retry and no DLQ.
            return CrossPluginWriteDispatchResult.failed(
                    ack.code() == null ? CrossPluginWriteCode.CROSS_PLUGIN_WRITE_PAYLOAD_INVALID
                            : ack.code());
        }
        // The only flagless factory is applied(); keep the code check as a
        // guard so an untyped ack can never silently fall into the applied path.
        return CrossPluginWriteCode.CROSS_PLUGIN_WRITE_TARGET_APPLIED.equals(ack.code())
                ? CrossPluginWriteDispatchResult.applied(ack.aggregateId())
                : CrossPluginWriteDispatchResult.failed(
                        ack.code() == null ? CrossPluginWriteCode.CROSS_PLUGIN_WRITE_PAYLOAD_INVALID
                                : ack.code());
    }
}
