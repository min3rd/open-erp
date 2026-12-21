package com.vn9melody.openerp.plugins.inventory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import com.vn9melody.openerp.plugins.inventory.support.InventoryApiTestBase;
import com.vn9melody.openerp.plugins.inventory.support.MapConfigOverrideProfile;
import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.TestProfile;
import io.restassured.response.Response;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Rework 5 / DES-API-S13-004 §3 — map-config values come from config (env/profile override). */
@QuarkusTest
@TestProfile(MapConfigOverrideProfile.class)
@QuarkusTestResource(InventoryTestEnv.class)
class InventoryMapConfigOverrideTest extends InventoryApiTestBase {

    @Test
    void mapConfigReflectsOverriddenProperties() {
        Response config = api("inventory:warehouse:read")
            .get("/api/v1/inventory/workspace/map-config");
        assertStatus(config, 200);
        assertEquals("INV_MAP_CONFIG_SUCCESS", config.jsonPath().getString("code"));
        assertEquals("https://tiles.example.test/{z}/{x}/{y}.png",
            config.jsonPath().getString("data.tile_url_template"));
        assertEquals("Custom tile attribution",
            config.jsonPath().getString("data.tile_attribution"));
        assertEquals("https://tiles.example.test/copyright",
            config.jsonPath().getString("data.tile_attribution_url"));
        assertEquals(17, config.jsonPath().getInt("data.max_zoom"));
        assertEquals(Boolean.FALSE, config.jsonPath().getBoolean("data.geocoder_enabled"));
        Map<String, Object> data = config.jsonPath().getMap("data");
        assertFalse(data.containsKey("geocoder_url"),
            "disabled geocoder omits geocoder_url: " + config.asString());
    }
}
