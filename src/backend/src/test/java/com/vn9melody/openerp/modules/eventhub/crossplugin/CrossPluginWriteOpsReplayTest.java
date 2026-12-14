package com.vn9melody.openerp.modules.eventhub.crossplugin;

import static com.vn9melody.openerp.modules.eventhub.crossplugin.CrossPluginWriteTestSupport.PRODUCER_PLUGIN;
import static com.vn9melody.openerp.modules.eventhub.crossplugin.CrossPluginWriteTestSupport.TARGET_ENTITY;
import static com.vn9melody.openerp.modules.eventhub.crossplugin.CrossPluginWriteTestSupport.TARGET_PLUGIN;
import static com.vn9melody.openerp.modules.eventhub.crossplugin.CrossPluginWriteTestSupport.TENANT_A;
import static com.vn9melody.openerp.modules.eventhub.crossplugin.CrossPluginWriteTestSupport.TENANT_B;
import static com.vn9melody.openerp.modules.eventhub.crossplugin.CrossPluginWriteTestSupport.record;
import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.notNullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vn9melody.openerp.core.api.ApiException;
import com.vn9melody.openerp.core.enums.PlatformAdminRole;
import com.vn9melody.openerp.core.enums.PlatformAdminStatus;
import com.vn9melody.openerp.core.security.PasswordHashService;
import com.vn9melody.openerp.modules.eventhub.outbox.EventOutbox;
import com.vn9melody.openerp.modules.platform.PlatformTestSupport;
import com.vn9melody.openerp.modules.platform.api.PlatformErrorCode;
import com.vn9melody.openerp.modules.plugin.model.PluginOperationLog;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.redis.datasource.RedisDataSource;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.QuarkusTestProfile;
import io.quarkus.test.junit.TestProfile;
import io.restassured.http.ContentType;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.transaction.Transactional;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * CONF-S21-001 1.3 M-12 Option B / T21-15 / V-ARCH-45 on real PostgreSQL 16 +
 * Redis: verifies controlled ops replay and inbox reconciliation without auto
 * flipping FAILED -> APPLIED and without creating duplicate target rows.
 */
@QuarkusTest
@TestProfile(CrossPluginWriteOpsReplayTest.ReplayProfile.class)
class CrossPluginWriteOpsReplayTest {

    private static final String SA_EMAIL = PlatformTestSupport.PREFIX + "cpw-replay-sa@example.com";
    private static final String SUPPORT_EMAIL =
            PlatformTestSupport.PREFIX + "cpw-replay-sup@example.com";

    @Inject
    EntityManager entityManager;

    @Inject
    ObjectMapper objectMapper;

    @Inject
    CrossPluginWriteService writeService;

    @Inject
    CrossPluginWriteAckTimeoutService timeoutService;

    @Inject
    CrossPluginWriteOpsReplayService replayService;

    @Inject
    CrossPluginWriteHandlerRegistry handlerRegistry;

    @Inject
    PasswordHashService passwordHashService;

    @Inject
    RedisDataSource redis;

    private CountingIdempotentHandler handler;
    private String superToken;
    private String supportToken;

    @BeforeEach
    void setUp() {
        QuarkusTransaction.requiringNew().run(() -> {
            PlatformTestSupport.cleanup(entityManager);
            CrossPluginWriteTestSupport.createTargetTable(entityManager);
            CrossPluginWriteTestSupport.cleanup(entityManager);
            CrossPluginWriteTestSupport.seedRegistry(entityManager, TARGET_ENTITY);
            PlatformTestSupport.createPlatformAdmin(SA_EMAIL, PlatformAdminRole.SUPER_ADMIN,
                    PlatformAdminStatus.ACTIVE, passwordHashService);
            PlatformTestSupport.createPlatformAdmin(SUPPORT_EMAIL,
                    PlatformAdminRole.SUPPORT_ENGINEER, PlatformAdminStatus.ACTIVE,
                    passwordHashService);
        });
        PlatformTestSupport.clearRedis(redis);
        superToken = login(SA_EMAIL);
        supportToken = login(SUPPORT_EMAIL);
        handler = new CountingIdempotentHandler(entityManager);
        handlerRegistry.register(handler);
    }

    @AfterEach
    void tearDown() {
        handlerRegistry.unregister(TARGET_PLUGIN);
        QuarkusTransaction.requiringNew().run(() -> {
            CrossPluginWriteTestSupport.cleanup(entityManager);
            PlatformTestSupport.cleanup(entityManager);
        });
        PlatformTestSupport.clearRedis(redis);
    }

