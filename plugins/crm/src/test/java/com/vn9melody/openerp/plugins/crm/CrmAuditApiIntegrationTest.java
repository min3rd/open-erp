package com.vn9melody.openerp.plugins.crm;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vn9melody.openerp.plugins.crm.support.CrmApiTestBase;
import com.vn9melody.openerp.plugins.crm.support.CrmTestDb;
import com.vn9melody.openerp.plugins.crm.support.CrmTestDirectoryStub;
import com.vn9melody.openerp.plugins.crm.support.CrmTestEnv;
import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * TASK-808 — Audit 4-layer / lineage / bundle / CSV export integration tests
 * (AC-24, AC-32) on real PostgreSQL 16 + Redis ({@code openerp_test_s14_808},
 * export cache on Redis index {@code /8}).
 */
@QuarkusTest
@QuarkusTestResource(value = CrmTestEnv.class, restrictToAnnotatedClass = true)
class CrmAuditApiIntegrationTest extends CrmApiTestBase {

    @Test
    @DisplayName("4-layer audit: field diffs, approval history, lineage graph and entity audit bundle")
    void auditLayersLineageAndEntityBundle() {
        // Lead with referrer + update -> field diffs
        Map<String, Object> lead = assertSingle(allPerms().body(map(
            "name", "Lead Audit", "phone", "0908000001", "company_name", "Công ty Audit",
            "referrer_type", "EMPLOYEE", "referrer_employee_id", adminUserId.toString()))
            .post("/api/v1/crm/leads"), "CRM_LEAD_CREATED");
        String leadId = String.valueOf(lead.get("id"));
        assertStatus(allPerms().body(map("name", "Lead Audit 2"))
            .put("/api/v1/crm/leads/" + leadId), 200);

        // Convert 3-in-1 -> lineage edges LEAD->ACCOUNT/CONTACT/OPPORTUNITY, ACCOUNT->OPPORTUNITY
        PipelineFixture pipeline = createDefaultPipeline("AUDIT");
        Map<String, Object> converted = assertSingle(allPerms().body(map(
            "mode", "CREATE_ACCOUNT",
            "create_opportunity", true,
            "contact", map("full_name", "Liên hệ Audit", "email", "audit@example.com",
                "phone", "0908000001", "is_primary", true),
            "opportunity", map("name", "Cơ hội Audit",
                "pipeline_id", pipeline.pipelineId(),
                "stage_id", pipeline.openStageId(),
                "expected_amount", 5000000, "probability", 40,
                "expected_close_date", LocalDate.now().plusDays(30).toString())))
            .post("/api/v1/crm/leads/" + leadId + "/convert"), "CRM_LEAD_CONVERTED");
        String accountId = String.valueOf(converted.get("account_id"));
        String contactId = String.valueOf(converted.get("contact_id"));
        String opportunityId = String.valueOf(converted.get("opportunity_id"));

        // Quotation submit below threshold -> approval history + status field diffs
        UUID sku = UUID.randomUUID();
        Map<String, Object> quote = assertSingle(allPerms().body(map(
            "account_id", accountId,
            "lines", List.of(map("sku_id", sku.toString(), "qty", 1, "unit_price", 100000,
                "discount_pct", 0, "tax_rate", 0))))
            .post("/api/v1/crm/quotations"), "CRM_QUOTATION_CREATED");
        String quoteId = String.valueOf(quote.get("id"));
        assertStatus(allPerms().body(map())
            .post("/api/v1/crm/quotations/" + quoteId + "/submit"), 200);

        // Layer 1: approval history
        Map<String, Object> approvals = assertPaged(allPerms()
            .queryParam("entity_type", "QUOTATION").queryParam("entity_id", quoteId)
            .queryParam("decision", "APPROVE")
            .get("/api/v1/crm/audit/approvals"), "CRM_AUDIT_APPROVAL_LIST_SUCCESS");
        assertEquals(1, ((Number) approvals.get("total_items")).intValue());
        @SuppressWarnings("unchecked")
        Map<String, Object> approval = ((List<Map<String, Object>>) approvals.get("items")).get(0);
        assertEquals("QUOTATION", approval.get("entity_type"));
        assertEquals(quoteId, String.valueOf(approval.get("entity_id")));
        assertEquals(1, ((Number) approval.get("step_no")).intValue());
        assertEquals("APPROVE", approval.get("decision"));
        assertEquals(actorId.toString(), String.valueOf(approval.get("actor_id")));
        assertEquals("AUTO_APPROVED_BELOW_THRESHOLD", approval.get("comment"));
        assertNotNull(approval.get("decided_at"));
        assertNull(approval.get("workflow_instance_id"));

        // Layer 2: field diffs (before/after) with filters
        Map<String, Object> diffs = assertPaged(allPerms()
            .queryParam("entity_type", "LEAD").queryParam("entity_id", leadId)
            .queryParam("field_name", "name")
            .get("/api/v1/crm/audit/field-diffs"), "CRM_AUDIT_FIELD_DIFF_LIST_SUCCESS");
        assertEquals(1, ((Number) diffs.get("total_items")).intValue());
        @SuppressWarnings("unchecked")
        Map<String, Object> diff = ((List<Map<String, Object>>) diffs.get("items")).get(0);
        assertEquals("LEAD", diff.get("entity_type"));
        assertEquals("name", diff.get("field_name"));
        assertEquals("Lead Audit", diff.get("old_value"));
        assertEquals("Lead Audit 2", diff.get("new_value"));
        assertEquals("LEAD_UPDATE", diff.get("reason"));
        assertEquals(actorId.toString(), String.valueOf(diff.get("changed_by")));
        assertNotNull(diff.get("changed_at"));
        assertEquals(1L, CrmTestDb.queryLong(
            "SELECT count(*) FROM crm_field_diffs WHERE tenant_id = ? AND entity_type = 'QUOTATION' "
                + "AND entity_id = ? AND field_name = 'status' AND new_value = to_jsonb('APPROVED'::text)",
            tenantId, UUID.fromString(quoteId)));

        // Layer 3: lineage graph reachable from the lead
        Map<String, Object> lineage = assertSingle(allPerms()
            .queryParam("entity_type", "LEAD").queryParam("entity_id", leadId)
            .get("/api/v1/crm/audit/lineage"), "CRM_AUDIT_LINEAGE_SUCCESS");
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> nodes = (List<Map<String, Object>>) lineage.get("nodes");
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> edges = (List<Map<String, Object>>) lineage.get("edges");
        Map<String, Object> leadNode = nodes.stream()
            .filter(n -> "LEAD".equals(n.get("type"))).findFirst().orElseThrow();
        assertEquals(leadId, String.valueOf(leadNode.get("id")));
        assertEquals("Lead Audit 2", leadNode.get("name"));
        assertTrue(String.valueOf(leadNode.get("code")).startsWith("LEAD-"));
        assertTrue(nodes.stream().anyMatch(n -> "ACCOUNT".equals(n.get("type"))
            && accountId.equals(String.valueOf(n.get("id"))) && "Công ty Audit".equals(n.get("name"))));
        assertTrue(nodes.stream().anyMatch(n -> "CONTACT".equals(n.get("type"))
            && contactId.equals(String.valueOf(n.get("id"))) && "Liên hệ Audit".equals(n.get("name"))));
        assertTrue(nodes.stream().anyMatch(n -> "OPPORTUNITY".equals(n.get("type"))
            && opportunityId.equals(String.valueOf(n.get("id"))) && "Cơ hội Audit".equals(n.get("name"))));
        assertTrue(edges.stream().anyMatch(e -> "LEAD".equals(e.get("from_type"))
            && leadId.equals(String.valueOf(e.get("from_id")))
            && "ACCOUNT".equals(e.get("to_type"))
            && accountId.equals(String.valueOf(e.get("to_id")))
            && "CONVERTED_TO".equals(e.get("relation"))));
        assertTrue(edges.stream().anyMatch(e -> "ACCOUNT".equals(e.get("from_type"))
            && "OPPORTUNITY".equals(e.get("to_type"))
            && opportunityId.equals(String.valueOf(e.get("to_id")))
            && "QUOTED_TO".equals(e.get("relation"))));

        // Seed a receivable ledger row so the ACCOUNT bundle exposes ledger refs.
        UUID ledgerId = UUID.randomUUID();
        CrmTestDb.executeInTenant(tenantId,
            "INSERT INTO crm_receivable_ledger (id, tenant_id, account_id, entry_type, entry_date, "
                + "due_date, debit_amount, credit_amount, currency_code, source_type, description) "
                + "VALUES (?, ?, ?, 'ORDER_DELIVERED', CURRENT_DATE, CURRENT_DATE + 15, 1500000, 0, "
                + "'VND', 'SALES_ORDER', 'Hóa đơn thử')",
            ledgerId, tenantId, UUID.fromString(accountId));

        // Layer 4: entity bundle for the drawer (approvals + diffs + lineage + ledger refs)
        Map<String, Object> accountBundle = assertSingle(allPerms()
            .get("/api/v1/crm/audit/entities/ACCOUNT/" + accountId), "CRM_AUDIT_ENTITY_SUCCESS");
        assertEquals("ACCOUNT", accountBundle.get("entity_type"));
        assertEquals(accountId, String.valueOf(accountBundle.get("entity_id")));
        assertNotNull(accountBundle.get("approval_history"));
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> accountDiffs = (List<Map<String, Object>>) accountBundle.get("field_diffs");
        assertTrue(accountDiffs.stream().anyMatch(d -> "referrer_type".equals(d.get("field_name"))
            && "REFERRAL_CONVERT_COPY".equals(d.get("reason"))), accountDiffs.toString());
        @SuppressWarnings("unchecked")
        Map<String, Object> bundleLineage = (Map<String, Object>) accountBundle.get("lineage");
        assertNotNull(bundleLineage.get("nodes"));
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> ledgerRefs = (List<Map<String, Object>>) accountBundle.get("ledger_refs");
        assertEquals(1, ledgerRefs.size());
        assertEquals(ledgerId.toString(), String.valueOf(ledgerRefs.get(0).get("id")));
        assertEquals("ORDER_DELIVERED", ledgerRefs.get(0).get("entry_type"));
        assertEquals(0, decimal(ledgerRefs.get(0).get("debit_amount")).compareTo(
            new java.math.BigDecimal("1500000")));

        Map<String, Object> leadBundle = assertSingle(allPerms()
            .get("/api/v1/crm/audit/entities/LEAD/" + leadId), "CRM_AUDIT_ENTITY_SUCCESS");
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> leadBundleDiffs = (List<Map<String, Object>>) leadBundle.get("field_diffs");
        assertTrue(leadBundleDiffs.stream().anyMatch(d -> "name".equals(d.get("field_name"))
            && "LEAD_UPDATE".equals(d.get("reason"))));
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> leadBundleApprovals = (List<Map<String, Object>>) leadBundle.get("approval_history");
        assertTrue(leadBundleApprovals.isEmpty());
        assertTrue(((List<?>) leadBundle.get("ledger_refs")).isEmpty());

        // Unknown entity bundle still returns the standard envelope (no 500).
        Map<String, Object> unknown = assertSingle(allPerms()
            .get("/api/v1/crm/audit/entities/LEAD/" + UUID.randomUUID()),
            "CRM_AUDIT_ENTITY_SUCCESS");
        assertTrue(((List<?>) unknown.get("field_diffs")).isEmpty());
        assertTrue(((List<?>) unknown.get("approval_history")).isEmpty());
    }

