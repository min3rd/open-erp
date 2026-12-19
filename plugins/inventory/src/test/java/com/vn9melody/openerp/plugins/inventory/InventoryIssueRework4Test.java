package com.vn9melody.openerp.plugins.inventory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vn9melody.openerp.plugins.inventory.support.InventoryApiTestBase;
import com.vn9melody.openerp.plugins.inventory.support.TestDirectoryStub;
import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.response.Response;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** DES-API §5.2 — issue pick/post, bin/lot validations, insufficient stock field errors, SoD. */
@QuarkusTest
@QuarkusTestResource(InventoryTestEnv.class)
class InventoryIssueRework4Test extends InventoryApiTestBase {

    private static final String ISSUES = "/api/v1/inventory/issues";

    @Test
    void issueFlowPickInsufficientPostAndStockCard() {
        TestDirectoryStub.setUserNames(Map.of(actorId, "Issue Actor"));
        UUID wh = createWarehouse("W-ISS", "NONE", "PHYSICAL", null, false);
        SkuRef sku = createSku("ISS-SKU-1", null, "Issue item", "NONE", null);
        receiveStock(wh, sku, new BigDecimal("10"), new BigDecimal("12"), null, null, null);

        Response invalidType = api(ALL).body(map("voucher_type", "PURCHASE_IN",
            "from_warehouse_id", wh, "lines", List.of(map("sku_id", sku.id(), "qty", 1))))
            .post(ISSUES);
        assertError(invalidType, 400, "INV_VALIDATION_REQUIRED");
        assertEquals("voucher_type", invalidType.jsonPath().getString("errors[0].field"));
        Response noLines = api(ALL).body(map("voucher_type", "DELIVERY_OUT", "from_warehouse_id", wh))
            .post(ISSUES);
        assertError(noLines, 400, "INV_VALIDATION_REQUIRED");
        assertEquals("lines", noLines.jsonPath().getString("errors[0].field"));
        Response zeroQty = api(ALL).body(map("voucher_type", "DELIVERY_OUT", "from_warehouse_id", wh,
            "lines", List.of(map("sku_id", sku.id(), "qty", 0))))
            .post(ISSUES);
        assertError(zeroQty, 400, "INV_VALIDATION_REQUIRED");
        assertEquals("lines[0].qty", zeroQty.jsonPath().getString("errors[0].field"));

        Response created = api(ALL).body(map("voucher_type", "DELIVERY_OUT", "from_warehouse_id", wh,
            "lines", List.of(map("sku_id", sku.id(), "qty", 4))))
            .post(ISSUES);
        UUID issueId = UUID.fromString(idOf(created, 201));
        assertEquals("DRAFT", created.jsonPath().getString("data.status"));
        Response lines = api(ALL).get(ISSUES + "/{id}/lines", issueId);
        assertStatus(lines, 200);
        assertEquals("ISS-SKU-1", lines.jsonPath().getString("data.items[0].sku_code"));
        assertEquals("Issue item", lines.jsonPath().getString("data.items[0].sku_name"));
        assertEquals("EA", lines.jsonPath().getString("data.items[0].uom_code"));
        assertEquals("NONE", lines.jsonPath().getString("data.items[0].tracking_mode"));
        UUID lineId = UUID.fromString(lines.jsonPath().getString("data.items[0].id"));

        Response tooMuch = api(ALL).body(map("lines", List.of(map(
            "line_id", lineId, "picked_qty", 100))))
            .post(ISSUES + "/{id}/pick", issueId);
        assertError(tooMuch, 422, "ERR_INSUFFICIENT_AVAILABLE_STOCK");
        assertEquals("lines[" + lineId + "].picked_qty",
            tooMuch.jsonPath().getString("errors[0].field"));
        assertEquals(0, new BigDecimal("10").compareTo(
            new BigDecimal(tooMuch.jsonPath().getString("params.available"))));
        assertEquals(0, new BigDecimal("100").compareTo(
            new BigDecimal(tooMuch.jsonPath().getString("params.requested"))));
        assertEquals(wh.toString(), tooMuch.jsonPath().getString("params.warehouse_id"));
        assertEquals("DRAFT", api(ALL).get(ISSUES + "/{id}", issueId).jsonPath()
            .getString("data.status"));

        Response picked = api(ALL).body(map(
            "lines", List.of(map("line_id", lineId, "picked_qty", 4)),
            "idempotency_key", "legacy-pick-key"))
            .post(ISSUES + "/{id}/pick", issueId);
        assertStatus(picked, 200);
        assertEquals("READY_TO_DISPATCH", picked.jsonPath().getString("data.status"));
        assertError(api(ALL).body(map("lines", List.of(map("line_id", lineId, "picked_qty", 4))))
            .post(ISSUES + "/{id}/pick", issueId), 409, "ERR_VOUCHER_INVALID_STATE");

        Response posted = api(ALL).post(ISSUES + "/{id}/post", issueId);
        assertStatus(posted, 200);
        assertEquals("POSTED", posted.jsonPath().getString("data.status"));
        assertError(api(ALL).post(ISSUES + "/{id}/post", issueId), 409, "ERR_VOUCHER_INVALID_STATE");

        Response balances = api(ALL).queryParam("warehouse_id", wh).queryParam("sku_id", sku.id())
            .get("/api/v1/inventory/stock-balances");
        assertEquals(0, new BigDecimal("6").compareTo(new BigDecimal(
            balances.jsonPath().getString("data.items[0].on_hand_qty"))));
        assertEquals(0, new BigDecimal("6").compareTo(new BigDecimal(
            balances.jsonPath().getString("data.items[0].available_qty"))));
        Response card = api(ALL).queryParam("sku_id", sku.id()).queryParam("warehouse_id", wh)
            .get("/api/v1/inventory/stock-card");
        assertStatus(card, 200);
        assertEquals(2, card.jsonPath().getList("data.items").size());
        assertEquals("ISSUE", card.jsonPath().getString("data.items[1].movement_type"));
        assertEquals(0, new BigDecimal("-4").compareTo(new BigDecimal(
            card.jsonPath().getString("data.items[1].qty_delta"))));

        Response audit = api(ALL).queryParam("entity_type", "VOUCHER")
            .queryParam("entity_id", issueId).get("/api/v1/inventory/audit");
        Map<String, Object> newest = audit.jsonPath().getList("data.items", Map.class).get(0);
        assertEquals("POST", newest.get("action"));
        assertEquals("Issue Actor", newest.get("actor"));
    }

