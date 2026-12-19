package com.vn9melody.openerp.plugins.inventory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vn9melody.openerp.plugins.inventory.support.InventoryApiTestBase;
import com.vn9melody.openerp.plugins.inventory.support.TestDb;
import com.vn9melody.openerp.plugins.inventory.support.TestDirectoryStub;
import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.response.Response;
import java.math.BigDecimal;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** DES-API §5.3 N4-N6/A1/A6/A8 — transfer read, dispatch, receive validation, discrepancies and resolve. */
@QuarkusTest
@QuarkusTestResource(InventoryTestEnv.class)
class InventoryTransferRework4Test extends InventoryApiTestBase {

    private static final String TRANSFERS = "/api/v1/inventory/transfers";

    private Response postTransfer(UUID from, UUID to, String mode, SkuRef sku, BigDecimal qty,
                                  UUID binId) {
        return api(ALL).body(map("from_warehouse_id", from, "to_warehouse_id", to, "mode", mode,
            "lines", List.of(map("sku_id", sku.id(), "qty", qty, "bin_id", binId))))
            .post(TRANSFERS);
    }

    private UUID createTransfer(UUID from, UUID to, SkuRef sku, BigDecimal qty, UUID binId) {
        return UUID.fromString(idOf(postTransfer(from, to, "TWO_STEP", sku, qty, binId), 201));
    }

    private Response receiveTransfer(UUID id, List<Map<String, Object>> lines) {
        return api(ALL).body(map("lines", lines)).post(TRANSFERS + "/{id}/receive", id);
    }

