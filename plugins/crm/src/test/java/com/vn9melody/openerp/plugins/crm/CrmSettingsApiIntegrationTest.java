package com.vn9melody.openerp.plugins.crm;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vn9melody.openerp.plugins.crm.support.CrmApiTestBase;
import com.vn9melody.openerp.plugins.crm.support.CrmTestDb;
import com.vn9melody.openerp.plugins.crm.support.CrmTestEnv;
import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.response.Response;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * TASK-808 — Settings US-24 integration tests (AC-28): tenant settings
 * validation/audit/versioning, assignment rules, duplicate rules, SLA policies
 * and role permissions on real PostgreSQL 16 + Redis ({@code openerp_test_s14_808}).
 */
@QuarkusTest
@QuarkusTestResource(value = CrmTestEnv.class, restrictToAnnotatedClass = true)
class CrmSettingsApiIntegrationTest extends CrmApiTestBase {

    @Test
    @DisplayName("Tenant settings: defaults, validation errors (no partial write), version increment and audit diffs")
    void tenantSettingsValidateAuditAndVersioning() {
        // Defaults are returned before any row exists.
        Map<String, Object> defaults = assertSingle(allPerms().get("/api/v1/crm/settings"),
            "CRM_SETTINGS_GET_SUCCESS");
        assertEquals(Boolean.TRUE, defaults.get("lead_layer_enabled"));
        assertEquals(Boolean.FALSE, defaults.get("preorder_backorder_enabled"));
        assertEquals(Boolean.TRUE, defaults.get("csat_enabled"));
        assertEquals(Boolean.TRUE, defaults.get("credit_override_enabled"));
        assertEquals("VND", defaults.get("currency_code"));
        assertEquals(0, ((Number) defaults.get("settings_version")).intValue());
        assertEquals(0L, CrmTestDb.queryLong(
            "SELECT count(*) FROM crm_tenant_settings WHERE tenant_id = ?", tenantId));

        // Invalid payload -> 422 with field errors, nothing persisted.
        Response invalid = allPerms().body(map(
            "lead_sla_hours", 0,
            "discount_approval_threshold_pct", 101,
            "discount_approval_threshold_amount", -1,
            "currency_code", "VN",
            "timezone", "Asia/Ho Chi Minh",
            "sla_work_hours", "not-an-object",
            "workflow_definition_map", map("crm.discount_approval", "")))
            .put("/api/v1/crm/settings");
        assertError(invalid, 422, "CRM_SETTINGS_INVALID");
        List<Map<String, Object>> errors = invalid.jsonPath().getList("errors");
        List<String> fields = errors.stream().map(e -> String.valueOf(e.get("field"))).toList();
        assertTrue(fields.containsAll(List.of("lead_sla_hours", "discount_approval_threshold_pct",
            "discount_approval_threshold_amount", "currency_code", "timezone", "sla_work_hours",
            "workflow_definition_map")), errors.toString());
        for (Map<String, Object> error : errors) {
            assertTrue(String.valueOf(error.get("code")).matches("^[A-Z][A-Z0-9_]*$"));
            assertNotNull(error.get("params"));
        }
        assertEquals(0L, CrmTestDb.queryLong(
            "SELECT count(*) FROM crm_tenant_settings WHERE tenant_id = ?", tenantId));

        // Missing body -> 422 required.
        assertError(allPerms().put("/api/v1/crm/settings"), 422, "CRM_SETTINGS_INVALID");

        // Valid update normalises currency, bumps settings_version and audits every diff.
        Map<String, Object> body = map(
            "lead_layer_enabled", false,
            "discount_approval_threshold_pct", 15,
            "discount_approval_threshold_amount", 5000000,
            "preorder_backorder_enabled", true,
            "csat_enabled", false,
            "credit_override_enabled", false,
            "lead_sla_hours", 24,
            "sla_work_hours", map("mon", map("start", "08:00", "end", "17:30")),
            "workflow_definition_map", map("crm.discount_approval", "crm.discount_approval"),
            "currency_code", "usd",
            "timezone", "Asia/Ho_Chi_Minh");
        Map<String, Object> updated = assertSingle(allPerms().body(body).put("/api/v1/crm/settings"),
            "CRM_SETTINGS_UPDATED");
        UUID settingsId = UUID.fromString(String.valueOf(updated.get("settings_id")));
        assertEquals(Boolean.FALSE, updated.get("lead_layer_enabled"));
        assertEquals(0, decimal(updated.get("discount_approval_threshold_pct"))
            .compareTo(new BigDecimal("15")));
        assertEquals(0, decimal(updated.get("discount_approval_threshold_amount"))
            .compareTo(new BigDecimal("5000000")));
        assertEquals(Boolean.TRUE, updated.get("preorder_backorder_enabled"));
        assertEquals(Boolean.FALSE, updated.get("csat_enabled"));
        assertEquals(Boolean.FALSE, updated.get("credit_override_enabled"));
        assertEquals(24, ((Number) updated.get("lead_sla_hours")).intValue());
        assertEquals("USD", updated.get("currency_code"));
        assertEquals("Asia/Ho_Chi_Minh", updated.get("timezone"));
        assertEquals(1, ((Number) updated.get("settings_version")).intValue());
        assertNotNull(updated.get("created_at"));
        assertNotNull(updated.get("updated_at"));

        assertEquals(1L, CrmTestDb.queryLong(
            "SELECT count(*) FROM crm_field_diffs WHERE tenant_id = ? AND entity_type = 'SETTINGS' "
                + "AND entity_id = ? AND field_name = 'lead_sla_hours' AND reason = 'TENANT_SETTINGS_UPDATE' "
                + "AND new_value = to_jsonb(24)", tenantId, settingsId));
        assertEquals(1L, CrmTestDb.queryLong(
            "SELECT count(*) FROM crm_field_diffs WHERE tenant_id = ? AND entity_type = 'SETTINGS' "
                + "AND entity_id = ? AND field_name = 'currency_code' AND old_value = to_jsonb('VND'::text) "
                + "AND new_value = to_jsonb('USD'::text)", tenantId, settingsId));
        assertEquals(1L, CrmTestDb.queryLong(
            "SELECT count(*) FROM crm_field_diffs WHERE tenant_id = ? AND entity_type = 'SETTINGS' "
                + "AND entity_id = ? AND field_name = 'settings_version' AND old_value = to_jsonb(0) "
                + "AND new_value = to_jsonb(1)", tenantId, settingsId));

        // Second update keeps created_at, bumps version, only changed fields audited.
        Map<String, Object> second = assertSingle(allPerms().body(map("lead_sla_hours", 48))
            .put("/api/v1/crm/settings"), "CRM_SETTINGS_UPDATED");
        assertEquals(settingsId.toString(), String.valueOf(second.get("settings_id")));
        assertEquals(2, ((Number) second.get("settings_version")).intValue());
        assertEquals(48, ((Number) second.get("lead_sla_hours")).intValue());
        assertTrue(Math.abs(java.time.Duration.between(
                java.time.Instant.parse(String.valueOf(updated.get("created_at"))),
                java.time.Instant.parse(String.valueOf(second.get("created_at")))).toMillis()) <= 1,
            "created_at must be preserved across updates");
        assertEquals(1L, CrmTestDb.queryLong(
            "SELECT count(*) FROM crm_field_diffs WHERE tenant_id = ? AND entity_type = 'SETTINGS' "
                + "AND entity_id = ? AND field_name = 'lead_sla_hours' AND old_value = to_jsonb(24) "
                + "AND new_value = to_jsonb(48)", tenantId, settingsId));

        // Persisted row is read back through GET.
        Map<String, Object> reread = assertSingle(allPerms().get("/api/v1/crm/settings"),
            "CRM_SETTINGS_GET_SUCCESS");
        assertEquals(48, ((Number) reread.get("lead_sla_hours")).intValue());
        assertEquals("USD", reread.get("currency_code"));
        assertEquals(2, ((Number) reread.get("settings_version")).intValue());

        // Tenant isolation: another tenant still sees defaults.
        UUID tenantB = UUID.randomUUID();
        CrmTestDb.ensureTenant(tenantB);
        Map<String, Object> other = assertSingle(allPerms(tenantB, UUID.randomUUID())
            .get("/api/v1/crm/settings"), "CRM_SETTINGS_GET_SUCCESS");
        assertEquals("VND", other.get("currency_code"));
        assertEquals(0, ((Number) other.get("settings_version")).intValue());
    }