    @Test
    void pickValidatesBinsFrozenStateAndLots() {
        UUID whSimple = createWarehouse("W-ISS-SIMPLE", "SIMPLE", "PHYSICAL", null, false);
        UUID binDefault = createBin(whSimple, null, null, "ISS-BIN-DEF");
        assertStatus(setDefaultBin(binDefault), 200);
        UUID binFrozen = createBin(whSimple, null, null, "ISS-BIN-FROZEN");
        assertStatus(freezeBin(binFrozen, true, "blocked"), 200);
        SkuRef sku = createSku("ISS-SKU-BIN", null, "Issue bin item", "NONE", null);
        receiveStock(whSimple, sku, new BigDecimal("5"), new BigDecimal("10"), null, null, null);

        Response createFrozenBin = api(ALL).body(map("voucher_type", "DELIVERY_OUT",
            "from_warehouse_id", whSimple,
            "lines", List.of(map("sku_id", sku.id(), "qty", 2, "bin_id", binFrozen))))
            .post(ISSUES);
        assertError(createFrozenBin, 409, "INV_BIN_FROZEN");
        assertEquals("lines[0].bin_id", createFrozenBin.jsonPath().getString("errors[0].field"));
        assertEquals("ISS-BIN-FROZEN", createFrozenBin.jsonPath().getString("params.bin_code"));

        UUID issueA = UUID.fromString(idOf(api(ALL).body(map("voucher_type", "DELIVERY_OUT",
            "from_warehouse_id", whSimple,
            "lines", List.of(map("sku_id", sku.id(), "qty", 2)))).post(ISSUES), 201));
        UUID lineA = lineIds(ISSUES + "/" + issueA + "/lines").get(0);
        Response pickFrozen = api(ALL).body(map("lines", List.of(map(
            "line_id", lineA, "picked_qty", 2, "bin_id", binFrozen))))
            .post(ISSUES + "/{id}/pick", issueA);
        assertError(pickFrozen, 409, "INV_BIN_FROZEN");
        assertEquals("lines[" + lineA + "].bin_id", pickFrozen.jsonPath()
            .getString("errors[0].field"));
        Response pickDefault = api(ALL).body(map("lines", List.of(map(
            "line_id", lineA, "picked_qty", 2)))).post(ISSUES + "/{id}/pick", issueA);
        assertStatus(pickDefault, 200);
        Response issueLines = api(ALL).get(ISSUES + "/{id}/lines", issueA);
        assertEquals(binDefault.toString(), issueLines.jsonPath().getString("data.items[0].bin_id"));
        assertEquals("ISS-BIN-DEF", issueLines.jsonPath().getString("data.items[0].bin_code"));

        // Lot rules
        UUID whLot = createWarehouse("W-ISS-LOT", "NONE", "PHYSICAL", null, false);
        SkuRef skuLot = createSku("ISS-SKU-LOT", null, "Issue lot item", "LOT_EXPIRY", null);
        receiveStock(whLot, skuLot, new BigDecimal("5"), new BigDecimal("10"), null, "LOT-ISS-1",
            LocalDate.now().plusDays(30));
        receiveStock(whLot, skuLot, new BigDecimal("2"), new BigDecimal("10"), null, "LOT-ISS-EXP",
            LocalDate.now().minusDays(1));
        UUID goodLot = UUID.fromString(api(ALL).queryParam("q", "LOT-ISS-1")
            .get("/api/v1/inventory/lots").jsonPath().getString("data.items[0].id"));
        UUID expiredLot = UUID.fromString(api(ALL).queryParam("q", "LOT-ISS-EXP")
            .get("/api/v1/inventory/lots").jsonPath().getString("data.items[0].id"));

        Response unknownLot = api(ALL).body(map("voucher_type", "DELIVERY_OUT",
            "from_warehouse_id", whLot,
            "lines", List.of(map("sku_id", skuLot.id(), "qty", 1, "lot_id", UUID.randomUUID()))))
            .post(ISSUES);
        UUID unknownLotIssue = UUID.fromString(idOf(unknownLot, 201));
        UUID unknownLine = lineIds(ISSUES + "/" + unknownLotIssue + "/lines").get(0);
        assertError(api(ALL).body(map("lines", List.of(map("line_id", unknownLine, "picked_qty", 1))))
            .post(ISSUES + "/{id}/pick", unknownLotIssue), 404, "INV_LOT_NOT_FOUND");

        UUID issueExpired = UUID.fromString(idOf(api(ALL).body(map("voucher_type", "DELIVERY_OUT",
            "from_warehouse_id", whLot,
            "lines", List.of(map("sku_id", skuLot.id(), "qty", 1, "lot_id", expiredLot))))
            .post(ISSUES), 201));
        UUID expLine = lineIds(ISSUES + "/" + issueExpired + "/lines").get(0);
        Response expiredPick = api(ALL).body(map("lines", List.of(map(
            "line_id", expLine, "picked_qty", 1)))).post(ISSUES + "/{id}/pick", issueExpired);
        assertError(expiredPick, 422, "INV_LOT_EXPIRED");
        assertEquals(expiredLot.toString(), expiredPick.jsonPath().getString("params.lot_id"));

        UUID issueGood = UUID.fromString(idOf(api(ALL).body(map("voucher_type", "DELIVERY_OUT",
            "from_warehouse_id", whLot,
            "lines", List.of(map("sku_id", skuLot.id(), "qty", 2, "lot_id", goodLot))))
            .post(ISSUES), 201));
        UUID goodLine = lineIds(ISSUES + "/" + issueGood + "/lines").get(0);
        assertStatus(api(ALL).body(map("lines", List.of(map("line_id", goodLine, "picked_qty", 2))))
            .post(ISSUES + "/{id}/pick", issueGood), 200);

        assertStatus(api(ALL).body(map("hold", true, "reason", "hold lot"))
            .post("/api/v1/inventory/lots/{id}/qc-hold", goodLot), 200);
        UUID issueBlocked = UUID.fromString(idOf(api(ALL).body(map("voucher_type", "DELIVERY_OUT",
            "from_warehouse_id", whLot,
            "lines", List.of(map("sku_id", skuLot.id(), "qty", 1, "lot_id", goodLot))))
            .post(ISSUES), 201));
        UUID blockedLine = lineIds(ISSUES + "/" + issueBlocked + "/lines").get(0);
        Response blockedPick = api(ALL).body(map("lines", List.of(map(
            "line_id", blockedLine, "picked_qty", 1)))).post(ISSUES + "/{id}/pick", issueBlocked);
        assertError(blockedPick, 422, "INV_LOT_BLOCKED");
        assertEquals("BLOCKED", blockedPick.jsonPath().getString("params.qc_status"));
    }

