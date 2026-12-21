package com.vn9melody.openerp.plugins.inventory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vn9melody.openerp.plugins.inventory.support.InventoryApiTestBase;
import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.response.Response;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** Rework 5 / DES-API-S13-004 §2–§3 — warehouse map location, validation, audit and map-config. */
@QuarkusTest
@QuarkusTestResource(InventoryTestEnv.class)
class InventoryWarehouseLocationTest extends InventoryApiTestBase {

    private static final String WAREHOUSES = "/api/v1/inventory/warehouses";
    private static final String MAP_CONFIG = "/api/v1/inventory/workspace/map-config";

    private Response postWarehouse(Map<String, Object> body) {
        return api(ALL).body(body).post(WAREHOUSES);
    }

    /** RestAssured jsonPath round-trips decimals through double; read exact JSON with Jackson. */
    private static BigDecimal jsonDecimal(Response response, String... path) {
        try {
            com.fasterxml.jackson.databind.JsonNode node =
                new com.fasterxml.jackson.databind.ObjectMapper().readTree(response.asString());
            for (String part : path) {
                node = node.path(part);
            }
            return node.decimalValue();
        } catch (Exception e) {
            throw new IllegalStateException("Cannot parse decimal from response", e);
        }
    }

    private Response createWithLocation(String code) {
        return postWarehouse(map("code", code, "name", "Warehouse " + code,
            "warehouse_type", "PHYSICAL", "bin_mode", "NONE",
            "latitude", new BigDecimal("21.0277644"),
            "longitude", new BigDecimal("105.8341600"),
            "address", "  Số 1 Đại Cồ Việt, Hà Nội  "));
    }

