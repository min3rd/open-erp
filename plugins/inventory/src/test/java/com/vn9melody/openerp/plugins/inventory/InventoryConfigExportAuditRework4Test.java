package com.vn9melody.openerp.plugins.inventory;

import static io.restassured.RestAssured.given;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vn9melody.openerp.plugins.inventory.support.InventoryApiTestBase;
import com.vn9melody.openerp.plugins.inventory.support.TestDb;
import com.vn9melody.openerp.plugins.inventory.support.TestDirectoryStub;
import com.vn9melody.openerp.plugins.inventory.support.TestTenantContextFilter;
import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** DES-API §5.7/§5.9/§5.10 — config policy, near-expiry, XNT export CSV/413, audit read filters. */
@QuarkusTest
@QuarkusTestResource(InventoryTestEnv.class)
class InventoryConfigExportAuditRework4Test extends InventoryApiTestBase {

    private RequestSpecification rawApi(String... permissions) {
        return given()
            .contentType("application/json")
            .header(TestTenantContextFilter.TENANT_HEADER, tenantId.toString())
            .header(TestTenantContextFilter.USER_HEADER, actorId.toString())
            .header(TestTenantContextFilter.PERMISSIONS_HEADER, String.join(",", permissions));
    }

    @Test
    void configDefaultsValidationSoDMergeAndAudit() {
        TestDirectoryStub.setUserNames(Map.of(actorId, "Config Actor"));
        Response defaults = api(ALL).get("/api/v1/inventory/config");
        assertStatus(defaults, 200);
        assertEquals("INV_CONFIG_GET_SUCCESS", defaults.jsonPath().getString("code"));
        assertEquals("AVCO", defaults.jsonPath().getString("data.costing_method"));
        assertEquals(Boolean.FALSE, defaults.jsonPath().getBoolean("data.allow_negative_default"));
        assertEquals(Boolean.FALSE, defaults.jsonPath().getBoolean("data.require_qc_default"));
        assertEquals(7, defaults.jsonPath().getInt("data.near_expiry_days"));
        assertEquals(3, defaults.jsonPath().getInt("data.stale_transit_days"));
        assertTrue(defaults.jsonPath().get("data.near_expiry_days") instanceof Number);

        Response negativeNear = api(ALL).body(map("near_expiry_days", -1))
            .put("/api/v1/inventory/config");
        assertError(negativeNear, 400, "INV_VALIDATION_REQUIRED");
        assertEquals("near_expiry_days", negativeNear.jsonPath().getString("errors[0].field"));
        assertEquals(0, negativeNear.jsonPath().getInt("params.min"));
        assertEquals(365, negativeNear.jsonPath().getInt("params.max"));
        Response tooLargeNear = api(ALL).body(map("near_expiry_days", 366))
            .put("/api/v1/inventory/config");
        assertError(tooLargeNear, 400, "INV_VALIDATION_REQUIRED");
        assertEquals("near_expiry_days", tooLargeNear.jsonPath().getString("errors[0].field"));
        Response staleZero = api(ALL).body(map("stale_transit_days", 0))
            .put("/api/v1/inventory/config");
        assertError(staleZero, 400, "INV_VALIDATION_REQUIRED");
        assertEquals("stale_transit_days", staleZero.jsonPath().getString("errors[0].field"));
        assertEquals(1, staleZero.jsonPath().getInt("params.min"));
        assertEquals(365, staleZero.jsonPath().getInt("params.max"));
        Response staleTooLarge = api(ALL).body(map("stale_transit_days", 366))
            .put("/api/v1/inventory/config");
        assertError(staleTooLarge, 400, "INV_VALIDATION_REQUIRED");
        assertEquals("stale_transit_days", staleTooLarge.jsonPath().getString("errors[0].field"));

        // Costing method change by same actor is SoD-rejected and leaves config/audit untouched
        Response costingSod = api(ALL).body(map("costing_method", "FIFO"))
            .put("/api/v1/inventory/config");
        assertError(costingSod, 403, "SOD_VIOLATION");
        assertEquals(actorId.toString(), costingSod.jsonPath().getString("params.actor_id"));
        assertEquals(actorId.toString(), costingSod.jsonPath().getString("params.maker_id"));
        assertEquals("AVCO", api(ALL).get("/api/v1/inventory/config")
            .jsonPath().getString("data.costing_method"));
        assertTrue(api(ALL).queryParam("entity_type", "CONFIG")
            .get("/api/v1/inventory/audit").jsonPath().getList("data.items").isEmpty());

        Response updated = api(ALL).body(map("costing_method", "AVCO",
            "allow_negative_default", true, "near_expiry_days", 14))
            .put("/api/v1/inventory/config");
        assertStatus(updated, 200);
        assertEquals("INV_CONFIG_UPDATED", updated.jsonPath().getString("code"));
        assertEquals("AVCO", updated.jsonPath().getString("data.costing_method"));
        assertEquals(Boolean.TRUE, updated.jsonPath().getBoolean("data.allow_negative_default"));
        assertEquals(Boolean.FALSE, updated.jsonPath().getBoolean("data.require_qc_default"));
        assertEquals(14, updated.jsonPath().getInt("data.near_expiry_days"));
        assertEquals(3, updated.jsonPath().getInt("data.stale_transit_days"));

        Response fetched = api(ALL).get("/api/v1/inventory/config");
        assertEquals(Boolean.TRUE, fetched.jsonPath().getBoolean("data.allow_negative_default"));
        assertEquals(14, fetched.jsonPath().getInt("data.near_expiry_days"));

        Response overview = api("inventory:stock:read", "inventory:config:manage")
            .get("/api/v1/inventory/workspace/overview");
        Map<String, Object> policy = overview.jsonPath().getMap("data.policy");
        assertEquals(Boolean.TRUE, policy.get("configured"));
        assertEquals(14, ((Number) policy.get("near_expiry_days")).intValue());
        assertEquals(Boolean.TRUE, policy.get("allow_negative_default"));

        Response merged = api(ALL).body(map("require_qc_default", true, "stale_transit_days", 10))
            .put("/api/v1/inventory/config");
        assertStatus(merged, 200);
        assertEquals(14, merged.jsonPath().getInt("data.near_expiry_days"));
        assertEquals(Boolean.TRUE, merged.jsonPath().getBoolean("data.allow_negative_default"));
        assertEquals(Boolean.TRUE, merged.jsonPath().getBoolean("data.require_qc_default"));
        assertEquals(10, merged.jsonPath().getInt("data.stale_transit_days"));

        Response audit = api(ALL).queryParam("entity_type", "CONFIG")
            .queryParam("entity_id", tenantId).get("/api/v1/inventory/audit");
        assertStatus(audit, 200);
        List<Map<String, Object>> rows = audit.jsonPath().getList("data.items");
        assertEquals(2, rows.size(), audit.asString());
        Map<String, Object> newest = rows.get(0);
        assertEquals("UPDATE", newest.get("action"));
        assertEquals("CONFIG", newest.get("entity_type"));
        assertEquals(tenantId.toString(), newest.get("entity_id"));
        assertEquals("Config Actor", newest.get("actor"));
        assertEquals(actorId.toString(), newest.get("actor_id"));
        assertEquals(10, ((Number) ((Map<?, ?>) newest.get("after_data"))
            .get("stale_transit_days")).intValue());
        assertEquals(3, ((Number) ((Map<?, ?>) newest.get("before_data"))
            .get("stale_transit_days")).intValue());
        Map<String, Object> oldest = rows.get(1);
        assertEquals(7, ((Number) ((Map<?, ?>) oldest.get("before_data"))
            .get("near_expiry_days")).intValue());
        assertEquals(14, ((Number) ((Map<?, ?>) oldest.get("after_data"))
            .get("near_expiry_days")).intValue());
    }

