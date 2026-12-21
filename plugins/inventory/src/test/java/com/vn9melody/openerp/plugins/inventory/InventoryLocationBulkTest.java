package com.vn9melody.openerp.plugins.inventory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vn9melody.openerp.plugins.inventory.support.InventoryApiTestBase;
import io.quarkus.redis.datasource.RedisDataSource;
import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.response.Response;
import jakarta.inject.Inject;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** Rework 5 / DES-API-S13-004 §4 — bulk location grid, idempotency and single grid APIs. */
@QuarkusTest
@QuarkusTestResource(InventoryTestEnv.class)
class InventoryLocationBulkTest extends InventoryApiTestBase {

    private static final String WAREHOUSES = "/api/v1/inventory/warehouses";
    private static final String BULK = "/api/v1/inventory/warehouses/{warehouseId}/locations/bulk";

    @Inject
    RedisDataSource redis;

    private Map<String, Object> rack(String code, String name, Integer sortOrder, Integer gridRow) {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("code", code);
        if (name != null) out.put("name", name);
        if (sortOrder != null) out.put("sort_order", sortOrder);
        if (gridRow != null) out.put("grid_row", gridRow);
        return out;
    }

    private Map<String, Object> bin(String rackCode, UUID rackId, String code, String name,
                                    Integer gridRow, Integer gridCol, Integer gridLevel) {
        Map<String, Object> out = new LinkedHashMap<>();
        if (rackId != null) out.put("rack_id", rackId);
        if (rackCode != null) out.put("rack_code", rackCode);
        out.put("code", code);
        if (name != null) out.put("name", name);
        if (gridRow != null) out.put("grid_row", gridRow);
        if (gridCol != null) out.put("grid_col", gridCol);
        if (gridLevel != null) out.put("grid_level", gridLevel);
        return out;
    }

    private Map<String, Object> zone(String code, String name) {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("code", code);
        if (name != null) out.put("name", name);
        out.put("sort_order", 0);
        return out;
    }

    private Map<String, Object> bulkBody(String key, Object zoneId, Map<String, Object> zone,
                                         List<Map<String, Object>> racks,
                                         List<Map<String, Object>> bins) {
        Map<String, Object> body = new LinkedHashMap<>();
        if (key != null) body.put("idempotency_key", key);
        if (zoneId != null) body.put("zone_id", zoneId);
        if (zone != null) body.put("zone", zone);
        if (racks != null) body.put("racks", racks);
        if (bins != null) body.put("bins", bins);
        return body;
    }

    private Response postBulk(UUID warehouseId, Map<String, Object> body) {
        return api(ALL).body(body).post(BULK, warehouseId);
    }

