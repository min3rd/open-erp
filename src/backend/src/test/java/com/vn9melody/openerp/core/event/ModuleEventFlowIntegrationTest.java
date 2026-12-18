package com.vn9melody.openerp.core.event;

import static io.restassured.RestAssured.given;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vn9melody.openerp.core.module.TenantModuleService;
import com.vn9melody.openerp.core.security.TenantGucTransaction;
import com.vn9melody.openerp.core.tenancy.TenantJpaContext;
import com.vn9melody.openerp.modules.iam.model.Tenant;
import com.vn9melody.openerp.plugin.sdk.event.ModuleEventPublisher;
import com.vn9melody.openerp.support.S2IamFixtures;
import com.vn9melody.openerp.support.S2IamTestProfile;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.TestProfile;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Sprint 22 / W5 end-to-end in-process flows on real PostgreSQL + Redis:
 * public form submit -> module_outbox_events -> dispatcher -> WorkflowEventSubscriber
 * opens a workflow instance in the same tenant; and workflow.instance.completed
 * -> AttendanceWorkflowEventSubscriber updates the attendance request.
 */
@QuarkusTest
@TestProfile(S2IamTestProfile.class)
class ModuleEventFlowIntegrationTest {

    @Inject
    ModuleEventPublisher publisher;

    @Inject
    ModuleEventDispatcher dispatcher;

    @Inject
    TenantGucTransaction tenantGucTransaction;

    @Inject
    TenantModuleService tenantModuleService;

    @Inject
    EntityManager entityManager;

    private Tenant tenant;
    private UUID adminUserId;