    @Test
    void nearExpiryBalancesUseConfiguredDays() {
        UUID wh = createWarehouse("W-NE", "NONE", "PHYSICAL", null, false);
        SkuRef sku = createSku("NE-SKU-1", null, "Near expiry item", "LOT_EXPIRY", null);
        receiveStock(wh, sku, new BigDecimal("1"), new BigDecimal("10"), null, "NE-10",
            LocalDate.now().plusDays(10));
        receiveStock(wh, sku, new BigDecimal("1"), new BigDecimal("10"), null, "NE-20",
            LocalDate.now().plusDays(20));
        receiveStock(wh, sku, new BigDecimal("1"), new BigDecimal("10"), null, "NE-EXP",
            LocalDate.now().minusDays(1));

        Response all = api(ALL).queryParam("warehouse_id", wh).get("/api/v1/inventory/stock-balances");
        assertStatus(all, 200);
        assertEquals(3, all.jsonPath().getInt("data.total_items"));
        assertEquals("NE-SKU-1", all.jsonPath().getString("data.items[0].sku_code"));
        assertEquals("W-NE", all.jsonPath().getString("data.items[0].warehouse_code"));

        Response defaultNear = api(ALL).queryParam("warehouse_id", wh)
            .queryParam("near_expiry", true).get("/api/v1/inventory/stock-balances");
        assertEquals(0, defaultNear.jsonPath().getInt("data.total_items"));

        assertStatus(api(ALL).body(map("near_expiry_days", 14)).put("/api/v1/inventory/config"), 200);
        Response within14 = api(ALL).queryParam("warehouse_id", wh)
            .queryParam("near_expiry", true).get("/api/v1/inventory/stock-balances");
        assertStatus(within14, 200);
        assertEquals(List.of("NE-10"), within14.jsonPath().getList("data.items.lot_no", String.class));
        assertEquals(1, within14.jsonPath().getInt("data.total_items"));

        assertStatus(api(ALL).body(map("near_expiry_days", 30)).put("/api/v1/inventory/config"), 200);
        Response within30 = api(ALL).queryParam("warehouse_id", wh)
            .queryParam("near_expiry", true).get("/api/v1/inventory/stock-balances");
        Set<String> lots30 = new HashSet<>(within30.jsonPath().getList("data.items.lot_no", String.class));
        assertEquals(Set.of("NE-10", "NE-20"), lots30);
        assertEquals(2, within30.jsonPath().getInt("data.total_items"));

        assertStatus(api(ALL).body(map("near_expiry_days", 0)).put("/api/v1/inventory/config"), 200);
        Response within0 = api(ALL).queryParam("warehouse_id", wh)
            .queryParam("near_expiry", true).get("/api/v1/inventory/stock-balances");
        assertEquals(0, within0.jsonPath().getInt("data.total_items"));
    }

