package com.vn9melody.openerp.plugins.form;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** TASK-621: validates the form manifest migration/query descriptors and checksum. */
class FormCrossPluginManifestTest {

    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    void manifestDeclaresAsyncEntityWriteStateAndUpdateQuery() throws Exception {
        JsonNode manifest = manifest();
        assertEquals("1.0.9", manifest.path("version").asText());

        JsonNode response = entity(manifest, "FormResponse");
        assertNotNull(response, "FormResponse entity");
        assertTrue(fields(response).contains("entity_write_event_id"));
        assertTrue(response.path("validators").toString().contains("\"PENDING\""));

        assertFalse(manifest.has("queries"), "query descriptors must be removed");
        for (JsonNode entity : manifest.path("entities")) {
            assertFalse(entity.has("table"), "entity table string must be removed");
            assertFalse(entity.has("columns"), "column strings must be removed");
        }
        assertTrue(com.vn9melody.openerp.plugins.form.entity.FormResponseEntity.ALLOWED_FIELDS
                .contains("entity_write_event_id"));
        assertNotNull(com.vn9melody.openerp.plugins.form.repository.FormOperation.FORM_RESPONSE_ENTITY_WRITE_UPDATE);

        JsonNode migration = migration(manifest, "V1.1.0__form_entity_write_async.sql");
        assertNotNull(migration, "V1.1.0 migration");
        assertEquals(checksum(Path.of("migrations", migration.path("file").asText())),
                migration.path("checksum").asText());
        assertTrue(migration.path("rollback_file").asText().endsWith(".down.sql"));
        assertEquals(checksum(Path.of("migrations", migration.path("rollback_file").asText())),
                migration.path("rollback_checksum").asText());
    }

    private JsonNode manifest() throws Exception {
        Path path = Path.of("plugin.json");
        if (!Files.exists(path)) {
            path = Path.of("plugins", "form", "plugin.json");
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

    private static java.util.Set<String> fields(JsonNode entity) {
        java.util.Set<String> fields = new java.util.HashSet<>();
        fields.add("id");
        fields.add("created_at");
        entity.path("public_fields").forEach(field -> fields.add(field.asText()));
        entity.path("fields").forEach(field -> fields.add(field.path("name").asText()));
        return fields;
    }

    private static String checksum(Path path) throws Exception {
        if (!Files.exists(path)) {
            path = Path.of("plugins", "form").resolve(path);
        }
        String text = Files.readString(path, StandardCharsets.UTF_8)
                .replace("\r\n", "\n");
        if (!text.isEmpty() && text.codePointAt(0) == 0xFEFF) {
            text = text.substring(1);
        }
        return "sha256:" + HexFormat.of().formatHex(
                MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8)));
    }
}