    @Test
    void bulkCreatesGridReplaysAndEnforcesIdempotency() {
        UUID wh = createWarehouse("W-BULK-1", "FULL_TREE", "PHYSICAL", null, false);
        String key = UUID.randomUUID().toString();
        List<Map<String, Object>> bins = List.of(
            bin("R01", null, "A-R01-01", "Khu A - Kệ 01 - Ô 01", 1, 1, null),
            bin("R01", null, "A-R01-02", "Khu A - Kệ 01 - Ô 02", 1, 2, null),
            bin("R02", null, "A-R02-01", "Khu A - Kệ 02 - Ô 01", 2, 1, null),
            bin("R02", null, "A-R02-02", "Khu A - Kệ 02 - Ô 02", 2, 2, null));
        Map<String, Object> payload = bulkBody(key, null, zone("A", "Khu A"),
            List.of(rack("R01", "Kệ 01", 1, 1), rack("R02", "Kệ 02", 2, 2)), bins);

        Response created = postBulk(wh, payload);
        assertStatus(created, 201);
        assertEquals(Boolean.TRUE, created.jsonPath().getBoolean("success"));
        assertEquals("INV_LOCATION_BULK_CREATED", created.jsonPath().getString("code"));
        assertEquals("A", created.jsonPath().getString("data.zone.code"));
        assertEquals("Khu A", created.jsonPath().getString("data.zone.name"));
        assertEquals(2, created.jsonPath().getInt("data.racks_created"));
        assertEquals(4, created.jsonPath().getInt("data.bins_created"));
        assertEquals(2, created.jsonPath().getList("data.racks").size());
        assertEquals(1, created.jsonPath().getInt("data.racks[0].grid_row"));
        String zoneId = created.jsonPath().getString("data.zone.id");
        String rackId = created.jsonPath().getString("data.racks[0].id");

        Response zones = api(ALL).get(WAREHOUSES + "/{id}/zones", wh);
        assertStatus(zones, 200);
        assertEquals(1, zones.jsonPath().getList("data.items").size());
        assertEquals("A", zones.jsonPath().getString("data.items[0].code"));

        Response racks = api(ALL).queryParam("zone_id", zoneId)
            .get(WAREHOUSES + "/{id}/racks", wh);
        assertStatus(racks, 200);
        assertEquals(2, racks.jsonPath().getList("data.items").size());
        assertEquals("R01", racks.jsonPath().getString("data.items[0].code"));
        assertEquals(1, racks.jsonPath().getInt("data.items[0].sort_order"));
        assertEquals(1, racks.jsonPath().getInt("data.items[0].grid_row"));

        Response binsResponse = api(ALL).queryParam("zone_id", zoneId).queryParam("size", 200)
            .get(WAREHOUSES + "/{id}/bins", wh);
        assertStatus(binsResponse, 200);
        assertEquals(4, binsResponse.jsonPath().getList("data.items").size());
        Map<String, Object> firstBin = binsResponse.jsonPath().getList("data.items", Map.class).get(0);
        assertEquals("A-R01-01", firstBin.get("code"));
        assertEquals("Khu A - Kệ 01 - Ô 01", firstBin.get("name"));
        assertEquals("Khu A", firstBin.get("zone_name"));
        assertEquals("Kệ 01", firstBin.get("rack_name"));
        assertEquals(Boolean.TRUE, firstBin.get("is_active"));
        assertEquals(1, ((Number) firstBin.get("grid_row")).intValue());
        assertEquals(1, ((Number) firstBin.get("grid_col")).intValue());

        // Audit per entity
        for (String[] entity : List.of(
            new String[]{"WAREHOUSE_ZONE", zoneId},
            new String[]{"WAREHOUSE_RACK", rackId})) {
            Response audit = api(ALL).queryParam("entity_type", entity[0])
                .queryParam("entity_id", entity[1]).get("/api/v1/inventory/audit");
            assertStatus(audit, 200);
            assertEquals(1, audit.jsonPath().getList("data.items").size());
        }
        String binId = (String) firstBin.get("id");
        Response binAudit = api(ALL).queryParam("entity_type", "WAREHOUSE_BIN")
            .queryParam("entity_id", binId).get("/api/v1/inventory/audit");
        assertEquals(1, binAudit.jsonPath().getList("data.items").size());

        // Replay: same key + same payload -> HTTP 200 with the stored result, no duplicates/audit.
        Response replay = postBulk(wh, payload);
        assertStatus(replay, 200);
        assertEquals("INV_LOCATION_BULK_CREATED", replay.jsonPath().getString("code"));
        assertEquals(zoneId, replay.jsonPath().getString("data.zone.id"));
        assertEquals(4, replay.jsonPath().getInt("data.bins_created"));
        assertEquals(4, api(ALL).queryParam("zone_id", zoneId).queryParam("size", 200)
            .get(WAREHOUSES + "/{id}/bins", wh).jsonPath().getList("data.items").size());
        assertEquals(1, api(ALL).queryParam("entity_type", "WAREHOUSE_BIN")
            .queryParam("entity_id", binId).get("/api/v1/inventory/audit")
            .jsonPath().getList("data.items").size());

        // Same key + different payload -> 409 INV_IDEMPOTENCY_CONFLICT (no error entries)
        Map<String, Object> different = bulkBody(key, null, zone("A2", "Khu A2"),
            List.of(rack("R99", "Kệ 99", 9, 9)), List.of());
        Response conflict = postBulk(wh, different);
        assertError(conflict, 409, "INV_IDEMPOTENCY_CONFLICT");
        assertEquals(0, conflict.jsonPath().getList("errors").size());
        assertEquals(key, conflict.jsonPath().getString("params.idempotency_key"));

        // Lost Redis key -> DB unique constraints still block duplicates (no double create)
        String redisKey = "inv:bulk-loc:" + tenantId + ":" + wh + ":" + key;
        redis.key(String.class).del(redisKey);
        Response retryWithoutCache = postBulk(wh, payload);
        assertError(retryWithoutCache, 409, "INV_ZONE_CODE_EXISTS");
        assertEquals("zone.code", retryWithoutCache.jsonPath().getString("errors[0].field"));
        assertEquals(4, api(ALL).queryParam("zone_id", zoneId).queryParam("size", 200)
            .get(WAREHOUSES + "/{id}/bins", wh).jsonPath().getList("data.items").size());

        // New key with existing zone code -> 409
        Response newKeySameZone = postBulk(wh, bulkBody(UUID.randomUUID().toString(), null,
            zone("A", "Khu A"), List.of(rack("R03", "Kệ 03", 3, 3)), List.of()));
        assertError(newKeySameZone, 409, "INV_ZONE_CODE_EXISTS");
        assertEquals("zone.code", newKeySameZone.jsonPath().getString("errors[0].field"));
        assertNotEquals("", zoneId);
    }

