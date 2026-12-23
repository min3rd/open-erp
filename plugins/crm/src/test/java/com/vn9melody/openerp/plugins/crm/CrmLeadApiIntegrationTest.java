package com.vn9melody.openerp.plugins.crm;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vn9melody.openerp.plugins.crm.support.CrmApiTestBase;
import com.vn9melody.openerp.plugins.crm.support.CrmTestEnv;
import com.vn9melody.openerp.plugins.crm.support.CrmTestDb;
import com.vn9melody.openerp.plugins.crm.support.CrmTestDirectoryStub;
import com.vn9melody.openerp.plugins.crm.support.CrmTestModuleEventPublisher;
import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.response.Response;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * TASK-808 — Leads API integration tests on real PostgreSQL 16 + Redis
 * (dedicated DB {@code openerp_test_s14_808}, Redis index {@code /8}):
 * CRUD/normalisation, duplicate WARN/BLOCK, referral matrix + data scope +
 * EC-13 fallback, routing/SLA, 3-in-1 conversion + copy/keep referrer,
 * idempotent import and list contract.
 */
@QuarkusTest
@QuarkusTestResource(value = CrmTestEnv.class, restrictToAnnotatedClass = true)
class CrmLeadApiIntegrationTest extends CrmApiTestBase {

    @Test
    @DisplayName("CRUD + normalisation + audit diff + soft archive persisted on PostgreSQL")
    void crudNormalisationAuditAndArchive() {
        Response created = allPerms().body(map(
            "name", "Nguyễn Văn An",
            "company_name", "Công ty An Phát",
            "phone", "0901 234 567",
            "email", "AN@Example.com",
            "tax_code", "0312 345 678-01",
            "source_code", "WEBSITE",
            "industry_code", "RETAIL",
            "custom_fields_data", map("segment", "SME"),
            "form_version", "1")).post("/api/v1/crm/leads");
        Map<String, Object> lead = assertSingle(created, "CRM_LEAD_CREATED");
        String leadId = String.valueOf(lead.get("id"));
        assertTrue(String.valueOf(lead.get("lead_code")).startsWith("LEAD-"));
        assertEquals("0901234567", lead.get("phone_normalized"));
        assertEquals("an@example.com", lead.get("email_normalized"));
        assertEquals("NEW", lead.get("status"));
        assertEquals(actorId.toString(), lead.get("owner_employee_id"));
        assertEquals(branchId.toString(), lead.get("branch_id"));
        assertTrue(String.valueOf(lead.get("owner_display")).contains("Nguyễn Văn A"));
        assertTrue(String.valueOf(lead.get("branch_name")).contains("Hà Nội"));
        assertEquals("WEBSITE", lead.get("source_code"));

        // GET detail
        Response fetched = allPerms().get("/api/v1/crm/leads/" + leadId);
        Map<String, Object> detail = assertSingle(fetched, "CRM_LEAD_GET_SUCCESS");
        assertEquals("Nguyễn Văn An", detail.get("name"));

        // PUT update normalises and records field diffs
        Response updated = allPerms().body(map(
            "name", "Nguyễn Văn An (updated)",
            "phone", "+84 912 345 678",
            "email", "an2@example.com")).put("/api/v1/crm/leads/" + leadId);
        Map<String, Object> updatedData = assertSingle(updated, "CRM_LEAD_UPDATED");
        assertEquals("0912345678", updatedData.get("phone_normalized"));
        assertEquals("an2@example.com", updatedData.get("email_normalized"));
        long diffs = CrmTestDb.queryLong(
            "SELECT count(*) FROM crm_field_diffs WHERE tenant_id = ? AND entity_type = 'LEAD' "
                + "AND entity_id = ? AND field_name = 'phone' AND reason = 'LEAD_UPDATE'",
            tenantId, UUID.fromString(leadId));
        assertEquals(1L, diffs);

        // Soft archive is idempotent and hides from list
        Response deleted = allPerms().delete("/api/v1/crm/leads/" + leadId);
        Map<String, Object> deletedData = assertSingle(deleted, "CRM_LEAD_ARCHIVED");
        assertEquals(Boolean.TRUE, deletedData.get("deleted"));
        assertStatus(allPerms().delete("/api/v1/crm/leads/" + leadId), 200);
        Map<String, Object> afterArchive = assertSingle(allPerms().get("/api/v1/crm/leads/" + leadId),
            "CRM_LEAD_GET_SUCCESS");
        assertNotNull(afterArchive.get("archived_at"));
        Map<String, Object> list = assertPaged(allPerms().get("/api/v1/crm/leads"),
            "CRM_LEAD_LIST_SUCCESS");
        assertEquals(0, ((Number) list.get("total_items")).intValue());
    }

