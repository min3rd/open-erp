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
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** DES-API §5.5/§5.8/§5.10 — reversal (A1), period lock enrichment, SoD and posting block. */
@QuarkusTest
@QuarkusTestResource(InventoryTestEnv.class)
class InventoryReversalPeriodRework4Test extends InventoryApiTestBase {

    @Test
    void reverseValidatesReasonSoDCreatesReversalAndAudit() {
        TestDirectoryStub.setUserNames(Map.of(actorId, "Maker", otherActorId, "Approver"));
        UUID wh = createWarehouse("W-REV", "NONE", "PHYSICAL", null, false);
        SkuRef sku = createSku("REV-SKU-1", null, "Reverse item", "NONE", null);
        ReceiptFlow flow = receiveStock(wh, sku, new BigDecimal("5"), new BigDecimal("10"), null,
            null, null);
        UUID receiptId = flow.receiptId();

        Response missingReason = asActor(otherActorId, ALL).body(map())
            .post("/api/v1/inventory/vouchers/{id}/reverse", receiptId);
        assertError(missingReason, 400, "INV_VALIDATION_REQUIRED");
        assertEquals("reason", missingReason.jsonPath().getString("errors[0].field"));

        Response selfReverse = api(ALL).body(map("reason", "wrong entry"))
            .post("/api/v1/inventory/vouchers/{id}/reverse", receiptId);
        assertError(selfReverse, 403, "SOD_VIOLATION");
        assertEquals(actorId.toString(), selfReverse.jsonPath().getString("params.actor_id"));
        assertEquals(actorId.toString(), selfReverse.jsonPath().getString("params.maker_id"));

        Response reversed = asActor(otherActorId, ALL).body(map("reason", "wrong entry"))
            .post("/api/v1/inventory/vouchers/{id}/reverse", receiptId);
        assertStatus(reversed, 200);
        assertEquals("INV_VOUCHER_REVERSED", reversed.jsonPath().getString("code"));
        String reversalId = reversed.jsonPath().getString("data.id");
        assertNotNull(reversalId);
        assertFalse(receiptId.toString().equals(reversalId));
        assertEquals("REVERSAL", reversed.jsonPath().getString("data.voucher_type"));
        assertEquals("POSTED", reversed.jsonPath().getString("data.status"));
        assertEquals(receiptId.toString(), reversed.jsonPath().getString("data.reversal_of_id"));

        Response original = api(ALL).get("/api/v1/inventory/receipts/{id}", receiptId);
        assertStatus(original, 200);
        assertEquals("REVERSED", original.jsonPath().getString("data.status"));
        assertEquals(reversalId, original.jsonPath().getString("data.reversal_voucher_id"));
        assertFalse(original.jsonPath().getMap("data").containsKey("reversal_of_id"));
        assertFalse(original.jsonPath().getMap("data").containsKey("parent_voucher_id"));

        Response reversal = api(ALL).get("/api/v1/inventory/receipts/{id}", reversalId);
        assertStatus(reversal, 200);
        assertEquals(receiptId.toString(), reversal.jsonPath().getString("data.reversal_of_id"));
        assertFalse(reversal.jsonPath().getMap("data").containsKey("reversal_voucher_id"));

        Response balances = api(ALL).queryParam("warehouse_id", wh).queryParam("sku_id", sku.id())
            .get("/api/v1/inventory/stock-balances");
        assertEquals(0, BigDecimal.ZERO.compareTo(new BigDecimal(
            balances.jsonPath().getString("data.items[0].on_hand_qty"))));
        assertEquals(0, BigDecimal.ZERO.compareTo(new BigDecimal(
            balances.jsonPath().getString("data.items[0].available_qty"))));

        Response audit = api(ALL).queryParam("entity_type", "VOUCHER")
            .queryParam("entity_id", receiptId).get("/api/v1/inventory/audit");
        assertStatus(audit, 200);
        Map<String, Object> newest = audit.jsonPath().getList("data.items", Map.class).get(0);
        assertEquals("REVERSE", newest.get("action"));
        assertEquals("wrong entry", newest.get("reason"));
        assertEquals("Approver", newest.get("actor"));
        assertEquals(otherActorId.toString(), newest.get("actor_id"));
        assertEquals("POSTED", ((Map<?, ?>) newest.get("before_data")).get("status"));
        Map<?, ?> afterData = (Map<?, ?>) newest.get("after_data");
        assertEquals("REVERSED", afterData.get("status"));
        assertEquals(reversalId, afterData.get("reversal_id"));

        Response reverseAgain = asActor(otherActorId, ALL).body(map("reason", "again"))
            .post("/api/v1/inventory/vouchers/{id}/reverse", receiptId);
        assertError(reverseAgain, 409, "ERR_VOUCHER_IMMUTABLE");
        assertEquals("REVERSED", reverseAgain.jsonPath().getString("params.status"));
        assertError(api(UUID.randomUUID(), otherActorId, ALL).body(map("reason", "x"))
            .post("/api/v1/inventory/vouchers/{id}/reverse", receiptId),
            404, "ERR_VOUCHER_NOT_FOUND");
    }

