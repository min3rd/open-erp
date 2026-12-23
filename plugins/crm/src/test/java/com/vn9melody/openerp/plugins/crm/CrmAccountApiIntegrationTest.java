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
import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.response.Response;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * TASK-808 — Accounts, Contacts, Addresses and Customer 360 integration tests
 * on real PostgreSQL 16 + Redis (dedicated DB {@code openerp_test_s14_808}):
 * CRUD, sensitive credit-limit guard, duplicate BLOCK, referral self-reference
 * 422 + scope, contacts/addresses defaults, Customer 360 subresources, merge
 * (immediate + workflow + SoD), reassign, credit-limit request, tenant
 * isolation and the 9-role data-scope matrix.
 */
@QuarkusTest
@QuarkusTestResource(value = CrmTestEnv.class, restrictToAnnotatedClass = true)
class CrmAccountApiIntegrationTest extends CrmApiTestBase {

    @Test
    @DisplayName("Account CRUD, duplicate BLOCK, sensitive credit limit permission and audit")
    void accountCrudDuplicateAndSensitiveCredit() {
        assertStatus(allPerms().body(map(
            "field_code", "PHONE", "mode", "BLOCK", "applies_to", "ACCOUNT"))
            .post("/api/v1/crm/settings/duplicate-rules"), 200);

        Response created = allPerms().body(map(
            "name", "Công ty Minh Phát",
            "customer_type", "B2B",
            "phone", "0908 111 222",
            "email", "contact@minhphat.vn",
            "tax_code", "0101234567",
            "tier", "SILVER",
            "payment_term_code", "NET30")).post("/api/v1/crm/accounts");
        Map<String, Object> account = assertSingle(created, "CRM_ACCOUNT_CREATED");
        String accountId = String.valueOf(account.get("id"));
        assertTrue(String.valueOf(account.get("account_code")).startsWith("ACC-"));
        assertEquals("ACTIVE", account.get("status"));
        assertEquals(actorId.toString(), account.get("owner_employee_id"));
        assertEquals(0, decimal(account.get("credit_limit")).compareTo(BigDecimal.ZERO));

        // duplicate BLOCK on phone
        long before = CrmTestDb.queryLong("SELECT count(*) FROM crm_accounts WHERE tenant_id = ?",
            tenantId);
        Response dup = allPerms().body(map("name", "Công ty Trùng", "phone", "0908111222"))
            .post("/api/v1/crm/accounts");
        assertError(dup, 409, "CRM_DUPLICATE_BLOCKED");
        assertEquals(before, CrmTestDb.queryLong("SELECT count(*) FROM crm_accounts WHERE tenant_id = ?",
            tenantId));

        // credit snapshot default
        Map<String, Object> credit = assertSingle(allPerms().get("/api/v1/crm/accounts/" + accountId
            + "/credit"), "CRM_ACCOUNT_CREDIT_SUCCESS");
        assertEquals(0, decimal(credit.get("credit_limit")).compareTo(BigDecimal.ZERO));
        assertEquals(Boolean.FALSE, credit.get("credit_limit_unlimited"));
        assertEquals(0, decimal(credit.get("remaining_credit")).compareTo(BigDecimal.ZERO));

        // sensitive credit_limit via PUT requires crm:credit-limit:manage
        Response forbidden = asRole(actorId, "SALES_REP", branchId).body(map("credit_limit", 5000000))
            .put("/api/v1/crm/accounts/" + accountId);
        assertError(forbidden, 403, "IAM_PERMISSION_DENIED_FUNCTIONAL");
        Map<String, Object> updated = assertSingle(allPerms().body(map(
            "credit_limit", 5000000,
            "tier", "GOLD",
            "payment_term_code", "NET45")).put("/api/v1/crm/accounts/" + accountId),
            "CRM_ACCOUNT_UPDATED");
        assertEquals(0, decimal(updated.get("credit_limit")).compareTo(new BigDecimal("5000000")));
        assertEquals("GOLD", updated.get("tier"));
        Map<String, Object> creditAfter = assertSingle(allPerms().get("/api/v1/crm/accounts/"
            + accountId + "/credit"), "CRM_ACCOUNT_CREDIT_SUCCESS");
        assertEquals(0, decimal(creditAfter.get("remaining_credit"))
            .compareTo(new BigDecimal("5000000")));
        assertEquals(1L, CrmTestDb.queryLong(
            "SELECT count(*) FROM crm_field_diffs WHERE tenant_id = ? AND entity_type = 'ACCOUNT' "
                + "AND entity_id = ? AND field_name = 'credit_limit' AND reason = 'UPDATE'",
            tenantId, UUID.fromString(accountId)));

        // soft archive
        assertStatus(allPerms().delete("/api/v1/crm/accounts/" + accountId), 200);
        assertStatus(allPerms().delete("/api/v1/crm/accounts/" + accountId), 200);
        Map<String, Object> archived = assertSingle(allPerms().get("/api/v1/crm/accounts/" + accountId),
            "CRM_ACCOUNT_GET_SUCCESS");
        assertNotNull(archived.get("archived_at"));
        Map<String, Object> list = assertPaged(allPerms().get("/api/v1/crm/accounts"),
            "CRM_ACCOUNT_LIST_SUCCESS");
        assertEquals(0, ((Number) list.get("total_items")).intValue());
    }

