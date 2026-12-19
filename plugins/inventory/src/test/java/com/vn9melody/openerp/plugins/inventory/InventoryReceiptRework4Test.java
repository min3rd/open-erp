package com.vn9melody.openerp.plugins.inventory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vn9melody.openerp.plugins.inventory.support.InventoryApiTestBase;
import com.vn9melody.openerp.plugins.inventory.support.TestDb;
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

/** DES-API §5.1 + A1/A2/A8 — receipt partial/backorder, bins, QC, serials, permissions. */
@QuarkusTest
@QuarkusTestResource(InventoryTestEnv.class)
class InventoryReceiptRework4Test extends InventoryApiTestBase {

    @Test
    void partialReceiptBackorderA2AndA1A8LineFields() {
        TestDirectoryStub.setUserNames(Map.of(actorId, "Nguyen Van A", otherActorId, "Tran Thi B"));
        UUID wh = createWarehouse("W-REC", "NONE", "PHYSICAL", null, false);
        SkuRef sku = createSku("REC-SKU-1", "BC-REC-1", "Receipt item", "NONE", null);

        Response invalidType = api(ALL).body(map("voucher_type", "DELIVERY_OUT", "warehouse_id", wh,
            "lines", List.of(map("sku_id", sku.id(), "expected_qty", 1))))
            .post("/api/v1/inventory/receipts");
        assertError(invalidType, 400, "INV_VALIDATION_REQUIRED");
        assertEquals("voucher_type", invalidType.jsonPath().getString("errors[0].field"));
        Response noLines = api(ALL).body(map("voucher_type", "PURCHASE_IN", "warehouse_id", wh))
            .post("/api/v1/inventory/receipts");
        assertError(noLines, 400, "INV_VALIDATION_REQUIRED");
        assertEquals("lines", noLines.jsonPath().getString("errors[0].field"));
        Response zeroQty = api(ALL).body(map("voucher_type", "PURCHASE_IN", "warehouse_id", wh,
            "lines", List.of(map("sku_id", sku.id(), "expected_qty", 0))))
            .post("/api/v1/inventory/receipts");
        assertError(zeroQty, 400, "INV_VALIDATION_REQUIRED");
        assertEquals("lines[0].expected_qty", zeroQty.jsonPath().getString("errors[0].field"));
        Response unknownSku = api(ALL).body(map("voucher_type", "PURCHASE_IN", "warehouse_id", wh,
            "lines", List.of(map("sku_id", UUID.randomUUID(), "expected_qty", 1))))
            .post("/api/v1/inventory/receipts");
        assertError(unknownSku, 404, "INV_SKU_NOT_FOUND");

        // Partial without partial_action
        UUID receiptId = createDraftReceipt(wh, "PURCHASE_IN", List.of(map(
            "sku_id", sku.id(), "expected_qty", 10, "unit_cost", 5)));
        Response draft = api(ALL).get("/api/v1/inventory/receipts/{id}", receiptId);
        assertStatus(draft, 200);
        assertEquals("DRAFT", draft.jsonPath().getString("data.status"));
        assertFalse(draft.jsonPath().getMap("data").containsKey("parent_voucher_id"));
        assertFalse(draft.jsonPath().getMap("data").containsKey("reversal_of_id"));
        assertFalse(draft.jsonPath().getMap("data").containsKey("reversal_voucher_id"));
        Response draftLines = api(ALL).get("/api/v1/inventory/receipts/{id}/lines", receiptId);
        assertStatus(draftLines, 200);
        assertEquals("REC-SKU-1", draftLines.jsonPath().getString("data.items[0].sku_code"));
        assertEquals("Receipt item", draftLines.jsonPath().getString("data.items[0].sku_name"));
        assertEquals("EA", draftLines.jsonPath().getString("data.items[0].uom_code"));
        assertEquals("NONE", draftLines.jsonPath().getString("data.items[0].tracking_mode"));
        assertEquals(0, new BigDecimal("10").compareTo(
            new BigDecimal(draftLines.jsonPath().getString("data.items[0].expected_qty"))));
        UUID lineId = UUID.fromString(draftLines.jsonPath().getString("data.items[0].id"));

        assertStatus(submitReceipt(receiptId), 200);
        assertError(submitReceipt(receiptId), 409, "ERR_VOUCHER_INVALID_STATE");

        Response partialMissingAction = receiveReceipt(receiptId, List.of(map(
            "line_id", lineId, "actual_qty", 4)), null);
        assertError(partialMissingAction, 400, "INV_PARTIAL_ACTION_REQUIRED");
        assertEquals("partial_action", partialMissingAction.jsonPath().getString("errors[0].field"));
        assertEquals(1, partialMissingAction.jsonPath().getInt("params.line_no"));
        assertEquals(0, new BigDecimal("10").compareTo(
            new BigDecimal(partialMissingAction.jsonPath().getString("params.expected_qty"))));
        assertEquals(0, new BigDecimal("4").compareTo(
            new BigDecimal(partialMissingAction.jsonPath().getString("params.actual_qty"))));
        assertEquals("READY_TO_RECEIVE",
            api(ALL).get("/api/v1/inventory/receipts/{id}", receiptId).jsonPath().getString("data.status"));

        Response completeShort = receiveReceipt(receiptId, List.of(map(
            "line_id", lineId, "actual_qty", 4)), "COMPLETE_SHORT");
        assertStatus(completeShort, 200);
        assertEquals("POSTED", completeShort.jsonPath().getString("data.status"));
        assertError(receiveReceipt(receiptId, List.of(map("line_id", lineId, "actual_qty", 4)),
            "COMPLETE_SHORT"), 409, "ERR_VOUCHER_INVALID_STATE");

        // BACKORDER creates a child PURCHASE_IN draft
        UUID boParent = createDraftReceipt(wh, "PURCHASE_IN", List.of(map(
            "sku_id", sku.id(), "expected_qty", 10, "unit_cost", 5)));
        assertStatus(submitReceipt(boParent), 200);
        UUID boLine = lineIds("/api/v1/inventory/receipts/" + boParent + "/lines").get(0);
        Response boReceive = receiveReceipt(boParent, List.of(map(
            "line_id", boLine, "actual_qty", 6)), "BACKORDER");
        assertStatus(boReceive, 200);
        assertEquals("POSTED", boReceive.jsonPath().getString("data.status"));
        Response boLines = api(ALL).get("/api/v1/inventory/receipts/{id}/lines", boParent);
        String backorderId = boLines.jsonPath().getString("data.items[0].backorder_voucher_id");
        assertNotNull(backorderId);

        Response parentFilterTrue = api(ALL).queryParam("parent", true).get("/api/v1/inventory/receipts");
        assertStatus(parentFilterTrue, 200);
        List<String> parentIds = parentFilterTrue.jsonPath().getList("data.items.id", String.class);
        assertEquals(List.of(backorderId), parentIds);
        assertEquals(boParent.toString(), parentFilterTrue.jsonPath()
            .getString("data.items[0].parent_voucher_id"));
        assertEquals("PURCHASE_IN", parentFilterTrue.jsonPath().getString("data.items[0].voucher_type"));
        assertEquals("DRAFT", parentFilterTrue.jsonPath().getString("data.items[0].status"));

        Response parentFilterFalse = api(ALL).queryParam("parent", false)
            .queryParam("warehouse_id", wh).get("/api/v1/inventory/receipts");
        List<String> nonParentIds = parentFilterFalse.jsonPath().getList("data.items.id", String.class);
        assertTrue(nonParentIds.contains(receiptId.toString()));
        assertTrue(nonParentIds.contains(boParent.toString()));
        assertFalse(nonParentIds.contains(backorderId));
        Response backorderGet = api(ALL).get("/api/v1/inventory/receipts/{id}", backorderId);
        assertEquals(boParent.toString(), backorderGet.jsonPath().getString("data.parent_voucher_id"));

        // Lines for LOT_EXPIRY expose tracking_mode (A8) and uom/sku enrichment
        SkuRef skuLot = createSku("REC-SKU-LOT", null, "Lot receipt item", "LOT_EXPIRY", null);
        UUID lotReceipt = createDraftReceipt(wh, "OPENING_BALANCE", List.of(map(
            "sku_id", skuLot.id(), "expected_qty", 2, "unit_cost", 7)));
        Response lotLines = api(ALL).get("/api/v1/inventory/receipts/{id}/lines", lotReceipt);
        assertEquals("LOT_EXPIRY", lotLines.jsonPath().getString("data.items[0].tracking_mode"));
        assertEquals("REC-SKU-LOT", lotLines.jsonPath().getString("data.items[0].sku_code"));

        // Invalid date range query
        Response badFrom = api(ALL).queryParam("from", "not-a-date").get("/api/v1/inventory/receipts");
        assertError(badFrom, 400, "INV_VALIDATION_REQUIRED");
        assertEquals("from", badFrom.jsonPath().getString("errors[0].field"));

        // Cross-tenant isolation
        assertError(api(UUID.randomUUID(), actorId, ALL).get("/api/v1/inventory/receipts/{id}", receiptId),
            404, "ERR_VOUCHER_NOT_FOUND");
    }

