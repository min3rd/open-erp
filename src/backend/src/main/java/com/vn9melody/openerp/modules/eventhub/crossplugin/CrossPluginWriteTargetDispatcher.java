package com.vn9melody.openerp.modules.eventhub.crossplugin;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.vn9melody.openerp.core.api.ApiException;
import com.vn9melody.openerp.modules.plugin.api.PluginErrorCode;
import com.vn9melody.openerp.modules.plugin.service.PluginRuntimeGatewayService;
import io.micrometer.core.instrument.MeterRegistry;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;
import org.jboss.logging.Logger;

/**
 * SaaS target dispatch for cross-plugin writes (DES-ARCH 0.9 §16.4).
 *
 * <p>Core calls the target plugin's internal applier through
 * {@link PluginRuntimeGatewayService#forward}; the gateway mints the
 * {@code PLUGIN_SERVICE} token for the target/tenant, so there is no
 * plugin-to-plugin REST and no static token. The target plugin validates and
 * writes its own schema; Core never builds SQL for it and never logs the
 * record.</p>
 *
 * <p>Classification follows the contract: 2xx (or an idempotent duplicate)
 * is applied, structured 4xx is a terminal business failure, 404/405 without
 * a target error envelope is an unavailable endpoint (DLQ), and
 * 408/429/5xx/transport failures are retryable.</p>
 */
@ApplicationScoped
public class CrossPluginWriteTargetDispatcher {

    private static final Logger LOG = Logger.getLogger(CrossPluginWriteTargetDispatcher.class);
    private static final Pattern PLUGIN_KEY = Pattern.compile("[a-z0-9][a-z0-9-]{0,39}");
    private static final String CONTENT_TYPE_JSON = "application/json";

    @Inject
    PluginRuntimeGatewayService gateway;

    @Inject
    ObjectMapper objectMapper;

    @Inject
    MeterRegistry meterRegistry;

    public CrossPluginWriteDispatchResult dispatch(CrossPluginWriteEvent.Request request) {
        if (request == null || request.targetPlugin() == null
                || !PLUGIN_KEY.matcher(request.targetPlugin()).matches()) {
            recordDispatch("unknown", "unavailable", 0L);
            return CrossPluginWriteDispatchResult.unavailable(
                    CrossPluginWriteCode.CROSS_PLUGIN_WRITE_TARGET_NOT_FOUND);
        }
        String targetPlugin = request.targetPlugin();
        long startNanos = System.nanoTime();
        byte[] body;
        try {
            body = objectMapper.writeValueAsBytes(CrossPluginWriteEvent.toPayload(objectMapper, request));
        } catch (Exception e) {
            // A request that cannot be serialized is a producer/data bug, not a
            // target outage: fail permanently instead of retrying forever.
            LOG.errorf("Cross-plugin write payload could not be serialized event_id=%s: %s",
                    request.eventId(), e.getMessage());
            recordDispatch(targetPlugin, "failed", System.nanoTime() - startNanos);
            return CrossPluginWriteDispatchResult.failed(
                    CrossPluginWriteCode.CROSS_PLUGIN_WRITE_PAYLOAD_INVALID);
        }
        CrossPluginWriteDispatchResult result;
        try {
            // M-10: only the dispatcher may mint the dispatch token. The
            // dedicated method never forwards a caller identity or user
            // headers, unlike the public runtime path.
            PluginRuntimeGatewayService.GatewayResponse response = gateway.forwardInternalCommand(
                    request.tenantId(), targetPlugin, request.eventId(),
                    CONTENT_TYPE_JSON, body);
            result = classify(response.status(), response.body());
        } catch (ApiException e) {
            result = classifyGatewayFailure(e);
        } catch (RuntimeException e) {
            LOG.warnf("Cross-plugin write target dispatch failed event_id=%s target=%s: %s",
                    request.eventId(), targetPlugin, e.getMessage());
            result = CrossPluginWriteDispatchResult.retryable(
                    CrossPluginWriteCode.CROSS_PLUGIN_WRITE_TARGET_UNAVAILABLE);
        }
        recordDispatch(targetPlugin, result.kind().name().toLowerCase(), System.nanoTime() - startNanos);
        return result;
    }

