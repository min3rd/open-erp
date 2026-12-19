package com.vn9melody.openerp.plugins.inventory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** DES-API §5.11 N2/N3 — branches options (pageThrough + fallback) and scan lookup. */
@QuarkusTest
@QuarkusTestResource(InventoryTestEnv.class)
class InventoryScanAndBranchesTest extends InventoryApiTestBase {

    @Test
    void branchesExposeActiveBranchesSortedByCodeAndFallbackWhenDirectoryFails() {
        UUID active1 = UUID.randomUUID();
        UUID active2 = UUID.randomUUID();
        UUID inactive = UUID.randomUUID();
        TestDirectoryStub.setBranches(List.of(
            new TestDirectoryStub.BranchRow(active2, "B-02", "Branch 2", "ACTIVE"),
            new TestDirectoryStub.BranchRow(inactive, "B-03", "Branch 3", "INACTIVE"),
            new TestDirectoryStub.BranchRow(active1, "B-01", "Branch 1", "ACTIVE")));

        Response response = api("inventory:warehouse:read").get("/api/v1/inventory/workspace/branches");
        assertStatus(response, 200);
        assertEquals("INV_BRANCH_OPTIONS_SUCCESS", response.jsonPath().getString("code"));
        assertEquals(Boolean.TRUE, response.jsonPath().getBoolean("data.available"));
        List<String> codes = response.jsonPath().getList("data.items.code", String.class);
        assertEquals(List.of("B-01", "B-02"), codes);
        assertEquals(active1.toString(), response.jsonPath().getString("data.items[0].id"));
        assertEquals("Branch 1", response.jsonPath().getString("data.items[0].name"));

        TestDirectoryStub.failBranches(true);
        Response fallback = api("inventory:warehouse:read")
            .get("/api/v1/inventory/workspace/branches");
        assertStatus(fallback, 200);
        assertEquals(Boolean.FALSE, fallback.jsonPath().getBoolean("data.available"));
        assertTrue(fallback.jsonPath().getList("data.items").isEmpty());
    }