    @Test
    @DisplayName("Settings role guards: Auditor read-only, Sales Rep denied, SoD blocks auditor writes")
    void settingsPermissionsAndAuditorReadOnly() {
        UUID auditor = UUID.randomUUID();
        UUID rep = UUID.randomUUID();

        assertEquals("VND", assertSingle(asRole(auditor, "AUDITOR").get("/api/v1/crm/settings"),
            "CRM_SETTINGS_GET_SUCCESS").get("currency_code"));
        assertError(asRole(auditor, "AUDITOR").body(map("lead_sla_hours", 12))
            .put("/api/v1/crm/settings"), 403, "IAM_PERMISSION_DENIED_FUNCTIONAL");
        assertError(asRole(rep, "SALES_REP").get("/api/v1/crm/settings"), 403,
            "IAM_PERMISSION_DENIED_FUNCTIONAL");
        // Even if an Auditor somehow holds the manage permission, SoD blocks the write.
        assertError(api(tenantId, auditor, allPermissions(), "AUDITOR")
            .body(map("lead_sla_hours", 12)).put("/api/v1/crm/settings"), 403, "SOD_VIOLATION");
        assertError(api(tenantId, auditor, allPermissions(), "AUDITOR")
            .body(map("code", "R1", "name", "Rule", "strategy", "ROUND_ROBIN",
                "target_employee_ids", List.of(actorId.toString())))
            .post("/api/v1/crm/settings/lead-assignment-rules"), 403, "SOD_VIOLATION");
        assertError(api(tenantId, auditor, allPermissions(), "AUDITOR")
            .body(map("field_code", "PHONE", "mode", "WARN", "applies_to", "LEAD"))
            .post("/api/v1/crm/settings/duplicate-rules"), 403, "SOD_VIOLATION");
        assertError(api(tenantId, auditor, allPermissions(), "AUDITOR")
            .body(map("code", "S1", "name", "SLA", "priority", "HIGH",
                "first_response_hours", 2, "resolution_hours", 8))
            .post("/api/v1/crm/settings/sla-policies"), 403, "SOD_VIOLATION");
        assertEquals(0L, CrmTestDb.queryLong(
            "SELECT count(*) FROM crm_tenant_settings WHERE tenant_id = ?", tenantId));
    }

