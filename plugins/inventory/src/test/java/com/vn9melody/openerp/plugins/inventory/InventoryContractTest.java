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
        for (String code : java.util.List.of(
            "INV_BIN_FROZEN", "INV_BIN_REQUIRED", "INV_BIN_WAREHOUSE_MISMATCH",
            "INV_ZONE_WAREHOUSE_MISMATCH", "INV_RACK_WAREHOUSE_MISMATCH", "INV_RACK_ZONE_MISMATCH",
            "INV_BRANCH_NOT_FOUND", "INV_DISCREPANCY_REASON_REQUIRED", "INV_PARTIAL_ACTION_REQUIRED",
            "INV_EXPORT_FORMAT_UNSUPPORTED")) {
            String key = "inventory.error." + code;
            assertTrue(vi.containsKey(key), "missing vi error key: " + key);
            assertTrue(en.containsKey(key), "missing en error key: " + key);
            assertTrue(String.valueOf(vi.get(key)).length() > 0);
            assertTrue(String.valueOf(en.get(key)).length() > 0);
        }
        assertTrue(mapper.writeValueAsString(vi).length() > 0);
    }

    @Test
    void effectivePermissionsMatrixNeverUsesStockWrite() throws Exception {
        java.nio.file.Path sourceRoot = locateMainJava();
        java.util.Set<String> effective = new java.util.LinkedHashSet<>(
            com.vn9melody.openerp.plugins.inventory.service.InventoryWorkspaceService.EFFECTIVE_PERMISSIONS);
        assertEquals(15, effective.size());
        assertFalse(effective.contains("inventory:stock:write"));
        java.util.regex.Pattern require = java.util.regex.Pattern.compile(
            "@RequirePermission\\(\"([^\"]+)\"\\)");
        java.util.Set<String> used = new java.util.TreeSet<>();
        java.util.List<String> violations = new java.util.ArrayList<>();
        try (java.util.stream.Stream<java.nio.file.Path> files = java.nio.file.Files.walk(sourceRoot)) {
            for (java.nio.file.Path file : files.filter(p -> p.toString().endsWith(".java")).toList()) {
                String text = java.nio.file.Files.readString(file, StandardCharsets.UTF_8);
                if (text.contains("inventory:stock:write")) {
                    violations.add("stock:write literal in " + file.getFileName());
                }
                java.util.regex.Matcher matcher = require.matcher(text);
                while (matcher.find()) {
                    used.add(matcher.group(1));
                }
            }
        }
        assertTrue(violations.isEmpty(), violations.toString());
        assertTrue(effective.containsAll(used), "unexpected permission annotations: " + used);
    }

    private static java.nio.file.Path locateMainJava() {
        java.nio.file.Path dir = java.nio.file.Path.of("").toAbsolutePath();
        for (int up = 0; up < 5 && dir != null; up++) {
            java.nio.file.Path candidate = dir.resolve("src/main/java");
            if (java.nio.file.Files.isDirectory(candidate)) {
                return candidate;
            }
            java.nio.file.Path nested = dir.resolve("plugins/inventory/src/main/java");
            if (java.nio.file.Files.isDirectory(nested)) {
                return nested;
            }
            dir = dir.getParent();
        }
        throw new IllegalStateException("inventory src/main/java not found");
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
