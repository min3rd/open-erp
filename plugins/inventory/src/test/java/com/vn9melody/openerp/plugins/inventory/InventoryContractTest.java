package com.vn9melody.openerp.plugins.inventory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vn9melody.openerp.plugins.inventory.api.InventoryResponseKey;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

/** Static contract guard: 4-template keys, enum↔Json 1-1, i18n parity, zero emoji. */
class InventoryContractTest {

    @Test
    void responseKeyEnumAndJsonConstantsAreOneToOne() throws Exception {
        Set<String> enumKeys = java.util.Arrays.stream(InventoryResponseKey.values())
            .map(InventoryResponseKey::getKey).collect(Collectors.toSet());
        Set<String> jsonKeys = java.util.Arrays.stream(InventoryResponseKey.Json.class.getFields())
            .map(f -> {
                try {
                    return (String) f.get(null);
                } catch (IllegalAccessException e) {
                    throw new IllegalStateException(e);
                }
            }).collect(Collectors.toSet());
        assertEquals(enumKeys, jsonKeys);
    }

    @Test
    void i18nFilesHaveParityAndNoEmoji() throws Exception {
        ObjectMapper mapper = new ObjectMapper();
        Map<String, Object> vi = read("vi.json");
        Map<String, Object> en = read("en.json");
        assertEquals(vi.keySet(), en.keySet(), "vi/en must contain identical keys");
        assertTrue(vi.size() >= 100, "error + enum keys must be present");
        for (Map.Entry<String, Object> e : vi.entrySet()) {
            assertNoEmoji(e.getKey());
            assertNoEmoji(String.valueOf(e.getValue()));
        }
        for (String key : Set.of(
            "inventory.error.ERR_INSUFFICIENT_AVAILABLE_STOCK",
            "inventory.error.ERR_PERIOD_CLOSED",
            "inventory.error.SOD_VIOLATION",
            "inventory.error.ERR_NEGATIVE_STOCK_BLOCKED")) {
            assertTrue(vi.containsKey(key), "missing error key: " + key);
        }
        assertTrue(mapper.writeValueAsString(vi).length() > 0);
    }

    @Test
    void manifestDeclaresAll25EntitiesAndTwoScreens() throws Exception {
        ObjectMapper mapper = new ObjectMapper();
        try (InputStream in = java.nio.file.Files.newInputStream(
                java.nio.file.Path.of("plugin.json"))) {
            Map<String, Object> manifest = mapper.readValue(in, Map.class);
            assertEquals("2.2", manifest.get("schema_version"));
            Map<String, Object> db = (Map<String, Object>) manifest.get("database");
            assertEquals("DIRECT", db.get("access"));
            assertEquals("TENANT_PLUGIN", db.get("schema"));
            assertEquals(25, ((java.util.List<?>) manifest.get("entities")).size());
            Map<String, Object> ui = (Map<String, Object>) manifest.get("ui_manifest");
            assertEquals(2, ((java.util.List<?>) ui.get("screens")).size());
            assertEquals(7, ((java.util.List<?>) manifest.get("migrations")).size());
        }
    }

    private static Map<String, Object> read(String name) throws Exception {
        // Surefire's working directory differs between the module and reactor runs.
        java.nio.file.Path dir = java.nio.file.Path.of("").toAbsolutePath();
        java.nio.file.Path path = null;
        for (int up = 0; up < 4 && path == null; up++) {
            java.nio.file.Path candidate = dir.resolve("src/main/resources/META-INF/resources/i18n").resolve(name);
            if (java.nio.file.Files.exists(candidate)) {
                path = candidate;
            } else {
                dir = dir.getParent();
            }
        }
        java.nio.file.Path pluginDir = java.nio.file.Path.of("").toAbsolutePath();
        if (path == null) {
            for (int up = 0; up < 4 && path == null; up++) {
                java.nio.file.Path candidate = pluginDir.resolve("plugins/inventory/src/main/resources/META-INF/resources/i18n").resolve(name);
                if (java.nio.file.Files.exists(candidate)) {
                    path = candidate;
                } else {
                    pluginDir = pluginDir.getParent();
                }
            }
        }
        if (path == null) {
            throw new IllegalStateException("i18n file not found: " + name);
        }
        return new ObjectMapper().readValue(java.nio.file.Files.readString(path, StandardCharsets.UTF_8), Map.class);
    }

    private static void assertNoEmoji(String value) {
        for (int i = 0; i < value.length(); ) {
            int cp = value.codePointAt(i);
            assertFalse(cp >= 0x1F000 && cp <= 0x1FAFF, "emoji found in i18n: " + value);
            i += Character.charCount(cp);
        }
    }
}