    @Test
    @DisplayName("Duplicate rules WARN then BLOCK with no partial writes and duplicate-check endpoint")
    void duplicateWarnAndBlock() {
        Response rule = allPerms().body(map(
            "field_code", "PHONE", "mode", "WARN", "applies_to", "LEAD"))
            .post("/api/v1/crm/settings/duplicate-rules");
        String ruleId = idOf(assertStatus(rule, 200));

        String firstId = createLead("Lead A", "0909000001", null);
        Response second = allPerms().body(map("name", "Lead B", "phone", "0909000001"))
            .post("/api/v1/crm/leads");
        Map<String, Object> secondData = assertSingle(second, "CRM_LEAD_CREATED");
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> warnings = (List<Map<String, Object>>) secondData
            .get("duplicate_warnings");
        assertNotNull(warnings);
        assertEquals(1, warnings.size());
        assertEquals("LEAD", warnings.get(0).get("matched_type"));
        assertEquals("phone", warnings.get(0).get("field"));
        assertNotNull(firstId);

        Response check = allPerms().body(map("phone", "0909000001", "scope", "LEAD"))
            .post("/api/v1/crm/leads/duplicate-check");
        Map<String, Object> checkData = assertSingle(check, "CRM_LEAD_DUPLICATE_CHECK_SUCCESS");
        assertEquals("WARN", checkData.get("mode"));
        assertEquals(2, ((Number) checkData.get("count")).intValue());

        // switch to BLOCK
        Response blockRule = allPerms().body(map("mode", "BLOCK"))
            .put("/api/v1/crm/settings/duplicate-rules/" + ruleId);
        assertStatus(blockRule, 200);
        long before = CrmTestDb.queryLong("SELECT count(*) FROM crm_leads WHERE tenant_id = ?",
            tenantId);
        Response blocked = allPerms().body(map("name", "Lead C", "phone", "0909000001"))
            .post("/api/v1/crm/leads");
        assertError(blocked, 409, "CRM_DUPLICATE_BLOCKED");
        assertEquals("CRM_DUPLICATE_VALUE", blocked.jsonPath().getString("errors[0].code"));
        long after = CrmTestDb.queryLong("SELECT count(*) FROM crm_leads WHERE tenant_id = ?",
            tenantId);
        assertEquals(before, after, "blocked duplicate must not persist any row");

        Response checkBlocked = allPerms().body(map("phone", "0909000001", "scope", "LEAD"))
            .post("/api/v1/crm/leads/duplicate-check");
        assertEquals("BLOCK", assertSingle(checkBlocked, "CRM_LEAD_DUPLICATE_CHECK_SUCCESS")
            .get("mode"));
    }