    @Test
    void transferReadDispatchReceiveDiscrepancyResolveFlow() {
        TestDirectoryStub.setUserNames(Map.of(actorId, "Maker", otherActorId, "Checker"));
        UUID whA = createWarehouse("W-TR-A", "NONE", "PHYSICAL", null, false);
        UUID whB = createWarehouse("W-TR-B", "NONE", "PHYSICAL", null, false);
        UUID whC = createWarehouse("W-TR-C", "NONE", "PHYSICAL", null, false);
        SkuRef sku = createSku("TR-SKU-1", null, "Transfer item", "NONE", null);
        receiveStock(whA, sku, new BigDecimal("10"), new BigDecimal("10"), null, null, null);

        assertError(postTransfer(whA, whA, "TWO_STEP", sku, BigDecimal.ONE, null),
            409, "INV_SAME_WAREHOUSE_ONE_STEP");
        Response badMode = postTransfer(whA, whB, "ONE_STEP", sku, BigDecimal.ONE, null);
        assertError(badMode, 400, "INV_VALIDATION_REQUIRED");
        assertEquals("mode", badMode.jsonPath().getString("errors[0].field"));
        Response noLines = api(ALL).body(map("from_warehouse_id", whA, "to_warehouse_id", whB,
            "mode", "TWO_STEP")).post(TRANSFERS);
        assertError(noLines, 400, "INV_VALIDATION_REQUIRED");
        assertEquals("lines", noLines.jsonPath().getString("errors[0].field"));

        UUID transfer1 = createTransfer(whA, whB, sku, new BigDecimal("4"), null);
        Response t1 = api(ALL).get(TRANSFERS + "/{id}", transfer1);
        assertStatus(t1, 200);
        assertEquals("INV_TRANSFER_GET_SUCCESS", t1.jsonPath().getString("code"));
        assertEquals(transfer1.toString(), t1.jsonPath().getString("data.id"));
        assertEquals("READY_TO_DISPATCH", t1.jsonPath().getString("data.status"));
        assertFalse(t1.jsonPath().getMap("data").containsKey("parent_voucher_id"));
        Response t1Lines = api(ALL).get(TRANSFERS + "/{id}/lines", transfer1);
        assertStatus(t1Lines, 200);
        assertEquals("INV_TRANSFER_LINES_SUCCESS", t1Lines.jsonPath().getString("code"));
        assertEquals(1, t1Lines.jsonPath().getList("data.items").size());
        assertEquals("TR-SKU-1", t1Lines.jsonPath().getString("data.items[0].sku_code"));
        assertEquals("Transfer item", t1Lines.jsonPath().getString("data.items[0].sku_name"));
        assertEquals("EA", t1Lines.jsonPath().getString("data.items[0].uom_code"));
        assertEquals("NONE", t1Lines.jsonPath().getString("data.items[0].tracking_mode"));
        assertEquals(0, new BigDecimal("4").compareTo(new BigDecimal(
            t1Lines.jsonPath().getString("data.items[0].expected_qty"))));
        UUID line1 = UUID.fromString(t1Lines.jsonPath().getString("data.items[0].id"));
        Response noDisc = api(ALL).get(TRANSFERS + "/{id}/discrepancies", transfer1);
        assertStatus(noDisc, 200);
        assertEquals("INV_TRANSFER_DISCREPANCIES_SUCCESS", noDisc.jsonPath().getString("code"));
        assertTrue(noDisc.jsonPath().getList("data.items").isEmpty());

        // A6 warehouse filter (from OR to) and validation
        UUID transfer2 = createTransfer(whB, whA, sku, BigDecimal.ONE, null);
        UUID transfer3 = createTransfer(whC, whB, sku, BigDecimal.ONE, null);
        Response filtered = api(ALL).queryParam("warehouse_id", whA).get(TRANSFERS);
        assertStatus(filtered, 200);
        Set<String> filteredIds = new HashSet<>(filtered.jsonPath().getList("data.items.id",
            String.class));
        assertEquals(Set.of(transfer1.toString(), transfer2.toString()), filteredIds);
        assertFalse(filteredIds.contains(transfer3.toString()));
        Response badFilter = api(ALL).queryParam("warehouse_id", "nope").get(TRANSFERS);
        assertError(badFilter, 400, "INV_VALIDATION_REQUIRED");
        assertEquals("warehouse_id", badFilter.jsonPath().getString("errors[0].field"));
        assertError(api(UUID.randomUUID(), actorId, ALL).get(TRANSFERS + "/{id}", transfer1),
            404, "ERR_VOUCHER_NOT_FOUND");

        // Dispatch
        Response dispatched = api(ALL).body(map()).post(TRANSFERS + "/{id}/dispatch", transfer1);
        assertStatus(dispatched, 200);
        assertEquals("IN_TRANSIT", dispatched.jsonPath().getString("data.status"));
        assertError(api(ALL).body(map()).post(TRANSFERS + "/{id}/dispatch", transfer1),
            409, "ERR_VOUCHER_INVALID_STATE");
        assertBalance(whA, sku, "6", "0");
        assertBalance(whB, sku, "0", "4");

        // Receive validations
        assertError(receiveTransfer(transfer2, List.of(map("line_id", UUID.randomUUID(),
            "received_qty", 1))), 404, "INV_TRANSIT_NOT_FOUND");
        Response emptyLines = receiveTransfer(transfer1, List.of());
        assertError(emptyLines, 400, "INV_VALIDATION_REQUIRED");
        assertEquals("lines", emptyLines.jsonPath().getString("errors[0].field"));
        assertEquals(List.of(line1.toString()), emptyLines.jsonPath().getList("params.missing"));
        UUID extra = UUID.randomUUID();
        Response extraLine = receiveTransfer(transfer1, List.of(map("line_id", extra,
            "received_qty", 4)));
        assertError(extraLine, 400, "INV_VALIDATION_REQUIRED");
        assertEquals(List.of(extra.toString()), extraLine.jsonPath().getList("params.unexpected"));
        assertEquals(List.of(line1.toString()), extraLine.jsonPath().getList("params.missing"));
        Response duplicate = receiveTransfer(transfer1, List.of(
            map("line_id", line1, "received_qty", 4), map("line_id", line1, "received_qty", 4)));
        assertError(duplicate, 400, "INV_VALIDATION_REQUIRED");
        assertEquals(List.of(line1.toString()), duplicate.jsonPath().getList("params.duplicate"));
        Response negativeReceived = receiveTransfer(transfer1, List.of(map("line_id", line1,
            "received_qty", -1)));
        assertError(negativeReceived, 400, "INV_VALIDATION_REQUIRED");
        assertEquals("lines[" + line1 + "].received_qty",
            negativeReceived.jsonPath().getString("errors[0].field"));
        Response negativeDamaged = receiveTransfer(transfer1, List.of(map("line_id", line1,
            "received_qty", 0, "damaged_qty", -1, "reason_code", "DAMAGED")));
        assertError(negativeDamaged, 400, "INV_VALIDATION_REQUIRED");
        assertEquals("lines[" + line1 + "].damaged_qty",
            negativeDamaged.jsonPath().getString("errors[0].field"));
        Response tooMuchDamaged = receiveTransfer(transfer1, List.of(map("line_id", line1,
            "received_qty", 3, "damaged_qty", 2, "reason_code", "DAMAGED")));
        assertError(tooMuchDamaged, 400, "INV_VALIDATION_REQUIRED");
        assertEquals("lines[" + line1 + "].damaged_qty",
            tooMuchDamaged.jsonPath().getString("errors[0].field"));
        assertEquals(0, new BigDecimal("4").compareTo(new BigDecimal(
            tooMuchDamaged.jsonPath().getString("params.dispatched_qty"))));
        Response gapNoReason = receiveTransfer(transfer1, List.of(map("line_id", line1,
            "received_qty", 2, "damaged_qty", 0)));
        assertError(gapNoReason, 400, "INV_DISCREPANCY_REASON_REQUIRED");
        assertEquals("lines[" + line1 + "].reason_code",
            gapNoReason.jsonPath().getString("errors[0].field"));
        assertEquals(line1.toString(), gapNoReason.jsonPath().getString("params.line_id"));
        assertEquals("IN_TRANSIT", api(ALL).get(TRANSFERS + "/{id}", transfer1)
            .jsonPath().getString("data.status"));
        assertBalance(whB, sku, "0", "4");

        // Partial receive with discrepancy
        Response partial = receiveTransfer(transfer1, List.of(map("line_id", line1,
            "received_qty", 2, "damaged_qty", 1, "reason_code", "DAMAGED")));
        assertStatus(partial, 200);
        assertEquals("RECEIVED_WITH_DISCREPANCY", partial.jsonPath().getString("data.status"));
        Response t1LinesAfter = api(ALL).get(TRANSFERS + "/{id}/lines", transfer1);
        assertEquals(0, new BigDecimal("2").compareTo(new BigDecimal(
            t1LinesAfter.jsonPath().getString("data.items[0].received_qty"))));
        assertBalance(whB, sku, "2", "0");
        Response discrepancies = api(ALL).get(TRANSFERS + "/{id}/discrepancies", transfer1);
        assertStatus(discrepancies, 200);
        List<Map<String, Object>> discItems = discrepancies.jsonPath().getList("data.items");
        assertEquals(1, discItems.size());
        Map<String, Object> disc = discItems.get(0);
        String discId = String.valueOf(disc.get("id"));
        assertEquals(transfer1.toString(), disc.get("voucher_id"));
        assertEquals(line1.toString(), disc.get("line_id"));
        assertEquals(1, ((Number) disc.get("line_no")).intValue());
        assertEquals(sku.id().toString(), disc.get("sku_id"));
        assertEquals("TR-SKU-1", disc.get("sku_code"));
        assertEquals(0, new BigDecimal("4").compareTo(new BigDecimal(
            String.valueOf(disc.get("dispatched_qty")))));
        assertEquals(0, new BigDecimal("2").compareTo(new BigDecimal(
            String.valueOf(disc.get("received_qty")))));
        assertEquals(0, new BigDecimal("1").compareTo(new BigDecimal(
            String.valueOf(disc.get("damaged_qty")))));
        assertEquals(0, new BigDecimal("2").compareTo(new BigDecimal(
            String.valueOf(disc.get("discrepancy_qty")))));
        assertEquals("DAMAGED", disc.get("reason_code"));
        assertEquals("OPEN", disc.get("resolution_status"));
        assertFalse(disc.containsKey("resolved_by_name"));
        assertFalse(disc.containsKey("lot_no"));

        // Resolve validations
        Response resolveWrongStatus = api(ALL).body(map("line_id", UUID.randomUUID(),
            "resolution", "DISPOSED", "reason", "x")).post(TRANSFERS
            + "/{id}/resolve-discrepancy", transfer2);
        assertError(resolveWrongStatus, 409, "ERR_VOUCHER_INVALID_STATE");
        Response resolveUnknownLine = asActor(otherActorId, ALL).body(map(
            "line_id", UUID.randomUUID(), "resolution", "DISPOSED", "reason", "x"))
            .post(TRANSFERS + "/{id}/resolve-discrepancy", transfer1);
        assertError(resolveUnknownLine, 404, "INV_VOUCHER_LINE_NOT_FOUND");

        Response selfResolve = api(ALL).body(map("line_id", line1, "resolution", "DISPOSED",
            "reason", "approved loss")).post(TRANSFERS + "/{id}/resolve-discrepancy", transfer1);
        assertError(selfResolve, 403, "SOD_VIOLATION");
        assertEquals(actorId.toString(), selfResolve.jsonPath().getString("params.actor_id"));
        assertEquals(actorId.toString(), selfResolve.jsonPath().getString("params.maker_id"));

        Response badResolution = asActor(otherActorId, ALL).body(map("line_id", line1,
            "resolution", "OPEN", "reason", "x")).post(TRANSFERS + "/{id}/resolve-discrepancy",
            transfer1);
        assertError(badResolution, 400, "INV_VALIDATION_REQUIRED");
        assertEquals("resolution", badResolution.jsonPath().getString("errors[0].field"));
        Response noReason = asActor(otherActorId, ALL).body(map("line_id", line1,
            "resolution", "DISPOSED")).post(TRANSFERS + "/{id}/resolve-discrepancy", transfer1);
        assertError(noReason, 400, "INV_DISCREPANCY_REASON_REQUIRED");
        assertEquals("reason", noReason.jsonPath().getString("errors[0].field"));

        TestDb.execute("UPDATE stock_balances SET in_transit_qty = 3 WHERE tenant_id = ? "
            + "AND warehouse_id = ? AND sku_id = ? AND bin_id IS NULL AND lot_id IS NULL",
            tenantId, whB, sku.id());
        Response transitNotZero = asActor(otherActorId, ALL).body(map("line_id", line1,
            "resolution", "DISPOSED", "reason", "approved loss"))
            .post(TRANSFERS + "/{id}/resolve-discrepancy", transfer1);
        assertError(transitNotZero, 409, "INV_TRANSIT_NOT_ZERO");
        assertEquals(0, new BigDecimal("3").compareTo(new BigDecimal(
            transitNotZero.jsonPath().getString("params.in_transit_qty"))));
        TestDb.execute("UPDATE stock_balances SET in_transit_qty = 0 WHERE tenant_id = ? "
            + "AND warehouse_id = ? AND sku_id = ? AND bin_id IS NULL AND lot_id IS NULL",
            tenantId, whB, sku.id());

        Response resolved = asActor(otherActorId, ALL).body(map("line_id", line1,
            "resolution", "DISPOSED", "reason", "approved loss"))
            .post(TRANSFERS + "/{id}/resolve-discrepancy", transfer1);
        assertStatus(resolved, 200);
        assertEquals("INV_DISCREPANCY_RESOLVED", resolved.jsonPath().getString("code"));
        assertEquals("POSTED", resolved.jsonPath().getString("data.status"));
        assertError(asActor(otherActorId, ALL).body(map("line_id", line1, "resolution", "CLEARED",
            "reason", "again")).post(TRANSFERS + "/{id}/resolve-discrepancy", transfer1),
            409, "ERR_VOUCHER_INVALID_STATE");

        Response resolvedDisc = api(ALL).get(TRANSFERS + "/{id}/discrepancies", transfer1);
        Map<String, Object> resolvedItem = resolvedDisc.jsonPath().getList("data.items", Map.class).get(0);
        assertEquals("DISPOSED", resolvedItem.get("resolution_status"));
        assertEquals("Checker", resolvedItem.get("resolved_by_name"));
        assertNotNull(resolvedItem.get("resolved_at"));

        Response discAudit = api(ALL).queryParam("entity_type", "TRANSFER_DISCREPANCY")
            .queryParam("entity_id", discId).get("/api/v1/inventory/audit");
        assertStatus(discAudit, 200);
        Map<String, Object> discAuditNewest = discAudit.jsonPath().getList("data.items", Map.class).get(0);
        assertEquals("UPDATE", discAuditNewest.get("action"));
        assertEquals("approved loss", discAuditNewest.get("reason"));
        assertEquals("Checker", discAuditNewest.get("actor"));
        assertEquals(otherActorId.toString(), discAuditNewest.get("actor_id"));
        Response voucherAudit = api(ALL).queryParam("entity_type", "VOUCHER")
            .queryParam("entity_id", transfer1).get("/api/v1/inventory/audit");
        List<String> actions = voucherAudit.jsonPath().getList("data.items.action", String.class);
        assertTrue(actions.contains("CREATE"), actions.toString());
        assertTrue(actions.contains("STATUS_CHANGE"), actions.toString());
        assertTrue(actions.contains("POST"), actions.toString());

        // Full receive on a separate transfer posts without discrepancy
        UUID transfer4 = createTransfer(whA, whB, sku, new BigDecimal("2"), null);
        assertStatus(api(ALL).body(map()).post(TRANSFERS + "/{id}/dispatch", transfer4), 200);
        UUID line4 = lineIds(TRANSFERS + "/" + transfer4 + "/lines").get(0);
        Response fullReceive = receiveTransfer(transfer4, List.of(map("line_id", line4,
            "received_qty", 2)));
        assertStatus(fullReceive, 200);
        assertEquals("POSTED", fullReceive.jsonPath().getString("data.status"));
        assertBalance(whB, sku, "4", "0");
        assertTrue(api(ALL).get(TRANSFERS + "/{id}/discrepancies", transfer4)
            .jsonPath().getList("data.items").isEmpty());
    }

