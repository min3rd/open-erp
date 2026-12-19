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
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** DES-API §5.6 / A3-A5-A7 — master data validations, racks, bins default/freeze, SKU/lot/serial enrichment. */
@QuarkusTest
@QuarkusTestResource(InventoryTestEnv.class)
class InventoryMasterDataRework4Test extends InventoryApiTestBase {

    @Test
    void warehouseFiltersBranchesAndA3Queries() {
        UUID branchA = UUID.randomUUID();
        TestDirectoryStub.setBranches(List.of(
            new TestDirectoryStub.BranchRow(branchA, "CH-NORTH", "Chi nhanh Bac", "ACTIVE")));

        UUID w1 = createWarehouse("W-NONE", "NONE", "PHYSICAL", branchA, false);
        UUID w2 = createWarehouse("W-NOBINS", "SIMPLE", "PHYSICAL", branchA, false);
        UUID w3 = createWarehouse("W-FROZEN", "SIMPLE", "PHYSICAL", branchA, false);
        UUID bin1 = createBin(w3, null, null, "B-01");
        UUID bin2 = createBin(w3, null, null, "B-02");
        assertStatus(freezeBin(bin2, true, "broken shelf"), 200);

        Response detail = api(ALL).get("/api/v1/inventory/warehouses/{id}", w1);
        assertStatus(detail, 200);
        assertEquals(branchA.toString(), detail.jsonPath().getString("data.branch_id"));
        assertEquals("CH-NORTH", detail.jsonPath().getString("data.branch_code"));
        assertEquals("Chi nhanh Bac", detail.jsonPath().getString("data.branch_name"));

        Response missing = api(ALL).queryParam("missing_bins", true)
            .get("/api/v1/inventory/warehouses");
        assertStatus(missing, 200);
        List<String> missingIds = missing.jsonPath().getList("data.items.id", String.class);
        assertEquals(List.of(w2.toString()), missingIds);
        assertEquals(1, missing.jsonPath().getInt("data.total_items"));

        Response frozen = api(ALL).queryParam("has_frozen_bins", true)
            .get("/api/v1/inventory/warehouses");
        List<String> frozenIds = frozen.jsonPath().getList("data.items.id", String.class);
        assertEquals(List.of(w3.toString()), frozenIds);

        Response byCode = api(ALL).queryParam("q", "w-none").get("/api/v1/inventory/warehouses");
        assertEquals(List.of(w1.toString()), byCode.jsonPath().getList("data.items.id", String.class));
        Response byName = api(ALL).queryParam("q", "warehouse w-nobins")
            .get("/api/v1/inventory/warehouses");
        assertEquals(List.of(w2.toString()), byName.jsonPath().getList("data.items.id", String.class));
        assertNotNull(bin1);

        Response invalidBranch = api(ALL).body(map(
            "code", "W-BADBRANCH", "name", "Bad branch", "branch_id", UUID.randomUUID(),
            "warehouse_type", "PHYSICAL", "bin_mode", "NONE"))
            .post("/api/v1/inventory/warehouses");
        assertError(invalidBranch, 400, "INV_BRANCH_NOT_FOUND");
        assertEquals("branch_id", invalidBranch.jsonPath().getString("errors[0].field"));
    }

