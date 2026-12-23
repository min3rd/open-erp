package com.vn9melody.openerp.plugins.inventory.support;

import static io.restassured.RestAssured.given;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.vn9melody.openerp.plugins.inventory.service.InventoryWorkspaceService;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;

/**
 * Shared RestAssured helpers for real-HTTP inventory tests. Each test runs in a
 * fresh random tenant; requests carry emulated gateway headers that
 * {@link TestTenantContextFilter} maps into the SDK request-scoped TenantContext.
 */
public abstract class InventoryApiTestBase {

    protected static final String[] ALL = InventoryWorkspaceService.EFFECTIVE_PERMISSIONS
        .toArray(String[]::new);

    protected UUID tenantId;
    protected UUID actorId;
    protected UUID otherActorId;

    @BeforeEach
    void resetTestContext() {
        tenantId = UUID.randomUUID();
        actorId = UUID.randomUUID();
        otherActorId = UUID.randomUUID();
        TestDirectoryStub.reset();
    }

    // ------------------------------------------------------------------
    // Request / response helpers
    // ------------------------------------------------------------------

    protected RequestSpecification api(String... permissions) {
        return api(tenantId, actorId, permissions);
    }

    protected RequestSpecification api(UUID tenant, UUID actor, String... permissions) {
        RequestSpecification spec = given()
            .contentType("application/json")
            .accept("application/json")
            .header(TestTenantContextFilter.TENANT_HEADER, tenant.toString())
            .header(TestTenantContextFilter.USER_HEADER, actor.toString());
        if (permissions != null && permissions.length > 0) {
            spec.header(TestTenantContextFilter.PERMISSIONS_HEADER, String.join(",", permissions));
        }
        return spec;
    }

    protected RequestSpecification asActor(UUID actor, String... permissions) {
        return api(tenantId, actor, permissions);
    }

    protected RequestSpecification scopedToBranch(UUID branchId, String... permissions) {
        return api(permissions).header(TestTenantContextFilter.BRANCHES_HEADER, branchId.toString());
    }

    protected static Map<String, Object> map(Object... kv) {
        Map<String, Object> out = new LinkedHashMap<>();
        for (int i = 0; i + 1 < kv.length; i += 2) {
            if (kv[i + 1] != null) {
                out.put(String.valueOf(kv[i]), kv[i + 1]);
            }
        }
        return out;
    }

    protected static Response assertStatus(Response response, int expected) {
        assertEquals(expected, response.statusCode(), response.asString());
        return response;
    }

    protected static Response assertError(Response response, int status, String code) {
        assertStatus(response, status);
        assertEquals(Boolean.FALSE, response.jsonPath().getBoolean("success"), response.asString());
        assertEquals(code, response.jsonPath().getString("code"), response.asString());
        return response;
    }

    protected static String idOf(Response response, int expectedStatus) {
        assertStatus(response, expectedStatus);
        return response.jsonPath().getString("data.id");
    }

    // ------------------------------------------------------------------
    // Seed helpers (real HTTP API, real PostgreSQL + Redis)
    // ------------------------------------------------------------------

    protected UUID createWarehouse(String code) {
        return createWarehouse(code, "NONE", "PHYSICAL", null, false);
    }

    protected UUID createWarehouse(String code, String binMode, String warehouseType,
                                   UUID branchId, boolean requireQc) {
        Response response = api(ALL).body(map(
            "code", code,
            "name", "Warehouse " + code,
            "name_en", "Warehouse EN " + code,
            "branch_id", branchId,
            "warehouse_type", warehouseType,
            "bin_mode", binMode,
            "allow_negative_stock", false,
            "require_qc", requireQc,
            "form_version", "v1"))
            .post("/api/v1/inventory/warehouses");
        return UUID.fromString(idOf(response, 201));
    }

    protected UUID createZone(UUID warehouseId, String code) {
        Response response = api(ALL)
            .queryParam("code", code)
            .queryParam("name", "Zone " + code)
            .queryParam("sort_order", 0)
            .post("/api/v1/inventory/warehouses/{id}/zones", warehouseId);
        return UUID.fromString(idOf(response, 201));
    }

    protected UUID createRack(UUID zoneId, String code) {
        Response response = api(ALL).body(map("code", code, "name", "Rack " + code, "sort_order", 0))
            .post("/api/v1/inventory/zones/{id}/racks", zoneId);
        return UUID.fromString(idOf(response, 201));
    }

    protected UUID createBin(UUID warehouseId, UUID zoneId, UUID rackId, String code) {
        Response response = api(ALL).body(map(
            "zone_id", zoneId, "rack_id", rackId, "code", code, "name", "Bin " + code))
            .post("/api/v1/inventory/warehouses/{id}/bins", warehouseId);
        return UUID.fromString(idOf(response, 201));
    }

