package com.vn9melody.openerp.plugins.inventory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vn9melody.openerp.plugins.inventory.support.InventoryApiTestBase;
import com.vn9melody.openerp.plugins.inventory.support.TestDirectoryStub;
import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.response.Response;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** ADR-S13-005 D4 / DES-API §5.11 — overview block gating, real counts and branch scope. */
@QuarkusTest
@QuarkusTestResource(InventoryTestEnv.class)
class InventoryWorkspaceOverviewTest extends InventoryApiTestBase {

    private static final String OVERVIEW = "/api/v1/inventory/workspace/overview";

    @Test
    void overviewBlocksAreGatedByPermissions() {
        Response stockOnly = api("inventory:stock:read").get(OVERVIEW);
        assertStatus(stockOnly, 200);
        Map<String, Object> data = stockOnly.jsonPath().getMap("data");
        assertNotNull(data.get("generated_at"));
        assertEquals(List.of("inventory:stock:read"), data.get("permissions"));
        assertFalse(data.containsKey("receipts"));
        assertFalse(data.containsKey("issues"));
        assertFalse(data.containsKey("transfers"));
        assertFalse(data.containsKey("stocktakes"));
        assertFalse(data.containsKey("master_data"));
        assertFalse(data.containsKey("policy"));
        assertFalse(data.containsKey("controls"));
        assertFalse(data.containsKey("recent_audit"));

        Response voucherRead = api("inventory:stock:read", "inventory:voucher:read").get(OVERVIEW);
        assertStatus(voucherRead, 200);
        Map<String, Object> voucherData = voucherRead.jsonPath().getMap("data");
        assertNotNull(voucherData.get("receipts"));
        assertNotNull(voucherData.get("issues"));
        assertNotNull(voucherData.get("transfers"));
        assertNotNull(voucherData.get("stocktakes"));
        assertFalse(voucherData.containsKey("master_data"));
        assertFalse(voucherData.containsKey("policy"));
        assertFalse(voucherData.containsKey("controls"));
        assertFalse(voucherData.containsKey("recent_audit"));

        Response warehouseOnly = api("inventory:stock:read", "inventory:warehouse:read").get(OVERVIEW);
        assertFalse(warehouseOnly.jsonPath().getMap("data").containsKey("master_data"));
        Response warehouseAndSku = api("inventory:stock:read", "inventory:warehouse:read",
            "inventory:sku:read").get(OVERVIEW);
        assertNotNull(warehouseAndSku.jsonPath().getMap("data").get("master_data"));

        Response config = api("inventory:stock:read", "inventory:config:manage").get(OVERVIEW);
        Map<String, Object> configData = config.jsonPath().getMap("data");
        Map<String, Object> policy = config.jsonPath().getMap("data.policy");
        assertEquals("AVCO", policy.get("costing_method"));
        assertEquals(Boolean.FALSE, policy.get("allow_negative_default"));
        assertEquals(Boolean.FALSE, policy.get("require_qc_default"));
        assertEquals(7, ((Number) policy.get("near_expiry_days")).intValue());
        assertTrue(policy.get("near_expiry_days") instanceof Number);
        assertEquals(3, ((Number) policy.get("stale_transit_days")).intValue());
        assertEquals(Boolean.FALSE, policy.get("configured"));
        assertFalse(configData.containsKey("controls"));

        Response period = api("inventory:stock:read", "inventory:period:manage").get(OVERVIEW);
        Map<String, Object> controls = period.jsonPath().getMap("data.controls");
        assertEquals(0, ((Number) controls.get("active_periods")).intValue());
        assertNull(controls.get("nearest_closed_until"));

        Response audit = api("inventory:stock:read", "inventory:audit:read").get(OVERVIEW);
        assertTrue(audit.jsonPath().getList("data.recent_audit").isEmpty());
    }

