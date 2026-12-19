package com.vn9melody.openerp.plugins.inventory;

import static io.restassured.RestAssured.given;
import static org.junit.jupiter.api.Assertions.assertEquals;

import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.response.Response;
import java.util.UUID;
import org.junit.jupiter.api.Test;

@QuarkusTest
@QuarkusTestResource(InventoryTestEnv.class)
class InventoryHarnessSmokeTest {

    @Test
    void overviewRequiresAuthAndWorksWithTenantContext() {
        Response unauth = given().get("/api/v1/inventory/workspace/overview");
        assertEquals(401, unauth.statusCode(), unauth.asString());

        UUID tenant = UUID.randomUUID();
        UUID user = UUID.randomUUID();
        Response ok = given()
            .header("X-Test-Tenant-Id", tenant.toString())
            .header("X-Test-User-Id", user.toString())
            .header("X-Test-Permissions",
                "inventory:stock:read,inventory:warehouse:read,inventory:audit:read,inventory:config:manage")
            .get("/api/v1/inventory/workspace/overview");
        assertEquals(200, ok.statusCode(), ok.asString());
        assertEquals("INV_WORKSPACE_OVERVIEW_SUCCESS", ok.jsonPath().getString("code"));
        assertEquals(false, ok.jsonPath().getBoolean("data.policy.configured"));
        assertEquals(7, ok.jsonPath().getInt("data.policy.near_expiry_days"));
    }
}
