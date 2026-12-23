package com.vn9melody.openerp.plugins.crm.support;

import static io.restassured.RestAssured.given;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vn9melody.openerp.plugins.crm.bootstrap.CrmRolePermissionMatrix;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;
import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;

/**
 * Shared RestAssured helpers for the TASK-808 CRM API integration tests on
 * real PostgreSQL 16 + Redis (dedicated DB {@code openerp_test_s14_808},
 * Redis index {@code /8}). Each test runs in a fresh random tenant with its own
 * branch and employee directory rows so tests never share state.
 */
public abstract class CrmApiTestBase {

    protected UUID tenantId;
    protected UUID actorId;
    protected UUID otherActorId;
    protected UUID branchId;
    protected UUID departmentId;
    protected UUID adminUserId;

    @BeforeEach
    void resetTestContext() {
        CrmTestModuleStatusPort.reset();
        CrmTestModuleEventPublisher.reset();
        CrmTestDirectoryStub.reset();
        tenantId = UUID.randomUUID();
        actorId = UUID.randomUUID();
        otherActorId = UUID.randomUUID();
        branchId = UUID.randomUUID();
        departmentId = UUID.randomUUID();
        adminUserId = UUID.randomUUID();
        CrmTestDb.ensureTenant(tenantId);
        CrmTestDirectoryStub.addBranch(branchId, "HN", "Chi nhánh Hà Nội", true);
        CrmTestDirectoryStub.addEmployee(actorId, "NV001", "Nguyễn Văn A", branchId, departmentId,
            null);
        CrmTestDirectoryStub.addEmployee(adminUserId, "ADM001", "Quản trị viên", branchId,
            departmentId, null);
        CrmTestDirectoryStub.setTenantAdmins(List.of(adminUserId.toString()));
    }

    // ------------------------------------------------------------------
    // Request helpers
    // ------------------------------------------------------------------

    protected static String allPermissions() {
        return String.join(",", CrmRolePermissionMatrix.PERMISSIONS);
    }

    protected RequestSpecification allPerms() {
        return api(tenantId, actorId, allPermissions(), "");
    }

    protected RequestSpecification allPerms(UUID tenant, UUID actor) {
        return api(tenant, actor, allPermissions(), "");
    }

    /**
     * All 63 CRM permissions plus {@code workflow:task:action} — mirrors the
     * effective permission set of a tenant admin / CRM approver after
     * BUG-828 seeding when calling {@code /api/v1/workflow/tasks/{id}/actions}.
     */
    protected RequestSpecification allPermsWithWorkflow() {
        return allPermsWithWorkflow(tenantId, actorId);
    }

    protected RequestSpecification allPermsWithWorkflow(UUID tenant, UUID actor) {
        return api(tenant, actor,
            allPermissions() + "," + CrmRolePermissionMatrix.WORKFLOW_TASK_ACTION, "");
    }

    protected RequestSpecification api(String... permissions) {
        return api(tenantId, actorId, permissions.length == 0 ? "" : String.join(",", permissions),
            "");
    }

    protected RequestSpecification api(UUID tenant, UUID actor, String permissionsCsv,
                                       String rolesCsv) {
        RequestSpecification spec = given()
            .contentType("application/json")
            .accept("application/json")
            .header(CrmTestTenantContextFilter.TENANT_HEADER, tenant.toString())
            .header(CrmTestTenantContextFilter.USER_HEADER, actor.toString());
        if (permissionsCsv != null && !permissionsCsv.isBlank()) {
            spec.header(CrmTestTenantContextFilter.PERMISSIONS_HEADER, permissionsCsv);
        }
        if (rolesCsv != null && !rolesCsv.isBlank()) {
            spec.header(CrmTestTenantContextFilter.ROLES_HEADER, rolesCsv);
        }
        return spec;
    }

    protected RequestSpecification asRole(UUID user, String roleCode, UUID... branches) {
        CrmRolePermissionMatrix.findRoleDefault(roleCode)
            .orElseThrow(() -> new IllegalArgumentException("Unknown role " + roleCode));
        RequestSpecification spec = api(tenantId, user,
            String.join(",", CrmRolePermissionMatrix.permissionsWithWorkflowAction(roleCode)),
            roleCode);
        if (branches != null && branches.length > 0) {
            String[] values = new String[branches.length];
            for (int i = 0; i < branches.length; i++) {
                values[i] = branches[i].toString();
            }
            spec.header(CrmTestTenantContextFilter.BRANCHES_HEADER, String.join(",", values));
        }
        return spec;
    }

