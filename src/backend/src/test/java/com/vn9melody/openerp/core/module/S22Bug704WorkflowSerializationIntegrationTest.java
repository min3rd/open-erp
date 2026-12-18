package com.vn9melody.openerp.core.module;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.vn9melody.openerp.core.security.JwtTokenService;
import com.vn9melody.openerp.core.security.SessionManager;
import com.vn9melody.openerp.core.security.TenantGucTransaction;
import com.vn9melody.openerp.core.tenancy.TenantJpaContext;
import com.vn9melody.openerp.modules.iam.model.Tenant;
import com.vn9melody.openerp.support.S2IamFixtures;
import com.vn9melody.openerp.support.S2IamTestProfile;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.TestProfile;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * BUG-704 regression on real PostgreSQL + Redis: workflow triggers/progress
 * and the other reflection-based row readers must expose only business fields
 * and produce valid JSON (no Hibernate bytecode-enhancement fields).
 */
@QuarkusTest
@TestProfile(S2IamTestProfile.class)
class S22Bug704WorkflowSerializationIntegrationTest {

    private static final ObjectMapper JSON = new ObjectMapper();
    private static final List<String> HIBERNATE_LEAK_TOKENS = List.of(
            "$$_hibernate_",
            "hibernate_entity_entry_holder",
            "hibernate_previous_managed_entity",
            "INTERNAL_SERVER_ERROR");

    @Inject
    TenantModuleService tenantModuleService;

    @Inject
    JwtTokenService jwtTokenService;

    @Inject
    SessionManager sessionManager;

    @Inject
    TenantGucTransaction tenantGucTransaction;

    @Inject
    EntityManager entityManager;

    private Tenant tenant;
    private S2IamFixtures.Person admin;
    private String adminToken;
    private String suffix;

    @BeforeEach
    void setUp() {
        suffix = UUID.randomUUID().toString().substring(0, 8);
        tenant = S2IamFixtures.createTenantTx("s22b704-" + suffix);
        admin = S2IamFixtures.createUserTx(
                tenant.id, "s22b704-" + suffix + "@example.com", "S22 B704 Admin");
        tenantModuleService.enableDefaults(tenant.id);
        adminToken = S2IamFixtures.bearer(jwtTokenService, sessionManager, admin, "TENANT_ADMIN");
    }

    @AfterEach
    void cleanUp() {
        QuarkusTransaction.requiringNew().run(S2IamFixtures::cleanup);
    }

