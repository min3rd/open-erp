package com.vn9melody.openerp.plugins.inventory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vn9melody.openerp.plugins.inventory.support.InventoryApiTestBase;
import com.vn9melody.openerp.plugins.inventory.support.TestDb;
import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.response.Response;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** Rework 5 / DES-API-S13-004 §5 — batch display-name enrichment across inventory DTOs. */
@QuarkusTest
@QuarkusTestResource(InventoryTestEnv.class)
class InventoryDtoNameEnrichmentTest extends InventoryApiTestBase {

    @Test
    void dtoNamesAcrossBalancesStockCardAgingVoucherSerialScanAndSuggestions() {
        UUID wh = createWarehouse("W-ENR-A", "FULL_TREE", "PHYSICAL", null, false);
        UUID zone = createZone(wh, "Z-ENR");
        UUID rack = createRack(zone, "R-ENR");
        Response binCreated = api(ALL).body(map("zone_id", zone, "rack_id", rack,
            "code", "B-ENR-1", "name", "Ô tên hiển thị", "grid_row", 1, "grid_col", 1))
            .post("/api/v1/inventory/warehouses/{id}/bins", wh);
        assertStatus(binCreated, 201);
        assertEquals("Zone Z-ENR", binCreated.jsonPath().getString("data.zone_name"));
        assertEquals("Rack R-ENR", binCreated.jsonPath().getString("data.rack_name"));
        UUID bin = UUID.fromString(binCreated.jsonPath().getString("data.id"));

        Response namelessBin = api(ALL).body(map("zone_id", zone, "rack_id", rack,
            "code", "B-ENR-NONAME", "grid_row", 1, "grid_col", 2))
            .post("/api/v1/inventory/warehouses/{id}/bins", wh);
        assertStatus(namelessBin, 201);
        assertEquals("B-ENR-NONAME", namelessBin.jsonPath().getString("data.name"));
        UUID binNoName = UUID.fromString(namelessBin.jsonPath().getString("data.id"));

        SkuRef sku = createSku("ENR-SKU-1", null, "Hàng enrichment", "LOT_EXPIRY", null);
        ReceiptFlow flow = receiveStock(wh, sku, new BigDecimal("5"), new BigDecimal("10"),
            bin, "LOT-ENR-1", LocalDate.now().plusDays(30));
        receiveStock(wh, sku, new BigDecimal("1"), new BigDecimal("10"), binNoName, "LOT-ENR-2",
            LocalDate.now().plusDays(40));

        // Stock balances -> warehouse_name, bin_name (name + code fallback)
        Response balances = api(ALL).queryParam("warehouse_id", wh)
            .queryParam("sku_id", sku.id()).queryParam("size", 50)
            .get("/api/v1/inventory/stock-balances");
        assertStatus(balances, 200);
        List<Map<String, Object>> balanceItems = balances.jsonPath().getList("data.items");
        assertEquals(2, balanceItems.size(), balances.asString());
        boolean sawNamedBin = false;
        boolean sawFallbackBin = false;
        for (Map<String, Object> item : balanceItems) {
            assertEquals("Warehouse W-ENR-A", item.get("warehouse_name"));
            assertEquals("ENR-SKU-1", item.get("sku_code"));
            assertEquals("Hàng enrichment", item.get("sku_name"));
            if ("B-ENR-1".equals(item.get("bin_code"))) {
                assertEquals("Ô tên hiển thị", item.get("bin_name"));
                sawNamedBin = true;
            } else if ("B-ENR-NONAME".equals(item.get("bin_code"))) {
                assertEquals("B-ENR-NONAME", item.get("bin_name"));
                sawFallbackBin = true;
            }
        }
        assertTrue(sawNamedBin, balances.asString());
        assertTrue(sawFallbackBin, balances.asString());

        // Stock card -> sku + warehouse + bin + lot display fields
        Response card = api(ALL).queryParam("sku_id", sku.id())
            .queryParam("warehouse_id", wh).queryParam("size", 50)
            .get("/api/v1/inventory/stock-card");
        assertStatus(card, 200);
        List<Map<String, Object>> cardItems = card.jsonPath().getList("data.items");
        assertEquals(2, cardItems.size(), card.asString());
        Map<String, Object> latestCard = cardItems.get(cardItems.size() - 1);
        assertEquals("ENR-SKU-1", latestCard.get("sku_code"));
        assertEquals("Hàng enrichment", latestCard.get("sku_name"));
        assertEquals("W-ENR-A", latestCard.get("warehouse_code"));
        assertEquals("Warehouse W-ENR-A", latestCard.get("warehouse_name"));
        assertEquals("B-ENR-NONAME", latestCard.get("bin_code"));
        assertEquals("B-ENR-NONAME", latestCard.get("bin_name"));
        assertEquals("LOT-ENR-2", latestCard.get("lot_no"));

        // Aging report -> sku_name
        Response aging = api(ALL).queryParam("warehouse_id", wh)
            .get("/api/v1/inventory/reports/aging");
        assertStatus(aging, 200);
        List<Map<String, Object>> agingItems = aging.jsonPath().getList("data.items");
        assertEquals(2, agingItems.size(), aging.asString());
        for (Map<String, Object> item : agingItems) {
            assertEquals("ENR-SKU-1", item.get("sku_code"));
            assertEquals("Hàng enrichment", item.get("sku_name"));
        }

        // Receipt voucher + lines -> warehouse_name, bin_name
        Response voucher = api(ALL).get("/api/v1/inventory/receipts/{id}", flow.receiptId());
        assertStatus(voucher, 200);
        assertEquals("W-ENR-A", voucher.jsonPath().getString("data.warehouse_code"));
        assertEquals("Warehouse W-ENR-A", voucher.jsonPath().getString("data.warehouse_name"));
        Response voucherLines = api(ALL).get("/api/v1/inventory/receipts/{id}/lines",
            flow.receiptId());
        assertStatus(voucherLines, 200);
        assertEquals("Ô tên hiển thị", voucherLines.jsonPath().getString("data.items[0].bin_name"));
        assertEquals("Hàng enrichment", voucherLines.jsonPath().getString("data.items[0].sku_name"));

        // Serial list -> current_warehouse_name
        SkuRef skuSer = createSku("ENR-SER-1", null, "Serial enrichment", "SERIAL", null);
        TestDb.seedSerial(tenantId, skuSer.id(), null, "SN-ENR-1", "IN_STOCK", wh, bin);
        Response serials = api(ALL).queryParam("serial_no", "SN-ENR-1")
            .get("/api/v1/inventory/serials");
        assertStatus(serials, 200);
        assertEquals("W-ENR-A", serials.jsonPath().getString("data.items[0].current_warehouse_code"));
        assertEquals("Warehouse W-ENR-A",
            serials.jsonPath().getString("data.items[0].current_warehouse_name"));

        // Scan serial + bin -> warehouse_name, bin_name
        Response scanSerial = api(ALL).queryParam("q", "SN-ENR-1").get("/api/v1/inventory/scan");
        assertStatus(scanSerial, 200);
        assertEquals("Warehouse W-ENR-A",
            scanSerial.jsonPath().getString("data.items[0].warehouse_name"));
        assertEquals("Ô tên hiển thị", scanSerial.jsonPath().getString("data.items[0].bin_name"));
        Response scanBin = api(ALL).queryParam("q", "B-ENR-NONAME")
            .queryParam("warehouse_id", wh).get("/api/v1/inventory/scan");
        assertStatus(scanBin, 200);
        assertEquals("B-ENR-NONAME", scanBin.jsonPath().getString("data.items[0].bin_name"));
        assertEquals("Warehouse W-ENR-A",
            scanBin.jsonPath().getString("data.items[0].warehouse_name"));

        // Picking suggestions -> bin_name
        Response issue = api(ALL).body(map("voucher_type", "DELIVERY_OUT",
            "from_warehouse_id", wh,
            "lines", List.of(map("sku_id", sku.id(), "qty", 1, "bin_id", bin))))
            .post("/api/v1/inventory/issues");
        assertStatus(issue, 201);
        UUID issueId = UUID.fromString(issue.jsonPath().getString("data.id"));
        Response suggestions = api(ALL).get("/api/v1/inventory/issues/{id}/picking-suggestions",
            issueId);
        assertStatus(suggestions, 200);
        List<Map<String, Object>> suggestionItems = suggestions.jsonPath().getList("data.items");
        assertTrue(suggestionItems.size() >= 1, suggestions.asString());
        for (Map<String, Object> item : suggestionItems) {
            assertEquals("ENR-SKU-1", item.get("sku_code"));
            assertEquals("Hàng enrichment", item.get("sku_name"));
            assertNotNull(item.get("bin_name"));
            assertTrue("Ô tên hiển thị".equals(item.get("bin_name"))
                || "B-ENR-NONAME".equals(item.get("bin_name")), suggestions.asString());
        }
    }

