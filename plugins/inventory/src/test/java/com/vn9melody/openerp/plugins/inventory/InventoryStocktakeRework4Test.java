package com.vn9melody.openerp.plugins.inventory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vn9melody.openerp.plugins.inventory.support.InventoryApiTestBase;
import com.vn9melody.openerp.plugins.inventory.support.TestDirectoryStub;
import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.response.Response;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** DES-API §5.4 + §14.3 — stocktake scope, frozen-bin handling, blind count, review/approve, variance threshold. */
@QuarkusTest
@QuarkusTestResource(InventoryTestEnv.class)
class InventoryStocktakeRework4Test extends InventoryApiTestBase {

    private static final String STOCKTAKES = "/api/v1/inventory/stocktakes";

    private UUID createStocktake(UUID warehouseId, String scopeType, List<UUID> binIds,
                                 List<UUID> categoryIds, Boolean blind) {
        Response response = api(ALL).body(map(
            "warehouse_id", warehouseId,
            "scope_type", scopeType,
            "bin_ids", binIds == null ? null : binIds.stream().map(UUID::toString).toList(),
            "category_ids", categoryIds == null ? null
                : categoryIds.stream().map(UUID::toString).toList(),
            "blind_count", blind))
            .post(STOCKTAKES);
        return UUID.fromString(idOf(response, 201));
    }

    @Test
    void createValidationsIncludingFrozenAndForeignBins() {
        UUID whSimple = createWarehouse("ST-W1", "SIMPLE", "PHYSICAL", null, false);
        UUID binOk = createBin(whSimple, null, null, "ST-OK");
        UUID binFrozen = createBin(whSimple, null, null, "ST-FROZEN");
        assertStatus(freezeBin(binFrozen, true, "sealed"), 200);
        UUID whOther = createWarehouse("ST-W2", "NONE", "PHYSICAL", null, false);
        UUID foreignBin = UUID.fromString(api(ALL).get("/api/v1/inventory/warehouses/{id}/bins",
            whOther).jsonPath().getString("data.items[0].id"));
        assertNotNull(binOk);

        Response invalidScope = api(ALL).body(map("warehouse_id", whSimple, "scope_type", "PARTIAL"))
            .post(STOCKTAKES);
        assertError(invalidScope, 400, "INV_VALIDATION_REQUIRED");
        assertEquals("scope_type", invalidScope.jsonPath().getString("errors[0].field"));
        Response missingWh = api(ALL).body(map("scope_type", "FULL")).post(STOCKTAKES);
        assertError(missingWh, 400, "INV_VALIDATION_REQUIRED");
        assertEquals("warehouse_id", missingWh.jsonPath().getString("errors[0].field"));

        Response frozen = api(ALL).body(map("warehouse_id", whSimple, "scope_type", "CYCLE",
            "bin_ids", List.of(binFrozen.toString()))).post(STOCKTAKES);
        assertError(frozen, 409, "INV_BIN_FROZEN");
        assertEquals("bin_ids", frozen.jsonPath().getString("errors[0].field"));
        assertEquals(binFrozen.toString(), frozen.jsonPath().getString("params.bin_id"));
        assertEquals("ST-FROZEN", frozen.jsonPath().getString("params.bin_code"));
        assertEquals(whSimple.toString(), frozen.jsonPath().getString("params.warehouse_id"));

        Response foreign = api(ALL).body(map("warehouse_id", whSimple, "scope_type", "CYCLE",
            "bin_ids", List.of(foreignBin.toString()))).post(STOCKTAKES);
        assertError(foreign, 400, "INV_BIN_WAREHOUSE_MISMATCH");
        assertEquals("bin_ids", foreign.jsonPath().getString("errors[0].field"));
        Response unknown = api(ALL).body(map("warehouse_id", whSimple, "scope_type", "CYCLE",
            "bin_ids", List.of(UUID.randomUUID().toString()))).post(STOCKTAKES);
        assertError(unknown, 400, "INV_BIN_WAREHOUSE_MISMATCH");

        Response created = api(ALL).body(map("warehouse_id", whSimple, "scope_type", "FULL",
            "blind_count", false)).post(STOCKTAKES);
        assertStatus(created, 201);
        assertEquals("FULL", created.jsonPath().getString("data.scope_type"));
        assertEquals("DRAFT", created.jsonPath().getString("data.status"));
    }