    @Test
    @DisplayName("Referral 4 types, scope, no partial write, audit Before/After and EC-13 fallback")
    void referralMatrixScopeAndFallback() {
        CrmTestDirectoryStub.addEmployee(otherActorId, "NV002", "Trần Thị B", branchId,
            departmentId, null);

        // EMPLOYEE referrer valid
        Response empLead = allPerms().body(map(
            "name", "Khách giới thiệu NV",
            "referrer_type", "EMPLOYEE",
            "referrer_employee_id", otherActorId.toString(),
            "referrer_note", "Giới thiệu qua bạn bè")).post("/api/v1/crm/leads");
        Map<String, Object> empData = assertSingle(empLead, "CRM_LEAD_CREATED");
        String empLeadId = String.valueOf(empData.get("id"));
        assertEquals("EMPLOYEE", empData.get("referrer_type"));
        assertEquals(otherActorId.toString(), empData.get("referrer_employee_id"));
        assertEquals("Trần Thị B (NV002)", empData.get("referrer_display"));
        assertEquals(Boolean.TRUE, empData.get("referrer_active"));
        assertEquals(1L, CrmTestDb.queryLong(
            "SELECT count(*) FROM crm_field_diffs WHERE tenant_id = ? AND entity_type = 'LEAD' "
                + "AND entity_id = ? AND field_name = 'referrer_type' AND new_value::text LIKE '%EMPLOYEE%'",
            tenantId, UUID.fromString(empLeadId)));

        // unknown employee -> 400 and no row created
        long countBefore = CrmTestDb.queryLong("SELECT count(*) FROM crm_leads WHERE tenant_id = ?",
            tenantId);
        Response unknownEmp = allPerms().body(map(
            "name", "Khách lỗi", "referrer_type", "EMPLOYEE",
            "referrer_employee_id", UUID.randomUUID().toString())).post("/api/v1/crm/leads");
        assertError(unknownEmp, 400, "CRM_REFERRER_INVALID");
        assertEquals("NOT_FOUND", unknownEmp.jsonPath().getString("errors[0].params.reason"));
        assertEquals(countBefore, CrmTestDb.queryLong(
            "SELECT count(*) FROM crm_leads WHERE tenant_id = ?", tenantId));

        // inactive employee -> 400 INACTIVE
        UUID inactiveId = UUID.randomUUID();
        CrmTestDirectoryStub.addEmployee(inactiveId, inactiveId, "NV009", "Nhân viên nghỉ",
            "INACTIVE", LocalDate.now().minusDays(1), branchId, departmentId, null);
        Response inactiveEmp = allPerms().body(map(
            "name", "Khách lỗi 2", "referrer_type", "EMPLOYEE",
            "referrer_employee_id", inactiveId.toString())).post("/api/v1/crm/leads");
        assertError(inactiveEmp, 400, "CRM_REFERRER_INVALID");
        assertEquals("INACTIVE", inactiveEmp.jsonPath().getString("errors[0].params.reason"));

        // CUSTOMER referrer
        String accountId = createAccount("Công ty Đối tác", null);
        Response custLead = allPerms().body(map(
            "name", "Khách giới thiệu KH", "referrer_type", "CUSTOMER",
            "referrer_account_id", accountId)).post("/api/v1/crm/leads");
        Map<String, Object> custData = assertSingle(custLead, "CRM_LEAD_CREATED");
        assertTrue(String.valueOf(custData.get("referrer_display")).contains("Công ty Đối tác (ACC-"));

        Response unknownAccount = allPerms().body(map(
            "name", "Khách lỗi 3", "referrer_type", "CUSTOMER",
            "referrer_account_id", UUID.randomUUID().toString())).post("/api/v1/crm/leads");
        assertError(unknownAccount, 400, "CRM_REFERRER_INVALID");

        // OTHER requires name
        Response otherMissing = allPerms().body(map(
            "name", "Khách lỗi 4", "referrer_type", "OTHER")).post("/api/v1/crm/leads");
        assertError(otherMissing, 400, "CRM_REFERRER_INVALID");
        Response otherLead = allPerms().body(map(
            "name", "Khách OTHER", "referrer_type", "OTHER",
            "referrer_name", "Bạn giới thiệu", "referrer_phone", "0988000111"))
            .post("/api/v1/crm/leads");
        Map<String, Object> otherData = assertSingle(otherLead, "CRM_LEAD_CREATED");
        assertEquals("OTHER", otherData.get("referrer_type"));
        assertEquals("Bạn giới thiệu", otherData.get("referrer_display"));

        // scope: SALES_REP (OWN) cannot refer an employee outside own scope
        UUID branch2 = UUID.randomUUID();
        CrmTestDirectoryStub.addBranch(branch2, "HCM", "Chi nhánh Hồ Chí Minh", false);
        UUID outOfScopeEmp = UUID.randomUUID();
        CrmTestDirectoryStub.addEmployee(outOfScopeEmp, "NV003", "Lê Văn C", branch2,
            departmentId, null);
        long beforeScope = CrmTestDb.queryLong(
            "SELECT count(*) FROM crm_leads WHERE tenant_id = ?", tenantId);
        Response scopeDenied = asRole(actorId, "SALES_REP", branchId).body(map(
            "name", "Khách ngoài phạm vi", "referrer_type", "EMPLOYEE",
            "referrer_employee_id", outOfScopeEmp.toString())).post("/api/v1/crm/leads");
        assertError(scopeDenied, 403, "CRM_DATA_SCOPE_DENIED");
        assertEquals(beforeScope, CrmTestDb.queryLong(
            "SELECT count(*) FROM crm_leads WHERE tenant_id = ?", tenantId));

        // EC-13 fallback: referrer employee becomes inactive later -> snapshot + active=false
        CrmTestDirectoryStub.reset();
        CrmTestDirectoryStub.addBranch(branchId, "HN", "Chi nhánh Hà Nội", true);
        CrmTestDirectoryStub.addEmployee(actorId, "NV001", "Nguyễn Văn A", branchId, departmentId,
            null);
        CrmTestDirectoryStub.addEmployee(otherActorId, otherActorId, "NV002", "Trần Thị B",
            "INACTIVE", LocalDate.now().minusDays(1), branchId, departmentId, null);
        CrmTestDirectoryStub.setTenantAdmins(List.of(adminUserId.toString()));
        Map<String, Object> fallback = assertSingle(
            allPerms().get("/api/v1/crm/leads/" + empLeadId), "CRM_LEAD_GET_SUCCESS");
        assertEquals(Boolean.FALSE, fallback.get("referrer_active"));
        assertEquals("Trần Thị B", fallback.get("referrer_display"));
    }