    @Test
    void xntReportBranchFilterCsvExportAnd413() throws Exception {
        UUID branchA = UUID.randomUUID();
        UUID branchB = UUID.randomUUID();
        TestDirectoryStub.setBranches(List.of(
            new TestDirectoryStub.BranchRow(branchA, "CH-A", "Branch A", "ACTIVE"),
            new TestDirectoryStub.BranchRow(branchB, "CH-B", "Branch B", "ACTIVE")));
        UUID whA = createWarehouse("XNT-WH-A", "NONE", "PHYSICAL", branchA, false);
        UUID whB = createWarehouse("XNT-WH-B", "NONE", "PHYSICAL", branchB, false);
        SkuRef sku1 = createSku("XNT-SKU-1", null, "Rice", "NONE", null);
        SkuRef sku2 = createSku("XNT-SKU-2", null, "Sugar", "NONE", null);
        SkuRef sku3 = createSku("XNT-SKU-3", null, "Bean", "NONE", null);

        receiveStock(whA, sku1, new BigDecimal("10"), new BigDecimal("10"), null, null, null);
        receiveStock(whA, sku2, new BigDecimal("5"), new BigDecimal("10"), null, null, null);
        receiveStock(whB, sku3, new BigDecimal("2"), new BigDecimal("10"), null, null, null);
        UUID issueId = UUID.fromString(idOf(api(ALL).body(map("voucher_type", "DELIVERY_OUT",
            "from_warehouse_id", whA,
            "lines", List.of(map("sku_id", sku1.id(), "qty", 3)))).post("/api/v1/inventory/issues"),
            201));
        UUID issueLine = lineIds("/api/v1/inventory/issues/" + issueId + "/lines").get(0);
        assertStatus(api(ALL).body(map("lines", List.of(map("line_id", issueLine, "picked_qty", 3))))
            .post("/api/v1/inventory/issues/{id}/pick", issueId), 200);
        assertStatus(api(ALL).post("/api/v1/inventory/issues/{id}/post", issueId), 200);

        Instant from = Instant.now().minusSeconds(60);
        Instant to = Instant.now().plusSeconds(60);
        Response missingFrom = api(ALL).queryParam("to", to.toString())
            .get("/api/v1/inventory/reports/xnt");
        assertError(missingFrom, 400, "INV_DATE_RANGE_INVALID");
        assertEquals("from", missingFrom.jsonPath().getString("errors[0].field"));
        Response missingTo = api(ALL).queryParam("from", from.toString())
            .get("/api/v1/inventory/reports/xnt");
        assertError(missingTo, 400, "INV_DATE_RANGE_INVALID");
        assertEquals("to", missingTo.jsonPath().getString("errors[0].field"));
        Response reversedRange = api(ALL).queryParam("from", to.toString())
            .queryParam("to", from.toString()).get("/api/v1/inventory/reports/xnt");
        assertError(reversedRange, 400, "INV_DATE_RANGE_INVALID");
        assertEquals("from", reversedRange.jsonPath().getString("errors[0].field"));
        Response badInstant = api(ALL).queryParam("from", "bad").queryParam("to", to.toString())
            .get("/api/v1/inventory/reports/xnt");
        assertError(badInstant, 400, "INV_VALIDATION_REQUIRED");
        assertEquals("from", badInstant.jsonPath().getString("errors[0].field"));

        Response xnt = api(ALL).queryParam("from", from.toString()).queryParam("to", to.toString())
            .get("/api/v1/inventory/reports/xnt");
        assertStatus(xnt, 200);
        assertEquals("INV_XNT_REPORT_SUCCESS", xnt.jsonPath().getString("code"));
        assertEquals(3, xnt.jsonPath().getInt("data.total_items"));
        Map<String, Map<String, Object>> rows = new java.util.HashMap<>();
        for (Map<String, Object> row : xnt.jsonPath().getList("data.items", Map.class)) {
            rows.put(String.valueOf(row.get("sku_code")), row);
        }
        assertXnt(rows.get("XNT-SKU-1"), "Rice", "0", "10", "3", "7");
        assertXnt(rows.get("XNT-SKU-2"), "Sugar", "0", "5", "0", "5");
        assertXnt(rows.get("XNT-SKU-3"), "Bean", "0", "2", "0", "2");

        Response branchAReport = api(ALL).queryParam("from", from.toString())
            .queryParam("to", to.toString()).queryParam("branch_id", branchA)
            .get("/api/v1/inventory/reports/xnt");
        assertStatus(branchAReport, 200);
        Map<String, Map<String, Object>> branchRows = new java.util.HashMap<>();
        for (Map<String, Object> row : branchAReport.jsonPath().getList("data.items", Map.class)) {
            branchRows.put(String.valueOf(row.get("sku_code")), row);
        }
        assertXnt(branchRows.get("XNT-SKU-1"), "Rice", "0", "10", "3", "7");
        assertXnt(branchRows.get("XNT-SKU-3"), "Bean", "0", "0", "0", "0");

        Response unsupported = rawApi(ALL).queryParam("from", from.toString())
            .queryParam("to", to.toString()).queryParam("format", "xlsx")
            .get("/api/v1/inventory/reports/xnt/export");
        assertError(unsupported, 400, "INV_EXPORT_FORMAT_UNSUPPORTED");
        assertEquals("format", unsupported.jsonPath().getString("errors[0].field"));
        assertEquals("xlsx", unsupported.jsonPath().getString("params.format"));

        Response csv = rawApi(ALL).queryParam("from", from.toString())
            .queryParam("to", to.toString()).queryParam("format", "csv")
            .get("/api/v1/inventory/reports/xnt/export");
        assertStatus(csv, 200);
        assertTrue(csv.contentType().startsWith("text/csv;"), csv.contentType());
        assertEquals("attachment; filename=\"inventory-xnt.csv\"",
            csv.getHeader("Content-Disposition"));
        assertEquals("nosniff", csv.getHeader("X-Content-Type-Options"));
        byte[] bytes = csv.asByteArray();
        assertTrue(bytes.length > 3);
        assertEquals((byte) 0xEF, bytes[0]);
        assertEquals((byte) 0xBB, bytes[1]);
        assertEquals((byte) 0xBF, bytes[2]);
        String text = new String(Arrays.copyOfRange(bytes, 3, bytes.length), StandardCharsets.UTF_8);
        List<String> lines = Arrays.asList(text.split("\n", -1));
        assertEquals("sku_code,sku_name,opening_qty,received_qty,issued_qty,closing_qty", lines.get(0));
        Set<String> body = new HashSet<>(lines.subList(1, lines.size()));
        assertTrue(body.contains("XNT-SKU-1,Rice,0,10,3,7"), body.toString());
        assertTrue(body.contains("XNT-SKU-2,Sugar,0,5,0,5"), body.toString());
        assertTrue(body.contains("XNT-SKU-3,Bean,0,2,0,2"), body.toString());

        // Branch-filtered CSV export
        Response csvBranch = rawApi(ALL).queryParam("from", from.toString())
            .queryParam("to", to.toString()).queryParam("branch_id", branchA)
            .get("/api/v1/inventory/reports/xnt/export");
        assertStatus(csvBranch, 200);
        String branchText = new String(Arrays.copyOfRange(csvBranch.asByteArray(), 3,
            csvBranch.asByteArray().length), StandardCharsets.UTF_8);
        assertTrue(branchText.contains("XNT-SKU-3,Bean,0,0,0,0"), branchText);
        assertFalse(branchText.contains("XNT-SKU-3,Bean,0,2,0,2"), branchText);

        // Test-profile cap is 5 rows; add extra SKU rows so the tenant exceeds it.
        for (int i = 4; i <= 7; i++) {
            TestDb.execute("INSERT INTO skus (id, tenant_id, sku_code, name, tracking_mode, base_uom_id) "
                + "VALUES (?, ?, ?, ?, 'NONE', ?)", UUID.randomUUID(), tenantId,
                "XNT-SKU-" + i, "Extra " + i, UUID.randomUUID());
        }
        Response tooLarge = rawApi(ALL).queryParam("from", from.toString())
            .queryParam("to", to.toString()).get("/api/v1/inventory/reports/xnt/export");
        assertError(tooLarge, 413, "INV_EXPORT_TOO_LARGE");
        assertEquals(5, tooLarge.jsonPath().getInt("params.max_rows"));

        Response aging = api(ALL).queryParam("warehouse_id", whA).queryParam("bucket", "NO_EXPIRY")
            .get("/api/v1/inventory/reports/aging");
        assertStatus(aging, 200);
        assertEquals("INV_AGING_REPORT_SUCCESS", aging.jsonPath().getString("code"));
        assertEquals(2, aging.jsonPath().getInt("data.total_items"));
    }