    @Test
    void destinationBinResolutionAndFrozenBins() {
        UUID whA = createWarehouse("W-TB-A", "NONE", "PHYSICAL", null, false);
        UUID whSimple = createWarehouse("W-TB-S", "SIMPLE", "PHYSICAL", null, false);
        UUID defaultBin = createBin(whSimple, null, null, "TB-DEF");
        assertStatus(setDefaultBin(defaultBin), 200);
        UUID frozenBin = createBin(whSimple, null, null, "TB-FROZEN");
        assertStatus(freezeBin(frozenBin, true, "quarantine"), 200);
        UUID whNoBin = createWarehouse("W-TB-NOBIN", "SIMPLE", "PHYSICAL", null, false);
        SkuRef sku = createSku("TR-BIN-SKU", null, "Bin transfer item", "NONE", null);
        receiveStock(whA, sku, new BigDecimal("10"), new BigDecimal("10"), null, null, null);

        // create with frozen source bin
        Response createFrozenSource = postTransfer(whSimple, whA, "TWO_STEP", sku, BigDecimal.ONE,
            frozenBin);
        assertError(createFrozenSource, 409, "INV_BIN_FROZEN");
        assertEquals("lines[0].bin_id", createFrozenSource.jsonPath().getString("errors[0].field"));

        // destination uses default bin
        UUID toSimple = createTransfer(whA, whSimple, sku, BigDecimal.ONE, null);
        UUID toSimpleLine = lineIds(TRANSFERS + "/" + toSimple + "/lines").get(0);
        assertStatus(api(ALL).body(map()).post(TRANSFERS + "/{id}/dispatch", toSimple), 200);
        Response receivedDefault = receiveTransfer(toSimple, List.of(map("line_id", toSimpleLine,
            "received_qty", 1)));
        assertStatus(receivedDefault, 200);
        assertEquals("POSTED", receivedDefault.jsonPath().getString("data.status"));
        Response simpleLines = api(ALL).get(TRANSFERS + "/{id}/lines", toSimple);
        assertEquals(defaultBin.toString(), simpleLines.jsonPath().getString("data.items[0].bin_id"));
        assertEquals("TB-DEF", simpleLines.jsonPath().getString("data.items[0].bin_code"));

        // destination without default bin -> INV_BIN_REQUIRED
        UUID toNoBin = createTransfer(whA, whNoBin, sku, BigDecimal.ONE, null);
        UUID toNoBinLine = lineIds(TRANSFERS + "/" + toNoBin + "/lines").get(0);
        assertStatus(api(ALL).body(map()).post(TRANSFERS + "/{id}/dispatch", toNoBin), 200);
        Response noBin = receiveTransfer(toNoBin, List.of(map("line_id", toNoBinLine,
            "received_qty", 1)));
        assertError(noBin, 400, "INV_BIN_REQUIRED");
        assertEquals("lines[" + toNoBinLine + "].bin_id",
            noBin.jsonPath().getString("errors[0].field"));
        assertEquals("SIMPLE", noBin.jsonPath().getString("params.bin_mode"));

        // destination explicit frozen bin -> INV_BIN_FROZEN
        UUID toFrozen = createTransfer(whA, whSimple, sku, BigDecimal.ONE, null);
        UUID toFrozenLine = lineIds(TRANSFERS + "/" + toFrozen + "/lines").get(0);
        assertStatus(api(ALL).body(map()).post(TRANSFERS + "/{id}/dispatch", toFrozen), 200);
        Response frozenDest = receiveTransfer(toFrozen, List.of(map("line_id", toFrozenLine,
            "received_qty", 1, "bin_id", frozenBin)));
        assertError(frozenDest, 409, "INV_BIN_FROZEN");
        assertEquals("lines[" + toFrozenLine + "].bin_id",
            frozenDest.jsonPath().getString("errors[0].field"));
        assertEquals("TB-FROZEN", frozenDest.jsonPath().getString("params.bin_code"));
    }