    @Test
    @DisplayName("Lead routing round-robin/territory, SLA deadline and assignment events")
    void routingRoundRobinAndTerritory() {
        CrmTestDirectoryStub.addEmployee(otherActorId, "NV002", "Trần Thị B", branchId,
            departmentId, null);
        assertStatus(allPerms().body(map("lead_sla_hours", 24)).put("/api/v1/crm/settings"), 200);

        Response rule = allPerms().body(map(
            "strategy", "ROUND_ROBIN",
            "target_employee_ids", List.of(actorId.toString(), otherActorId.toString()),
            "priority", 1,
            "source_code", "WEB",
            "sla_first_contact_hours", 12,
            "auto_reclaim", true)).post("/api/v1/crm/settings/lead-assignment-rules");
        assertStatus(rule, 200);

        Map<String, Object> lead1 = assertSingle(allPerms().body(map(
            "name", "Lead RR 1", "phone", "0911000001", "source_code", "WEB"))
            .post("/api/v1/crm/leads"), "CRM_LEAD_CREATED");
        Map<String, Object> lead2 = assertSingle(allPerms().body(map(
            "name", "Lead RR 2", "phone", "0911000002", "source_code", "WEB"))
            .post("/api/v1/crm/leads"), "CRM_LEAD_CREATED");
        Map<String, Object> lead3 = assertSingle(allPerms().body(map(
            "name", "Lead RR 3", "phone", "0911000003", "source_code", "WEB"))
            .post("/api/v1/crm/leads"), "CRM_LEAD_CREATED");
        assertEquals(actorId.toString(), lead1.get("owner_employee_id"));
        assertEquals(otherActorId.toString(), lead2.get("owner_employee_id"));
        assertEquals(actorId.toString(), lead3.get("owner_employee_id"));
        assertNotNull(lead1.get("sla_deadline_at"));
        Instant deadline = Instant.parse(String.valueOf(lead1.get("sla_deadline_at")));
        long hours = ChronoUnit.HOURS.between(Instant.now(), deadline);
        assertTrue(hours >= 11 && hours <= 13, "SLA deadline should be ~12h from now, was " + hours);

        // TERRITORY rule with higher priority for another source
        assertStatus(allPerms().body(map(
            "strategy", "TERRITORY",
            "target_employee_ids", List.of(otherActorId.toString()),
            "priority", 0,
            "source_code", "PARTNER")).post("/api/v1/crm/settings/lead-assignment-rules"), 200);
        Map<String, Object> lead4 = assertSingle(allPerms().body(map(
            "name", "Lead Territory", "phone", "0911000004", "source_code", "PARTNER"))
            .post("/api/v1/crm/leads"), "CRM_LEAD_CREATED");
        assertEquals(otherActorId.toString(), lead4.get("owner_employee_id"));

        // invalid target employee
        Response invalidRule = allPerms().body(map(
            "strategy", "ROUND_ROBIN",
            "target_employee_ids", List.of(UUID.randomUUID().toString())))
            .post("/api/v1/crm/settings/lead-assignment-rules");
        assertError(invalidRule, 400, "CRM_VALIDATION_FAILED");

        List<CrmTestModuleEventPublisher.Event> assigned = CrmTestModuleEventPublisher.events(
            tenantId, "crm.lead.assigned");
        assertEquals(4, assigned.size());
        assertEquals(4, CrmTestModuleEventPublisher.events(tenantId, "crm.lead.created").size());
    }