    @Test
    void periodLockCloseUnlockSoDAndPostingBlock() {
        TestDirectoryStub.setUserNames(Map.of(actorId, "Closer", otherActorId, "Unlocker"));
        UUID wh = createWarehouse("W-PER", "NONE", "PHYSICAL", null, false);
        SkuRef sku = createSku("PER-SKU-1", null, "Period item", "NONE", null);
        ReceiptFlow posted = receiveStock(wh, sku, new BigDecimal("5"), new BigDecimal("10"), null,
            null, null);
        UUID readyReceipt = createDraftReceipt(wh, "PURCHASE_IN", List.of(map(
            "sku_id", sku.id(), "expected_qty", 2, "unit_cost", 10)));
        assertStatus(submitReceipt(readyReceipt), 200);
        UUID readyLine = lineIds("/api/v1/inventory/receipts/" + readyReceipt + "/lines").get(0);

        Response missingMonth = api("inventory:period:manage").body(map("closed_until",
            Instant.now().plusSeconds(3600).toString())).post("/api/v1/inventory/period-locks");
        assertError(missingMonth, 400, "INV_VALIDATION_REQUIRED");
        assertEquals("period_month", missingMonth.jsonPath().getString("errors[0].field"));
        Response missingUntil = api("inventory:period:manage").body(map("period_month",
            LocalDate.now().withDayOfMonth(1).toString())).post("/api/v1/inventory/period-locks");
        assertError(missingUntil, 400, "INV_VALIDATION_REQUIRED");
        assertEquals("closed_until", missingUntil.jsonPath().getString("errors[0].field"));

        String periodMonth = LocalDate.now().withDayOfMonth(1).toString();
        Instant closedUntil = Instant.now().plusSeconds(7200).truncatedTo(ChronoUnit.SECONDS);
        Response closed = api("inventory:period:manage").body(map(
            "period_month", periodMonth, "closed_until", closedUntil.toString()))
            .post("/api/v1/inventory/period-locks");
        assertStatus(closed, 201);
        assertEquals("INV_PERIOD_CLOSED", closed.jsonPath().getString("code"));
        UUID lockId = UUID.fromString(closed.jsonPath().getString("data.id"));
        assertEquals("ACTIVE", closed.jsonPath().getString("data.status"));
        assertEquals(actorId.toString(), closed.jsonPath().getString("data.closed_by"));
        assertEquals("Closer", closed.jsonPath().getString("data.closed_by_name"));
        assertNotNull(closed.jsonPath().getString("data.closed_at"));
        assertEquals(closedUntil, Instant.parse(closed.jsonPath().getString("data.closed_until")));

        Response duplicate = api("inventory:period:manage").body(map(
            "period_month", periodMonth, "closed_until", closedUntil.toString()))
            .post("/api/v1/inventory/period-locks");
        assertError(duplicate, 409, "INV_PERIOD_OVERLAP");

        Response list = api("inventory:period:manage").get("/api/v1/inventory/period-locks");
        assertStatus(list, 200);
        assertEquals(1, list.jsonPath().getInt("data.total_items"));
        assertEquals("Closer", list.jsonPath().getString("data.items[0].closed_by_name"));
        assertEquals("ACTIVE", list.jsonPath().getString("data.items[0].status"));
        assertNotNull(list.jsonPath().getString("data.items[0].closed_at"));

        Response overview = api(ALL).get("/api/v1/inventory/workspace/overview");
        Map<String, Object> controls = overview.jsonPath().getMap("data.controls");
        assertEquals(1, ((Number) controls.get("active_periods")).intValue());
        assertEquals(closedUntil, Instant.parse(String.valueOf(controls.get("nearest_closed_until"))));

        // Closed period blocks receive + reverse
        Response blockedReceive = receiveReceipt(readyReceipt, List.of(map(
            "line_id", readyLine, "actual_qty", 2)), null);
        assertError(blockedReceive, 422, "ERR_PERIOD_CLOSED");
        assertEquals(closedUntil, Instant.parse(blockedReceive.jsonPath()
            .getString("params.closed_until")));
        assertNotNull(blockedReceive.jsonPath().getString("params.posting_at"));
        assertEquals("READY_TO_RECEIVE", api(ALL)
            .get("/api/v1/inventory/receipts/{id}", readyReceipt).jsonPath().getString("data.status"));
        Response blockedReverse = asActor(otherActorId, ALL).body(map(
            "reason", "reversal during closed period"))
            .post("/api/v1/inventory/vouchers/{id}/reverse", posted.receiptId());
        assertError(blockedReverse, 422, "ERR_PERIOD_CLOSED");
        assertEquals("POSTED", api(ALL).get("/api/v1/inventory/receipts/{id}", posted.receiptId())
            .jsonPath().getString("data.status"));

        // Unlock validations + SoD
        Response noReason = api("inventory:period:manage").body(map(
            "checker_user_id", otherActorId.toString()))
            .post("/api/v1/inventory/period-locks/{id}/unlock", lockId);
        assertError(noReason, 400, "INV_PERIOD_UNLOCK_REASON_REQUIRED");
        assertEquals("reason", noReason.jsonPath().getString("errors[0].field"));
        Response badChecker = api("inventory:period:manage").body(map(
            "reason", "reopen", "checker_user_id", "not-a-uuid"))
            .post("/api/v1/inventory/period-locks/{id}/unlock", lockId);
        assertError(badChecker, 400, "INV_VALIDATION_REQUIRED");
        assertEquals("checker_user_id", badChecker.jsonPath().getString("errors[0].field"));
        Response missingChecker = api("inventory:period:manage").body(map("reason", "reopen"))
            .post("/api/v1/inventory/period-locks/{id}/unlock", lockId);
        assertError(missingChecker, 400, "INV_VALIDATION_REQUIRED");
        assertEquals("checker_user_id", missingChecker.jsonPath().getString("errors[0].field"));

        Response selfChecker = api("inventory:period:manage").body(map(
            "reason", "reopen", "checker_user_id", actorId.toString()))
            .post("/api/v1/inventory/period-locks/{id}/unlock", lockId);
        assertError(selfChecker, 403, "SOD_VIOLATION");
        assertEquals(actorId.toString(), selfChecker.jsonPath().getString("params.actor_id"));
        assertEquals(actorId.toString(), selfChecker.jsonPath().getString("params.maker_id"));
        Response makerAsChecker = asActor(otherActorId, "inventory:period:manage").body(map(
            "reason", "reopen", "checker_user_id", actorId.toString()))
            .post("/api/v1/inventory/period-locks/{id}/unlock", lockId);
        assertError(makerAsChecker, 403, "SOD_VIOLATION");

        Response unlocked = api("inventory:period:manage").body(map(
            "reason", "reopen for correction", "checker_user_id", otherActorId.toString()))
            .post("/api/v1/inventory/period-locks/{id}/unlock", lockId);
        assertStatus(unlocked, 200);
        assertEquals("INV_PERIOD_UNLOCKED", unlocked.jsonPath().getString("code"));
        assertEquals("UNLOCKED", unlocked.jsonPath().getString("data.status"));
        assertEquals("reopen for correction", unlocked.jsonPath().getString("data.unlock_reason"));
        assertEquals(otherActorId.toString(), unlocked.jsonPath().getString("data.unlock_approver_id"));
        assertEquals("Unlocker", unlocked.jsonPath().getString("data.unlock_approver_name"));
        assertNotNull(unlocked.jsonPath().getString("data.unlocked_at"));
        assertEquals("Closer", unlocked.jsonPath().getString("data.closed_by_name"));

        Response lockAudit = api(ALL).queryParam("entity_type", "PERIOD_LOCK")
            .queryParam("entity_id", lockId).get("/api/v1/inventory/audit");
        assertStatus(lockAudit, 200);
        List<Map<String, Object>> lockRows = lockAudit.jsonPath().getList("data.items");
        List<String> lockActions = lockAudit.jsonPath().getList("data.items.action", String.class);
        assertTrue(lockActions.contains("PERIOD_CLOSE"), lockActions.toString());
        assertTrue(lockActions.contains("PERIOD_UNLOCK"), lockActions.toString());
        Map<String, Object> unlockRow = lockRows.stream()
            .filter(r -> "PERIOD_UNLOCK".equals(r.get("action"))).findFirst().orElseThrow();
        assertEquals("reopen for correction", unlockRow.get("reason"));
        assertEquals("Closer", unlockRow.get("actor"));
        assertEquals(actorId.toString(), unlockRow.get("actor_id"));

        Response listAfterUnlock = api("inventory:period:manage").get("/api/v1/inventory/period-locks");
        assertEquals("UNLOCKED", listAfterUnlock.jsonPath().getString("data.items[0].status"));
        assertEquals("reopen for correction", listAfterUnlock.jsonPath()
            .getString("data.items[0].unlock_reason"));
        Map<String, Object> controlsAfter = api(ALL).get("/api/v1/inventory/workspace/overview")
            .jsonPath().getMap("data.controls");
        assertEquals(0, ((Number) controlsAfter.get("active_periods")).intValue());
        assertNull(controlsAfter.get("nearest_closed_until"));

        // After unlock the pending receive and reverse succeed
        assertStatus(receiveReceipt(readyReceipt, List.of(map("line_id", readyLine,
            "actual_qty", 2)), null), 200);
        Response afterUnlockReverse = asActor(otherActorId, ALL).body(map("reason", "corrected"))
            .post("/api/v1/inventory/vouchers/{id}/reverse", posted.receiptId());
        assertStatus(afterUnlockReverse, 200);
        assertEquals("REVERSED", api(ALL).get("/api/v1/inventory/receipts/{id}", posted.receiptId())
            .jsonPath().getString("data.status"));
    }