    @Test
    @DisplayName("Lead assignment rules: employee validation, update, priority ordering and idempotent disable")
    void assignmentRulesCrudAndValidation() {
        assertList(allPerms().get("/api/v1/crm/settings/lead-assignment-rules"),
            "CRM_ASSIGNMENT_RULE_LIST_SUCCESS");

        assertError(allPerms().body(map("strategy", "ROUND_ROBIN",
            "target_employee_ids", List.of())).post("/api/v1/crm/settings/lead-assignment-rules"),
            400, "CRM_VALIDATION_FAILED");
        Response unknownEmployee = allPerms().body(map("strategy", "ROUND_ROBIN",
            "target_employee_ids", List.of(UUID.randomUUID().toString())))
            .post("/api/v1/crm/settings/lead-assignment-rules");
        assertError(unknownEmployee, 400, "CRM_VALIDATION_FAILED");
        assertEquals("CRM_EMPLOYEE_NOT_FOUND", unknownEmployee.jsonPath().getString("errors[0].code"));
        assertError(allPerms().body(map("strategy", "NOPE",
            "target_employee_ids", List.of(actorId.toString())))
            .post("/api/v1/crm/settings/lead-assignment-rules"), 400, "CRM_INVALID_ENUM");

        Map<String, Object> second = assertSingle(allPerms().body(map(
            "branch_id", branchId.toString(), "source_code", "FACEBOOK",
            "strategy", "ROUND_ROBIN",
            "target_employee_ids", List.of(actorId.toString(), adminUserId.toString()),
            "priority", 20, "sla_first_contact_hours", 4, "auto_reclaim", true))
            .post("/api/v1/crm/settings/lead-assignment-rules"), "CRM_ASSIGNMENT_RULE_CREATED");
        String secondId = String.valueOf(second.get("id"));
        assertEquals("FACEBOOK", second.get("source_code"));
        assertEquals("ROUND_ROBIN", second.get("strategy"));
        assertEquals(0, ((Number) second.get("next_pointer")).intValue());
        assertEquals(20, ((Number) second.get("priority")).intValue());
        assertEquals(4, ((Number) second.get("sla_first_contact_hours")).intValue());
        assertEquals(Boolean.TRUE, second.get("auto_reclaim"));
        assertEquals(Boolean.TRUE, second.get("is_active"));

        Map<String, Object> first = assertSingle(allPerms().body(map(
            "source_code", "WEBSITE", "strategy", "TERRITORY",
            "target_employee_ids", List.of(actorId.toString()), "priority", 10))
            .post("/api/v1/crm/settings/lead-assignment-rules"), "CRM_ASSIGNMENT_RULE_CREATED");
        String firstId = String.valueOf(first.get("id"));

        List<Map<String, Object>> rules = assertList(allPerms()
            .get("/api/v1/crm/settings/lead-assignment-rules"), "CRM_ASSIGNMENT_RULE_LIST_SUCCESS");
        assertEquals(2, rules.size());
        assertEquals(firstId, String.valueOf(rules.get(0).get("id")));
        assertEquals(secondId, String.valueOf(rules.get(1).get("id")));

        Map<String, Object> updated = assertSingle(allPerms().body(map(
            "priority", 5, "strategy", "TERRITORY", "is_active", false))
            .put("/api/v1/crm/settings/lead-assignment-rules/" + secondId),
            "CRM_ASSIGNMENT_RULE_UPDATED");
        assertEquals(5, ((Number) updated.get("priority")).intValue());
        assertEquals("TERRITORY", updated.get("strategy"));
        assertEquals(Boolean.FALSE, updated.get("is_active"));

        assertError(allPerms().body(map("strategy", "TERRITORY"))
            .put("/api/v1/crm/settings/lead-assignment-rules/" + UUID.randomUUID()), 404,
            "CRM_ASSIGNMENT_RULE_NOT_FOUND");

        // Delete is an idempotent soft disable.
        assertStatus(allPerms().delete("/api/v1/crm/settings/lead-assignment-rules/" + firstId), 200);
        assertStatus(allPerms().delete("/api/v1/crm/settings/lead-assignment-rules/" + firstId), 200);
        List<Map<String, Object>> after = assertList(allPerms()
            .get("/api/v1/crm/settings/lead-assignment-rules"), "CRM_ASSIGNMENT_RULE_LIST_SUCCESS");
        Map<String, Object> firstAfter = after.stream()
            .filter(r -> firstId.equals(String.valueOf(r.get("id")))).findFirst().orElseThrow();
        assertEquals(Boolean.FALSE, firstAfter.get("is_active"));
        assertEquals(1L, CrmTestDb.queryLong(
            "SELECT count(*) FROM crm_field_diffs WHERE tenant_id = ? AND entity_type = 'LEAD_ASSIGNMENT_RULE' "
                + "AND entity_id = ? AND reason = 'DELETE'", tenantId, UUID.fromString(firstId)));
    }