    @Test
    @DisplayName("BUG-704: workflow /triggers and /instances/{id} return valid JSON with business fields only")
    void workflowTriggersAndInstanceProgressSerializeBusinessFields() throws Exception {
        String key = "s22b704-flow-" + suffix;
        Map<String, Object> document = Map.of("nodes", List.of(
                Map.of("id", "start", "type", "START", "next", "end"),
                Map.of("id", "end", "type", "END", "outcome", "APPROVED")));

        Response created = given()
                .header("Authorization", adminToken)
                .contentType(ContentType.JSON)
                .body(Map.of("key", key, "document", document))
                .when()
                .post("/api/v1/workflow/definitions")
                .then()
                .statusCode(200)
                .body("code", equalTo("WORKFLOW_DEFINITION_CREATED"))
                .extract().response();
        String definitionId = created.path("data.id");
        assertNotNull(definitionId);

        given()
                .header("Authorization", adminToken)
                .contentType(ContentType.JSON)
                .when()
                .post("/api/v1/workflow/definitions/" + definitionId + "/publish")
                .then()
                .statusCode(200)
                .body("code", equalTo("WORKFLOW_PUBLISHED"));

        Response triggerWrite = given()
                .header("Authorization", adminToken)
                .contentType(ContentType.JSON)
                .body(Map.of(
                        "definition_id", definitionId,
                        "source_plugin", "form",
                        "entity", "FormResponse",
                        "event_type", "form.response.submitted"))
                .when()
                .post("/api/v1/workflow/triggers")
                .then()
                .statusCode(200)
                .extract().response();
        JsonNode triggerWriteJson = parseJson(triggerWrite.asString());
        assertEquals(true, triggerWriteJson.path("success").asBoolean());
        assertEquals("WORKFLOW_TRIGGER_CREATED", triggerWriteJson.path("code").asText());
        assertBusinessRow(triggerWriteJson.path("data"),
                List.of("id", "definition_id", "source_plugin", "entity", "event_type"));

        Response triggers = given()
                .header("Authorization", adminToken)
                .when()
                .get("/api/v1/workflow/triggers")
                .then()
                .statusCode(200)
                .extract().response();
        String triggersBody = triggers.asString();
        JsonNode triggersJson = parseJson(triggersBody);
        assertEquals(true, triggersJson.path("success").asBoolean());
        assertEquals("WORKFLOW_TRIGGER_LIST_SUCCESS", triggersJson.path("code").asText());
        JsonNode items = triggersJson.path("data").path("items");
        assertTrue(items.isArray() && !items.isEmpty(), "trigger list must contain the created trigger");
        JsonNode triggerRow = null;
        for (JsonNode item : items) {
            assertBusinessRow(item, List.of("id", "definition_id", "source_plugin", "entity",
                    "event_type", "enabled", "created_at"));
            if (definitionId.equals(item.path("definition_id").asText())) {
                triggerRow = item;
            }
        }
        assertNotNull(triggerRow, "created trigger must be listed");
        assertEquals("form.response.submitted", triggerRow.path("event_type").asText());

        UUID instanceId = UUID.randomUUID();
        UUID taskId = UUID.randomUUID();
        UUID eventId = UUID.randomUUID();
        inTenant(() -> {
            entityManager.createNativeQuery(
                    "INSERT INTO plg_workflow_instances (id, tenant_id, definition_id, definition_version, "
                            + "status, outcome, trigger_type, source_ref, context, idempotency_key, initiated_by, "
                            + "created_at, completed_at) "
                            + "VALUES (?1, ?2, ?3, 1, 'COMPLETED', 'APPROVED', 'EVENT', "
                            + "CAST(?4 AS jsonb), CAST(?5 AS jsonb), ?6, ?7, NOW(), NOW())")
                    .setParameter(1, instanceId)
                    .setParameter(2, tenant.id)
                    .setParameter(3, UUID.fromString(definitionId))
                    .setParameter(4, "{\"plugin\":\"form\",\"entity\":\"FormResponse\",\"aggregate_id\":\"" + instanceId + "\"}")
                    .setParameter(5, "{\"source\":\"bug704-test\"}")
                    .setParameter(6, "s22b704-idem-" + suffix)
                    .setParameter(7, admin.userId())
                    .executeUpdate();
            entityManager.createNativeQuery(
                    "INSERT INTO plg_workflow_tasks (id, tenant_id, instance_id, node_id, node_type, status, "
                            + "approval_mode, assignees, candidates, action_votes, reminder_slots, created_at) "
                            + "VALUES (?1, ?2, ?3, 'approve', 'APPROVAL', 'COMPLETED', 'ANY_ONE', "
                            + "CAST(?4 AS jsonb), CAST(?5 AS jsonb), CAST('[]' AS jsonb), CAST('[]' AS jsonb), NOW())")
                    .setParameter(1, taskId)
                    .setParameter(2, tenant.id)
                    .setParameter(3, instanceId)
                    .setParameter(4, "[\"" + admin.userId() + "\"]")
                    .setParameter(5, "[\"" + admin.userId() + "\"]")
                    .executeUpdate();
            entityManager.createNativeQuery(
                    "INSERT INTO plg_workflow_events (id, tenant_id, instance_id, task_id, event, "
                            + "actor_user_id, payload, created_at) "
                            + "VALUES (?1, ?2, ?3, ?4, 'TASK_COMPLETED', ?5, CAST(?6 AS jsonb), NOW())")
                    .setParameter(1, eventId)
                    .setParameter(2, tenant.id)
                    .setParameter(3, instanceId)
                    .setParameter(4, taskId)
                    .setParameter(5, admin.userId())
                    .setParameter(6, "{\"outcome\":\"APPROVED\"}")
                    .executeUpdate();
            return null;
        });

        Response progress = given()
                .header("Authorization", adminToken)
                .when()
                .get("/api/v1/workflow/instances/" + instanceId)
                .then()
                .statusCode(200)
                .extract().response();
        String progressBody = progress.asString();
        JsonNode progressJson = parseJson(progressBody);
        assertEquals(true, progressJson.path("success").asBoolean());
        assertEquals("WORKFLOW_INSTANCE_PROGRESS", progressJson.path("code").asText());
        JsonNode instance = progressJson.path("data").path("instance");
        assertBusinessRow(instance, List.of("id", "definition_id", "definition_version", "status",
                "outcome", "trigger_type", "created_at"));
        assertEquals(instanceId.toString(), instance.path("id").asText());
        assertEquals(definitionId, instance.path("definition_id").asText());
        assertEquals("COMPLETED", instance.path("status").asText());

        JsonNode tasks = progressJson.path("data").path("tasks");
        assertTrue(tasks.isArray() && tasks.size() == 1, "instance progress must include the seeded task");
        assertEquals(taskId.toString(), tasks.get(0).path("id").asText());
        assertEquals("approve", tasks.get(0).path("node_id").asText());

        JsonNode events = progressJson.path("data").path("events");
        assertTrue(events.isArray() && events.size() == 1, "instance progress must include the seeded event");
        assertBusinessRow(events.get(0), List.of("id", "instance_id", "task_id", "event", "payload", "created_at"));
        assertEquals(eventId.toString(), events.get(0).path("id").asText());
        assertEquals("TASK_COMPLETED", events.get(0).path("event").asText());

        assertFalse(triggersBody.contains("hibernate"), "trigger response leaked hibernate metadata");
        assertFalse(progressBody.contains("hibernate"), "progress response leaked hibernate metadata");
    }

