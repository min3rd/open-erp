package com.vn9melody.openerp.modules.eventhub.crossplugin;

import com.vn9melody.openerp.core.tenancy.TenantJpaContext;
import io.quarkus.runtime.ShutdownEvent;
import io.quarkus.runtime.StartupEvent;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.inject.Inject;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Properties;
import java.util.UUID;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.ConsumerRecords;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.clients.consumer.OffsetAndMetadata;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.errors.WakeupException;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

/**
 * Optional Kafka consumer for cross-plugin write events handled inside the Core
 * JVM. Disabled by default: in SaaS each target plugin consumes the topic with
 * its own consumer group, while the Core retry job handles in-process appliers.
 *
 * <p>Offsets are committed after each handled record. Failures are persisted in
 * {@code event_consumer_retry} before the commit, so an at-least-once redelivery
 * is idempotent and never loses the event.</p>
 */
@ApplicationScoped
public class CrossPluginWriteKafkaConsumerJob {

    private static final Logger LOG = Logger.getLogger(CrossPluginWriteKafkaConsumerJob.class);

    @Inject
    CrossPluginWriteConsumerService consumerService;

    @ConfigProperty(name = "openerp.cross-plugin-write.kafka-consumer.enabled", defaultValue = "false")
    boolean enabled;

    @ConfigProperty(name = "openerp.cross-plugin-write.consumer-group",
            defaultValue = "openerp-cross-plugin-write-core")
    String consumerGroup;

    @ConfigProperty(name = "openerp.cross-plugin-write.kafka-consumer.poll-ms", defaultValue = "500")
    long pollMs;

    @ConfigProperty(name = "openerp.cross-plugin-write.kafka-consumer.auto-offset-reset",
            defaultValue = "latest")
    String autoOffsetReset;

    // TASK-650 / HANDOFF-S21-073: the record-per-poll cap was hard-coded to 10,
    // forcing many poll/commit round-trips per batch and capping consumer drain
    // throughput when several JVMs share one topic. Configurable so the scale
    // overlay can raise it to drain a whole batch in one poll.
    @ConfigProperty(name = "openerp.crossplugin-write.kafka.max-poll-records", defaultValue = "500")
    int maxPollRecords;

    @ConfigProperty(name = "openerp.outbox.kafka.bootstrap.servers", defaultValue = "localhost:9092")
    String bootstrapServers;

    @ConfigProperty(name = "openerp.outbox.topic", defaultValue = "openerp.events")
    String topic;

    private volatile boolean running;
    private volatile KafkaConsumer<String, String> consumer;
    private Thread worker;

    void onStart(@Observes StartupEvent event) {
        if (!enabled) {
            LOG.info("Cross-plugin write Kafka consumer disabled");
            return;
        }
        running = true;
        worker = Thread.ofPlatform()
                .daemon(true)
                .name("cross-plugin-write-kafka-consumer")
                .start(this::loop);
        LOG.infof("Cross-plugin write Kafka consumer registered (topic=%s group=%s max_poll_records=%d)",
                topic, consumerGroup, maxPollRecords);
    }