    @Test
    void scanLookupMatchesAllTypesInPriorityOrderWithEnrichment() {
        UUID branchA = UUID.randomUUID();
        UUID branchB = UUID.randomUUID();
        TestDirectoryStub.setBranches(List.of(
            new TestDirectoryStub.BranchRow(branchA, "B-A", "Branch A", "ACTIVE"),
            new TestDirectoryStub.BranchRow(branchB, "B-B", "Branch B", "ACTIVE")));
        String token = "PRIORITY-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();

        UUID whA = createWarehouse("WH-A-" + token, "SIMPLE", "PHYSICAL", branchA, false);
        UUID binA = createBin(whA, null, null, "BIN-A-" + token);
        assertStatus(setDefaultBin(binA), 200);
        UUID whB = createWarehouse("WH-B-" + token, "SIMPLE", "PHYSICAL", branchB, false);
        UUID binB = createBin(whB, null, null, "BIN-B-" + token);

        SkuRef skuCode = createSku(token, "BC-OTHER", "Code match item", "NONE", null);
        SkuRef skuBarcode = createSku("SKU-OTHER-" + token, token, "Barcode match item", "NONE", null);
        assertStatus(api(ALL).body(map("uom_code", "BOX", "conversion_factor", 6,
            "is_base", false, "barcode", "UOM-" + token))
            .post("/api/v1/inventory/skus/{id}/uoms", skuCode.id()), 201);
        SkuRef skuLot = createSku("SKU-LOT-" + token, null, "Lot match item", "LOT_EXPIRY", null);
        receiveStock(whA, skuLot, new BigDecimal("3"), new BigDecimal("10"), binA,
            token, LocalDate.now().plusDays(15));
        SkuRef skuSerial = createSku("SKU-SER-" + token, null, "Serial match item", "SERIAL", null);
        UUID serialId = TestDb.seedSerial(tenantId, skuSerial.id(), null, token, "IN_STOCK",
            whA, binA);
        // A bin whose code equals the lookup token
        UUID whBin = createWarehouse("WH-BIN-" + token, "SIMPLE", "PHYSICAL", branchA, false);
        UUID tokenBin = createBin(whBin, null, null, token);

        Response all = api("inventory:stock:read").queryParam("q", "  " + token + " ")
            .get("/api/v1/inventory/scan");
        assertStatus(all, 200);
        assertEquals("INV_SCAN_SUCCESS", all.jsonPath().getString("code"));
        assertEquals(token, all.jsonPath().getString("data.query"));
        List<Map<String, Object>> items = all.jsonPath().getList("data.items");
        List<String> types = new ArrayList<>();
        for (Map<String, Object> item : items) {
            types.add(String.valueOf(item.get("match_type")));
        }
        assertEquals(List.of("SKU_CODE", "BARCODE", "LOT_NO", "SERIAL_NO", "BIN_CODE"),
            types, items.toString());

        Map<String, Object> skuMatch = items.get(0);
        assertEquals(skuCode.id().toString(), skuMatch.get("sku_id"));
        assertEquals(token, skuMatch.get("sku_code"));
        assertEquals("Code match item", skuMatch.get("sku_name"));
        assertFalse(skuMatch.containsKey("lot_id"));
        assertFalse(skuMatch.containsKey("serial_id"));

        Map<String, Object> barcodeMatch = items.get(1);
        assertEquals(skuBarcode.id().toString(), barcodeMatch.get("sku_id"));
        assertEquals("SKU-OTHER-" + token, barcodeMatch.get("sku_code"));

        Map<String, Object> lotMatch = items.get(2);
        assertEquals(skuLot.id().toString(), lotMatch.get("sku_id"));
        assertEquals("SKU-LOT-" + token, lotMatch.get("sku_code"));
        assertEquals("Lot match item", lotMatch.get("sku_name"));
        assertEquals(token, lotMatch.get("lot_no"));
        assertTrue(lotMatch.get("lot_id") != null);

        Map<String, Object> serialMatch = items.get(3);
        assertEquals(serialId.toString(), serialMatch.get("serial_id"));
        assertEquals(token, serialMatch.get("serial_no"));
        assertEquals(skuSerial.id().toString(), serialMatch.get("sku_id"));
        assertEquals(whA.toString(), serialMatch.get("warehouse_id"));
        assertEquals("WH-A-" + token, serialMatch.get("warehouse_code"));
        assertEquals(binA.toString(), serialMatch.get("bin_id"));
        assertEquals("BIN-A-" + token, serialMatch.get("bin_code"));

        Map<String, Object> binMatch = items.get(4);
        assertEquals(tokenBin.toString(), binMatch.get("bin_id"));
        assertEquals(token, binMatch.get("bin_code"));
        assertEquals(whBin.toString(), binMatch.get("warehouse_id"));
        assertEquals("WH-BIN-" + token, binMatch.get("warehouse_code"));
        assertFalse(binMatch.containsKey("sku_id"));

        // UoM barcode
        Response uomScan = api("inventory:stock:read").queryParam("q", "UOM-" + token)
            .get("/api/v1/inventory/scan");
        assertStatus(uomScan, 200);
        assertEquals("BARCODE", uomScan.jsonPath().getString("data.items[0].match_type"));
        assertEquals(skuCode.id().toString(), uomScan.jsonPath().getString("data.items[0].sku_id"));

        // Bin outside caller branch scope must not be returned
        Response scoped = scopedToBranch(branchA, "inventory:stock:read")
            .queryParam("q", "BIN-B-" + token).get("/api/v1/inventory/scan");
        assertStatus(scoped, 200);
        assertTrue(scoped.jsonPath().getList("data.items").isEmpty());
        Response unscoped = api("inventory:stock:read").queryParam("q", "BIN-B-" + token)
            .get("/api/v1/inventory/scan");
        assertEquals("BIN_CODE", unscoped.jsonPath().getString("data.items[0].match_type"));
        assertEquals(whB.toString(), unscoped.jsonPath().getString("data.items[0].warehouse_id"));
        Response scopedOtherWarehouse = scopedToBranch(branchB, "inventory:stock:read")
            .queryParam("q", "BIN-B-" + token).queryParam("warehouse_id", whB)
            .get("/api/v1/inventory/scan");
        assertEquals("BIN-B-" + token, scopedOtherWarehouse.jsonPath()
            .getString("data.items[0].bin_code"));

        // warehouse_id validation / scope
        assertError(api("inventory:stock:read").queryParam("q", token)
            .queryParam("warehouse_id", UUID.randomUUID()).get("/api/v1/inventory/scan"),
            404, "INV_WAREHOUSE_NOT_FOUND");
        assertError(scopedToBranch(branchA, "inventory:stock:read").queryParam("q", token)
            .queryParam("warehouse_id", whB).get("/api/v1/inventory/scan"),
            403, "INV_WAREHOUSE_FORBIDDEN");

        // Query validation and no-match
        Response blank = api("inventory:stock:read").queryParam("q", "   ")
            .get("/api/v1/inventory/scan");
        assertError(blank, 400, "INV_VALIDATION_REQUIRED");
        assertEquals("q", blank.jsonPath().getString("errors[0].field"));
        Response missing = api("inventory:stock:read").get("/api/v1/inventory/scan");
        assertError(missing, 400, "INV_VALIDATION_REQUIRED");
        assertEquals("q", missing.jsonPath().getString("errors[0].field"));
        Response tooLong = api("inventory:stock:read").queryParam("q", "A".repeat(129))
            .get("/api/v1/inventory/scan");
        assertError(tooLong, 400, "INV_VALIDATION_REQUIRED");
        assertEquals("q", tooLong.jsonPath().getString("errors[0].field"));
        Response none = api("inventory:stock:read").queryParam("q", "NO-SUCH-CODE-XYZ")
            .get("/api/v1/inventory/scan");
        assertStatus(none, 200);
        assertTrue(none.jsonPath().getList("data.items").isEmpty());
    }

    @Test
    void scanReturnsAtMostTwentyMatches() {
        String bulkBarcode = "BULK-" + UUID.randomUUID().toString().substring(0, 8);
        for (int i = 0; i < 24; i++) {
            TestDb.execute("INSERT INTO skus (id, tenant_id, sku_code, barcode, name, tracking_mode, "
                    + "base_uom_id) VALUES (?, ?, ?, ?, ?, 'NONE', ?)",
                UUID.randomUUID(), tenantId, "BULK-SKU-" + i, bulkBarcode, "Bulk " + i,
                UUID.randomUUID());
        }
        Response response = api("inventory:stock:read").queryParam("q", bulkBarcode)
            .get("/api/v1/inventory/scan");
        assertStatus(response, 200);
        assertEquals(20, response.jsonPath().getList("data.items").size());
        assertNull(response.jsonPath().get("data.items[19].lot_id"));
    }
}