    @Test
    @DisplayName("Referral on account: self-reference 422, scope 403, fallback and no commission endpoint")
    void referralSelfReferenceScopeAndFallback() {
        CrmTestDirectoryStub.addEmployee(otherActorId, "NV002", "Trần Thị B", branchId,
            departmentId, null);
        String accountId = createAccount("Công ty Tự Tham Chiếu", null);
        long diffsBefore = CrmTestDb.queryLong(
            "SELECT count(*) FROM crm_field_diffs WHERE tenant_id = ? AND entity_type = 'ACCOUNT' "
                + "AND entity_id = ?", tenantId, UUID.fromString(accountId));

        Response selfRef = allPerms().body(map(
            "referrer_type", "CUSTOMER", "referrer_account_id", accountId))
            .put("/api/v1/crm/accounts/" + accountId);
        assertError(selfRef, 422, "CRM_REFERRER_SELF_REFERENCE");
        assertEquals("referrer_account_id", selfRef.jsonPath().getString("errors[0].field"));
        assertEquals(diffsBefore, CrmTestDb.queryLong(
            "SELECT count(*) FROM crm_field_diffs WHERE tenant_id = ? AND entity_type = 'ACCOUNT' "
                + "AND entity_id = ?", tenantId, UUID.fromString(accountId)),
            "422 self-reference must not write a partial diff");

        // valid referrer CUSTOMER -> another account in tenant
        String referrerAccount = createAccount("Công ty Giới thiệu", null);
        Map<String, Object> updated = assertSingle(allPerms().body(map(
            "referrer_type", "CUSTOMER", "referrer_account_id", referrerAccount,
            "referrer_note", "Khách giới thiệu")).put("/api/v1/crm/accounts/" + accountId),
            "CRM_ACCOUNT_UPDATED");
        assertEquals("CUSTOMER", updated.get("referrer_type"));
        assertEquals(referrerAccount, updated.get("referrer_account_id"));
        assertTrue(String.valueOf(updated.get("referrer_display")).contains("Công ty Giới thiệu (ACC-"));
        assertEquals(1L, CrmTestDb.queryLong(
            "SELECT count(*) FROM crm_field_diffs WHERE tenant_id = ? AND entity_type = 'ACCOUNT' "
                + "AND entity_id = ? AND field_name = 'referrer_type' AND new_value::text LIKE '%CUSTOMER%'",
            tenantId, UUID.fromString(accountId)));

        // EC-13 fallback: referrer account archived -> snapshot display + active=false
        assertStatus(allPerms().delete("/api/v1/crm/accounts/" + referrerAccount), 200);
        Map<String, Object> fallback = assertSingle(allPerms().get("/api/v1/crm/accounts/" + accountId),
            "CRM_ACCOUNT_GET_SUCCESS");
        assertEquals(Boolean.FALSE, fallback.get("referrer_active"));
        assertEquals("Công ty Giới thiệu", fallback.get("referrer_display"));

        // scope: SALES_REP cannot reference an account owned by another rep
        String otherRepAccount = createAccount("Công ty Khách Rep Khác", map(
            "owner_employee_id", otherActorId.toString()));
        Response scopeDenied = asRole(actorId, "SALES_REP", branchId).body(map(
            "name", "Công ty Mới", "referrer_type", "CUSTOMER",
            "referrer_account_id", otherRepAccount)).post("/api/v1/crm/accounts");
        assertError(scopeDenied, 403, "CRM_DATA_SCOPE_DENIED");

        // no commission permission or database table exists (AC-05)
        assertTrue(com.vn9melody.openerp.plugins.crm.bootstrap.CrmRolePermissionMatrix.PERMISSIONS
            .stream().noneMatch(p -> p.contains("commission")));
        assertEquals(0L, CrmTestDb.queryLong(
            "SELECT count(*) FROM information_schema.tables WHERE table_schema = 'public' "
                + "AND table_name LIKE '%commission%'"));
    }

