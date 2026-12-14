package com.vn9melody.openerp.modules.plugin.db.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.vn9melody.openerp.modules.plugin.api.PluginResponseKey;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDataAccessMode;
import java.io.IOException;

/**
 * Body of {@code POST /api/v1/platform/plugins/{pluginKey}/tenants/{tenantId}/data-access-mode}
 * (DES-API-S21-001 section 8).
 *
 * <p>An unknown enum literal is normalized to {@code null} instead of failing
 * at the Jackson layer, so the endpoint can answer the designed
 * {@code 400 PLUGIN_DB_MODE_INVALID} envelope (the generic malformed-JSON
 * mapper would otherwise hide the contract code).</p>
 */
public record PluginDbDataAccessModeUpdateRequest(
        @JsonProperty(PluginResponseKey.Json.MODE)
        @JsonDeserialize(using = ModeDeserializer.class)
        PluginDataAccessMode mode,
        @JsonProperty(PluginResponseKey.Json.REASON) String reason) {

    /** Strict enum reader: only the three contract values are accepted. */
    public static final class ModeDeserializer extends JsonDeserializer<PluginDataAccessMode> {
        @Override
        public PluginDataAccessMode deserialize(JsonParser parser, DeserializationContext context)
                throws IOException {
            String value = parser.getValueAsString();
            if (value == null || value.isBlank()) {
                return null;
            }
            try {
                return PluginDataAccessMode.valueOf(value.trim());
            } catch (IllegalArgumentException e) {
                return null;
            }
        }
    }
}