    @Test
    @DisplayName("Convert 3-in-1 copies referrer, moves activities, lineage, events without PII, idempotent")
    void convertThreeInOneCopyReferrerAndLineage() {
        CrmTestDirectoryStub.addEmployee(otherActorId, "NV002", "Trần Thị B", branchId,
            departmentId, null);
        PipelineFixture pipeline = createDefaultPipeline("SALES");

        Response leadResp = allPerms().body(map(
            "name", "Nguyễn Văn A",
            "company_name", "Công ty Chuyển Đổi",
            "phone", "0901234567",
            "email", "lead@example.com",
            "tax_code", "0312345678",
            "referrer_type", "EMPLOYEE",
            "referrer_employee_id", otherActorId.toString())).post("/api/v1/crm/leads");
        Map<String, Object> lead = assertSingle(leadResp, "CRM_LEAD_CREATED");
        String leadId = String.valueOf(lead.get("id"));

        assertStatus(allPerms().body(map("activity_type", "CALL", "subject", "Gọi lần 1",
            "content", "Tư vấn ban đầu")).post("/api/v1/crm/leads/" + leadId + "/activities"), 200);
        Map<String, Object> leadWithActivity = assertSingle(
            allPerms().get("/api/v1/crm/leads/" + leadId), "CRM_LEAD_GET_SUCCESS");
        assertNotNull(leadWithActivity.get("first_contact_at"));

        String idem = "conv-" + UUID.randomUUID();
        Map<String, Object> convertBody = map(
            "mode", "CREATE_ACCOUNT",
            "create_opportunity", true,
            "idempotency_key", idem,
            "contact", map("full_name", "Nguyễn Văn A", "email", "lead@example.com",
                "phone", "0901234567", "is_primary", true),
            "opportunity", map("name", "Cơ hội Chuyển Đổi",
                "pipeline_id", pipeline.pipelineId(),
                "stage_id", pipeline.openStageId(),
                "expected_amount", 1000,
                "probability", 40,
                "expected_close_date", LocalDate.now().plusDays(30).toString()));
        Response convertResp = allPerms().body(convertBody)
            .post("/api/v1/crm/leads/" + leadId + "/convert");
        Map<String, Object> converted = assertSingle(convertResp, "CRM_LEAD_CONVERTED");
        String accountId = String.valueOf(converted.get("account_id"));
        String contactId = String.valueOf(converted.get("contact_id"));
        String opportunityId = String.valueOf(converted.get("opportunity_id"));
        assertEquals("CREATE_ACCOUNT", converted.get("mode"));
        assertNotNull(accountId);
        assertNotNull(contactId);
        assertNotNull(opportunityId);

        // idempotent replay returns the same ids
        Map<String, Object> replay = assertSingle(allPerms().body(convertBody)
            .post("/api/v1/crm/leads/" + leadId + "/convert"), "CRM_LEAD_CONVERTED");
        assertEquals(accountId, replay.get("account_id"));
        assertEquals(opportunityId, replay.get("opportunity_id"));

        // lead is CONVERTED and immutable
        Map<String, Object> leadAfter = assertSingle(allPerms().get("/api/v1/crm/leads/" + leadId),
            "CRM_LEAD_GET_SUCCESS");
        assertEquals("CONVERTED", leadAfter.get("status"));
        assertEquals(accountId, leadAfter.get("converted_account_id"));
        assertEquals(contactId, leadAfter.get("converted_contact_id"));
        assertEquals(opportunityId, leadAfter.get("converted_opportunity_id"));
        assertNotNull(leadAfter.get("converted_at"));
        assertError(allPerms().body(map("name", "Sửa sau convert"))
            .put("/api/v1/crm/leads/" + leadId), 409, "CRM_LEAD_ALREADY_CONVERTED");

        // account copied referrer + default credit snapshot
        Map<String, Object> account = assertSingle(allPerms().get("/api/v1/crm/accounts/" + accountId),
            "CRM_ACCOUNT_GET_SUCCESS");
        assertEquals("EMPLOYEE", account.get("referrer_type"));
        assertEquals(otherActorId.toString(), account.get("referrer_employee_id"));
        assertEquals("Công ty Chuyển Đổi", account.get("name"));
        Map<String, Object> credit = assertSingle(allPerms().get("/api/v1/crm/accounts/" + accountId
            + "/credit"), "CRM_ACCOUNT_CREDIT_SUCCESS");
        assertEquals(0, decimal(credit.get("credit_limit")).compareTo(BigDecimal.ZERO));
        assertEquals(Boolean.FALSE, credit.get("credit_limit_unlimited"));
        assertEquals(1L, CrmTestDb.queryLong(
            "SELECT count(*) FROM crm_field_diffs WHERE tenant_id = ? AND entity_type = 'ACCOUNT' "
                + "AND entity_id = ? AND field_name = 'referrer_type' "
                + "AND reason = 'REFERRAL_CONVERT_COPY'",
            tenantId, UUID.fromString(accountId)));
        assertTrue(CrmTestDb.queryLong(
            "SELECT count(*) FROM crm_field_diffs WHERE tenant_id = ? AND entity_type = 'ACCOUNT' "
                + "AND entity_id = ? AND reason = 'REFERRAL_CONVERT_COPY'",
            tenantId, UUID.fromString(accountId)) >= 2);

        // opportunity from convert
        Map<String, Object> opp = assertSingle(allPerms().get("/api/v1/crm/opportunities/"
            + opportunityId), "CRM_OPPORTUNITY_GET_SUCCESS");
        assertEquals(accountId, opp.get("account_id"));
        assertEquals(contactId, opp.get("contact_id"));
        assertEquals(pipeline.openStageId(), opp.get("stage_id"));
        assertEquals("OPEN", opp.get("status"));
        assertEquals(0, decimal(opp.get("weighted_amount")).compareTo(new BigDecimal("400.00")));
        assertEquals(leadId, opp.get("source_lead_id"));

        // activities moved to the account timeline
        Map<String, Object> accountActivities = assertPaged(allPerms()
            .get("/api/v1/crm/accounts/" + accountId + "/activities"),
            "CRM_ACCOUNT_ACTIVITY_LIST_SUCCESS");
        assertEquals(1, ((Number) accountActivities.get("total_items")).intValue());
        Map<String, Object> leadActivities = assertPaged(allPerms()
            .get("/api/v1/crm/leads/" + leadId + "/activities"), "CRM_LEAD_ACTIVITY_LIST_SUCCESS");
        assertEquals(0, ((Number) leadActivities.get("total_items")).intValue());

        // lineage lead -> account/contact/opportunity
        Map<String, Object> graph = assertSingle(allPerms()
            .queryParam("entity_type", "LEAD").queryParam("entity_id", leadId)
            .get("/api/v1/crm/audit/lineage"), "CRM_AUDIT_LINEAGE_SUCCESS");
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> edges = (List<Map<String, Object>>) graph.get("edges");
        assertTrue(edges.stream().anyMatch(e -> "LEAD".equals(e.get("from_type"))
            && "ACCOUNT".equals(e.get("to_type")) && "CONVERTED_TO".equals(e.get("relation"))));
        assertTrue(edges.stream().anyMatch(e -> "LEAD".equals(e.get("from_type"))
            && "OPPORTUNITY".equals(e.get("to_type"))));

        // converted event carries ids only (no PII)
        List<CrmTestModuleEventPublisher.Event> convertedEvents = CrmTestModuleEventPublisher.events(
            tenantId, "crm.lead.converted");
        assertEquals(1, convertedEvents.size());
        String payload = String.valueOf(convertedEvents.get(0).payload());
        assertTrue(payload.contains(leadId));
        assertFalse(payload.contains("lead@example.com"));
        assertFalse(payload.contains("0901234567"));
        assertFalse(payload.contains("Nguyễn Văn A"));
    }

