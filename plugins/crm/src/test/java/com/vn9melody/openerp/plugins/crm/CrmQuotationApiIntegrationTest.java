package com.vn9melody.openerp.plugins.crm;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vn9melody.openerp.plugins.crm.support.CrmApiTestBase;
import com.vn9melody.openerp.plugins.crm.support.CrmTestEnv;
import com.vn9melody.openerp.plugins.crm.support.CrmTestDb;
import com.vn9melody.openerp.plugins.crm.support.CrmTestModuleEventPublisher;
import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.response.Response;
import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * TASK-808 — Price lists, quotations, versioning, discount approval workflow
 * (real workflow module via WorkflowCommandPort) and availability integration
 * tests on real PostgreSQL 16 + Redis (dedicated DB {@code openerp_test_s14_808}).
 */
@QuarkusTest
@QuarkusTestResource(value = CrmTestEnv.class, restrictToAnnotatedClass = true)
class CrmQuotationApiIntegrationTest extends CrmApiTestBase {

    @Test
    @DisplayName("Price list priority CUSTOMER > TIER > BRANCH > STANDARD, quantity breaks and item uniqueness")
    void priceListPriorityQuantityBreaksAndItems() {
        UUID sku1 = UUID.randomUUID();
        String standardId = createPriceList(map(
            "code", "STD", "name", "Bảng giá chuẩn", "applies_to", "STANDARD", "priority", 100));
        assertStatus(allPerms().body(map(
            "sku_id", sku1.toString(), "uom_code", "PCS", "unit_price", 100000))
            .post("/api/v1/crm/price-lists/" + standardId + "/items"), 200);

        String tierId = createPriceList(map(
            "code", "GOLD", "name", "Bảng giá Vàng", "applies_to", "TIER", "tier", "GOLD",
            "priority", 10));
        assertStatus(allPerms().body(map(
            "sku_id", sku1.toString(), "uom_code", "PCS", "unit_price", 90000))
            .post("/api/v1/crm/price-lists/" + tierId + "/items"), 200);

        String accountId = createAccount("Công ty Giá", map("tier", "GOLD"));
        // TIER wins over STANDARD while no customer-specific list exists yet
        Map<String, Object> tierQuote = createQuotation(accountId, List.of(line(sku1, 1, null, null, null)));
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> tierLines = (List<Map<String, Object>>) tierQuote.get("lines");
        assertEquals(0, decimal(tierLines.get(0).get("unit_price")).compareTo(new BigDecimal("90000")));

        String customerListId = createPriceList(map(
            "code", "CUST-GIA", "name", "Bảng giá riêng", "applies_to", "CUSTOMER",
            "customer_id", accountId, "priority", 100));
        assertStatus(allPerms().body(map(
            "sku_id", sku1.toString(), "uom_code", "PCS", "unit_price", 80000))
            .post("/api/v1/crm/price-lists/" + customerListId + "/items"), 200);
        assertStatus(allPerms().body(map(
            "sku_id", sku1.toString(), "uom_code", "PCS", "unit_price", 70000, "min_qty", 10))
            .post("/api/v1/crm/price-lists/" + customerListId + "/items"), 200);

        // duplicate item (same sku/uom/min_qty) -> 409
        assertError(allPerms().body(map(
            "sku_id", sku1.toString(), "uom_code", "pcs", "unit_price", 65000, "min_qty", 10))
            .post("/api/v1/crm/price-lists/" + customerListId + "/items"), 409,
            "CRM_PRICE_LIST_ITEM_DUPLICATE");

        // explicit account price list wins (customer-specific)
        assertStatus(allPerms().body(map("price_list_id", customerListId))
            .put("/api/v1/crm/accounts/" + accountId), 200);
        Map<String, Object> customerQuote = createQuotation(accountId, List.of(line(sku1, 1, null, null, null)));
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> customerLines = (List<Map<String, Object>>) customerQuote.get("lines");
        assertEquals(0, decimal(customerLines.get(0).get("unit_price")).compareTo(new BigDecimal("80000")));

        // quantity break picks the highest min_qty <= qty
        Map<String, Object> bulkQuote = createQuotation(accountId, List.of(line(sku1, 10, null, null, null)));
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> bulkLines = (List<Map<String, Object>>) bulkQuote.get("lines");
        assertEquals(0, decimal(bulkLines.get(0).get("unit_price")).compareTo(new BigDecimal("70000")));

        // invalid price list creation
        assertError(allPerms().body(map("code", "BAD1", "name", "Bad", "applies_to", "CUSTOMER"))
            .post("/api/v1/crm/price-lists"), 400, "CRM_VALIDATION_FAILED");
        assertError(allPerms().body(map("code", "BAD2", "name", "Bad", "applies_to", "TIER"))
            .post("/api/v1/crm/price-lists"), 400, "CRM_VALIDATION_FAILED");
        assertError(allPerms().body(map("code", "BAD3", "name", "Bad", "applies_to", "NOPE"))
            .post("/api/v1/crm/price-lists"), 400, "CRM_INVALID_ENUM");

        // list / detail / items / update / archive
        Map<String, Object> list = assertPaged(allPerms()
            .queryParam("applies_to", "CUSTOMER").queryParam("is_active", true)
            .get("/api/v1/crm/price-lists"), "CRM_PRICE_LIST_LIST_SUCCESS");
        assertEquals(1, ((Number) list.get("total_items")).intValue());
        assertError(allPerms().queryParam("applies_to", "BAD").get("/api/v1/crm/price-lists"), 400,
            "CRM_INVALID_ENUM");
        Map<String, Object> detail = assertSingle(allPerms().get("/api/v1/crm/price-lists/"
            + customerListId), "CRM_PRICE_LIST_GET_SUCCESS");
        assertEquals(2, ((Number) detail.get("items_count")).intValue());
        Map<String, Object> items = assertPaged(allPerms()
            .queryParam("sku_id", sku1.toString())
            .get("/api/v1/crm/price-lists/" + customerListId + "/items"),
            "CRM_PRICE_LIST_ITEM_LIST_SUCCESS");
        assertEquals(2, ((Number) items.get("total_items")).intValue());
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> itemList = (List<Map<String, Object>>) items.get("items");
        String bulkItemId = String.valueOf(itemList.stream()
            .filter(i -> decimal(i.get("min_qty")).compareTo(new BigDecimal("10")) == 0)
            .findFirst().orElseThrow().get("id"));
        Map<String, Object> itemUpdated = assertSingle(allPerms().body(map("unit_price", 68000))
            .put("/api/v1/crm/price-lists/" + customerListId + "/items/" + bulkItemId),
            "CRM_PRICE_LIST_ITEM_UPDATED");
        assertEquals(0, decimal(itemUpdated.get("unit_price")).compareTo(new BigDecimal("68000")));
        assertStatus(allPerms().delete("/api/v1/crm/price-lists/" + customerListId + "/items/"
            + bulkItemId), 200);
        assertStatus(allPerms().delete("/api/v1/crm/price-lists/" + customerListId + "/items/"
            + bulkItemId), 200);
        assertStatus(allPerms().body(map("name", "Bảng giá riêng 2"))
            .put("/api/v1/crm/price-lists/" + customerListId), 200);
        assertStatus(allPerms().delete("/api/v1/crm/price-lists/" + customerListId), 200);
        assertEquals(Boolean.FALSE, assertSingle(allPerms().get("/api/v1/crm/price-lists/"
            + customerListId), "CRM_PRICE_LIST_GET_SUCCESS").get("is_active"));
        assertError(allPerms().get("/api/v1/crm/price-lists/" + UUID.randomUUID()), 404,
            "CRM_PRICE_LIST_NOT_FOUND");
    }

