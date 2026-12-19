package com.vn9melody.openerp.plugins.inventory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vn9melody.openerp.plugins.inventory.support.InventoryApiTestBase;
import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** F-01/F-02 + ADR-S13-005 D3: 15-permission matrix; legacy inventory:stock:write grants nothing. */
@QuarkusTest
@QuarkusTestResource(InventoryTestEnv.class)
class InventoryPermissionRework4Test extends InventoryApiTestBase {

    private static final String STOCK_WRITE = "inventory:stock:write";

    private Response send(RequestSpecification spec, String method, String path) {
        if ("GET".equals(method)) {
            return spec.get(path);
        }
        RequestSpecification prepared = spec.body("{}");
        return switch (method) {
            case "POST" -> prepared.post(path);
            case "PUT" -> prepared.put(path);
            case "PATCH" -> prepared.patch(path);
            default -> throw new IllegalArgumentException(method);
        };
    }

    @Test
    void unauthenticatedRequestsAreRejectedWith401() {
        Response unauth = io.restassured.RestAssured.given().get("/api/v1/inventory/workspace/overview");
        assertEquals(401, unauth.statusCode(), unauth.asString());
        Response noUser = io.restassured.RestAssured.given()
            .header("X-Test-Tenant-Id", UUID.randomUUID().toString())
            .get("/api/v1/inventory/stock-balances");
        assertEquals(401, noUser.statusCode(), noUser.asString());
    }

