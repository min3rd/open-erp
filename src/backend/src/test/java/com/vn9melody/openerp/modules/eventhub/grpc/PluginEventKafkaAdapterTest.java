package com.vn9melody.openerp.modules.eventhub.grpc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.vn9melody.openerp.modules.eventhub.outbox.EventOutbox;
import com.vn9melody.openerp.modules.eventhub.outbox.OutboxRelayService;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.QuarkusTestProfile;
import io.quarkus.test.junit.TestProfile;
import jakarta.inject.Inject;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.apache.kafka.clients.admin.AdminClient;
import org.apache.kafka.clients.admin.AdminClientConfig;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.ConsumerRecords;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * TASK-641 / X11 on a real Kafka broker: the typed plugin event reaches
 * {@code openerp.events} through the Core outbox, and the same
 * {@code event_delivery_id} is idempotent (no second outbox row / Kafka event).
 */
@QuarkusTest
@TestProfile(PluginEventKafkaAdapterTest.EventKafkaProfile.class)
class PluginEventKafkaAdapterTest {

    private static final String BOOTSTRAP = "localhost:9092";

    @ConfigProperty(name = "openerp.outbox.topic")
    String topic;

    @Inject
    PluginEventKafkaAdapter adapter;

    @Inject
    OutboxRelayService relayService;

    @Inject
    ObjectMapper objectMapper;

    @Test
    @DisplayName("typed plugin business event is published to Kafka once and deduped by event_delivery_id")
    void publishesTypedEventOnce() throws Exception {
        Assumptions.assumeTrue(reachable(), "Kafka is not running on localhost:9092");
        UUID tenantId = UUID.fromString("00000000-0000-4000-a000-000000000001");
        UUID deliveryId = UUID.randomUUID();
        PluginEventKafkaAdapter.GrpcCaller caller =
                new PluginEventKafkaAdapter.GrpcCaller(tenantId, "form", "s21-kafka-trace");
        ObjectNode payload = objectMapper.createObjectNode().put("change_request_id", "cr-1");
        PluginEventKafkaAdapter.BusinessEvent event = new PluginEventKafkaAdapter.BusinessEvent(
                deliveryId, "workflow.instance.completed", "WorkflowInstance", "inst-1", payload);

        PluginEventKafkaAdapter.PublishAck first = adapter.publish(caller, event);
        PluginEventKafkaAdapter.PublishAck replay = adapter.publish(caller, event);
        assertTrue(first.created(), "first publish must create a new delivery");
        assertFalse(replay.created(), "same event_delivery_id must be an idempotent duplicate");
        assertEquals(1L, QuarkusTransaction.requiringNew().call(() ->
                EventOutbox.count("idempotencyKey", deliveryId.toString())));

        int published = QuarkusTransaction.requiringNew().call(() -> relayService.relayBatch());
        assertTrue(published >= 1, "the typed event must be relayed to Kafka");
        EventOutbox row = QuarkusTransaction.requiringNew().call(() ->
                EventOutbox.find("idempotencyKey", deliveryId.toString()).firstResult());
        assertNotNull(row);
        assertEquals(EventOutbox.STATUS_PUBLISHED, row.status);
        assertTrue(row.payload.contains("workflow.instance.completed"));

        assertTrue(awaitKafkaRecord(deliveryId.toString()),
                "typed event did not appear on the real Kafka topic");
    }

    private boolean awaitKafkaRecord(String deliveryId) {
        Properties properties = new Properties();
        properties.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, BOOTSTRAP);
        properties.put(ConsumerConfig.GROUP_ID_CONFIG, "s21-event-" + UUID.randomUUID());
        properties.put(ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG, "true");
        properties.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
        properties.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class.getName());
        properties.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class.getName());
        long deadline = System.currentTimeMillis() + 30_000L;
        try (KafkaConsumer<String, String> consumer = new KafkaConsumer<>(properties)) {
            consumer.subscribe(List.of(topic));
            while (System.currentTimeMillis() < deadline) {
                ConsumerRecords<String, String> records = consumer.poll(Duration.ofMillis(500));
                for (ConsumerRecord<String, String> record : records) {
                    if (record.value() != null && record.value().contains(deliveryId)) {
                        return true;
                    }
                }
            }
        } catch (RuntimeException e) {
            return false;
        }
        return false;
    }

    private static boolean reachable() {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress("localhost", 9092), 1_000);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public static class EventKafkaProfile implements QuarkusTestProfile {
        private static final String RUN_ID = UUID.randomUUID().toString().replace("-", "").substring(0, 8);
        private static final String TEST_TOPIC = "openerp.events.s21event." + RUN_ID;
        private static final String TEST_DLQ_TOPIC = "openerp.events.dlq.s21event." + RUN_ID;

        @Override
        public Map<String, String> getConfigOverrides() {
            Properties adminProps = new Properties();
            adminProps.put(AdminClientConfig.BOOTSTRAP_SERVERS_CONFIG, BOOTSTRAP);
            try (AdminClient admin = AdminClient.create(adminProps)) {
                admin.createTopics(List.of(
                        new NewTopic(TEST_TOPIC, 1, (short) 1),
                        new NewTopic(TEST_DLQ_TOPIC, 1, (short) 1)))
                        .all().get(10, TimeUnit.SECONDS);
            } catch (Exception ignored) {
                // topic may already exist / auto-create on first produce
            }
            return Map.ofEntries(
                    Map.entry("openerp.outbox.enabled", "true"),
                    Map.entry("openerp.outbox.transport", "kafka"),
                    Map.entry("openerp.outbox.kafka.bootstrap.servers", BOOTSTRAP),
                    Map.entry("kafka.bootstrap.servers", BOOTSTRAP),
                    Map.entry("openerp.outbox.topic", TEST_TOPIC),
                    Map.entry("openerp.outbox.dlq-topic", TEST_DLQ_TOPIC),
                    Map.entry("openerp.outbox.relay-interval-seconds", "3600"));
        }
    }
}