    private void recordDispatch(String targetPlugin, String status, long durationNanos) {
        if (meterRegistry == null) {
            return;
        }
        try {
            meterRegistry.counter("openerp.cross_plugin_write.dispatch",
                    "target_plugin", targetPlugin, "mode", "http", "status", status).increment();
            meterRegistry.timer("openerp.cross_plugin_write.dispatch_duration_seconds",
                    "target_plugin", targetPlugin, "mode", "http")
                    .record(Math.max(0L, durationNanos), TimeUnit.NANOSECONDS);
        } catch (RuntimeException e) {
            LOG.debugf("Cross-plugin write dispatch metric skipped: %s", e.getMessage());
        }
    }

    private CrossPluginWriteDispatchResult classify(int status, byte[] body) {
        JsonNode node = parse(body);
        String code = text(node, "code");
        if (status >= 200 && status < 300) {
            return CrossPluginWriteDispatchResult.applied(aggregateId(node));
        }
        if (status == 409 && CrossPluginWriteCode.CROSS_PLUGIN_WRITE_TARGET_DUPLICATE.equals(code)) {
            // Idempotent replay: the target already wrote this event id.
            return CrossPluginWriteDispatchResult.applied(aggregateId(node));
        }
        if (status == 408 || status == 429 || status >= 500) {
            return CrossPluginWriteDispatchResult.retryable(
                    code == null ? CrossPluginWriteCode.CROSS_PLUGIN_WRITE_TARGET_UNAVAILABLE : code);
        }
        if (status == 404 || status == 405) {
            // No target error envelope means the endpoint is not deployed.
            return code == null
                    ? CrossPluginWriteDispatchResult.unavailable(
                            CrossPluginWriteCode.CROSS_PLUGIN_WRITE_TARGET_UNAVAILABLE)
                    : CrossPluginWriteDispatchResult.failed(code);
        }
        if (status == 401) {
            return CrossPluginWriteDispatchResult.failed(
                    CrossPluginWriteCode.CROSS_PLUGIN_WRITE_TARGET_UNAUTHORIZED);
        }
        if (code != null) {
            return CrossPluginWriteDispatchResult.failed(code);
        }
        return CrossPluginWriteDispatchResult.unavailable(
                CrossPluginWriteCode.CROSS_PLUGIN_WRITE_TARGET_UNAVAILABLE);
    }

    private CrossPluginWriteDispatchResult classifyGatewayFailure(ApiException failure) {
        String code = failure.getCode();
        if (failure.getStatusCode() >= 500
                || PluginErrorCode.PLUGIN_RUNTIME_UNAVAILABLE.equals(code)) {
            return CrossPluginWriteDispatchResult.retryable(
                    CrossPluginWriteCode.CROSS_PLUGIN_WRITE_TARGET_UNAVAILABLE);
        }
        // 4xx from the gateway (plugin not ACTIVE, oversized body, invalid
        // identity) is a configuration/tenancy failure, not a transient one.
        return CrossPluginWriteDispatchResult.unavailable(
                CrossPluginWriteCode.CROSS_PLUGIN_WRITE_TARGET_UNAVAILABLE);
    }

    private JsonNode parse(byte[] body) {
        if (body == null || body.length == 0) {
            return null;
        }
        try {
            return objectMapper.readTree(body);
        } catch (Exception e) {
            return null;
        }
    }

    private static String text(JsonNode node, String field) {
        JsonNode value = node == null ? null : node.get(field);
        return value == null || value.isNull() || !value.isValueNode() ? null : value.asText();
    }

    private static String aggregateId(JsonNode node) {
        if (node == null) {
            return null;
        }
        String wireKey = CrossPluginWritePayloadKey.AGGREGATE_ID.wireName();
        String value = text(node.path("data"), wireKey);
        return value == null ? text(node, wireKey) : value;
    }
}