    protected Response freezeBin(UUID binId, boolean frozen, String reason) {
        return api(ALL).body(map("frozen", frozen, "reason", reason))
            .patch("/api/v1/inventory/bins/{id}/freeze", binId);
    }

    protected Response setDefaultBin(UUID binId) {
        return api(ALL).patch("/api/v1/inventory/bins/{id}/default", binId);
    }

    protected Map<String, Object> skuBody(String code, String barcode, String name,
                                         String trackingMode, UUID categoryId) {
        return map(
            "sku_code", code,
            "barcode", barcode,
            "name", name,
            "name_en", name + " EN",
            "category_id", categoryId,
            "tracking_mode", trackingMode,
            "form_version", "v1",
            "uoms", List.of(map(
                "uom_code", "EA",
                "conversion_factor", BigDecimal.ONE,
                "is_base", true)));
    }

    protected SkuRef createSku(String code, String barcode, String name, String trackingMode,
                               UUID categoryId) {
        Response response = api(ALL).body(skuBody(code, barcode, name, trackingMode, categoryId))
            .post("/api/v1/inventory/skus");
        UUID id = UUID.fromString(idOf(response, 201));
        UUID baseUom = UUID.fromString(response.jsonPath().getString("data.base_uom_id"));
        return new SkuRef(id, baseUom, code, name);
    }

    /** Creates a SKU with an explicit UoM table (e.g. base EA + BOX factor 12). */
    protected SkuRef createSkuWithUoms(String code, String name, String trackingMode,
                                       List<Map<String, Object>> uoms) {
        Response response = api(ALL).body(map(
            "sku_code", code,
            "name", name,
            "name_en", name + " EN",
            "tracking_mode", trackingMode,
            "form_version", "v1",
            "uoms", uoms))
            .post("/api/v1/inventory/skus");
        UUID id = UUID.fromString(idOf(response, 201));
        UUID baseUom = UUID.fromString(response.jsonPath().getString("data.base_uom_id"));
        return new SkuRef(id, baseUom, code, name);
    }

    protected UUID createDraftReceipt(UUID warehouseId, String voucherType,
                                      List<Map<String, Object>> lines) {
        Response response = api(ALL).body(map(
            "voucher_type", voucherType,
            "warehouse_id", warehouseId,
            "lines", lines,
            "form_version", "v1"))
            .post("/api/v1/inventory/receipts");
        return UUID.fromString(idOf(response, 201));
    }

    protected List<UUID> lineIds(String path) {
        Response response = api(ALL).get(path);
        assertStatus(response, 200);
        List<String> raw = response.jsonPath().getList("data.items.id", String.class);
        List<UUID> out = new ArrayList<>();
        for (String id : raw) {
            out.add(UUID.fromString(id));
        }
        return out;
    }

    protected Response submitReceipt(UUID receiptId) {
        return api(ALL).post("/api/v1/inventory/receipts/{id}/submit", receiptId);
    }

    protected Response receiveReceipt(UUID receiptId, List<Map<String, Object>> lines,
                                      String partialAction) {
        return api(ALL).body(map(
            "lines", lines,
            "partial_action", partialAction,
            "idempotency_key", "legacy-ignored-key"))
            .post("/api/v1/inventory/receipts/{id}/receive", receiptId);
    }

    /** Creates, submits and fully receives a PURCHASE_IN receipt; returns receipt id + line id. */
    protected ReceiptFlow receiveStock(UUID warehouseId, SkuRef sku, BigDecimal qty,
                                       BigDecimal unitCost, UUID binId, String lotNo,
                                       LocalDate expiryDate) {
        UUID receiptId = createDraftReceipt(warehouseId, "PURCHASE_IN", List.of(map(
            "sku_id", sku.id(),
            "expected_qty", qty,
            "unit_cost", unitCost == null ? new BigDecimal("10") : unitCost,
            "lot_no", lotNo,
            "expiry_date", expiryDate == null ? null : expiryDate.toString())));
        assertStatus(submitReceipt(receiptId), 200);
        List<UUID> lineIds = lineIds("/api/v1/inventory/receipts/" + receiptId + "/lines");
        assertEquals(1, lineIds.size());
        UUID lineId = lineIds.get(0);
        Response response = receiveReceipt(receiptId, List.of(map(
            "line_id", lineId,
            "actual_qty", qty,
            "lot_no", lotNo,
            "expiry_date", expiryDate == null ? null : expiryDate.toString(),
            "bin_id", binId)), null);
        assertStatus(response, 200);
        return new ReceiptFlow(receiptId, lineId, response);
    }

    protected record SkuRef(UUID id, UUID baseUomId, String code, String name) {}

    protected record ReceiptFlow(UUID receiptId, UUID lineId, Response response) {}
}