    @Test
    void bulkValidationMatrixLimitsAndAllOrNothing() {
        UUID wh = createWarehouse("W-BULK-2", "FULL_TREE", "PHYSICAL", null, false);
        String key = UUID.randomUUID().toString();

        Response missingKey = postBulk(wh, bulkBody(null, null, zone("Z1", "Z1"),
            List.of(rack("R1", "R1", 0, 1)), List.of()));
        assertError(missingKey, 400, "INV_VALIDATION_REQUIRED");
        assertEquals("idempotency_key", missingKey.jsonPath().getString("errors[0].field"));

        Response longKey = postBulk(wh, bulkBody("k".repeat(121), null, zone("Z1", "Z1"),
            List.of(rack("R1", "R1", 0, 1)), List.of()));
        assertError(longKey, 400, "INV_VALIDATION_MAX_LENGTH");
        assertEquals("idempotency_key", longKey.jsonPath().getString("errors[0].field"));
        assertEquals(120, longKey.jsonPath().getInt("params.max"));

        Response bothMissing = postBulk(wh, bulkBody(key, null, null,
            List.of(rack("R1", "R1", 0, 1)), List.of()));
        assertError(bothMissing, 400, "INV_VALIDATION_REQUIRED");
        assertEquals("zone", bothMissing.jsonPath().getString("errors[0].field"));

        Response bothPresent = postBulk(wh, bulkBody(key, UUID.randomUUID(), zone("Z1", "Z1"),
            List.of(rack("R1", "R1", 0, 1)), List.of()));
        assertError(bothPresent, 400, "INV_VALIDATION_REQUIRED");
        assertEquals("zone", bothPresent.jsonPath().getString("errors[0].field"));
        assertEquals("zone", bothPresent.jsonPath().getString("params.conflict"));

        Response empty = postBulk(wh, bulkBody(key, null, zone("Z1", "Z1"), List.of(), List.of()));
        assertError(empty, 400, "INV_VALIDATION_REQUIRED");
        assertEquals("racks", empty.jsonPath().getString("errors[0].field"));

        // Limits: racks > 100 and bins > 2000 rejected before creating anything
        List<Map<String, Object>> tooManyRacks = new ArrayList<>();
        for (int i = 0; i < 101; i++) {
            tooManyRacks.add(rack("RL" + i, "Rack " + i, i, null));
        }
        List<Map<String, Object>> tooManyBins = new ArrayList<>();
        for (int i = 0; i < 2001; i++) {
            tooManyBins.add(bin("RL0", null, "BL" + i, "Bin " + i, null, null, null));
        }
        Response limits = postBulk(wh, bulkBody(key, null, zone("ZLIM", "Zone limit"),
            tooManyRacks, tooManyBins));
        assertError(limits, 400, "INV_LOCATION_BULK_LIMIT_EXCEEDED");
        assertEquals(2, limits.jsonPath().getList("errors").size());
        assertEquals("racks", limits.jsonPath().getString("errors[0].field"));
        assertEquals("bins", limits.jsonPath().getString("errors[1].field"));
        assertEquals(100, limits.jsonPath().getInt("params.max_racks"));
        assertEquals(2000, limits.jsonPath().getInt("params.max_bins"));
        assertEquals(List.of(), api(ALL).get(WAREHOUSES + "/{id}/zones", wh)
            .jsonPath().getList("data.items"));

        // Field-level validation cases
        Response zoneCodeRequired = postBulk(wh, bulkBody(key, null, zone("", "Zone"),
            List.of(rack("R1", "R1", 0, 1)), List.of()));
        assertError(zoneCodeRequired, 400, "INV_VALIDATION_REQUIRED");
        assertEquals("zone.code", zoneCodeRequired.jsonPath().getString("errors[0].field"));

        Response zoneCodeLong = postBulk(wh, bulkBody(key, null, zone("Z".repeat(65), "Zone"),
            List.of(rack("R1", "R1", 0, 1)), List.of()));
        assertError(zoneCodeLong, 400, "INV_VALIDATION_MAX_LENGTH");
        assertEquals("zone.code", zoneCodeLong.jsonPath().getString("errors[0].field"));
        assertEquals(64, zoneCodeLong.jsonPath().getInt("params.max"));

        Response rackCodeRequired = postBulk(wh, bulkBody(key, null, zone("Z1", "Zone"),
            List.of(rack("", "R1", 0, 1)), List.of()));
        assertError(rackCodeRequired, 400, "INV_VALIDATION_REQUIRED");
        assertEquals("racks[0].code", rackCodeRequired.jsonPath().getString("errors[0].field"));

        Response rackNameLong = postBulk(wh, bulkBody(key, null, zone("Z1", "Zone"),
            List.of(rack("R1", "N".repeat(256), 0, 1)), List.of()));
        assertError(rackNameLong, 400, "INV_VALIDATION_MAX_LENGTH");
        assertEquals("racks[0].name", rackNameLong.jsonPath().getString("errors[0].field"));

        Response rackRowZero = postBulk(wh, bulkBody(key, null, zone("Z1", "Zone"),
            List.of(rack("R1", "R1", 0, 0)), List.of()));
        assertError(rackRowZero, 400, "INV_VALIDATION_REQUIRED");
        assertEquals("racks[0].grid_row", rackRowZero.jsonPath().getString("errors[0].field"));
        assertEquals(1, rackRowZero.jsonPath().getInt("errors[0].params.min"));

        Response binCodeLong = postBulk(wh, bulkBody(key, null, zone("Z1", "Zone"),
            List.of(rack("R1", "R1", 0, 1)),
            List.of(bin("R1", null, "B".repeat(65), "Bin", 1, 1, null))));
        assertError(binCodeLong, 400, "INV_VALIDATION_MAX_LENGTH");
        assertEquals("bins[0].code", binCodeLong.jsonPath().getString("errors[0].field"));

        Response binColZero = postBulk(wh, bulkBody(key, null, zone("Z1", "Zone"),
            List.of(rack("R1", "R1", 0, 1)),
            List.of(bin("R1", null, "B-1", "Bin", 1, 0, null))));
        assertError(binColZero, 400, "INV_VALIDATION_REQUIRED");
        assertEquals("bins[0].grid_col", binColZero.jsonPath().getString("errors[0].field"));

        Response binPairMissing = postBulk(wh, bulkBody(key, null, zone("Z1", "Zone"),
            List.of(rack("R1", "R1", 0, 1)),
            List.of(bin("R1", null, "B-1", "Bin", 1, null, null))));
        assertError(binPairMissing, 400, "INV_VALIDATION_REQUIRED");
        assertEquals("bins[0].grid_col", binPairMissing.jsonPath().getString("errors[0].field"));

        Response binMissingRack = postBulk(wh, bulkBody(key, null, zone("Z1", "Zone"),
            List.of(rack("R1", "R1", 0, 1)),
            List.of(bin(null, null, "B-1", "Bin", 1, 1, null))));
        assertError(binMissingRack, 400, "INV_VALIDATION_REQUIRED");
        assertEquals("bins[0].rack_code", binMissingRack.jsonPath().getString("errors[0].field"));

        Response binUnknownRack = postBulk(wh, bulkBody(key, null, zone("Z1", "Zone"),
            List.of(rack("R1", "R1", 0, 1)),
            List.of(bin("NOPE", null, "B-1", "Bin", 1, 1, null))));
        assertError(binUnknownRack, 400, "INV_RACK_WAREHOUSE_MISMATCH");
        assertEquals("bins[0].rack_code", binUnknownRack.jsonPath().getString("errors[0].field"));

        Response binRowMismatch = postBulk(wh, bulkBody(key, null, zone("Z1", "Zone"),
            List.of(rack("R1", "R1", 0, 2)),
            List.of(bin("R1", null, "B-1", "Bin", 3, 1, null))));
        assertError(binRowMismatch, 400, "INV_VALIDATION_REQUIRED");
        assertEquals("bins[0].grid_row", binRowMismatch.jsonPath().getString("errors[0].field"));
        assertEquals(2, binRowMismatch.jsonPath().getInt("params.expected_rack_row"));

        Response dupRackCode = postBulk(wh, bulkBody(key, null, zone("Z1", "Zone"),
            List.of(rack("R1", "R1", 0, 1), rack("R1", "R1b", 1, 2)), List.of()));
        assertError(dupRackCode, 409, "INV_RACK_CODE_EXISTS");
        assertEquals("racks[1].code", dupRackCode.jsonPath().getString("errors[0].field"));

        Response dupRackRow = postBulk(wh, bulkBody(key, null, zone("Z1", "Zone"),
            List.of(rack("R1", "R1", 0, 1), rack("R2", "R2", 1, 1)), List.of()));
        assertError(dupRackRow, 409, "INV_LOCATION_GRID_POSITION_DUPLICATE");
        assertEquals("racks[1].grid_row", dupRackRow.jsonPath().getString("errors[0].field"));
        assertEquals(1, dupRackRow.jsonPath().getInt("errors[0].params.grid_row"));

        Response dupBinCode = postBulk(wh, bulkBody(key, null, zone("Z1", "Zone"),
            List.of(rack("R1", "R1", 0, 1)),
            List.of(bin("R1", null, "B-1", "Bin 1", 1, 1, null),
                bin("R1", null, "B-1", "Bin 2", 1, 2, null))));
        assertError(dupBinCode, 409, "INV_BIN_CODE_EXISTS");
        assertEquals("bins[1].code", dupBinCode.jsonPath().getString("errors[0].field"));

        Response dupBinSlot = postBulk(wh, bulkBody(key, null, zone("Z1", "Zone"),
            List.of(rack("R1", "R1", 0, 1)),
            List.of(bin("R1", null, "B-1", "Bin 1", 1, 1, null),
                bin("R1", null, "B-2", "Bin 2", 1, 1, null))));
        assertError(dupBinSlot, 409, "INV_LOCATION_GRID_POSITION_DUPLICATE");
        assertEquals("bins[1].grid_col", dupBinSlot.jsonPath().getString("errors[0].field"));
        assertEquals(1, dupBinSlot.jsonPath().getInt("errors[0].params.grid_row"));
        assertEquals(1, dupBinSlot.jsonPath().getInt("errors[0].params.grid_col"));
        assertEquals("Z1", dupBinSlot.jsonPath().getString("errors[0].params.zone_code"));

        // > 50 errors are truncated with total_errors in top-level params
        List<Map<String, Object>> manyBadRacks = new ArrayList<>();
        for (int i = 0; i < 60; i++) {
            manyBadRacks.add(rack("", "Rack " + i, i, null));
        }
        Response truncated = postBulk(wh, bulkBody(key, null, zone("ZTRUNC", "Truncate"),
            manyBadRacks, List.of()));
        assertError(truncated, 400, "INV_VALIDATION_REQUIRED");
        assertEquals(50, truncated.jsonPath().getList("errors").size());
        assertEquals(60, truncated.jsonPath().getInt("params.total_errors"));

        // All-or-nothing: one bad bin prevents the new zone and valid racks from being created
        Response partial = postBulk(wh, bulkBody(key, null, zone("ZAO", "All or nothing"),
            List.of(rack("RAO", "Rack AO", 0, 1)),
            List.of(bin("RAO", null, "", "Bin no code", 1, 1, null))));
        assertError(partial, 400, "INV_VALIDATION_REQUIRED");
        assertEquals("bins[0].code", partial.jsonPath().getString("errors[0].field"));
        assertEquals(List.of(), api(ALL).get(WAREHOUSES + "/{id}/zones", wh)
            .jsonPath().getList("data.items"));
        assertEquals(List.of(), api(ALL).get(WAREHOUSES + "/{id}/racks", wh)
            .jsonPath().getList("data.items"));
        assertEquals(List.of(), api(ALL).queryParam("size", 200)
            .get(WAREHOUSES + "/{id}/bins", wh).jsonPath().getList("data.items"));

        // Permission checks
        Response forbidden = api("inventory:warehouse:read").body(bulkBody(key, null,
            zone("ZFORBID", "Forbidden"), List.of(rack("RF", "Rack F", 0, 1)), List.of()))
            .post(BULK, wh);
        assertError(forbidden, 403, "IAM_PERMISSION_DENIED_FUNCTIONAL");

        // Duplicate against DB in existing zone / warehouse
        Response existingZone = api(ALL).body(map("code", "ZDB", "name", "Zone DB"))
            .post(WAREHOUSES + "/{id}/zones", wh);
        assertStatus(existingZone, 201);
        String existingZoneId = existingZone.jsonPath().getString("data.id");
        Response bulkExisting = postBulk(wh, bulkBody(UUID.randomUUID().toString(),
            UUID.fromString(existingZoneId), null,
            List.of(rack("RDB", "Rack DB", 0, 1)),
            List.of(bin("RDB", null, "BDB-1", "Bin DB", 1, 1, null))));
        assertStatus(bulkExisting, 201);
        assertEquals(existingZoneId, bulkExisting.jsonPath().getString("data.zone.id"));
        assertEquals(1, bulkExisting.jsonPath().getInt("data.racks_created"));
        assertEquals(1, bulkExisting.jsonPath().getInt("data.bins_created"));

        Response dupRackDb = postBulk(wh, bulkBody(UUID.randomUUID().toString(),
            UUID.fromString(existingZoneId), null,
            List.of(rack("RDB", "Rack DB 2", 1, 2)), List.of()));
        assertError(dupRackDb, 409, "INV_RACK_CODE_EXISTS");
        assertEquals("racks[0].code", dupRackDb.jsonPath().getString("errors[0].field"));

        Response dupBinDb = postBulk(wh, bulkBody(UUID.randomUUID().toString(), null,
            zone("ZDB2", "Zone DB2"), List.of(rack("RDB2", "Rack DB2", 0, 1)),
            List.of(bin("RDB2", null, "BDB-1", "Bin DB dup", 1, 1, null))));
        assertError(dupBinDb, 409, "INV_BIN_CODE_EXISTS");
        assertEquals("bins[0].code", dupBinDb.jsonPath().getString("errors[0].field"));

        Response dupSlotDb = postBulk(wh, bulkBody(UUID.randomUUID().toString(),
            UUID.fromString(existingZoneId), null,
            List.of(rack("RDB3", "Rack DB3", 0, 3)),
            List.of(bin("RDB3", null, "BDB-2", "Bin DB slot", 1, 1, null))));
        // Slot (1,1) already used in this zone and there is no rack with grid_row=1 besides RDB.
        assertError(dupSlotDb, 400, "INV_VALIDATION_REQUIRED");
        assertEquals("bins[0].grid_row", dupSlotDb.jsonPath().getString("errors[0].field"));

        Response dupSlotDbMatch = postBulk(wh, bulkBody(UUID.randomUUID().toString(),
            UUID.fromString(existingZoneId), null, List.of(),
            List.of(bin("RDB", null, "BDB-3", "Bin DB slot 2", 1, 1, null))));
        assertError(dupSlotDbMatch, 409, "INV_LOCATION_GRID_POSITION_DUPLICATE");
        assertEquals("bins[0].grid_col", dupSlotDbMatch.jsonPath().getString("errors[0].field"));

        // zone_id from another warehouse -> mismatch; unknown zone -> 404
        UUID otherWh = createWarehouse("W-BULK-3", "FULL_TREE", "PHYSICAL", null, false);
        Response foreignZone = api(ALL).body(map("code", "ZOTHER", "name", "Other zone"))
            .post(WAREHOUSES + "/{id}/zones", otherWh);
        assertStatus(foreignZone, 201);
        Response zoneMismatch = postBulk(wh, bulkBody(UUID.randomUUID().toString(),
            UUID.fromString(foreignZone.jsonPath().getString("data.id")), null,
            List.of(rack("RM", "Mismatch", 0, 1)), List.of()));
        assertError(zoneMismatch, 400, "INV_ZONE_WAREHOUSE_MISMATCH");
        assertEquals("zone_id", zoneMismatch.jsonPath().getString("errors[0].field"));
        Response zoneNotFound = postBulk(wh, bulkBody(UUID.randomUUID().toString(),
            UUID.randomUUID(), null, List.of(rack("RN", "NotFound", 0, 1)), List.of()));
        assertError(zoneNotFound, 404, "INV_ZONE_NOT_FOUND");
        assertFalse(zoneNotFound.jsonPath().getString("code").isEmpty());
    }