    @Test
    void disposalOutPostRequiresDistinctMakerChecker() {
        UUID wh = createWarehouse("W-ISS-SOD", "NONE", "PHYSICAL", null, false);
        SkuRef sku = createSku("ISS-SKU-SOD", null, "Disposal item", "NONE", null);
        receiveStock(wh, sku, new BigDecimal("5"), new BigDecimal("10"), null, null, null);
        UUID issueId = UUID.fromString(idOf(api(ALL).body(map("voucher_type", "DISPOSAL_OUT",
            "from_warehouse_id", wh,
            "lines", List.of(map("sku_id", sku.id(), "qty", 2)))).post(ISSUES), 201));
        UUID lineId = lineIds(ISSUES + "/" + issueId + "/lines").get(0);
        assertStatus(api(ALL).body(map("lines", List.of(map("line_id", lineId, "picked_qty", 2))))
            .post(ISSUES + "/{id}/pick", issueId), 200);
        Response selfPost = api(ALL).post(ISSUES + "/{id}/post", issueId);
        assertError(selfPost, 403, "SOD_VIOLATION");
        assertEquals(actorId.toString(), selfPost.jsonPath().getString("params.actor_id"));
        assertEquals(actorId.toString(), selfPost.jsonPath().getString("params.maker_id"));
        assertEquals("READY_TO_DISPATCH",
            api(ALL).get(ISSUES + "/{id}", issueId).jsonPath().getString("data.status"));
        Response otherPost = asActor(otherActorId, ALL).post(ISSUES + "/{id}/post", issueId);
        assertStatus(otherPost, 200);
        assertEquals("POSTED", otherPost.jsonPath().getString("data.status"));
        Response balances = api(ALL).queryParam("warehouse_id", wh).queryParam("sku_id", sku.id())
            .get("/api/v1/inventory/stock-balances");
        assertEquals(0, new BigDecimal("3").compareTo(new BigDecimal(
            balances.jsonPath().getString("data.items[0].on_hand_qty"))));
        assertNotEquals(0, balances.jsonPath().getList("data.items").size());
    }
}