    @Test
    void blindCountFlowFrozenBinSkippedReviewApproveThresholdAndAudit() {
        TestDirectoryStub.setUserNames(Map.of(actorId, "Counter", otherActorId, "Checker"));
        UUID whSimple = createWarehouse("ST-W", "SIMPLE", "PHYSICAL", null, false);
        UUID bin1 = createBin(whSimple, null, null, "ST-BIN1");
        UUID bin2 = createBin(whSimple, null, null, "ST-BIN2");
        UUID bin3 = createBin(whSimple, null, null, "ST-BIN3");
        assertStatus(setDefaultBin(bin1), 200);
        SkuRef sku = createSku("ST-SKU-1", null, "Stocktake item", "NONE", null);
        // Balances: bin1=5, bin2=7 (will be frozen), bin3=4
        receiveStock(whSimple, sku, new BigDecimal("5"), new BigDecimal("10"), null, null, null);
        receiveStock(whSimple, sku, new BigDecimal("7"), new BigDecimal("10"), bin2, null, null);
        receiveStock(whSimple, sku, new BigDecimal("4"), new BigDecimal("10"), bin3, null, null);
        assertStatus(freezeBin(bin2, true, "sealed after count"), 200);

        UUID sessionId = createStocktake(whSimple, "FULL", null, null, true);
        Response started = api(ALL).post(STOCKTAKES + "/{id}/start", sessionId);
        assertStatus(started, 200);
        assertEquals("INV_STOCKTAKE_STARTED", started.jsonPath().getString("code"));
        assertEquals("COUNTING", started.jsonPath().getString("data.status"));

        Response lines = api(ALL).queryParam("size", 200).get(STOCKTAKES + "/{id}/lines", sessionId);
        assertStatus(lines, 200);
        List<Map<String, Object>> items = lines.jsonPath().getList("data.items");
        assertEquals(2, items.size(), lines.asString());
        UUID lineBin1 = null;
        UUID lineBin3 = null;
        for (Map<String, Object> item : items) {
            assertFalse(item.containsKey("system_qty"), "blind count must hide system_qty: " + item);
            assertFalse(item.containsKey("variance_qty"), "blind count must hide variance_qty: " + item);
            assertTrue(item.containsKey("counted_qty"));
            String binCode = String.valueOf(item.get("bin_code"));
            assertEquals("ST-SKU-1", item.get("sku_code"));
            assertEquals("Stocktake item", item.get("sku_name"));
            assertEquals("EA", item.get("uom_code"));
            assertFalse(bin2.toString().equals(item.get("bin_id")), "frozen bin must be skipped");
            if ("ST-BIN1".equals(binCode)) {
                lineBin1 = UUID.fromString(String.valueOf(item.get("id")));
            } else if ("ST-BIN3".equals(binCode)) {
                lineBin3 = UUID.fromString(String.valueOf(item.get("id")));
            }
        }
        assertNotNull(lineBin1);
        assertNotNull(lineBin3);
        assertEquals(2, lines.jsonPath().getInt("data.total_items"));

        // Count validation: negative and unknown line
        Response negative = api(ALL).body(map("lines", List.of(map("line_id", lineBin1,
            "counted_qty", -1)))).post(STOCKTAKES + "/{id}/counts", sessionId);
        assertError(negative, 400, "INV_VALIDATION_REQUIRED");
        assertEquals("lines[" + lineBin1 + "].counted_qty",
            negative.jsonPath().getString("errors[0].field"));
        Response unknownLine = api(ALL).body(map("lines", List.of(map("line_id", UUID.randomUUID(),
            "counted_qty", 1)))).post(STOCKTAKES + "/{id}/counts", sessionId);
        assertError(unknownLine, 404, "INV_STOCKTAKE_LINE_NOT_FOUND");

        // Count only the bin1 line: the other line must stay untouched at 0
        Response counted = api(ALL).body(map("lines", List.of(map("line_id", lineBin1,
            "counted_qty", 6)))).post(STOCKTAKES + "/{id}/counts", sessionId);
        assertStatus(counted, 200);
        assertEquals("COUNTING", counted.jsonPath().getString("data.status"));
        List<Map<String, Object>> afterCount = api(ALL).queryParam("size", 200)
            .get(STOCKTAKES + "/{id}/lines", sessionId).jsonPath().getList("data.items");
        for (Map<String, Object> item : afterCount) {
            assertFalse(item.containsKey("system_qty"));
            if (lineBin1.toString().equals(item.get("id"))) {
                assertEquals(0, new BigDecimal("6").compareTo(new BigDecimal(
                    String.valueOf(item.get("counted_qty")))));
            } else {
                assertEquals(0, new BigDecimal("0").compareTo(new BigDecimal(
                    String.valueOf(item.get("counted_qty")))));
            }
        }

        // Review uses stocktake:manage and moves to REVIEWING; blind fields become visible
        Response reviewed = api("inventory:stocktake:manage").post(STOCKTAKES + "/{id}/review",
            sessionId);
        assertStatus(reviewed, 200);
        assertEquals("REVIEWING", reviewed.jsonPath().getString("data.status"));
        assertError(api(ALL).post(STOCKTAKES + "/{id}/review", sessionId),
            409, "INV_STOCKTAKE_INVALID_STATE");
        List<Map<String, Object>> visible = api(ALL).queryParam("size", 200)
            .get(STOCKTAKES + "/{id}/lines", sessionId).jsonPath().getList("data.items");
        for (Map<String, Object> item : visible) {
            assertTrue(item.containsKey("system_qty"), "REVIEWING lines must show system_qty");
            assertTrue(item.containsKey("variance_qty"), "REVIEWING lines must show variance_qty");
            if (lineBin1.toString().equals(item.get("id"))) {
                assertEquals(0, new BigDecimal("5").compareTo(new BigDecimal(
                    String.valueOf(item.get("system_qty")))));
                assertEquals(0, new BigDecimal("1").compareTo(new BigDecimal(
                    String.valueOf(item.get("variance_qty")))));
            } else {
                assertEquals(0, new BigDecimal("4").compareTo(new BigDecimal(
                    String.valueOf(item.get("system_qty")))));
                assertEquals(0, new BigDecimal("-4").compareTo(new BigDecimal(
                    String.valueOf(item.get("variance_qty")))));
            }
        }

        // Approve: SoD, then threshold check, then approval by another checker
        Response selfApprove = api(ALL).queryParam("threshold_check", false)
            .post(STOCKTAKES + "/{id}/approve", sessionId);
        assertError(selfApprove, 403, "SOD_VIOLATION");
        assertEquals(actorId.toString(), selfApprove.jsonPath().getString("params.actor_id"));
        assertEquals(actorId.toString(), selfApprove.jsonPath().getString("params.maker_id"));

        Response threshold = asActor(otherActorId, ALL).queryParam("threshold_check", true)
            .post(STOCKTAKES + "/{id}/approve", sessionId);
        assertError(threshold, 422, "INV_VARIANCE_THRESHOLD");
        assertEquals("lines[" + lineBin3 + "].variance_qty",
            threshold.jsonPath().getString("errors[0].field"));
        assertEquals(0, new BigDecimal("-4").compareTo(new BigDecimal(
            threshold.jsonPath().getString("params.variance_qty"))));
        assertEquals(lineBin3.toString(), threshold.jsonPath().getString("params.line_id"));
        Response stillReviewing = api(ALL).queryParam("status", "REVIEWING").get(STOCKTAKES);
        assertTrue(stillReviewing.jsonPath().getList("data.items.id", String.class)
            .contains(sessionId.toString()), stillReviewing.asString());

        Response approved = asActor(otherActorId, ALL).queryParam("threshold_check", false)
            .post(STOCKTAKES + "/{id}/approve", sessionId);
        assertStatus(approved, 200);
        assertEquals("INV_STOCKTAKE_POSTED", approved.jsonPath().getString("code"));
        assertEquals("POSTED", approved.jsonPath().getString("data.status"));
        assertError(asActor(otherActorId, ALL).queryParam("threshold_check", false)
            .post(STOCKTAKES + "/{id}/approve", sessionId), 409, "INV_STOCKTAKE_INVALID_STATE");

        Response vouchers = api(ALL).get(STOCKTAKES + "/{id}/vouchers", sessionId);
        assertStatus(vouchers, 200);
        List<Map<String, Object>> voucherItems = vouchers.jsonPath().getList("data.items");
        assertEquals(2, voucherItems.size(), vouchers.asString());
        List<String> voucherTypes = vouchers.jsonPath().getList("data.items.voucher_type", String.class);
        assertTrue(voucherTypes.contains("STOCKTAKE_GAIN"), voucherTypes.toString());
        assertTrue(voucherTypes.contains("STOCKTAKE_LOSS"), voucherTypes.toString());

        // Balances after posting: bin1 6, bin3 0, frozen bin2 untouched 7
        Response balances = api(ALL).queryParam("warehouse_id", whSimple)
            .queryParam("sku_id", sku.id()).get("/api/v1/inventory/stock-balances");
        assertStatus(balances, 200);
        List<Map<String, Object>> balanceItems = balances.jsonPath().getList("data.items");
        for (Map<String, Object> item : balanceItems) {
            BigDecimal onHand = new BigDecimal(String.valueOf(item.get("on_hand_qty")));
            if ("ST-BIN1".equals(item.get("bin_code"))) {
                assertEquals(0, new BigDecimal("6").compareTo(onHand));
            } else if ("ST-BIN3".equals(item.get("bin_code"))) {
                assertEquals(0, BigDecimal.ZERO.compareTo(onHand));
            } else if ("ST-BIN2".equals(item.get("bin_code"))) {
                assertEquals(0, new BigDecimal("7").compareTo(onHand));
            }
        }

        // Audit trail: start/review/posts with actor names
        Response audit = api(ALL).queryParam("entity_type", "STOCKTAKE_SESSION")
            .queryParam("entity_id", sessionId).get("/api/v1/inventory/audit");
        assertStatus(audit, 200);
        List<Map<String, Object>> auditRows = audit.jsonPath().getList("data.items");
        long updates = auditRows.stream().filter(r -> "UPDATE".equals(r.get("action"))).count();
        long posts = auditRows.stream().filter(r -> "POST".equals(r.get("action"))).count();
        assertTrue(updates >= 2, auditRows.toString());
        assertEquals(1, posts, auditRows.toString());
        Map<String, Object> postRow = auditRows.stream()
            .filter(r -> "POST".equals(r.get("action"))).findFirst().orElseThrow();
        assertEquals("Checker", postRow.get("actor"));
        assertEquals(otherActorId.toString(), postRow.get("actor_id"));
        Map<String, Object> startRow = auditRows.stream()
            .filter(r -> "UPDATE".equals(r.get("action"))).reduce((a, b) -> b).orElseThrow();
        assertEquals("Counter", startRow.get("actor"));
        assertEquals(actorId.toString(), startRow.get("actor_id"));
    }