    @Test
    void dtoNamesForTransferDiscrepancyAndStocktakeLines() {
        // Transfer discrepancy -> sku_name
        UUID whFrom = createWarehouse("W-ENR-T1", "NONE", "PHYSICAL", null, false);
        UUID whTo = createWarehouse("W-ENR-T2", "NONE", "PHYSICAL", null, false);
        SkuRef sku = createSku("ENR-TR-1", null, "Transfer item ENR", "NONE", null);
        receiveStock(whFrom, sku, new BigDecimal("4"), new BigDecimal("10"), null, null, null);
        Response created = api(ALL).body(map("from_warehouse_id", whFrom,
            "to_warehouse_id", whTo, "mode", "TWO_STEP",
            "lines", List.of(map("sku_id", sku.id(), "qty", 4))))
            .post("/api/v1/inventory/transfers");
        assertStatus(created, 201);
        UUID transferId = UUID.fromString(created.jsonPath().getString("data.id"));
        assertStatus(api(ALL).body(map()).post("/api/v1/inventory/transfers/{id}/dispatch",
            transferId), 200);
        Response tLines = api(ALL).get("/api/v1/inventory/transfers/{id}/lines", transferId);
        UUID lineId = UUID.fromString(tLines.jsonPath().getString("data.items[0].id"));
        Response received = api(ALL).body(map("lines", List.of(map("line_id", lineId,
            "received_qty", 2, "damaged_qty", 1, "reason_code", "DAMAGED"))))
            .post("/api/v1/inventory/transfers/{id}/receive", transferId);
        assertStatus(received, 200);
        Response discrepancies = api(ALL).get("/api/v1/inventory/transfers/{id}/discrepancies",
            transferId);
        assertStatus(discrepancies, 200);
        assertEquals("ENR-TR-1", discrepancies.jsonPath().getString("data.items[0].sku_code"));
        assertEquals("Transfer item ENR",
            discrepancies.jsonPath().getString("data.items[0].sku_name"));

        // Stocktake lines -> bin_name (+ sku_name)
        UUID wh = createWarehouse("W-ENR-ST", "FULL_TREE", "PHYSICAL", null, false);
        UUID zone = createZone(wh, "Z-ST");
        UUID rack = createRack(zone, "R-ST");
        Response binCreated = api(ALL).body(map("zone_id", zone, "rack_id", rack,
            "code", "B-ST-1", "name", "Ô kiểm kê", "grid_row", 1, "grid_col", 1))
            .post("/api/v1/inventory/warehouses/{id}/bins", wh);
        assertStatus(binCreated, 201);
        UUID bin = UUID.fromString(binCreated.jsonPath().getString("data.id"));
        SkuRef skuSt = createSku("ENR-ST-1", null, "Stocktake item ENR", "NONE", null);
        receiveStock(wh, skuSt, new BigDecimal("3"), new BigDecimal("10"), bin, null, null);

        Response session = api(ALL).body(map("warehouse_id", wh, "scope_type", "FULL",
            "blind_count", false)).post("/api/v1/inventory/stocktakes");
        assertStatus(session, 201);
        UUID sessionId = UUID.fromString(session.jsonPath().getString("data.id"));
        assertStatus(api(ALL).post("/api/v1/inventory/stocktakes/{id}/start", sessionId), 200);
        Response lines = api(ALL).queryParam("size", 200)
            .get("/api/v1/inventory/stocktakes/{id}/lines", sessionId);
        assertStatus(lines, 200);
        List<Map<String, Object>> items = lines.jsonPath().getList("data.items");
        assertEquals(1, items.size(), lines.asString());
        assertEquals("ENR-ST-1", items.get(0).get("sku_code"));
        assertEquals("Stocktake item ENR", items.get(0).get("sku_name"));
        assertEquals("B-ST-1", items.get(0).get("bin_code"));
        assertEquals("Ô kiểm kê", items.get(0).get("bin_name"));
    }
}
