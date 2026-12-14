package com.vn9melody.openerp.modules.eventhub.outbox;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.binder.kafka.KafkaClientMetrics;
import io.opentelemetry.api.GlobalOpenTelemetry;
import io.opentelemetry.api.OpenTelemetry;
import io.opentelemetry.api.trace.Span;
import io.opentelemetry.api.trace.SpanBuilder;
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
import io.opentelemetry.context.propagation.TextMapSetter;
import jakarta.annotation.PreDestroy;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.nio.charset.StandardCharsets;
import java.util.Properties;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.header.Headers;
import org.apache.kafka.common.serialization.StringSerializer;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

/**
 * Publishes outbox rows to Kafka (or a no-op transport for local tests).
 * Delivery is at-least-once; the event id/idempotency key travel in headers so
 * consumers can deduplicate.
 */
@ApplicationScoped
public class OutboxPublisher {

    private static final Logger LOG = Logger.getLogger(OutboxPublisher.class);
    private static final TextMapSetter<Headers> KAFKA_SETTER = (headers, key, value) -> {
        if (headers != null && key != null && value != null) {
            headers.add(key, value.getBytes(StandardCharsets.UTF_8));
        }
    };

    @ConfigProperty(name = "openerp.outbox.transport", defaultValue = "kafka")
    String transport;

    @ConfigProperty(name = "openerp.outbox.kafka.bootstrap.servers",
            defaultValue = "localhost:9092")
    String bootstrapServers;

    @ConfigProperty(name = "openerp.outbox.topic", defaultValue = "openerp.events")
    String topic;

    @ConfigProperty(name = "openerp.outbox.dlq-topic", defaultValue = "openerp.events.dlq")
    String dlqTopic;

    @ConfigProperty(name = "openerp.outbox.send-timeout-ms", defaultValue = "8000")
    long sendTimeoutMs;

    @ConfigProperty(name = "openerp.outbox.producer.acks", defaultValue = "all")
    String acks;

    @ConfigProperty(name = "openerp.outbox.producer.enable-idempotence", defaultValue = "true")
    boolean enableIdempotence;

    @ConfigProperty(name = "openerp.outbox.producer.retries", defaultValue = "2147483647")
    long retries;

    @ConfigProperty(name = "openerp.outbox.producer.max-in-flight-requests-per-connection", defaultValue = "5")
    int maxInFlightRequests;

    @ConfigProperty(name = "openerp.outbox.producer.linger-ms", defaultValue = "0")
    long lingerMs;

    @Inject
    MeterRegistry meterRegistry;

    @Inject
    ObjectMapper objectMapper;

    private volatile KafkaProducer<String, String> producer;
    private volatile KafkaClientMetrics clientMetrics;
    private volatile Counter publishFailureCounter;
    private volatile Counter dlqPublishFailureCounter;

    public record Outcome(boolean success, String error, String traceparent) {
        public Outcome(boolean success, String error) {
            this(success, error, null);
        }

        public static Outcome ok() {
            return new Outcome(true, null, null);
        }

        public static Outcome ok(String traceparent) {
            return new Outcome(true, null, traceparent);
        }

        public static Outcome failed(String error) {
            return new Outcome(false, error, null);
        }
    }

    /** Event fields needed to publish a record; decoupled from the JPA row for DLQ replays. */
    public record Envelope(UUID id, UUID tenantId, String eventType, String idempotencyKey,
                           String payload, String traceId) {
        public static Envelope of(EventOutbox event) {
            return new Envelope(event.id, event.tenantId, event.eventType,
                    event.idempotencyKey, event.payload, event.traceId);
        }
    }

    public Outcome publish(EventOutbox event) {
        return send(topic, Envelope.of(event), null);
    }

    public Outcome publishDlq(EventOutbox event, String reason) {
        return send(dlqTopic, Envelope.of(event), reason);
    }

    /**
     * Replays a consumer-rejected event to the DLQ. Used when the consumer only
     * has the Kafka record (no local JPA row), for example an event produced by
     * another plugin.
     */
    public Outcome publishDlq(UUID eventId, UUID tenantId, String eventType, String idempotencyKey,
                              String payload, String traceId, String reason) {
        return send(dlqTopic, new Envelope(eventId, tenantId, eventType, idempotencyKey,
                payload, traceId), reason);
    }