    @Test
    void createZoneBodyQueryFallbackAndSingleGridApis() {
        UUID wh = createWarehouse("W-GRID-1", "FULL_TREE", "PHYSICAL", null, false);

        // New JSON body form (preferred)
        Response bodyZone = api(ALL)
            .body(map("code", "ZB", "name", "Khu Body", "sort_order", 5))
            .post(WAREHOUSES + "/{id}/zones", wh);
        assertStatus(bodyZone, 201);
        assertEquals("INV_ZONE_CREATED", bodyZone.jsonPath().getString("code"));
        assertEquals("ZB", bodyZone.jsonPath().getString("data.code"));
        assertEquals("Khu Body", bodyZone.jsonPath().getString("data.name"));
        assertEquals(5, bodyZone.jsonPath().getInt("data.sort_order"));
        String zoneId = bodyZone.jsonPath().getString("data.id");

        // Legacy query param form (no body) still works
        Response queryZone = api(ALL).queryParam("code", "ZQ")
            .queryParam("name", "Khu Query").queryParam("sort_order", 2)
            .post(WAREHOUSES + "/{id}/zones", wh);
        assertStatus(queryZone, 201);
        assertEquals("ZQ", queryZone.jsonPath().getString("data.code"));

        Response zones = api(ALL).get(WAREHOUSES + "/{id}/zones", wh);
        assertEquals(2, zones.jsonPath().getList("data.items").size());

        // Rack with optional grid_row (1..1000)
        Response rackCreated = api(ALL).body(map("code", "RB1", "name", "Rack B1",
            "sort_order", 3, "grid_row", 1)).post("/api/v1/inventory/zones/{id}/racks",
            UUID.fromString(zoneId));
        assertStatus(rackCreated, 201);
        assertEquals(1, rackCreated.jsonPath().getInt("data.grid_row"));
        assertEquals(3, rackCreated.jsonPath().getInt("data.sort_order"));
        String rackId = rackCreated.jsonPath().getString("data.id");

        Response rackBadRow = api(ALL).body(map("code", "RB2", "name", "Rack B2", "grid_row", 0))
            .post("/api/v1/inventory/zones/{id}/racks", UUID.fromString(zoneId));
        assertError(rackBadRow, 400, "INV_VALIDATION_REQUIRED");
        assertEquals("grid_row", rackBadRow.jsonPath().getString("errors[0].field"));

        Response rackDupRow = api(ALL).body(map("code", "RB3", "name", "Rack B3", "grid_row", 1))
            .post("/api/v1/inventory/zones/{id}/racks", UUID.fromString(zoneId));
        assertError(rackDupRow, 409, "INV_LOCATION_GRID_POSITION_DUPLICATE");

        // Bin with grid fields and enriched names
        Response binCreated = api(ALL).body(map("zone_id", zoneId, "rack_id", rackId,
            "code", "BIN-B1", "name", "Ô B1", "grid_row", 1, "grid_col", 1))
            .post(WAREHOUSES + "/{id}/bins", wh);
        assertStatus(binCreated, 201);
        assertEquals("Khu Body", binCreated.jsonPath().getString("data.zone_name"));
        assertEquals("Rack B1", binCreated.jsonPath().getString("data.rack_name"));
        assertEquals(Boolean.TRUE, binCreated.jsonPath().getBoolean("data.is_active"));
        assertEquals(1, binCreated.jsonPath().getInt("data.grid_row"));
        assertEquals(1, binCreated.jsonPath().getInt("data.grid_col"));

        Response binDupSlot = api(ALL).body(map("zone_id", zoneId, "rack_id", rackId,
            "code", "BIN-B2", "name", "Ô B2", "grid_row", 1, "grid_col", 1))
            .post(WAREHOUSES + "/{id}/bins", wh);
        assertError(binDupSlot, 409, "INV_LOCATION_GRID_POSITION_DUPLICATE");
        assertEquals("grid_col", binDupSlot.jsonPath().getString("errors[0].field"));

        Response binRowMismatch = api(ALL).body(map("zone_id", zoneId, "rack_id", rackId,
            "code", "BIN-B3", "name", "Ô B3", "grid_row", 2, "grid_col", 1))
            .post(WAREHOUSES + "/{id}/bins", wh);
        assertError(binRowMismatch, 400, "INV_VALIDATION_REQUIRED");
        assertEquals("grid_row", binRowMismatch.jsonPath().getString("errors[0].field"));
        assertEquals(1, binRowMismatch.jsonPath().getInt("params.expected_rack_row"));

        Response binPairMissing = api(ALL).body(map("zone_id", zoneId, "rack_id", rackId,
            "code", "BIN-B4", "name", "Ô B4", "grid_row", 1))
            .post(WAREHOUSES + "/{id}/bins", wh);
        assertError(binPairMissing, 400, "INV_VALIDATION_REQUIRED");
        assertEquals("grid_col", binPairMissing.jsonPath().getString("errors[0].field"));

        Response binNoZone = api(ALL).body(map("code", "BIN-B5", "name", "Ô B5",
            "grid_row", 1, "grid_col", 1))
            .post(WAREHOUSES + "/{id}/bins", wh);
        assertError(binNoZone, 400, "INV_VALIDATION_REQUIRED");
        assertEquals("zone_id", binNoZone.jsonPath().getString("errors[0].field"));

        Response racks = api(ALL).queryParam("zone_id", zoneId)
            .get(WAREHOUSES + "/{id}/racks", wh);
        assertEquals(1, racks.jsonPath().getInt("data.items[0].grid_row"));
        assertEquals(3, racks.jsonPath().getInt("data.items[0].sort_order"));
        Response bins = api(ALL).queryParam("zone_id", zoneId)
            .get(WAREHOUSES + "/{id}/bins", wh);
        assertEquals(1, bins.jsonPath().getList("data.items").size());
        assertEquals("Khu Body", bins.jsonPath().getString("data.items[0].zone_name"));
        assertEquals("Rack B1", bins.jsonPath().getString("data.items[0].rack_name"));
    }
}