    @Test
    @DisplayName("Contacts and addresses: primary/default rules, duplicate warning, CRUD")
    void contactsAndAddresses() {
        String accountId = createAccount("Công ty Liên Hệ", null);

        // addresses: default per type
        Map<String, Object> addr1 = assertSingle(allPerms().body(map(
            "address_type", "BILLING", "address_line1", "1 Đường A", "is_default", true))
            .post("/api/v1/crm/accounts/" + accountId + "/addresses"),
            "CRM_ACCOUNT_ADDRESS_CREATED");
        Map<String, Object> addr2 = assertSingle(allPerms().body(map(
            "address_type", "BILLING", "address_line1", "2 Đường B", "is_default", true))
            .post("/api/v1/crm/accounts/" + accountId + "/addresses"),
            "CRM_ACCOUNT_ADDRESS_CREATED");
        List<Map<String, Object>> addresses = assertList(allPerms()
            .get("/api/v1/crm/accounts/" + accountId + "/addresses"),
            "CRM_ACCOUNT_ADDRESS_LIST_SUCCESS");
        assertEquals(2, addresses.size());
        assertEquals(Boolean.TRUE, addresses.get(0).get("is_default"));
        assertEquals(addr2.get("id"), addresses.get(0).get("id"));
        assertEquals(Boolean.FALSE, addresses.get(1).get("is_default"));
        Map<String, Object> addrUpdated = assertSingle(allPerms().body(map(
            "label", "Trụ sở chính")).put("/api/v1/crm/accounts/" + accountId + "/addresses/"
            + addr2.get("id")), "CRM_ACCOUNT_ADDRESS_UPDATED");
        assertEquals("Trụ sở chính", addrUpdated.get("label"));
        assertStatus(allPerms().delete("/api/v1/crm/accounts/" + accountId + "/addresses/"
            + addr1.get("id")), 200);
        assertStatus(allPerms().delete("/api/v1/crm/accounts/" + accountId + "/addresses/"
            + addr1.get("id")), 200);

        // contacts: primary uniqueness + duplicate email WARN
        assertStatus(allPerms().body(map(
            "field_code", "EMAIL", "mode", "WARN", "applies_to", "ACCOUNT"))
            .post("/api/v1/crm/settings/duplicate-rules"), 200);
        Map<String, Object> c1 = assertSingle(allPerms().body(map(
            "full_name", "Liên hệ 1", "email", "c1@example.com", "phone", "0903000001",
            "role", "DECISION_MAKER", "is_primary", true))
            .post("/api/v1/crm/accounts/" + accountId + "/contacts"), "CRM_CONTACT_CREATED");
        Map<String, Object> c2 = assertSingle(allPerms().body(map(
            "full_name", "Liên hệ 2", "email", "c2@example.com", "phone", "0903000002",
            "role", "ACCOUNTING", "is_primary", true))
            .post("/api/v1/crm/accounts/" + accountId + "/contacts"), "CRM_CONTACT_CREATED");
        Map<String, Object> c1After = assertSingle(allPerms().get("/api/v1/crm/contacts/"
            + c1.get("id")), "CRM_CONTACT_GET_SUCCESS");
        assertEquals(Boolean.FALSE, c1After.get("is_primary"));
        assertEquals(Boolean.TRUE, c2.get("is_primary"));

        Response c3Resp = allPerms().body(map(
            "full_name", "Liên hệ 3", "email", "C1@Example.com", "phone", "0903000003"))
            .post("/api/v1/crm/accounts/" + accountId + "/contacts");
        Map<String, Object> c3 = assertSingle(c3Resp, "CRM_CONTACT_CREATED");
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> warnings = (List<Map<String, Object>>) c3
            .get("duplicate_warnings");
        assertNotNull(warnings);
        assertFalse(warnings.isEmpty());

        Map<String, Object> list = assertPaged(allPerms()
            .queryParam("account_id", accountId).get("/api/v1/crm/contacts"),
            "CRM_CONTACT_LIST_SUCCESS");
        assertEquals(3, ((Number) list.get("total_items")).intValue());
        assertError(allPerms().queryParam("role", "BAD").get("/api/v1/crm/contacts"), 400,
            "CRM_INVALID_ENUM");

        Map<String, Object> c2Updated = assertSingle(allPerms().body(map(
            "title", "Trưởng phòng kế toán")).put("/api/v1/crm/contacts/" + c2.get("id")),
            "CRM_CONTACT_UPDATED");
        assertEquals("Trưởng phòng kế toán", c2Updated.get("title"));
        assertStatus(allPerms().delete("/api/v1/crm/contacts/" + c1.get("id")), 200);
        assertStatus(allPerms().delete("/api/v1/crm/contacts/" + c1.get("id")), 200);
        Map<String, Object> inactive = assertPaged(allPerms()
            .queryParam("account_id", accountId).queryParam("is_active", false)
            .get("/api/v1/crm/contacts"), "CRM_CONTACT_LIST_SUCCESS");
        assertEquals(1, ((Number) inactive.get("total_items")).intValue());
        assertError(allPerms().get("/api/v1/crm/contacts/" + UUID.randomUUID()), 404,
            "CRM_CONTACT_NOT_FOUND");
    }