    @Test
    @DisplayName("Audit export: CSV download, Auditor access, read-only role, validation and CRM_EXPORT_TOO_LARGE")
    void auditExportCsvRoleAccessValidationAndRowLimit() {
        Map<String, Object> lead = assertSingle(allPerms().body(map(
            "name", "Lead Export", "phone", "0908000002")).post("/api/v1/crm/leads"),
            "CRM_LEAD_CREATED");
        String leadId = String.valueOf(lead.get("id"));
        assertStatus(allPerms().body(map("name", "Lead Export 2"))
            .put("/api/v1/crm/leads/" + leadId), 200);

        UUID auditor = UUID.randomUUID();
        // Auditor (read-only) can export audit evidence.
        Map<String, Object> exported = assertSingle(asRole(auditor, "AUDITOR").body(map(
            "entity_type", "LEAD", "entity_id", leadId, "format", "csv"))
            .post("/api/v1/crm/audit/export"), "CRM_AUDIT_EXPORT_SUCCESS");
        String downloadUrl = String.valueOf(exported.get("download_url"));
        assertTrue(downloadUrl.startsWith("/api/v1/crm/audit/export/"), downloadUrl);
        assertEquals(1L, ((Number) exported.get("row_count")).longValue());
        assertEquals("CSV", exported.get("format"));
        assertNotNull(exported.get("generated_at"));

        Response download = asRole(auditor, "AUDITOR").accept("text/csv").get(downloadUrl);
        assertStatus(download, 200);
        assertTrue(download.contentType().startsWith("text/csv"), download.contentType());
        assertTrue(download.header("Content-Disposition").contains("attachment; filename=\"crm-audit-export-"));
        assertEquals("no-store", download.header("Cache-Control"));
        String csv = download.asString();
        String[] lines = csv.split("\n");
        assertEquals("layer,entity_type,entity_id,field_or_step,old_value,new_value,decision_or_reason,actor,timestamp",
            lines[0]);
        assertEquals(2, lines.length);
        assertTrue(lines[1].startsWith("FIELD_DIFF,LEAD," + leadId
            + ",name,Lead Export,Lead Export 2,LEAD_UPDATE,"), lines[1]);

        // Token is tenant-scoped: another tenant gets 404, unknown token gets 404.
        UUID tenantB = UUID.randomUUID();
        CrmTestDb.ensureTenant(tenantB);
        Response otherTenant = allPerms(tenantB, UUID.randomUUID()).accept("text/csv")
            .get(downloadUrl);
        assertStatus(otherTenant, 404);
        Response unknownToken = allPerms().accept("text/csv")
            .get("/api/v1/crm/audit/export/" + UUID.randomUUID());
        assertStatus(unknownToken, 404);

        // Validation: unsupported format, invalid date range, Sales Rep lacks audit permission.
        assertError(allPerms().body(map("format", "PDF")).post("/api/v1/crm/audit/export"), 400,
            "CRM_INVALID_ENUM");
        assertError(allPerms().body(map(
            "format", "CSV", "from", "2027-02-01", "to", "2027-01-01"))
            .post("/api/v1/crm/audit/export"), 400, "CRM_DATE_RANGE_INVALID");
        // Malformed JSON date is rejected by the REST layer with 400 (no 500).
        assertStatus(allPerms().body(map("format", "CSV", "from", "not-a-date"))
            .post("/api/v1/crm/audit/export"), 400);
        assertError(asRole(UUID.randomUUID(), "SALES_REP").body(map("format", "CSV"))
            .post("/api/v1/crm/audit/export"), 403, "IAM_PERMISSION_DENIED_FUNCTIONAL");
        // Auditor remains read-only on business data.
        assertError(asRole(auditor, "AUDITOR").body(map("name", "Auditor write"))
            .post("/api/v1/crm/leads"), 403, "IAM_PERMISSION_DENIED_FUNCTIONAL");

        // Generate more than crm.export.max-rows (=5 in test profile) audit rows -> 422, no silent truncation.
        PipelineFixture pipeline = createDefaultPipeline("EXP");
        String lead2 = idOf(assertStatus(allPerms().body(map(
            "name", "Lead Limit", "phone", "0908000003", "company_name", "Công ty Limit",
            "referrer_type", "EMPLOYEE", "referrer_employee_id", adminUserId.toString()))
            .post("/api/v1/crm/leads"), 200));
        assertStatus(allPerms().body(map("name", "Lead Limit 2"))
            .put("/api/v1/crm/leads/" + lead2), 200);
        assertStatus(allPerms().body(map(
            "mode", "CREATE_ACCOUNT", "create_opportunity", true,
            "contact", map("full_name", "Liên hệ Limit"),
            "opportunity", map("name", "Cơ hội Limit",
                "pipeline_id", pipeline.pipelineId(), "stage_id", pipeline.openStageId(),
                "expected_amount", 1000000, "probability", 20,
                "expected_close_date", LocalDate.now().plusDays(10).toString())))
            .post("/api/v1/crm/leads/" + lead2 + "/convert"), 200);

        Response tooLarge = allPerms().body(map("entity_type", "LEAD"))
            .post("/api/v1/crm/audit/export");
        assertError(tooLarge, 422, "CRM_EXPORT_TOO_LARGE");
        assertEquals(5, tooLarge.jsonPath().getInt("params.max_rows"));
        assertTrue(tooLarge.jsonPath().getLong("params.requested_rows") > 5,
            tooLarge.asString());
    }