    @Test
    void auditReadFiltersActorNamePaginationAndErrors() {
        TestDirectoryStub.setUserNames(Map.of(actorId, "Audit Actor", otherActorId, "Other Actor"));
        UUID wh = createWarehouse("W-AUD", "NONE", "PHYSICAL", null, false);
        Response skuResp = asActor(otherActorId, ALL)
            .body(skuBody("AUD-SKU-1", null, "Audit SKU", "NONE", null))
            .post("/api/v1/inventory/skus");
        UUID skuId = UUID.fromString(idOf(skuResp, 201));
        assertStatus(api(ALL).body(map("name", "Renamed warehouse", "name_en", "Renamed EN",
            "form_version", "v2")).put("/api/v1/inventory/warehouses/{id}", wh), 200);

        Response all = api(ALL).get("/api/v1/inventory/audit");
        assertStatus(all, 200);
        assertEquals("INV_AUDIT_LIST_SUCCESS", all.jsonPath().getString("code"));
        int total = all.jsonPath().getInt("data.total_items");
        assertTrue(total >= 3, all.asString());
        List<Map<String, Object>> rows = all.jsonPath().getList("data.items");
        boolean sawWarehouseCreate = false;
        boolean sawWarehouseUpdate = false;
        boolean sawSkuCreate = false;
        for (Map<String, Object> row : rows) {
            if ("WAREHOUSE".equals(row.get("entity_type")) && "CREATE".equals(row.get("action"))) {
                assertEquals("Audit Actor", row.get("actor"));
                assertEquals(actorId.toString(), row.get("actor_id"));
                sawWarehouseCreate = true;
            }
            if ("WAREHOUSE".equals(row.get("entity_type")) && "UPDATE".equals(row.get("action"))) {
                assertEquals("v2", row.get("reason"));
                assertEquals("Audit Actor", row.get("actor"));
                sawWarehouseUpdate = true;
            }
            if ("SKU".equals(row.get("entity_type")) && "CREATE".equals(row.get("action"))) {
                assertEquals("Other Actor", row.get("actor"));
                assertEquals(otherActorId.toString(), row.get("actor_id"));
                sawSkuCreate = true;
            }
        }
        assertTrue(sawWarehouseCreate && sawWarehouseUpdate && sawSkuCreate, rows.toString());

        // entity_type normalized to uppercase; entity_id/actor_id filters combine with AND
        Response whRows = api(ALL).queryParam("entity_type", "warehouse")
            .get("/api/v1/inventory/audit");
        assertEquals(2, whRows.jsonPath().getInt("data.total_items"));
        assertTrue(whRows.jsonPath().getList("data.items").stream()
            .allMatch(r -> "WAREHOUSE".equals(((Map<?, ?>) r).get("entity_type"))));
        Response whById = api(ALL).queryParam("entity_type", "warehouse")
            .queryParam("entity_id", wh).get("/api/v1/inventory/audit");
        assertEquals(2, whById.jsonPath().getInt("data.total_items"));
        Response actorRows = api(ALL).queryParam("actor_id", otherActorId)
            .get("/api/v1/inventory/audit");
        assertEquals(1, actorRows.jsonPath().getInt("data.total_items"));
        assertEquals(skuId.toString(), actorRows.jsonPath().getString("data.items[0].entity_id"));

        // from / to
        Instant now = Instant.now();
        Response fromFuture = api(ALL).queryParam("from", now.plusSeconds(3600).toString())
            .get("/api/v1/inventory/audit");
        assertEquals(0, fromFuture.jsonPath().getInt("data.total_items"));
        Response window = api(ALL).queryParam("from", now.minusSeconds(3600).toString())
            .queryParam("to", now.plusSeconds(3600).toString()).get("/api/v1/inventory/audit");
        assertEquals(total, window.jsonPath().getInt("data.total_items"));
        Response badRange = api(ALL).queryParam("from", now.plusSeconds(60).toString())
            .queryParam("to", now.minusSeconds(60).toString()).get("/api/v1/inventory/audit");
        assertError(badRange, 400, "INV_DATE_RANGE_INVALID");
        assertEquals("from", badRange.jsonPath().getString("errors[0].field"));
        Response badFrom = api(ALL).queryParam("from", "bad").get("/api/v1/inventory/audit");
        assertError(badFrom, 400, "INV_VALIDATION_REQUIRED");
        assertEquals("from", badFrom.jsonPath().getString("errors[0].field"));
        Response badTo = api(ALL).queryParam("to", "bad").get("/api/v1/inventory/audit");
        assertError(badTo, 400, "INV_VALIDATION_REQUIRED");
        assertEquals("to", badTo.jsonPath().getString("errors[0].field"));
        Response badEntity = api(ALL).queryParam("entity_id", "bad").get("/api/v1/inventory/audit");
        assertError(badEntity, 400, "INV_VALIDATION_REQUIRED");
        assertEquals("entity_id", badEntity.jsonPath().getString("errors[0].field"));
        Response badActor = api(ALL).queryParam("actor_id", "bad").get("/api/v1/inventory/audit");
        assertError(badActor, 400, "INV_VALIDATION_REQUIRED");
        assertEquals("actor_id", badActor.jsonPath().getString("errors[0].field"));

        // auditTab is presentational: accepted without changing the tenant-filtered data
        Response lineageTab = api(ALL).queryParam("auditTab", "lineage").get("/api/v1/inventory/audit");
        assertEquals(total, lineageTab.jsonPath().getInt("data.total_items"));
        Response bogusTab = api(ALL).queryParam("auditTab", "bogus").get("/api/v1/inventory/audit");
        assertEquals(total, bogusTab.jsonPath().getInt("data.total_items"));

        // Pagination
        Response page0 = api(ALL).queryParam("size", 1).queryParam("page", 0)
            .get("/api/v1/inventory/audit");
        assertEquals(1, page0.jsonPath().getList("data.items").size());
        assertEquals(total, page0.jsonPath().getInt("data.total_items"));
        assertEquals(total, page0.jsonPath().getInt("data.total_pages"));
        Response page1 = api(ALL).queryParam("size", 1).queryParam("page", 1)
            .get("/api/v1/inventory/audit");
        assertNotEquals(page0.jsonPath().getString("data.items[0].id"),
            page1.jsonPath().getString("data.items[0].id"));

        // Single-entity audit endpoint
        Response one = api(ALL).get("/api/v1/inventory/audit/WAREHOUSE/{id}", wh);
        assertStatus(one, 200);
        assertEquals("INV_AUDIT_GET_SUCCESS", one.jsonPath().getString("code"));
        assertEquals("UPDATE", one.jsonPath().getString("data.action"));
        assertEquals("Audit Actor", one.jsonPath().getString("data.actor"));
        assertTrue(one.jsonPath().getString("data.field").contains("name"), one.asString());
        Response missing = api(ALL).get("/api/v1/inventory/audit/WAREHOUSE/{id}", UUID.randomUUID());
        assertError(missing, 404, "INV_AUDIT_NOT_FOUND");
        assertEquals("WAREHOUSE", missing.jsonPath().getString("params.entity_type"));
        Response badId = api(ALL).get("/api/v1/inventory/audit/WAREHOUSE/not-a-uuid");
        assertError(badId, 400, "INV_VALIDATION_REQUIRED");
        assertEquals("entity_id", badId.jsonPath().getString("errors[0].field"));

        // Actor with no directory mapping is null/omitted (never a raw UUID in `actor`)
        UUID unmappedUser = UUID.randomUUID();
        Response unmappedSku = asActor(unmappedUser, ALL)
            .body(skuBody("AUD-SKU-2", null, "Unmapped actor SKU", "NONE", null))
            .post("/api/v1/inventory/skus");
        UUID unmappedSkuId = UUID.fromString(idOf(unmappedSku, 201));
        Response unmappedRows = api(ALL).queryParam("entity_type", "SKU")
            .queryParam("entity_id", unmappedSkuId).get("/api/v1/inventory/audit");
        assertEquals(1, unmappedRows.jsonPath().getInt("data.total_items"));
        Map<String, Object> unmappedRow = unmappedRows.jsonPath().getList("data.items", Map.class).get(0);
        assertFalse(unmappedRow.containsKey("actor"));
        assertEquals(unmappedUser.toString(), unmappedRow.get("actor_id"));
    }

    private static void assertXnt(Map<String, Object> row, String skuName, String opening,
                                  String received, String issued, String closing) {
        assertFalse(row == null);
        assertEquals(skuName, row.get("sku_name"));
        assertEquals(0, new BigDecimal(opening).compareTo(new BigDecimal(
            String.valueOf(row.get("opening_qty")))));
        assertEquals(0, new BigDecimal(received).compareTo(new BigDecimal(
            String.valueOf(row.get("received_qty")))));
        assertEquals(0, new BigDecimal(issued).compareTo(new BigDecimal(
            String.valueOf(row.get("issued_qty")))));
        assertEquals(0, new BigDecimal(closing).compareTo(new BigDecimal(
            String.valueOf(row.get("closing_qty")))));
    }
}