    @Test
    @DisplayName("Customer 360 overview + orders/receivable/tickets/activities subresources from real rows")
    void customer360OverviewAndSubresources() {
        PipelineFixture pipeline = createDefaultPipeline("SALES");
        String accountId = createAccount("Công ty 360", null);
        String contactId = idOf(assertStatus(allPerms().body(map(
            "full_name", "Liên hệ 360", "email", "c360@example.com"))
            .post("/api/v1/crm/accounts/" + accountId + "/contacts"), 200));
        assertStatus(allPerms().body(map(
            "account_id", accountId, "pipeline_id", pipeline.pipelineId(),
            "stage_id", pipeline.openStageId(), "name", "Cơ hội 360",
            "expected_amount", 2000, "probability", 30,
            "expected_close_date", LocalDate.now().plusDays(15).toString()))
            .post("/api/v1/crm/opportunities"), 200);
        assertStatus(allPerms().body(map(
            "activity_type", "NOTE", "subject", "Ghi chú 360", "content", "Nội dung"))
            .post("/api/v1/crm/accounts/" + accountId + "/activities"), 200);

        UUID accountUuid = UUID.fromString(accountId);
        LocalDate today = LocalDate.now();
        insertLedger(accountUuid, "ORDER_DELIVERED", today.minusDays(10), today.minusDays(10),
            new BigDecimal("1000000"), BigDecimal.ZERO);
        insertLedger(accountUuid, "ORDER_DELIVERED", today, today.plusDays(10),
            new BigDecimal("500000"), BigDecimal.ZERO);
        insertLedger(accountUuid, "PAYMENT", today, today, BigDecimal.ZERO,
            new BigDecimal("200000"));
        UUID orderId = UUID.randomUUID();
        CrmTestDb.executeInTenant(tenantId,
            "INSERT INTO crm_sales_orders (id, tenant_id, order_no, account_id, status, "
                + "currency_code, grand_total, owner_employee_id, branch_id, created_by, created_at) "
                + "VALUES (?, ?, ?, ?, 'DRAFT', 'VND', ?, ?, ?, ?, ?)",
            orderId, tenantId, "SO-360-001", accountUuid, new BigDecimal("2500000"), actorId,
            branchId, actorId, OffsetDateTime.now());
        CrmTestDb.executeInTenant(tenantId,
            "INSERT INTO crm_support_tickets (id, tenant_id, ticket_code, account_id, subject, "
                + "priority, status, sla_state, assignee_employee_id, branch_id, created_by, created_at) "
                + "VALUES (?, ?, ?, ?, ?, 'HIGH', 'OPEN', 'ON_TRACK', ?, ?, ?, ?)",
            UUID.randomUUID(), tenantId, "TK-360-001", accountUuid, "Sự cố 360", actorId, branchId,
            actorId, OffsetDateTime.now());

        Map<String, Object> overview = assertSingle(allPerms()
            .get("/api/v1/crm/accounts/" + accountId + "/overview"),
            "CRM_ACCOUNT_OVERVIEW_SUCCESS");
        @SuppressWarnings("unchecked")
        Map<String, Object> profile = (Map<String, Object>) overview.get("profile");
        assertEquals(accountId, profile.get("id"));
        assertEquals(1, ((List<?>) overview.get("contacts")).size());
        assertEquals(1, ((List<?>) overview.get("open_opportunities")).size());
        @SuppressWarnings("unchecked")
        Map<String, Object> ordersSummary = (Map<String, Object>) overview.get("orders_summary");
        assertEquals(1, ((Number) ordersSummary.get("total_orders")).intValue());
        assertEquals(1, ((Number) ordersSummary.get("pending_count")).intValue());
        @SuppressWarnings("unchecked")
        Map<String, Object> ar = (Map<String, Object>) overview.get("ar_summary");
        assertEquals(0, decimal(ar.get("open_amount")).compareTo(new BigDecimal("1300000.00")));
        assertEquals(0, decimal(ar.get("overdue_amount")).compareTo(new BigDecimal("800000.00")));
        assertEquals(1, ((Number) ar.get("overdue_count")).intValue());
        @SuppressWarnings("unchecked")
        Map<String, Object> ticketsSummary = (Map<String, Object>) overview.get("tickets_summary");
        assertEquals(1, ((Number) ticketsSummary.get("total_tickets")).intValue());
        assertEquals(1, ((Number) ticketsSummary.get("open_tickets")).intValue());
        assertFalse(((List<?>) overview.get("recent_activities")).isEmpty());
        assertNotNull(contactId);

        Map<String, Object> orders = assertPaged(allPerms()
            .queryParam("status", "DRAFT").get("/api/v1/crm/accounts/" + accountId + "/orders"),
            "CRM_ACCOUNT_ORDERS_SUCCESS");
        assertEquals(1, ((Number) orders.get("total_items")).intValue());
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> orderItems = (List<Map<String, Object>>) orders.get("items");
        assertEquals("SO-360-001", orderItems.get(0).get("order_no"));
        assertError(allPerms().queryParam("status", "BAD")
            .get("/api/v1/crm/accounts/" + accountId + "/orders"), 400, "CRM_INVALID_ENUM");

        Map<String, Object> summary = assertSingle(allPerms()
            .get("/api/v1/crm/accounts/" + accountId + "/receivable-summary"),
            "CRM_RECEIVABLE_SUMMARY_SUCCESS");
        assertEquals(0, decimal(summary.get("open_amount")).compareTo(new BigDecimal("1300000.00")));
        assertEquals(0, decimal(summary.get("overdue_amount")).compareTo(new BigDecimal("800000.00")));
        assertEquals(1, ((Number) summary.get("overdue_count")).intValue());
        assertEquals(0, decimal(summary.get("total_debit")).compareTo(new BigDecimal("1500000.00")));
        assertEquals(0, decimal(summary.get("total_credit")).compareTo(new BigDecimal("200000.00")));
        assertEquals(0, decimal(summary.get("balance")).compareTo(new BigDecimal("1300000.00")));
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> buckets = (List<Map<String, Object>>) summary.get("aging_buckets");
        assertEquals(5, buckets.size());
        assertEquals("CURRENT", buckets.get(0).get("buckets"));
        assertEquals(0, decimal(buckets.get(0).get("amount")).compareTo(new BigDecimal("500000.00")));
        assertEquals("DAYS_1_30", buckets.get(1).get("buckets"));
        assertEquals(0, decimal(buckets.get(1).get("amount")).compareTo(new BigDecimal("800000.00")));
        assertEquals(0, decimal(buckets.get(2).get("amount")).compareTo(BigDecimal.ZERO));

        Map<String, Object> ledgerPage = assertPaged(allPerms()
            .get("/api/v1/crm/accounts/" + accountId + "/receivable-ledger"),
            "CRM_RECEIVABLE_LEDGER_SUCCESS");
        assertEquals(3, ((Number) ledgerPage.get("total_items")).intValue());
        Map<String, Object> payments = assertPaged(allPerms()
            .queryParam("entry_type", "PAYMENT")
            .get("/api/v1/crm/accounts/" + accountId + "/receivable-ledger"),
            "CRM_RECEIVABLE_LEDGER_SUCCESS");
        assertEquals(1, ((Number) payments.get("total_items")).intValue());
        assertError(allPerms().queryParam("entry_type", "BAD")
            .get("/api/v1/crm/accounts/" + accountId + "/receivable-ledger"), 400,
            "CRM_INVALID_ENUM");

        Map<String, Object> tickets = assertPaged(allPerms()
            .queryParam("status", "OPEN").get("/api/v1/crm/accounts/" + accountId + "/tickets"),
            "CRM_ACCOUNT_TICKETS_SUCCESS");
        assertEquals(1, ((Number) tickets.get("total_items")).intValue());
        assertError(allPerms().queryParam("priority", "BAD")
            .get("/api/v1/crm/accounts/" + accountId + "/tickets"), 400, "CRM_INVALID_ENUM");

        Map<String, Object> activities = assertPaged(allPerms()
            .queryParam("activity_type", "NOTE")
            .get("/api/v1/crm/accounts/" + accountId + "/activities"),
            "CRM_ACCOUNT_ACTIVITY_LIST_SUCCESS");
        assertEquals(1, ((Number) activities.get("total_items")).intValue());
        assertError(allPerms().queryParam("activity_type", "BAD")
            .get("/api/v1/crm/accounts/" + accountId + "/activities"), 400, "CRM_INVALID_ENUM");
    }