    @Test
    @DisplayName("T21-15: inboxAlreadyApplied=true reconciles with audit, zero re-dispatch and no FAILED->APPLIED flip")
    void reconcileWhenInboxAlreadyAppliedDoesNotRedispatchOrFlipSettlement() {
        String key = "m12-reconcile-" + UUID.randomUUID();
        UUID eventId = createTimedOutEvent(TENANT_A, key);

        given().header("Authorization", "Bearer " + superToken)
                .header("X-Request-Id", "trace-m12-rec-1")
                .contentType(ContentType.JSON)
                .body(Map.of(
                        "tenant_id", TENANT_A.toString(),
                        "inbox_already_applied", true,
                        "existing_aggregate_id", "emp-existing-99",
                        "reason", "INC-2115 inbox verified"))
                .when().post("/api/v1/platform/cross-plugin-writes/" + eventId + "/replay")
                .then().statusCode(200)
                .body("success", equalTo(true))
                .body("code", equalTo(CrossPluginWriteCode.CROSS_PLUGIN_WRITE_OPS_REPLAY_COMPLETED))
                .body("data.event_id", equalTo(eventId.toString()))
                .body("data.outcome", equalTo("RECONCILED_ALREADY_APPLIED"))
                .body("data.inbox_already_applied", equalTo(true))
                .body("data.aggregate_id", equalTo("emp-existing-99"))
                .body("data.actor_id", equalTo(SA_EMAIL))
                .body("data.trace_id", equalTo("trace-m12-rec-1"))
                .body("data.audited_at", notNullValue());

        assertEquals(0, handler.calls.get(), "Reconciliation must not re-dispatch to target");
        // M-12 Option B: settlement stays FAILED; late applied stays 409.
        assertEquals(1L, settlementCount(eventId, "form.entity.write.failed"));
        assertEquals(0L, settlementCount(eventId, "form.entity.write.applied"));
        ApiException late = assertThrows(ApiException.class, () ->
                QuarkusTransaction.requiringNew().run(() ->
                        writeService.applied(TENANT_A, TARGET_PLUGIN, eventId, "emp-existing-99")));
        assertEquals(409, late.getStatusCode());
        assertEquals(CrossPluginWriteCode.CROSS_PLUGIN_WRITE_ALREADY_SETTLED, late.getCode());

        PluginOperationLog audit = QuarkusTransaction.requiringNew().call(() ->
                PluginOperationLog.find("operationId = ?1 and step = ?2",
                        eventId, CrossPluginWriteOpsReplayService.STEP_OPS_REPLAY_RECONCILED)
                        .firstResult());
        assertTrue(audit != null, "OPS_REPLAY_RECONCILED audit row must exist");
        assertEquals("OK", audit.result);
        assertEquals(SA_EMAIL, audit.detail.get(CrossPluginWritePayloadKey.ACTOR_ID.wireName()).asText());
        assertEquals("trace-m12-rec-1",
                audit.detail.get(CrossPluginWritePayloadKey.TRACE_ID.wireName()).asText());
        assertTrue(audit.detail.get(CrossPluginWritePayloadKey.INBOX_ALREADY_APPLIED.wireName()).asBoolean());
    }

    @Test
    @DisplayName("T21-15: inboxAlreadyApplied=false replays with original event_id/idempotency_key without duplicates")
    void replayWhenInboxMissingAppliesAtMostOnceAndAudits() {
        String key = "m12-replay-" + UUID.randomUUID();
        UUID eventId = createTimedOutEvent(TENANT_A, key);

        CrossPluginWriteOpsReplayService.OpsReplayResult first = replayService.replay(
                TENANT_A, eventId, false, null, "INC-2116 replay", SA_EMAIL, "trace-m12-rep-1");
        assertEquals(CrossPluginWriteOpsReplayService.OpsReplayOutcome.REPLAYED_APPLIED,
                first.outcome());
        assertEquals(eventId, first.eventId());
        assertEquals(key, first.idempotencyKey());
        assertEquals("agg-" + eventId, first.aggregateId());
        assertEquals(1L, targetRows(eventId), "Target table must have exactly one row");

        // Replaying a second time with the same original event_id/idempotency_key must not create duplicates.
        CrossPluginWriteOpsReplayService.OpsReplayResult second = replayService.replay(
                TENANT_A, eventId, false, null, "INC-2116 retry", SA_EMAIL, "trace-m12-rep-2");
        assertEquals(CrossPluginWriteOpsReplayService.OpsReplayOutcome.REPLAYED_APPLIED,
                second.outcome());
        assertEquals(1L, targetRows(eventId),
                "Idempotent target inbox must prevent duplicate business records");
        // Settlement still stays FAILED (no auto FAILED -> APPLIED).
        assertEquals(1L, settlementCount(eventId, "form.entity.write.failed"));
        assertEquals(0L, settlementCount(eventId, "form.entity.write.applied"));
        assertEquals(2L, QuarkusTransaction.requiringNew().call(() ->
                PluginOperationLog.count("operationId = ?1 and step = ?2",
                        eventId, CrossPluginWriteOpsReplayService.STEP_OPS_REPLAY_APPLIED)));
    }

