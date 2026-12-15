package com.vn9melody.openerp.plugins.employee;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.vn9melody.openerp.plugins.employee.service.CrossPluginEntityWriteService;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.Set;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** TASK-623: validates the employee inbox manifest and migration checksum. */
class EmployeeCrossPluginManifestTest {

    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    void manifestHasNoStringDataDescriptorsAndEntitiesAreRegistered() throws Exception {
        JsonNode manifest = manifest();
        assertEquals("2.2", manifest.path("schema_version").asText());
        assertFalse(manifest.has("queries"), "query descriptors must be removed");
        for (JsonNode entity : manifest.path("entities")) {
            assertFalse(entity.has("table"), "entity table string must be removed");
            assertFalse(entity.has("columns"), "column strings must be removed");
        }
        JsonNode inbox = entity(manifest, "CrossPluginWriteInbox");
        assertNotNull(inbox, "CrossPluginWriteInbox entity");
        Set<String> fields = fields(inbox);
        assertTrue(fields.contains("event_id"));
        assertTrue(fields.contains("idempotency_key"));
        assertTrue(fields.contains("aggregate_id"));
        assertTrue(com.vn9melody.openerp.plugins.employee.entity.CrossPluginWriteInboxEntity
                .ALLOWED_FIELDS.containsAll(java.util.List.of(
                        "event_id", "idempotency_key", "aggregate_id")));

        JsonNode migration = migration(manifest,
                "V1.2.1__employee_cross_plugin_write_inbox.sql");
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
                    && "Employee".equals(candidate.path("entity").asText())) {
                entry = candidate;
            }
        }
        assertNotNull(entry, "employee manifest must grant the form producer");
        assertEquals("1.0", entry.path("version").asText());
        assertTrue(entry.path("purpose").asText().startsWith("form_"));
        Set<String> declared = new HashSet<>();
        entry.path("fields").forEach(field -> declared.add(field.asText()));
        assertEquals(CrossPluginEntityWriteService.allowedFields("form", "Employee"), declared,
                "compiled allowlist must match plugin.json exactly");
    }

    private JsonNode manifest() throws Exception {
        Path path = Path.of("plugin.json");
        if (!Files.exists(path)) {
            path = Path.of("plugins", "employee", "plugin.json");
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
            path = Path.of("plugins", "employee").resolve(path);
        }
        String text = Files.readString(path, StandardCharsets.UTF_8).replace("\r\n", "\n");
        if (!text.isEmpty() && text.codePointAt(0) == 0xFEFF) {
            text = text.substring(1);
        }
        return "sha256:" + HexFormat.of().formatHex(
                MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8)));
    }
}