    private Outcome send(String targetTopic, Envelope event, String dlqReason) {
        if ("noop".equalsIgnoreCase(transport)) {
            LOG.debugf("Outbox noop transport accepted event id=%s type=%s", event.id(), event.eventType());
            return Outcome.ok();
        }
        if (!"kafka".equalsIgnoreCase(transport)) {
            return Outcome.failed("Unsupported outbox transport: " + transport);
        }
        Span span = kafkaSpan(targetTopic, event);
        String traceparent = null;
        try (Scope ignored = span.makeCurrent()) {
            ProducerRecord<String, String> record = new ProducerRecord<>(targetTopic,
                    event.tenantId() != null ? event.tenantId().toString() : event.id().toString(),
                    event.payload());
            record.headers().add("event_id", event.id().toString().getBytes(StandardCharsets.UTF_8));
            record.headers().add("event_type", safe(event.eventType()).getBytes(StandardCharsets.UTF_8));
            record.headers().add("idempotency_key",
                    safe(event.idempotencyKey()).getBytes(StandardCharsets.UTF_8));
            if (event.tenantId() != null) {
                record.headers().add("tenant_id", event.tenantId().toString().getBytes(StandardCharsets.UTF_8));
            }
            if (event.traceId() != null && !event.traceId().isBlank()) {
                record.headers().add("trace_id", event.traceId().getBytes(StandardCharsets.UTF_8));
            }
            if (dlqReason != null) {
                record.headers().add("dlq_reason", dlqReason.getBytes(StandardCharsets.UTF_8));
            }
            // Inject the producer span explicitly instead of relying on the
            // ambient context: background relay threads are not guaranteed to
            // expose the span through ContextStorage. Consumers then receive a
            // traceparent whose span id is exactly this producer span.
            W3CTraceContextPropagator.getInstance()
                    .inject(Context.root().with(span), record.headers(), KAFKA_SETTER);
            traceparent = traceparent(span);
            producer().send(record).get(sendTimeoutMs, TimeUnit.MILLISECONDS);
            LOG.debugf("Outbox event published topic=%s id=%s type=%s trace_id=%s",
                    targetTopic, event.id(), event.eventType(), event.traceId());
            return Outcome.ok(traceparent);
        } catch (Exception e) {
            span.recordException(e);
            span.setStatus(StatusCode.ERROR, "Kafka publish failed");
            String error = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
            failureCounter(dlqReason != null).increment();
            LOG.warnf("Outbox publish failed topic=%s id=%s: %s", targetTopic, event.id(), error);
            return Outcome.failed(error);
        } finally {
            span.end();
        }
    }

    /**
     * Producer span for each Kafka publish. The relay is asynchronous, so the
     * originating trace id persisted on the outbox row becomes the remote
     * parent; the traceparent injected below then links consumer spans to the
     * same trace. Only the trace id is persisted, so a synthetic parent span id
     * is used -- trace correlation is what matters for the async hop.
     */
    private Span kafkaSpan(String targetTopic, Envelope event) {
        var builder = tracer().spanBuilder("kafka publish " + targetTopic)
                .setSpanKind(SpanKind.PRODUCER)
                .setAttribute("messaging.system", "kafka")
                .setAttribute("messaging.destination.name", targetTopic)
                .setAttribute("messaging.operation", "publish")
                .setAttribute("messaging.message.id", event.id().toString());
        Context parent = remoteParent(event.traceId());
        if (parent != null) {
            builder.setParent(parent);
        }
        if (event.tenantId() != null) {
            builder.setAttribute("tenant_id", event.tenantId().toString());
        }
        applyPayloadAttributes(builder, event.payload());
        return builder.startSpan();
    }

    /**
     * Copies non-PII context fields that the event payload already carries onto
     * the producer span so an async Kafka hop can be filtered by plugin/query
     * exactly like the in-process consumer span. Malformed payloads are not a
     * publish failure: the consumer reports them through its own path.
     */
    private void applyPayloadAttributes(SpanBuilder builder, String payload) {
        if (payload == null || payload.isBlank()) {
            return;
        }
        try {
            JsonNode node = objectMapper.readTree(payload);
            setPayloadAttribute(builder, node, "plugin_key");
            setPayloadAttribute(builder, node, "query_id");
        } catch (JsonProcessingException e) {
            // Never log the payload: it may contain PII for email events.
            LOG.debug("Outbox payload is not valid JSON; producer span context attributes skipped");
        }
    }

