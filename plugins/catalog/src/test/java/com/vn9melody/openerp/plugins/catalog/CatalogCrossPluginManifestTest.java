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

/** TASK-623: validates the catalog inbox manifest and migration checksum. */
class CatalogCrossPluginManifestTest {

    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    void manifestDeclaresInboxAndApplierQueries() throws Exception {
        JsonNode manifest = manifest();
        assertEquals("1.0.12", manifest.path("version").asText());

        JsonNode inbox = entity(manifest, "CrossPluginWriteInbox");
        assertNotNull(inbox, "CrossPluginWriteInbox entity");
        assertEquals("plg_catalog_cross_plugin_inbox", inbox.path("table").asText());
        Set<String> fields = fields(inbox);
        assertTrue(fields.contains("event_id"));
        assertTrue(fields.contains("idempotency_key"));
        assertTrue(fields.contains("aggregate_id"));

        assertNotNull(query(manifest, "catalog.cross_plugin_inbox.get"));
        assertNotNull(query(manifest, "catalog.cross_plugin_inbox.by_key"));
        assertNotNull(query(manifest, "catalog.cross_plugin_inbox.insert"));
        JsonNode insert = query(manifest, "catalog.cross_plugin_write.insert");
        assertNotNull(insert);
        assertEquals("CatalogItem", insert.path("entity").asText());
        assertTrue(insert.path("values").has("type_id"));
        assertTrue(insert.path("values").has("code"));
        assertTrue(insert.path("values").has("name"));

        JsonNode migration = migration(manifest,
                "V1.1.1__catalog_cross_plugin_write_inbox.sql");
        assertNotNull(migration);
        assertEquals(checksum(Path.of("migrations", migration.path("file").asText())),
                migration.path("checksum").asText());
        assertNotNull(migration.path("rollback_checksum").asText());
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
        assertTrue(entry.path("purpose").asText().startsWith("form_"));
        Set<String> declared = new HashSet<>();
        entry.path("fields").forEach(field -> declared.add(field.asText()));
        assertEquals(CrossPluginEntityWriteService.allowedFields("form", "CatalogItem"), declared,
                "compiled allowlist must match plugin.json exactly");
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
        for (JsonNode query : manifest.path("queries")) {
            if (id.equals(query.path("id").asText())) {
                return query;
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
