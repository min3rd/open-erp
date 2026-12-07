package com.vn9melody.openerp.modules.eventhub.outbox;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.vn9melody.openerp.core.security.VerificationOtpService;
import com.vn9melody.openerp.modules.iam.service.EmailNotificationService;
import io.opentelemetry.api.GlobalOpenTelemetry;
import io.opentelemetry.api.OpenTelemetry;
import io.opentelemetry.api.trace.Span;
import io.opentelemetry.api.trace.SpanContext;
import io.opentelemetry.api.trace.SpanId;
import io.opentelemetry.api.trace.SpanKind;
import io.opentelemetry.api.trace.StatusCode;
import io.opentelemetry.api.trace.TraceFlags;
import io.opentelemetry.api.trace.TraceId;
import io.opentelemetry.api.trace.TraceState;
import io.opentelemetry.api.trace.Tracer;
import io.opentelemetry.api.trace.propagation.W3CTraceContextPropagator;
import io.opentelemetry.context.Context;
import io.opentelemetry.context.Scope;
import io.opentelemetry.context.propagation.TextMapGetter;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.util.Map;
import java.util.UUID;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

/**
 * Post-commit email dispatch for outbox events. Runs in the relay transaction
 * after the business transaction has committed, so OTP/welcome/reset emails are
 * never sent before the database change. A consumer checkpoint makes duplicate
 * delivery a no-op.
 */
@ApplicationScoped
public class OutboxEmailDispatcher {

    public static final String CONSUMER_GROUP = "outbox-email";
    private static final Logger LOG = Logger.getLogger(OutboxEmailDispatcher.class);
    private static final TextMapGetter<Map<String, String>> TRACEPARENT_GETTER = new TextMapGetter<>() {
        @Override
        public Iterable<String> keys(Map<String, String> carrier) {
            return carrier.keySet();
        }

        @Override
        public String get(Map<String, String> carrier, String key) {
            return carrier == null ? null : carrier.get(key);
        }
    };

    @Inject
    ObjectMapper objectMapper;

    @Inject
    EmailNotificationService emailNotificationService;

    @Inject
    VerificationOtpService verificationOtpService;

    @ConfigProperty(name = "openerp.outbox.topic", defaultValue = "openerp.events")
    String topic;

    public void dispatch(EventOutbox event) {
        dispatch(event, null);
    }

    /**
     * Handles one relayed outbox event and emits a CONSUMER span linked to the
     * originating trace. The relay passes the Kafka producer's traceparent so
     * the consume span is a direct child of the publish; callers without that
     * context (e.g. replay tooling) fall back to the persisted trace id.
     */
    public void dispatch(EventOutbox event, String parentTraceparent) {
        OutboxEventType type = OutboxEventType.fromWireName(event.eventType);
        if (type == null) {
            return;
        }
        if (type != OutboxEventType.EMAIL_VERIFICATION_OTP
                && type != OutboxEventType.EMAIL_BUSINESS_WELCOME
                && type != OutboxEventType.EMAIL_PASSWORD_RESET) {
            return;
        }
        if (EventConsumerCheckpoint.processed(CONSUMER_GROUP, event.id)) {
            LOG.debugf("Outbox email already processed id=%s type=%s", event.id, event.eventType);
            return;
        }
        Span span = consumerSpan(event, parentTraceparent);
        try (Scope ignored = span.makeCurrent()) {
            JsonNode payload = event.payload == null || event.payload.isBlank()
                    ? objectMapper.createObjectNode()
                    : objectMapper.readTree(event.payload);
            setPayloadAttribute(span, payload, "plugin_key", "plugin_key");
            setPayloadAttribute(span, payload, "query_id", "query_id");
            switch (type) {
                case EMAIL_VERIFICATION_OTP -> {
                    UUID userId = UUID.fromString(payload.path("user_id").asText());
                    String email = payload.path("email").asText();
                    String otp = verificationOtpService.issueOtp(userId);
                    emailNotificationService.sendVerificationOtp(email, otp);
                }
                case EMAIL_BUSINESS_WELCOME -> emailNotificationService.sendBusinessWelcomeEmail(
                        payload.path("email").asText(),
                        payload.path("tenant_name").asText(),
                        payload.path("tenant_slug").asText());
                case EMAIL_PASSWORD_RESET -> emailNotificationService.sendPasswordResetEmail(
                        payload.path("email").asText(),
                        payload.path("reset_token").asText());
                default -> {
                    // Unreachable: filtered above.
                }
            }
            EventConsumerCheckpoint.markProcessed(CONSUMER_GROUP, event.id);
            span.setAttribute("outbox.status", "PROCESSED");
            LOG.infof("Outbox email dispatched id=%s type=%s tenant=%s trace_id=%s",
                    event.id, event.eventType, event.tenantId, event.traceId);
        } catch (Exception e) {
            span.recordException(e);
            span.setStatus(StatusCode.ERROR, "Outbox email dispatch failed");
            // Email content/address is never logged.
            LOG.warnf("Outbox email dispatch failed id=%s type=%s: %s",
                    event.id, event.eventType, e.getMessage());
        } finally {
            span.end();
        }
    }

    private Span consumerSpan(EventOutbox event, String parentTraceparent) {
        var builder = tracer().spanBuilder("outbox.consume")
                .setSpanKind(SpanKind.CONSUMER)
                .setAttribute("messaging.system", "kafka")
                .setAttribute("messaging.destination.name", topic)
                .setAttribute("messaging.operation", "process")
                .setAttribute("messaging.message.id", event.id.toString())
                .setAttribute("outbox.event_type", event.eventType)
                .setAttribute("outbox.consumer_group", CONSUMER_GROUP);
        if (event.tenantId != null) {
            builder.setAttribute("tenant_id", event.tenantId.toString());
        }
        Context parent = parentContext(event, parentTraceparent);
        if (parent != null) {
            builder.setParent(parent);
        }
        return builder.startSpan();
    }

    private static void setPayloadAttribute(Span span, JsonNode payload, String field, String attribute) {
        String value = payload.path(field).asText("");
        if (!value.isBlank()) {
            span.setAttribute(attribute, value);
        }
    }

    private static Context parentContext(EventOutbox event, String parentTraceparent) {
        if (parentTraceparent != null && !parentTraceparent.isBlank()) {
            Context extracted = W3CTraceContextPropagator.getInstance()
                    .extract(Context.root(), Map.of("traceparent", parentTraceparent),
                            TRACEPARENT_GETTER);
            if (Span.fromContext(extracted).getSpanContext().isValid()) {
                return extracted;
            }
        }
        if (event.traceId == null || !TraceId.isValid(event.traceId)) {
            return null;
        }
        SpanContext remote = SpanContext.createFromRemoteParent(event.traceId,
                SpanId.fromLong(1L), TraceFlags.getSampled(), TraceState.getDefault());
        return Context.root().with(Span.wrap(remote));
    }

    private static Tracer tracer() {
        OpenTelemetry openTelemetry = GlobalOpenTelemetry.get();
        return openTelemetry.getTracer("com.vn9melody.openerp.modules.eventhub.outbox");
    }
}
