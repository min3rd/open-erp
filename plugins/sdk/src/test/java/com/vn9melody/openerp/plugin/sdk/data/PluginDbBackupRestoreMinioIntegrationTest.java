package com.vn9melody.openerp.plugin.sdk.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * End-to-end integration tests for {@link PluginDbBackupClient},
 * {@link PluginDbRestoreClient}, {@link PluginDbPgToolRunner} (D-19 TOC filter)
 * and {@link PluginDbBackupArtifactStore} against REAL PostgreSQL 16.16
 * ({@code openerp-postgres-primary}) and REAL MinIO ({@code openerp-minio:9000})
 * (AC-S21-06/14, M-06, D-19, S-21, TASK-629).
 */
class PluginDbBackupRestoreMinioIntegrationTest {

    private static final ObjectMapper MAPPER = new ObjectMapper()
            .findAndRegisterModules()
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

    private static final String PG_HOST = "localhost";
    private static final int PG_PORT = 5432;
    private static final String ADMIN_DB = "openerp_dev";
    private static final String ADMIN_USER =
            System.getenv().getOrDefault("OPENERP_SDK_TEST_USER", "openerp");
    private static final String ADMIN_PASSWORD =
            System.getenv().getOrDefault("OPENERP_SDK_TEST_PASSWORD", "openerp_dev_password");

    private static final String MINIO_ENDPOINT =
            System.getenv().getOrDefault("OPENERP_TEST_MINIO_ENDPOINT", "http://localhost:9000");
    private static final String MINIO_ACCESS_KEY =
            System.getenv().getOrDefault("OPENERP_TEST_MINIO_ACCESS_KEY", "openerp_minio_admin");
    private static final String MINIO_SECRET_KEY =
            System.getenv().getOrDefault("OPENERP_TEST_MINIO_SECRET_KEY", "openerp_minio_password");
    private static final String MINIO_BUCKET = "openerp-plugin-backups";

    private static String suffix;
    private static UUID tenantId;
    private static String pluginKey;
    private static String schema;
    private static String prodDb;
    private static String drillDb;
    private static String ownerRole;
    private static String appRole;
    private static String backupGroupRole;
    private static String viewOwnerRole;
    private static String pbkRole;
    private static String pbkPassword;
    private static String prsDrillRole;
    private static String prsDrillPassword;
    private static String prsProdRole;
    private static String prsProdPassword;
    private static String schemaFingerprint;

    private static HttpServer coreServer;
    private static String coreBaseUrl;
    private static PluginDbBackupArtifactStore minioStore;
    private static PluginDbPgToolRunner toolRunner;

    private static final AtomicInteger backupStartCalls = new AtomicInteger();
    private static final AtomicInteger restoreStartCalls = new AtomicInteger();
    private static final Map<UUID, BackupRecord> backupRecords = new ConcurrentHashMap<>();
    private static final Map<UUID, RestoreRecord> restoreRecords = new ConcurrentHashMap<>();
    private static final List<String> uploadedMinioLocations = new ArrayList<>();

    private record BackupRecord(UUID id, String locationUri, String expectedFingerprint,
                                String artifactSha256, String status) {}

    private record RestoreRecord(UUID id, UUID backupId, PluginDbRestoreMode mode,
                                 String targetDb, String prsRole) {}

    @BeforeAll
    static void setUpInfra() throws Exception {
        suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 8);
        String tail = (suffix + suffix + "0000").substring(0, 12);
        tenantId = UUID.fromString("c3c3c3c3-3333-4333-8333-" + tail);
        pluginKey = "brtest";
        schema = "tenant_" + tenantId.toString().replace("-", "").substring(0, 8) + "_" + pluginKey;
        prodDb = "sdk_br_" + suffix + "_prod";
        drillDb = "sdk_br_" + suffix + "_drill";
        ownerRole = schema + "_owner";
        appRole = schema + "_app";
        backupGroupRole = schema + "_backup";
        viewOwnerRole = "s21_meta_" + suffix;
        pbkRole = "pbk_" + suffix + "_r1";
        pbkPassword = "PbkSecret-" + suffix + "!";
        prsDrillRole = "prs_" + suffix + "_drill";
        prsDrillPassword = "PrsDrill-" + suffix + "!";
        prsProdRole = "prs_" + suffix + "_prod";
        prsProdPassword = "PrsProd-" + suffix + "!";
        schemaFingerprint = "b".repeat(64);

        provisionPostgres();

