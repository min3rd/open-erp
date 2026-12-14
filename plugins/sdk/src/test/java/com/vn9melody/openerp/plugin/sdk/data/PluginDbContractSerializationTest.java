package com.vn9melody.openerp.plugin.sdk.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** DES-API-S21-001 sections 4.2/14.2 contract shape and secret redaction. */
class PluginDbContractSerializationTest {

    private final ObjectMapper mapper = new ObjectMapper().findAndRegisterModules();

    @Test
    void descriptorHasNoModeFieldAndRoundTrips() throws Exception {
        PluginDbConnectionDescriptor descriptor = descriptor();
        String json = mapper.writeValueAsString(descriptor);
        JsonNode node = mapper.readTree(json);

        assertFalse(node.has("mode"), "mode belongs to tenant status/health, not the descriptor");
        assertEquals("1.0", node.get("contract_version").asText());
        assertEquals("tenant:secret", node.get("primary").get("password").asText());

        PluginDbConnectionDescriptor parsed = mapper.readValue(json, PluginDbConnectionDescriptor.class);
        assertEquals(descriptor.schema(), parsed.schema());
        assertEquals(descriptor.primary().username(), parsed.primary().username());
        assertEquals("tenant:secret", parsed.primary().password().value());
    }

    @Test
    void descriptorToStringRedactsPassword() {
        PluginDbConnectionDescriptor descriptor = descriptor();
        String rendered = descriptor.toString();
        assertFalse(rendered.contains("tenant:secret"));
        assertTrue(rendered.contains(SecretString.REDACTED));
    }

    @Test
    void healthSummaryIsAnObject() throws Exception {
        PluginDbHealthSummary health = new PluginDbHealthSummary(
                PluginDbHealthStatus.DEGRADED, Instant.parse("2026-12-08T10:00:00Z"),
                Instant.parse("2026-12-08T10:03:00Z"), false);
        JsonNode node = mapper.readTree(mapper.writeValueAsString(health));

        assertTrue(node.isObject());
        assertEquals("DEGRADED", node.get("status").asText());
        assertTrue(node.has("reported_at"));
        assertTrue(node.has("stale_after"));
        assertFalse(node.get("stale").asBoolean());
    }

    @Test
    void roleMustMatchPrimaryUsername() {
        PluginDbConnectionDescriptor descriptor = descriptor();
        assertThrows(IllegalArgumentException.class, () -> new PluginDbConnectionDescriptor(
                descriptor.contractVersion(), descriptor.credentialId(), descriptor.tenantId(),
                descriptor.pluginKey(), descriptor.schema(), "other_role", descriptor.generation(),
                descriptor.settingsStatus(), descriptor.expiresAt(), descriptor.primary(),
                descriptor.replica(), descriptor.session(), descriptor.limits()));
    }

    @Test
    void limitsRejectNonPositiveValues() {
        assertThrows(IllegalArgumentException.class, () -> new PluginDbLimits(0, 10, 0));
        assertThrows(IllegalArgumentException.class, () -> new PluginDbLimits(5, 0, 0));
    }

    private static PluginDbConnectionDescriptor descriptor() {
        return new PluginDbConnectionDescriptor(
                "1.0",
                UUID.fromString("3f6b0d1e-8a2c-4f7b-9d10-5e6f7a8b9c0d"),
                UUID.fromString("11111111-1111-4111-8111-111111111111"),
                "attendance",
                "tenant_11111111_attendance",
                "pdb_11111111_1a2b3c4d_g0000003",
                3,
                PluginDbSettingsStatus.APPLIED,
                Instant.parse("2026-12-08T10:15:00Z"),
                new PluginDbEndpoint("postgres.internal", 5432, "openerp", "verify-full",
                        "pdb_11111111_1a2b3c4d_g0000003", SecretString.of("tenant:secret"),
                        "application_name=openerp:11111111:attendance"),
                null,
                new PluginDbSessionSettings("tenant_11111111_attendance, pg_catalog",
                        3000, 10000, 2000, "openerp:11111111:attendance"),
                new PluginDbLimits(5, 1000, 2000));
    }
}