    @Test
    void receiveBinResolutionMismatchAndFrozen() {
        UUID whSimple = createWarehouse("W-SIMPLE-R", "SIMPLE", "PHYSICAL", null, false);
        SkuRef sku = createSku("REC-BIN-SKU", null, "Bin item", "NONE", null);
        UUID receiptId = createDraftReceipt(whSimple, "PURCHASE_IN", List.of(map(
            "sku_id", sku.id(), "expected_qty", 3, "unit_cost", 10)));
        assertStatus(submitReceipt(receiptId), 200);
        UUID lineId = lineIds("/api/v1/inventory/receipts/" + receiptId + "/lines").get(0);
        String lineField = "lines[" + lineId + "].bin_id";

        Response required = receiveReceipt(receiptId, List.of(map(
            "line_id", lineId, "actual_qty", 3)), null);
        assertError(required, 400, "INV_BIN_REQUIRED");
        assertEquals(lineField, required.jsonPath().getString("errors[0].field"));
        assertEquals(whSimple.toString(), required.jsonPath().getString("params.warehouse_id"));
        assertEquals("SIMPLE", required.jsonPath().getString("params.bin_mode"));

        UUID whOther = createWarehouse("W-OTHER-R", "NONE", "PHYSICAL", null, false);
        Response otherBins = api(ALL).get("/api/v1/inventory/warehouses/{id}/bins", whOther);
        UUID otherBin = UUID.fromString(otherBins.jsonPath().getString("data.items[0].id"));
        Response mismatch = receiveReceipt(receiptId, List.of(map(
            "line_id", lineId, "actual_qty", 3, "bin_id", otherBin)), null);
        assertError(mismatch, 400, "INV_BIN_WAREHOUSE_MISMATCH");
        assertEquals(lineField, mismatch.jsonPath().getString("errors[0].field"));

        UUID frozen = createBin(whSimple, null, null, "BIN-FROZEN-R");
        assertStatus(freezeBin(frozen, true, "sealed"), 200);
        Response frozenResp = receiveReceipt(receiptId, List.of(map(
            "line_id", lineId, "actual_qty", 3, "bin_id", frozen)), null);
        assertError(frozenResp, 409, "INV_BIN_FROZEN");
        assertEquals(lineField, frozenResp.jsonPath().getString("errors[0].field"));
        assertEquals("BIN-FROZEN-R", frozenResp.jsonPath().getString("params.bin_code"));

        UUID defaultBin = createBin(whSimple, null, null, "BIN-DEFAULT-R");
        assertStatus(setDefaultBin(defaultBin), 200);
        Response ok = receiveReceipt(receiptId, List.of(map("line_id", lineId, "actual_qty", 3)), null);
        assertStatus(ok, 200);
        assertEquals("POSTED", ok.jsonPath().getString("data.status"));
        Response lines = api(ALL).get("/api/v1/inventory/receipts/{id}/lines", receiptId);
        assertEquals(defaultBin.toString(), lines.jsonPath().getString("data.items[0].bin_id"));
        assertEquals("BIN-DEFAULT-R", lines.jsonPath().getString("data.items[0].bin_code"));
        Response balances = api(ALL).queryParam("warehouse_id", whSimple)
            .queryParam("sku_id", sku.id()).get("/api/v1/inventory/stock-balances");
        assertStatus(balances, 200);
        assertEquals(1, balances.jsonPath().getList("data.items").size());
        assertEquals("BIN-DEFAULT-R", balances.jsonPath().getString("data.items[0].bin_code"));
        assertEquals(0, new BigDecimal("3").compareTo(new BigDecimal(
            balances.jsonPath().getString("data.items[0].on_hand_qty"))));
    }

