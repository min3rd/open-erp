package com.vn9melody.openerp.modules.eventhub.outbox;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.QuarkusTestProfile;
import io.quarkus.test.junit.TestProfile;
import io.restassured.RestAssured;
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
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import org.apache.kafka.clients.admin.Admin;
import org.apache.kafka.clients.admin.AdminClientConfig;
import org.apache.kafka.clients.admin.AlterConfigOp;
import org.apache.kafka.clients.admin.Config;
import org.apache.kafka.clients.admin.ConfigEntry;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.ConsumerRecords;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.config.ConfigResource;
import org.apache.kafka.common.config.TopicConfig;
import org.apache.kafka.common.header.Header;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * AC-S19-14 on a real Kafka broker: production topic retention, producer
 * retry/backoff, DLQ publication, consumer-visible idempotency headers and
 * Micrometer counters on {@code /q/metrics}.
 *
 * <p>The test skips (never silently passes) when localhost:9092 is not running.
 * The main outbox topic is deliberately set to an illegal name so the real
 * Kafka producer fails while the DLQ topic remains valid; that exercises the
 * retry path against the broker without a mock.</p>
 */
@QuarkusTest
@TestProfile(OutboxKafkaProductionTest.ProductionProfile.class)
class OutboxKafkaProductionTest {

    private static final String BOOTSTRAP = "localhost:9092";
    private static final String TOPIC = "openerp.events";
    private static final String DLQ_TOPIC = "openerp.events.dlq";
    private static final String RETENTION_MS = "604800000";
    private static final String RETENTION_BYTES = "10737418240";
    private static final String DLQ_RETENTION_MS = "2592000000";
    private static final String DLQ_RETENTION_BYTES = "5368709120";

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
    void retriesThenPublishesToDlqAndExposesMetrics() throws Exception {
        Assumptions.assumeTrue(reachable(), "Kafka is not running on localhost:9092 (enable compose profile kafka)");
        ensureTopic(TOPIC, RETENTION_MS, RETENTION_BYTES);
        ensureTopic(DLQ_TOPIC, DLQ_RETENTION_MS, DLQ_RETENTION_BYTES);

        UUID tenantId = UUID.randomUUID();
        UUID id = QuarkusTransaction.requiringNew().call(() -> outboxService.enqueue(
            tenantId, OutboxEventType.PLUGIN_DATA_CHANGED, "plugin", "catalog",
            Map.of("tenant", tenantId.toString()), "kafka-production-" + tenantId));

        assertEquals(1L, QuarkusTransaction.requiringNew().call(() ->
            EventOutbox.count("status", EventOutbox.STATUS_PENDING)));
        Boolean due = QuarkusTransaction.requiringNew().call(() -> (Boolean) entityManager
            .createNativeQuery("SELECT next_attempt_at <= now() FROM event_outbox WHERE id = ?1")
            .setParameter(1, id)
            .getSingleResult());
        assertTrue(Boolean.TRUE.equals(due), "the enqueued outbox row must be due before the relay pass");

        int firstPass = QuarkusTransaction.requiringNew().call(() -> relayService.relayBatch());
        assertEquals(0, firstPass);

        EventOutbox afterFirst = QuarkusTransaction.requiringNew().call(() -> EventOutbox.findById(id));
        assertEquals(EventOutbox.STATUS_PENDING, afterFirst.status);
        assertEquals(1, afterFirst.attempts);
        assertNotNull(afterFirst.nextAttemptAt, "retry/backoff must schedule the next attempt");
        assertNotNull(afterFirst.lastError, "the broker error must be recorded");

        Thread.sleep(1_200L);
        int secondPass = QuarkusTransaction.requiringNew().call(() -> relayService.relayBatch());
        assertEquals(0, secondPass);

        EventOutbox afterSecond = QuarkusTransaction.requiringNew().call(() -> EventOutbox.findById(id));
        assertEquals(EventOutbox.STATUS_DLQ, afterSecond.status);
        assertEquals(2, afterSecond.attempts);

        ConsumerRecord<String, String> dlq = awaitDlqRecord(id);
        assertEquals(id.toString(), header(dlq, "event_id"));
        assertEquals(tenantId.toString(), header(dlq, "tenant_id"));
        assertNotNull(header(dlq, "dlq_reason"));

        String metrics = RestAssured.given()
            .get("/q/metrics")
            .then()
            .statusCode(200)
            .extract()
            .asString();
        assertTrue(metrics.contains("openerp_outbox_dlq_total"), "DLQ counter must be exposed");
        assertTrue(metrics.contains("openerp_outbox_retry_total"), "retry counter must be exposed");
        assertTrue(metrics.contains("openerp_outbox_publish_failures_total"),
            "publish failure counter must be exposed");
        assertTrue(metrics.contains("openerp_outbox_backlog"), "backlog gauge must be exposed");
        assertTrue(metrics.contains("kafka_producer_"), "Kafka client metrics must be bound to Micrometer");
    }