    @Test
    void warehouseLocationCreateReadUpdateClearAndAudit() {
        Response created = createWithLocation("W-LOC-1");
        assertStatus(created, 201);
        assertEquals("INV_WAREHOUSE_CREATED", created.jsonPath().getString("code"));
        String id = created.jsonPath().getString("data.id");
        assertEquals(0, new BigDecimal("21.027764").compareTo(
            jsonDecimal(created, "data", "latitude")), created.asString());
        assertEquals(0, new BigDecimal("105.834160").compareTo(
            jsonDecimal(created, "data", "longitude")), created.asString());
        assertEquals("Số 1 Đại Cồ Việt, Hà Nội", created.jsonPath().getString("data.address"));

        Response detail = api(ALL).get(WAREHOUSES + "/{id}", UUID.fromString(id));
        assertStatus(detail, 200);
        assertEquals("INV_WAREHOUSE_GET_SUCCESS", detail.jsonPath().getString("code"));
        assertNotNull(detail.jsonPath().getString("data.latitude"));
        assertEquals("Số 1 Đại Cồ Việt, Hà Nội", detail.jsonPath().getString("data.address"));

        Response list = api(ALL).queryParam("q", "w-loc-1").get(WAREHOUSES);
        assertStatus(list, 200);
        assertEquals(id, list.jsonPath().getString("data.items[0].id"));
        assertEquals("Số 1 Đại Cồ Việt, Hà Nội",
            list.jsonPath().getString("data.items[0].address"));

        // Without a location the additive fields are omitted (NON_NULL).
        Response noLocation = postWarehouse(map("code", "W-LOC-2", "name", "No location",
            "warehouse_type", "PHYSICAL", "bin_mode", "NONE"));
        assertStatus(noLocation, 201);
        String noLocId = noLocation.jsonPath().getString("data.id");
        Map<String, Object> noLocData = noLocation.jsonPath().getMap("data");
        assertFalse(noLocData.containsKey("latitude"));
        assertFalse(noLocData.containsKey("longitude"));
        assertFalse(noLocData.containsKey("address"));

        // PUT full pair + address
        Response updated = api(ALL).body(map("latitude", new BigDecimal("10.776889"),
            "longitude", new BigDecimal("106.700806"), "address", "  Quận 1, TP.HCM "))
            .put(WAREHOUSES + "/{id}", UUID.fromString(id));
        assertStatus(updated, 200);
        assertEquals("INV_WAREHOUSE_UPDATED", updated.jsonPath().getString("code"));
        assertEquals(0, new BigDecimal("10.776889").compareTo(
            jsonDecimal(updated, "data", "latitude")));
        assertEquals("Quận 1, TP.HCM", updated.jsonPath().getString("data.address"));

        // PUT address-only on a warehouse that already has coordinates keeps the pair
        Response addressOnly = api(ALL).body(map("address", "Địa chỉ mới"))
            .put(WAREHOUSES + "/{id}", UUID.fromString(id));
        assertStatus(addressOnly, 200);
        assertEquals(0, new BigDecimal("10.776889").compareTo(
            jsonDecimal(addressOnly, "data", "latitude")));
        assertEquals("Địa chỉ mới", addressOnly.jsonPath().getString("data.address"));

        // PUT without location fields keeps the current location
        Response renameOnly = api(ALL).body(map("name", "Kho Đổi Tên"))
            .put(WAREHOUSES + "/{id}", UUID.fromString(id));
        assertStatus(renameOnly, 200);
        assertEquals("Kho Đổi Tên", renameOnly.jsonPath().getString("data.name"));
        assertEquals(0, new BigDecimal("10.776889").compareTo(
            jsonDecimal(renameOnly, "data", "latitude")));
        assertEquals("Địa chỉ mới", renameOnly.jsonPath().getString("data.address"));

        // PUT new pair with blank address clears the address but keeps coordinates
        Response clearAddress = api(ALL).body(map("latitude", new BigDecimal("21.0"),
            "longitude", new BigDecimal("105.0"), "address", "   "))
            .put(WAREHOUSES + "/{id}", UUID.fromString(id));
        assertStatus(clearAddress, 200);
        assertFalse(clearAddress.jsonPath().getMap("data").containsKey("address"));
        assertEquals(0, new BigDecimal("21.000000").compareTo(
            jsonDecimal(clearAddress, "data", "latitude")));

        // PUT clear_location=true clears everything
        Response cleared = api(ALL).body(map("clear_location", true))
            .put(WAREHOUSES + "/{id}", UUID.fromString(id));
        assertStatus(cleared, 200);
        Map<String, Object> clearedData = cleared.jsonPath().getMap("data");
        assertFalse(clearedData.containsKey("latitude"));
        assertFalse(clearedData.containsKey("longitude"));
        assertFalse(clearedData.containsKey("address"));
        Response afterClear = api(ALL).get(WAREHOUSES + "/{id}", UUID.fromString(id));
        assertFalse(afterClear.jsonPath().getMap("data").containsKey("address"));

        // Audit before/after includes location keys
        Response audit = api(ALL).queryParam("entity_type", "WAREHOUSE")
            .queryParam("entity_id", id).queryParam("size", 50).get("/api/v1/inventory/audit");
        assertStatus(audit, 200);
        List<Map<String, Object>> rows = audit.jsonPath().getList("data.items");
        boolean sawCreateLocation = false;
        boolean sawClear = false;
        for (Map<String, Object> row : rows) {
            Map<String, Object> after = (Map<String, Object>) row.get("after_data");
            assertNotNull(after, audit.asString());
            assertTrue(after.containsKey("latitude"), audit.asString());
            assertTrue(after.containsKey("longitude"), audit.asString());
            assertTrue(after.containsKey("address"), audit.asString());
            if ("CREATE".equals(row.get("action")) && "21.027764".equals(after.get("latitude"))) {
                sawCreateLocation = true;
            }
            if ("UPDATE".equals(row.get("action")) && after.get("latitude") == null
                && after.get("address") == null
                && ((Map<String, Object>) row.get("before_data")).get("latitude") != null) {
                sawClear = true;
            }
        }
        assertTrue(sawCreateLocation, audit.asString());
        assertTrue(sawClear, audit.asString());

        // PUT address-only on a warehouse without coordinates -> 400
        Response addressWithoutCoords = api(ALL).body(map("address", "Số 2"))
            .put(WAREHOUSES + "/{id}", UUID.fromString(noLocId));
        assertError(addressWithoutCoords, 400, "INV_COORDINATES_PAIR_REQUIRED");
        assertEquals("address", addressWithoutCoords.jsonPath().getString("errors[0].field"));
        assertEquals("latitude,longitude",
            addressWithoutCoords.jsonPath().getString("params.missing"));
    }

