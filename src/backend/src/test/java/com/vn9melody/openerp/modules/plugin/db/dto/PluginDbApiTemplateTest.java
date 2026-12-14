package com.vn9melody.openerp.modules.plugin.db.dto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.vn9melody.openerp.modules.plugin.api.PluginErrorCode;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbApiTemplates;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbCredentialStatus;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbSettingsStatus;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** TASK-596: the four canonical response archetypes and normalized error payloads. */
class PluginDbApiTemplateTest {

    private final ObjectMapper mapper = JsonMapper.builder()
            .addModule(new JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
            .build();

    @Test
    @DisplayName("Archetype 1: single response has success/code/message/params/data")
    void singleTemplate() throws Exception {
        PluginDbCredentialRevocation data = new PluginDbCredentialRevocation(
                UUID.fromString("3f6b0d1e-8a2c-4f7b-9d10-5e6f7a8b9c0d"),
                UUID.fromString("11111111-1111-4111-8111-111111111111"),
                "attendance", Instant.parse("2026-12-08T09:50:00Z"), "PLUGIN_SHUTDOWN");

        JsonNode json = mapper.readTree(mapper.writeValueAsString(
                PluginDbApiTemplates.single(PluginErrorCode.PLUGIN_DB_CONNECTION_REVOKED,
                        "Database credential revoked.", Map.of(), data)));

        assertTrue(json.get("success").asBoolean());
        assertEquals(PluginErrorCode.PLUGIN_DB_CONNECTION_REVOKED, json.get("code").asText());
        assertEquals("Database credential revoked.", json.get("message").asText());
        assertTrue(json.get("params").isObject());
        assertEquals("PLUGIN_SHUTDOWN", json.get("data").get("revoke_reason").asText());
        assertEquals("3f6b0d1e-8a2c-4f7b-9d10-5e6f7a8b9c0d",
                json.get("data").get("credential_id").asText());
    }

    @Test
    @DisplayName("Archetype 2: paginated list uses only items/page/size/total_items/total_pages")
    void paginatedTemplate() throws Exception {
        PluginDbCredentialListItem item = new PluginDbCredentialListItem(
                UUID.fromString("3f6b0d1e-8a2c-4f7b-9d10-5e6f7a8b9c0d"),
                UUID.fromString("11111111-1111-4111-8111-111111111111"), "attendance",
                "pdb_11111111_1a2b3c4d_g0000003", "tenant_11111111_attendance", 3,
                PluginDbSettingsStatus.APPLIED, PluginDbCredentialStatus.ACTIVE,
                Instant.parse("2026-12-08T09:00:00Z"), Instant.parse("2026-12-08T10:15:00Z"),
                Instant.parse("2026-12-08T09:44:12Z"), null, null);

        JsonNode data = mapper.readTree(mapper.writeValueAsString(
                PluginDbApiTemplates.paged(PluginErrorCode.PLUGIN_DB_CREDENTIAL_LIST_SUCCESS,
                        "Database credentials retrieved.", List.of(item), 0, 20, 1))).get("data");

        assertTrue(data.get("items").isArray());
        assertEquals(1, data.get("items").size());
        assertEquals(0, data.get("page").asInt());
        assertEquals(20, data.get("size").asInt());
        assertEquals(1, data.get("total_items").asLong());
        assertEquals(1, data.get("total_pages").asInt());
        assertFalse(data.has("content"));
        assertFalse(data.has("records"));
        assertFalse(data.has("total_elements"));
        assertFalse(data.has("total"));
        JsonNode row = data.get("items").get(0);
        assertFalse(row.has("password"));
        assertFalse(row.has("secret_ref"));
        assertFalse(row.has("secret_fingerprint"));
    }

    @Test
    @DisplayName("Archetype 3: non-paginated lists are wrapped in data.items")
    void listTemplate() throws Exception {
        JsonNode data = mapper.readTree(mapper.writeValueAsString(
                PluginDbApiTemplates.list(PluginErrorCode.PLUGIN_DB_BACKUP_LIST_SUCCESS,
                        "Backups retrieved.", List.of(Map.of("backup_id", "b1a2c3d4-1111-4222-8333-944455556666")))))
                .get("data");
        assertTrue(data.get("items").isArray());
        assertEquals(1, data.get("items").size());
    }

    @Test
    @DisplayName("Archetype 4: errors use success=false/errors[]/timestamp without localized text")
    void errorTemplate() throws Exception {
        String jsonText = mapper.writeValueAsString(PluginDbApiTemplates.error(
                PluginErrorCode.PLUGIN_DB_PLUGIN_NOT_ACTIVE,
                "Plugin is not active for this tenant.",
                Map.of("plugin_key", "attendance", "status", "DISABLED"),
                PluginDbApiTemplates.fieldError(null, PluginErrorCode.PLUGIN_DB_PLUGIN_NOT_ACTIVE,
                        Map.of("plugin_key", "attendance", "status", "DISABLED"))));
        JsonNode json = mapper.readTree(jsonText);

        assertFalse(json.get("success").asBoolean());
        assertEquals("PLUGIN_DB_PLUGIN_NOT_ACTIVE", json.get("code").asText());
        assertEquals("Plugin is not active for this tenant.", json.get("message").asText());
        assertTrue(json.get("params").isObject());
        assertTrue(json.get("errors").isArray());
        JsonNode fieldError = json.get("errors").get(0);
        assertTrue(fieldError.get("field").isNull());
        assertEquals("PLUGIN_DB_PLUGIN_NOT_ACTIVE", fieldError.get("code").asText());
        assertEquals("attendance", fieldError.get("params").get("plugin_key").asText());
        assertNotNull(Instant.parse(json.get("timestamp").asText()));
        assertTrue(jsonText.chars().allMatch(value -> value < 128),
                "error envelope must not contain Vietnamese/localized text");
    }

    @Test
    @DisplayName("Template builders reject non UPPER_SNAKE codes and blank messages")
    void templateValidation() {
        assertThrows(IllegalArgumentException.class,
                () -> PluginDbApiTemplates.single("plugin_db_lower", "Message", null));
        assertThrows(IllegalArgumentException.class,
                () -> PluginDbApiTemplates.single(PluginErrorCode.PLUGIN_DB_STATUS_SUCCESS, " ", null));
        assertThrows(IllegalArgumentException.class,
                () -> PluginDbApiTemplates.paged(PluginErrorCode.PLUGIN_DB_HEALTH_LIST_SUCCESS,
                        "Health retrieved.", List.of(), -1, 20, 0));
        assertThrows(IllegalArgumentException.class,
                () -> PluginDbApiTemplates.paged(PluginErrorCode.PLUGIN_DB_HEALTH_LIST_SUCCESS,
                        "Health retrieved.", List.of(), 0, 0, 0));
    }
}