    protected RequestSpecification asRoleInTenant(UUID tenant, UUID user, String roleCode,
                                                  UUID... branches) {
        CrmRolePermissionMatrix.findRoleDefault(roleCode)
            .orElseThrow(() -> new IllegalArgumentException("Unknown role " + roleCode));
        RequestSpecification spec = api(tenant, user,
            String.join(",", CrmRolePermissionMatrix.permissionsWithWorkflowAction(roleCode)),
            roleCode);
        if (branches != null && branches.length > 0) {
            String[] values = new String[branches.length];
            for (int i = 0; i < branches.length; i++) {
                values[i] = branches[i].toString();
            }
            spec.header(CrmTestTenantContextFilter.BRANCHES_HEADER, String.join(",", values));
        }
        return spec;
    }

    protected RequestSpecification withBranches(RequestSpecification spec, UUID... branches) {
        if (branches != null && branches.length > 0) {
            String[] values = new String[branches.length];
            for (int i = 0; i < branches.length; i++) {
                values[i] = branches[i].toString();
            }
            spec.header(CrmTestTenantContextFilter.BRANCHES_HEADER, String.join(",", values));
        }
        return spec;
    }

    // ------------------------------------------------------------------
    // Response / assertion helpers
    // ------------------------------------------------------------------

    protected static Map<String, Object> map(Object... kv) {
        Map<String, Object> out = new LinkedHashMap<>();
        for (int i = 0; i + 1 < kv.length; i += 2) {
            if (kv[i + 1] != null) {
                out.put(String.valueOf(kv[i]), kv[i + 1]);
            }
        }
        return out;
    }

    protected static Response assertStatus(Response response, int expected) {
        assertEquals(expected, response.statusCode(), response.asString());
        return response;
    }

    protected static Map<String, Object> assertSingle(Response response, String code) {
        assertStatus(response, 200);
        Map<String, Object> body = response.jsonPath().getMap("$");
        assertEquals(Boolean.TRUE, body.get("success"), response.asString());
        assertEquals(code, body.get("code"), response.asString());
        assertNotNull(body.get("message"), response.asString());
        assertNotNull(body.get("params"), response.asString());
        @SuppressWarnings("unchecked")
        Map<String, Object> data = (Map<String, Object>) body.get("data");
        assertNotNull(data, "data must not be null for single envelope: " + response.asString());
        assertSnakeCaseKeys(data, "data");
        return data;
    }

    protected static List<Map<String, Object>> assertList(Response response, String code) {
        assertStatus(response, 200);
        Map<String, Object> body = response.jsonPath().getMap("$");
        assertEquals(Boolean.TRUE, body.get("success"), response.asString());
        assertEquals(code, body.get("code"), response.asString());
        @SuppressWarnings("unchecked")
        Map<String, Object> data = (Map<String, Object>) body.get("data");
        assertNotNull(data, response.asString());
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> items = (List<Map<String, Object>>) data.get("items");
        assertNotNull(items, "list envelope requires data.items: " + response.asString());
        return items;
    }

    protected static Map<String, Object> assertPaged(Response response, String code) {
        assertStatus(response, 200);
        Map<String, Object> body = response.jsonPath().getMap("$");
        assertEquals(Boolean.TRUE, body.get("success"), response.asString());
        assertEquals(code, body.get("code"), response.asString());
        assertNotNull(body.get("message"), response.asString());
        assertNotNull(body.get("params"), response.asString());
        @SuppressWarnings("unchecked")
        Map<String, Object> data = (Map<String, Object>) body.get("data");
        assertNotNull(data, response.asString());
        for (String key : List.of("items", "page", "size", "total_items", "total_pages")) {
            assertTrue(data.containsKey(key), "paginated envelope missing " + key + ": "
                + response.asString());
        }
        assertFalse(data.containsKey("content"), "legacy content key must not appear");
        assertFalse(data.containsKey("total_elements"), "legacy total_elements must not appear");
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> items = (List<Map<String, Object>>) data.get("items");
        for (Map<String, Object> item : items) {
            assertSnakeCaseKeys(item, "data.items[]");
        }
        return data;
    }

    protected static void assertError(Response response, int expectedStatus, String expectedCode) {
        assertEquals(expectedStatus, response.statusCode(), response.asString());
        Map<String, Object> body = response.jsonPath().getMap("$");
        assertEquals(Boolean.FALSE, body.get("success"), response.asString());
        assertEquals(expectedCode, body.get("code"), response.asString());
        assertNotNull(body.get("message"), response.asString());
        assertNotNull(body.get("params"), response.asString());
        assertNotNull(body.get("errors"), response.asString());
        assertNotNull(body.get("timestamp"), response.asString());
    }