    @Test
    void qcFlowForLotExpiryWarehouse() {
        TestDirectoryStub.setUserNames(Map.of(actorId, "QC Actor"));
        UUID whQc = createWarehouse("W-QC-R", "NONE", "PHYSICAL", null, true);
        SkuRef sku = createSku("REC-QC-SKU", null, "QC item", "LOT_EXPIRY", null);
        LocalDate expiry = LocalDate.now().plusDays(25);
        UUID receiptId = createDraftReceipt(whQc, "PURCHASE_IN", List.of(map(
            "sku_id", sku.id(), "expected_qty", 5, "unit_cost", 10, "lot_no", "LOT-QC-R1",
            "expiry_date", expiry.toString())));
        assertStatus(submitReceipt(receiptId), 200);
        UUID lineId = lineIds("/api/v1/inventory/receipts/" + receiptId + "/lines").get(0);
        Response received = receiveReceipt(receiptId, List.of(map(
            "line_id", lineId, "actual_qty", 5, "lot_no", "LOT-QC-R1",
            "expiry_date", expiry.toString())), null);
        assertStatus(received, 200);
        assertEquals("IN_QC", received.jsonPath().getString("data.status"));
        Response qcLines = api(ALL).get("/api/v1/inventory/receipts/{id}/lines", receiptId);
        assertEquals("PENDING", qcLines.jsonPath().getString("data.items[0].qc_status"));
        Response lots = api(ALL).queryParam("q", "LOT-QC-R1").get("/api/v1/inventory/lots");
        assertEquals("PENDING", lots.jsonPath().getString("data.items[0].qc_status"));
        assertEquals("REC-QC-SKU", lots.jsonPath().getString("data.items[0].sku_code"));

        // Nothing posted yet (only the incoming placeholder row exists)
        Response beforePost = api(ALL).queryParam("warehouse_id", whQc).queryParam("sku_id", sku.id())
            .get("/api/v1/inventory/stock-balances");
        assertStatus(beforePost, 200);
        BigDecimal beforeOnHand = BigDecimal.ZERO;
        BigDecimal beforeAvailable = BigDecimal.ZERO;
        for (Map<String, Object> item : beforePost.jsonPath().<Map<String, Object>>getList("data.items")) {
            beforeOnHand = beforeOnHand.add(new BigDecimal(String.valueOf(item.get("on_hand_qty"))));
            beforeAvailable = beforeAvailable.add(new BigDecimal(String.valueOf(item.get("available_qty"))));
        }
        assertEquals(0, BigDecimal.ZERO.compareTo(beforeOnHand), beforePost.asString());
        assertEquals(0, BigDecimal.ZERO.compareTo(beforeAvailable), beforePost.asString());

        Response sumMismatch = api(ALL).body(map("line_id", lineId, "pass_qty", 2, "fail_qty", 1))
            .post("/api/v1/inventory/receipts/{id}/qc", receiptId);
        assertError(sumMismatch, 422, "INV_QC_SUM_MISMATCH");
        assertEquals("2", sumMismatch.jsonPath().getString("params.pass_qty"));
        assertEquals("1", sumMismatch.jsonPath().getString("params.fail_qty"));
        assertEquals(0, new BigDecimal("5").compareTo(
            new BigDecimal(sumMismatch.jsonPath().getString("params.inspected_qty"))));
        assertError(api(ALL).body(map("line_id", UUID.randomUUID(), "pass_qty", 5, "fail_qty", 0))
            .post("/api/v1/inventory/receipts/{id}/qc", receiptId), 404, "INV_VOUCHER_LINE_NOT_FOUND");
        assertEquals("IN_QC", api(ALL).get("/api/v1/inventory/receipts/{id}", receiptId)
            .jsonPath().getString("data.status"));

        Response qc = api(ALL).body(map("line_id", lineId, "pass_qty", 3, "fail_qty", 2,
            "inspector_id", UUID.randomUUID()))
            .post("/api/v1/inventory/receipts/{id}/qc", receiptId);
        assertStatus(qc, 200);
        assertEquals("POSTED", qc.jsonPath().getString("data.status"));
        assertEquals("PARTIAL", api(ALL).get("/api/v1/inventory/receipts/{id}/lines", receiptId)
            .jsonPath().getString("data.items[0].qc_status"));
        Response lotsAfter = api(ALL).queryParam("q", "LOT-QC-R1").get("/api/v1/inventory/lots");
        assertEquals("FAIL", lotsAfter.jsonPath().getString("data.items[0].qc_status"));
        Response balances = api(ALL).queryParam("warehouse_id", whQc)
            .queryParam("sku_id", sku.id()).get("/api/v1/inventory/stock-balances");
        assertEquals(0, new BigDecimal("3").compareTo(new BigDecimal(
            balances.jsonPath().getString("data.items[0].on_hand_qty"))));
        assertEquals(0, new BigDecimal("3").compareTo(new BigDecimal(
            balances.jsonPath().getString("data.items[0].available_qty"))));
        assertEquals(0, new BigDecimal("0").compareTo(new BigDecimal(
            balances.jsonPath().getString("data.items[0].incoming_qty"))));
        assertError(api(ALL).body(map("line_id", lineId, "pass_qty", 5, "fail_qty", 0))
            .post("/api/v1/inventory/receipts/{id}/qc", receiptId), 409, "ERR_VOUCHER_INVALID_STATE");

        Response audit = api(ALL).queryParam("entity_type", "VOUCHER")
            .queryParam("entity_id", receiptId).get("/api/v1/inventory/audit");
        assertStatus(audit, 200);
        List<Map<String, Object>> rows = audit.jsonPath().getList("data.items");
        assertTrue(rows.size() >= 2, audit.asString());
        Map<String, Object> newest = rows.get(0);
        assertEquals("POST", newest.get("action"));
        assertEquals("QC Actor", newest.get("actor"));
        assertEquals(actorId.toString(), newest.get("actor_id"));
    }