    @Test
    void reverseOutboundIssuePostsPositiveEntryAndRestoresStock() {
        TestDirectoryStub.setUserNames(Map.of(actorId, "Maker", otherActorId, "Approver"));
        UUID wh = createWarehouse("W-REV-ISSUE", "NONE", "PHYSICAL", null, false);
        SkuRef sku = createSku("REV-ISSUE-LOT", null, "Reverse issue lot", "LOT_EXPIRY", null);
        LocalDate expiry = LocalDate.now().plusDays(30);
        ReceiptFlow receipt = receiveStock(wh, sku, new BigDecimal("8"), new BigDecimal("10"),
            null, "LOT-REV-ISSUE", expiry);
        Response receiptLines = api(ALL).get("/api/v1/inventory/receipts/{id}/lines",
            receipt.receiptId());
        UUID lotId = UUID.fromString(receiptLines.jsonPath().getString("data.items[0].lot_id"));

        Response created = api(ALL).body(map("voucher_type", "DELIVERY_OUT",
            "from_warehouse_id", wh,
            "lines", List.of(map("sku_id", sku.id(), "qty", 4, "lot_id", lotId))))
            .post("/api/v1/inventory/issues");
        UUID issueId = UUID.fromString(idOf(created, 201));
        UUID issueLine = lineIds("/api/v1/inventory/issues/" + issueId + "/lines").get(0);
        assertStatus(api(ALL).body(map("lines", List.of(map("line_id", issueLine,
            "picked_qty", 4, "lot_id", lotId))))
            .post("/api/v1/inventory/issues/{id}/pick", issueId), 200);
        Response posted = api(ALL).post("/api/v1/inventory/issues/{id}/post", issueId);
        assertStatus(posted, 200);
        assertEquals("POSTED", posted.jsonPath().getString("data.status"));
        Response before = api(ALL).queryParam("warehouse_id", wh).queryParam("sku_id", sku.id())
            .get("/api/v1/inventory/stock-balances");
        assertEquals(0, new BigDecimal("4").compareTo(new BigDecimal(
            before.jsonPath().getString("data.items[0].on_hand_qty"))));

        Response reversed = asActor(otherActorId, ALL).body(map("reason", "issue posted in error"))
            .post("/api/v1/inventory/vouchers/{id}/reverse", issueId);
        assertStatus(reversed, 200);
        assertEquals("INV_VOUCHER_REVERSED", reversed.jsonPath().getString("code"));
        assertEquals("REVERSAL", reversed.jsonPath().getString("data.voucher_type"));
        assertEquals("POSTED", reversed.jsonPath().getString("data.status"));
        assertEquals(issueId.toString(), reversed.jsonPath().getString("data.reversal_of_id"));
        String reversalId = reversed.jsonPath().getString("data.id");
        Response original = api(ALL).get("/api/v1/inventory/issues/{id}", issueId);
        assertEquals("REVERSED", original.jsonPath().getString("data.status"));
        assertEquals(reversalId, original.jsonPath().getString("data.reversal_voucher_id"));

        Response after = api(ALL).queryParam("warehouse_id", wh).queryParam("sku_id", sku.id())
            .get("/api/v1/inventory/stock-balances");
        assertEquals(0, new BigDecimal("8").compareTo(new BigDecimal(
            after.jsonPath().getString("data.items[0].on_hand_qty"))));
        assertEquals(0, new BigDecimal("8").compareTo(new BigDecimal(
            after.jsonPath().getString("data.items[0].available_qty"))));

        Response card = api(ALL).queryParam("sku_id", sku.id())
            .queryParam("warehouse_id", wh).queryParam("lot_id", lotId)
            .get("/api/v1/inventory/stock-card");
        assertStatus(card, 200);
        assertEquals(3, card.jsonPath().getList("data.items").size());
        assertEquals("ISSUE", card.jsonPath().getString("data.items[1].movement_type"));
        assertEquals(0, new BigDecimal("-4").compareTo(new BigDecimal(
            card.jsonPath().getString("data.items[1].qty_delta"))));
        assertEquals("REVERSAL", card.jsonPath().getString("data.items[2].movement_type"));
        assertEquals(0, new BigDecimal("4").compareTo(new BigDecimal(
            card.jsonPath().getString("data.items[2].qty_delta"))));
        assertEquals(0, new BigDecimal("8").compareTo(new BigDecimal(
            card.jsonPath().getString("data.items[2].on_hand_qty"))));

        Response reversalLines = api(ALL).get("/api/v1/inventory/receipts/{id}/lines", reversalId);
        assertStatus(reversalLines, 200);
        assertEquals(1, reversalLines.jsonPath().getList("data.items").size());
        assertEquals(0, new BigDecimal("4").compareTo(new BigDecimal(
            reversalLines.jsonPath().getString("data.items[0].qty"))));
        assertEquals(0, new BigDecimal("4").compareTo(new BigDecimal(
            reversalLines.jsonPath().getString("data.items[0].base_qty"))));
        assertEquals(lotId.toString(), reversalLines.jsonPath().getString("data.items[0].lot_id"));
    }