    @Test
    @DisplayName("Merge: immediate when no open receivable; workflow + SoD when open receivable; approved executes")
    void mergeImmediateWorkflowAndSoD() {
        // immediate merge
        String target = createAccount("Công ty Đích Merge", null);
        String source = createAccount("Công ty Nguồn Merge", map(
            "referrer_type", "OTHER", "referrer_name", "Người giới thiệu nguồn"));
        String sourceContact = idOf(assertStatus(allPerms().body(map(
            "full_name", "Liên hệ nguồn")).post("/api/v1/crm/accounts/" + source + "/contacts"), 200));
        assertStatus(allPerms().body(map("activity_type", "NOTE", "subject", "Ghi chú nguồn"))
            .post("/api/v1/crm/accounts/" + source + "/activities"), 200);

        Map<String, Object> merged = assertSingle(allPerms().body(map(
            "source_account_id", source)).post("/api/v1/crm/accounts/" + target + "/merge"),
            "CRM_ACCOUNT_MERGED");
        assertEquals("MERGED", merged.get("status"));
        Map<String, Object> sourceAfter = assertSingle(allPerms().get("/api/v1/crm/accounts/" + source),
            "CRM_ACCOUNT_GET_SUCCESS");
        assertEquals(target, sourceAfter.get("merged_into_account_id"));
        assertEquals("INACTIVE", sourceAfter.get("status"));
        assertNotNull(sourceAfter.get("archived_at"));
        Map<String, Object> contacts = assertPaged(allPerms()
            .queryParam("account_id", target).get("/api/v1/crm/contacts"),
            "CRM_CONTACT_LIST_SUCCESS");
        assertEquals(1, ((Number) contacts.get("total_items")).intValue());
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> targetActivities = (List<Map<String, Object>>) assertPaged(allPerms()
            .get("/api/v1/crm/accounts/" + target + "/activities"),
            "CRM_ACCOUNT_ACTIVITY_LIST_SUCCESS").get("items");
        assertTrue(targetActivities.stream().anyMatch(a -> "Ghi chú nguồn".equals(a.get("subject"))));
        Map<String, Object> graph = assertSingle(allPerms()
            .queryParam("entity_type", "ACCOUNT").queryParam("entity_id", source)
            .get("/api/v1/crm/audit/lineage"), "CRM_AUDIT_LINEAGE_SUCCESS");
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> edges = (List<Map<String, Object>>) graph.get("edges");
        assertTrue(edges.stream().anyMatch(e -> source.equals(e.get("from_id"))
            && target.equals(e.get("to_id"))));
        assertNotNull(sourceContact);

        // merge with open receivable -> SoD then workflow (missing definition -> 409; bootstrap -> PENDING)
        String target2 = createAccount("Công ty Đích Nợ", null);
        String source2 = createAccount("Công ty Nguồn Nợ", null);
        insertLedger(UUID.fromString(source2), "ORDER_DELIVERED", LocalDate.now(),
            LocalDate.now().plusDays(5), new BigDecimal("300000"), BigDecimal.ZERO);

        Response sod = allPerms().body(map("source_account_id", source2))
            .post("/api/v1/crm/accounts/" + target2 + "/merge");
        assertError(sod, 403, "SOD_VIOLATION");

        Response missing = allPerms(tenantId, adminUserId).body(map("source_account_id", source2))
            .post("/api/v1/crm/accounts/" + target2 + "/merge");
        assertError(missing, 409, "CRM_WORKFLOW_DEFINITION_MISSING");
        assertEquals("crm.customer_merge",
            missing.jsonPath().getString("params.definition_key"));
        assertEquals("ACCOUNT_MERGE", missing.jsonPath().getString("params.trigger_code"));

        bootstrapWorkflow();
        Map<String, Object> pending = assertSingle(allPerms(tenantId, adminUserId)
            .body(map("source_account_id", source2))
            .post("/api/v1/crm/accounts/" + target2 + "/merge"), "CRM_ACCOUNT_MERGED");
        assertEquals("PENDING_APPROVAL", pending.get("status"));
        String instanceId = String.valueOf(pending.get("workflow_instance_id"));
        assertNotNull(pending.get("workflow_instance_id"));
        Map<String, Object> source2Pending = assertSingle(allPerms().get("/api/v1/crm/accounts/" + source2),
            "CRM_ACCOUNT_GET_SUCCESS");
        assertNull(source2Pending.get("merged_into_account_id"));
        assertEquals(1L, CrmTestDb.queryLong(
            "SELECT count(*) FROM crm_workflow_links WHERE tenant_id = ? AND entity_type = 'ACCOUNT' "
                + "AND entity_id = ? AND trigger_code = 'ACCOUNT_MERGE' AND status = 'OPEN' "
                + "AND workflow_instance_id = ?", tenantId, UUID.fromString(source2),
            UUID.fromString(instanceId)));

        // repeat call while open -> same PENDING instance (idempotent)
        Map<String, Object> pendingAgain = assertSingle(allPerms(tenantId, adminUserId)
            .body(map("source_account_id", source2))
            .post("/api/v1/crm/accounts/" + target2 + "/merge"), "CRM_ACCOUNT_MERGED");
        assertEquals("PENDING_APPROVAL", pendingAgain.get("status"));
        assertEquals(instanceId, String.valueOf(pendingAgain.get("workflow_instance_id")));

        // simulate workflow approval callback -> next merge call executes
        CrmTestDb.executeInTenant(tenantId,
            "UPDATE crm_workflow_links SET status = 'APPROVED', completed_at = now() "
                + "WHERE tenant_id = ? AND entity_id = ? AND trigger_code = 'ACCOUNT_MERGE'",
            tenantId, UUID.fromString(source2));
        Map<String, Object> executed = assertSingle(allPerms(tenantId, adminUserId)
            .body(map("source_account_id", source2))
            .post("/api/v1/crm/accounts/" + target2 + "/merge"), "CRM_ACCOUNT_MERGED");
        assertEquals("MERGED", executed.get("status"));
        Map<String, Object> source2After = assertSingle(allPerms().get("/api/v1/crm/accounts/" + source2),
            "CRM_ACCOUNT_GET_SUCCESS");
        assertEquals(target2, source2After.get("merged_into_account_id"));

        assertError(allPerms().body(map("source_account_id", target2))
            .post("/api/v1/crm/accounts/" + target2 + "/merge"), 422,
            "CRM_ACCOUNT_MERGE_INVALID");
    }