    void onStop(@Observes ShutdownEvent event) {
        running = false;
        KafkaConsumer<String, String> current = consumer;
        if (current != null) {
            current.wakeup();
        }
        Thread currentWorker = worker;
        if (currentWorker != null) {
            try {
                currentWorker.join(5_000L);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }

    private void loop() {
        KafkaConsumer<String, String> kafkaConsumer = new KafkaConsumer<>(properties());
        consumer = kafkaConsumer;
        try {
            kafkaConsumer.subscribe(List.of(topic));
            while (running) {
                ConsumerRecords<String, String> records = kafkaConsumer.poll(Duration.ofMillis(pollMs));
                for (ConsumerRecord<String, String> record : records) {
                    if (!handle(record, kafkaConsumer)) {
                        // Retry the same offset after a transient infrastructure
                        // failure; the consumer state is persisted server-side.
                        kafkaConsumer.seek(new TopicPartition(record.topic(), record.partition()),
                                record.offset());
                        sleepQuietly();
                        break;
                    }
                }
            }
        } catch (WakeupException e) {
            if (running) {
                LOG.warn("Cross-plugin write Kafka consumer wakeup without shutdown");
            }
        } catch (RuntimeException e) {
            LOG.errorf("Cross-plugin write Kafka consumer stopped: %s", e.getMessage());
        } finally {
            try {
                kafkaConsumer.close(Duration.ofSeconds(2));
            } catch (RuntimeException e) {
                LOG.debugf("Cross-plugin write Kafka consumer close failed: %s", e.getMessage());
            }
            consumer = null;
        }
    }

    /** @return true when the record was handled and its offset can be committed. */
    private boolean handle(ConsumerRecord<String, String> record,
            KafkaConsumer<String, String> kafkaConsumer) {
        String eventType = header(record, CrossPluginWriteEvent.HEADER_EVENT_TYPE);
        if (eventType == null || com.vn9melody.openerp.modules.eventhub.outbox.OutboxEventType
                .fromWireName(eventType) == null) {
            commit(kafkaConsumer, record);
            return true;
        }
        String eventIdHeader = header(record, CrossPluginWriteEvent.HEADER_EVENT_ID);
        if (eventIdHeader == null || eventIdHeader.isBlank()) {
            LOG.warnf("Cross-plugin write Kafka record without event_id partition=%d offset=%d",
                    record.partition(), record.offset());
            commit(kafkaConsumer, record);
            return true;
        }
        try {
            UUID eventId = UUID.fromString(eventIdHeader);
            UUID tenantId = optionalUuid(header(record, CrossPluginWriteEvent.HEADER_TENANT_ID));
            CrossPluginWriteConsumerService.ConsumedEvent event =
                    new CrossPluginWriteConsumerService.ConsumedEvent(eventId, tenantId, eventType,
                            record.value(),
                            header(record, CrossPluginWriteEvent.HEADER_IDEMPOTENCY_KEY),
                            null, 0);
            CrossPluginWriteConsumerService.ConsumeOutcome outcome = TenantJpaContext
                    .withPlatformContext(() -> consumerService.consume(event,
                            header(record, CrossPluginWriteEvent.HEADER_TRACEPARENT)));
            LOG.debugf("Cross-plugin write Kafka consumed event_id=%s type=%s result=%s",
                    eventId, eventType, outcome.result());
            commit(kafkaConsumer, record);
            return true;
        } catch (RuntimeException e) {
            LOG.errorf("Cross-plugin write Kafka record failed partition=%d offset=%d: %s",
                    record.partition(), record.offset(), e.getMessage());
            return false;
        }
    }

    private static void commit(KafkaConsumer<String, String> kafkaConsumer,
            ConsumerRecord<String, String> record) {
        TopicPartition partition = new TopicPartition(record.topic(), record.partition());
        try {
            kafkaConsumer.commitSync(java.util.Map.of(partition,
                    new OffsetAndMetadata(record.offset() + 1)));
        } catch (org.apache.kafka.clients.consumer.CommitFailedException e) {
            // A rebalance raced the commit. The event was already processed and
            // is protected by event_consumer_checkpoint, so a redelivery is safe.
            LOG.warnf("Cross-plugin write Kafka commit skipped after rebalance: %s", e.getMessage());
        }
    }

    private Properties properties() {
        Properties properties = new Properties();
        properties.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
        properties.put(ConsumerConfig.GROUP_ID_CONFIG, consumerGroup);
        properties.put(ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG, "false");
        properties.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG,
                autoOffsetReset == null || autoOffsetReset.isBlank() ? "latest" : autoOffsetReset);
        properties.put(ConsumerConfig.MAX_POLL_RECORDS_CONFIG, Integer.toString(maxPollRecords));
        properties.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class.getName());
        properties.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class.getName());
        return properties;
    }

    private static String header(ConsumerRecord<?, ?> record, String key) {
        var header = record.headers() == null ? null : record.headers().lastHeader(key);
        return header == null || header.value() == null
                ? null : new String(header.value(), StandardCharsets.UTF_8);
    }

    private static UUID optionalUuid(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private static void sleepQuietly() {
        try {
            Thread.sleep(1_000L);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