    @Test
    @DisplayName("Convert MERGE_ACCOUNT keeps existing account referrer, fills only when missing")
    void convertMergeAccountKeepReferrer() {
        CrmTestDirectoryStub.addEmployee(otherActorId, "NV002", "Trần Thị B", branchId,
            departmentId, null);
        String targetId = createAccount("Công ty Đích", null);

        Map<String, Object> lead = assertSingle(allPerms().body(map(
            "name", "Lead Merge", "phone", "0907000001",
            "referrer_type", "EMPLOYEE",
            "referrer_employee_id", otherActorId.toString())).post("/api/v1/crm/leads"),
            "CRM_LEAD_CREATED");
        String leadId = String.valueOf(lead.get("id"));
        Response mergeResp = allPerms().body(map(
            "mode", "MERGE_ACCOUNT", "account_id", targetId, "create_opportunity", false,
            "contact", map("full_name", "Liên hệ merge"))).post("/api/v1/crm/leads/" + leadId
            + "/convert");
        Map<String, Object> converted = assertSingle(mergeResp, "CRM_LEAD_CONVERTED");
        assertEquals(targetId, converted.get("account_id"));
        assertNull(converted.get("opportunity_id"));
        Map<String, Object> account = assertSingle(allPerms().get("/api/v1/crm/accounts/" + targetId),
            "CRM_ACCOUNT_GET_SUCCESS");
        assertEquals("EMPLOYEE", account.get("referrer_type"));
        assertEquals(otherActorId.toString(), account.get("referrer_employee_id"));
        assertEquals(1L, CrmTestDb.queryLong(
            "SELECT count(*) FROM crm_field_diffs WHERE tenant_id = ? AND entity_type = 'ACCOUNT' "
                + "AND entity_id = ? AND field_name = 'referrer_type' AND reason = 'REFERRAL_CONVERT_FILL'",
            tenantId, UUID.fromString(targetId)));

        // existing referrer is kept
        String target2 = createAccount("Công ty Đích 2", map(
            "referrer_type", "OTHER", "referrer_name", "Đã có"));
        Map<String, Object> lead2 = assertSingle(allPerms().body(map(
            "name", "Lead Merge 2", "phone", "0907000002",
            "referrer_type", "OTHER", "referrer_name", "Người mới")).post("/api/v1/crm/leads"),
            "CRM_LEAD_CREATED");
        assertStatus(allPerms().body(map("mode", "MERGE_ACCOUNT", "account_id", target2,
            "create_opportunity", false)).post("/api/v1/crm/leads/" + lead2.get("id")
            + "/convert"), 200);
        Map<String, Object> account2 = assertSingle(allPerms().get("/api/v1/crm/accounts/" + target2),
            "CRM_ACCOUNT_GET_SUCCESS");
        assertEquals("Đã có", account2.get("referrer_name"));

        // validation errors
        Map<String, Object> lead3 = assertSingle(allPerms().body(map(
            "name", "Lead Merge 3", "phone", "0907000003")).post("/api/v1/crm/leads"),
            "CRM_LEAD_CREATED");
        assertError(allPerms().body(map("mode", "MERGE_ACCOUNT"))
            .post("/api/v1/crm/leads/" + lead3.get("id") + "/convert"), 400,
            "CRM_VALIDATION_FAILED");
        assertError(allPerms().body(map("mode", "MERGE_ACCOUNT",
            "account_id", UUID.randomUUID().toString()))
            .post("/api/v1/crm/leads/" + lead3.get("id") + "/convert"), 404,
            "CRM_ACCOUNT_NOT_FOUND");
        assertError(allPerms().body(map("mode", "OTHER"))
            .post("/api/v1/crm/leads/" + lead3.get("id") + "/convert"), 400,
            "CRM_INVALID_ENUM");
    }