    @Test
    @DisplayName("BUG-704: form, employee and catalog row endpoints do not leak enhanced fields")
    void otherReflectionRowEndpointsSerializeBusinessFields() throws Exception {
        String formSlug = "s22b704-form-" + suffix;
        Response formCreated = given()
                .header("Authorization", adminToken)
                .contentType(ContentType.JSON)
                .body(Map.of(
                        "slug", formSlug,
                        "title", "S22 B704 Form",
                        "description", "Regression form",
                        "document", Map.of(
                                "layout", Map.of("mode", "SECTION", "columns", 1),
                                "items", List.of(Map.of("type", "SHORT_TEXT", "ref", "note",
                                        "label", "Note", "required", false)))))
                .when()
                .post("/api/v1/form/forms")
                .then()
                .statusCode(200)
                .body("code", equalTo("FORM_CREATED"))
                .extract().response();
        String formId = formCreated.path("data.id");
        assertNotNull(formId);
        JsonNode formGet = parseJson(given()
                .header("Authorization", adminToken)
                .when()
                .get("/api/v1/form/forms/" + formId)
                .then()
                .statusCode(200)
                .extract().response().asString());
        assertEquals(true, formGet.path("success").asBoolean());
        assertBusinessRow(formGet.path("data"), List.of("id", "slug", "publish_status", "created_at"));
        assertEquals(formSlug, formGet.path("data").path("slug").asText());

        JsonNode formList = parseJson(given()
                .header("Authorization", adminToken)
                .when()
                .get("/api/v1/form/forms")
                .then()
                .statusCode(200)
                .extract().response().asString());
        assertTrue(formList.path("data").path("items").isArray());
        formList.path("data").path("items").forEach(item -> assertBusinessRow(item, List.of("id", "slug", "publish_status")));

        Response employeeCreated = given()
                .header("Authorization", adminToken)
                .contentType(ContentType.JSON)
                .body(Map.of(
                        "employee_code", "S22B704-" + suffix.toUpperCase(Locale.ROOT),
                        "full_name", "S22 B704 Employee",
                        "status", "ACTIVE",
                        "employee_type", "EMPLOYEE",
                        "work_email", "s22b704-" + suffix + "@example.com",
                        "phone", "0900000000"))
                .when()
                .post("/api/v1/employee/employees")
                .then()
                .statusCode(200)
                .body("code", equalTo("EMPLOYEE_CREATED"))
                .extract().response();
        String employeeId = employeeCreated.path("data.id");
        assertNotNull(employeeId);
        JsonNode employeeGet = parseJson(given()
                .header("Authorization", adminToken)
                .when()
                .get("/api/v1/employee/employees/" + employeeId)
                .then()
                .statusCode(200)
                .extract().response().asString());
        assertEquals(true, employeeGet.path("success").asBoolean());
        assertBusinessRow(employeeGet.path("data"), List.of("id", "employee_code", "full_name", "status"));

        String typeCode = "S22B704_" + suffix.toUpperCase(Locale.ROOT);
        String itemCode = "ITEM-" + suffix.toUpperCase(Locale.ROOT);
        Map<String, Object> typeBody = new LinkedHashMap<>();
        typeBody.put("code", typeCode);
        typeBody.put("name_key", "S22B704_TYPE_NAME");
        typeBody.put("description_key", "S22B704_TYPE_DESC");
        typeBody.put("hierarchy_mode", "FLAT");
        typeBody.put("allowed_relations", List.of());
        typeBody.put("allowed_parent_types", List.of());
        typeBody.put("max_depth", 1);
        typeBody.put("min_parents", 0);
        typeBody.put("allow_free_text", true);
        typeBody.put("versioned", false);
        typeBody.put("effective_dated", false);
        typeBody.put("attributes_schema", Map.of());
        typeBody.put("status", "ACTIVE");
        given()
                .header("Authorization", adminToken)
                .contentType(ContentType.JSON)
                .body(typeBody)
                .when()
                .post("/api/v1/catalog/types")
                .then()
                .statusCode(201)
                .body("code", equalTo("CATALOG_TYPE_CREATED_SUCCESS"));

        Map<String, Object> itemBody = new LinkedHashMap<>();
        itemBody.put("code", itemCode);
        itemBody.put("name", "S22 B704 Catalog Item");
        itemBody.put("description", "Regression item");
        itemBody.put("attributes", Map.of());
        itemBody.put("sort_order", 1);
        itemBody.put("status", "ACTIVE");
        Response itemCreated = given()
                .header("Authorization", adminToken)
                .contentType(ContentType.JSON)
                .body(itemBody)
                .when()
                .post("/api/v1/catalog/types/" + typeCode + "/items")
                .then()
                .statusCode(201)
                .body("code", equalTo("CATALOG_ITEM_CREATED_SUCCESS"))
                .extract().response();
        String itemId = itemCreated.path("data.id");
        assertNotNull(itemId);
        String catalogBody = given()
                .header("Authorization", adminToken)
                .when()
                .get("/api/v1/catalog/items/" + itemId)
                .then()
                .statusCode(200)
                .extract().response().asString();
        JsonNode catalogJson = parseJson(catalogBody);
        assertEquals(true, catalogJson.path("success").asBoolean());
        assertBusinessRow(catalogJson.path("data"), List.of("id", "code", "name", "version", "status"));
        assertEquals(itemCode, catalogJson.path("data").path("code").asText());
        assertFalse(catalogBody.contains("hibernate"), "catalog response leaked hibernate metadata");
    }

