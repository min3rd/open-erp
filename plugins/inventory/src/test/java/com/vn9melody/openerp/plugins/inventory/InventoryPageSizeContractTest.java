package com.vn9melody.openerp.plugins.inventory;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.vn9melody.openerp.plugins.inventory.support.InventoryApiTestBase;
import com.vn9melody.openerp.plugins.inventory.support.TestDb;
import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.response.Response;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Rework 5 / REFACTOR-31 contract — backend keeps DEFAULT_PAGE_SIZE=20 and
 * MAX_PAGE_SIZE=200; explicit size=100 is honoured with >100 rows.
 */
@QuarkusTest
@QuarkusTestResource(InventoryTestEnv.class)
class InventoryPageSizeContractTest extends InventoryApiTestBase {

    @Test
    void default20Explicit100AndClamp200WithMoreThan100Rows() {
        List<Object[]> rows = new ArrayList<>();
        for (int i = 0; i < 105; i++) {
            rows.add(new Object[]{tenantId, String.format("PAGE-W-%03d", i),
                "Warehouse page " + i});
        }
        TestDb.executeBatch("INSERT INTO warehouses (tenant_id, code, name) VALUES (?, ?, ?)", rows);

        Response defaultPage = api(ALL).get("/api/v1/inventory/warehouses");
        assertStatus(defaultPage, 200);
        assertEquals(20, defaultPage.jsonPath().getInt("data.size"));
        assertEquals(0, defaultPage.jsonPath().getInt("data.page"));
        assertEquals(105, defaultPage.jsonPath().getInt("data.total_items"));
        assertEquals(6, defaultPage.jsonPath().getInt("data.total_pages"));
        assertEquals(20, defaultPage.jsonPath().getList("data.items").size());

        Response explicit100 = api(ALL).queryParam("size", 100)
            .get("/api/v1/inventory/warehouses");
        assertStatus(explicit100, 200);
        assertEquals(100, explicit100.jsonPath().getInt("data.size"));
        assertEquals(105, explicit100.jsonPath().getInt("data.total_items"));
        assertEquals(2, explicit100.jsonPath().getInt("data.total_pages"));
        assertEquals(100, explicit100.jsonPath().getList("data.items").size());

        Response secondPage = api(ALL).queryParam("page", 1).queryParam("size", 100)
            .get("/api/v1/inventory/warehouses");
        assertStatus(secondPage, 200);
        assertEquals(1, secondPage.jsonPath().getInt("data.page"));
        assertEquals(5, secondPage.jsonPath().getList("data.items").size());

        Response clamped = api(ALL).queryParam("size", 500)
            .get("/api/v1/inventory/warehouses");
        assertStatus(clamped, 200);
        assertEquals(200, clamped.jsonPath().getInt("data.size"));
        assertEquals(105, clamped.jsonPath().getList("data.items").size());
        assertEquals(1, clamped.jsonPath().getInt("data.total_pages"));
    }
}