    @Test
    void serialReceiptAppliesSerialsAndRejectsDuplicate() {
        UUID wh = createWarehouse("W-SER-R", "NONE", "PHYSICAL", null, false);
        SkuRef sku = createSku("REC-SER-SKU", null, "Serial receipt item", "SERIAL", null);
        UUID serialId = TestDb.seedSerial(tenantId, sku.id(), null, "SN-REC-001", "RETURNED", null, null);
        Response created = api(ALL).body(map("voucher_type", "PURCHASE_IN", "warehouse_id", wh,
            "lines", List.of(map("sku_id", sku.id(), "expected_qty", 1, "unit_cost", 20,
                "serial_ids", List.of(serialId.toString())))))
            .post("/api/v1/inventory/receipts");
        UUID receiptId = UUID.fromString(idOf(created, 201));
        assertStatus(submitReceipt(receiptId), 200);
        UUID lineId = lineIds("/api/v1/inventory/receipts/" + receiptId + "/lines").get(0);
        Response received = receiveReceipt(receiptId, List.of(map("line_id", lineId, "actual_qty", 1)),
            null);
        assertStatus(received, 200);
        assertEquals("POSTED", received.jsonPath().getString("data.status"));
        Response serial = api(ALL).queryParam("serial_no", "SN-REC-001")
            .get("/api/v1/inventory/serials");
        assertEquals("IN_STOCK", serial.jsonPath().getString("data.items[0].status"));
        assertEquals(wh.toString(), serial.jsonPath().getString("data.items[0].warehouse_id"));
        assertEquals("W-SER-R", serial.jsonPath().getString("data.items[0].current_warehouse_code"));

        // Duplicate serial in a new receipt is rejected at create because it is now IN_STOCK
        Response duplicate = api(ALL).body(map("voucher_type", "PURCHASE_IN", "warehouse_id", wh,
            "lines", List.of(map("sku_id", sku.id(), "expected_qty", 1, "unit_cost", 20,
                "serial_ids", List.of(serialId.toString())))))
            .post("/api/v1/inventory/receipts");
        assertError(duplicate, 409, "INV_SERIAL_DUPLICATE");
        assertEquals("SN-REC-001", duplicate.jsonPath().getString("params.serial_no"));
    }