    @Test
    @DisplayName("Ops replay enforces SUPER_ADMIN, tenant isolation and eligibility (403/404/409)")
    void opsReplayEnforcesRoleTenantAndEligibility() {
        UUID pendingEvent = QuarkusTransaction.requiringNew().call(() ->
                writeService.request(TENANT_A, PRODUCER_PLUGIN, TARGET_PLUGIN, TARGET_ENTITY,
                        record(objectMapper), "m12-pending-" + UUID.randomUUID()).eventId());

        // SUPPORT_ENGINEER is forbidden (403).
        given().header("Authorization", "Bearer " + supportToken)
                .contentType(ContentType.JSON)
                .body(Map.of("tenant_id", TENANT_A.toString(), "inbox_already_applied", false))
                .when().post("/api/v1/platform/cross-plugin-writes/" + pendingEvent + "/replay")
                .then().statusCode(403)
                .body("code", equalTo(PlatformErrorCode.PLATFORM_ACCESS_DENIED));

        // PENDING event is not eligible (409).
        given().header("Authorization", "Bearer " + superToken)
                .contentType(ContentType.JSON)
                .body(Map.of("tenant_id", TENANT_A.toString(), "inbox_already_applied", false))
                .when().post("/api/v1/platform/cross-plugin-writes/" + pendingEvent + "/replay")
                .then().statusCode(409)
                .body("code", equalTo(CrossPluginWriteCode.CROSS_PLUGIN_WRITE_REPLAY_NOT_ELIGIBLE));

        // Cross-tenant lookup returns 404.
        given().header("Authorization", "Bearer " + superToken)
                .contentType(ContentType.JSON)
                .body(Map.of("tenant_id", TENANT_B.toString(), "inbox_already_applied", false))
                .when().post("/api/v1/platform/cross-plugin-writes/" + pendingEvent + "/replay")
                .then().statusCode(404)
                .body("code", equalTo(CrossPluginWriteCode.CROSS_PLUGIN_WRITE_EVENT_NOT_FOUND));
    }

    private UUID createTimedOutEvent(UUID tenantId, String key) {
        UUID eventId = QuarkusTransaction.requiringNew().call(() ->
                writeService.request(tenantId, PRODUCER_PLUGIN, TARGET_PLUGIN, TARGET_ENTITY,
                        record(objectMapper), key).eventId());
        QuarkusTransaction.requiringNew().run(() ->
                entityManager.createNativeQuery(
                                "UPDATE event_outbox SET created_at = now() - make_interval(secs => 2000) "
                                        + "WHERE id = ?1")
                        .setParameter(1, eventId)
                        .executeUpdate());
        assertEquals(1, timeoutService.settleDue());
        return eventId;
    }

    private long targetRows(UUID eventId) {
        return QuarkusTransaction.requiringNew().call(() -> ((Number) entityManager
                .createNativeQuery("SELECT count(*) FROM s21_cross_plugin_write_target WHERE event_id = ?1")
                .setParameter(1, eventId).getSingleResult()).longValue());
    }

    private long settlementCount(UUID requestEventId, String type) {
        return QuarkusTransaction.requiringNew().call(() ->
                EventOutbox.count("aggregateId = ?1 and eventType = ?2",
                        requestEventId.toString(), type));
    }

    private String login(String email) {
        return given().contentType(ContentType.JSON)
                .body(Map.of("email", email, "password", PlatformTestSupport.PASSWORD))
                .when().post("/api/v1/auth/login")
                .then().statusCode(200).extract().path("data.access_token");
    }

    private static final class CountingIdempotentHandler implements CrossPluginWriteTargetHandler {
        private final EntityManager em;
        final AtomicInteger calls = new AtomicInteger();

        CountingIdempotentHandler(EntityManager em) {
            this.em = em;
        }

        @Override
        public String targetPlugin() {
            return TARGET_PLUGIN;
        }

        @Override
        public Optional<String> apply(CrossPluginWriteCommand command) {
            calls.incrementAndGet();
            em.createNativeQuery("""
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
            return Optional.of("agg-" + command.eventId());
        }
    }

    public static class ReplayProfile implements QuarkusTestProfile {
        @Override
        public Map<String, String> getConfigOverrides() {
            return Map.of(
                    "openerp.outbox.enabled", "true",
                    "openerp.outbox.transport", "noop",
                    "openerp.outbox.relay-interval-seconds", "3600",
                    "openerp.cross-plugin-write.retry.enabled", "false",
                    "openerp.cross-plugin-write.kafka-consumer.enabled", "false",
                    "openerp.cross-plugin-write.ack-timeout.enabled", "false",
                    "openerp.cross-plugin-write.ack-timeout-seconds", "1800");
        }
    }
}