    @Test
    void zonesRacksBinsValidationsAndN7N8() {
        UUID whA = createWarehouse("W-A", "FULL_TREE", "PHYSICAL", null, false);
        UUID whB = createWarehouse("W-B", "FULL_TREE", "PHYSICAL", null, false);
        UUID zoneA1 = createZone(whA, "Z-A1");
        UUID zoneA2 = createZone(whA, "Z-A2");
        UUID zoneB1 = createZone(whB, "Z-B1");
        UUID rackA1 = createRack(zoneA1, "R-A1");
        UUID rackA2 = createRack(zoneA2, "R-A2");
        UUID rackB1 = createRack(zoneB1, "R-B1");

        Response racksAll = api(ALL).get("/api/v1/inventory/warehouses/{id}/racks", whA);
        assertStatus(racksAll, 200);
        assertEquals("INV_RACK_LIST_SUCCESS", racksAll.jsonPath().getString("code"));
        assertEquals(List.of("R-A1", "R-A2"), racksAll.jsonPath().getList("data.items.code",
            String.class));
        Response racksZone = api(ALL).queryParam("zone_id", zoneA1)
            .get("/api/v1/inventory/warehouses/{id}/racks", whA);
        assertEquals(List.of("R-A1"), racksZone.jsonPath().getList("data.items.code", String.class));
        assertError(api(ALL).get("/api/v1/inventory/warehouses/{id}/racks", UUID.randomUUID()),
            404, "INV_WAREHOUSE_NOT_FOUND");

        // createBin validations
        Response zoneMismatch = api(ALL).body(map("zone_id", zoneB1, "code", "BAD-1", "name", "Bad"))
            .post("/api/v1/inventory/warehouses/{id}/bins", whA);
        assertError(zoneMismatch, 400, "INV_ZONE_WAREHOUSE_MISMATCH");
        assertEquals("zone_id", zoneMismatch.jsonPath().getString("errors[0].field"));

        Response rackMismatch = api(ALL).body(map("rack_id", rackB1, "code", "BAD-2", "name", "Bad"))
            .post("/api/v1/inventory/warehouses/{id}/bins", whA);
        assertError(rackMismatch, 400, "INV_RACK_WAREHOUSE_MISMATCH");
        assertEquals("rack_id", rackMismatch.jsonPath().getString("errors[0].field"));

        Response rackZoneMismatch = api(ALL).body(map("zone_id", zoneA2, "rack_id", rackA1,
            "code", "BAD-3", "name", "Bad"))
            .post("/api/v1/inventory/warehouses/{id}/bins", whA);
        assertError(rackZoneMismatch, 400, "INV_RACK_ZONE_MISMATCH");
        assertEquals("rack_id", rackZoneMismatch.jsonPath().getString("errors[0].field"));

        assertError(api(ALL).body(map("zone_id", UUID.randomUUID(), "code", "BAD-4"))
            .post("/api/v1/inventory/warehouses/{id}/bins", whA), 404, "INV_ZONE_NOT_FOUND");
        assertError(api(ALL).body(map("rack_id", UUID.randomUUID(), "code", "BAD-5"))
            .post("/api/v1/inventory/warehouses/{id}/bins", whA), 404, "INV_BIN_NOT_FOUND");

        UUID bin1 = createBin(whA, zoneA1, rackA1, "B-01");
        Response duplicate = api(ALL).body(map("code", "B-01", "name", "dup"))
            .post("/api/v1/inventory/warehouses/{id}/bins", whA);
        assertError(duplicate, 409, "INV_BIN_CODE_EXISTS");

        // freeze validations + enrichment
        Response noReason = api(ALL).body(map("frozen", true))
            .patch("/api/v1/inventory/bins/{id}/freeze", bin1);
        assertError(noReason, 400, "INV_VALIDATION_REQUIRED");
        assertEquals("reason", noReason.jsonPath().getString("errors[0].field"));
        Response frozen = freezeBin(bin1, true, "broken shelf");
        assertStatus(frozen, 200);
        assertEquals(Boolean.TRUE, frozen.jsonPath().getBoolean("data.is_frozen"));
        assertEquals("broken shelf", frozen.jsonPath().getString("data.freeze_reason"));
        assertNotNull(frozen.jsonPath().getString("data.frozen_at"));
        assertEquals("Z-A1", frozen.jsonPath().getString("data.zone_code"));
        assertEquals("R-A1", frozen.jsonPath().getString("data.rack_code"));

        Response bins = api(ALL).queryParam("is_frozen", true)
            .get("/api/v1/inventory/warehouses/{id}/bins", whA);
        assertStatus(bins, 200);
        assertEquals(1, bins.jsonPath().getList("data.items").size());
        assertEquals("broken shelf", bins.jsonPath().getString("data.items[0].freeze_reason"));

        // N8 default bin
        UUID bin2 = createBin(whA, zoneA2, rackA2, "B-02");
        Response default1 = setDefaultBin(bin1);
        assertStatus(default1, 200);
        assertEquals("INV_BIN_DEFAULT_UPDATED", default1.jsonPath().getString("code"));
        assertEquals(Boolean.TRUE, default1.jsonPath().getBoolean("data.is_default"));
        Response default2 = setDefaultBin(bin2);
        assertStatus(default2, 200);
        assertError(setDefaultBin(UUID.randomUUID()), 404, "INV_BIN_NOT_FOUND");

        Response allBins = api(ALL).get("/api/v1/inventory/warehouses/{id}/bins", whA);
        List<Map<String, Object>> items = allBins.jsonPath().getList("data.items");
        for (Map<String, Object> item : items) {
            if (bin1.toString().equals(item.get("id"))) {
                assertEquals(Boolean.FALSE, item.get("is_default"));
            } else if (bin2.toString().equals(item.get("id"))) {
                assertEquals(Boolean.TRUE, item.get("is_default"));
            }
        }
        // Audit rows for freeze + default
        Response audit = api(ALL).queryParam("entity_type", "WAREHOUSE_BIN")
            .queryParam("entity_id", bin1).get("/api/v1/inventory/audit");
        assertStatus(audit, 200);
        assertTrue(audit.jsonPath().getList("data.items").size() >= 3, audit.asString());
    }