    @Test
    @DisplayName("Audit query contract: filter/sort validation, unknown lineage and tenant isolation")
    void auditQueryContractValidationAndTenantIsolation() {
        Map<String, Object> lead = assertSingle(allPerms().body(map(
            "name", "Lead Query", "phone", "0908000004")).post("/api/v1/crm/leads"),
            "CRM_LEAD_CREATED");
        String leadId = String.valueOf(lead.get("id"));
        assertStatus(allPerms().body(map("name", "Lead Query 2"))
            .put("/api/v1/crm/leads/" + leadId), 200);
        String accountId = createAccount("Công ty Query", null);
        UUID sku = UUID.randomUUID();
        String quoteId = idOf(assertStatus(allPerms().body(map(
            "account_id", accountId,
            "lines", List.of(map("sku_id", sku.toString(), "qty", 1, "unit_price", 100000,
                "discount_pct", 0, "tax_rate", 0))))
            .post("/api/v1/crm/quotations"), 200));
        assertStatus(allPerms().body(map())
            .post("/api/v1/crm/quotations/" + quoteId + "/submit"), 200);

        // --- approvals filter/sort contract
        Map<String, Object> byActor = assertPaged(allPerms()
            .queryParam("changed_by", actorId.toString()).queryParam("sort", "created_at")
            .queryParam("direction", "asc").queryParam("size", 20)
            .get("/api/v1/crm/audit/approvals"), "CRM_AUDIT_APPROVAL_LIST_SUCCESS");
        assertEquals(1, ((Number) byActor.get("total_items")).intValue());
        assertEquals(20, ((Number) byActor.get("size")).intValue());
        assertEquals(0, ((Number) byActor.get("page")).intValue());
        assertEquals(1, ((Number) byActor.get("total_pages")).intValue());
        assertEquals(0, ((Number) assertPaged(allPerms().queryParam("q", "zzz-no-match")
            .get("/api/v1/crm/audit/approvals"), "CRM_AUDIT_APPROVAL_LIST_SUCCESS")
            .get("total_items")).intValue());
        assertEquals(1, ((Number) assertPaged(allPerms().queryParam("q", "AUTO_APPROVED")
            .get("/api/v1/crm/audit/approvals"), "CRM_AUDIT_APPROVAL_LIST_SUCCESS")
            .get("total_items")).intValue());
        assertEquals(0, ((Number) assertPaged(allPerms().queryParam("decision", "SUBMIT")
            .get("/api/v1/crm/audit/approvals"), "CRM_AUDIT_APPROVAL_LIST_SUCCESS")
            .get("total_items")).intValue());
        String today = LocalDate.now().toString();
        assertEquals(1, ((Number) assertPaged(allPerms()
            .queryParam("date_from", today).queryParam("date_to", today)
            .get("/api/v1/crm/audit/approvals"), "CRM_AUDIT_APPROVAL_LIST_SUCCESS")
            .get("total_items")).intValue());

        assertError(allPerms().queryParam("decision", "MAYBE")
            .get("/api/v1/crm/audit/approvals"), 400, "CRM_INVALID_ENUM");
        assertError(allPerms().queryParam("sort", "foo")
            .get("/api/v1/crm/audit/approvals"), 400, "CRM_UNSUPPORTED_SORT");
        assertError(allPerms().queryParam("direction", "up")
            .get("/api/v1/crm/audit/approvals"), 400, "CRM_INVALID_ENUM");
        assertError(allPerms().queryParam("date_from", "not-a-date")
            .get("/api/v1/crm/audit/approvals"), 400, "CRM_VALIDATION_FAILED");
        assertError(allPerms().queryParam("date_from", "2027-02-01").queryParam("date_to", "2027-01-01")
            .get("/api/v1/crm/audit/approvals"), 400, "CRM_DATE_RANGE_INVALID");
        assertError(allPerms().queryParam("entity_id", "bad-uuid")
            .get("/api/v1/crm/audit/approvals"), 400, "CRM_VALIDATION_FAILED");
        assertError(allPerms().queryParam("size", 33)
            .get("/api/v1/crm/audit/approvals"), 400, "CRM_INVALID_PAGE_SIZE");
        assertError(allPerms().queryParam("page", -1)
            .get("/api/v1/crm/audit/approvals"), 400, "CRM_VALIDATION_FAILED");

        // --- field-diffs filter/sort contract
        Map<String, Object> diffByQuery = assertPaged(allPerms()
            .queryParam("entity_type", "LEAD").queryParam("entity_id", leadId)
            .queryParam("changed_by", actorId.toString()).queryParam("q", "LEAD_UPDATE")
            .queryParam("sort", "changed_at").queryParam("direction", "desc")
            .get("/api/v1/crm/audit/field-diffs"), "CRM_AUDIT_FIELD_DIFF_LIST_SUCCESS");
        assertEquals(1, ((Number) diffByQuery.get("total_items")).intValue());
        assertEquals(0, ((Number) assertPaged(allPerms()
            .queryParam("entity_id", leadId).queryParam("field_name", "phone")
            .get("/api/v1/crm/audit/field-diffs"), "CRM_AUDIT_FIELD_DIFF_LIST_SUCCESS")
            .get("total_items")).intValue());
        assertError(allPerms().queryParam("sort", "foo")
            .get("/api/v1/crm/audit/field-diffs"), 400, "CRM_UNSUPPORTED_SORT");
        assertError(allPerms().queryParam("size", 33)
            .get("/api/v1/crm/audit/field-diffs"), 400, "CRM_INVALID_PAGE_SIZE");
        assertError(allPerms().queryParam("date_from", "2027-02-01").queryParam("date_to", "2027-01-01")
            .get("/api/v1/crm/audit/field-diffs"), 400, "CRM_DATE_RANGE_INVALID");

        // --- lineage validation and unknown nodes
        assertError(allPerms().get("/api/v1/crm/audit/lineage"), 400, "CRM_VALIDATION_FAILED");
        assertError(allPerms().queryParam("entity_type", "LEAD").queryParam("entity_id", "bad")
            .get("/api/v1/crm/audit/lineage"), 400, "CRM_VALIDATION_FAILED");
        Map<String, Object> unknown = assertSingle(allPerms()
            .queryParam("entity_type", "LEAD").queryParam("entity_id", UUID.randomUUID().toString())
            .get("/api/v1/crm/audit/lineage"), "CRM_AUDIT_LINEAGE_SUCCESS");
        assertEquals(1, ((List<?>) unknown.get("nodes")).size());
        assertTrue(((List<?>) unknown.get("edges")).isEmpty());

        // --- role guards
        assertError(asRole(UUID.randomUUID(), "SALES_REP").get("/api/v1/crm/audit/approvals"),
            403, "IAM_PERMISSION_DENIED_FUNCTIONAL");
        assertError(api(tenantId, UUID.randomUUID(), "", "").get("/api/v1/crm/audit/field-diffs"),
            403, "IAM_PERMISSION_DENIED_FUNCTIONAL");
        long allDiffs = ((Number) assertPaged(allPerms().get("/api/v1/crm/audit/field-diffs"),
            "CRM_AUDIT_FIELD_DIFF_LIST_SUCCESS").get("total_items")).longValue();
        assertTrue(allDiffs > 0);
        // IR-01: a TEAM-scoped manager with no matching team sees none of the tenant diffs.
        assertEquals(0, ((Number) assertPaged(asRole(UUID.randomUUID(), "SALES_MANAGER")
            .get("/api/v1/crm/audit/field-diffs"), "CRM_AUDIT_FIELD_DIFF_LIST_SUCCESS")
            .get("total_items")).longValue());
        // A BRANCH_MANAGER projected to the lead's branch still sees the in-branch lead.
        assertStatus(asRole(UUID.randomUUID(), "BRANCH_MANAGER", branchId)
            .queryParam("entity_type", "LEAD").queryParam("entity_id", leadId)
            .get("/api/v1/crm/audit/lineage"), 200);
        assertStatus(asRole(UUID.randomUUID(), "AUDITOR")
            .queryParam("entity_type", "LEAD").queryParam("entity_id", leadId)
            .get("/api/v1/crm/audit/lineage"), 200);

        // --- tenant isolation: tenant B sees zero rows / no cross-tenant data
        UUID tenantB = UUID.randomUUID();
        CrmTestDb.ensureTenant(tenantB);
        UUID actorB = UUID.randomUUID();
        Map<String, Object> bApprovals = assertPaged(allPerms(tenantB, actorB)
            .get("/api/v1/crm/audit/approvals"), "CRM_AUDIT_APPROVAL_LIST_SUCCESS");
        assertEquals(0, ((Number) bApprovals.get("total_items")).intValue());
        Map<String, Object> bDiffs = assertPaged(allPerms(tenantB, actorB)
            .get("/api/v1/crm/audit/field-diffs"), "CRM_AUDIT_FIELD_DIFF_LIST_SUCCESS");
        assertEquals(0, ((Number) bDiffs.get("total_items")).intValue());
        Map<String, Object> bLineage = assertSingle(allPerms(tenantB, actorB)
            .queryParam("entity_type", "LEAD").queryParam("entity_id", leadId)
            .get("/api/v1/crm/audit/lineage"), "CRM_AUDIT_LINEAGE_SUCCESS");
        assertTrue(((List<?>) bLineage.get("edges")).isEmpty());
        @SuppressWarnings("unchecked")
        Map<String, Object> bNode = ((List<Map<String, Object>>) bLineage.get("nodes")).get(0);
        assertNull(bNode.get("code"));
        assertNull(bNode.get("name"));
        Map<String, Object> bBundle = assertSingle(allPerms(tenantB, actorB)
            .get("/api/v1/crm/audit/entities/LEAD/" + leadId), "CRM_AUDIT_ENTITY_SUCCESS");
        assertTrue(((List<?>) bBundle.get("approval_history")).isEmpty());
        assertTrue(((List<?>) bBundle.get("field_diffs")).isEmpty());
        assertTrue(((List<?>) bBundle.get("ledger_refs")).isEmpty());
    }