    @Test
    void partialBackorderOnQcLotLineCreatesChildAndBooksIncoming() {
        TestDirectoryStub.setUserNames(Map.of(actorId, "Receipt QC Actor"));
        UUID whQc = createWarehouse("W-QC-BO", "NONE", "PHYSICAL", null, true);
        SkuRef skuLot = createSku("REC-QC-BO-LOT", null, "QC backorder lot", "LOT_EXPIRY", null);
        SkuRef skuNone = createSku("REC-QC-BO-NONE", null, "QC backorder none", "NONE", null);
        UUID receiptId = createDraftReceipt(whQc, "PURCHASE_IN", List.of(
            map("sku_id", skuLot.id(), "expected_qty", 10, "unit_cost", 5, "lot_no", "LOT-BO-01"),
            map("sku_id", skuNone.id(), "expected_qty", 5, "unit_cost", 5)));
        assertStatus(submitReceipt(receiptId), 200);
        List<UUID> ids = lineIds("/api/v1/inventory/receipts/" + receiptId + "/lines");
        assertEquals(2, ids.size());
        UUID lotLine = ids.get(0);
        UUID noneLine = ids.get(1);
        Response received = receiveReceipt(receiptId, List.of(
            map("line_id", lotLine, "actual_qty", 8, "lot_no", "LOT-BO-01"),
            map("line_id", noneLine, "actual_qty", 5)), "BACKORDER");
        assertStatus(received, 200);
        assertEquals("IN_QC", received.jsonPath().getString("data.status"));

        Response parentLines = api(ALL).get("/api/v1/inventory/receipts/{id}/lines", receiptId);
        assertStatus(parentLines, 200);
        assertEquals("PENDING", parentLines.jsonPath().getString("data.items[0].qc_status"));
        String backorderId = parentLines.jsonPath().getString("data.items[0].backorder_voucher_id");
        assertNotNull(backorderId);
        assertNull(parentLines.jsonPath().getString("data.items[1].backorder_voucher_id"));

        String parentNo = api(ALL).get("/api/v1/inventory/receipts/{id}", receiptId)
            .jsonPath().getString("data.voucher_no");
        Response backorder = api(ALL).get("/api/v1/inventory/receipts/{id}", backorderId);
        assertStatus(backorder, 200);
        assertEquals("DRAFT", backorder.jsonPath().getString("data.status"));
        assertEquals("PURCHASE_IN", backorder.jsonPath().getString("data.voucher_type"));
        assertEquals(parentNo + "-BO", backorder.jsonPath().getString("data.voucher_no"));
        assertEquals(receiptId.toString(), backorder.jsonPath().getString("data.parent_voucher_id"));
        Response backorderLines = api(ALL).get("/api/v1/inventory/receipts/{id}/lines", backorderId);
        assertStatus(backorderLines, 200);
        assertEquals(1, backorderLines.jsonPath().getList("data.items").size());
        assertEquals("REC-QC-BO-LOT", backorderLines.jsonPath().getString("data.items[0].sku_code"));
        assertEquals(0, new BigDecimal("2").compareTo(new BigDecimal(
            backorderLines.jsonPath().getString("data.items[0].expected_qty"))));

        Response parentFilter = api(ALL).queryParam("parent", true)
            .queryParam("status", "DRAFT").get("/api/v1/inventory/receipts");
        assertStatus(parentFilter, 200);
        assertEquals(List.of(backorderId),
            parentFilter.jsonPath().getList("data.items.id", String.class));

        Response lotBefore = api(ALL).queryParam("warehouse_id", whQc)
            .queryParam("sku_id", skuLot.id()).get("/api/v1/inventory/stock-balances");
        assertEquals(0, BigDecimal.ZERO.compareTo(sumField(lotBefore, "on_hand_qty")));
        assertEquals(0, new BigDecimal("12").compareTo(sumField(lotBefore, "incoming_qty")));

        Response qc = api(ALL).body(map("line_id", lotLine, "pass_qty", 8, "fail_qty", 0))
            .post("/api/v1/inventory/receipts/{id}/qc", receiptId);
        assertStatus(qc, 200);
        assertEquals("POSTED", qc.jsonPath().getString("data.status"));

        Response lotAfter = api(ALL).queryParam("warehouse_id", whQc)
            .queryParam("sku_id", skuLot.id()).get("/api/v1/inventory/stock-balances");
        assertEquals(0, new BigDecimal("8").compareTo(sumField(lotAfter, "on_hand_qty")));
        assertEquals(0, new BigDecimal("2").compareTo(sumField(lotAfter, "incoming_qty")));
        Response backorderAfter = api(ALL).get("/api/v1/inventory/receipts/{id}", backorderId);
        assertEquals("DRAFT", backorderAfter.jsonPath().getString("data.status"));
        assertEquals(backorderId, api(ALL).get("/api/v1/inventory/receipts/{id}/lines", receiptId)
            .jsonPath().getString("data.items[0].backorder_voucher_id"));

        // Regression: a non-QC line (qc_status null) in the same require_qc warehouse
        // still posts directly and creates its own -BO DRAFT child.
        SkuRef skuNone2 = createSku("REC-QC-BO-NONE2", null, "Non QC backorder", "NONE", null);
        UUID nonQcReceipt = createDraftReceipt(whQc, "PURCHASE_IN", List.of(
            map("sku_id", skuNone2.id(), "expected_qty", 10, "unit_cost", 4)));
        assertStatus(submitReceipt(nonQcReceipt), 200);
        UUID nonQcLine = lineIds("/api/v1/inventory/receipts/" + nonQcReceipt + "/lines").get(0);
        Response nonQcReceived = receiveReceipt(nonQcReceipt,
            List.of(map("line_id", nonQcLine, "actual_qty", 6)), "BACKORDER");
        assertStatus(nonQcReceived, 200);
        assertEquals("POSTED", nonQcReceived.jsonPath().getString("data.status"));
        String nonQcBackorderId = api(ALL)
            .get("/api/v1/inventory/receipts/{id}/lines", nonQcReceipt)
            .jsonPath().getString("data.items[0].backorder_voucher_id");
        assertNotNull(nonQcBackorderId);
        Response nonQcBackorder = api(ALL).get("/api/v1/inventory/receipts/{id}", nonQcBackorderId);
        assertEquals("DRAFT", nonQcBackorder.jsonPath().getString("data.status"));
        assertEquals(nonQcReceipt.toString(),
            nonQcBackorder.jsonPath().getString("data.parent_voucher_id"));
        Response nonQcBal = api(ALL).queryParam("warehouse_id", whQc)
            .queryParam("sku_id", skuNone2.id()).get("/api/v1/inventory/stock-balances");
        assertEquals(0, new BigDecimal("6").compareTo(sumField(nonQcBal, "on_hand_qty")));
        assertEquals(0, new BigDecimal("4").compareTo(sumField(nonQcBal, "incoming_qty")));
    }

