package com.vn9melody.openerp.plugins.inventory.support;

import io.quarkus.test.junit.QuarkusTestProfile;
import java.util.Map;

/** Rework 5 / DES-API-S13-004 §10 — override map-config properties to prove they are config-driven. */
public class MapConfigOverrideProfile implements QuarkusTestProfile {
    @Override
    public Map<String, String> getConfigOverrides() {
        return Map.of(
            "openerp.inventory.map.tile-url-template", "https://tiles.example.test/{z}/{x}/{y}.png",
            "openerp.inventory.map.tile-attribution", "Custom tile attribution",
            "openerp.inventory.map.tile-attribution-url", "https://tiles.example.test/copyright",
            "openerp.inventory.map.max-zoom", "17",
            "openerp.inventory.map.geocoder-enabled", "false",
            "openerp.inventory.map.geocoder-url", "https://geo.example.test/search");
    }
}