    @Test
    @DisplayName("IR-01: approvals/field-diffs/lineage/entity bundle enforce OWN/TEAM/BRANCH scope; ALL unchanged")
    @SuppressWarnings("unchecked")
    void auditScopeEnforcedForScopedRoles() {
        UUID branch2 = UUID.randomUUID();
        UUID dept2 = UUID.randomUUID();
        CrmTestDirectoryStub.addBranch(branch2, "HCM", "Chi nhánh Hồ Chí Minh", false);
        UUID repUser = UUID.randomUUID();
        UUID repEmp = UUID.randomUUID();
        UUID otherRepUser = UUID.randomUUID();
        UUID otherRepEmp = UUID.randomUUID();
        UUID teamMgrUser = UUID.randomUUID();
        UUID teamMgrEmp = UUID.randomUUID();
        UUID branchMgrUser = UUID.randomUUID();
        UUID branchMgrEmp = UUID.randomUUID();
        UUID arUser = UUID.randomUUID();
        UUID arEmp = UUID.randomUUID();
        UUID arAllUser = UUID.randomUUID();
        UUID arAllEmp = UUID.randomUUID();
        UUID cfoUser = UUID.randomUUID();
        UUID cfoEmp = UUID.randomUUID();
        UUID auditorUser = UUID.randomUUID();
        CrmTestDirectoryStub.addEmployee(repEmp, repUser, "NV101", "Sales Rep A", "ACTIVE", null,
            branchId, departmentId, teamMgrEmp);
        CrmTestDirectoryStub.addEmployee(otherRepEmp, otherRepUser, "NV102", "Sales Rep HCM",
            "ACTIVE", null, branch2, dept2, null);
        CrmTestDirectoryStub.addEmployee(teamMgrEmp, teamMgrUser, "MGR101", "Team Manager",
            "ACTIVE", null, branchId, departmentId, null);
        CrmTestDirectoryStub.addEmployee(branchMgrEmp, branchMgrUser, "BM101", "Branch Manager",
            "ACTIVE", null, branchId, departmentId, null);
        CrmTestDirectoryStub.addEmployee(arEmp, arUser, "AR101", "AR Accountant", "ACTIVE", null,
            branchId, departmentId, null);
        CrmTestDirectoryStub.addEmployee(arAllEmp, arAllUser, "AR102", "AR Accountant All",
            "ACTIVE", null, null, departmentId, null);
        CrmTestDirectoryStub.addEmployee(cfoEmp, cfoUser, "CFO101", "CFO", "ACTIVE", null,
            branchId, departmentId, null);

        // In-scope (branch1/team) and out-of-scope (branch2) leads, both updated -> field diffs.
        String inLeadId = idOf(assertStatus(asRole(repUser, "SALES_REP", branchId).body(map(
            "name", "Lead trong team", "phone", "0908170001")).post("/api/v1/crm/leads"), 200));
        assertStatus(asRole(repUser, "SALES_REP", branchId).body(map("name", "Lead trong team 2"))
            .put("/api/v1/crm/leads/" + inLeadId), 200);
        String outLeadId = idOf(assertStatus(asRole(otherRepUser, "SALES_REP", branch2).body(map(
            "name", "Lead HCM", "phone", "0908170002")).post("/api/v1/crm/leads"), 200));
        assertStatus(asRole(otherRepUser, "SALES_REP", branch2).body(map("name", "Lead HCM 2"))
            .put("/api/v1/crm/leads/" + outLeadId), 200);

        // Convert both leads -> in/out scope accounts, contacts, opportunities and lineage.
        PipelineFixture pipeline = createDefaultPipeline("SCOPE");
        Map<String, Object> inConverted = assertSingle(asRole(repUser, "SALES_REP", branchId)
            .body(map("mode", "CREATE_ACCOUNT", "create_opportunity", true,
                "contact", map("full_name", "Liên hệ trong team"),
                "opportunity", map("name", "Cơ hội trong team",
                    "pipeline_id", pipeline.pipelineId(), "stage_id", pipeline.openStageId(),
                    "expected_amount", 1000000, "probability", 20,
                    "expected_close_date", LocalDate.now().plusDays(10).toString())))
            .post("/api/v1/crm/leads/" + inLeadId + "/convert"), "CRM_LEAD_CONVERTED");
        String inAccountId = String.valueOf(inConverted.get("account_id"));
        String inContactId = String.valueOf(inConverted.get("contact_id"));
        String inOppId = String.valueOf(inConverted.get("opportunity_id"));
        Map<String, Object> outConverted = assertSingle(asRole(otherRepUser, "SALES_REP", branch2)
            .body(map("mode", "CREATE_ACCOUNT", "create_opportunity", true,
                "contact", map("full_name", "Liên hệ HCM"),
                "opportunity", map("name", "Cơ hội HCM",
                    "pipeline_id", pipeline.pipelineId(), "stage_id", pipeline.openStageId(),
                    "expected_amount", 2000000, "probability", 20,
                    "expected_close_date", LocalDate.now().plusDays(10).toString())))
            .post("/api/v1/crm/leads/" + outLeadId + "/convert"), "CRM_LEAD_CONVERTED");
        String outAccountId = String.valueOf(outConverted.get("account_id"));
        String outOppId = String.valueOf(outConverted.get("opportunity_id"));

        // Cross-scope lineage edge (in-scope lead -> out-of-scope account) must be hidden.
        CrmTestDb.executeInTenant(tenantId,
            "INSERT INTO crm_lineage_edges (id, tenant_id, from_type, from_id, to_type, to_id, "
                + "relation, created_by) VALUES (?, ?, 'LEAD', ?, 'ACCOUNT', ?, 'QUOTED_TO', ?)",
            UUID.randomUUID(), tenantId, UUID.fromString(inLeadId),
            UUID.fromString(outAccountId), repUser);

        // Quotations (approval history + QUOTATION/QUOTATION_VERSION diffs) in/out of scope.
        UUID sku = UUID.randomUUID();
        Map<String, Object> inQuote = assertSingle(asRole(repUser, "SALES_REP", branchId).body(map(
            "account_id", inAccountId,
            "lines", List.of(map("sku_id", sku.toString(), "qty", 1, "unit_price", 100000,
                "discount_pct", 0, "tax_rate", 0))))
            .post("/api/v1/crm/quotations"), "CRM_QUOTATION_CREATED");
        String inQuoteId = String.valueOf(inQuote.get("id"));
        String inVersionId = String.valueOf(inQuote.get("current_version_id"));
        assertStatus(asRole(repUser, "SALES_REP", branchId).body(map())
            .post("/api/v1/crm/quotations/" + inQuoteId + "/submit"), 200);
        Map<String, Object> outQuote = assertSingle(asRole(otherRepUser, "SALES_REP", branch2)
            .body(map("account_id", outAccountId,
                "lines", List.of(map("sku_id", sku.toString(), "qty", 1, "unit_price", 100000,
                    "discount_pct", 0, "tax_rate", 0))))
            .post("/api/v1/crm/quotations"), "CRM_QUOTATION_CREATED");
        String outQuoteId = String.valueOf(outQuote.get("id"));
        String outVersionId = String.valueOf(outQuote.get("current_version_id"));
        assertStatus(asRole(otherRepUser, "SALES_REP", branch2).body(map())
            .post("/api/v1/crm/quotations/" + outQuoteId + "/submit"), 200);

        // Tickets assigned in/out of scope (TICKET resolves via assignee/branch).
        Map<String, Object> inTicket = assertSingle(asRole(repUser, "SALES_REP", branchId).body(map(
            "account_id", inAccountId, "subject", "Ticket trong team", "priority", "MEDIUM",
            "assignee_employee_id", repEmp.toString())).post("/api/v1/crm/tickets"),
            "CRM_TICKET_CREATED");
        String inTicketId = String.valueOf(inTicket.get("id"));
        Map<String, Object> outTicket = assertSingle(asRole(otherRepUser, "SALES_REP", branch2)
            .body(map("account_id", outAccountId, "subject", "Ticket HCM", "priority", "MEDIUM",
                "assignee_employee_id", otherRepEmp.toString())).post("/api/v1/crm/tickets"),
            "CRM_TICKET_CREATED");
        String outTicketId = String.valueOf(outTicket.get("id"));

        java.util.Set<String> outIds = java.util.Set.of(outLeadId, outAccountId, outQuoteId,
            outVersionId, outTicketId, outOppId);

        // --- SALES_MANAGER (TEAM): only in-scope team rows
        Map<String, Object> mgrApprovals = assertPaged(asRole(teamMgrUser, "SALES_MANAGER",
            branchId).get("/api/v1/crm/audit/approvals"), "CRM_AUDIT_APPROVAL_LIST_SUCCESS");
        assertEquals(1, ((Number) mgrApprovals.get("total_items")).intValue());
        assertEquals(inQuoteId, String.valueOf(itemsOf(mgrApprovals, "items").get(0).get("entity_id")));
        assertEquals(0, totalItems(asRole(teamMgrUser, "SALES_MANAGER", branchId)
            .queryParam("entity_type", "QUOTATION").queryParam("entity_id", outQuoteId)
            .get("/api/v1/crm/audit/approvals"), "CRM_AUDIT_APPROVAL_LIST_SUCCESS"));
        assertEquals(1, totalItems(asRole(teamMgrUser, "SALES_MANAGER", branchId)
            .queryParam("entity_type", "LEAD").queryParam("entity_id", inLeadId)
            .queryParam("field_name", "name").get("/api/v1/crm/audit/field-diffs"),
            "CRM_AUDIT_FIELD_DIFF_LIST_SUCCESS"));
        assertEquals(0, totalItems(asRole(teamMgrUser, "SALES_MANAGER", branchId)
            .queryParam("entity_type", "LEAD").queryParam("entity_id", outLeadId)
            .queryParam("field_name", "name").get("/api/v1/crm/audit/field-diffs"),
            "CRM_AUDIT_FIELD_DIFF_LIST_SUCCESS"));
        assertEquals(1, totalItems(asRole(teamMgrUser, "SALES_MANAGER", branchId)
            .queryParam("entity_type", "QUOTATION_VERSION").queryParam("entity_id", inVersionId)
            .get("/api/v1/crm/audit/field-diffs"), "CRM_AUDIT_FIELD_DIFF_LIST_SUCCESS"));
        assertEquals(0, totalItems(asRole(teamMgrUser, "SALES_MANAGER", branchId)
            .queryParam("entity_type", "QUOTATION_VERSION").queryParam("entity_id", outVersionId)
            .get("/api/v1/crm/audit/field-diffs"), "CRM_AUDIT_FIELD_DIFF_LIST_SUCCESS"));
        assertEquals(1, totalItems(asRole(teamMgrUser, "SALES_MANAGER", branchId)
            .queryParam("entity_type", "TICKET").queryParam("entity_id", inTicketId)
            .get("/api/v1/crm/audit/field-diffs"), "CRM_AUDIT_FIELD_DIFF_LIST_SUCCESS"));
        assertEquals(0, totalItems(asRole(teamMgrUser, "SALES_MANAGER", branchId)
            .queryParam("entity_type", "TICKET").queryParam("entity_id", outTicketId)
            .get("/api/v1/crm/audit/field-diffs"), "CRM_AUDIT_FIELD_DIFF_LIST_SUCCESS"));
        Map<String, Object> mgrDiffs = assertPaged(asRole(teamMgrUser, "SALES_MANAGER", branchId)
            .get("/api/v1/crm/audit/field-diffs"), "CRM_AUDIT_FIELD_DIFF_LIST_SUCCESS");
        List<Map<String, Object>> mgrDiffItems = itemsOf(mgrDiffs, "items");
        assertTrue(mgrDiffItems.stream().noneMatch(d -> outIds.contains(
            String.valueOf(d.get("entity_id")))), "TEAM diffs leaked out-of-scope rows: " + mgrDiffItems);
        assertTrue(mgrDiffItems.stream().anyMatch(d -> inLeadId.equals(String.valueOf(d.get("entity_id")))));

        Map<String, Object> mgrLineage = assertSingle(asRole(teamMgrUser, "SALES_MANAGER", branchId)
            .queryParam("entity_type", "LEAD").queryParam("entity_id", inLeadId)
            .get("/api/v1/crm/audit/lineage"), "CRM_AUDIT_LINEAGE_SUCCESS");
        List<Map<String, Object>> mgrNodes = itemsOf(mgrLineage, "nodes");
        List<Map<String, Object>> mgrEdges = itemsOf(mgrLineage, "edges");
        assertTrue(mgrNodes.stream().anyMatch(n -> "LEAD".equals(n.get("type"))
            && inLeadId.equals(String.valueOf(n.get("id")))));
        assertTrue(mgrNodes.stream().anyMatch(n -> "ACCOUNT".equals(n.get("type"))
            && inAccountId.equals(String.valueOf(n.get("id")))));
        assertTrue(mgrNodes.stream().anyMatch(n -> "CONTACT".equals(n.get("type"))
            && inContactId.equals(String.valueOf(n.get("id")))));
        assertTrue(mgrNodes.stream().anyMatch(n -> "OPPORTUNITY".equals(n.get("type"))
            && inOppId.equals(String.valueOf(n.get("id")))));
        assertTrue(mgrNodes.stream().noneMatch(n -> outAccountId.equals(String.valueOf(n.get("id")))
            || outLeadId.equals(String.valueOf(n.get("id")))), mgrNodes.toString());
        assertTrue(mgrEdges.stream().noneMatch(e -> outAccountId.equals(String.valueOf(e.get("to_id")))
            || outAccountId.equals(String.valueOf(e.get("from_id")))), mgrEdges.toString());
        assertError(asRole(teamMgrUser, "SALES_MANAGER", branchId)
            .queryParam("entity_type", "LEAD").queryParam("entity_id", outLeadId)
            .get("/api/v1/crm/audit/lineage"), 404, "CRM_ENTITY_NOT_FOUND");
        assertError(asRole(teamMgrUser, "SALES_MANAGER", branchId)
            .queryParam("entity_type", "LEAD").queryParam("entity_id", UUID.randomUUID().toString())
            .get("/api/v1/crm/audit/lineage"), 404, "CRM_ENTITY_NOT_FOUND");

        Map<String, Object> mgrBundle = assertSingle(asRole(teamMgrUser, "SALES_MANAGER", branchId)
            .get("/api/v1/crm/audit/entities/LEAD/" + inLeadId), "CRM_AUDIT_ENTITY_SUCCESS");
        assertTrue(itemsOf(mgrBundle, "field_diffs").stream().anyMatch(d ->
            "name".equals(d.get("field_name"))));
        assertTrue(itemsOf((Map<String, Object>) mgrBundle.get("lineage"), "nodes").stream()
            .noneMatch(n -> outAccountId.equals(String.valueOf(n.get("id")))));
        assertError(asRole(teamMgrUser, "SALES_MANAGER", branchId)
            .get("/api/v1/crm/audit/entities/LEAD/" + outLeadId), 404, "CRM_ENTITY_NOT_FOUND");
        assertError(asRole(teamMgrUser, "SALES_MANAGER", branchId)
            .get("/api/v1/crm/audit/entities/LEAD/" + UUID.randomUUID()), 404,
            "CRM_ENTITY_NOT_FOUND");

        // --- BRANCH_MANAGER and AR_ACCOUNTANT (BRANCH projected): branch1 only
        assertBranchScopedAudit(branchMgrUser, "BRANCH_MANAGER", inQuoteId, outQuoteId,
            inLeadId, outLeadId);
        assertBranchScopedAudit(arUser, "AR_ACCOUNTANT", inQuoteId, outQuoteId, inLeadId,
            outLeadId);

        // AR_ACCOUNTANT without a branch restriction resolves ALL (existing design).
        assertEquals(1, totalItems(asRole(arAllUser, "AR_ACCOUNTANT")
            .queryParam("entity_type", "QUOTATION").queryParam("entity_id", outQuoteId)
            .get("/api/v1/crm/audit/approvals"), "CRM_AUDIT_APPROVAL_LIST_SUCCESS"));
        assertStatus(asRole(arAllUser, "AR_ACCOUNTANT")
            .queryParam("entity_type", "LEAD").queryParam("entity_id", outLeadId)
            .get("/api/v1/crm/audit/lineage"), 200);
        assertStatus(asRole(arAllUser, "AR_ACCOUNTANT")
            .get("/api/v1/crm/audit/entities/LEAD/" + outLeadId), 200);

        // --- SALES_REP (OWN, when audit permission is granted): only own records
        assertEquals(1, totalItems(ownRep(repUser).get("/api/v1/crm/audit/approvals"),
            "CRM_AUDIT_APPROVAL_LIST_SUCCESS"));
        assertEquals(1, totalItems(ownRep(repUser).queryParam("entity_type", "LEAD")
            .queryParam("entity_id", inLeadId).queryParam("field_name", "name")
            .get("/api/v1/crm/audit/field-diffs"), "CRM_AUDIT_FIELD_DIFF_LIST_SUCCESS"));
        assertEquals(0, totalItems(ownRep(repUser).queryParam("entity_type", "LEAD")
            .queryParam("entity_id", outLeadId).queryParam("field_name", "name")
            .get("/api/v1/crm/audit/field-diffs"), "CRM_AUDIT_FIELD_DIFF_LIST_SUCCESS"));
        assertEquals(1, totalItems(ownRep(repUser).queryParam("entity_type", "TICKET")
            .queryParam("entity_id", inTicketId).get("/api/v1/crm/audit/field-diffs"),
            "CRM_AUDIT_FIELD_DIFF_LIST_SUCCESS"));
        assertEquals(0, totalItems(ownRep(repUser).queryParam("entity_type", "TICKET")
            .queryParam("entity_id", outTicketId).get("/api/v1/crm/audit/field-diffs"),
            "CRM_AUDIT_FIELD_DIFF_LIST_SUCCESS"));
        assertStatus(ownRep(repUser).queryParam("entity_type", "LEAD")
            .queryParam("entity_id", inLeadId).get("/api/v1/crm/audit/lineage"), 200);
        assertError(ownRep(repUser).queryParam("entity_type", "LEAD")
            .queryParam("entity_id", outLeadId).get("/api/v1/crm/audit/lineage"), 404,
            "CRM_ENTITY_NOT_FOUND");
        assertError(ownRep(repUser).get("/api/v1/crm/audit/entities/LEAD/" + outLeadId), 404,
            "CRM_ENTITY_NOT_FOUND");
        assertStatus(ownRep(repUser).get("/api/v1/crm/audit/entities/LEAD/" + inLeadId), 200);

        // --- ALL roles (AUDITOR, CFO, platform/admin) keep full tenant visibility
        assertEquals(2, totalItems(asRole(auditorUser, "AUDITOR")
            .get("/api/v1/crm/audit/approvals"), "CRM_AUDIT_APPROVAL_LIST_SUCCESS"));
        assertEquals(1, totalItems(asRole(auditorUser, "AUDITOR")
            .queryParam("entity_type", "QUOTATION").queryParam("entity_id", outQuoteId)
            .get("/api/v1/crm/audit/approvals"), "CRM_AUDIT_APPROVAL_LIST_SUCCESS"));
        assertEquals(1, totalItems(asRole(auditorUser, "AUDITOR")
            .queryParam("entity_type", "LEAD").queryParam("entity_id", outLeadId)
            .queryParam("field_name", "name").get("/api/v1/crm/audit/field-diffs"),
            "CRM_AUDIT_FIELD_DIFF_LIST_SUCCESS"));
        Map<String, Object> auditorLineage = assertSingle(asRole(auditorUser, "AUDITOR")
            .queryParam("entity_type", "LEAD").queryParam("entity_id", inLeadId)
            .get("/api/v1/crm/audit/lineage"), "CRM_AUDIT_LINEAGE_SUCCESS");
        assertTrue(itemsOf(auditorLineage, "nodes").stream().anyMatch(n ->
            "ACCOUNT".equals(n.get("type")) && outAccountId.equals(String.valueOf(n.get("id")))));
        assertTrue(itemsOf(auditorLineage, "edges").stream().anyMatch(e ->
            outAccountId.equals(String.valueOf(e.get("to_id")))));
        assertStatus(asRole(auditorUser, "AUDITOR").queryParam("entity_type", "LEAD")
            .queryParam("entity_id", outLeadId).get("/api/v1/crm/audit/lineage"), 200);
        assertStatus(asRole(auditorUser, "AUDITOR")
            .get("/api/v1/crm/audit/entities/LEAD/" + outLeadId), 200);
        assertStatus(asRole(auditorUser, "AUDITOR").queryParam("entity_type", "LEAD")
            .queryParam("entity_id", UUID.randomUUID().toString())
            .get("/api/v1/crm/audit/lineage"), 200);

        assertEquals(1, totalItems(asRole(cfoUser, "CFO").queryParam("entity_type", "QUOTATION")
            .queryParam("entity_id", outQuoteId).get("/api/v1/crm/audit/approvals"),
            "CRM_AUDIT_APPROVAL_LIST_SUCCESS"));
        assertStatus(asRole(cfoUser, "CFO").queryParam("entity_type", "LEAD")
            .queryParam("entity_id", outLeadId).get("/api/v1/crm/audit/lineage"), 200);
        assertStatus(asRole(cfoUser, "CFO")
            .get("/api/v1/crm/audit/entities/LEAD/" + outLeadId), 200);
        assertEquals(2, totalItems(allPerms().get("/api/v1/crm/audit/approvals"),
            "CRM_AUDIT_APPROVAL_LIST_SUCCESS"));
    }