    @Test
    @DisplayName("Duplicate rules: create/update/conflict and scope/mode validation")
    void duplicateRulesCrudAndValidation() {
        assertList(allPerms().get("/api/v1/crm/settings/duplicate-rules"),
            "CRM_DUPLICATE_RULE_LIST_SUCCESS");

        Map<String, Object> rule = assertSingle(allPerms().body(map(
            "field_code", "PHONE", "mode", "BLOCK", "applies_to", "LEAD"))
            .post("/api/v1/crm/settings/duplicate-rules"), "CRM_DUPLICATE_RULE_CREATED");
        String ruleId = String.valueOf(rule.get("id"));
        assertEquals("PHONE", rule.get("field_code"));
        assertEquals("BLOCK", rule.get("mode"));
        assertEquals("LEAD", rule.get("applies_to"));
        assertEquals(Boolean.TRUE, rule.get("is_active"));

        // Same field + applies_to -> 409.
        assertError(allPerms().body(map(
            "field_code", "PHONE", "mode", "WARN", "applies_to", "LEAD"))
            .post("/api/v1/crm/settings/duplicate-rules"), 409, "CRM_DUPLICATE_RULE_EXISTS");
        // Different applies_to is allowed.
        Map<String, Object> emailRule = assertSingle(allPerms().body(map(
            "field_code", "EMAIL", "mode", "WARN", "applies_to", "ACCOUNT"))
            .post("/api/v1/crm/settings/duplicate-rules"), "CRM_DUPLICATE_RULE_CREATED");
        String emailRuleId = String.valueOf(emailRule.get("id"));

        // Invalid enum values.
        assertError(allPerms().body(map(
            "field_code", "NAME", "mode", "WARN", "applies_to", "LEAD"))
            .post("/api/v1/crm/settings/duplicate-rules"), 400, "CRM_INVALID_ENUM");
        assertError(allPerms().body(map(
            "field_code", "TAX_CODE", "mode", "IGNORE", "applies_to", "LEAD"))
            .post("/api/v1/crm/settings/duplicate-rules"), 400, "CRM_INVALID_ENUM");
        assertError(allPerms().body(map(
            "field_code", "TAX_CODE", "mode", "WARN", "applies_to", "CONTACT"))
            .post("/api/v1/crm/settings/duplicate-rules"), 400, "CRM_INVALID_ENUM");

        Map<String, Object> updated = assertSingle(allPerms().body(map(
            "mode", "BLOCK", "applies_to", "BOTH", "is_active", true))
            .put("/api/v1/crm/settings/duplicate-rules/" + ruleId),
            "CRM_DUPLICATE_RULE_UPDATED");
        assertEquals("BOTH", updated.get("applies_to"));
        assertEquals("BLOCK", updated.get("mode"));

        // Changing applies_to onto an existing (field, applies_to) pair -> 409.
        Map<String, Object> secondEmail = assertSingle(allPerms().body(map(
            "field_code", "EMAIL", "mode", "BLOCK", "applies_to", "BOTH"))
            .post("/api/v1/crm/settings/duplicate-rules"), "CRM_DUPLICATE_RULE_CREATED");
        String secondEmailId = String.valueOf(secondEmail.get("id"));
        assertError(allPerms().body(map("applies_to", "ACCOUNT"))
            .put("/api/v1/crm/settings/duplicate-rules/" + secondEmailId), 409,
            "CRM_DUPLICATE_RULE_EXISTS");
        assertError(allPerms().body(map("mode", "WARN"))
            .put("/api/v1/crm/settings/duplicate-rules/" + UUID.randomUUID()), 404,
            "CRM_DUPLICATE_RULE_NOT_FOUND");

        List<Map<String, Object>> list = assertList(allPerms().get("/api/v1/crm/settings/duplicate-rules"),
            "CRM_DUPLICATE_RULE_LIST_SUCCESS");
        assertEquals(3, list.size());
        assertNotNull(emailRuleId);
    }