    @Test
    void reverseInboundReceiptNegatesLedgerAndBlocksNegativeHistory() {
        TestDirectoryStub.setUserNames(Map.of(actorId, "Maker", otherActorId, "Approver"));
        // Full inbound reversal still posts a negative REVERSAL entry.
        UUID whFull = createWarehouse("W-REV-IN-FULL", "NONE", "PHYSICAL", null, false);
        SkuRef skuFull = createSku("REV-IN-FULL", null, "Inbound full", "NONE", null);
        ReceiptFlow full = receiveStock(whFull, skuFull, new BigDecimal("5"), new BigDecimal("10"),
            null, null, null);
        Response reversed = asActor(otherActorId, ALL).body(map("reason", "inbound wrong"))
            .post("/api/v1/inventory/vouchers/{id}/reverse", full.receiptId());
        assertStatus(reversed, 200);
        String reversalId = reversed.jsonPath().getString("data.id");
        assertEquals("REVERSED", api(ALL).get("/api/v1/inventory/receipts/{id}", full.receiptId())
            .jsonPath().getString("data.status"));
        Response fullBal = api(ALL).queryParam("warehouse_id", whFull)
            .queryParam("sku_id", skuFull.id()).get("/api/v1/inventory/stock-balances");
        assertEquals(0, BigDecimal.ZERO.compareTo(new BigDecimal(
            fullBal.jsonPath().getString("data.items[0].on_hand_qty"))));
        Response fullCard = api(ALL).queryParam("sku_id", skuFull.id())
            .queryParam("warehouse_id", whFull).get("/api/v1/inventory/stock-card");
        assertStatus(fullCard, 200);
        assertEquals(2, fullCard.jsonPath().getList("data.items").size());
        assertEquals("REVERSAL", fullCard.jsonPath().getString("data.items[1].movement_type"));
        assertEquals(0, new BigDecimal("-5").compareTo(new BigDecimal(
            fullCard.jsonPath().getString("data.items[1].qty_delta"))));
        Response reversalLines = api(ALL).get("/api/v1/inventory/receipts/{id}/lines", reversalId);
        assertEquals(0, new BigDecimal("-5").compareTo(new BigDecimal(
            reversalLines.jsonPath().getString("data.items[0].base_qty"))));

        // Receipt already consumed by an issue: reversal would make the running balance
        // negative, so it is rejected before anything is persisted.
        UUID whNeg = createWarehouse("W-REV-IN-NEG", "NONE", "PHYSICAL", null, false);
        SkuRef skuNeg = createSku("REV-IN-NEG", null, "Inbound negative", "NONE", null);
        ReceiptFlow receipt = receiveStock(whNeg, skuNeg, new BigDecimal("5"),
            new BigDecimal("10"), null, null, null);
        Response created = api(ALL).body(map("voucher_type", "DELIVERY_OUT",
            "from_warehouse_id", whNeg,
            "lines", List.of(map("sku_id", skuNeg.id(), "qty", 3))))
            .post("/api/v1/inventory/issues");
        UUID issueId = UUID.fromString(idOf(created, 201));
        UUID issueLine = lineIds("/api/v1/inventory/issues/" + issueId + "/lines").get(0);
        assertStatus(api(ALL).body(map("lines", List.of(map("line_id", issueLine,
            "picked_qty", 3)))).post("/api/v1/inventory/issues/{id}/pick", issueId), 200);
        assertStatus(api(ALL).post("/api/v1/inventory/issues/{id}/post", issueId), 200);
        Response balBefore = api(ALL).queryParam("warehouse_id", whNeg)
            .queryParam("sku_id", skuNeg.id()).get("/api/v1/inventory/stock-balances");
        assertEquals(0, new BigDecimal("2").compareTo(new BigDecimal(
            balBefore.jsonPath().getString("data.items[0].on_hand_qty"))));

        Response blocked = asActor(otherActorId, ALL)
            .body(map("reason", "reverse consumed receipt"))
            .post("/api/v1/inventory/vouchers/{id}/reverse", receipt.receiptId());
        assertError(blocked, 422, "ERR_REVERSAL_WOULD_NEGATIVE");
        assertEquals(receipt.receiptId().toString(),
            blocked.jsonPath().getString("params.voucher_id"));
        assertNotNull(blocked.jsonPath().getString("params.posting_at"));
        assertNotNull(blocked.jsonPath().getString("params.first_negative_at"));
        assertEquals("POSTED", api(ALL).get("/api/v1/inventory/receipts/{id}", receipt.receiptId())
            .jsonPath().getString("data.status"));
        Response balAfter = api(ALL).queryParam("warehouse_id", whNeg)
            .queryParam("sku_id", skuNeg.id()).get("/api/v1/inventory/stock-balances");
        assertEquals(0, new BigDecimal("2").compareTo(new BigDecimal(
            balAfter.jsonPath().getString("data.items[0].on_hand_qty"))));
        Response card = api(ALL).queryParam("sku_id", skuNeg.id())
            .queryParam("warehouse_id", whNeg).get("/api/v1/inventory/stock-card");
        assertEquals(2, card.jsonPath().getList("data.items").size());
    }
}