    @Test
    void legacyStockWritePermissionNeverGrantsAccessToAnyEndpoint() {
        UUID id = UUID.randomUUID();
        List<String[]> endpoints = List.of(
            new String[]{"GET", "/api/v1/inventory/workspace/overview"},
            new String[]{"GET", "/api/v1/inventory/workspace/branches"},
            new String[]{"GET", "/api/v1/inventory/scan?q=ABC"},
            new String[]{"GET", "/api/v1/inventory/warehouses"},
            new String[]{"GET", "/api/v1/inventory/warehouses/" + id + "/zones"},
            new String[]{"GET", "/api/v1/inventory/warehouses/" + id + "/racks"},
            new String[]{"GET", "/api/v1/inventory/warehouses/" + id + "/bins"},
            new String[]{"POST", "/api/v1/inventory/warehouses"},
            new String[]{"PATCH", "/api/v1/inventory/bins/" + id + "/default"},
            new String[]{"PATCH", "/api/v1/inventory/bins/" + id + "/freeze"},
            new String[]{"GET", "/api/v1/inventory/skus"},
            new String[]{"POST", "/api/v1/inventory/skus"},
            new String[]{"GET", "/api/v1/inventory/lots"},
            new String[]{"GET", "/api/v1/inventory/serials"},
            new String[]{"GET", "/api/v1/inventory/receipts"},
            new String[]{"POST", "/api/v1/inventory/receipts"},
            new String[]{"POST", "/api/v1/inventory/receipts/" + id + "/receive"},
            new String[]{"POST", "/api/v1/inventory/receipts/" + id + "/qc"},
            new String[]{"GET", "/api/v1/inventory/issues"},
            new String[]{"GET", "/api/v1/inventory/transfers"},
            new String[]{"GET", "/api/v1/inventory/transfers/" + id},
            new String[]{"GET", "/api/v1/inventory/transfers/" + id + "/lines"},
            new String[]{"GET", "/api/v1/inventory/transfers/" + id + "/discrepancies"},
            new String[]{"POST", "/api/v1/inventory/transfers/" + id + "/resolve-discrepancy"},
            new String[]{"POST", "/api/v1/inventory/transfers/" + id + "/dispatch"},
            new String[]{"GET", "/api/v1/inventory/stocktakes"},
            new String[]{"POST", "/api/v1/inventory/stocktakes"},
            new String[]{"POST", "/api/v1/inventory/stocktakes/" + id + "/start"},
            new String[]{"GET", "/api/v1/inventory/stocktakes/" + id + "/lines"},
            new String[]{"POST", "/api/v1/inventory/stocktakes/" + id + "/counts"},
            new String[]{"POST", "/api/v1/inventory/stocktakes/" + id + "/review"},
            new String[]{"POST", "/api/v1/inventory/stocktakes/" + id + "/approve"},
            new String[]{"GET", "/api/v1/inventory/stock-balances"},
            new String[]{"GET", "/api/v1/inventory/stock-card"},
            new String[]{"GET", "/api/v1/inventory/reports/xnt"},
            new String[]{"GET", "/api/v1/inventory/reports/xnt/export"},
            new String[]{"GET", "/api/v1/inventory/reports/aging"},
            new String[]{"GET", "/api/v1/inventory/audit"},
            new String[]{"GET", "/api/v1/inventory/audit/VOUCHER/" + id},
            new String[]{"GET", "/api/v1/inventory/config"},
            new String[]{"PUT", "/api/v1/inventory/config"},
            new String[]{"GET", "/api/v1/inventory/period-locks"},
            new String[]{"POST", "/api/v1/inventory/period-locks"},
            new String[]{"POST", "/api/v1/inventory/period-locks/" + id + "/unlock"},
            new String[]{"POST", "/api/v1/inventory/vouchers/" + id + "/reverse"},
            new String[]{"GET", "/api/v1/inventory/plugin-manifest"},
            new String[]{"GET", "/api/v1/inventory/reservations"},
            new String[]{"POST", "/api/v1/inventory/reservations"});
        for (String[] endpoint : endpoints) {
            if ("/api/v1/inventory/reports/xnt/export".equals(endpoint[1])) {
                // The CSV endpoint negotiates text/csv; send no JSON Accept header so the
                // permission filter (not content negotiation) answers.
                Response export = io.restassured.RestAssured.given()
                    .header("X-Test-Tenant-Id", tenantId.toString())
                    .header("X-Test-User-Id", actorId.toString())
                    .header("X-Test-Permissions", STOCK_WRITE)
                    .get(endpoint[1]);
                assertEquals(403, export.statusCode(),
                    "GET /reports/xnt/export must not be granted by stock:write: " + export.asString());
                assertEquals("IAM_PERMISSION_DENIED_FUNCTIONAL", export.jsonPath().getString("code"),
                    export.asString());
                continue;
            }
            Response response = send(api(STOCK_WRITE), endpoint[0], endpoint[1]);
            assertEquals(403, response.statusCode(),
                endpoint[0] + " " + endpoint[1] + " must not be granted by stock:write: " + response.asString());
            assertEquals("IAM_PERMISSION_DENIED_FUNCTIONAL", response.jsonPath().getString("code"),
                response.asString());
        }
    }

    @Test
    void legacyStockWriteDoesNotAppearInEffectiveOverviewPermissions() {
        Response response = api("inventory:stock:read", "inventory:warehouse:read", STOCK_WRITE,
            "inventory:not-a-real:perm", "core:module:read")
            .get("/api/v1/inventory/workspace/overview");
        assertStatus(response, 200);
        List<String> permissions = response.jsonPath().getList("data.permissions", String.class);
        assertEquals(List.of("inventory:warehouse:read", "inventory:stock:read"), permissions);
        assertFalse(permissions.contains(STOCK_WRITE));
        assertFalse(permissions.contains("inventory:not-a-real:perm"));
        assertFalse(permissions.contains("core:module:read"));
    }

