package com.vn9melody.openerp.modules.eventhub.crossplugin;

import static com.vn9melody.openerp.modules.eventhub.crossplugin.CrossPluginWriteTestSupport.PRODUCER_PLUGIN;
import static com.vn9melody.openerp.modules.eventhub.crossplugin.CrossPluginWriteTestSupport.TARGET_ENTITY;
import static com.vn9melody.openerp.modules.eventhub.crossplugin.CrossPluginWriteTestSupport.TARGET_PLUGIN;
import static com.vn9melody.openerp.modules.eventhub.crossplugin.CrossPluginWriteTestSupport.TENANT_A;
import static com.vn9melody.openerp.modules.eventhub.crossplugin.CrossPluginWriteTestSupport.record;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vn9melody.openerp.modules.deployment.service.DeploymentStateService;
import com.vn9melody.openerp.modules.eventhub.outbox.EventOutbox;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.QuarkusTestProfile;
import io.quarkus.test.junit.TestProfile;
import io.quarkus.test.junit.mockito.InjectMock;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.transaction.Transactional;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * TASK-622 / T21-05: in-process deployments cannot dial a container URL. When
 * the target registers no handler the event must fail terminally instead of
 * retrying an impossible HTTP call.
 */
@QuarkusTest
@TestProfile(CrossPluginWriteInProcessMissingHandlerTest.InProcessProfile.class)
class CrossPluginWriteInProcessMissingHandlerTest {

    @InjectMock
    DeploymentStateService deploymentStateService;

    @Inject
    EntityManager entityManager;

    @Inject
    ObjectMapper objectMapper;

    @Inject
    CrossPluginWriteService writeService;

    @Inject
    CrossPluginWriteConsumerService consumerService;

    @BeforeEach
    @Transactional
    void setUp() {
        when(deploymentStateService.isSingleCompany()).thenReturn(true);
        CrossPluginWriteTestSupport.createTargetTable(entityManager);
        CrossPluginWriteTestSupport.cleanup(entityManager);
        CrossPluginWriteTestSupport.seedRegistry(entityManager, TARGET_ENTITY);
    }

    @Test
    @DisplayName("in-process target without a handler fails TARGET_UNAVAILABLE with a DLQ row")
    void missingInProcessHandlerIsTerminal() {
        UUID eventId = QuarkusTransaction.requiringNew().call(() ->
                writeService.request(TENANT_A, PRODUCER_PLUGIN, TARGET_PLUGIN, TARGET_ENTITY,
                        record(objectMapper), "inprocess-missing-" + UUID.randomUUID()).eventId());
        EventOutbox event = QuarkusTransaction.requiringNew().call(() -> EventOutbox.findById(eventId));

        CrossPluginWriteConsumerService.ConsumeOutcome outcome = consumerService.consume(
                CrossPluginWriteConsumerService.ConsumedEvent.fromOutbox(event), null);

        assertEquals(CrossPluginWriteConsumerService.ConsumeResult.DEAD_LETTER, outcome.result());
        EventConsumerRetry retry = QuarkusTransaction.requiringNew().call(() ->
                EventConsumerRetry.find("eventId = ?1", eventId).firstResult());
        assertNotNull(retry);
        assertEquals(EventConsumerRetry.STATUS_DLQ, retry.status);
        EventOutbox failed = QuarkusTransaction.requiringNew().call(() ->
                EventOutbox.find("aggregateId = ?1 and eventType = ?2",
                        eventId.toString(), "form.entity.write.failed").firstResult());
        assertNotNull(failed);
        assertEquals(CrossPluginWriteCode.CROSS_PLUGIN_WRITE_TARGET_UNAVAILABLE,
                CrossPluginWriteEvent.parseFailed(objectMapper, failed.payload)
                        .orElseThrow().errorCode());
    }

    public static class InProcessProfile implements QuarkusTestProfile {
        @Override
        public Map<String, String> getConfigOverrides() {
            return Map.of(
                    "openerp.outbox.enabled", "true",
                    "openerp.outbox.transport", "noop",
                    "openerp.outbox.relay-interval-seconds", "3600",
                    "openerp.cross-plugin-write.retry.enabled", "false",
                    "openerp.cross-plugin-write.kafka-consumer.enabled", "false",
                    "openerp.cross-plugin-write.ack-timeout.enabled", "false");
        }
    }
}