    @Test
    @DisplayName("SLA policies: validation, duplicate code conflict, update, delete blocked when in use")
    void slaPoliciesCrudAndInUseGuard() {
        assertList(allPerms().get("/api/v1/crm/settings/sla-policies"),
            "CRM_SLA_POLICY_LIST_SUCCESS");

        assertError(allPerms().body(map("code", "P1", "name", "SLA", "priority", "HIGH",
            "first_response_hours", 0, "resolution_hours", 8))
            .post("/api/v1/crm/settings/sla-policies"), 400, "CRM_VALIDATION_FAILED");
        assertError(allPerms().body(map("code", "P1", "name", "SLA", "priority", "HIGH",
            "first_response_hours", 2, "resolution_hours", 8, "warning_pct", 100))
            .post("/api/v1/crm/settings/sla-policies"), 400, "CRM_VALIDATION_FAILED");
        assertError(allPerms().body(map("code", "P1", "name", "SLA", "priority", "NOPE",
            "first_response_hours", 2, "resolution_hours", 8))
            .post("/api/v1/crm/settings/sla-policies"), 400, "CRM_INVALID_ENUM");

        Map<String, Object> policy = assertSingle(allPerms().body(map(
            "code", "P1-HIGH", "name", "Ưu tiên cao", "priority", "HIGH",
            "first_response_hours", 2, "resolution_hours", 8,
            "work_hours", map("mon", map("start", "08:00", "end", "17:30")),
            "warning_pct", 80, "escalation_user_ids", List.of(adminUserId.toString())))
            .post("/api/v1/crm/settings/sla-policies"), "CRM_SLA_POLICY_CREATED");
        String policyId = String.valueOf(policy.get("id"));
        assertEquals("P1-HIGH", policy.get("code"));
        assertEquals("HIGH", policy.get("priority"));
        assertEquals(0, decimal(policy.get("first_response_hours")).compareTo(new BigDecimal("2")));
        assertEquals(Boolean.TRUE, policy.get("pause_on_waiting_customer"));
        assertEquals(80, ((Number) policy.get("warning_pct")).intValue());
        assertEquals(1, ((List<?>) policy.get("escalation_user_ids")).size());

        // Duplicate code -> 409 (no 500 from the unique constraint).
        assertError(allPerms().body(map("code", "P1-HIGH", "name", "Trùng mã", "priority", "LOW",
            "first_response_hours", 1, "resolution_hours", 2))
            .post("/api/v1/crm/settings/sla-policies"), 409, "CRM_SETTINGS_CONFLICT");

        Map<String, Object> updated = assertSingle(allPerms().body(map(
            "name", "Ưu tiên cao (cập nhật)", "resolution_hours", 6, "warning_pct", 90,
            "pause_on_waiting_customer", false))
            .put("/api/v1/crm/settings/sla-policies/" + policyId), "CRM_SLA_POLICY_UPDATED");
        assertEquals("Ưu tiên cao (cập nhật)", updated.get("name"));
        assertEquals(0, decimal(updated.get("resolution_hours")).compareTo(new BigDecimal("6")));
        assertEquals(90, ((Number) updated.get("warning_pct")).intValue());
        assertEquals(Boolean.FALSE, updated.get("pause_on_waiting_customer"));
        assertError(allPerms().body(map("name", "x"))
            .put("/api/v1/crm/settings/sla-policies/" + UUID.randomUUID()), 404,
            "CRM_SLA_POLICY_NOT_FOUND");

        // Open ticket referencing the policy blocks deletion.
        String accountId = createAccount("Công ty SLA", null);
        UUID ticketId = UUID.randomUUID();
        CrmTestDb.executeInTenant(tenantId,
            "INSERT INTO crm_support_tickets (id, tenant_id, ticket_code, account_id, priority, "
                + "status, sla_policy_id, branch_id) VALUES (?, ?, ?, ?, 'HIGH', 'OPEN', ?, ?)",
            ticketId, tenantId, "TK-0001", UUID.fromString(accountId), UUID.fromString(policyId),
            branchId);
        Response inUse = allPerms().delete("/api/v1/crm/settings/sla-policies/" + policyId);
        assertError(inUse, 409, "CRM_SLA_POLICY_IN_USE");
        assertEquals(policyId, inUse.jsonPath().getString("params.policy_id"));
        assertEquals(1, inUse.jsonPath().getInt("params.count"));

        CrmTestDb.executeInTenant(tenantId,
            "UPDATE crm_support_tickets SET status = 'CLOSED', closed_at = now() WHERE tenant_id = ? AND id = ?",
            tenantId, ticketId);
        assertStatus(allPerms().delete("/api/v1/crm/settings/sla-policies/" + policyId), 200);
        assertStatus(allPerms().delete("/api/v1/crm/settings/sla-policies/" + policyId), 200);
        List<Map<String, Object>> list = assertList(allPerms().get("/api/v1/crm/settings/sla-policies"),
            "CRM_SLA_POLICY_LIST_SUCCESS");
        assertEquals(1, list.size());
        assertEquals(Boolean.FALSE, list.get(0).get("is_active"));
        assertEquals(1L, CrmTestDb.queryLong(
            "SELECT count(*) FROM crm_field_diffs WHERE tenant_id = ? AND entity_type = 'SLA_POLICY' "
                + "AND entity_id = ? AND reason = 'DELETE'", tenantId, UUID.fromString(policyId)));
    }
}
