package com.vn9melody.openerp.modules.eventhub.crossplugin;

import static com.vn9melody.openerp.modules.eventhub.crossplugin.CrossPluginWriteTestSupport.PRODUCER_PLUGIN;
import static com.vn9melody.openerp.modules.eventhub.crossplugin.CrossPluginWriteTestSupport.TARGET_ENTITY;
import static com.vn9melody.openerp.modules.eventhub.crossplugin.CrossPluginWriteTestSupport.TENANT_A;
import static com.vn9melody.openerp.modules.eventhub.crossplugin.CrossPluginWriteTestSupport.record;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vn9melody.openerp.modules.eventhub.outbox.EventConsumerCheckpoint;
import com.vn9melody.openerp.modules.eventhub.outbox.EventOutbox;
import com.vn9melody.openerp.modules.eventhub.outbox.OutboxRelayService;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.QuarkusTestProfile;
import io.quarkus.test.junit.TestProfile;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.transaction.Transactional;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Properties;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.apache.kafka.clients.admin.AdminClient;
import org.apache.kafka.clients.admin.AdminClientConfig;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * TASK-610 / OBS-07 on a real Kafka broker: outbox producer -> isolated test
 * topic -> Core consumer apply, applied acknowledgement consumption, DLQ and
 * duplicate delivery suppression. Uses per-run isolated topics so pre-existing
 * backlog on {@code openerp.events} never causes a first-run timeout.
 */
@QuarkusTest
@TestProfile(CrossPluginWriteKafkaTest.KafkaWriteProfile.class)
class CrossPluginWriteKafkaTest {

    private static final String BOOTSTRAP = "localhost:9092";

    @ConfigProperty(name = "openerp.outbox.topic")
    String topic;

    @ConfigProperty(name = "openerp.outbox.dlq-topic")
    String dlqTopic;

    @Inject
    CrossPluginWriteService writeService;

    @Inject
    OutboxRelayService relayService;

    @Inject
    CrossPluginWriteHandlerRegistry registry;

    @Inject
    EntityManager entityManager;

    private String targetPlugin;
    private KafkaHandler handler;

    @BeforeEach
    @Transactional
    void setUp() {
        CrossPluginWriteTestSupport.createTargetTable(entityManager);
        CrossPluginWriteTestSupport.cleanup(entityManager);
        targetPlugin = "s21kafka" + UUID.randomUUID().toString().replace("-", "").substring(0, 8);
        CrossPluginWriteTestSupport.seedRegistry(entityManager, targetPlugin, TARGET_ENTITY);
        handler = new KafkaHandler(targetPlugin, entityManager);
        registry.register(handler);
    }

    @AfterEach
    @Transactional
    void tearDown() {
        registry.unregister(targetPlugin);
        entityManager.createNativeQuery("DELETE FROM sys_entity_registry WHERE plugin_id = ?1")
                .setParameter(1, targetPlugin).executeUpdate();
    }

    static void ensureIsolatedTopics(String mainTopic, String dlqTopicName) {
        if (!reachable()) {
            return;
        }
        Properties adminProps = new Properties();
        adminProps.put(AdminClientConfig.BOOTSTRAP_SERVERS_CONFIG, BOOTSTRAP);
        try (AdminClient admin = AdminClient.create(adminProps)) {
            admin.createTopics(List.of(
                    new NewTopic(mainTopic, 1, (short) 1),
                    new NewTopic(dlqTopicName, 1, (short) 1)))
                    .all().get(10, TimeUnit.SECONDS);
        } catch (Exception ignored) {
            // topic may already exist or auto-create on first produce
        }
    }

    @Test
    @DisplayName("real Kafka producer/consumer applies once, emits ack and suppresses redelivery")
    void kafkaProduceConsumeAckAndDuplicateSuppression() throws Exception {
        Assumptions.assumeTrue(reachable(), "Kafka is not running on localhost:9092");

        UUID eventId = QuarkusTransaction.requiringNew().call(() ->
                writeService.request(TENANT_A, PRODUCER_PLUGIN, targetPlugin, TARGET_ENTITY,
                        record(new com.fasterxml.jackson.databind.ObjectMapper()),
                        "kafka-" + UUID.randomUUID()).eventId());
        int published = QuarkusTransaction.requiringNew().call(() -> relayService.relayBatch());
        assertEquals(1, published, "The request event must be published to Kafka");

        await(() -> targetRows(eventId) == 1L, Duration.ofSeconds(30),
                "Kafka consumer did not apply the request event");
        EventOutbox request = QuarkusTransaction.requiringNew().call(() ->
                EventOutbox.findById(eventId));
        assertEquals(EventOutbox.STATUS_PUBLISHED, request.status);
        CrossPluginWriteEvent.Request parsed = CrossPluginWriteEvent
                .parseRequest(new com.fasterxml.jackson.databind.ObjectMapper(), request.payload)
                .orElseThrow();
        assertEquals(eventId, parsed.eventId(),
                "Kafka header event_id, outbox row id and payload event_id must agree");
        assertEquals(1, handler.callsFor(eventId), "Target applier must run exactly once");

        EventOutbox ack = awaitValue(() -> ack(eventId, "form.entity.write.applied"),
                Duration.ofSeconds(20), "Applied acknowledgement was not written");
        assertNotNull(ack);
        assertEquals(EventOutbox.STATUS_PENDING, ack.status);

        QuarkusTransaction.requiringNew().call(() -> relayService.relayBatch());
        await(() -> QuarkusTransaction.requiringNew().call(() ->
                        EventConsumerCheckpoint.count("consumerGroup = ?1 and eventId = ?2",
                                CrossPluginWriteConsumerService.ACK_CONSUMER_GROUP, ack.id)) == 1L,
                Duration.ofSeconds(20), "Core consumer did not consume form.entity.write.applied");

        // At-least-once redelivery with the same event_id must be a no-op.
        produceDuplicate(request);
        Thread.sleep(3_000L);
        assertEquals(1, handler.callsFor(eventId),
                "Duplicate Kafka delivery must not re-apply the write");
        assertEquals(1L, targetRows(eventId));
        assertEquals(1L, QuarkusTransaction.requiringNew().call(() ->
                EventConsumerCheckpoint.count("consumerGroup = ?1 and eventId = ?2",
                        "cross-plugin-write-" + targetPlugin, eventId)));
    }

