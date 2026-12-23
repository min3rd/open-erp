package com.vn9melody.openerp.plugins.crm;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vn9melody.openerp.plugins.crm.support.CrmApiTestBase;
import com.vn9melody.openerp.plugins.crm.support.CrmTestDb;
import com.vn9melody.openerp.plugins.crm.support.CrmTestEnv;
import com.vn9melody.openerp.plugins.crm.support.CrmTestModuleStatusPort;
import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * TASK-808 — Form integration tests (AC-22): 3-tier Branch → Tenant → System
 * resolution through the published {@code FormDefinitionQueryApi} (TASK-807),
 * system-locked fields, module-disabled fail-closed and append-only CRM form
 * snapshots captured from {@code custom_fields_data}/{@code form_version}.
 * Runs on real PostgreSQL 16 + Redis ({@code openerp_test_s14_808}).
 */
@QuarkusTest
@QuarkusTestResource(value = CrmTestEnv.class, restrictToAnnotatedClass = true)
class CrmFormIntegrationTest extends CrmApiTestBase {

    @Test
    @DisplayName("Schema resolution: BRANCH > TENANT > SYSTEM, locked fields, versioning, drafts ignored, module disabled")
    void schemaThreeTierResolutionLockedFieldsAndVersioning() {
        // No published form yet -> 404.
        Response missing = allPerms().get("/api/v1/crm/forms/CRM_LEAD/schema");
        assertError(missing, 404, "CRM_FORM_NOT_FOUND");
        assertEquals("CRM_LEAD", missing.jsonPath().getString("params.entity_type"));
        assertError(allPerms().get("/api/v1/crm/forms/CRM_UNKNOWN/schema"), 400, "CRM_INVALID_ENUM");
        assertError(allPerms().queryParam("branch_id", "not-a-uuid")
            .get("/api/v1/crm/forms/CRM_LEAD/schema"), 400, "CRM_VALIDATION_FAILED");

        // SYSTEM-tier form (metadata convention in entity_mapping).
        String systemFormId = createForm("lead-system", "CRM_LEAD", "SYSTEM", null,
            List.of("system_extra"), document("sys_field", "Sys", true), true);
        Map<String, Object> systemSchema = assertSingle(
            allPerms().get("/api/v1/crm/forms/CRM_LEAD/schema"), "CRM_FORM_SCHEMA_SUCCESS");
        assertEquals("CRM_LEAD", systemSchema.get("entity_type"));
        assertEquals(systemFormId, String.valueOf(systemSchema.get("form_id")));
        assertEquals(1, ((Number) systemSchema.get("form_version")).intValue());
        assertEquals("SYSTEM", systemSchema.get("scope_level"));
        assertEquals("sys_field", schemaRef(systemSchema));
        List<String> systemLocked = lockedFields(systemSchema);
        assertTrue(systemLocked.containsAll(List.of("tax_code", "phone", "email", "owner_id",
            "branch_id", "system_extra", "sys_field")), systemLocked.toString());

        // TENANT-tier form overrides SYSTEM; SYSTEM locked fields remain protected (union).
        String tenantFormId = createForm("lead-tenant", "CRM_LEAD", "TENANT", null,
            List.of("tenant_extra"), document("tenant_field", "Tenant", false), true);
        Map<String, Object> tenantSchema = assertSingle(
            allPerms().get("/api/v1/crm/forms/CRM_LEAD/schema"), "CRM_FORM_SCHEMA_SUCCESS");
        assertEquals(tenantFormId, String.valueOf(tenantSchema.get("form_id")));
        assertEquals("TENANT", tenantSchema.get("scope_level"));
        assertEquals("tenant_field", schemaRef(tenantSchema));
        List<String> tenantLocked = lockedFields(tenantSchema);
        assertTrue(tenantLocked.containsAll(List.of("tax_code", "phone", "email", "owner_id",
            "branch_id", "tenant_extra", "system_extra", "sys_field")), tenantLocked.toString());

        // BRANCH-tier form overrides TENANT only for its branch; TENANT-only locked fields are not applied.
        UUID otherBranch = UUID.randomUUID();
        String branchFormId = createForm("lead-branch", "CRM_LEAD", "BRANCH", branchId,
            List.of("branch_extra"), document("branch_field", "Branch", false), true);
        Map<String, Object> branchSchema = assertSingle(allPerms()
            .queryParam("branch_id", branchId.toString())
            .get("/api/v1/crm/forms/CRM_LEAD/schema"), "CRM_FORM_SCHEMA_SUCCESS");
        assertEquals(branchFormId, String.valueOf(branchSchema.get("form_id")));
        assertEquals("BRANCH", branchSchema.get("scope_level"));
        assertEquals("branch_field", schemaRef(branchSchema));
        List<String> branchLocked = lockedFields(branchSchema);
        assertTrue(branchLocked.containsAll(List.of("tax_code", "branch_extra", "system_extra",
            "sys_field")), branchLocked.toString());
        assertFalse(branchLocked.contains("tenant_extra"));

        // Other branch or no branch_id falls back to TENANT.
        assertEquals(tenantFormId, String.valueOf(assertSingle(allPerms()
            .queryParam("branch_id", otherBranch.toString())
            .get("/api/v1/crm/forms/CRM_LEAD/schema"), "CRM_FORM_SCHEMA_SUCCESS")
            .get("form_id")));
        assertEquals("TENANT", assertSingle(allPerms().get("/api/v1/crm/forms/CRM_LEAD/schema"),
            "CRM_FORM_SCHEMA_SUCCESS").get("scope_level"));

        // A newer DRAFT branch override must be ignored.
        createForm("lead-branch-draft", "CRM_LEAD", "BRANCH", branchId, List.of("draft_extra"),
            document("draft_field", "Draft", false), false);
        assertEquals(branchFormId, String.valueOf(assertSingle(allPerms()
            .queryParam("branch_id", branchId.toString())
            .get("/api/v1/crm/forms/CRM_LEAD/schema"), "CRM_FORM_SCHEMA_SUCCESS")
            .get("form_id")));

        // Publishing a new version of the tenant form bumps form_version.
        updateForm(tenantFormId, "lead-tenant", "CRM_LEAD", "TENANT", null,
            List.of("tenant_extra_v2"), document("tenant_field", "Tenant v2", false));
        Map<String, Object> v2Schema = assertSingle(allPerms()
            .queryParam("branch_id", otherBranch.toString())
            .get("/api/v1/crm/forms/CRM_LEAD/schema"), "CRM_FORM_SCHEMA_SUCCESS");
        assertEquals(2, ((Number) v2Schema.get("form_version")).intValue());
        assertEquals(tenantFormId, String.valueOf(v2Schema.get("form_id")));
        assertTrue(lockedFields(v2Schema).contains("tenant_extra_v2"));

        // Different entity type resolves independently (CRM_ACCOUNT has only its own form or none).
        assertError(allPerms().get("/api/v1/crm/forms/CRM_ACCOUNT/schema"), 404,
            "CRM_FORM_NOT_FOUND");

        // Role permission: SALES_REP has crm:workspace:read -> 200; no permission -> 403.
        UUID rep = UUID.randomUUID();
        assertEquals("TENANT", assertSingle(asRole(rep, "SALES_REP")
            .get("/api/v1/crm/forms/CRM_LEAD/schema"), "CRM_FORM_SCHEMA_SUCCESS")
            .get("scope_level"));
        assertError(api(tenantId, rep, "", "").get("/api/v1/crm/forms/CRM_LEAD/schema"), 403,
            "IAM_PERMISSION_DENIED_FUNCTIONAL");

        // Module form disabled -> 403 MODULE_DISABLED_FOR_TENANT (module=form), fail-closed.
        CrmTestModuleStatusPort.disable("form");
        try {
            Response disabled = allPerms().get("/api/v1/crm/forms/CRM_LEAD/schema");
            assertError(disabled, 403, "MODULE_DISABLED_FOR_TENANT");
            assertEquals("form", disabled.jsonPath().getString("params.module"));
        } finally {
            CrmTestModuleStatusPort.enable("form");
        }
        assertStatus(allPerms().get("/api/v1/crm/forms/CRM_LEAD/schema"), 200);

        // Tenant isolation: another tenant has no form definitions and sees 404.
        UUID tenantB = UUID.randomUUID();
        CrmTestDb.ensureTenant(tenantB);
        assertError(allPerms(tenantB, UUID.randomUUID()).get("/api/v1/crm/forms/CRM_LEAD/schema"),
            404, "CRM_FORM_NOT_FOUND");
    }