    @Test
    void skuFiltersValidationsAndAdditiveFields() {
        UUID wh = createWarehouse("W-SKU", "NONE", "PHYSICAL", null, false);
        Response created = api(ALL).body(map(
            "sku_code", "SKU-A1", "barcode", "8930000000012", "name", "Mi goi", "name_en",
            "Instant noodle", "tracking_mode", "NONE",
            "uoms", List.of(map("uom_code", "EA", "conversion_factor", 1, "is_base", true))))
            .post("/api/v1/inventory/skus");
        assertStatus(created, 201);
        UUID skuA = UUID.fromString(created.jsonPath().getString("data.id"));
        assertEquals("8930000000012", created.jsonPath().getString("data.barcode"));
        assertEquals("Instant noodle", created.jsonPath().getString("data.name_en"));
        String baseUomId = created.jsonPath().getString("data.base_uom_id");
        UUID baseUomUuid = UUID.fromString(baseUomId);

        SkuRef skuB = createSku("SKU-B2", "BC-B2", "Instant coffee", "NONE", null);
        assertStatus(api(ALL).body(map("status", "INACTIVE"))
            .patch("/api/v1/inventory/skus/{id}/status", skuB.id()), 200);

        // q matches sku_code, barcode, name (case-insensitive)
        assertEquals(1, api(ALL).queryParam("q", "sku-a1").get("/api/v1/inventory/skus")
            .jsonPath().getInt("data.total_items"));
        assertEquals(1, api(ALL).queryParam("q", "8930000000012").get("/api/v1/inventory/skus")
            .jsonPath().getInt("data.total_items"));
        assertEquals(1, api(ALL).queryParam("q", "MI GOI").get("/api/v1/inventory/skus")
            .jsonPath().getInt("data.total_items"));
        assertEquals(1, api(ALL).queryParam("q", "instant").get("/api/v1/inventory/skus")
            .jsonPath().getInt("data.total_items"));

        Response inactive = api(ALL).queryParam("status", "INACTIVE")
            .queryParam("q", "instant").get("/api/v1/inventory/skus");
        assertEquals(List.of(skuB.id().toString()), inactive.jsonPath().getList("data.items.id",
            String.class));
        assertEquals(Boolean.FALSE, inactive.jsonPath().getBoolean("data.items[0].is_active"));
        Response badStatus = api(ALL).queryParam("status", "paused").get("/api/v1/inventory/skus");
        assertError(badStatus, 400, "INV_VALIDATION_REQUIRED");
        assertEquals("status", badStatus.jsonPath().getString("errors[0].field"));

        // createSku validations
        Response noUoms = api(ALL).body(map("sku_code", "SKU-BAD1", "name", "No uom"))
            .post("/api/v1/inventory/skus");
        assertError(noUoms, 422, "INV_UOM_CONVERSION_MISSING");
        assertEquals("uoms", noUoms.jsonPath().getString("errors[0].field"));
        Response noBase = api(ALL).body(map("sku_code", "SKU-BAD2", "name", "No base",
            "uoms", List.of(map("uom_code", "EA", "conversion_factor", 1, "is_base", false))))
            .post("/api/v1/inventory/skus");
        assertError(noBase, 422, "INV_UOM_CONVERSION_MISSING");
        UUID dupId = UUID.randomUUID();
        Response duplicateUoms = api(ALL).body(map("sku_code", "SKU-BAD3", "name", "Dup uoms",
            "uoms", List.of(
                map("uom_id", dupId, "uom_code", "EA", "conversion_factor", 1, "is_base", true),
                map("uom_id", dupId, "uom_code", "BOX", "conversion_factor", 6, "is_base", false))))
            .post("/api/v1/inventory/skus");
        assertError(duplicateUoms, 409, "INV_UOM_DUPLICATE");
        Response badBaseFactor = api(ALL).body(map("sku_code", "SKU-BAD4", "name", "Bad base",
            "uoms", List.of(map("uom_code", "EA", "conversion_factor", 2, "is_base", true))))
            .post("/api/v1/inventory/skus");
        assertError(badBaseFactor, 409, "INV_BASE_UOM_CONFLICT");
        Response baseMismatch = api(ALL).body(map("sku_code", "SKU-BAD5", "name", "Base mismatch",
            "base_uom_id", UUID.randomUUID(),
            "uoms", List.of(map("uom_code", "EA", "conversion_factor", 1, "is_base", true))))
            .post("/api/v1/inventory/skus");
        assertError(baseMismatch, 409, "INV_BASE_UOM_CONFLICT");
        assertEquals("base_uom_id", baseMismatch.jsonPath().getString("errors[0].field"));

        // Update SKU barcode / name_en / min / max
        Response updated = api(ALL).body(map("barcode", "8930000000099", "name_en", "Noodle v2",
            "min_qty", 5, "max_qty", 100, "safety_stock", 2, "form_version", "v2"))
            .put("/api/v1/inventory/skus/{id}", skuA);
        assertStatus(updated, 200);
        assertEquals("8930000000099", updated.jsonPath().getString("data.barcode"));
        assertEquals("Noodle v2", updated.jsonPath().getString("data.name_en"));
        assertEquals(0, new BigDecimal("5").compareTo(
            new BigDecimal(updated.jsonPath().getString("data.min_qty"))));
        Response badMax = api(ALL).body(map("max_qty", 1))
            .put("/api/v1/inventory/skus/{id}", skuA);
        assertError(badMax, 400, "INV_VALIDATION_REQUIRED");
        assertEquals("max_qty", badMax.jsonPath().getString("errors[0].field"));

        // Add UoM
        Response addUom = api(ALL).body(map("uom_code", "THUNG", "conversion_factor", 24,
            "is_base", false, "barcode", "8930000000029"))
            .post("/api/v1/inventory/skus/{id}/uoms", skuA);
        assertStatus(addUom, 201);
        Response listUoms = api(ALL).get("/api/v1/inventory/skus/{id}/uoms", skuA);
        assertEquals(2, listUoms.jsonPath().getList("data.items").size());
        assertNotNull(baseUomUuid.toString());

        // Lot + serial enrichment A5
        SkuRef skuLot = createSku("SKU-LOT-A5", null, "Lot SKU", "LOT_EXPIRY", null);
        receiveStock(wh, skuLot, new BigDecimal("4"), new BigDecimal("10"), null, "LOT-A5-001",
            LocalDate.now().plusDays(40));
        receiveStock(wh, skuLot, new BigDecimal("2"), new BigDecimal("10"), null, "LOT-A5-002",
            LocalDate.now().plusDays(50));
        Response lots = api(ALL).queryParam("q", "lot-a5-001").get("/api/v1/inventory/lots");
        assertStatus(lots, 200);
        assertEquals(1, lots.jsonPath().getList("data.items").size());
        assertEquals("LOT-A5-001", lots.jsonPath().getString("data.items[0].lot_no"));
        assertEquals("SKU-LOT-A5", lots.jsonPath().getString("data.items[0].sku_code"));
        assertEquals("Lot SKU", lots.jsonPath().getString("data.items[0].sku_name"));
        Response badQc = api(ALL).queryParam("qc_status", "weird").get("/api/v1/inventory/lots");
        assertError(badQc, 400, "INV_VALIDATION_REQUIRED");
        assertEquals("qc_status", badQc.jsonPath().getString("errors[0].field"));

        SkuRef skuSer = createSku("SKU-SER-A5", null, "Serial SKU", "SERIAL", null);
        TestDb.seedSerial(tenantId, skuSer.id(), null, "SN-A5-001", "IN_STOCK", wh, null);
        TestDb.seedSerial(tenantId, skuSer.id(), null, "SN-A5-002", "IN_STOCK", null, null);
        Response serials = api(ALL).queryParam("serial_no", "SN-A5-001")
            .get("/api/v1/inventory/serials");
        assertStatus(serials, 200);
        assertEquals(1, serials.jsonPath().getList("data.items").size());
        assertEquals("SKU-SER-A5", serials.jsonPath().getString("data.items[0].sku_code"));
        assertEquals("Serial SKU", serials.jsonPath().getString("data.items[0].sku_name"));
        assertEquals("W-SKU", serials.jsonPath().getString("data.items[0].current_warehouse_code"));
        Response noWhSerial = api(ALL).queryParam("serial_no", "SN-A5-002")
            .get("/api/v1/inventory/serials");
        assertFalse(noWhSerial.jsonPath().getMap("data.items[0]").containsKey("current_warehouse_code"));
        Response badSerialStatus = api(ALL).queryParam("status", "lost")
            .get("/api/v1/inventory/serials");
        assertError(badSerialStatus, 400, "INV_VALIDATION_REQUIRED");

        // QC hold lot -> BLOCKED, then release -> PASS
        Response lots2 = api(ALL).queryParam("q", "LOT-A5-001").get("/api/v1/inventory/lots");
        UUID lotId = UUID.fromString(lots2.jsonPath().getString("data.items[0].id"));
        Response hold = api(ALL).body(map("hold", true, "reason", "suspect batch"))
            .post("/api/v1/inventory/lots/{id}/qc-hold", lotId);
        assertStatus(hold, 200);
        assertEquals("BLOCKED", hold.jsonPath().getString("data.qc_status"));
        Response release = api(ALL).body(map("hold", false, "reason", "released after check"))
            .post("/api/v1/inventory/lots/{id}/qc-hold", lotId);
        assertStatus(release, 200);
        assertEquals("PASS", release.jsonPath().getString("data.qc_status"));
        assertError(api(ALL).body(map("hold", true, "reason", "x"))
            .post("/api/v1/inventory/lots/{id}/qc-hold", UUID.randomUUID()), 404, "INV_LOT_NOT_FOUND");
    }
}