    private void assertBalance(UUID warehouseId, SkuRef sku, String onHand, String inTransit) {
        Response response = api(ALL).queryParam("warehouse_id", warehouseId)
            .queryParam("sku_id", sku.id()).get("/api/v1/inventory/stock-balances");
        assertStatus(response, 200);
        List<Map<String, Object>> items = response.jsonPath().getList("data.items");
        if ("0".equals(onHand) && "0".equals(inTransit)) {
            assertTrue(items.isEmpty() || (new BigDecimal("0").compareTo(
                new BigDecimal(String.valueOf(items.get(0).get("on_hand_qty")))) == 0
                && new BigDecimal("0").compareTo(new BigDecimal(
                    String.valueOf(items.get(0).get("in_transit_qty")))) == 0));
            return;
        }
        assertFalse(items.isEmpty(), response.asString());
        BigDecimal totalOnHand = BigDecimal.ZERO;
        BigDecimal totalTransit = BigDecimal.ZERO;
        for (Map<String, Object> item : items) {
            totalOnHand = totalOnHand.add(new BigDecimal(String.valueOf(item.get("on_hand_qty"))));
            totalTransit = totalTransit.add(new BigDecimal(String.valueOf(item.get("in_transit_qty"))));
        }
        assertEquals(0, new BigDecimal(onHand).compareTo(totalOnHand), response.asString());
        assertEquals(0, new BigDecimal(inTransit).compareTo(totalTransit), response.asString());
    }
}