    @Test
    @DisplayName("Snapshots captured from custom_fields_data/form_version on lead create/update, deduplicated and queryable")
    void snapshotsCapturedOnLeadCreateUpdateAndQueried() {
        String formId = createForm("lead-tenant-snap", "CRM_LEAD", "TENANT", null,
            List.of("tenant_extra"), document("tenant_field", "Tenant", false), true);

        // Lead without custom fields/version -> no snapshot.
        String plainLead = createLead("Lead không form", "0901000001", null);
        Map<String, Object> plainSnapshots = assertPaged(allPerms()
            .queryParam("entity_type", "CRM_LEAD").queryParam("entity_id", plainLead)
            .get("/api/v1/crm/forms/snapshots"), "CRM_FORM_SNAPSHOT_LIST_SUCCESS");
        assertEquals(0, ((Number) plainSnapshots.get("total_items")).intValue());

        // Lead with custom_fields_data + form_version -> snapshot captured.
        String leadId = createLead("Lead có form", "0901000002", map(
            "custom_fields_data", map("tenant_field", "abc", "priority_score", 5),
            "form_version", "v1"));
        Map<String, Object> snapshots = assertPaged(allPerms()
            .queryParam("entity_type", "crm_lead").queryParam("entity_id", leadId)
            .get("/api/v1/crm/forms/snapshots"), "CRM_FORM_SNAPSHOT_LIST_SUCCESS");
        assertEquals(1, ((Number) snapshots.get("total_items")).intValue());
        @SuppressWarnings("unchecked")
        Map<String, Object> snapshot = ((List<Map<String, Object>>) snapshots.get("items")).get(0);
        assertEquals("CRM_LEAD", snapshot.get("entity_type"));
        assertEquals(leadId, String.valueOf(snapshot.get("entity_id")));
        assertEquals(formId, String.valueOf(snapshot.get("form_id")));
        assertEquals("1", snapshot.get("form_version"));
        assertNotNull(snapshot.get("schema_json"));
        @SuppressWarnings("unchecked")
        Map<String, Object> fields = (Map<String, Object>) snapshot.get("custom_fields_data");
        assertEquals("abc", fields.get("tenant_field"));
        assertEquals(5, ((Number) fields.get("priority_score")).intValue());
        assertNotNull(snapshot.get("system_locked_hash"));
        assertNotNull(snapshot.get("captured_at"));
        assertEquals(actorId.toString(), String.valueOf(snapshot.get("created_by")));

        // Same form version again -> no duplicate snapshot row.
        assertStatus(allPerms().body(map(
            "name", "Lead có form (sửa)", "phone", "0901000002",
            "custom_fields_data", map("tenant_field", "abc-2"),
            "form_version", "v1")).put("/api/v1/crm/leads/" + leadId), 200);
        assertEquals(1L, CrmTestDb.queryLong(
            "SELECT count(*) FROM crm_form_snapshots WHERE tenant_id = ? AND entity_type = 'CRM_LEAD' "
                + "AND entity_id = ? AND form_id = ?", tenantId, UUID.fromString(leadId),
            UUID.fromString(formId)));

        // New published form version + updated custom fields -> second snapshot, newest first.
        updateForm(formId, "lead-tenant-snap", "CRM_LEAD", "TENANT", null,
            List.of("tenant_extra_v2"), document("tenant_field", "Tenant v2", false));
        Map<String, Object> updated = assertSingle(allPerms().body(map(
            "name", "Lead có form (sửa)", "phone", "0901000002",
            "custom_fields_data", map("tenant_field", "xyz"),
            "form_version", "v2")).put("/api/v1/crm/leads/" + leadId), "CRM_LEAD_UPDATED");
        @SuppressWarnings("unchecked")
        Map<String, Object> detailFields = (Map<String, Object>) updated.get("custom_fields_data");
        assertEquals("xyz", detailFields.get("tenant_field"));
        assertEquals("v2", updated.get("form_version"));

        Map<String, Object> snapshots2 = assertPaged(allPerms()
            .queryParam("entity_type", "CRM_LEAD").queryParam("entity_id", leadId)
            .get("/api/v1/crm/forms/snapshots"), "CRM_FORM_SNAPSHOT_LIST_SUCCESS");
        assertEquals(2, ((Number) snapshots2.get("total_items")).intValue());
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> items = (List<Map<String, Object>>) snapshots2.get("items");
        assertEquals("2", items.get(0).get("form_version"));
        assertEquals("1", items.get(1).get("form_version"));

        // Query contract: invalid enum / invalid uuid / invalid size -> 400; tenant isolation -> 0 rows.
        assertError(allPerms().queryParam("entity_type", "CRM_UNKNOWN")
            .get("/api/v1/crm/forms/snapshots"), 400, "CRM_INVALID_ENUM");
        assertError(allPerms().queryParam("entity_id", "bad-uuid")
            .get("/api/v1/crm/forms/snapshots"), 400, "CRM_VALIDATION_FAILED");
        assertError(allPerms().queryParam("size", 33).get("/api/v1/crm/forms/snapshots"), 400,
            "CRM_INVALID_PAGE_SIZE");
        Map<String, Object> page = assertPaged(allPerms().queryParam("size", 20)
            .queryParam("page", 0).get("/api/v1/crm/forms/snapshots"),
            "CRM_FORM_SNAPSHOT_LIST_SUCCESS");
        assertEquals(20, ((Number) page.get("size")).intValue());

        UUID tenantB = UUID.randomUUID();
        CrmTestDb.ensureTenant(tenantB);
        Map<String, Object> otherTenant = assertPaged(allPerms(tenantB, UUID.randomUUID())
            .queryParam("entity_type", "CRM_LEAD").queryParam("entity_id", leadId)
            .get("/api/v1/crm/forms/snapshots"), "CRM_FORM_SNAPSHOT_LIST_SUCCESS");
        assertEquals(0, ((Number) otherTenant.get("total_items")).intValue());

        // Lead with custom fields but no published form is tolerated (no snapshot, no error).
        UUID tenantC = UUID.randomUUID();
        CrmTestDb.ensureTenant(tenantC);
        Response noFormLead = allPerms(tenantC, actorId).body(map(
            "name", "Lead không có form", "phone", "0901000003",
            "custom_fields_data", map("x", 1), "form_version", "v1"))
            .post("/api/v1/crm/leads");
        assertStatus(noFormLead, 200);
        assertEquals(0L, CrmTestDb.queryLong(
            "SELECT count(*) FROM crm_form_snapshots WHERE tenant_id = ?", tenantC));
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private String createForm(String slug, String entityType, String scope, UUID branch,
                              List<String> lockedFields, Map<String, Object> document,
                              boolean publish) {
        Response created = formApi().body(formBody(slug, entityType, scope, branch, lockedFields,
            document)).post("/api/v1/form/forms");
        assertStatus(created, 200);
        String id = idOf(created);
        if (publish) {
            assertStatus(formApi().post("/api/v1/form/forms/" + id + "/publish"), 200);
        }
        return id;
    }

    private void updateForm(String id, String slug, String entityType, String scope, UUID branch,
                            List<String> lockedFields, Map<String, Object> document) {
        assertStatus(formApi().body(formBody(slug, entityType, scope, branch, lockedFields,
            document)).put("/api/v1/form/forms/" + id), 200);
    }

    private static Map<String, Object> formBody(String slug, String entityType, String scope,
                                                UUID branch, List<String> lockedFields,
                                                Map<String, Object> document) {
        Map<String, Object> meta = new LinkedHashMap<>();
        meta.put("entity_type", entityType);
        meta.put("scope_level", scope);
        if (branch != null) {
            meta.put("branch_id", branch.toString());
        }
        meta.put("system_locked_fields", lockedFields == null ? List.of() : lockedFields);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("slug", slug);
        body.put("title", "Form " + slug);
        body.put("document", document);
        // The form SaveFormRequest record has no @JsonNaming; the shared test
        // classpath sets the global SNAKE_CASE strategy (inventory module), so
        // send both spellings to bind regardless of the active naming strategy.
        body.put("entityMapping", meta);
        body.put("entity_mapping", meta);
        return body;
    }

    private static Map<String, Object> document(String ref, String label, boolean systemLocked) {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("type", "SHORT_TEXT");
        item.put("ref", ref);
        item.put("label", label);
        if (systemLocked) {
            item.put("system_locked", true);
        }
        return Map.of("items", List.of(item));
    }

    private RequestSpecification formApi() {
        return api(tenantId, actorId, allPermissions() + ",form:definition:manage", "");
    }

    private static String schemaRef(Map<String, Object> schema) {
        @SuppressWarnings("unchecked")
        Map<String, Object> schemaJson = (Map<String, Object>) schema.get("schema_json");
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> items = (List<Map<String, Object>>) schemaJson.get("items");
        return String.valueOf(items.get(0).get("ref"));
    }

    @SuppressWarnings("unchecked")
    private static List<String> lockedFields(Map<String, Object> schema) {
        return (List<String>) schema.get("system_locked_fields");
    }
}