    @Test
    void multiLineQcStateMachineRejectsNonQcLineAndPostsEachLineOnce() {
        TestDirectoryStub.setUserNames(Map.of(actorId, "QC State Actor"));
        UUID whQc = createWarehouse("W-QC-MULTI", "NONE", "PHYSICAL", null, true);
        SkuRef skuA = createSku("REC-QC-MULTI-A", null, "QC multi A", "LOT_EXPIRY", null);
        SkuRef skuB = createSku("REC-QC-MULTI-B", null, "QC multi B", "LOT_EXPIRY", null);
        SkuRef skuNone = createSku("REC-QC-MULTI-NONE", null, "QC multi none", "NONE", null);
        UUID serialId = TestDb.seedSerial(tenantId, skuB.id(), null, "SN-QC-MULTI-01",
            "RETURNED", null, null);
        UUID receiptId = createDraftReceipt(whQc, "PURCHASE_IN", List.of(
            map("sku_id", skuA.id(), "expected_qty", 5, "unit_cost", 3, "lot_no", "LOT-MULTI-A"),
            map("sku_id", skuNone.id(), "expected_qty", 6, "unit_cost", 3),
            map("sku_id", skuB.id(), "expected_qty", 4, "unit_cost", 3, "lot_no", "LOT-MULTI-B")));
        assertStatus(submitReceipt(receiptId), 200);
        List<UUID> ids = lineIds("/api/v1/inventory/receipts/" + receiptId + "/lines");
        assertEquals(3, ids.size());
        UUID lineA = ids.get(0);
        UUID lineNone = ids.get(1);
        UUID lineB = ids.get(2);
        Response received = receiveReceipt(receiptId, List.of(
            map("line_id", lineA, "actual_qty", 5, "lot_no", "LOT-MULTI-A"),
            map("line_id", lineNone, "actual_qty", 6),
            map("line_id", lineB, "actual_qty", 4, "lot_no", "LOT-MULTI-B",
                "serial_ids", List.of(serialId.toString()))), null);
        assertStatus(received, 200);
        assertEquals("IN_QC", received.jsonPath().getString("data.status"));
        Response linesBefore = api(ALL).get("/api/v1/inventory/receipts/{id}/lines", receiptId);
        assertEquals("PENDING", linesBefore.jsonPath().getString("data.items[0].qc_status"));
        assertNull(linesBefore.jsonPath().getString("data.items[1].qc_status"));
        assertEquals("PENDING", linesBefore.jsonPath().getString("data.items[2].qc_status"));

        // Non-QC line (qc_status null): controlled 409, voucher intact, no stock moves.
        Response nonQcQc = api(ALL).body(map("line_id", lineNone, "pass_qty", 6, "fail_qty", 0))
            .post("/api/v1/inventory/receipts/{id}/qc", receiptId);
        assertError(nonQcQc, 409, "ERR_VOUCHER_INVALID_STATE");
        assertEquals(receiptId.toString(), nonQcQc.jsonPath().getString("params.voucher_id"));
        assertEquals("IN_QC", nonQcQc.jsonPath().getString("params.current_status"));
        assertEquals(lineNone.toString(), nonQcQc.jsonPath().getString("params.line_id"));
        assertEquals("", nonQcQc.jsonPath().getString("params.qc_status"));
        assertEquals("IN_QC", api(ALL).get("/api/v1/inventory/receipts/{id}", receiptId)
            .jsonPath().getString("data.status"));
        Response aBalBefore = api(ALL).queryParam("warehouse_id", whQc)
            .queryParam("sku_id", skuA.id()).get("/api/v1/inventory/stock-balances");
        assertEquals(0, BigDecimal.ZERO.compareTo(sumField(aBalBefore, "on_hand_qty")));

        // First pending line -> 200 but voucher stays IN_QC; posted exactly once.
        Response qcA = api(ALL).body(map("line_id", lineA, "pass_qty", 5, "fail_qty", 0))
            .post("/api/v1/inventory/receipts/{id}/qc", receiptId);
        assertStatus(qcA, 200);
        assertEquals("IN_QC", qcA.jsonPath().getString("data.status"));
        Response linesAfterA = api(ALL).get("/api/v1/inventory/receipts/{id}/lines", receiptId);
        assertEquals("PASS", linesAfterA.jsonPath().getString("data.items[0].qc_status"));
        assertEquals("PENDING", linesAfterA.jsonPath().getString("data.items[2].qc_status"));
        Response cardA = api(ALL).queryParam("sku_id", skuA.id()).queryParam("warehouse_id", whQc)
            .get("/api/v1/inventory/stock-card");
        assertStatus(cardA, 200);
        assertEquals(1, cardA.jsonPath().getList("data.items").size());
        assertEquals(0, new BigDecimal("5").compareTo(new BigDecimal(
            cardA.jsonPath().getString("data.items[0].qty_delta"))));
        Response aBalAfter = api(ALL).queryParam("warehouse_id", whQc)
            .queryParam("sku_id", skuA.id()).get("/api/v1/inventory/stock-balances");
        assertEquals(0, new BigDecimal("5").compareTo(sumField(aBalAfter, "on_hand_qty")));
        assertEquals(0, BigDecimal.ZERO.compareTo(sumField(aBalAfter, "incoming_qty")));

        // Repeating QC on an already inspected line is rejected and must not double-post.
        Response qcAAgain = api(ALL).body(map("line_id", lineA, "pass_qty", 5, "fail_qty", 0))
            .post("/api/v1/inventory/receipts/{id}/qc", receiptId);
        assertError(qcAAgain, 409, "ERR_VOUCHER_INVALID_STATE");
        assertEquals(lineA.toString(), qcAAgain.jsonPath().getString("params.line_id"));
        assertEquals("PASS", qcAAgain.jsonPath().getString("params.qc_status"));
        assertEquals(1, api(ALL).queryParam("sku_id", skuA.id()).queryParam("warehouse_id", whQc)
            .get("/api/v1/inventory/stock-card").jsonPath().getList("data.items").size());
        Response aBalRepeat = api(ALL).queryParam("warehouse_id", whQc)
            .queryParam("sku_id", skuA.id()).get("/api/v1/inventory/stock-balances");
        assertEquals(0, new BigDecimal("5").compareTo(sumField(aBalRepeat, "on_hand_qty")));

        // Last pending line -> voucher POSTED; serial applied exactly once.
        Response qcB = api(ALL).body(map("line_id", lineB, "pass_qty", 4, "fail_qty", 0))
            .post("/api/v1/inventory/receipts/{id}/qc", receiptId);
        assertStatus(qcB, 200);
        assertEquals("POSTED", qcB.jsonPath().getString("data.status"));
        Response linesAfterB = api(ALL).get("/api/v1/inventory/receipts/{id}/lines", receiptId);
        assertEquals("PASS", linesAfterB.jsonPath().getString("data.items[2].qc_status"));
        Response serial = api(ALL).queryParam("serial_no", "SN-QC-MULTI-01")
            .get("/api/v1/inventory/serials");
        assertEquals("IN_STOCK", serial.jsonPath().getString("data.items[0].status"));
        assertEquals(whQc.toString(), serial.jsonPath().getString("data.items[0].warehouse_id"));
        Response cardB = api(ALL).queryParam("sku_id", skuB.id()).queryParam("warehouse_id", whQc)
            .get("/api/v1/inventory/stock-card");
        assertEquals(1, cardB.jsonPath().getList("data.items").size());
        assertEquals(0, new BigDecimal("4").compareTo(new BigDecimal(
            cardB.jsonPath().getString("data.items[0].qty_delta"))));
        Response bBal = api(ALL).queryParam("warehouse_id", whQc).queryParam("sku_id", skuB.id())
            .get("/api/v1/inventory/stock-balances");
        assertEquals(0, new BigDecimal("4").compareTo(sumField(bBal, "on_hand_qty")));
        assertEquals(0, BigDecimal.ZERO.compareTo(sumField(bBal, "incoming_qty")));

        Response audit = api(ALL).queryParam("entity_type", "VOUCHER")
            .queryParam("entity_id", receiptId).get("/api/v1/inventory/audit");
        assertStatus(audit, 200);
        List<String> actions = audit.jsonPath().getList("data.items.action", String.class);
        assertEquals(1, actions.stream().filter("POST"::equals).count());

        // Once POSTED, /qc on any line (including non-QC) is rejected and state intact.
        Response afterPosted = api(ALL).body(map("line_id", lineNone, "pass_qty", 6, "fail_qty", 0))
            .post("/api/v1/inventory/receipts/{id}/qc", receiptId);
        assertError(afterPosted, 409, "ERR_VOUCHER_INVALID_STATE");
        assertEquals("POSTED", afterPosted.jsonPath().getString("params.current_status"));
        assertEquals("POSTED", api(ALL).get("/api/v1/inventory/receipts/{id}", receiptId)
            .jsonPath().getString("data.status"));
    }

    private static BigDecimal sumField(Response response, String field) {
        assertStatus(response, 200);
        List<Map<String, Object>> items = response.jsonPath().getList("data.items");
        BigDecimal sum = BigDecimal.ZERO;
        for (Map<String, Object> item : items) {
            Object value = item.get(field);
            if (value != null) {
                sum = sum.add(new BigDecimal(String.valueOf(value)));
            }
        }
        return sum;
    }
}