    private static void setPayloadAttribute(SpanBuilder builder, JsonNode payload, String field) {
        JsonNode value = payload.get(field);
        if (value != null && value.isValueNode()) {
            String text = value.asText("");
            if (!text.isBlank()) {
                builder.setAttribute(field, text);
            }
        }
    }

    /**
     * W3C traceparent for the just-started producer span, handed to the
     * in-process outbox consumer so its span is a child of this publish.
     */
    private static String traceparent(Span span) {
        SpanContext spanContext = span.getSpanContext();
        if (spanContext == null || !spanContext.isValid()) {
            return null;
        }
        return "00-" + spanContext.getTraceId() + "-" + spanContext.getSpanId()
                + "-" + spanContext.getTraceFlags().asHex();
    }

    private static Context remoteParent(String traceId) {
        if (traceId == null || !TraceId.isValid(traceId)) {
            return null;
        }
        SpanContext parent = SpanContext.createFromRemoteParent(traceId,
                SpanId.fromLong(1L), TraceFlags.getSampled(), TraceState.getDefault());
        return Context.root().with(Span.wrap(parent));
    }

    private static Tracer tracer() {
        OpenTelemetry openTelemetry = GlobalOpenTelemetry.get();
        return openTelemetry.getTracer("com.vn9melody.openerp.modules.eventhub.outbox");
    }

    private Counter failureCounter(boolean dlq) {
        if (dlq) {
            Counter current = dlqPublishFailureCounter;
            if (current == null) {
                dlqPublishFailureCounter = Counter.builder("openerp.outbox.dlq.publish.failures")
                    .description("Outbox DLQ publish failures")
                    .register(meterRegistry);
                current = dlqPublishFailureCounter;
            }
            return current;
        }
        Counter current = publishFailureCounter;
        if (current == null) {
            publishFailureCounter = Counter.builder("openerp.outbox.publish.failures")
                .description("Outbox topic publish failures")
                .register(meterRegistry);
            current = publishFailureCounter;
        }
        return current;
    }

    private KafkaProducer<String, String> producer() {
        KafkaProducer<String, String> current = producer;
        if (current != null) {
            return current;
        }
        synchronized (this) {
            if (producer == null) {
                LOG.infof("Outbox Kafka producer bootstrap=%s", bootstrapServers);
                Properties properties = new Properties();
                properties.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
                properties.put(ProducerConfig.ACKS_CONFIG, acks);
                properties.put(ProducerConfig.ENABLE_IDEMPOTENCE_CONFIG,
                        Boolean.toString(enableIdempotence));
                // With idempotence enabled Kafka requires in-flight <= 5; keep the
                // bound explicit so a config drift cannot silently disable ordering.
                properties.put(ProducerConfig.MAX_IN_FLIGHT_REQUESTS_PER_CONNECTION,
                        Integer.toString(Math.min(Math.max(1, maxInFlightRequests), 5)));
                properties.put(ProducerConfig.RETRIES_CONFIG, Long.toString(Math.max(0, retries)));
                properties.put(ProducerConfig.LINGER_MS_CONFIG, Long.toString(Math.max(0, lingerMs)));
                properties.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class.getName());
                properties.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, StringSerializer.class.getName());
                properties.put(ProducerConfig.MAX_BLOCK_MS_CONFIG, "5000");
                properties.put(ProducerConfig.REQUEST_TIMEOUT_MS_CONFIG, "5000");
                properties.put(ProducerConfig.DELIVERY_TIMEOUT_MS_CONFIG,
                        String.valueOf(Math.max(sendTimeoutMs, 10_000) + 5_000));
                producer = new KafkaProducer<>(properties);
                // Kafka client metrics (request latency, retries, errors) on /q/metrics.
                KafkaClientMetrics metrics = new KafkaClientMetrics(producer);
                metrics.bindTo(meterRegistry);
                clientMetrics = metrics;
            }
            return producer;
        }
    }

    private static String safe(String value) {
        return value == null ? "" : value;
    }

    @PreDestroy
    void close() {
        KafkaClientMetrics metrics = clientMetrics;
        if (metrics != null) {
            metrics.close();
        }
        KafkaProducer<String, String> current = producer;
        if (current != null) {
            current.close(java.time.Duration.ofSeconds(2));
        }
    }
}