    private static JsonNode parseJson(String body) throws Exception {
        assertNotNull(body);
        String trimmed = body.trim();
        assertTrue(trimmed.startsWith("{") && trimmed.endsWith("}"),
                "response must be a complete JSON object: " + trimmed.substring(0, Math.min(160, trimmed.length())));
        assertFalse(trimmed.contains("{\"success\":false"), "response must not append an error envelope");
        for (String token : HIBERNATE_LEAK_TOKENS) {
            assertFalse(body.contains(token), "response must not contain " + token);
        }
        JsonNode node = JSON.readTree(body);
        assertTrue(node.isObject(), "response body must parse as a JSON object");
        assertTrue(node.path("success").asBoolean(), "response envelope must report success=true");
        return node;
    }

    private static void assertBusinessRow(JsonNode row, List<String> expectedFields) {
        assertTrue(row.isObject() && !row.isMissingNode() && !row.isNull(), "row must be a JSON object");
        for (String field : expectedFields) {
            assertTrue(row.has(field), "row is missing business field '" + field + "': " + row);
            assertFalse(row.get(field).isMissingNode(), "business field '" + field + "' must exist");
        }
        Iterator<String> names = row.fieldNames();
        while (names.hasNext()) {
            String name = names.next();
            String lower = name.toLowerCase(Locale.ROOT);
            assertFalse(name.startsWith("$$_") || name.startsWith("$Hibernate") || lower.contains("hibernate"),
                    "row leaked Hibernate/synthetic field '" + name + "'");
        }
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