    @Test
    void warehouseLocationValidationMatrix() {
        Response missingLongitude = postWarehouse(map("code", "W-LOC-BAD1", "name", "Bad 1",
            "warehouse_type", "PHYSICAL", "bin_mode", "NONE", "latitude", new BigDecimal("10.5")));
        assertError(missingLongitude, 400, "INV_COORDINATES_PAIR_REQUIRED");
        assertEquals("longitude", missingLongitude.jsonPath().getString("errors[0].field"));
        assertEquals("longitude", missingLongitude.jsonPath().getString("params.missing"));

        Response missingLatitude = postWarehouse(map("code", "W-LOC-BAD2", "name", "Bad 2",
            "warehouse_type", "PHYSICAL", "bin_mode", "NONE", "longitude", new BigDecimal("105.5")));
        assertError(missingLatitude, 400, "INV_COORDINATES_PAIR_REQUIRED");
        assertEquals("latitude", missingLatitude.jsonPath().getString("errors[0].field"));
        assertEquals("latitude", missingLatitude.jsonPath().getString("params.missing"));

        Response addressOnly = postWarehouse(map("code", "W-LOC-BAD3", "name", "Bad 3",
            "warehouse_type", "PHYSICAL", "bin_mode", "NONE", "address", "Only address"));
        assertError(addressOnly, 400, "INV_COORDINATES_PAIR_REQUIRED");
        assertEquals("address", addressOnly.jsonPath().getString("errors[0].field"));
        assertEquals("latitude,longitude", addressOnly.jsonPath().getString("params.missing"));

        Response latOutOfRange = postWarehouse(map("code", "W-LOC-BAD4", "name", "Bad 4",
            "warehouse_type", "PHYSICAL", "bin_mode", "NONE",
            "latitude", new BigDecimal("90.000001"), "longitude", new BigDecimal("10")));
        assertError(latOutOfRange, 400, "INV_COORDINATES_OUT_OF_RANGE");
        assertEquals("latitude", latOutOfRange.jsonPath().getString("errors[0].field"));
        assertEquals(0, new BigDecimal("-90").compareTo(
            new BigDecimal(latOutOfRange.jsonPath().getString("params.min"))));
        assertEquals(0, new BigDecimal("90").compareTo(
            new BigDecimal(latOutOfRange.jsonPath().getString("params.max"))));
        assertNotNull(latOutOfRange.jsonPath().getString("params.value"));

        Response lngOutOfRange = postWarehouse(map("code", "W-LOC-BAD5", "name", "Bad 5",
            "warehouse_type", "PHYSICAL", "bin_mode", "NONE",
            "latitude", new BigDecimal("10"), "longitude", new BigDecimal("-180.000001")));
        assertError(lngOutOfRange, 400, "INV_COORDINATES_OUT_OF_RANGE");
        assertEquals("longitude", lngOutOfRange.jsonPath().getString("errors[0].field"));

        String longAddress = "A".repeat(513);
        Response addressTooLong = postWarehouse(map("code", "W-LOC-BAD6", "name", "Bad 6",
            "warehouse_type", "PHYSICAL", "bin_mode", "NONE",
            "latitude", new BigDecimal("10"), "longitude", new BigDecimal("10"),
            "address", longAddress));
        assertError(addressTooLong, 400, "INV_ADDRESS_TOO_LONG");
        assertEquals("address", addressTooLong.jsonPath().getString("errors[0].field"));
        assertEquals(512, addressTooLong.jsonPath().getInt("params.max"));

        // clear_location conflicts with coordinates/address
        UUID id = UUID.fromString(createdId(createWithLocation("W-LOC-EXIST7")));
        Response clearConflict = api(ALL).body(map("clear_location", true,
            "latitude", new BigDecimal("10"), "longitude", new BigDecimal("20")))
            .put(WAREHOUSES + "/{id}", id);
        assertError(clearConflict, 400, "INV_VALIDATION_REQUIRED");
        assertEquals("clear_location", clearConflict.jsonPath().getString("errors[0].field"));
        assertEquals("coordinates", clearConflict.jsonPath().getString("params.conflict"));

        Response clearAddressConflict = api(ALL).body(map("clear_location", true,
            "address", "x")).put(WAREHOUSES + "/{id}", id);
        assertError(clearAddressConflict, 400, "INV_VALIDATION_REQUIRED");

        // PUT single coordinate -> pair required
        Response putSingle = api(ALL).body(map("longitude", new BigDecimal("105.0")))
            .put(WAREHOUSES + "/{id}", id);
        assertError(putSingle, 400, "INV_COORDINATES_PAIR_REQUIRED");
        assertEquals("latitude", putSingle.jsonPath().getString("errors[0].field"));

        // Invalid payloads never created a warehouse
        assertEquals(0, api(ALL).queryParam("q", "w-loc-bad").get(WAREHOUSES)
            .jsonPath().getInt("data.total_items"));
    }