    @Test
    @DisplayName("Reassign SoD, credit-limit workflow request and tenant isolation")
    void reassignCreditLimitRequestAndTenantIsolation() {
        CrmTestDirectoryStub.addEmployee(otherActorId, "NV002", "Trần Thị B", branchId,
            departmentId, null);
        UUID targetOwner = UUID.randomUUID();
        CrmTestDirectoryStub.addEmployee(targetOwner, "NV004", "Phạm Văn D", branchId,
            departmentId, null);
        String accountId = createAccount("Công ty Phân Công", map(
            "owner_employee_id", otherActorId.toString()));
        Map<String, Object> reassigned = assertSingle(allPerms().body(map(
            "owner_employee_id", targetOwner.toString(), "reason", "điều phối lại"))
            .post("/api/v1/crm/accounts/" + accountId + "/reassign"), "CRM_ACCOUNT_REASSIGNED");
        assertEquals(targetOwner.toString(), reassigned.get("owner_employee_id"));
        assertEquals(1L, CrmTestDb.queryLong(
            "SELECT count(*) FROM crm_field_diffs WHERE tenant_id = ? AND entity_type = 'ACCOUNT' "
                + "AND entity_id = ? AND field_name = 'owner_employee_id' AND reason = 'REASSIGN'",
            tenantId, UUID.fromString(accountId)));

        String account2 = createAccount("Công ty SoD Reassign", map(
            "owner_employee_id", otherActorId.toString()));
        Response selfAssign = allPerms().body(map("owner_employee_id", actorId.toString()))
            .post("/api/v1/crm/accounts/" + account2 + "/reassign");
        assertError(selfAssign, 403, "SOD_VIOLATION");

        // credit limit request requires workflow definition
        Response missing = allPerms().body(map(
            "new_limit", 5000000, "payment_term_code", "NET45", "reason", "tăng hạn mức"))
            .post("/api/v1/crm/accounts/" + accountId + "/credit-limit-requests");
        assertError(missing, 409, "CRM_WORKFLOW_DEFINITION_MISSING");
        assertEquals("crm.credit_limit_change", missing.jsonPath().getString("params.definition_key"));
        bootstrapWorkflow();
        Map<String, Object> requested = assertSingle(allPerms().body(map(
            "new_limit", 5000000, "payment_term_code", "NET45", "reason", "tăng hạn mức"))
            .post("/api/v1/crm/accounts/" + accountId + "/credit-limit-requests"),
            "CRM_CREDIT_LIMIT_REQUESTED");
        assertEquals("PENDING_APPROVAL", requested.get("status"));
        assertNotNull(requested.get("workflow_instance_id"));
        assertEquals(0, decimal(requested.get("new_limit")).compareTo(new BigDecimal("5000000")));
        Map<String, Object> account = assertSingle(allPerms().get("/api/v1/crm/accounts/" + accountId),
            "CRM_ACCOUNT_GET_SUCCESS");
        assertEquals(0, decimal(account.get("credit_limit_pending"))
            .compareTo(new BigDecimal("5000000")));
        assertEquals(0, decimal(account.get("credit_limit")).compareTo(BigDecimal.ZERO));
        assertEquals(1L, CrmTestDb.queryLong(
            "SELECT count(*) FROM crm_approval_history WHERE tenant_id = ? AND entity_type = 'ACCOUNT' "
                + "AND entity_id = ? AND decision = 'SUBMIT'", tenantId, UUID.fromString(accountId)));
        assertError(allPerms().body(map("reason", "thiếu limit"))
            .post("/api/v1/crm/accounts/" + accountId + "/credit-limit-requests"), 400,
            "CRM_VALIDATION_FAILED");

        // tenant isolation
        UUID tenantB = UUID.randomUUID();
        UUID actorB = UUID.randomUUID();
        CrmTestDb.ensureTenant(tenantB);
        String accountB = idOf(assertStatus(allPerms(tenantB, actorB)
            .body(map("name", "Tenant B Company")).post("/api/v1/crm/accounts"), 200));
        assertError(allPerms().get("/api/v1/crm/accounts/" + accountB), 404, "CRM_ACCOUNT_NOT_FOUND");
        assertError(allPerms().body(map("name", "X")).put("/api/v1/crm/accounts/" + accountB),
            404, "CRM_ACCOUNT_NOT_FOUND");
        Map<String, Object> listA = assertPaged(allPerms().queryParam("q", "Tenant B")
            .get("/api/v1/crm/accounts"), "CRM_ACCOUNT_LIST_SUCCESS");
        assertEquals(0, ((Number) listA.get("total_items")).intValue());
        // cross-tenant referrer is rejected as not found (RLS + service validation)
        Response crossRef = allPerms().body(map(
            "name", "Công ty Cross", "referrer_type", "CUSTOMER",
            "referrer_account_id", accountB)).post("/api/v1/crm/accounts");
        assertError(crossRef, 400, "CRM_REFERRER_INVALID");
    }