    @Test
    @DisplayName("IR-01: audit export filters rows by scope and export token is bound to its issuing actor")
    void auditExportScopeAndActorBoundToken() {
        UUID branch2 = UUID.randomUUID();
        UUID dept2 = UUID.randomUUID();
        CrmTestDirectoryStub.addBranch(branch2, "HCM", "Chi nhánh Hồ Chí Minh", false);
        UUID repUser = UUID.randomUUID();
        UUID repEmp = UUID.randomUUID();
        UUID otherRepUser = UUID.randomUUID();
        UUID otherRepEmp = UUID.randomUUID();
        UUID teamMgrUser = UUID.randomUUID();
        UUID teamMgrEmp = UUID.randomUUID();
        UUID branchMgrUser = UUID.randomUUID();
        UUID branchMgrEmp = UUID.randomUUID();
        UUID arUser = UUID.randomUUID();
        UUID arEmp = UUID.randomUUID();
        UUID cfoUser = UUID.randomUUID();
        UUID cfoEmp = UUID.randomUUID();
        UUID auditorUser = UUID.randomUUID();
        CrmTestDirectoryStub.addEmployee(repEmp, repUser, "NV201", "Sales Rep Export", "ACTIVE",
            null, branchId, departmentId, teamMgrEmp);
        CrmTestDirectoryStub.addEmployee(otherRepEmp, otherRepUser, "NV202", "Sales Rep HCM",
            "ACTIVE", null, branch2, dept2, null);
        CrmTestDirectoryStub.addEmployee(teamMgrEmp, teamMgrUser, "MGR201", "Team Manager",
            "ACTIVE", null, branchId, departmentId, null);
        CrmTestDirectoryStub.addEmployee(branchMgrEmp, branchMgrUser, "BM201", "Branch Manager",
            "ACTIVE", null, branchId, departmentId, null);
        CrmTestDirectoryStub.addEmployee(arEmp, arUser, "AR201", "AR Accountant", "ACTIVE", null,
            branchId, departmentId, null);
        CrmTestDirectoryStub.addEmployee(cfoEmp, cfoUser, "CFO201", "CFO", "ACTIVE", null,
            branchId, departmentId, null);

        String leadA = idOf(assertStatus(asRole(repUser, "SALES_REP", branchId).body(map(
            "name", "Lead A trong team", "phone", "0908170101")).post("/api/v1/crm/leads"), 200));
        assertStatus(asRole(repUser, "SALES_REP", branchId).body(map("name", "Lead A trong team 2"))
            .put("/api/v1/crm/leads/" + leadA), 200);
        String leadB = idOf(assertStatus(asRole(repUser, "SALES_REP", branchId).body(map(
            "name", "Lead B trong team", "phone", "0908170102")).post("/api/v1/crm/leads"), 200));
        String leadC = idOf(assertStatus(asRole(otherRepUser, "SALES_REP", branch2).body(map(
            "name", "Lead C HCM", "phone", "0908170103")).post("/api/v1/crm/leads"), 200));
        assertStatus(asRole(otherRepUser, "SALES_REP", branch2).body(map("name", "Lead C HCM 2"))
            .put("/api/v1/crm/leads/" + leadC), 200);

        // In-scope edge A->B and mixed edge C->A (C is out of branch1 scope).
        CrmTestDb.executeInTenant(tenantId,
            "INSERT INTO crm_lineage_edges (id, tenant_id, from_type, from_id, to_type, to_id, "
                + "relation, created_by) VALUES (?, ?, 'LEAD', ?, 'LEAD', ?, 'CONVERTED_TO', ?)",
            UUID.randomUUID(), tenantId, UUID.fromString(leadA), UUID.fromString(leadB), repUser);
        CrmTestDb.executeInTenant(tenantId,
            "INSERT INTO crm_lineage_edges (id, tenant_id, from_type, from_id, to_type, to_id, "
                + "relation, created_by) VALUES (?, ?, 'LEAD', ?, 'LEAD', ?, 'CONVERTED_TO', ?)",
            UUID.randomUUID(), tenantId, UUID.fromString(leadC), UUID.fromString(leadA),
            otherRepUser);

        // ALL (Auditor): 2 field diffs + 2 lineage rows = 4 rows (cap is 5 in test profile).
        Map<String, Object> auditorExport = assertSingle(asRole(auditorUser, "AUDITOR").body(map(
            "format", "CSV")).post("/api/v1/crm/audit/export"), "CRM_AUDIT_EXPORT_SUCCESS");
        assertEquals(4L, ((Number) auditorExport.get("row_count")).longValue());
        String auditorUrl = String.valueOf(auditorExport.get("download_url"));
        Response auditorCsv = asRole(auditorUser, "AUDITOR").accept("text/csv").get(auditorUrl);
        assertStatus(auditorCsv, 200);
        String auditorContent = auditorCsv.asString();
        assertTrue(auditorContent.contains("FIELD_DIFF,LEAD," + leadA), auditorContent);
        assertTrue(auditorContent.contains("FIELD_DIFF,LEAD," + leadC), auditorContent);
        assertTrue(auditorContent.contains("LINEAGE,LEAD," + leadA), auditorContent);
        assertTrue(auditorContent.contains("LINEAGE,LEAD," + leadC), auditorContent);

        // Token is actor-bound: another user in the same tenant cannot download it.
        assertError(allPerms().accept("text/csv").get(auditorUrl), 404, "CRM_EXPORT_NOT_FOUND");
        assertError(asRole(cfoUser, "CFO").accept("text/csv").get(auditorUrl), 404,
            "CRM_EXPORT_NOT_FOUND");
        UUID tenantB = UUID.randomUUID();
        CrmTestDb.ensureTenant(tenantB);
        assertStatus(allPerms(tenantB, UUID.randomUUID()).accept("text/csv").get(auditorUrl), 404);
        assertStatus(asRole(auditorUser, "AUDITOR").accept("text/csv").get(auditorUrl), 200);

        // TEAM manager: only lead A diff + in-scope edge A->B; lead C and C->A are dropped.
        Map<String, Object> mgrExport = assertSingle(asRole(teamMgrUser, "SALES_MANAGER", branchId)
            .body(map("format", "CSV")).post("/api/v1/crm/audit/export"),
            "CRM_AUDIT_EXPORT_SUCCESS");
        assertEquals(2L, ((Number) mgrExport.get("row_count")).longValue());
        String mgrUrl = String.valueOf(mgrExport.get("download_url"));
        Response mgrCsv = asRole(teamMgrUser, "SALES_MANAGER", branchId).accept("text/csv")
            .get(mgrUrl);
        assertStatus(mgrCsv, 200);
        String mgrContent = mgrCsv.asString();
        assertEquals(3, mgrContent.split("\n").length, mgrContent);
        assertTrue(mgrContent.contains("FIELD_DIFF,LEAD," + leadA), mgrContent);
        assertTrue(mgrContent.contains("LINEAGE,LEAD," + leadA + ",LEAD->LEAD"), mgrContent);
        assertTrue(!mgrContent.contains(leadC), "TEAM export must not contain out-of-scope lead: "
            + mgrContent);
        // Another user (even in the same tenant/scope) cannot download the manager's token.
        assertError(asRole(branchMgrUser, "BRANCH_MANAGER", branchId).accept("text/csv")
            .get(mgrUrl), 404, "CRM_EXPORT_NOT_FOUND");
        assertError(allPerms().accept("text/csv").get(mgrUrl), 404, "CRM_EXPORT_NOT_FOUND");

        // Filter for an out-of-scope entity yields 0 rows (header-only CSV, no leak).
        Map<String, Object> filtered = assertSingle(asRole(teamMgrUser, "SALES_MANAGER", branchId)
            .body(map("entity_type", "LEAD", "entity_id", leadC, "format", "CSV"))
            .post("/api/v1/crm/audit/export"), "CRM_AUDIT_EXPORT_SUCCESS");
        assertEquals(0L, ((Number) filtered.get("row_count")).longValue());
        Response filteredCsv = asRole(teamMgrUser, "SALES_MANAGER", branchId).accept("text/csv")
            .get(String.valueOf(filtered.get("download_url")));
        assertStatus(filteredCsv, 200);
        assertEquals(1, filteredCsv.asString().split("\n").length, filteredCsv.asString());
        assertTrue(!filteredCsv.asString().contains(leadC));

        // BRANCH_MANAGER and AR_ACCOUNTANT (BRANCH) see the same 2 in-branch rows.
        Map<String, Object> branchExport = assertSingle(asRole(branchMgrUser, "BRANCH_MANAGER",
            branchId).body(map("format", "CSV")).post("/api/v1/crm/audit/export"),
            "CRM_AUDIT_EXPORT_SUCCESS");
        assertEquals(2L, ((Number) branchExport.get("row_count")).longValue());
        Map<String, Object> arExport = assertSingle(asRole(arUser, "AR_ACCOUNTANT", branchId)
            .body(map("format", "CSV")).post("/api/v1/crm/audit/export"),
            "CRM_AUDIT_EXPORT_SUCCESS");
        assertEquals(2L, ((Number) arExport.get("row_count")).longValue());
        // SALES_REP (OWN, with audit permission) sees only its own lead diff + in-scope edge.
        Map<String, Object> ownExport = assertSingle(api(tenantId, repUser, allPermissions(),
            "SALES_REP").body(map("format", "CSV")).post("/api/v1/crm/audit/export"),
            "CRM_AUDIT_EXPORT_SUCCESS");
        assertEquals(2L, ((Number) ownExport.get("row_count")).longValue());
        // CFO (ALL) sees all 4 rows.
        Map<String, Object> cfoExport = assertSingle(asRole(cfoUser, "CFO").body(map("format", "CSV"))
            .post("/api/v1/crm/audit/export"), "CRM_AUDIT_EXPORT_SUCCESS");
        assertEquals(4L, ((Number) cfoExport.get("row_count")).longValue());
    }

