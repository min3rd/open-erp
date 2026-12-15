package com.vn9melody.openerp.plugins.catalog;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.vn9melody.openerp.plugins.catalog.service.CrossPluginEntityWriteService;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.Set;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Validates the catalog manifest 2.2 (typed entities, no string descriptors),
 * the compiled cross-plugin write allowlist and the inbox migration checksum.
 */
class CatalogCrossPluginManifestTest {

    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    void manifest22DeclaresTypedEntitiesWithoutStringDescriptors() throws Exception {
        JsonNode manifest = manifest();
        assertEquals("2.2", manifest.path("schema_version").asText());
        assertTrue(manifest.path("queries").isMissingNode() || manifest.path("queries").isEmpty(),
                "manifest 2.2 must not carry string query descriptors");
        assertNotNull(entity(manifest, "CatalogType"));
        assertNotNull(entity(manifest, "CatalogItem"));
        Set<String> typeFields = fields(entity(manifest, "CatalogType"));
        assertTrue(typeFields.contains("id"));
        assertTrue(typeFields.contains("code"));
        assertTrue(typeFields.contains("tenant_id"));
        // No table/column string declarations remain on entities.
        for (JsonNode node : manifest.path("entities")) {
            assertTrue(node.path("table").isMissingNode(), "no string table declaration");
            assertTrue(node.path("columns").isMissingNode(), "no string column declaration");
        }
    }

    @Test
    void manifestCrossPluginWritesMatchCompiledAllowlist() throws Exception {
        JsonNode manifest = manifest();
        JsonNode entry = null;
        for (JsonNode candidate : manifest.path("cross_plugin_writes")) {
            if ("form".equals(candidate.path("producer").asText())
                    && "CatalogItem".equals(candidate.path("entity").asText())) {
                entry = candidate;
            }
        }
        assertNotNull(entry, "catalog manifest must grant the form producer");
        assertEquals("1.0", entry.path("version").asText());
        Set<String> declared = new HashSet<>();
        entry.path("fields").forEach(field -> declared.add(field.asText()));
        assertEquals(CrossPluginEntityWriteService.allowedFields("form", "CatalogItem"), declared,
                "compiled allowlist must match plugin.json exactly");
    }

    @Test
    void catalogSyncInboxMigrationIsDeclared() throws Exception {
        JsonNode manifest = manifest();
        assertNotNull(migration(manifest, "V1.2.0__catalog_sync_inbox.sql"));
        assertEquals(checksum(Path.of("migrations", "V1.2.0__catalog_sync_inbox.sql")),
                migration(manifest, "V1.2.0__catalog_sync_inbox.sql").path("checksum").asText());
    }

    private JsonNode manifest() throws Exception {
        Path path = Path.of("plugin.json");
        if (!Files.exists(path)) {
            path = Path.of("plugins", "catalog", "plugin.json");
        }
        return mapper.readTree(Files.readString(path, StandardCharsets.UTF_8));
    }

    private static JsonNode entity(JsonNode manifest, String name) {
        for (JsonNode entity : manifest.path("entities")) {
            if (name.equals(entity.path("name").asText())) {
                return entity;
            }
        }
        return null;
    }

    private static JsonNode query(JsonNode manifest, String id) {
        for (JsonNode node : manifest.path("queries")) {
            if (id.equals(node.path("id").asText())) {
                return node;
            }
        }
        return null;
    }

    private static JsonNode migration(JsonNode manifest, String file) {
        for (JsonNode migration : manifest.path("migrations")) {
            if (file.equals(migration.path("file").asText())) {
                return migration;
            }
        }
        return null;
    }

    private static Set<String> fields(JsonNode entity) {
        Set<String> fields = new HashSet<>();
        fields.add("id");
        fields.add("created_at");
        entity.path("public_fields").forEach(field -> fields.add(field.asText()));
        entity.path("fields").forEach(field -> fields.add(field.path("name").asText()));
        return fields;
    }

    private static String checksum(Path path) throws Exception {
        if (!Files.exists(path)) {
            path = Path.of("plugins", "catalog").resolve(path);
        }
        String text = Files.readString(path, StandardCharsets.UTF_8).replace("\r\n", "\n");
        if (!text.isEmpty() && text.codePointAt(0) == 0xFEFF) {
            text = text.substring(1);
        }
        return "sha256:" + HexFormat.of().formatHex(
                MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8)));
    }
}