    @Test
    void overviewCountsMatchRealQueueDataAndWarehouseScope() {
        TestDirectoryStub.setUserNames(Map.of(actorId, "Nguyen Van A", otherActorId, "Tran Thi B"));
        UUID branchA = UUID.randomUUID();
        UUID branchB = UUID.randomUUID();
        TestDirectoryStub.setBranches(List.of(
            new TestDirectoryStub.BranchRow(branchA, "B-A", "Branch A", "ACTIVE"),
            new TestDirectoryStub.BranchRow(branchB, "B-B", "Branch B", "ACTIVE")));

        UUID whMain = createWarehouse("WH-MAIN", "NONE", "PHYSICAL", branchA, false);
        UUID whSimple = createWarehouse("WH-SIMPLE", "SIMPLE", "PHYSICAL", branchA, false);
        UUID binDefault = createBin(whSimple, null, null, "SIMPLE-DEF");
        assertStatus(setDefaultBin(binDefault), 200);
        UUID binFrozen = createBin(whSimple, null, null, "SIMPLE-FROZEN");
        assertStatus(freezeBin(binFrozen, true, "quality hold"), 200);
        UUID whQc = createWarehouse("WH-QC", "NONE", "PHYSICAL", branchA, true);
        UUID whNoBins = createWarehouse("WH-NOBINS", "FULL_TREE", "PHYSICAL", branchB, false);

        SkuRef skuPlain = createSku("SKU-PLAIN", "BC-PLAIN-001", "Plain item", "NONE", null);
        SkuRef skuLot = createSku("SKU-LOT", "BC-LOT-001", "Lot item", "LOT_EXPIRY", null);
        SkuRef skuQc = createSku("SKU-QC", "BC-QC-001", "QC item", "LOT_EXPIRY", null);
        SkuRef skuOff = createSku("SKU-OFF", "BC-OFF-001", "Inactive item", "NONE", null);
        assertStatus(api(ALL).body(map("status", "INACTIVE"))
            .patch("/api/v1/inventory/skus/{id}/status", skuOff.id()), 200);

        // Receipt queues: DRAFT, READY_TO_RECEIVE, IN_QC, BACKORDER_DRAFT
        createDraftReceipt(whMain, "PURCHASE_IN", List.of(map(
            "sku_id", skuPlain.id(), "expected_qty", 5, "unit_cost", 10)));
        UUID readyReceipt = createDraftReceipt(whMain, "PURCHASE_IN", List.of(map(
            "sku_id", skuPlain.id(), "expected_qty", 5, "unit_cost", 10)));
        assertStatus(submitReceipt(readyReceipt), 200);

        UUID qcReceipt = createDraftReceipt(whQc, "PURCHASE_IN", List.of(map(
            "sku_id", skuQc.id(), "expected_qty", 3, "unit_cost", 10, "lot_no", "LOT-QC-1",
            "expiry_date", LocalDate.now().plusDays(30).toString())));
        assertStatus(submitReceipt(qcReceipt), 200);
        UUID qcLine = lineIds("/api/v1/inventory/receipts/" + qcReceipt + "/lines").get(0);
        Response qcReceived = receiveReceipt(qcReceipt, List.of(map(
            "line_id", qcLine, "actual_qty", 3, "lot_no", "LOT-QC-1",
            "expiry_date", LocalDate.now().plusDays(30).toString())), null);
        assertStatus(qcReceived, 200);
        assertEquals("IN_QC", qcReceived.jsonPath().getString("data.status"));

        UUID backorderReceipt = createDraftReceipt(whMain, "PURCHASE_IN", List.of(map(
            "sku_id", skuPlain.id(), "expected_qty", 10, "unit_cost", 10)));
        assertStatus(submitReceipt(backorderReceipt), 200);
        UUID boLine = lineIds("/api/v1/inventory/receipts/" + backorderReceipt + "/lines").get(0);
        Response boReceive = receiveReceipt(backorderReceipt, List.of(map(
            "line_id", boLine, "actual_qty", 4)), "BACKORDER");
        assertStatus(boReceive, 200);
        assertEquals("POSTED", boReceive.jsonPath().getString("data.status"));

        // Stock in whSimple (bin default) for transfer
        receiveStock(whSimple, skuPlain, new BigDecimal("6"), new BigDecimal("10"), binDefault,
            null, null);
        // LOT_EXPIRY lot in whMain then put on QC hold (BLOCKED)
        receiveStock(whMain, skuLot, new BigDecimal("2"), new BigDecimal("10"), null,
            "LOT-MAIN-1", LocalDate.now().plusDays(20));
        Response lots = api(ALL).get("/api/v1/inventory/lots?q=LOT-MAIN-1");
        assertStatus(lots, 200);
        UUID mainLotId = UUID.fromString(lots.jsonPath().getString("data.items[0].id"));
        assertStatus(api(ALL).body(map("hold", true, "reason", "damaged during storage"))
            .post("/api/v1/inventory/lots/{id}/qc-hold", mainLotId), 200);

        // Issue queues: DRAFT + READY_TO_DISPATCH
        assertStatus(api(ALL).body(map("voucher_type", "DELIVERY_OUT", "from_warehouse_id", whMain,
            "lines", List.of(map("sku_id", skuPlain.id(), "qty", 1))))
            .post("/api/v1/inventory/issues"), 201);
        UUID readyIssue = UUID.fromString(idOf(api(ALL).body(map("voucher_type", "DELIVERY_OUT",
            "from_warehouse_id", whMain,
            "lines", List.of(map("sku_id", skuPlain.id(), "qty", 2))))
            .post("/api/v1/inventory/issues"), 201));
        UUID issueLine = lineIds("/api/v1/inventory/issues/" + readyIssue + "/lines").get(0);
        assertStatus(api(ALL).body(map("lines", List.of(map("line_id", issueLine, "picked_qty", 2))))
            .post("/api/v1/inventory/issues/{id}/pick", readyIssue), 200);

        // Transfers: ready (main->simple), in-transit incoming (simple->main),
        // and a discrepancy transfer (simple->main received short)
        UUID transferReady = createTransfer(whMain, whSimple, skuPlain, new BigDecimal("1"), null);
        UUID transferTransit = createTransfer(whSimple, whMain, skuPlain, new BigDecimal("2"),
            binDefault);
        assertStatus(api(ALL).body(map()).post("/api/v1/inventory/transfers/{id}/dispatch",
            transferTransit), 200);
        UUID transitLine = lineIds("/api/v1/inventory/transfers/" + transferTransit + "/lines").get(0);
        Response transitReceived = api(ALL).body(map("lines", List.of(map(
            "line_id", transitLine, "received_qty", 1, "damaged_qty", 0, "reason_code", "SHORT"))))
            .post("/api/v1/inventory/transfers/{id}/receive", transferTransit);
        assertStatus(transitReceived, 200);
        assertEquals("RECEIVED_WITH_DISCREPANCY", transitReceived.jsonPath().getString("data.status"));
        UUID transferStillTransit = createTransfer(whSimple, whMain, skuPlain, new BigDecimal("1"),
            binDefault);
        assertStatus(api(ALL).body(map()).post("/api/v1/inventory/transfers/{id}/dispatch",
            transferStillTransit), 200);

        // Stocktake queues: DRAFT, COUNTING, REVIEWING
        createStocktake(whMain, null);
        UUID counting = createStocktake(whMain, null);
        assertStatus(api(ALL).post("/api/v1/inventory/stocktakes/{id}/start", counting), 200);
        UUID reviewing = createStocktake(whMain, null);
        assertStatus(api(ALL).post("/api/v1/inventory/stocktakes/{id}/start", reviewing), 200);
        assertStatus(api(ALL).post("/api/v1/inventory/stocktakes/{id}/review", reviewing), 200);

        Response overview = api(ALL).get(OVERVIEW);
        assertStatus(overview, 200);
        assertEquals("INV_WORKSPACE_OVERVIEW_SUCCESS", overview.jsonPath().getString("code"));
        Map<String, Object> data = overview.jsonPath().getMap("data");
        assertFalse(data.containsKey("warehouse"));
        assertEquals(15, ((List<?>) data.get("permissions")).size());

        Map<String, Object> receipts = overview.jsonPath().getMap("data.receipts");
        assertEquals(1, num(receipts.get("ready_to_receive")));
        assertEquals(1, num(receipts.get("in_qc")));
        assertEquals(1, num(receipts.get("draft")));
        assertEquals(1, num(receipts.get("backorder_draft")));
        Map<String, Object> issues = overview.jsonPath().getMap("data.issues");
        assertEquals(1, num(issues.get("draft")));
        assertEquals(1, num(issues.get("ready_to_dispatch")));
        Map<String, Object> transfers = overview.jsonPath().getMap("data.transfers");
        assertEquals(1, num(transfers.get("ready_to_dispatch")));
        assertEquals(1, num(transfers.get("in_transit_incoming")));
        assertEquals(1, num(transfers.get("open_discrepancies")));
        Map<String, Object> stocktakes = overview.jsonPath().getMap("data.stocktakes");
        assertEquals(1, num(stocktakes.get("draft")));
        assertEquals(1, num(stocktakes.get("counting")));
        assertEquals(1, num(stocktakes.get("reviewing")));
        Map<String, Object> master = overview.jsonPath().getMap("data.master_data");
        assertEquals(4, num(master.get("warehouses")));
        assertEquals(1, num(master.get("warehouses_without_bins")));
        assertEquals(4, num(master.get("bins")));
        assertEquals(1, num(master.get("frozen_bins")));
        assertEquals(4, num(master.get("skus")));
        assertEquals(1, num(master.get("inactive_skus")));
        assertEquals(2, num(master.get("lots")));
        assertEquals(1, num(master.get("blocked_lots")));
        Map<String, Object> controls = overview.jsonPath().getMap("data.controls");
        assertEquals(0, num(controls.get("active_periods")));
        assertNull(controls.get("nearest_closed_until"));
        List<Map<String, Object>> recent = overview.jsonPath().getList("data.recent_audit");
        assertEquals(5, recent.size());
        for (Map<String, Object> row : recent) {
            assertEquals("Nguyen Van A", row.get("actor"));
            assertEquals(actorId.toString(), row.get("actor_id"));
        }

        // Filtered by warehouse: whMain
        Response mainOverview = api(ALL).queryParam("warehouse_id", whMain).get(OVERVIEW);
        assertStatus(mainOverview, 200);
        assertEquals(whMain.toString(), mainOverview.jsonPath().getString("data.warehouse.id"));
        assertEquals("WH-MAIN", mainOverview.jsonPath().getString("data.warehouse.code"));
        Map<String, Object> mainReceipts = mainOverview.jsonPath().getMap("data.receipts");
        assertEquals(1, num(mainReceipts.get("draft")));
        assertEquals(1, num(mainReceipts.get("ready_to_receive")));
        assertEquals(0, num(mainReceipts.get("in_qc")));
        assertEquals(1, num(mainReceipts.get("backorder_draft")));
        assertEquals(1, num(mainOverview.jsonPath().getMap("data.transfers").get("ready_to_dispatch")));
        assertEquals(1, num(mainOverview.jsonPath().getMap("data.transfers")
            .get("in_transit_incoming")));
        assertEquals(1, num(mainOverview.jsonPath().getMap("data.master_data").get("warehouses")));
        assertEquals(0, num(mainOverview.jsonPath().getMap("data.master_data")
            .get("warehouses_without_bins")));
        assertEquals(1, num(mainOverview.jsonPath().getMap("data.master_data").get("bins")));
        assertEquals(0, num(mainOverview.jsonPath().getMap("data.master_data").get("frozen_bins")));

        // Filtered by whSimple: no queue items
        Response simpleOverview = api(ALL).queryParam("warehouse_id", whSimple).get(OVERVIEW);
        Map<String, Object> simpleReceipts = simpleOverview.jsonPath().getMap("data.receipts");
        assertEquals(0, num(simpleReceipts.get("draft")));
        assertEquals(0, num(simpleReceipts.get("ready_to_receive")));
        assertEquals(0, num(simpleReceipts.get("in_qc")));
        assertEquals(0, num(simpleReceipts.get("backorder_draft")));
        assertEquals(0, num(simpleOverview.jsonPath().getMap("data.issues").get("draft")));
        assertEquals(2, num(simpleOverview.jsonPath().getMap("data.master_data").get("bins")));
        assertEquals(1, num(simpleOverview.jsonPath().getMap("data.master_data").get("frozen_bins")));

        // Filtered by whQc shows the QC receipt
        Response qcOverview = api(ALL).queryParam("warehouse_id", whQc).get(OVERVIEW);
        assertEquals(1, num(qcOverview.jsonPath().getMap("data.receipts").get("in_qc")));
        assertEquals(0, num(qcOverview.jsonPath().getMap("data.receipts").get("draft")));

        // Validation / not-found / scope
        Response badUuid = api(ALL).queryParam("warehouse_id", "not-a-uuid").get(OVERVIEW);
        assertError(badUuid, 400, "INV_VALIDATION_REQUIRED");
        assertEquals("warehouse_id", badUuid.jsonPath().getString("errors[0].field"));
        assertError(api(ALL).queryParam("warehouse_id", UUID.randomUUID()).get(OVERVIEW),
            404, "INV_WAREHOUSE_NOT_FOUND");

        Response scopedB = scopedToBranch(branchB, ALL).get(OVERVIEW);
        assertStatus(scopedB, 200);
        assertEquals(1, num(scopedB.jsonPath().getMap("data.master_data").get("warehouses")));
        assertEquals(1, num(scopedB.jsonPath().getMap("data.master_data")
            .get("warehouses_without_bins")));
        assertEquals(0, num(scopedB.jsonPath().getMap("data.transfers").get("ready_to_dispatch")));

        Response scopedA = scopedToBranch(branchA, ALL).get(OVERVIEW);
        assertStatus(scopedA, 200);
        assertEquals(3, num(scopedA.jsonPath().getMap("data.master_data").get("warehouses")));
        assertEquals(1, num(scopedA.jsonPath().getMap("data.transfers").get("ready_to_dispatch")));

        Response forbidden = scopedToBranch(branchA, ALL)
            .queryParam("warehouse_id", whNoBins).get(OVERVIEW);
        assertError(forbidden, 403, "INV_WAREHOUSE_FORBIDDEN");

        Response noPermission = api("inventory:warehouse:read").get(OVERVIEW);
        assertEquals(403, noPermission.statusCode(), noPermission.asString());
    }

    private UUID createTransfer(UUID from, UUID to, SkuRef sku, BigDecimal qty, UUID binId) {
        Response response = api(ALL).body(map(
            "from_warehouse_id", from,
            "to_warehouse_id", to,
            "mode", "TWO_STEP",
            "lines", List.of(map("sku_id", sku.id(), "qty", qty, "bin_id", binId))))
            .post("/api/v1/inventory/transfers");
        return UUID.fromString(idOf(response, 201));
    }

    private UUID createStocktake(UUID warehouseId, String scopeType) {
        Response response = api(ALL).body(map(
            "warehouse_id", warehouseId,
            "scope_type", scopeType,
            "blind_count", false))
            .post("/api/v1/inventory/stocktakes");
        return UUID.fromString(idOf(response, 201));
    }

    private static int num(Object value) {
        return ((Number) value).intValue();
    }
}