    @BeforeEach
    void setUp() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        tenant = S2IamFixtures.createTenantTx("w5-flow-" + suffix);
        S2IamFixtures.Person admin = S2IamFixtures.createUserTx(
                tenant.id, "w5-flow-" + suffix + "@example.com", "S22 Flow Admin");
        adminUserId = admin.userId();
        tenantModuleService.enableDefaults(tenant.id);
    }

    @AfterEach
    void cleanUp() {
        QuarkusTransaction.requiringNew().run(S2IamFixtures::cleanup);
    }

    @Test
    @DisplayName("public form submit -> outbox PENDING -> drain -> workflow trigger opens instance for the tenant")
    void publicFormSubmitTriggersWorkflowInstance() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        String formSlug = "s22-form-" + suffix;
        UUID formId = UUID.randomUUID();
        UUID definitionId = UUID.randomUUID();
        UUID triggerId = UUID.randomUUID();
        inTenant(() -> {
            entityManager.createNativeQuery(
                    "INSERT INTO plg_form_definitions (id, tenant_id, slug, title_text, document, "
                            + "publish_status, captcha, accept_responses, latest_version, updated_at) "
                            + "VALUES (?1, ?2, ?3, ?4, CAST(?5 AS jsonb), 'PUBLISHED', 'none', TRUE, 1, NOW())")
                    .setParameter(1, formId)
                    .setParameter(2, tenant.id)
                    .setParameter(3, formSlug)
                    .setParameter(4, "S22 Form " + suffix)
                    .setParameter(5, "{\"items\":[]}")
                    .executeUpdate();
            entityManager.createNativeQuery(
                    "INSERT INTO plg_workflow_definitions (id, tenant_id, key, version, status, document, published_at) "
                            + "VALUES (?1, ?2, ?3, 1, 'PUBLISHED', CAST(?4 AS jsonb), NOW())")
                    .setParameter(1, definitionId)
                    .setParameter(2, tenant.id)
                    .setParameter(3, "s22-flow-" + suffix)
                    .setParameter(4, "{\"nodes\":[{\"id\":\"start\",\"type\":\"START\",\"next\":\"end\"},"
                            + "{\"id\":\"end\",\"type\":\"END\",\"outcome\":\"APPROVED\"}]}")
                    .executeUpdate();
            entityManager.createNativeQuery(
                    "INSERT INTO plg_workflow_triggers (id, tenant_id, definition_id, source_plugin, entity, event_type, enabled) "
                            + "VALUES (?1, ?2, ?3, 'form', 'FormResponse', 'form.response.submitted', TRUE)")
                    .setParameter(1, triggerId)
                    .setParameter(2, tenant.id)
                    .setParameter(3, definitionId)
                    .executeUpdate();
            return null;
        });

        Response session = given()
                .contentType(ContentType.JSON)
                .body(Map.of("tenant_slug", tenant.slug, "form_slug", formSlug))
                .when()
                .post("/api/v1/public/session/form")
                .then()
                .statusCode(200)
                .extract().response();
        String publicToken = session.jsonPath().getString("data.token");
        assertNotNull(publicToken);

        String idempotencyKey = "s22-resp-" + suffix;
        Response submit = given()
                .header("Authorization", "Bearer " + publicToken)
                .contentType(ContentType.JSON)
                .body(Map.of("idempotency_key", idempotencyKey,
                        "answers", Map.of("full_name", "Nguyen Van Test"),
                        "responder_email", "respondent@example.com"))
                .when()
                .post("/api/v1/form/public/forms/" + formSlug + "/responses")
                .then()
                .statusCode(200)
                .extract().response();
        String responseId = submit.jsonPath().getString("data.id");
        assertNotNull(responseId);

        Map<String, Object> pending = outboxRow("form.response.submitted");
        assertEquals("PENDING", pending.get("status"));
        assertEquals("form", pending.get("source_module"));
        assertTrue(String.valueOf(pending.get("payload")).contains(responseId));

        dispatcher.drainOnce();

        Map<String, Object> delivered = outboxRow("form.response.submitted");
        assertEquals("DELIVERED", delivered.get("status"));
        assertNotNull(delivered.get("processed_at"));

        List<?> instances = inTenant(() -> entityManager.createNativeQuery(
                "SELECT status, outcome, source_ref::text FROM plg_workflow_instances "
                        + "WHERE tenant_id = ?1 AND definition_id = ?2")
                .setParameter(1, tenant.id)
                .setParameter(2, definitionId)
                .getResultList());
        assertEquals(1, instances.size(), "workflow trigger must open exactly one instance");
        Object[] instance = (Object[]) instances.get(0);
        assertEquals("COMPLETED", instance[0]);
        assertEquals("APPROVED", instance[1]);
        assertTrue(String.valueOf(instance[2]).contains(responseId));

        // The END node completes immediately and publishes workflow.instance.completed.
        // Attendance subscriber ignores non-attendance source_ref; next drain delivers it cleanly.
        Map<String, Object> completion = outboxRow("workflow.instance.completed");
        assertEquals("PENDING", completion.get("status"));
        dispatcher.drainOnce();
        assertEquals("DELIVERED", outboxRow("workflow.instance.completed").get("status"));
    }

    @Test
    @DisplayName("workflow.instance.completed -> AttendanceWorkflowEventSubscriber updates attendance request")
    void attendanceSubscriberUpdatesRequestOnWorkflowCompleted() {
        UUID requestId = UUID.randomUUID();
        UUID requestTypeId = UUID.randomUUID();
        String requestCode = "S22-REQ-" + UUID.randomUUID().toString().substring(0, 8);
        UUID employeeId = UUID.randomUUID();
        inTenant(() -> {
            entityManager.createNativeQuery(
                    "INSERT INTO plg_attendance_requests (id, tenant_id, request_type_id, code, "
                            + "subject_employee_id, submitted_by_user_id, form_version, response, status, "
                            + "approval_mode, mapping_status) "
                            + "VALUES (?1, ?2, ?3, ?4, ?5, ?6, 1, CAST('{}' AS jsonb), 'PENDING', "
                            + "'ENGINE', 'NOT_APPLICABLE')")
                    .setParameter(1, requestId)
                    .setParameter(2, tenant.id)
                    .setParameter(3, requestTypeId)
                    .setParameter(4, requestCode)
                    .setParameter(5, employeeId)
                    .setParameter(6, adminUserId)
                    .executeUpdate();
            return null;
        });

        boolean accepted = publisher.publish(tenant.id, "workflow.instance.completed",
                "WorkflowInstance", UUID.randomUUID().toString(),
                Map.of(
                        "instance_id", UUID.randomUUID().toString(),
                        "outcome", "REJECTED",
                        "comment", "rejected by workflow",
                        "business_key", requestId.toString(),
                        "source_ref", Map.of("plugin", "attendance",
                                "entity", "AttendanceRequest", "aggregate_id", requestId.toString())),
                "s22-workflow-completed-" + requestId);
        assertTrue(accepted);
        assertEquals("PENDING", outboxRow("workflow.instance.completed").get("status"));

        dispatcher.drainOnce();

        assertEquals("DELIVERED", outboxRow("workflow.instance.completed").get("status"));
        List<?> requests = inTenant(() -> entityManager.createNativeQuery(
                "SELECT status, fallback_comment FROM plg_attendance_requests WHERE tenant_id = ?1 AND id = ?2")
                .setParameter(1, tenant.id)
                .setParameter(2, requestId)
                .getResultList());
        assertEquals(1, requests.size());
        Object[] row = (Object[]) requests.get(0);
        assertEquals("REJECTED", row[0]);
        assertEquals("rejected by workflow", row[1]);
    }

    private Map<String, Object> outboxRow(String eventType) {
        List<?> rows = inTenant(() -> entityManager.createNativeQuery(
                "SELECT status, source_module, processed_at, payload::text "
                        + "FROM module_outbox_events WHERE tenant_id = ?1 AND event_type = ?2 "
                        + "ORDER BY created_at LIMIT 1")
                .setParameter(1, tenant.id)
                .setParameter(2, eventType)
                .getResultList());
        assertTrue(!rows.isEmpty(), "outbox row must exist for " + eventType);
        Object[] cells = (Object[]) rows.get(0);
        Map<String, Object> row = new java.util.LinkedHashMap<>();
        row.put("status", cells[0]);
        row.put("source_module", cells[1]);
        row.put("processed_at", cells[2]);
        row.put("payload", cells[3]);
        return row;
    }

    private <T> T inTenant(TenantGucTransaction.TenantAction<T> action) {
        return TenantJpaContext.withTenant(tenant.id, () -> {
            try {
                return tenantGucTransaction.execute(tenant.id, action);
            } catch (RuntimeException e) {
                throw e;
            } catch (Exception e) {
                throw new IllegalStateException(e);
            }
        });
    }
}