    private void ensureTopic(String topic, String retentionMs, String retentionBytes) throws Exception {
        Properties properties = new Properties();
        properties.put(AdminClientConfig.BOOTSTRAP_SERVERS_CONFIG, BOOTSTRAP);
        try (Admin admin = Admin.create(properties)) {
            try {
                admin.createTopics(List.of(new NewTopic(topic, 1, (short) 1)))
                    .all().get(30, TimeUnit.SECONDS);
            } catch (ExecutionException e) {
                // Already exists: configuration is converged below.
            }
            ConfigResource resource = new ConfigResource(ConfigResource.Type.TOPIC, topic);
            List<AlterConfigOp> operations = List.of(
                new AlterConfigOp(new ConfigEntry(TopicConfig.RETENTION_MS_CONFIG, retentionMs),
                    AlterConfigOp.OpType.SET),
                new AlterConfigOp(new ConfigEntry(TopicConfig.RETENTION_BYTES_CONFIG, retentionBytes),
                    AlterConfigOp.OpType.SET),
                new AlterConfigOp(new ConfigEntry(TopicConfig.CLEANUP_POLICY_CONFIG, "delete"),
                    AlterConfigOp.OpType.SET));
            admin.incrementalAlterConfigs(Map.of(resource, operations)).all().get(30, TimeUnit.SECONDS);
            Config config = admin.describeConfigs(List.of(resource)).all().get(30, TimeUnit.SECONDS)
                .get(resource);
            assertEquals(retentionMs, config.get(TopicConfig.RETENTION_MS_CONFIG).value());
            assertEquals(retentionBytes, config.get(TopicConfig.RETENTION_BYTES_CONFIG).value());
            assertEquals("delete", config.get(TopicConfig.CLEANUP_POLICY_CONFIG).value());
        }
    }

    private ConsumerRecord<String, String> awaitDlqRecord(UUID eventId) {
        Properties properties = new Properties();
        properties.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, BOOTSTRAP);
        properties.put(ConsumerConfig.GROUP_ID_CONFIG, "outbox-production-test-" + UUID.randomUUID());
        properties.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
        properties.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class.getName());
        properties.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class.getName());
        try (KafkaConsumer<String, String> consumer = new KafkaConsumer<>(properties)) {
            org.apache.kafka.common.TopicPartition partition =
                new org.apache.kafka.common.TopicPartition(DLQ_TOPIC, 0);
            consumer.assign(List.of(partition));
            consumer.seek(partition, 0);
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
            throw new AssertionError("DLQ record was not observed within 20s; beginning="
                + consumer.beginningOffsets(List.of(partition))
                + " end=" + consumer.endOffsets(List.of(partition))
                + " position=" + consumer.position(partition));
        }
    }

    private static String header(ConsumerRecord<?, ?> record, String key) {
        Header header = record.headers().lastHeader(key);
        return header == null ? null : new String(header.value(), java.nio.charset.StandardCharsets.UTF_8);
    }

    private static boolean reachable() {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress("localhost", 9092), 1000);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public static class ProductionProfile implements QuarkusTestProfile {
        @Override
        public Map<String, String> getConfigOverrides() {
            return Map.ofEntries(
                Map.entry("openerp.outbox.enabled", "true"),
                Map.entry("openerp.outbox.transport", "kafka"),
                Map.entry("kafka.bootstrap.servers", BOOTSTRAP),
                Map.entry("openerp.outbox.relay-interval-seconds", "3600"),
                // Illegal topic name -> real producer failure; DLQ topic stays valid.
                Map.entry("openerp.outbox.topic", ".."),
                Map.entry("openerp.outbox.dlq-topic", DLQ_TOPIC),
                Map.entry("openerp.outbox.max-attempts", "2"),
                Map.entry("openerp.outbox.base-backoff-seconds", "1"),
                Map.entry("openerp.outbox.max-backoff-seconds", "1"),
                Map.entry("openerp.outbox.send-timeout-ms", "5000"));
        }
    }
}