    @Test
    @DisplayName("Quotation totals, availability from real inventory rows, validation and direct path Q1")
    void quotationCreateTotalsAvailabilityAndValidation() {
        UUID sku1 = UUID.randomUUID();
        UUID sku2 = UUID.randomUUID();
        CrmTestDb.seedInventory(tenantId, branchId, sku1, "SKU-Q1", "PCS", new BigDecimal("25"));
        String accountId = createAccount("Công ty Báo Giá", null);

        Map<String, Object> body = map(
            "account_id", accountId,
            "currency_code", "VND",
            "valid_until", "2027-01-31",
            "lines", List.of(
                line(sku1, 2, 100000, 10, 8),
                line(sku2, 1, 50000, 0, 10)));
        Response created = allPerms().body(body).post("/api/v1/crm/quotations");
        Map<String, Object> quote = assertSingle(created, "CRM_QUOTATION_CREATED");
        String quoteId = String.valueOf(quote.get("id"));
        assertTrue(String.valueOf(quote.get("quotation_no")).startsWith("QUO-"));
        assertEquals("DRAFT", quote.get("status"));
        assertEquals("CUSTOMER", quote.get("source_type"));
        assertEquals(accountId, quote.get("source_ref_id"));
        assertEquals(0, decimal(quote.get("subtotal")).compareTo(new BigDecimal("250000.00")));
        assertEquals(0, decimal(quote.get("discount_total")).compareTo(new BigDecimal("20000.00")));
        assertEquals(0, decimal(quote.get("tax_total")).compareTo(new BigDecimal("19400.00")));
        assertEquals(0, decimal(quote.get("grand_total")).compareTo(new BigDecimal("249400.00")));
        assertEquals("VND", quote.get("currency_code"));

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> lines = (List<Map<String, Object>>) quote.get("lines");
        assertEquals(2, lines.size());
        Map<String, Object> line1 = lines.get(0);
        assertEquals(1, ((Number) line1.get("line_no")).intValue());
        assertEquals(0, decimal(line1.get("line_subtotal")).compareTo(new BigDecimal("200000.00")));
        assertEquals(0, decimal(line1.get("discount_amount")).compareTo(new BigDecimal("20000.00")));
        assertEquals(0, decimal(line1.get("line_total")).compareTo(new BigDecimal("194400.00")));
        assertEquals(0, decimal(line1.get("available_qty")).compareTo(new BigDecimal("25")));
        Map<String, Object> line2 = lines.get(1);
        assertEquals(0, decimal(line2.get("available_qty")).compareTo(BigDecimal.ZERO));

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> versions = (List<Map<String, Object>>) quote.get("versions");
        assertEquals(1, versions.size());
        assertEquals(1, ((Number) versions.get(0).get("version_no")).intValue());
        assertEquals(Boolean.TRUE, versions.get(0).get("is_current"));

        // direct path Q1 audit + activity on account
        assertEquals(1L, CrmTestDb.queryLong(
            "SELECT count(*) FROM crm_field_diffs WHERE tenant_id = ? AND entity_type = 'ACCOUNT' "
                + "AND entity_id = ? AND field_name = 'direct_sales' AND reason = 'DIRECT_SALES_Q1'",
            tenantId, UUID.fromString(accountId)));
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> accountActivities = (List<Map<String, Object>>) assertPaged(allPerms()
            .get("/api/v1/crm/accounts/" + accountId + "/activities"),
            "CRM_ACCOUNT_ACTIVITY_LIST_SUCCESS").get("items");
        assertTrue(accountActivities.stream().anyMatch(a -> "DIRECT_SALES".equals(a.get("activity_type"))));

        // validation
        assertError(allPerms().body(map("account_id", accountId, "lines", List.of()))
            .post("/api/v1/crm/quotations"), 400, "CRM_VALIDATION_FAILED");
        assertError(allPerms().body(map("account_id", accountId,
            "lines", List.of(line(sku1, 0, 100000, 0, 0))))
            .post("/api/v1/crm/quotations"), 400, "CRM_VALIDATION_FAILED");
        assertError(allPerms().body(map("account_id", accountId,
            "lines", List.of(line(sku1, 1, 100000, 150, 0))))
            .post("/api/v1/crm/quotations"), 400, "CRM_VALIDATION_FAILED");
        assertError(allPerms().body(map("account_id", accountId,
            "lines", List.of(line(sku2, 1, null, null, null))))
            .post("/api/v1/crm/quotations"), 400, "CRM_VALIDATION_FAILED");

        // idempotent create by key
        String idem = "quo-create-" + UUID.randomUUID();
        Map<String, Object> idemBody = map("account_id", accountId, "idempotency_key", idem,
            "lines", List.of(line(sku1, 1, 100000, 0, 0)));
        String firstId = idOf(assertStatus(allPerms().body(idemBody).post("/api/v1/crm/quotations"), 200));
        String secondId = idOf(assertStatus(allPerms().body(idemBody).post("/api/v1/crm/quotations"), 200));
        assertEquals(firstId, secondId);
        assertEquals(1L, CrmTestDb.queryLong(
            "SELECT count(*) FROM crm_quotations WHERE tenant_id = ? AND id = ?",
            tenantId, UUID.fromString(firstId)));

        // list contract + invalid filters
        Map<String, Object> list = assertPaged(allPerms()
            .queryParam("account_id", accountId).queryParam("status", "DRAFT")
            .get("/api/v1/crm/quotations"), "CRM_QUOTATION_LIST_SUCCESS");
        assertEquals(2, ((Number) list.get("total_items")).intValue());
        assertEquals(100, ((Number) assertPaged(allPerms().get("/api/v1/crm/quotations"),
            "CRM_QUOTATION_LIST_SUCCESS").get("size")).intValue());
        assertError(allPerms().queryParam("status", "BAD").get("/api/v1/crm/quotations"), 400,
            "CRM_INVALID_ENUM");
        assertError(allPerms().queryParam("size", 33).get("/api/v1/crm/quotations"), 400,
            "CRM_INVALID_PAGE_SIZE");
        assertError(allPerms().queryParam("sort", "account").get("/api/v1/crm/quotations"), 400,
            "CRM_UNSUPPORTED_SORT");

        // update draft lines -> totals recalculated; replace lines on current version
        Map<String, Object> updated = assertSingle(allPerms().body(map(
            "valid_until", "2027-02-15",
            "lines", List.of(line(sku1, 1, 100000, 0, 10))))
            .put("/api/v1/crm/quotations/" + quoteId), "CRM_QUOTATION_UPDATED");
        assertEquals("2027-02-15", updated.get("valid_until"));
        assertEquals(0, decimal(updated.get("grand_total")).compareTo(new BigDecimal("110000.00")));
        String versionId = String.valueOf(updated.get("current_version_id"));
        Map<String, Object> replaced = assertSingle(allPerms().body(map(
            "lines", List.of(line(sku1, 3, 100000, 0, 0))))
            .put("/api/v1/crm/quotations/" + quoteId + "/versions/" + versionId + "/lines"),
            "CRM_QUOTATION_LINES_REPLACED");
        assertEquals(0, decimal(replaced.get("grand_total")).compareTo(new BigDecimal("300000.00")));
        assertEquals(1, ((List<?>) replaced.get("lines")).size());

        // tenant isolation
        UUID tenantB = UUID.randomUUID();
        CrmTestDb.ensureTenant(tenantB);
        assertError(allPerms(tenantB, UUID.randomUUID()).body(map(
            "account_id", accountId, "lines", List.of(line(sku1, 1, 100000, 0, 0))))
            .post("/api/v1/crm/quotations"), 404, "CRM_ACCOUNT_NOT_FOUND");
        assertError(allPerms(tenantB, UUID.randomUUID()).get("/api/v1/crm/quotations/" + quoteId),
            404, "CRM_QUOTATION_NOT_FOUND");
        assertError(allPerms().get("/api/v1/crm/quotations/" + UUID.randomUUID()), 404,
            "CRM_QUOTATION_NOT_FOUND");
    }

