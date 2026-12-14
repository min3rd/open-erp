package com.vn9melody.openerp.modules.plugin.db.dto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDataAccessMode;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbBackupStatus;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbConnectionPurpose;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbHealthStatus;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbRestoreMode;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbRestoreStatus;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbRestoreStrategy;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbRestoreTestStatus;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbSettingsStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** TASK-596: DTO wire contract, enum mapping and secret redaction (DES-API-S21-001 sections 4-12, 14). */
class PluginDbDtoSerializationTest {

    private static final String TENANT = "11111111-1111-4111-8111-111111111111";
    private static final String PLUGIN_KEY = "attendance";
    private static final String SECRET = "s3cr3t-one-time-value";

    private final ObjectMapper mapper = JsonMapper.builder()
            .addModule(new JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
            .build();

    @Test
    @DisplayName("Connection descriptor serializes snake_case fields and keeps password only on the wire")
    void connectionDescriptorSerialization() throws Exception {
        PluginDbEndpoint primary = new PluginDbEndpoint(
                "postgres.internal", 5432, "openerp", "verify-full",
                "pdb_11111111_1a2b3c4d_g0000003", SecretString.of(SECRET),
                "application_name=openerp:11111111:attendance");
        PluginDbSessionSettings session = new PluginDbSessionSettings(
                "tenant_11111111_attendance, pg_catalog", 3000, 10000, 2000,
                "openerp:11111111:attendance");
        PluginDbLimits limits = new PluginDbLimits(5, 1000, 2000);
        PluginDbConnectionDescriptor descriptor = new PluginDbConnectionDescriptor(
                "1.0", UUID.fromString("3f6b0d1e-8a2c-4f7b-9d10-5e6f7a8b9c0d"),
                UUID.fromString(TENANT), PLUGIN_KEY, "tenant_11111111_attendance",
                "pdb_11111111_1a2b3c4d_g0000003", 3, PluginDbSettingsStatus.APPLIED,
                Instant.parse("2026-12-08T10:15:00Z"), primary, null, session, limits);

        JsonNode json = mapper.readTree(mapper.writeValueAsString(descriptor));

        assertEquals("1.0", json.get("contract_version").asText());
        assertEquals("3f6b0d1e-8a2c-4f7b-9d10-5e6f7a8b9c0d", json.get("credential_id").asText());
        assertEquals(TENANT, json.get("tenant_id").asText());
        assertEquals(PLUGIN_KEY, json.get("plugin_key").asText());
        assertEquals("tenant_11111111_attendance", json.get("schema").asText());
        assertEquals("pdb_11111111_1a2b3c4d_g0000003", json.get("role").asText());
        assertEquals(3, json.get("generation").asInt());
        assertEquals("APPLIED", json.get("settings_status").asText());
        assertEquals("2026-12-08T10:15:00Z", json.get("expires_at").asText());
        assertTrue(json.get("primary").isObject());
        assertEquals("postgres.internal", json.get("primary").get("host").asText());
        assertEquals(5432, json.get("primary").get("port").asInt());
        assertEquals("openerp", json.get("primary").get("database").asText());
        assertEquals("verify-full", json.get("primary").get("sslmode").asText());
        assertEquals(SECRET, json.get("primary").get("password").asText());
        assertTrue(json.get("replica").isNull());
        assertEquals("tenant_11111111_attendance, pg_catalog", json.get("session").get("search_path").asText());
        assertEquals(3000, json.get("session").get("statement_timeout_ms").asInt());
        assertEquals(10000, json.get("session").get("idle_in_transaction_timeout_ms").asInt());
        assertEquals(2000, json.get("session").get("lock_timeout_ms").asInt());
        assertEquals(5, json.get("limits").get("max_pool_size").asInt());
        assertEquals(1000, json.get("limits").get("max_rows").asInt());
        assertEquals(2000, json.get("limits").get("read_after_write_window_ms").asInt());
        assertFalse(json.has("password"));
        assertFalse(json.has("secret_ref"));
    }

    @Test
    @DisplayName("Descriptors and proof tokens redact secrets from toString, including nested endpoints")
    void secretRedactionInStringRepresentations() {
        PluginDbEndpoint endpoint = new PluginDbEndpoint(
                "postgres.internal", 5432, "openerp", "verify-full",
                "pdb_11111111_1a2b3c4d_g0000003", SecretString.of(SECRET), "application_name=test");
        PluginDbConnectionDescriptor descriptor = new PluginDbConnectionDescriptor(
                "1.0", UUID.fromString("3f6b0d1e-8a2c-4f7b-9d10-5e6f7a8b9c0d"),
                UUID.fromString(TENANT), PLUGIN_KEY, "tenant_11111111_attendance",
                "pdb_11111111_1a2b3c4d_g0000003", 3, PluginDbSettingsStatus.APPLIED,
                Instant.parse("2026-12-08T10:15:00Z"), endpoint, null,
                new PluginDbSessionSettings("tenant_11111111_attendance, pg_catalog", 3000, 10000, 2000, "app"),
                new PluginDbLimits(5, 1000, 2000));

        assertEquals(SecretString.REDACTED, SecretString.of(SECRET).toString());
        assertFalse(descriptor.toString().contains(SECRET));
        assertTrue(descriptor.toString().contains(SecretString.REDACTED));
        assertFalse(endpoint.toString().contains(SECRET));

        PluginDbBackupProofToken token = new PluginDbBackupProofToken(
                UUID.fromString("b1a2c3d4-1111-4222-8333-944455556666"),
                UUID.fromString("b1a2c3d4-1111-4222-8333-944455556666"),
                com.vn9melody.openerp.modules.plugin.db.api.PluginDbProofOperation.DROP_SCHEMA,
                SecretString.of("raw-proof-token-value"),
                Instant.parse("2026-12-08T11:00:00Z"));
        assertFalse(token.toString().contains("raw-proof-token-value"));
        assertTrue(token.toString().contains(SecretString.REDACTED));
    }

    @Test
    @DisplayName("Issue request deserializes contract_version/purpose and defaults purpose to READ_WRITE")
    void issueRequestDeserialization() throws Exception {
        PluginDbConnectionIssueRequest request = mapper.readValue(
                "{\"contract_version\":\"1.0\",\"purpose\":\"READ_ONLY\"}",
                PluginDbConnectionIssueRequest.class);
        assertEquals("1.0", request.contractVersion());
        assertEquals(PluginDbConnectionPurpose.READ_ONLY, request.purpose());

        PluginDbConnectionIssueRequest defaulted = mapper.readValue(
                "{\"contract_version\":\"1.0\"}", PluginDbConnectionIssueRequest.class);
        assertEquals(PluginDbConnectionPurpose.READ_WRITE, defaulted.purposeOrDefault());
    }

    @Test
    @DisplayName("Backup proof and restore/health requests deserialize snake_case payloads")
    void backupRestoreHealthRequestDeserialization() throws Exception {
        PluginDbBackupProofRequest proof = mapper.readValue("""
                {
                  "artifact_sha256": "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa",
                  "manifest_sha256": "bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb",
                  "artifact_size_bytes": 104857600,
                  "taken_at": "2026-12-08T10:02:00Z",
                  "schema_fingerprint": "cccccccccccccccccccccccccccccccccccccccccccccccccccccccccccccccc",
                  "table_count": 42,
                  "tool": "pg_dump",
                  "tool_version": "16.4",
                  "pg_version": "16.4"
                }
                """, PluginDbBackupProofRequest.class);
        assertEquals(104857600L, proof.artifactSizeBytes());
        assertEquals(42, proof.tableCount());
        assertEquals("pg_dump", proof.tool());
        assertEquals(Instant.parse("2026-12-08T10:02:00Z"), proof.takenAt());

        PluginDbRestoreRunRequest restore = mapper.readValue("""
                {
                  "backup_id": "b1a2c3d4-1111-4222-8333-944455556666",
                  "mode": "DRILL",
                  "reason": "SCHEDULED_DRILL"
                }
                """, PluginDbRestoreRunRequest.class);
        assertEquals(PluginDbRestoreMode.DRILL, restore.mode());
        assertEquals(UUID.fromString("b1a2c3d4-1111-4222-8333-944455556666"), restore.backupId());

        PluginDbRestoreResultRequest result = mapper.readValue("""
                {
                  "status": "SUCCEEDED",
                  "restored_at": "2026-12-08T10:22:00Z",
                  "schema_fingerprint_after": "dddddddddddddddddddddddddddddddddddddddddddddddddddddddddddddddd",
                  "table_count": 42,
                  "error_code": null
                }
                """, PluginDbRestoreResultRequest.class);
        assertEquals(PluginDbRestoreStatus.SUCCEEDED, result.status());
        assertEquals(42, result.tableCount());
        assertNull(result.errorCode());

        PluginDbHealthReportRequest health = mapper.readValue("""
                {
                  "status": "UP",
                  "mode": "DIRECT",
                  "db_reachable": true,
                  "pool_active": 2,
                  "pool_max": 5,
                  "backup_age_hours": 0.4,
                  "last_backup_status": "VERIFIED",
                  "restore_drill_status": "PASS",
                  "checked_at": "2026-12-08T10:25:00Z"
                }
                """, PluginDbHealthReportRequest.class);
        assertEquals(PluginDbHealthStatus.UP, health.status());
        assertEquals(PluginDataAccessMode.DIRECT, health.mode());
        assertEquals(PluginDbBackupStatus.VERIFIED, health.lastBackupStatus());
        assertEquals(PluginDbRestoreTestStatus.PASS, health.restoreDrillStatus());
        assertEquals(0, new BigDecimal("0.4").compareTo(health.backupAgeHours()));
    }

    @Test
    @DisplayName("SecretString round-trips as a JSON scalar and excludes secrets from status payloads")
    void secretScalarAndStatusSerialization() throws Exception {
        assertEquals(SECRET, mapper.readValue("\"" + SECRET + "\"", SecretString.class).value());
        assertEquals("\"" + SECRET + "\"", mapper.writeValueAsString(SecretString.of(SECRET)));

        PluginDbHealthSummary health = new PluginDbHealthSummary(
                PluginDbHealthStatus.UP, Instant.parse("2026-12-08T09:56:30Z"),
                Instant.parse("2026-12-08T09:59:30Z"), false);
        PluginDbBackupSummary backup = new PluginDbBackupSummary(
                UUID.fromString("b1a2c3d4-1111-4222-8333-944455556666"),
                Instant.parse("2026-12-08T10:02:00Z"), PluginDbBackupStatus.VERIFIED,
                new BigDecimal("0.4"), Instant.parse("2026-12-08T10:22:00Z"),
                PluginDbRestoreTestStatus.PASS);
        PluginDbConnectionStatus status = new PluginDbConnectionStatus(
                UUID.fromString(TENANT), PLUGIN_KEY, PluginDataAccessMode.DIRECT,
                com.vn9melody.openerp.modules.plugin.db.api.PluginDbCredentialStatus.ACTIVE,
                PluginDbSettingsStatus.APPLIED, "pdb_11111111_1a2b3c4d_g0000003", 3,
                Instant.parse("2026-12-08T10:15:00Z"), health,
                Instant.parse("2026-12-08T09:56:30Z"), null, backup);

        JsonNode json = mapper.readTree(mapper.writeValueAsString(status));
        assertEquals("DIRECT", json.get("mode").asText());
        assertEquals("ACTIVE", json.get("credential_status").asText());
        assertEquals("UP", json.get("health").get("status").asText());
        assertFalse(json.get("health").get("stale").asBoolean());
        assertEquals("VERIFIED", json.get("backup").get("last_backup_status").asText());
        assertFalse(json.has("password"));
        assertFalse(json.has("host"));
        assertFalse(json.has("port"));
        assertFalse(json.has("secret_ref"));
        assertEquals(PluginDbHealthStatus.UP, status.healthStatus());
    }

    @Test
    @DisplayName("Backup/restore descriptors keep one-time secrets on the wire but redact string output")
    void backupAndRestoreDescriptorRedaction() throws Exception {
        PluginDbEndpoint backupEndpoint = new PluginDbEndpoint(
                "postgres.internal", 5432, "openerp", "verify-full",
                "pbk_11111111_1a2b3c4d_r0000001", SecretString.of(SECRET), "application_name=openerp-backup");
        PluginDbBackupRunDescriptor backupRun = new PluginDbBackupRunDescriptor(
                UUID.fromString("b1a2c3d4-1111-4222-8333-944455556666"),
                UUID.fromString("b1a2c3d4-1111-4222-8333-944455556666"),
                UUID.fromString(TENANT), PLUGIN_KEY, "tenant_11111111_attendance",
                com.vn9melody.openerp.modules.plugin.db.api.PluginDbBackupScope.SCHEMA,
                com.vn9melody.openerp.modules.plugin.db.api.PluginDbBackupFormat.PG_DUMP_CUSTOM,
                com.vn9melody.openerp.modules.plugin.db.api.PluginDbBackupCompression.ZSTD,
                com.vn9melody.openerp.modules.plugin.db.api.PluginDbBackupEncryption.AGE_X25519,
                "backup-key-attendance-v1", "age1publickey", "pbk_11111111_1a2b3c4d_r0000001",
                backupEndpoint,
                new PluginDbStorageDescriptor(
                        com.vn9melody.openerp.modules.plugin.db.api.PluginDbStorageProvider.S3,
                        "s3://openerp-plugin-backups/tenant/attendance/backup/",
                        SecretString.of("upload-credential-value")),
                "fingerprint", Instant.parse("2026-12-08T11:00:00Z"), Instant.parse("2027-01-07T11:00:00Z"));

        JsonNode backupJson = mapper.readTree(mapper.writeValueAsString(backupRun));
        assertEquals("SCHEMA", backupJson.get("scope").asText());
        assertEquals("PG_DUMP_CUSTOM", backupJson.get("format").asText());
        assertEquals("ZSTD", backupJson.get("compression").asText());
        assertEquals("AGE_X25519", backupJson.get("encryption").asText());
        assertEquals("S3", backupJson.get("storage").get("provider").asText());
        assertEquals("upload-credential-value",
                backupJson.get("storage").get("upload_credential").asText());
        assertEquals(SECRET, backupJson.get("connection").get("password").asText());
        assertFalse(backupJson.has("dump"));
        assertFalse(backupJson.has("content"));
        assertFalse(backupRun.toString().contains(SECRET));
        assertFalse(backupRun.toString().contains("upload-credential-value"));

        PluginDbEndpoint restoreEndpoint = new PluginDbEndpoint(
                "postgres.internal", 5432, "openerp_drill_20261208", "verify-full",
                "prs_11111111_1a2b3c4d_r0000001", SecretString.of(SECRET), "application_name=openerp-restore");
        PluginDbRestoreRunDescriptor restoreRun = new PluginDbRestoreRunDescriptor(
                UUID.fromString("c2b3d4e5-2222-4333-8444-a55566667777"),
                UUID.fromString("b1a2c3d4-1111-4222-8333-944455556666"),
                UUID.fromString(TENANT), PLUGIN_KEY, PluginDbRestoreMode.DRILL,
                PluginDbRestoreStrategy.DRILL_EMPTY_SCHEMA, "openerp_drill_20261208",
                "tenant_11111111_attendance", true, "prs_11111111_1a2b3c4d_r0000001",
                restoreEndpoint, Instant.parse("2026-12-08T11:10:00Z"),
                SecretString.of("decryption-key-value"),
                "s3://openerp-plugin-backups/tenant/attendance/backup/", "fingerprint-before",
                Instant.parse("2026-12-08T11:00:00Z"));

        JsonNode restoreJson = mapper.readTree(mapper.writeValueAsString(restoreRun));
        assertEquals("DRILL", restoreJson.get("mode").asText());
        assertEquals("DRILL_EMPTY_SCHEMA", restoreJson.get("restore_strategy").asText());
        assertTrue(restoreJson.get("target_preprovisioned").asBoolean());
        assertEquals("decryption-key-value", restoreJson.get("decryption_key").asText());
        assertFalse(restoreJson.has("dump"));
        assertFalse(restoreRun.toString().contains("decryption-key-value"));
        assertFalse(restoreRun.toString().contains(SECRET));
    }

    @Test
    @DisplayName("Platform list DTOs expose metadata only, never secrets or locations")
    void platformListItemsDoNotExposeSecrets() throws Exception {
        PluginDbBackupListItem backupItem = new PluginDbBackupListItem(
                UUID.fromString("b1a2c3d4-1111-4222-8333-944455556666"),
                UUID.fromString(TENANT), "tenant_11111111_attendance",
                com.vn9melody.openerp.modules.plugin.db.api.PluginDbBackupFormat.PG_DUMP_CUSTOM,
                com.vn9melody.openerp.modules.plugin.db.api.PluginDbBackupEncryption.AGE_X25519,
                "backup-key-attendance-v1", "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa",
                104857600L, Instant.parse("2026-12-08T10:02:00Z"), Instant.parse("2027-01-07T11:00:00Z"),
                PluginDbBackupStatus.VERIFIED,
                com.vn9melody.openerp.modules.plugin.db.api.PluginDbBackupVerificationMethod.CHECKSUM_RECOMPUTE,
                Instant.parse("2026-12-08T10:03:00Z"), PluginDbRestoreTestStatus.PASS);
        JsonNode backupJson = mapper.readTree(mapper.writeValueAsString(backupItem));
        assertEquals("VERIFIED", backupJson.get("status").asText());
        assertFalse(backupJson.has("location_uri"));
        assertFalse(backupJson.has("upload_credential"));
        assertFalse(backupJson.has("password"));

        PluginDbRestoreRunListItem runItem = new PluginDbRestoreRunListItem(
                UUID.fromString("c2b3d4e5-2222-4333-8444-a55566667777"),
                UUID.fromString("b1a2c3d4-1111-4222-8333-944455556666"),
                UUID.fromString(TENANT), PluginDbRestoreMode.RESTORE, PluginDbRestoreStatus.VERIFIED,
                Instant.parse("2026-12-08T10:00:00Z"), Instant.parse("2026-12-08T10:22:00Z"), null);
        JsonNode runJson = mapper.readTree(mapper.writeValueAsString(runItem));
        assertEquals("VERIFIED", runJson.get("status").asText());
        assertFalse(runJson.has("decryption_key"));
        assertFalse(runJson.has("connection"));
    }

    @Test
    @DisplayName("Enum wire values match DES-API-S21-001 section 14.3")
    void enumWireValues() throws Exception {
        assertEquals("\"GATEWAY\"", mapper.writeValueAsString(PluginDataAccessMode.GATEWAY));
        assertEquals("\"SHADOW_READ\"", mapper.writeValueAsString(PluginDataAccessMode.SHADOW_READ));
        assertEquals("\"PENDING_DBA\"", mapper.writeValueAsString(PluginDbSettingsStatus.PENDING_DBA));
        assertEquals("\"DRILL_EMPTY_SCHEMA\"", mapper.writeValueAsString(PluginDbRestoreStrategy.DRILL_EMPTY_SCHEMA));
        assertEquals("\"RESTORE_IN_PLACE\"", mapper.writeValueAsString(PluginDbRestoreStrategy.RESTORE_IN_PLACE));
        assertEquals("\"ABORTED\"", mapper.writeValueAsString(PluginDbRestoreStatus.ABORTED));
    }
}