        PluginDataSettings storeSettings = PluginDataSettings.defaults()
                .backupPgToolMode("DOCKER_EXEC")
                .backupDockerContainer("openerp-postgres-primary")
                .backupS3Endpoint(MINIO_ENDPOINT)
                .backupS3Region("us-east-1")
                .backupS3Bucket(MINIO_BUCKET)
                .backupS3AccessKey(MINIO_ACCESS_KEY)
                .backupS3SecretKey(MINIO_SECRET_KEY)
                .backupS3PathStyle(true);
        minioStore = new PluginDbBackupArtifactStore(storeSettings);
        toolRunner = new PluginDbPgToolRunner(storeSettings);

        startCoreControlStub();
    }

    @AfterAll
    static void tearDownInfra() {
        if (coreServer != null) {
            coreServer.stop(0);
        }
        if (minioStore != null) {
            for (String locationUri : uploadedMinioLocations) {
                for (String file : List.of(
                        PluginDbBackupArtifactStore.ARTIFACT_FILE,
                        PluginDbBackupArtifactStore.MANIFEST_FILE,
                        PluginDbBackupArtifactStore.FILTERED_TOC_FILE)) {
                    try {
                        minioStore.deleteS3Object(locationUri, file);
                    } catch (RuntimeException ignored) {
                        // best effort
                    }
                }
            }
        }
        cleanupPostgres();
    }

    @Test
    void d19TocFilter_stripsContractViewsFromRealPgDumpEvenWithoutExcludeFlag() throws Exception {
        UUID backupId = UUID.randomUUID();
        Path fsDir = Files.createTempDirectory("sdk-d19-fs-");
        try {
            PluginDbBackupRunDescriptor descriptor = new PluginDbBackupRunDescriptor(
                    backupId, backupId, tenantId, pluginKey, schema,
                    PluginDbBackupScope.SCHEMA, PluginDbBackupFormat.PG_DUMP_CUSTOM,
                    PluginDbBackupCompression.ZSTD, PluginDbBackupEncryption.AGE_X25519,
                    "key-v1", "pub-v1", pbkRole,
                    new PluginDbEndpoint(PG_HOST, PG_PORT, prodDb, "disable", pbkRole,
                            SecretString.of(pbkPassword), null),
                    new PluginDbStorageDescriptor(PluginDbStorageProvider.FILESYSTEM,
                            fsDir.toUri().toString(), SecretString.of("fs-token")),
                    schemaFingerprint,
                    Instant.now().plusSeconds(1800),
                    Instant.now().plusSeconds(86400L * 30));

            PluginDbBackupClient client = new PluginDbBackupClient(
                    baseSettings(), toolRunner, minioStore);

            // Force excludeContractViewsAtDump=false so pg_dump includes api_records_v
            // and D-19 TOC filtering must detect & strip it.
            PluginDbBackupClient.BackupExecutionResult exec = client.executeBackup(descriptor, false);

            assertFalse(exec.filteredToc().excludedContractViews().isEmpty(),
                    "D-19 TOC filter must detect and exclude api_records_v");
            assertTrue(exec.filteredToc().excludedContractViews().stream()
                    .anyMatch(entry -> entry.contains("api_records_v")));
            assertTrue(exec.filteredToc().keptLines().stream()
                    .noneMatch(line -> !line.trim().startsWith(";") && line.contains("api_records_v")),
                    "Filtered TOC must not contain any active api_records_v entry");
            assertEquals(1, exec.filteredToc().tableCount());
            assertTrue(exec.manifest().tocFiltered());
            assertTrue(Files.isRegularFile(fsDir.resolve(PluginDbBackupArtifactStore.ARTIFACT_FILE)));
            assertTrue(Files.isRegularFile(fsDir.resolve(PluginDbBackupArtifactStore.MANIFEST_FILE)));
            String manifestJson = Files.readString(fsDir.resolve(PluginDbBackupArtifactStore.MANIFEST_FILE));
            assertFalse(manifestJson.contains(pbkPassword), "Manifest must never contain PGPASSWORD");
        } finally {
            deleteDirQuietly(fsDir);
        }
    }

    @Test
    void fullBackupToMinio_andDrillAndProductionRestore_withContractViewAndDropRole() throws Exception {
        // 1. Full Backup -> Two-phase DBA gate -> pg_dump -> D-19 TOC -> MinIO upload -> Core VERIFIED.
        PluginDataSettings settings = baseSettings()
                .roleReadyMaxAttempts(3)
                .roleReadyBackoffMs(50L);
        PluginDbBackupClient backupClient = new PluginDbBackupClient(settings, toolRunner, minioStore);

        PluginDbBackupClient.BackupRunResult backupResult =
                backupClient.runBackup(pluginKey, "SCHEDULED_Q13_TEST", "svc-jwt-token");

        assertEquals(PluginDbBackupStatus.VERIFIED, backupResult.completion().status());
        assertEquals("VERIFIED", backupResult.completion().verification());
        assertTrue(backupStartCalls.get() >= 2, "Backup client must retry two-phase 503 role pending");
        assertTrue(backupResult.execution().proof().artifactSizeBytes() > 0L);
        assertEquals(64, backupResult.execution().proof().artifactSha256().length());
        assertTrue(backupResult.execution().proof().toolVersion().startsWith("16."));

        String locationUri = backupResult.descriptor().storage().locationUri();
        String expectedSha = backupResult.execution().proof().artifactSha256();
        UUID backupId = backupResult.descriptor().backupId();
        uploadedMinioLocations.add(locationUri);

        // Verify artifact actually exists in real MinIO and matches SHA-256.
        Path verifyTmp = Files.createTempFile("minio-check-", ".dump");
        try {
            var downloaded = minioStore.downloadFile(
                    locationUri, PluginDbBackupArtifactStore.ARTIFACT_FILE, verifyTmp);
            assertEquals(expectedSha, downloaded.sha256());
        } finally {
            Files.deleteIfExists(verifyTmp);
        }

        // 2. Restore Preflight fail-closed: SQLSTATE 3D000 missing DB -> PLUGIN_DB_RESTORE_DRILL_UNAVAILABLE.
        PluginDbRestoreClient restoreClient = new PluginDbRestoreClient(settings, toolRunner, minioStore);
        PluginDbRestoreRunDescriptor missingDbDesc = new PluginDbRestoreRunDescriptor(
                UUID.randomUUID(), backupId, tenantId, pluginKey,
                PluginDbRestoreMode.DRILL, PluginDbRestoreStrategy.DRILL_EMPTY_SCHEMA,
                "sdk_missing_db_" + suffix, schema, true, prsDrillRole,
                new PluginDbEndpoint(PG_HOST, PG_PORT, "sdk_missing_db_" + suffix, "disable",
                        prsDrillRole, SecretString.of(prsDrillPassword), null),
                Instant.now().plusSeconds(1800), SecretString.of("dec-key"),
                locationUri, schemaFingerprint, Instant.now().plusSeconds(1800));
        ApiException missingDbEx = assertThrows(ApiException.class,
                () -> restoreClient.preflightTarget(missingDbDesc));
        assertEquals(503, missingDbEx.getStatusCode());
        assertEquals(PluginDbErrorCode.PLUGIN_DB_RESTORE_DRILL_UNAVAILABLE, missingDbEx.getCode());

        // 3. Restore Checksum Mismatch fail-closed BEFORE touching target drill DB.
        PluginDbRestoreRunDescriptor drillChecksumDesc = new PluginDbRestoreRunDescriptor(
                UUID.randomUUID(), backupId, tenantId, pluginKey,
                PluginDbRestoreMode.DRILL, PluginDbRestoreStrategy.DRILL_EMPTY_SCHEMA,
                drillDb, schema, true, prsDrillRole,
                new PluginDbEndpoint(PG_HOST, PG_PORT, drillDb, "disable",
                        prsDrillRole, SecretString.of(prsDrillPassword), null),
                Instant.now().plusSeconds(1800), SecretString.of("dec-key"),
                locationUri, schemaFingerprint, Instant.now().plusSeconds(1800));
        ApiException checksumEx = assertThrows(ApiException.class,
                () -> restoreClient.executeRestore(drillChecksumDesc, "0".repeat(64)));
        assertEquals(422, checksumEx.getStatusCode());
        assertEquals(PluginDbErrorCode.PLUGIN_DB_RESTORE_CHECKSUM_MISMATCH, checksumEx.getCode());
        assertEquals(0L, countSchemaTables(drillDb, schema),
                "Checksum mismatch must abort before touching target drill schema");

        // 4. Drill Restore from real MinIO (NO --clean) -> object owner = <schema>_owner -> DROP ROLE prs_* exit 0!
        PluginDbRestoreClient.RestoreRunResult drillResult = restoreClient.runRestore(
                pluginKey, backupId, PluginDbRestoreMode.DRILL, "SCHEDULED_DRILL",
                expectedSha, "svc-jwt-token");
        assertEquals(PluginDbRestoreStatus.VERIFIED, drillResult.verification().status());
        assertFalse(drillResult.verification().credentialReissued());
        assertEquals(2L, countRows(drillDb, schema + ".records"));
        assertAllTablesOwnedBy(drillDb, schema, ownerRole);
        assertFalse(roleExists(prsDrillRole), "prs_* drill role must be dropped cleanly after restore");

        // 5. Mutate Production DB (simulate incident / corruption) then run Production Restore!
        try (Connection conn = adminConn(prodDb); Statement st = conn.createStatement()) {
            st.executeUpdate("DELETE FROM " + schema + ".records WHERE id = 2");
            st.executeUpdate("INSERT INTO " + schema + ".records (id, label) VALUES (999, 'corrupted')");
        }
        assertEquals(2L, countRows(prodDb, schema + ".records"));
        assertTrue(viewExists(prodDb, schema, "api_records_v"));

        // Run Production Restore (RESTORE_IN_PLACE): Core drops api_records_v -> plugin restores
        // with --clean --if-exists --single-transaction --exit-on-error --role=<schema>_owner --schema=<schema>
        // -> Core re-grants ACL & reprovisions api_records_v (owner viewOwnerRole) & drops prsProdRole!
        PluginDbRestoreClient.RestoreRunResult prodResult = restoreClient.runRestore(
                pluginKey, backupId, PluginDbRestoreMode.RESTORE, "INCIDENT_ROLLBACK",
                expectedSha, "svc-jwt-token");
        assertEquals(PluginDbRestoreStatus.VERIFIED, prodResult.verification().status());
        assertTrue(prodResult.verification().credentialReissued());

        // Verify original data restored, corrupted row removed, ownership & contract view & ACL intact!
        assertEquals(2L, countRows(prodDb, schema + ".records"));
        assertEquals(0L, countRowsWhere(prodDb, schema + ".records", "id = 999"));
        assertEquals(1L, countRowsWhere(prodDb, schema + ".records", "id = 2 AND label = 'beta'"));
        assertAllTablesOwnedBy(prodDb, schema, ownerRole);
        assertTrue(viewExists(prodDb, schema, "api_records_v"),
                "Contract view api_records_v must be reprovisioned after production restore");
        assertEquals(viewOwnerRole, viewOwner(prodDb, schema, "api_records_v"));
        assertTrue(hasSelectPrivilege(prodDb, appRole, schema + ".records"),
                "Post-restore ACL must re-grant SELECT on tables to <schema>_app");
        assertTrue(hasSelectPrivilege(prodDb, appRole, schema + ".api_records_v"),
                "Post-restore ACL must re-grant SELECT on api_records_v");
        assertFalse(roleExists(prsProdRole), "prs_* production role must be dropped cleanly after restore");
    }

    private static PluginDataSettings baseSettings() {
        return PluginDataSettings.defaults()
                .mode(PluginDataAccessMode.DIRECT)
                .directEnabled(true)
                .pluginKey(pluginKey)
                .controlUrl(coreBaseUrl)
                .serviceToken("svc-jwt-token")
                .backupPgToolMode("DOCKER_EXEC")
                .backupDockerContainer("openerp-postgres-primary")
                .backupS3Endpoint(MINIO_ENDPOINT)
                .backupS3Region("us-east-1")
                .backupS3Bucket(MINIO_BUCKET)
                .backupS3AccessKey(MINIO_ACCESS_KEY)
                .backupS3SecretKey(MINIO_SECRET_KEY)
                .backupS3PathStyle(true);
    }

    private static void startCoreControlStub() throws IOException {
        coreServer = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        coreServer.createContext("/api/v1/internal/plugin-db/", exchange -> {
            try {
                handleCoreRequest(exchange);
            } catch (Exception e) {
                sendJson(exchange, 500, Map.of(
                        "success", false,
                        "code", "PLUGIN_DB_INTERNAL_ERROR",
                        "message", e.getMessage() == null ? "error" : e.getMessage(),
                        "params", Map.of()));
            }
        });
        coreServer.start();
        coreBaseUrl = "http://127.0.0.1:" + coreServer.getAddress().getPort();
    }

    private static void handleCoreRequest(HttpExchange exchange) throws Exception {
        String path = exchange.getRequestURI().getPath();
        String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        JsonNode json = body.isBlank() ? MAPPER.createObjectNode() : MAPPER.readTree(body);

        if (path.endsWith("/backup-runs")) {
            int call = backupStartCalls.incrementAndGet();
            if (call == 1) {
                // Simulate two-phase DBA gate PENDING_DBA -> APPLIED.
                sendJson(exchange, 503, Map.of(
                        "success", false,
                        "code", PluginDbErrorCode.PLUGIN_DB_BACKUP_ROLE_UNAVAILABLE,
                        "message", "Backup role settings pending DBA application",
                        "params", Map.of("schema", schema)));
                return;
            }
            UUID backupId = UUID.randomUUID();
            String locationUri = "minio://" + MINIO_BUCKET + "/" + tenantId + "/" + pluginKey
                    + "/" + backupId + "/";
            backupRecords.put(backupId, new BackupRecord(backupId, locationUri, schemaFingerprint,
                    null, "RUNNING"));
            Instant now = Instant.now();
            PluginDbBackupRunDescriptor desc = new PluginDbBackupRunDescriptor(
                    backupId, backupId, tenantId, pluginKey, schema,
                    PluginDbBackupScope.SCHEMA, PluginDbBackupFormat.PG_DUMP_CUSTOM,
                    PluginDbBackupCompression.ZSTD, PluginDbBackupEncryption.AGE_X25519,
                    "backup-key-v1", "age1testpublickey", pbkRole,
                    new PluginDbEndpoint(PG_HOST, PG_PORT, prodDb, "disable", pbkRole,
                            SecretString.of(pbkPassword), null),
                    new PluginDbStorageDescriptor(PluginDbStorageProvider.MINIO, locationUri,
                            SecretString.of("scoped-upload-token")),
                    schemaFingerprint, now.plusSeconds(1800), now.plusSeconds(86400L * 30));
            sendJson(exchange, 200, Map.of(
                    "success", true,
                    "code", "PLUGIN_DB_BACKUP_RUN_STARTED",
                    "message", "Backup run started.",
                    "params", Map.of(),
                    "data", desc));
            return;
        }

        if (path.contains("/backup-runs/") && path.endsWith("/complete")) {
            String[] parts = path.split("/");
            UUID backupId = UUID.fromString(parts[parts.length - 2]);
            BackupRecord rec = backupRecords.get(backupId);
            String declaredSha = json.path("artifact_sha256").asText();
            long declaredSize = json.path("artifact_size_bytes").asLong();
            // Real M-07 storage verification against MinIO!
            Path checkFile = Files.createTempFile("core-verify-", ".dump");
            try {
                var downloaded = minioStore.downloadFile(
                        rec.locationUri(), PluginDbBackupArtifactStore.ARTIFACT_FILE, checkFile);
                if (!declaredSha.equalsIgnoreCase(downloaded.sha256())
                        || declaredSize != downloaded.sizeBytes()) {
                    sendJson(exchange, 422, Map.of(
                            "success", false,
                            "code", PluginDbErrorCode.PLUGIN_DB_BACKUP_VERIFY_FAILED,
                            "message", "Checksum or size mismatch",
                            "params", Map.of("backup_id", backupId.toString())));
                    return;
                }
            } finally {
                Files.deleteIfExists(checkFile);
            }
            backupRecords.put(backupId, new BackupRecord(backupId, rec.locationUri(),
                    rec.expectedFingerprint(), declaredSha, "VERIFIED"));
            sendJson(exchange, 200, Map.of(
                    "success", true,
                    "code", "PLUGIN_DB_BACKUP_PROOF_RECORDED",
                    "message", "Backup proof recorded.",
                    "params", Map.of(),
                    "data", new PluginDbBackupCompletion(backupId, backupId,
                            PluginDbBackupStatus.VERIFIED, "VERIFIED",
                            Instant.now().plusSeconds(86400L * 30))));
            return;
        }

        if (path.endsWith("/restore-runs")) {
            int call = restoreStartCalls.incrementAndGet();
            if (call == 1) {
                sendJson(exchange, 503, Map.of(
                        "success", false,
                        "code", PluginDbErrorCode.PLUGIN_DB_RESTORE_ROLE_UNAVAILABLE,
                        "message", "Restore role settings pending DBA application",
                        "params", Map.of("schema", schema)));
                return;
            }
            UUID backupId = UUID.fromString(json.path("backup_id").asText());
            PluginDbRestoreMode mode = PluginDbRestoreMode.valueOf(json.path("mode").asText());
            BackupRecord backup = backupRecords.get(backupId);
            UUID runId = UUID.randomUUID();
            boolean isDrill = mode == PluginDbRestoreMode.DRILL;
            String targetDb = isDrill ? drillDb : prodDb;
            String prsRole = isDrill ? prsDrillRole : prsProdRole;
            String prsPass = isDrill ? prsDrillPassword : prsProdPassword;
            PluginDbRestoreStrategy strategy = isDrill
                    ? PluginDbRestoreStrategy.DRILL_EMPTY_SCHEMA
                    : PluginDbRestoreStrategy.RESTORE_IN_PLACE;

            // M-06: for production restore, Core drops Core-owned api_*_v BEFORE plugin runs --clean!
            if (!isDrill) {
                dropContractView(prodDb, schema, "api_records_v");
            }
            restoreRecords.put(runId, new RestoreRecord(runId, backupId, mode, targetDb, prsRole));
            Instant deadline = Instant.now().plusSeconds(1800);
            PluginDbRestoreRunDescriptor desc = new PluginDbRestoreRunDescriptor(
                    runId, backupId, tenantId, pluginKey, mode, strategy, targetDb, schema, true,
                    prsRole,
                    new PluginDbEndpoint(PG_HOST, PG_PORT, targetDb, "disable", prsRole,
                            SecretString.of(prsPass), null),
                    deadline, SecretString.of("one-time-dec-key"),
                    backup.locationUri(), schemaFingerprint, deadline);
            sendJson(exchange, 200, Map.of(
                    "success", true,
                    "code", "PLUGIN_DB_RESTORE_RUN_STARTED",
                    "message", "Restore run started.",
                    "params", Map.of(),
                    "data", desc));
            return;
        }

        if (path.contains("/restore-runs/") && path.endsWith("/complete")) {
            String[] parts = path.split("/");
            UUID runId = UUID.fromString(parts[parts.length - 2]);
            RestoreRecord rec = restoreRecords.get(runId);
            boolean isDrill = rec.mode() == PluginDbRestoreMode.DRILL;

            // M-06 post-restore repair: re-grant ACL + reprovision api_records_v + DROP ROLE prs_*!
            if (!isDrill) {
                regrantAndReprovisionContractView(prodDb, schema);
            }
            dropPrsRole(rec.targetDb(), rec.prsRole());

            sendJson(exchange, 200, Map.of(
                    "success", true,
                    "code", "PLUGIN_DB_RESTORE_VERIFIED",
                    "message", "Restore verified.",
                    "params", Map.of(),
                    "data", new PluginDbRestoreVerification(
                            runId, rec.backupId(), rec.mode(), PluginDbRestoreStatus.VERIFIED,
                            !isDrill, "ACTIVE")));
            return;
        }

        sendJson(exchange, 404, Map.of("success", false, "code", "NOT_FOUND",
                "message", "Unknown path", "params", Map.of()));
    }

    private static void sendJson(HttpExchange exchange, int status, Object payload) throws IOException {
        byte[] bytes = MAPPER.writeValueAsBytes(payload);
        exchange.getResponseHeaders().add("Content-Type", "application/json");
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(bytes);
        }
    }

    private static void provisionPostgres() throws SQLException {
        try (Connection conn = adminConn(ADMIN_DB); Statement st = conn.createStatement()) {
            st.execute("CREATE ROLE " + ownerRole + " NOLOGIN");
            st.execute("CREATE ROLE " + appRole + " NOLOGIN");
            st.execute("CREATE ROLE " + backupGroupRole + " NOLOGIN");
            st.execute("CREATE ROLE " + viewOwnerRole + " NOLOGIN");
            st.execute("CREATE ROLE " + pbkRole + " LOGIN PASSWORD '" + pbkPassword
                    + "' NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE INHERIT CONNECTION LIMIT 2");
            st.execute("GRANT " + backupGroupRole + " TO " + pbkRole);

            // M-06: prs_* has SET TRUE, INHERIT FALSE membership on <schema>_owner.
            st.execute("CREATE ROLE " + prsDrillRole + " LOGIN PASSWORD '" + prsDrillPassword
                    + "' NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE NOINHERIT CONNECTION LIMIT 2");
            st.execute("GRANT " + ownerRole + " TO " + prsDrillRole + " WITH SET TRUE, INHERIT FALSE");

            st.execute("CREATE ROLE " + prsProdRole + " LOGIN PASSWORD '" + prsProdPassword
                    + "' NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE NOINHERIT CONNECTION LIMIT 2");
            st.execute("GRANT " + ownerRole + " TO " + prsProdRole + " WITH SET TRUE, INHERIT FALSE");

            st.execute("CREATE DATABASE " + prodDb);
            st.execute("CREATE DATABASE " + drillDb);
        }

        // Provision production DB with business table owned by <schema>_owner + contract view owned by viewOwnerRole.
        try (Connection conn = adminConn(prodDb); Statement st = conn.createStatement()) {
            st.execute("REVOKE CREATE, CONNECT ON DATABASE " + prodDb + " FROM PUBLIC");
            st.execute("GRANT CONNECT ON DATABASE " + prodDb + " TO " + pbkRole + ", " + prsProdRole);
            st.execute("CREATE SCHEMA " + schema + " AUTHORIZATION " + ownerRole);
            st.execute("REVOKE CREATE ON SCHEMA " + schema + " FROM PUBLIC");
            st.execute("GRANT USAGE ON SCHEMA " + schema + " TO " + appRole + ", " + backupGroupRole + ", " + viewOwnerRole);
            st.execute("SET ROLE " + ownerRole);
            st.execute("CREATE TABLE " + schema + ".records (id integer PRIMARY KEY, label text NOT NULL)");
            st.execute("INSERT INTO " + schema + ".records (id, label) VALUES (1, 'alpha'), (2, 'beta')");
            st.execute("GRANT SELECT ON ALL TABLES IN SCHEMA " + schema + " TO " + backupGroupRole + ", " + viewOwnerRole);
            st.execute("GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA " + schema + " TO " + appRole);
            st.execute("RESET ROLE");
            // Create Core-owned contract view api_records_v (owner = viewOwnerRole).
            st.execute("GRANT CREATE ON SCHEMA " + schema + " TO " + viewOwnerRole);
            st.execute("SET ROLE " + viewOwnerRole);
            st.execute("CREATE VIEW " + schema + ".api_records_v WITH (security_barrier = true) AS "
                    + "SELECT id, label FROM " + schema + ".records");
            st.execute("GRANT SELECT ON " + schema + ".api_records_v TO " + appRole + ", " + backupGroupRole);
            st.execute("RESET ROLE");
            st.execute("REVOKE CREATE ON SCHEMA " + schema + " FROM " + viewOwnerRole);
        }

        // Provision pre-created EMPTY drill DB (M-06).
        try (Connection conn = adminConn(drillDb); Statement st = conn.createStatement()) {
            st.execute("REVOKE CREATE, CONNECT ON DATABASE " + drillDb + " FROM PUBLIC");
            st.execute("GRANT CONNECT ON DATABASE " + drillDb + " TO " + prsDrillRole);
            st.execute("CREATE SCHEMA " + schema + " AUTHORIZATION " + ownerRole);
            st.execute("REVOKE CREATE ON SCHEMA " + schema + " FROM PUBLIC");
        }
    }

    private static void dropContractView(String database, String targetSchema, String viewName)
            throws SQLException {
        try (Connection conn = adminConn(database); Statement st = conn.createStatement()) {
            st.execute("DROP VIEW IF EXISTS " + targetSchema + "." + viewName);
        }
    }

    private static void regrantAndReprovisionContractView(String database, String targetSchema)
            throws SQLException {
        try (Connection conn = adminConn(database); Statement st = conn.createStatement()) {
            st.execute("GRANT USAGE ON SCHEMA " + targetSchema + " TO " + appRole + ", "
                    + backupGroupRole + ", " + viewOwnerRole);
            st.execute("GRANT SELECT ON ALL TABLES IN SCHEMA " + targetSchema + " TO "
                    + backupGroupRole + ", " + viewOwnerRole);
            st.execute("GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA "
                    + targetSchema + " TO " + appRole);
            st.execute("GRANT CREATE ON SCHEMA " + targetSchema + " TO " + viewOwnerRole);
            st.execute("SET ROLE " + viewOwnerRole);
            st.execute("CREATE OR REPLACE VIEW " + targetSchema + ".api_records_v "
                    + "WITH (security_barrier = true) AS SELECT id, label FROM " + targetSchema + ".records");
            st.execute("GRANT SELECT ON " + targetSchema + ".api_records_v TO " + appRole + ", " + backupGroupRole);
            st.execute("RESET ROLE");
            st.execute("REVOKE CREATE ON SCHEMA " + targetSchema + " FROM " + viewOwnerRole);
        }
    }

    private static void dropPrsRole(String targetDb, String role) throws SQLException {
        try (Connection conn = adminConn(targetDb); Statement st = conn.createStatement()) {
            st.execute("SELECT pg_terminate_backend(pid) FROM pg_stat_activity "
                    + "WHERE usename = '" + role + "' AND pid <> pg_backend_pid()");
            st.execute("REVOKE ALL ON DATABASE " + targetDb + " FROM " + role);
        }
        try (Connection conn = adminConn(ADMIN_DB); Statement st = conn.createStatement()) {
            st.execute("DROP ROLE " + role);
        }
    }

    private static void cleanupPostgres() {
        for (String database : List.of(prodDb, drillDb)) {
            if (database == null) {
                continue;
            }
            try (Connection conn = adminConn(ADMIN_DB); Statement st = conn.createStatement()) {
                st.execute("DROP DATABASE IF EXISTS " + database + " WITH (FORCE)");
            } catch (SQLException ignored) {
                // best effort
            }
        }
        for (String role : List.of(pbkRole, prsDrillRole, prsProdRole,
                backupGroupRole, appRole, viewOwnerRole, ownerRole)) {
            if (role == null) {
                continue;
            }
            try (Connection conn = adminConn(ADMIN_DB); Statement st = conn.createStatement()) {
                st.execute("DROP ROLE IF EXISTS " + role);
            } catch (SQLException ignored) {
                // best effort
            }
        }
    }

    private static Connection adminConn(String database) throws SQLException {
        return DriverManager.getConnection(
                "jdbc:postgresql://" + PG_HOST + ":" + PG_PORT + "/" + database,
                ADMIN_USER, ADMIN_PASSWORD);
    }

    private static long countSchemaTables(String database, String targetSchema) throws SQLException {
        try (Connection conn = adminConn(database);
             PreparedStatement ps = conn.prepareStatement(
                     "SELECT count(*) FROM pg_class c JOIN pg_namespace n ON n.oid = c.relnamespace "
                             + "WHERE n.nspname = ? AND c.relkind IN ('r','p')")) {
            ps.setString(1, targetSchema);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getLong(1) : 0L;
            }
        }
    }

    private static long countRows(String database, String tableFqn) throws SQLException {
        try (Connection conn = adminConn(database);
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT count(*) FROM " + tableFqn)) {
            return rs.next() ? rs.getLong(1) : 0L;
        }
    }

    private static long countRowsWhere(String database, String tableFqn, String condition)
            throws SQLException {
        try (Connection conn = adminConn(database);
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT count(*) FROM " + tableFqn + " WHERE " + condition)) {
            return rs.next() ? rs.getLong(1) : 0L;
        }
    }

    private static void assertAllTablesOwnedBy(String database, String targetSchema, String expectedOwner)
            throws SQLException {
        try (Connection conn = adminConn(database);
             PreparedStatement ps = conn.prepareStatement(
                     "SELECT c.relname, pg_get_userbyid(c.relowner) "
                             + "FROM pg_class c JOIN pg_namespace n ON n.oid = c.relnamespace "
                             + "WHERE n.nspname = ? AND c.relkind IN ('r','p','S')")) {
            ps.setString(1, targetSchema);
            try (ResultSet rs = ps.executeQuery()) {
                int checked = 0;
                while (rs.next()) {
                    checked++;
                    assertEquals(expectedOwner, rs.getString(2),
                            "Object " + rs.getString(1) + " must be owned by " + expectedOwner);
                }
                assertTrue(checked > 0, "Expected at least one restored table/sequence");
            }
        }
    }

    private static boolean viewExists(String database, String targetSchema, String viewName)
            throws SQLException {
        return viewOwner(database, targetSchema, viewName) != null;
    }

    private static String viewOwner(String database, String targetSchema, String viewName)
            throws SQLException {
        try (Connection conn = adminConn(database);
             PreparedStatement ps = conn.prepareStatement(
                     "SELECT pg_get_userbyid(c.relowner) "
                             + "FROM pg_class c JOIN pg_namespace n ON n.oid = c.relnamespace "
                             + "WHERE n.nspname = ? AND c.relname = ? AND c.relkind = 'v'")) {
            ps.setString(1, targetSchema);
            ps.setString(2, viewName);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString(1) : null;
            }
        }
    }

    private static boolean hasSelectPrivilege(String database, String role, String relation)
            throws SQLException {
        try (Connection conn = adminConn(database);
             PreparedStatement ps = conn.prepareStatement(
                     "SELECT has_table_privilege(?, ?, 'SELECT')")) {
            ps.setString(1, role);
            ps.setString(2, relation);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getBoolean(1);
            }
        }
    }

    private static boolean roleExists(String role) throws SQLException {
        try (Connection conn = adminConn(ADMIN_DB);
             PreparedStatement ps = conn.prepareStatement(
                     "SELECT 1 FROM pg_roles WHERE rolname = ?")) {
            ps.setString(1, role);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    private static void deleteDirQuietly(Path dir) {
        try (var walk = Files.walk(dir)) {
            walk.sorted((a, b) -> b.compareTo(a)).forEach(p -> {
                try {
                    Files.deleteIfExists(p);
                } catch (IOException ignored) {
                    // best effort
                }
            });
        } catch (IOException ignored) {
            // best effort
        }
    }
}