    @Test
    @DisplayName("Data scope for 9 roles (OWN/TEAM/BRANCH/ALL), cross-branch isolation and Auditor read-only")
    void dataScopeAcrossRolesAndAuditorReadOnly() {
        UUID branch2 = UUID.randomUUID();
        CrmTestDirectoryStub.addBranch(branch2, "HCM", "Chi nhánh Hồ Chí Minh", false);
        UUID rep2 = otherActorId;
        UUID rep3 = UUID.randomUUID();
        UUID manager = UUID.randomUUID();
        UUID branchManager = UUID.randomUUID();
        UUID arBranch = UUID.randomUUID();
        UUID arAll = UUID.randomUUID();
        UUID cfo = UUID.randomUUID();
        UUID auditor = UUID.randomUUID();
        CrmTestDirectoryStub.addEmployee(rep2, "NV002", "Trần Thị B", branchId, departmentId,
            null);
        UUID dept2 = UUID.randomUUID();
        CrmTestDirectoryStub.addEmployee(rep3, "NV003", "Lê Văn C", branch2, dept2, null);
        CrmTestDirectoryStub.addEmployee(manager, "MGR01", "Quản lý Team", branchId, departmentId,
            null);
        CrmTestDirectoryStub.addEmployee(branchManager, "BM01", "Giám đốc chi nhánh", branchId,
            departmentId, null);
        CrmTestDirectoryStub.addEmployee(arBranch, "AR01", "Kế toán AR chi nhánh", branchId,
            departmentId, null);
        CrmTestDirectoryStub.addEmployee(arAll, "AR02", "Kế toán AR toàn công ty", null,
            departmentId, null);
        CrmTestDirectoryStub.addEmployee(cfo, "CFO01", "Giám đốc tài chính", branchId,
            departmentId, null);
        CrmTestDirectoryStub.addEmployee(auditor, "AUD01", "Kiểm toán viên", branchId,
            departmentId, null);

        String a1 = createAccount("KH Rep 1", null); // owner actor (branch1)
        String a2 = createAccount("KH Rep 2", map("owner_employee_id", rep2.toString()));
        String a3 = createAccount("KH Rep 3", map("owner_employee_id", rep3.toString(),
            "branch_id", branch2.toString()));

        // SALES_REP OWN: only own account
        Map<String, Object> repList = assertPaged(asRole(actorId, "SALES_REP", branchId)
            .get("/api/v1/crm/accounts"), "CRM_ACCOUNT_LIST_SUCCESS");
        assertEquals(1, ((Number) repList.get("total_items")).intValue());
        assertEquals(a1, ((List<Map<String, Object>>) repList.get("items")).get(0).get("id"));
        assertError(asRole(actorId, "SALES_REP", branchId).get("/api/v1/crm/accounts/" + a2),
            404, "CRM_ACCOUNT_NOT_FOUND");

        // SALES_MANAGER TEAM: same department team (a1, a2), not branch2 rep3
        Map<String, Object> mgrList = assertPaged(asRole(manager, "SALES_MANAGER", branchId)
            .get("/api/v1/crm/accounts"), "CRM_ACCOUNT_LIST_SUCCESS");
        assertEquals(2, ((Number) mgrList.get("total_items")).intValue());

        // BRANCH_MANAGER BRANCH: branch1 only (a1, a2)
        Map<String, Object> bmList = assertPaged(asRole(branchManager, "BRANCH_MANAGER", branchId)
            .get("/api/v1/crm/accounts"), "CRM_ACCOUNT_LIST_SUCCESS");
        assertEquals(2, ((Number) bmList.get("total_items")).intValue());
        assertError(asRole(branchManager, "BRANCH_MANAGER", branchId)
            .get("/api/v1/crm/accounts/" + a3), 404, "CRM_ACCOUNT_NOT_FOUND");

        // AR_ACCOUNTANT: BRANCH when branches projected, ALL when tenant-level
        Map<String, Object> arBranchList = assertPaged(asRole(arBranch, "AR_ACCOUNTANT", branchId)
            .get("/api/v1/crm/accounts"), "CRM_ACCOUNT_LIST_SUCCESS");
        assertEquals(2, ((Number) arBranchList.get("total_items")).intValue());
        Map<String, Object> arAllList = assertPaged(asRole(arAll, "AR_ACCOUNTANT")
            .get("/api/v1/crm/accounts"), "CRM_ACCOUNT_LIST_SUCCESS");
        assertEquals(3, ((Number) arAllList.get("total_items")).intValue());

        // CFO / AUDITOR: ALL
        assertEquals(3, ((Number) assertPaged(asRole(cfo, "CFO", branchId)
            .get("/api/v1/crm/accounts"), "CRM_ACCOUNT_LIST_SUCCESS").get("total_items")).intValue());
        assertEquals(3, ((Number) assertPaged(asRole(auditor, "AUDITOR")
            .get("/api/v1/crm/accounts"), "CRM_ACCOUNT_LIST_SUCCESS").get("total_items")).intValue());

        // Auditor read-only: no write permission, and SoD blocks even if permission were projected
        assertError(asRole(auditor, "AUDITOR").body(map("name", "Auditor Write"))
            .post("/api/v1/crm/accounts"), 403, "IAM_PERMISSION_DENIED_FUNCTIONAL");
        Response sodWrite = api(tenantId, auditor, allPermissions(), "AUDITOR")
            .body(map("name", "Auditor SOD Write")).post("/api/v1/crm/leads");
        assertError(sodWrite, 403, "SOD_VIOLATION");
        assertStatus(asRole(auditor, "AUDITOR").get("/api/v1/crm/audit/field-diffs"), 200);
        assertStatus(asRole(auditor, "AUDITOR").get("/api/v1/crm/accounts/" + a3), 200);
    }

    private void insertLedger(UUID accountId, String entryType, LocalDate entryDate,
                              LocalDate dueDate, BigDecimal debit, BigDecimal credit) {
        CrmTestDb.executeInTenant(tenantId,
            "INSERT INTO crm_receivable_ledger (id, tenant_id, account_id, entry_type, entry_date, "
                + "due_date, debit_amount, credit_amount, currency_code, source_type, created_by, "
                + "created_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?, 'VND', 'TEST', ?, ?)",
            UUID.randomUUID(), tenantId, accountId, entryType, java.sql.Date.valueOf(entryDate),
            java.sql.Date.valueOf(dueDate), debit, credit, actorId, OffsetDateTime.now());
    }
}