    private static long totalItems(Response response, String code) {
        return ((Number) assertPaged(response, code).get("total_items")).longValue();
    }

    private RequestSpecification ownRep(UUID user) {
        return api(tenantId, user, allPermissions(), "SALES_REP");
    }

    private void assertBranchScopedAudit(UUID user, String roleCode, String inQuoteId,
                                         String outQuoteId, String inLeadId, String outLeadId) {
        assertEquals(1, totalItems(asRole(user, roleCode, branchId)
            .queryParam("entity_type", "QUOTATION").queryParam("entity_id", inQuoteId)
            .get("/api/v1/crm/audit/approvals"), "CRM_AUDIT_APPROVAL_LIST_SUCCESS"));
        assertEquals(0, totalItems(asRole(user, roleCode, branchId)
            .queryParam("entity_type", "QUOTATION").queryParam("entity_id", outQuoteId)
            .get("/api/v1/crm/audit/approvals"), "CRM_AUDIT_APPROVAL_LIST_SUCCESS"));
        assertEquals(1, totalItems(asRole(user, roleCode, branchId)
            .queryParam("entity_type", "LEAD").queryParam("entity_id", inLeadId)
            .queryParam("field_name", "name").get("/api/v1/crm/audit/field-diffs"),
            "CRM_AUDIT_FIELD_DIFF_LIST_SUCCESS"));
        assertEquals(0, totalItems(asRole(user, roleCode, branchId)
            .queryParam("entity_type", "LEAD").queryParam("entity_id", outLeadId)
            .queryParam("field_name", "name").get("/api/v1/crm/audit/field-diffs"),
            "CRM_AUDIT_FIELD_DIFF_LIST_SUCCESS"));
        assertStatus(asRole(user, roleCode, branchId).queryParam("entity_type", "LEAD")
            .queryParam("entity_id", inLeadId).get("/api/v1/crm/audit/lineage"), 200);
        assertError(asRole(user, roleCode, branchId).queryParam("entity_type", "LEAD")
            .queryParam("entity_id", outLeadId).get("/api/v1/crm/audit/lineage"), 404,
            "CRM_ENTITY_NOT_FOUND");
        assertStatus(asRole(user, roleCode, branchId)
            .get("/api/v1/crm/audit/entities/LEAD/" + inLeadId), 200);
        assertError(asRole(user, roleCode, branchId)
            .get("/api/v1/crm/audit/entities/LEAD/" + outLeadId), 404, "CRM_ENTITY_NOT_FOUND");
    }

    @SuppressWarnings("unchecked")
    private static List<Map<String, Object>> itemsOf(Map<String, Object> container, String key) {
        return (List<Map<String, Object>>) container.get(key);
    }
}
