package com.vn9melody.openerp.modules.eventhub.crossplugin;

import static com.vn9melody.openerp.modules.eventhub.crossplugin.CrossPluginWriteTestSupport.PRODUCER_PLUGIN;
import static com.vn9melody.openerp.modules.eventhub.crossplugin.CrossPluginWriteTestSupport.TARGET_ENTITY;
import static com.vn9melody.openerp.modules.eventhub.crossplugin.CrossPluginWriteTestSupport.TARGET_PLUGIN;
import static com.vn9melody.openerp.modules.eventhub.crossplugin.CrossPluginWriteTestSupport.TENANT_A;
import static com.vn9melody.openerp.modules.eventhub.crossplugin.CrossPluginWriteTestSupport.record;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vn9melody.openerp.modules.eventhub.outbox.EventConsumerCheckpoint;
import com.vn9melody.openerp.modules.eventhub.outbox.EventOutbox;
import com.vn9melody.openerp.modules.plugin.service.PluginRuntimeGatewayService;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.QuarkusTestProfile;
import io.quarkus.test.junit.TestProfile;
import io.quarkus.test.junit.mockito.InjectMock;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.transaction.Transactional;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * TASK-622 / T21-11: SaaS target dispatch through
 * {@link PluginRuntimeGatewayService#forward}. The HTTP transport is mocked
 * (host port 8080 is occupied by the running web container); settlement,
 * checkpoint, retry and DLQ state are verified on real PostgreSQL.
 */
@QuarkusTest
@TestProfile(CrossPluginWriteSaasDispatchTest.SaasProfile.class)
class CrossPluginWriteSaasDispatchTest {

    private static final String CONSUMER_GROUP = "cross-plugin-write-" + TARGET_PLUGIN;

    @InjectMock
    PluginRuntimeGatewayService gateway;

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
        reset(gateway);
        CrossPluginWriteTestSupport.createTargetTable(entityManager);
        CrossPluginWriteTestSupport.cleanup(entityManager);
        CrossPluginWriteTestSupport.seedRegistry(entityManager, TARGET_ENTITY);
    }

    @Test
    @DisplayName("2xx dispatches the Core-minted command and settles applied with the aggregate id")
    void twoHundredApplies() {
        stub(200, """
                {"success":true,"code":"CROSS_PLUGIN_WRITE_TARGET_APPLIED",
                 "message":"Cross-plugin write applied.","params":{},
                 "data":{"aggregate_id":"employee-1001"}}
                """);
        UUID eventId = createRequest("saas-ok-" + UUID.randomUUID());

        CrossPluginWriteConsumerService.ConsumeOutcome outcome = consume(eventId);

        assertEquals(CrossPluginWriteConsumerService.ConsumeResult.PROCESSED, outcome.result());
        EventOutbox applied = settlement(eventId, "form.entity.write.applied");
        assertNotNull(applied);
        assertEquals("employee-1001", CrossPluginWriteEvent
                .parseApplied(objectMapper, applied.payload).orElseThrow().aggregateId());
        assertNull(settlement(eventId, "form.entity.write.failed"));
        assertEquals(1L, checkpointRows(eventId));
        verify(gateway).forwardInternalCommand(eq(TENANT_A), eq(TARGET_PLUGIN), eq(eventId),
                eq("application/json"), any(byte[].class));
    }

    @Test
    @DisplayName("an idempotent 409 duplicate is treated as applied without a retry")
    void duplicateConflictIsApplied() {
        stub(409, """
                {"success":false,"code":"CROSS_PLUGIN_WRITE_TARGET_DUPLICATE",
                 "message":"Already applied.","params":{"event_id":"x"},
                 "data":{"aggregate_id":"employee-1001"},"errors":[],"timestamp":"2026-12-09T00:00:00Z"}
                """);
        UUID eventId = createRequest("saas-duplicate-" + UUID.randomUUID());

        CrossPluginWriteConsumerService.ConsumeOutcome outcome = consume(eventId);

        assertEquals(CrossPluginWriteConsumerService.ConsumeResult.PROCESSED, outcome.result());
        assertNotNull(settlement(eventId, "form.entity.write.applied"));
        assertEquals(0L, retryRows(eventId));
    }

    @Test
    @DisplayName("a structured 422 is a terminal failure with the target error code and no retry")
    void businessRejectionIsTerminal() {
        stub(422, """
                {"success":false,"code":"CROSS_PLUGIN_WRITE_TARGET_APPLY_FAILED",
                 "message":"Record rejected.","params":{"reason_code":"DUPLICATE_CODE"},
                 "errors":[],"timestamp":"2026-12-09T00:00:00Z"}
                """);
        UUID eventId = createRequest("saas-rejected-" + UUID.randomUUID());

        CrossPluginWriteConsumerService.ConsumeOutcome outcome = consume(eventId);

        assertEquals(CrossPluginWriteConsumerService.ConsumeResult.PROCESSED, outcome.result());
        EventOutbox failed = settlement(eventId, "form.entity.write.failed");
        assertNotNull(failed);
        assertEquals("CROSS_PLUGIN_WRITE_TARGET_APPLY_FAILED",
                CrossPluginWriteEvent.parseFailed(objectMapper, failed.payload).orElseThrow().errorCode());
        assertEquals(0L, retryRows(eventId));
        assertEquals(1L, checkpointRows(eventId));
    }

    @Test
    @DisplayName("5xx schedules a retry and does not settle yet")
    void temporaryFailureSchedulesRetry() {
        stub(503, """
                {"success":false,"code":"CROSS_PLUGIN_WRITE_TARGET_UNAVAILABLE",
                 "message":"Target unavailable.","params":{},"errors":[],
                 "timestamp":"2026-12-09T00:00:00Z"}
                """);
        UUID eventId = createRequest("saas-5xx-" + UUID.randomUUID());

        CrossPluginWriteConsumerService.ConsumeOutcome outcome = consume(eventId);

        assertEquals(CrossPluginWriteConsumerService.ConsumeResult.RETRY_SCHEDULED, outcome.result());
        EventConsumerRetry retry = retryRow(eventId);
        assertNotNull(retry);
        assertEquals(EventConsumerRetry.STATUS_RETRY, retry.status);
        assertEquals(1, retry.attempts);
        assertNull(settlement(eventId, "form.entity.write.applied"));
        assertNull(settlement(eventId, "form.entity.write.failed"));
    }

    @Test
    @DisplayName("404 without a target error envelope is a terminal TARGET_UNAVAILABLE with DLQ")
    void missingEndpointGoesToDlq() {
        stub(404, "");
        UUID eventId = createRequest("saas-404-" + UUID.randomUUID());

        CrossPluginWriteConsumerService.ConsumeOutcome outcome = consume(eventId);

        assertEquals(CrossPluginWriteConsumerService.ConsumeResult.DEAD_LETTER, outcome.result());
        EventConsumerRetry retry = retryRow(eventId);
        assertNotNull(retry);
        assertEquals(EventConsumerRetry.STATUS_DLQ, retry.status);
        EventOutbox failed = settlement(eventId, "form.entity.write.failed");
        assertNotNull(failed);
        assertEquals(CrossPluginWriteCode.CROSS_PLUGIN_WRITE_TARGET_UNAVAILABLE,
                CrossPluginWriteEvent.parseFailed(objectMapper, failed.payload).orElseThrow().errorCode());
    }

    private void stub(int status, String body) {
        when(gateway.forwardInternalCommand(eq(TENANT_A), eq(TARGET_PLUGIN), any(UUID.class),
                eq("application/json"), any(byte[].class)))
                .thenReturn(new PluginRuntimeGatewayService.GatewayResponse(status,
                        "application/json", body.getBytes(StandardCharsets.UTF_8)));
    }

    private UUID createRequest(String key) {
        return QuarkusTransaction.requiringNew().call(() ->
                writeService.request(TENANT_A, PRODUCER_PLUGIN, TARGET_PLUGIN, TARGET_ENTITY,
                        record(objectMapper), key).eventId());
    }

    private CrossPluginWriteConsumerService.ConsumeOutcome consume(UUID eventId) {
        EventOutbox event = QuarkusTransaction.requiringNew().call(() -> EventOutbox.findById(eventId));
        return consumerService.consume(
                CrossPluginWriteConsumerService.ConsumedEvent.fromOutbox(event), null);
    }

    private EventOutbox settlement(UUID requestEventId, String type) {
        return QuarkusTransaction.requiringNew().call(() ->
                EventOutbox.find("aggregateId = ?1 and eventType = ?2",
                        requestEventId.toString(), type).firstResult());
    }

    private EventConsumerRetry retryRow(UUID eventId) {
        return QuarkusTransaction.requiringNew().call(() ->
                EventConsumerRetry.find("eventId = ?1", eventId).firstResult());
    }

    private long retryRows(UUID eventId) {
        return QuarkusTransaction.requiringNew().call(() ->
                EventConsumerRetry.count("eventId = ?1", eventId));
    }

    private long checkpointRows(UUID eventId) {
        return QuarkusTransaction.requiringNew().call(() ->
                EventConsumerCheckpoint.count("consumerGroup = ?1 and eventId = ?2",
                        CONSUMER_GROUP, eventId));
    }

    public static class SaasProfile implements QuarkusTestProfile {
        @Override
        public Map<String, String> getConfigOverrides() {
            return Map.of(
                    "openerp.outbox.enabled", "true",
                    "openerp.outbox.transport", "noop",
                    "openerp.outbox.relay-interval-seconds", "3600",
                    "openerp.cross-plugin-write.retry.enabled", "false",
                    "openerp.cross-plugin-write.kafka-consumer.enabled", "false",
                    "openerp.cross-plugin-write.ack-timeout.enabled", "false",
                    "openerp.cross-plugin-write.max-attempts", "3",
                    "openerp.cross-plugin-write.base-backoff-seconds", "1",
                    "openerp.cross-plugin-write.max-backoff-seconds", "1");
        }
    }
}