    @Test
    @DisplayName("Import is all-or-nothing (422 with row params) and idempotent by key")
    void importAllOrNothingAndIdempotent() {
        String key = "imp-" + UUID.randomUUID();
        Response invalid = allPerms().body(map(
            "idempotency_key", key,
            "rows", List.of(
                map("name", "Import 1", "phone", "0901111111"),
                map("phone", "0902222222")))).post("/api/v1/crm/leads/import");
        assertError(invalid, 422, "CRM_IMPORT_ROW_INVALID");
        assertEquals(2, invalid.jsonPath().getInt("errors[0].params.row"));
        assertEquals(0L, CrmTestDb.queryLong("SELECT count(*) FROM crm_leads WHERE tenant_id = ?",
            tenantId));

        Response valid = allPerms().body(map(
            "idempotency_key", key,
            "rows", List.of(
                map("name", "Import A", "phone", "0901111111"),
                map("name", "Import B", "phone", "0902222222")))).post("/api/v1/crm/leads/import");
        Map<String, Object> result = assertSingle(valid, "CRM_LEAD_IMPORT_SUCCESS");
        assertEquals(2, ((Number) result.get("created")).intValue());
        assertEquals(0, ((Number) result.get("skipped")).intValue());
        assertEquals(2L, CrmTestDb.queryLong("SELECT count(*) FROM crm_leads WHERE tenant_id = ?",
            tenantId));

        Map<String, Object> replay = assertSingle(allPerms().body(map(
            "idempotency_key", key,
            "rows", List.of(
                map("name", "Import A", "phone", "0901111111"),
                map("name", "Import B", "phone", "0902222222")))).post("/api/v1/crm/leads/import"),
            "CRM_LEAD_IMPORT_SUCCESS");
        assertEquals(0, ((Number) replay.get("created")).intValue());
        assertEquals(2, ((Number) replay.get("skipped")).intValue());
        assertEquals(2L, CrmTestDb.queryLong("SELECT count(*) FROM crm_leads WHERE tenant_id = ?",
            tenantId));

        assertError(allPerms().body(map("rows", List.of(map("name", "No Key"))))
            .post("/api/v1/crm/leads/import"), 400, "CRM_VALIDATION_FAILED");
        assertError(allPerms().body(map("idempotency_key", "k", "rows", List.of()))
            .post("/api/v1/crm/leads/import"), 400, "CRM_VALIDATION_FAILED");
    }