    /**
     * Free-form JSONB payload fields whose nested keys are user/configuration data
     * (workflow definition keys, custom form fields, arbitrary audit values), not
     * response DTO field names.
     */
    private static final java.util.Set<String> FREE_FORM_JSON_KEYS = java.util.Set.of(
        "custom_fields_data", "workflow_definition_map", "sla_work_hours", "work_hours",
        "schema_json", "old_value", "new_value", "location", "metadata");

    protected static void assertSnakeCaseKeys(Map<String, Object> map, String path) {
        for (Map.Entry<String, Object> entry : map.entrySet()) {
            String key = entry.getKey();
            assertTrue(key.matches("^[a-z][a-z0-9_]*$"),
                "Non snake_case key '" + key + "' at " + path);
            if (FREE_FORM_JSON_KEYS.contains(key)) {
                continue;
            }
            Object value = entry.getValue();
            if (value instanceof Map<?, ?> nested) {
                @SuppressWarnings("unchecked")
                Map<String, Object> child = (Map<String, Object>) nested;
                assertSnakeCaseKeys(child, path + "." + key);
            } else if (value instanceof List<?> list) {
                for (Object item : list) {
                    if (item instanceof Map<?, ?> nestedItem) {
                        @SuppressWarnings("unchecked")
                        Map<String, Object> child = (Map<String, Object>) nestedItem;
                        assertSnakeCaseKeys(child, path + "." + key + "[]");
                    }
                }
            }
        }
    }

    protected static String idOf(Response response) {
        String id = response.jsonPath().getString("data.id");
        assertNotNull(id, "data.id missing: " + response.asString());
        return id;
    }

    // ------------------------------------------------------------------
    // Fixtures (created through the real HTTP API)
    // ------------------------------------------------------------------

    public record PipelineFixture(String pipelineId, String openStageId, String secondStageId,
                                  String wonStageId, String lostStageId) {}

    protected PipelineFixture createDefaultPipeline(String code) {
        Map<String, Object> body = map(
            "code", code,
            "name", "Pipeline " + code,
            "is_default", true,
            "is_active", true,
            "sort_order", 1,
            "stages", List.of(
                map("code", "OPEN", "name", "Tiếp cận", "sort_order", 1, "win_probability", 20,
                    "stage_type", "OPEN"),
                map("code", "NEGOTIATION", "name", "Đàm phán", "sort_order", 2,
                    "win_probability", 50, "stage_type", "OPEN"),
                map("code", "WON", "name", "Thắng", "sort_order", 3, "win_probability", 100,
                    "stage_type", "WON"),
                map("code", "LOST", "name", "Thua", "sort_order", 4, "win_probability", 0,
                    "stage_type", "LOST")));
        Response response = allPerms().body(body).post("/api/v1/crm/pipelines");
        Map<String, Object> data = assertSingle(response, "CRM_PIPELINE_CREATED");
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> stages = (List<Map<String, Object>>) data.get("stages");
        String open = null;
        String negotiation = null;
        String won = null;
        String lost = null;
        for (Map<String, Object> stage : stages) {
            String stageCode = String.valueOf(stage.get("code"));
            switch (stageCode) {
                case "OPEN" -> open = String.valueOf(stage.get("id"));
                case "NEGOTIATION" -> negotiation = String.valueOf(stage.get("id"));
                case "WON" -> won = String.valueOf(stage.get("id"));
                case "LOST" -> lost = String.valueOf(stage.get("id"));
                default -> { }
            }
        }
        return new PipelineFixture(String.valueOf(data.get("id")), open, negotiation, won, lost);
    }

    protected String createAccount(String name, Map<String, Object> extra) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("name", name);
        if (extra != null) {
            body.putAll(extra);
        }
        Response response = allPerms().body(body).post("/api/v1/crm/accounts");
        return idOf(assertStatus(response, 200));
    }

    protected String createLead(String name, String phone, Map<String, Object> extra) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("name", name);
        if (phone != null) {
            body.put("phone", phone);
        }
        if (extra != null) {
            body.putAll(extra);
        }
        Response response = allPerms().body(body).post("/api/v1/crm/leads");
        return idOf(assertStatus(response, 200));
    }

    protected void bootstrapWorkflow() {
        Response response = allPerms().body(map()).post("/internal/plugins/workflow/tenant/bootstrap");
        assertStatus(response, 200);
    }

    protected static BigDecimal decimal(Object value) {
        if (value == null) {
            return null;
        }
        return new BigDecimal(String.valueOf(value));
    }
}
