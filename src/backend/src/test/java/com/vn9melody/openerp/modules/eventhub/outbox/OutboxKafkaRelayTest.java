package com.vn9melody.openerp.modules.eventhub.outbox;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.opentelemetry.api.trace.Span;
import io.opentelemetry.api.trace.SpanContext;
import io.opentelemetry.api.trace.TraceFlags;
import io.opentelemetry.api.trace.TraceState;
import io.opentelemetry.context.Scope;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.QuarkusTestProfile;
import io.quarkus.test.junit.TestProfile;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.transaction.Transactional;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.UUID;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.ConsumerRecords;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.header.Header;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * AC-S19-14 on a real Kafka broker (compose profile {@code kafka}). The test
 * skips (not passes) when localhost:9092 is not running, so CI must record the
 * actual broker state.
 */
@QuarkusTest
@TestProfile(OutboxKafkaRelayTest.KafkaProfile.class)
class OutboxKafkaRelayTest {

    @Inject
    OutboxService outboxService;

    @Inject
    OutboxRelayService relayService;

    @Inject
    EntityManager entityManager;

    @BeforeEach
    @Transactional
    void cleanup() {
        entityManager.createNativeQuery("DELETE FROM event_consumer_checkpoint").executeUpdate();
        entityManager.createNativeQuery("DELETE FROM event_outbox").executeUpdate();
    }

    @Test
    void publishesTenantKeyedEventWithIdempotencyHeaders() {
        Assumptions.assumeTrue(reachable("localhost", 9092),
                "Kafka is not running on localhost:9092 (enable compose profile kafka)");
        UUID tenantId = UUID.randomUUID();
        UUID id = QuarkusTransaction.requiringNew().call(() ->
                outboxService.enqueue(tenantId, OutboxEventType.PLUGIN_DATA_CHANGED, "plugin",
                        "catalog", Map.of("tenant", tenantId.toString()), "kafka-key-" + tenantId));

        Span span = Span.wrap(SpanContext.create(
                "0af7651916cd43dd8448eb211c80319c", "b7ad6b7169203331",
                TraceFlags.getSampled(), TraceState.getDefault()));
        int published;
        try (Scope ignored = span.makeCurrent()) {
            published = QuarkusTransaction.requiringNew().call(() -> relayService.relayBatch());
        }
        assertEquals(1, published);

        ConsumerRecord<String, String> record = awaitRecord(id);
        assertEquals(tenantId.toString(), record.key());
        assertEquals(id.toString(), header(record, "event_id"));
        assertEquals("kafka-key-" + tenantId, header(record, "idempotency_key"));
        assertEquals(tenantId.toString(), header(record, "tenant_id"));
        assertTrue(header(record, "traceparent").startsWith("00-0af7651916cd43dd8448eb211c80319c-"));
    }

    private ConsumerRecord<String, String> awaitRecord(UUID eventId) {
        Properties properties = new Properties();
        properties.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, "localhost:9092");
        properties.put(ConsumerConfig.GROUP_ID_CONFIG, "outbox-test-" + UUID.randomUUID());
        properties.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
        properties.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class.getName());
        properties.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class.getName());
        try (KafkaConsumer<String, String> consumer = new KafkaConsumer<>(properties)) {
            // Assign + seek avoids consumer-group coordinator lag on first use.
            org.apache.kafka.common.TopicPartition partition =
                    new org.apache.kafka.common.TopicPartition("openerp.events", 0);
            consumer.assign(List.of(partition));
            consumer.seekToBeginning(List.of(partition));
            long deadline = System.currentTimeMillis() + 20_000;
            while (System.currentTimeMillis() < deadline) {
                ConsumerRecords<String, String> records = consumer.poll(Duration.ofMillis(500));
                List<ConsumerRecord<String, String>> matches = new ArrayList<>();
                records.forEach(record -> {
                    if (eventId.toString().equals(header(record, "event_id"))) {
                        matches.add(record);
                    }
                });
                if (!matches.isEmpty()) {
                    return matches.get(0);
                }
            }
        }
        throw new AssertionError("Kafka event was not observed within 20s");
    }

    private static String header(ConsumerRecord<?, ?> record, String key) {
        Header header = record.headers().lastHeader(key);
        return header == null ? null : new String(header.value(), java.nio.charset.StandardCharsets.UTF_8);
    }

    private static boolean reachable(String host, int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), 1000);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public static class KafkaProfile implements QuarkusTestProfile {
        @Override
        public Map<String, String> getConfigOverrides() {
            return Map.of(
                    "openerp.outbox.enabled", "true",
                    "openerp.outbox.transport", "kafka",
                    "kafka.bootstrap.servers", "localhost:9092",
                    "openerp.outbox.relay-interval-seconds", "3600");
        }
    }
}