    @Test
    void endpointPermissionsMatchTheEffectiveMatrix() {
        UUID id = UUID.randomUUID();

        // review is stocktake:manage, NOT voucher:approve
        Response reviewWithApprove = api("inventory:voucher:approve")
            .post("/api/v1/inventory/stocktakes/{id}/review", id);
        assertEquals(403, reviewWithApprove.statusCode(), reviewWithApprove.asString());
        Response reviewWithManage = api("inventory:stocktake:manage")
            .post("/api/v1/inventory/stocktakes/{id}/review", id);
        assertNotEquals(403, reviewWithManage.statusCode(), reviewWithManage.asString());
        assertEquals(404, reviewWithManage.statusCode(), reviewWithManage.asString());

        // approve is voucher:approve, NOT stocktake:manage
        Response approveWithManage = api("inventory:stocktake:manage")
            .post("/api/v1/inventory/stocktakes/{id}/approve", id);
        assertEquals(403, approveWithManage.statusCode(), approveWithManage.asString());
        Response approveWithApprove = api("inventory:voucher:approve")
            .post("/api/v1/inventory/stocktakes/{id}/approve", id);
        assertEquals(404, approveWithApprove.statusCode(), approveWithApprove.asString());

        // PATCH /bins/{id}/default is warehouse:manage
        Response defaultWithRead = api("inventory:warehouse:read")
            .patch("/api/v1/inventory/bins/{id}/default", id);
        assertEquals(403, defaultWithRead.statusCode(), defaultWithRead.asString());
        Response defaultWithManage = api("inventory:warehouse:manage")
            .patch("/api/v1/inventory/bins/{id}/default", id);
        assertEquals(404, defaultWithManage.statusCode(), defaultWithManage.asString());

        // GET /config and GET /period-locks keep manage permissions (F-02)
        assertEquals(403, api("inventory:stock:read").get("/api/v1/inventory/config").statusCode());
        assertEquals(403, api("inventory:period:manage").get("/api/v1/inventory/config").statusCode());
        Response config = api("inventory:config:manage").get("/api/v1/inventory/config");
        assertStatus(config, 200);
        assertEquals(403, api("inventory:config:manage").get("/api/v1/inventory/period-locks").statusCode());
        Response periods = api("inventory:period:manage").get("/api/v1/inventory/period-locks");
        assertStatus(periods, 200);

        // audit read is audit:read
        assertEquals(403, api("inventory:stock:read").get("/api/v1/inventory/audit").statusCode());
        assertStatus(api("inventory:audit:read").get("/api/v1/inventory/audit"), 200);

        // transfer detail endpoints are voucher:read
        assertEquals(403, api("inventory:stock:read")
            .get("/api/v1/inventory/transfers/{id}", id).statusCode());
        assertEquals(404, api("inventory:voucher:read")
            .get("/api/v1/inventory/transfers/{id}", id).statusCode());
        assertEquals(404, api("inventory:voucher:read")
            .get("/api/v1/inventory/transfers/{id}/lines", id).statusCode());
        assertEquals(404, api("inventory:voucher:read")
            .get("/api/v1/inventory/transfers/{id}/discrepancies", id).statusCode());

        // reverse/resolve are voucher:approve
        assertEquals(403, api("inventory:voucher:post").body(map()).post(
            "/api/v1/inventory/transfers/{id}/resolve-discrepancy", id).statusCode());
        assertEquals(404, api("inventory:voucher:approve").body(map()).post(
            "/api/v1/inventory/transfers/{id}/resolve-discrepancy", id).statusCode());
        assertEquals(403, api("inventory:voucher:post").body(map()).post(
            "/api/v1/inventory/vouchers/{id}/reverse", id).statusCode());
        assertEquals(404, api("inventory:voucher:approve").body(map("reason", "x")).post(
            "/api/v1/inventory/vouchers/{id}/reverse", id).statusCode());

        // branches keep warehouse:read
        assertEquals(403, api("inventory:stock:read")
            .get("/api/v1/inventory/workspace/branches").statusCode());
        Response branches = api("inventory:warehouse:read")
            .get("/api/v1/inventory/workspace/branches");
        assertStatus(branches, 200);
        assertTrue(branches.jsonPath().getBoolean("data.available"));
        assertTrue(branches.jsonPath().getList("data.items").isEmpty());

        // scan is stock:read
        assertEquals(403, api("inventory:warehouse:read")
            .get("/api/v1/inventory/scan?q=ABC").statusCode());
        assertNotEquals(403, api("inventory:stock:read")
            .get("/api/v1/inventory/scan?q=ABC").statusCode());
    }
}