    @Test
    void cycleScopeFiltersLinesByCategoryAndListShowsScopeType() {
        UUID wh = createWarehouse("ST-CAT-W", "NONE", "PHYSICAL", null, false);
        UUID cat1 = UUID.randomUUID();
        UUID cat2 = UUID.randomUUID();
        SkuRef sku1 = createSku("ST-CAT-SKU1", null, "Category one item", "NONE", cat1);
        SkuRef sku2 = createSku("ST-CAT-SKU2", null, "Category two item", "NONE", cat2);
        receiveStock(wh, sku1, new BigDecimal("3"), new BigDecimal("10"), null, null, null);
        receiveStock(wh, sku2, new BigDecimal("4"), new BigDecimal("10"), null, null, null);

        UUID session = createStocktake(wh, "CYCLE", null, List.of(cat1), false);
        Response started = api(ALL).post(STOCKTAKES + "/{id}/start", session);
        assertStatus(started, 200);
        Response lines = api(ALL).queryParam("size", 200).get(STOCKTAKES + "/{id}/lines", session);
        assertStatus(lines, 200);
        List<Map<String, Object>> items = lines.jsonPath().getList("data.items");
        assertEquals(1, items.size(), lines.asString());
        assertEquals("ST-CAT-SKU1", items.get(0).get("sku_code"));
        assertEquals(0, new BigDecimal("3").compareTo(new BigDecimal(
            String.valueOf(items.get(0).get("system_qty")))));

        Response list = api(ALL).queryParam("status", "COUNTING").get(STOCKTAKES);
        assertStatus(list, 200);
        List<Map<String, Object>> sessions = list.jsonPath().getList("data.items");
        assertTrue(sessions.stream().anyMatch(s -> session.toString().equals(s.get("id"))
            && "CYCLE".equals(s.get("scope_type"))), list.asString());
        Response badStatus = api(ALL).queryParam("status", "weird").get(STOCKTAKES);
        assertError(badStatus, 400, "INV_VALIDATION_REQUIRED");
        assertEquals("status", badStatus.jsonPath().getString("errors[0].field"));
    }
}