    @Test
    @DisplayName("permanent target rejection moves the request to openerp.events.dlq with a reason")
    void permanentRejectionPublishesDlq() throws Exception {
        Assumptions.assumeTrue(reachable(), "Kafka is not running on localhost:9092");
        handler.permanentFailure = true;

        UUID eventId = QuarkusTransaction.requiringNew().call(() ->
                writeService.request(TENANT_A, PRODUCER_PLUGIN, targetPlugin, TARGET_ENTITY,
                        record(new com.fasterxml.jackson.databind.ObjectMapper()),
                        "kafka-dlq-" + UUID.randomUUID()).eventId());
        assertEquals(1, QuarkusTransaction.requiringNew().call(() -> relayService.relayBatch()));

        await(() -> QuarkusTransaction.requiringNew().call(() ->
                        com.vn9melody.openerp.modules.eventhub.crossplugin.EventConsumerRetry
                                .count("eventId = ?1 and status = ?2", eventId,
                                        EventConsumerRetry.STATUS_DLQ)) == 1L,
                Duration.ofSeconds(30), "Request was not dead-lettered by the Core consumer");

        Properties properties = new Properties();
        properties.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, BOOTSTRAP);
        properties.put(ConsumerConfig.GROUP_ID_CONFIG, "s21-dlq-" + UUID.randomUUID());
        properties.put(ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG, "true");
        properties.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
        properties.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class.getName());
        properties.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class.getName());
        try (KafkaConsumer<String, String> consumer = new KafkaConsumer<>(properties)) {
            consumer.subscribe(List.of(dlqTopic));
            long deadline = System.currentTimeMillis() + Duration.ofSeconds(20).toMillis();
            while (System.currentTimeMillis() < deadline) {
                for (ConsumerRecord<String, String> record : consumer.poll(Duration.ofMillis(500))) {
                    String headerEventId = header(record, CrossPluginWriteEvent.HEADER_EVENT_ID);
                    if (!eventId.toString().equals(headerEventId)) {
                        continue;
                    }
                    assertEquals("form.entity.write.requested",
                            header(record, CrossPluginWriteEvent.HEADER_EVENT_TYPE));
                    String reason = header(record, CrossPluginWriteEvent.HEADER_DLQ_REASON);
                    assertNotNull(reason, "DLQ record must carry dlq_reason");
                    assertTrue(reason.contains("TARGET_PERMANENT_REJECTION"),
                            "DLQ reason must use the applier error code");
                    return;
                }
            }
        }
        throw new AssertionError("Cross-plugin write event was not published to openerp.events.dlq");
    }

    private static String header(ConsumerRecord<?, ?> record, String key) {
        var headerValue = record.headers() == null ? null : record.headers().lastHeader(key);
        return headerValue == null || headerValue.value() == null
                ? null : new String(headerValue.value(), StandardCharsets.UTF_8);
    }

    private void produceDuplicate(EventOutbox event) throws Exception {
        Properties properties = new Properties();
        properties.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, BOOTSTRAP);
        properties.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class.getName());
        properties.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, StringSerializer.class.getName());
        try (KafkaProducer<String, String> producer = new KafkaProducer<>(properties)) {
            ProducerRecord<String, String> duplicate = new ProducerRecord<>(topic,
                    event.tenantId.toString(), event.payload);
            duplicate.headers().add("event_id", event.id.toString().getBytes(StandardCharsets.UTF_8));
            duplicate.headers().add("event_type", event.eventType.getBytes(StandardCharsets.UTF_8));
            duplicate.headers().add("idempotency_key",
                    event.idempotencyKey.getBytes(StandardCharsets.UTF_8));
            duplicate.headers().add("tenant_id", event.tenantId.toString().getBytes(StandardCharsets.UTF_8));
            producer.send(duplicate).get(20, TimeUnit.SECONDS);
        }
    }

    private long targetRows(UUID eventId) {
        return QuarkusTransaction.requiringNew().call(() -> ((Number) entityManager
                .createNativeQuery("SELECT count(*) FROM s21_cross_plugin_write_target WHERE event_id = ?1")
                .setParameter(1, eventId).getSingleResult()).longValue());
    }

    private EventOutbox ack(UUID requestEventId, String type) {
        for (EventOutbox event : QuarkusTransaction.requiringNew().call(() ->
                EventOutbox.<EventOutbox>find("eventType", type).list())) {
            boolean matches = CrossPluginWriteEvent
                    .parseApplied(new com.fasterxml.jackson.databind.ObjectMapper(), event.payload)
                    .map(applied -> requestEventId.equals(applied.requestEventId()))
                    .orElse(false);
            if (matches) {
                return event;
            }
        }
        return null;
    }

    private static void await(BooleanSupplier condition, Duration timeout, String message) {
        awaitValue(() -> condition.getAsBoolean() ? Boolean.TRUE : null, timeout, message);
    }

    private static <T> T awaitValue(java.util.function.Supplier<T> supplier, Duration timeout,
            String message) {
        long deadline = System.currentTimeMillis() + timeout.toMillis();
        while (System.currentTimeMillis() < deadline) {
            T value = supplier.get();
            if (value != null && !Boolean.FALSE.equals(value)) {
                return value;
            }
            try {
                Thread.sleep(250L);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
        throw new AssertionError(message);
    }

    @FunctionalInterface
    private interface BooleanSupplier {
        boolean getAsBoolean();
    }

    private static boolean reachable() {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress("localhost", 9092), 1_000);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    static final class KafkaHandler implements CrossPluginWriteTargetHandler {

        private final String plugin;
        private final EntityManager entityManager;
        private final java.util.concurrent.ConcurrentMap<UUID, AtomicInteger> callsByEvent =
                new java.util.concurrent.ConcurrentHashMap<>();
        volatile boolean permanentFailure;

        KafkaHandler(String plugin, EntityManager entityManager) {
            this.plugin = plugin;
            this.entityManager = entityManager;
        }

        @Override
        public String targetPlugin() {
            return plugin;
        }

        int callsFor(UUID eventId) {
            AtomicInteger calls = callsByEvent.get(eventId);
            return calls == null ? 0 : calls.get();
        }

        @Override
        public Optional<String> apply(CrossPluginWriteCommand command) throws CrossPluginWriteException {
            callsByEvent.computeIfAbsent(command.eventId(), key -> new AtomicInteger())
                    .incrementAndGet();
            if (permanentFailure) {
                throw new CrossPluginWriteException("TARGET_PERMANENT_REJECTION",
                        "permanent test rejection", false);
            }
            entityManager.createNativeQuery("""
                            INSERT INTO s21_cross_plugin_write_target
                                (tenant_id, event_id, target_entity, idempotency_key)
                            VALUES (?1, ?2, ?3, ?4)
                            ON CONFLICT (event_id) DO NOTHING
                            """)
                    .setParameter(1, command.tenantId())
                    .setParameter(2, command.eventId())
                    .setParameter(3, command.targetEntity())
                    .setParameter(4, command.idempotencyKey())
                    .executeUpdate();
            return Optional.of("kafka-" + command.eventId());
        }
    }

    public static class KafkaWriteProfile implements QuarkusTestProfile {

        private static final String RUN_ID = UUID.randomUUID().toString().replace("-", "").substring(0, 8);
        private static final String GROUP = "s21-cross-plugin-kafka-" + RUN_ID;
        private static final String TEST_TOPIC = "openerp.events.s21test." + RUN_ID;
        private static final String TEST_DLQ_TOPIC = "openerp.events.dlq.s21test." + RUN_ID;

        @Override
        public Map<String, String> getConfigOverrides() {
            ensureIsolatedTopics(TEST_TOPIC, TEST_DLQ_TOPIC);
            return Map.ofEntries(
                    Map.entry("openerp.outbox.enabled", "true"),
                    Map.entry("openerp.outbox.transport", "kafka"),
                    Map.entry("openerp.outbox.kafka.bootstrap.servers", BOOTSTRAP),
                    Map.entry("kafka.bootstrap.servers", BOOTSTRAP),
                    Map.entry("openerp.outbox.topic", TEST_TOPIC),
                    Map.entry("openerp.outbox.dlq-topic", TEST_DLQ_TOPIC),
                    Map.entry("openerp.outbox.relay-interval-seconds", "3600"),
                    Map.entry("openerp.cross-plugin-write.kafka-consumer.enabled", "true"),
                    Map.entry("openerp.cross-plugin-write.consumer-group", GROUP),
                    Map.entry("openerp.cross-plugin-write.kafka-consumer.poll-ms", "200"),
                    Map.entry("openerp.cross-plugin-write.kafka-consumer.auto-offset-reset", "earliest"),
                    Map.entry("openerp.cross-plugin-write.retry.enabled", "false"),
                    Map.entry("openerp.cross-plugin-write.max-attempts", "3"),
                    Map.entry("openerp.cross-plugin-write.ack-timeout-seconds", "1800"));
        }
    }
}