    private String createdId(Response response) {
        assertStatus(response, 201);
        return response.jsonPath().getString("data.id");
    }

    @Test
    void mapConfigPermissionsAndTenantIsolation() {
        Response config = api("inventory:warehouse:read").get(MAP_CONFIG);
        assertStatus(config, 200);
        assertEquals(Boolean.TRUE, config.jsonPath().getBoolean("success"));
        assertEquals("INV_MAP_CONFIG_SUCCESS", config.jsonPath().getString("code"));
        // BUG-784: default provider is Esri ArcGIS World Street Map ({z}/{y}/{x}) + Photon geocoder.
        assertEquals(
            "https://server.arcgisonline.com/ArcGIS/rest/services/World_Street_Map/MapServer/tile/{z}/{y}/{x}",
            config.jsonPath().getString("data.tile_url_template"));
        assertTrue(config.jsonPath().getString("data.tile_attribution").contains("Esri"));
        assertEquals("https://server.arcgisonline.com/ArcGIS/rest/services/World_Street_Map/MapServer",
            config.jsonPath().getString("data.tile_attribution_url"));
        assertEquals(19, config.jsonPath().getInt("data.max_zoom"));
        assertEquals("https://photon.komoot.io/api/",
            config.jsonPath().getString("data.geocoder_url"));
        assertEquals(Boolean.TRUE, config.jsonPath().getBoolean("data.geocoder_enabled"));

        assertError(api("inventory:stock:read").get(MAP_CONFIG), 403,
            "IAM_PERMISSION_DENIED_FUNCTIONAL");
        assertError(api("inventory:warehouse:read").body(map("code", "W-LOC-DENY", "name", "Deny",
            "warehouse_type", "PHYSICAL", "bin_mode", "NONE")).post(WAREHOUSES), 403,
            "IAM_PERMISSION_DENIED_FUNCTIONAL");

        // Tenant isolation: another tenant cannot read/update the location or use it in bulk.
        Response created = createWithLocation("W-LOC-TENANT");
        assertStatus(created, 201);
        UUID warehouseId = UUID.fromString(created.jsonPath().getString("data.id"));
        UUID otherTenant = UUID.randomUUID();
        assertError(api(otherTenant, actorId, ALL).get(WAREHOUSES + "/{id}", warehouseId),
            404, "INV_WAREHOUSE_NOT_FOUND");
        assertError(api(otherTenant, actorId, ALL).body(map("latitude", 1, "longitude", 2))
            .put(WAREHOUSES + "/{id}", warehouseId), 404, "INV_WAREHOUSE_NOT_FOUND");
        Response foreignBulk = api(otherTenant, actorId, "inventory:warehouse:manage")
            .body(map("idempotency_key", UUID.randomUUID().toString(),
                "zone", map("code", "Z-FOREIGN", "name", "Foreign"),
                "racks", List.of(map("code", "R-FOREIGN", "name", "Rack"))))
            .post(WAREHOUSES + "/{warehouseId}/locations/bulk", warehouseId);
        assertError(foreignBulk, 404, "INV_WAREHOUSE_NOT_FOUND");
    }
}