    @Test
    @DisplayName("Versioning immutable, auto-approve below threshold, discount workflow approve/reject and SoD")
    void versioningImmutableDiscountWorkflowAndApproval() {
        assertStatus(allPerms().body(map(
            "discount_approval_threshold_pct", 10)).put("/api/v1/crm/settings"), 200);
        UUID sku1 = UUID.randomUUID();
        String accountId = createAccount("Công ty Duyệt Giá", null);

        // --- below/equal threshold -> auto APPROVED
        Map<String, Object> quote = createQuotation(accountId,
            List.of(line(sku1, 1, 100000, 10, 0)));
        String quoteId = String.valueOf(quote.get("id"));
        Map<String, Object> submitted = assertSingle(allPerms().body(map())
            .post("/api/v1/crm/quotations/" + quoteId + "/submit"), "CRM_QUOTATION_SUBMITTED");
        assertEquals("APPROVED", submitted.get("status"));
        assertEquals(1L, CrmTestDb.queryLong(
            "SELECT count(*) FROM crm_approval_history WHERE tenant_id = ? AND entity_type = 'QUOTATION' "
                + "AND entity_id = ? AND decision = 'APPROVE' AND comment = 'AUTO_APPROVED_BELOW_THRESHOLD'",
            tenantId, UUID.fromString(quoteId)));
        String v1Id = String.valueOf(submitted.get("current_version_id"));
        Map<String, Object> v1 = assertSingle(allPerms().get("/api/v1/crm/quotations/" + quoteId
            + "/versions/" + v1Id), "CRM_QUOTATION_VERSION_GET_SUCCESS");
        assertEquals("APPROVED", v1.get("status"));
        assertEquals(actorId.toString(), v1.get("approved_by"));
        assertNotNull(v1.get("approved_at"));

        // immutable once approved
        assertError(allPerms().body(map("valid_until", "2027-03-01"))
            .put("/api/v1/crm/quotations/" + quoteId), 409, "CRM_QUOTATION_IMMUTABLE");
        assertError(allPerms().delete("/api/v1/crm/quotations/" + quoteId), 409,
            "CRM_QUOTATION_IMMUTABLE");
        assertStatus(allPerms().body(map("lines", List.of(line(sku1, 1, 100000, 0, 0))))
            .put("/api/v1/crm/quotations/" + quoteId + "/versions/" + v1Id + "/lines"), 409);
        assertError(allPerms().get("/api/v1/crm/quotations/" + quoteId + "/versions/"
            + UUID.randomUUID()), 404, "CRM_QUOTATION_VERSION_NOT_FOUND");

        // accept approved quotation
        Map<String, Object> accepted = assertSingle(allPerms().body(map("note", "khách đồng ý"))
            .post("/api/v1/crm/quotations/" + quoteId + "/accept"), "CRM_QUOTATION_ACCEPTED");
        assertEquals("ACCEPTED", accepted.get("status"));
        assertStatus(allPerms().body(map("note", "lần 2")).post("/api/v1/crm/quotations/" + quoteId
            + "/accept"), 200);
        assertError(allPerms().body(map("note", "lần 3")).put("/api/v1/crm/quotations/" + quoteId),
            409, "CRM_QUOTATION_IMMUTABLE");

        // --- revision v2 with 20% discount -> immutable v1 superseded, current v2 DRAFT
        String revisionKey = "rev-" + UUID.randomUUID();
        Map<String, Object> revisionBody = map(
            "revision_reason", "Khách yêu cầu chiết khấu 20%",
            "idempotency_key", revisionKey,
            "lines", List.of(line(sku1, 1, 100000, 20, 0)));
        Response revisionResp = allPerms().body(revisionBody)
            .post("/api/v1/crm/quotations/" + quoteId + "/revisions");
        Map<String, Object> v2 = assertSingle(revisionResp, "CRM_QUOTATION_REVISED");
        String v2Id = String.valueOf(v2.get("id"));
        assertEquals(2, ((Number) v2.get("version_no")).intValue());
        assertEquals("DRAFT", v2.get("status"));
        assertEquals(Boolean.TRUE, v2.get("is_current"));
        assertEquals(0, decimal(v2.get("grand_total")).compareTo(new BigDecimal("80000.00")));
        // idempotent replay of revision
        Map<String, Object> v2Replay = assertSingle(allPerms().body(revisionBody)
            .post("/api/v1/crm/quotations/" + quoteId + "/revisions"), "CRM_QUOTATION_REVISED");
        assertEquals(v2Id, v2Replay.get("id"));
        Map<String, Object> v1After = assertSingle(allPerms().get("/api/v1/crm/quotations/" + quoteId
            + "/versions/" + v1Id), "CRM_QUOTATION_VERSION_GET_SUCCESS");
        assertEquals("SUPERSEDED", v1After.get("status"));
        assertEquals(Boolean.FALSE, v1After.get("is_current"));
        List<Map<String, Object>> versionList = assertList(allPerms()
            .get("/api/v1/crm/quotations/" + quoteId + "/versions"),
            "CRM_QUOTATION_VERSION_LIST_SUCCESS");
        assertEquals(2, versionList.size());
        assertEquals(1, CrmTestModuleEventPublisher.events(tenantId, "crm.quotation.revised").size());
        Map<String, Object> quoteAfterRevision = assertSingle(allPerms().get("/api/v1/crm/quotations/"
            + quoteId), "CRM_QUOTATION_GET_SUCCESS");
        assertEquals("DRAFT", quoteAfterRevision.get("status"));
        assertEquals(v2Id, quoteAfterRevision.get("current_version_id"));

        // --- submit v2 above threshold without workflow definition -> 409, no partial write
        Response missing = allPerms().body(map("note", "cần duyệt chiết khấu"))
            .post("/api/v1/crm/quotations/" + quoteId + "/submit");
        assertError(missing, 409, "CRM_WORKFLOW_DEFINITION_MISSING");
        assertEquals("crm.discount_approval", missing.jsonPath().getString("params.definition_key"));
        assertEquals("DISCOUNT_APPROVAL", missing.jsonPath().getString("params.trigger_code"));
        Map<String, Object> stillDraft = assertSingle(allPerms().get("/api/v1/crm/quotations/" + quoteId),
            "CRM_QUOTATION_GET_SUCCESS");
        assertEquals("DRAFT", stillDraft.get("status"));
        assertEquals(0L, CrmTestDb.queryLong(
            "SELECT count(*) FROM crm_workflow_links WHERE tenant_id = ? AND entity_type = 'QUOTATION' "
                + "AND entity_id = ?", tenantId, UUID.fromString(quoteId)));

        // --- bootstrap real workflow definitions -> submit opens workflow instance
        bootstrapWorkflow();
        String submitKey = "sub-" + UUID.randomUUID();
        Map<String, Object> pending = assertSingle(allPerms().body(map(
            "note", "cần duyệt chiết khấu", "idempotency_key", submitKey))
            .post("/api/v1/crm/quotations/" + quoteId + "/submit"), "CRM_QUOTATION_SUBMITTED");
        assertEquals("PENDING_APPROVAL", pending.get("status"));
        // idempotent replay returns detail even while pending
        assertEquals("PENDING_APPROVAL", assertSingle(allPerms().body(map(
            "note", "cần duyệt chiết khấu", "idempotency_key", submitKey))
            .post("/api/v1/crm/quotations/" + quoteId + "/submit"), "CRM_QUOTATION_SUBMITTED")
            .get("status"));
        assertError(allPerms().body(map("note", "lần nữa"))
            .post("/api/v1/crm/quotations/" + quoteId + "/submit"), 409,
            "CRM_QUOTATION_IMMUTABLE");
        String instanceId = CrmTestDb.queryString(
            "SELECT workflow_instance_id::text FROM crm_workflow_links WHERE tenant_id = ? "
                + "AND entity_type = 'QUOTATION' AND entity_id = ? AND status = 'OPEN'",
            tenantId, UUID.fromString(quoteId));
        assertNotNull(instanceId);
        assertEquals("crm.discount_approval", CrmTestDb.queryString(
            "SELECT definition_key FROM crm_workflow_links WHERE tenant_id = ? AND entity_id = ?",
            tenantId, UUID.fromString(quoteId)));
        assertEquals(1L, CrmTestDb.queryLong(
            "SELECT count(*) FROM crm_approval_history WHERE tenant_id = ? AND entity_type = 'QUOTATION' "
                + "AND entity_id = ? AND decision = 'SUBMIT'", tenantId, UUID.fromString(quoteId)));
        String taskId = CrmTestDb.queryString(
            "SELECT id::text FROM plg_workflow_tasks WHERE tenant_id = ? AND instance_id = ? "
                + "AND status = 'PENDING' ORDER BY created_at LIMIT 1", tenantId,
            UUID.fromString(instanceId));
        assertNotNull(taskId, "workflow task must exist for the approval");

        // SoD: owner/creator cannot approve own quotation
        Response sod = allPerms().body(map(
            "task_id", taskId, "action", "APPROVE", "comment", "tự duyệt"))
            .post("/api/v1/crm/quotations/" + quoteId + "/approval-action");
        assertError(sod, 403, "SOD_VIOLATION");

        // approver (different user) approves -> APPROVED + history + event
        Map<String, Object> approved = assertSingle(allPerms(tenantId, adminUserId).body(map(
            "task_id", taskId, "action", "APPROVE", "comment", "Đồng ý chiết khấu"))
            .post("/api/v1/crm/quotations/" + quoteId + "/approval-action"),
            "CRM_QUOTATION_APPROVAL_ACTION_SUCCESS");
        assertEquals("APPROVED", approved.get("status"));
        Map<String, Object> v2Approved = assertSingle(allPerms().get("/api/v1/crm/quotations/" + quoteId
            + "/versions/" + v2Id), "CRM_QUOTATION_VERSION_GET_SUCCESS");
        assertEquals("APPROVED", v2Approved.get("status"));
        assertEquals(adminUserId.toString(), v2Approved.get("approved_by"));
        assertNotNull(v2Approved.get("approved_at"));
        assertEquals(1L, CrmTestDb.queryLong(
            "SELECT count(*) FROM crm_approval_history WHERE tenant_id = ? AND entity_type = 'QUOTATION' "
                + "AND entity_id = ? AND decision = 'APPROVE' AND actor_id = ?",
            tenantId, UUID.fromString(quoteId), adminUserId));
        assertEquals(1, CrmTestModuleEventPublisher.events(tenantId, "crm.quotation.approved").size());
        assertEquals("APPROVED", CrmTestDb.queryString(
            "SELECT status FROM crm_workflow_links WHERE tenant_id = ? AND entity_id = ? "
                + "AND workflow_instance_id = ?", tenantId, UUID.fromString(quoteId),
            UUID.fromString(instanceId)));
        assertStatus(allPerms().body(map("note", "ok")).post("/api/v1/crm/quotations/" + quoteId
            + "/accept"), 200);

        // --- reject flow
        Map<String, Object> quote2 = createQuotation(accountId,
            List.of(line(sku1, 1, 100000, 30, 0)));
        String quote2Id = String.valueOf(quote2.get("id"));
        assertStatus(allPerms().body(map("note", "duyệt 30%"))
            .post("/api/v1/crm/quotations/" + quote2Id + "/submit"), 200);
        String instance2 = CrmTestDb.queryString(
            "SELECT workflow_instance_id::text FROM crm_workflow_links WHERE tenant_id = ? "
                + "AND entity_type = 'QUOTATION' AND entity_id = ? AND status = 'OPEN'",
            tenantId, UUID.fromString(quote2Id));
        String task2 = CrmTestDb.queryString(
            "SELECT id::text FROM plg_workflow_tasks WHERE tenant_id = ? AND instance_id = ? "
                + "AND status = 'PENDING' ORDER BY created_at LIMIT 1", tenantId,
            UUID.fromString(instance2));
        assertError(allPerms(tenantId, adminUserId).body(map(
            "task_id", task2, "action", "REJECT"))
            .post("/api/v1/crm/quotations/" + quote2Id + "/approval-action"), 400,
            "CRM_VALIDATION_FAILED");
        Map<String, Object> rejected = assertSingle(allPerms(tenantId, adminUserId).body(map(
            "task_id", task2, "action", "REJECT", "comment", "Chiết khấu quá cao"))
            .post("/api/v1/crm/quotations/" + quote2Id + "/approval-action"),
            "CRM_QUOTATION_APPROVAL_ACTION_SUCCESS");
        assertEquals("REJECTED", rejected.get("status"));
        assertEquals(1L, CrmTestDb.queryLong(
            "SELECT count(*) FROM crm_approval_history WHERE tenant_id = ? AND entity_type = 'QUOTATION' "
                + "AND entity_id = ? AND decision = 'REJECT'", tenantId, UUID.fromString(quote2Id)));
        assertError(allPerms().body(map("note", "accept rejected"))
            .post("/api/v1/crm/quotations/" + quote2Id + "/accept"), 409,
            "CRM_QUOTATION_NOT_APPROVED");
        assertError(allPerms().body(map("task_id", task2, "action", "MAYBE"))
            .post("/api/v1/crm/quotations/" + quote2Id + "/approval-action"), 400,
            "CRM_INVALID_ENUM");
        assertError(allPerms().body(map("task_id", task2, "action", "APPROVE"))
            .post("/api/v1/crm/quotations/" + quote2Id + "/approval-action"), 409,
            "CRM_QUOTATION_INVALID_STATE");
        assertStatus(allPerms().delete("/api/v1/crm/quotations/" + quote2Id), 200);

        // draft accept -> not approved; draft archive allowed
        Map<String, Object> draft = createQuotation(accountId, List.of(line(sku1, 1, 100000, 0, 0)));
        String draftId = String.valueOf(draft.get("id"));
        assertError(allPerms().body(map("note", "x")).post("/api/v1/crm/quotations/" + draftId
            + "/accept"), 409, "CRM_QUOTATION_NOT_APPROVED");
        assertStatus(allPerms().delete("/api/v1/crm/quotations/" + draftId), 200);
    }

    // ------------------------------------------------------------------
    // Fixtures
    // ------------------------------------------------------------------

    private static Map<String, Object> line(UUID skuId, Number qty, Number unitPrice,
                                            Number discountPct, Number taxRate) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("sku_id", skuId.toString());
        map.put("qty", qty);
        if (unitPrice != null) map.put("unit_price", unitPrice);
        if (discountPct != null) map.put("discount_pct", discountPct);
        if (taxRate != null) map.put("tax_rate", taxRate);
        return map;
    }

    private String createPriceList(Map<String, Object> body) {
        Response response = allPerms().body(body).post("/api/v1/crm/price-lists");
        return idOf(assertStatus(response, 200));
    }

    private Map<String, Object> createQuotation(String accountId, List<Map<String, Object>> lines) {
        Response response = allPerms().body(map("account_id", accountId, "lines", lines))
            .post("/api/v1/crm/quotations");
        return assertSingle(response, "CRM_QUOTATION_CREATED");
    }
}