    @Test
    @DisplayName("Assign, disqualify, archive and list contract (filters/sort/pagination/invalid -> 400)")
    void assignDisqualifyAndListContract() {
        CrmTestDirectoryStub.addEmployee(otherActorId, "NV002", "Trần Thị B", branchId,
            departmentId, null);
        String leadId = createLead("Lead Assign", "0905000001", null);

        Response assigned = allPerms().body(map(
            "owner_employee_id", otherActorId.toString(), "reason", "chuyển vùng"))
            .post("/api/v1/crm/leads/" + leadId + "/assign");
        Map<String, Object> assignedData = assertSingle(assigned, "CRM_LEAD_ASSIGNED");
        assertEquals(otherActorId.toString(), assignedData.get("owner_employee_id"));
        assertEquals(1L, CrmTestDb.queryLong(
            "SELECT count(*) FROM crm_field_diffs WHERE tenant_id = ? AND entity_type = 'LEAD' "
                + "AND entity_id = ? AND field_name = 'owner_employee_id' AND reason = 'ASSIGN'",
            tenantId, UUID.fromString(leadId)));
        assertError(allPerms().body(map("owner_employee_id", UUID.randomUUID().toString()))
            .post("/api/v1/crm/leads/" + leadId + "/assign"), 400, "CRM_VALIDATION_FAILED");

        assertError(allPerms().body(map()).post("/api/v1/crm/leads/" + leadId + "/disqualify"),
            400, "CRM_VALIDATION_FAILED");
        Map<String, Object> disqualified = assertSingle(allPerms().body(map(
            "lost_reason_code", "NOT_INTERESTED", "note", "Không có nhu cầu"))
            .post("/api/v1/crm/leads/" + leadId + "/disqualify"), "CRM_LEAD_DISQUALIFIED");
        assertEquals("UNQUALIFIED", disqualified.get("status"));
        assertEquals("NOT_INTERESTED", disqualified.get("lost_reason_code"));

        createLead("Lead Two", "0905000002", null);
        createLead("Lead Three", "0905000003", null);
        Map<String, Object> page0 = assertPaged(allPerms()
            .queryParam("size", 20).queryParam("page", 0)
            .queryParam("sort", "lead_code").queryParam("direction", "asc")
            .get("/api/v1/crm/leads"), "CRM_LEAD_LIST_SUCCESS");
        assertEquals(3, ((Number) page0.get("total_items")).intValue());
        assertEquals(1, ((Number) page0.get("total_pages")).intValue());
        assertEquals(20, ((Number) page0.get("size")).intValue());
        assertEquals(3, ((List<?>) page0.get("items")).size());
        Map<String, Object> page1 = assertPaged(allPerms()
            .queryParam("size", 20).queryParam("page", 1)
            .queryParam("sort", "lead_code").queryParam("direction", "asc")
            .get("/api/v1/crm/leads"), "CRM_LEAD_LIST_SUCCESS");
        assertTrue(((List<?>) page1.get("items")).isEmpty());

        Map<String, Object> filtered = assertPaged(allPerms()
            .queryParam("status", "UNQUALIFIED").get("/api/v1/crm/leads"),
            "CRM_LEAD_LIST_SUCCESS");
        assertEquals(1, ((Number) filtered.get("total_items")).intValue());

        Map<String, Object> defaultSize = assertPaged(allPerms().get("/api/v1/crm/leads"),
            "CRM_LEAD_LIST_SUCCESS");
        assertEquals(100, ((Number) defaultSize.get("size")).intValue());

        assertError(allPerms().queryParam("size", 15).get("/api/v1/crm/leads"), 400,
            "CRM_INVALID_PAGE_SIZE");
        assertStatus(allPerms().queryParam("size", 20).get("/api/v1/crm/leads"), 200);
        assertError(allPerms().queryParam("sort", "name").get("/api/v1/crm/leads"), 400,
            "CRM_UNSUPPORTED_SORT");
        assertError(allPerms().queryParam("status", "BAD").get("/api/v1/crm/leads"), 400,
            "CRM_INVALID_ENUM");
        assertError(allPerms().queryParam("sla_state", "BAD").get("/api/v1/crm/leads"), 400,
            "CRM_INVALID_ENUM");
        assertError(allPerms().queryParam("page", -1).get("/api/v1/crm/leads"), 400,
            "CRM_VALIDATION_FAILED");
        assertError(allPerms().queryParam("created_from", "not-a-date").get("/api/v1/crm/leads"),
            400, "CRM_VALIDATION_FAILED");
    }
}
