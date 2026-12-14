package com.vn9melody.openerp.modules.plugin.db.restore;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vn9melody.openerp.core.api.ApiException;
import com.vn9melody.openerp.modules.plugin.api.PluginErrorCode;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbCredentialAction;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbRestoreMode;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbRestoreStatus;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbRestoreStrategy;
import com.vn9melody.openerp.modules.plugin.db.backup.PluginDbBackupService;
import com.vn9melody.openerp.modules.plugin.db.dto.PluginDbBackupCompletion;
import com.vn9melody.openerp.modules.plugin.db.dto.PluginDbBackupProofRequest;
import com.vn9melody.openerp.modules.plugin.db.dto.PluginDbBackupRunDescriptor;
import com.vn9melody.openerp.modules.plugin.db.dto.PluginDbRestoreResultRequest;
import com.vn9melody.openerp.modules.plugin.db.dto.PluginDbRestoreRunDescriptor;
import com.vn9melody.openerp.modules.plugin.db.dto.PluginDbRestoreRunRequest;
import com.vn9melody.openerp.modules.plugin.db.dto.PluginDbRestoreVerification;
import com.vn9melody.openerp.modules.plugin.db.proof.S21gTestDatabase;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * TASK-608 M-06 evidence on the real PostgreSQL 16.16 disposable databases
 * {@code s21_dev_g}/{@code s21g_drill_*}: backup proof, restore drill into a
 * pre-provisioned empty schema ({@code --role=<owner> --schema} without
 * {@code --clean}), 4-row/owner/fingerprint verification, production restore
 * with contract-view drop/reprovision and post-restore ACL re-grant, and
 * {@code DROP ROLE prs_*} rc=0 (Q13-11/Q13-12/M06-01..07).
 */
class PluginDbRestorePgTest {

    private S21gTestDatabase.Fixture scope;
    private PluginDbBackupService backup;
    private PluginDbRestoreService restore;
    private byte[] dump;
    private UUID backupId;
    private PluginDbBackupRunDescriptor backupDescriptor;
    private String drillDatabase;

    @BeforeEach
    void setUp() throws Exception {
        S21gTestDatabase.assumeAvailable();
        S21gTestDatabase.ensure();
        backup = S21gTestDatabase.services().backup();
        restore = S21gTestDatabase.services().restore();
        drillDatabase = "s21g_drill_" + Long.toHexString(System.nanoTime());
    }

    private void prepareFixture(String pluginBase, boolean exact) throws Exception {
        scope = exact ? S21gTestDatabase.createFixtureExact(pluginBase)
                : S21gTestDatabase.createFixture(pluginBase);
        dump = S21gTestDatabase.dockerPgDump(S21gTestDatabase.DATABASE, scope.schema);
        backupDescriptor = verifiedBackup();
    }

    @AfterEach
    void tearDown() {
        if (drillDatabase != null) {
            S21gTestDatabase.dropDatabase(drillDatabase);
        }
        S21gTestDatabase.cleanup(scope);
    }

    @Test
    @DisplayName("Drill restores 4 rows into a pre-provisioned empty schema, owner/fingerprint pass, role and DB drop")
    void drillRestoresAndCleansUp() throws Exception {
        prepareFixture("grestore", false);
        S21gTestDatabase.createDrillDatabase(drillDatabase, scope.schema);
        S21gTestDatabase.configureDrillDatabase(drillDatabase);

        PluginDbRestoreRunDescriptor descriptor = activateRestore(PluginDbRestoreMode.DRILL);
        assertEquals(PluginDbRestoreStrategy.DRILL_EMPTY_SCHEMA, descriptor.restoreStrategy());
        assertEquals(drillDatabase, descriptor.targetDatabase());
        assertEquals(scope.schema, descriptor.targetSchema());
        assertTrue(descriptor.targetPreprovisioned());

        S21gTestDatabase.dockerPgRestore(drillDatabase, descriptor.role(), scope.ownerRole,
                scope.schema, false, dump);

        try (Connection drill = java.sql.DriverManager.getConnection(
                S21gTestDatabase.serverUrl(drillDatabase), S21gTestDatabase.ADMIN_USER,
                S21gTestDatabase.ADMIN_PASSWORD)) {
            assertEquals(4L, S21gTestDatabase.queryLong(drill, "SELECT count(*) FROM "
                    + quote(scope.schema) + ".plg_backup_probe"));
            assertEquals(scope.ownerRole, S21gTestDatabase.queryString(drill,
                    "SELECT pg_get_userbyid(relowner) FROM pg_class WHERE oid = "
                            + literal(scope.schema + ".plg_backup_probe") + "::regclass"));
            assertEquals(scope.ownerRole, S21gTestDatabase.queryString(drill,
                    "SELECT pg_get_userbyid(relowner) FROM pg_class WHERE oid = "
                            + literal(scope.schema + ".plg_backup_probe_seq") + "::regclass"));
            String fingerprint = S21gTestDatabase.services().control()
                    .schemaFingerprint(drill, scope.schema);
            assertEquals(backupDescriptor.schemaFingerprint(), fingerprint);

            PluginDbRestoreResultRequest request = new PluginDbRestoreResultRequest(
                    PluginDbRestoreStatus.SUCCEEDED, Instant.now(), fingerprint, 4, null);
            PluginDbRestoreVerification verification = restore.complete(scope.tenantId,
                    scope.pluginKey, descriptor.restoreRunId(), request, "plugin-service:test");
            assertEquals(PluginDbRestoreStatus.VERIFIED, verification.status());
            assertFalse(verification.credentialReissued());
        }

        assertEquals("VERIFIED", restoreRunStatus(descriptor.restoreRunId()));
        assertEquals("PASS", backupRestoreTestStatus(backupId));
        assertFalse(roleExists(descriptor.role()), "prs_* must be dropped (rc=0 path)");
        assertTrue(auditCount(PluginDbCredentialAction.RESTORE_DRILL_SUCCEEDED) >= 1);
        assertTrue(auditCount(PluginDbCredentialAction.RESTORE_ROLE_REVOKED) >= 1);

        restore.cleanupDrillDatabase(drillDatabase);
        try (Connection server = java.sql.DriverManager.getConnection(
                S21gTestDatabase.serverUrl("postgres"), S21gTestDatabase.ADMIN_USER,
                S21gTestDatabase.ADMIN_PASSWORD)) {
            assertEquals(0L, S21gTestDatabase.queryLong(server,
                    "SELECT count(*) FROM pg_database WHERE datname = "
                            + literal(drillDatabase)));
        }
    }

    @Test
    @DisplayName("Production restore drops/reprovisions the contract view, re-grants ACL and verifies 4 view rows")
    void productionRestoreReprovisionsContractViewAndGrants() throws Exception {
        scope = S21gTestDatabase.createFixtureExact("employee");
        createEmployeeContract();
        dump = S21gTestDatabase.dockerPgDump(S21gTestDatabase.DATABASE, scope.schema);
        backupDescriptor = verifiedBackup();
        backupId = backupDescriptor.backupId();

        PluginDbRestoreRunDescriptor descriptor = activateRestore(PluginDbRestoreMode.RESTORE);
        assertEquals(PluginDbRestoreStrategy.RESTORE_IN_PLACE, descriptor.restoreStrategy());

        try (Connection admin = S21gTestDatabase.adminConnection()) {
            assertEquals(0L, S21gTestDatabase.queryLong(admin,
                    "SELECT count(*) FROM pg_class c JOIN pg_namespace n"
                            + " ON n.oid = c.relnamespace WHERE n.nspname = "
                            + literal(scope.schema) + " AND c.relname ="
                            + " 'api_employee_identity_v'"),
                    "Core drops the contract view before the in-place restore");
        }
        assertEquals(1L, auditCount(PluginDbCredentialAction.RESTORE_CONTRACT_VIEW_DROP));

        S21gTestDatabase.dockerPgRestore(S21gTestDatabase.DATABASE, descriptor.role(),
                scope.ownerRole, scope.schema, true, dump);

        String fingerprint;
        try (Connection admin = S21gTestDatabase.adminConnection()) {
            fingerprint = S21gTestDatabase.services().control()
                    .schemaFingerprint(admin, scope.schema);
        }
        PluginDbRestoreResultRequest request = new PluginDbRestoreResultRequest(
                PluginDbRestoreStatus.SUCCEEDED, Instant.now(), fingerprint, 4, null);
        PluginDbRestoreVerification verification = restore.complete(scope.tenantId,
                scope.pluginKey, descriptor.restoreRunId(), request, "plugin-service:test");
        assertEquals(PluginDbRestoreStatus.VERIFIED, verification.status());
        assertFalse(roleExists(descriptor.role()));

        try (Connection admin = S21gTestDatabase.adminConnection()) {
            assertEquals("openerp_meta", S21gTestDatabase.queryString(admin,
                    "SELECT pg_get_userbyid(relowner) FROM pg_class WHERE oid = "
                            + literal(scope.schema + ".api_employee_identity_v")
                            + "::regclass"));
            assertEquals(4L, S21gTestDatabase.queryLong(admin,
                    "SELECT count(*) FROM " + quote(scope.schema) + ".plg_employee_profiles"));
            assertEquals(4L, S21gTestDatabase.queryLongViaRole(admin, scope.appRole,
                    "SELECT count(*) FROM " + quote(scope.schema) + ".plg_employee_profiles"));
            String viewRows = S21gTestDatabase.queryStringViaLoginRole(admin, scope.tenantId,
                    "attendance", "SELECT count(*) FROM " + quote(scope.schema)
                            + ".api_employee_identity_v");
            assertEquals("4", viewRows, "the reprovisioned consumer view returns 4 rows");
        }

        assertEquals("VERIFIED", restoreRunStatus(descriptor.restoreRunId()));
        assertTrue(auditCount(PluginDbCredentialAction.RESTORE_SUCCEEDED) >= 1);
        assertTrue(auditCount(PluginDbCredentialAction.RESTORE_CONTRACT_VIEW_REPROVISION) >= 1);
    }

    @Test
    @DisplayName("Missing drill database fails closed with PLUGIN_DB_RESTORE_DRILL_UNAVAILABLE")
    void missingDrillDatabaseFailsClosed() throws Exception {
        prepareFixture("grestore", false);
        S21gTestDatabase.configureDrillDatabase("s21g_missing_"
                + Long.toHexString(System.nanoTime()));
        ApiException error = assertThrows(ApiException.class, () -> restore.issue(scope.tenantId,
                scope.pluginKey, new PluginDbRestoreRunRequest(backupId, PluginDbRestoreMode.DRILL,
                        "SCHEDULED_DRILL"), "plugin-service:test"));
        assertEquals(503, error.getStatusCode());
        assertEquals(PluginErrorCode.PLUGIN_DB_RESTORE_DRILL_UNAVAILABLE, error.getCode());
        assertEquals(0L, restoreRunCount(), "no restore run may be opened");
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private PluginDbBackupRunDescriptor verifiedBackup() throws Exception {
        PluginDbBackupRunDescriptor descriptor;
        try {
            descriptor = backup.issue(scope.tenantId, scope.pluginKey, "plugin-service:test",
                    "1.0", "SCHEDULED");
            throw new AssertionError("backup issue must wait for DBA settings");
        } catch (ApiException e) {
            assertEquals(PluginErrorCode.PLUGIN_DB_BACKUP_ROLE_UNAVAILABLE, e.getCode());
            S21gTestDatabase.services().settingsGate().applyPendingSettings(
                    (String) e.getParams().get("role"));
        }
        descriptor = backup.issue(scope.tenantId, scope.pluginKey, "plugin-service:test", "1.0",
                "SCHEDULED");
        Path artifact = Path.of(descriptor.storage().locationUri().substring("file:".length()))
                .resolve("backup.dump");
        Files.createDirectories(artifact.getParent());
        Files.write(artifact, dump);
        PluginDbBackupProofRequest request = new PluginDbBackupProofRequest(
                S21gTestDatabase.sha256(dump), null, dump.length, Instant.now(),
                descriptor.schemaFingerprint(), 2, "pg_dump", "16.16", "16.16");
        PluginDbBackupCompletion completion = backup.complete(scope.tenantId, scope.pluginKey,
                descriptor.backupId(), request, "plugin-service:test");
        assertEquals("VERIFIED", completion.status().name());
        backupId = descriptor.backupId();
        return descriptor;
    }

    private PluginDbRestoreRunDescriptor activateRestore(PluginDbRestoreMode mode)
            throws Exception {
        PluginDbRestoreRunRequest request = new PluginDbRestoreRunRequest(backupId, mode,
                mode == PluginDbRestoreMode.DRILL ? "SCHEDULED_DRILL" : "INCIDENT");
        try {
            restore.issue(scope.tenantId, scope.pluginKey, request, "plugin-service:test");
            throw new AssertionError("restore issue must wait for DBA settings");
        } catch (ApiException e) {
            assertEquals(PluginErrorCode.PLUGIN_DB_RESTORE_ROLE_UNAVAILABLE, e.getCode());
            S21gTestDatabase.services().settingsGate().applyPendingSettings(
                    (String) e.getParams().get("role"));
        }
        return restore.issue(scope.tenantId, scope.pluginKey, request, "plugin-service:test");
    }

    private void createEmployeeContract() throws Exception {
        UUID tenantId = scope.tenantId;
        String employeeSchema = scope.schema;
        S21gTestDatabase.services().datasource().ensureDatasource(tenantId, "attendance");
        try (Connection admin = S21gTestDatabase.adminConnection()) {
            admin.setAutoCommit(false);
            S21gTestDatabase.execute(admin, "SET LOCAL ROLE openerp_migrator");
            S21gTestDatabase.execute(admin, "SET LOCAL ROLE " + quote(scope.ownerRole));
            S21gTestDatabase.execute(admin, "CREATE TABLE " + quote(employeeSchema)
                    + ".plg_employee_profiles (id uuid PRIMARY KEY, tenant_id uuid NOT NULL,"
                    + " employee_code varchar(32) NOT NULL, full_name varchar(120) NOT NULL,"
                    + " user_id uuid, status varchar(16) NOT NULL, employee_type varchar(16),"
                    + " exit_date date, updated_at timestamptz NOT NULL DEFAULT now())");
            for (int index = 1; index <= 4; index++) {
                S21gTestDatabase.execute(admin, "INSERT INTO " + quote(employeeSchema)
                        + ".plg_employee_profiles (id, tenant_id, employee_code, full_name,"
                        + " user_id, status, employee_type, updated_at) VALUES"
                        + " (gen_random_uuid(), '" + tenantId + "', 'E00" + index + "',"
                        + " 'Employee " + index + "', NULL, 'ACTIVE', 'FULL_TIME', now())");
            }
            S21gTestDatabase.execute(admin, "RESET ROLE");
            admin.commit();
        }
        S21gTestDatabase.services().contracts().bootstrapProducerSource(tenantId, "employee",
                "employee.identity", "1.0", "s21g-setup");
        S21gTestDatabase.services().contracts().provision(tenantId, "attendance",
                "employee.identity", "1.0", "s21g-setup");
    }

    private long restoreRunCount() throws Exception {
        try (Connection admin = S21gTestDatabase.adminConnection();
             PreparedStatement statement = admin.prepareStatement(
                     "SELECT count(*) FROM core_meta.plugin_db_restore_run WHERE tenant_id = ?")) {
            statement.setObject(1, scope.tenantId);
            try (ResultSet rows = statement.executeQuery()) {
                rows.next();
                return rows.getLong(1);
            }
        }
    }

    private String restoreRunStatus(UUID runId) throws Exception {
        try (Connection admin = S21gTestDatabase.adminConnection();
             PreparedStatement statement = admin.prepareStatement(
                     "SELECT status FROM core_meta.plugin_db_restore_run WHERE id = ?")) {
            statement.setObject(1, runId);
            try (ResultSet rows = statement.executeQuery()) {
                rows.next();
                return rows.getString(1);
            }
        }
    }

    private String backupRestoreTestStatus(UUID id) throws Exception {
        try (Connection admin = S21gTestDatabase.adminConnection();
             PreparedStatement statement = admin.prepareStatement(
                     "SELECT restore_test_status FROM core_meta.plugin_db_backup WHERE id = ?")) {
            statement.setObject(1, id);
            try (ResultSet rows = statement.executeQuery()) {
                rows.next();
                return rows.getString(1);
            }
        }
    }

    private boolean roleExists(String role) throws Exception {
        try (Connection admin = S21gTestDatabase.adminConnection();
             PreparedStatement statement = admin.prepareStatement(
                     "SELECT 1 FROM pg_roles WHERE rolname = ?")) {
            statement.setString(1, role);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next();
            }
        }
    }

    private long auditCount(PluginDbCredentialAction action) throws Exception {
        try (Connection admin = S21gTestDatabase.adminConnection();
             PreparedStatement statement = admin.prepareStatement(
                     "SELECT count(*) FROM core_meta.plugin_db_audit"
                             + " WHERE tenant_id = ? AND plugin_key = ? AND action = ?")) {
            statement.setObject(1, scope.tenantId);
            statement.setString(2, scope.pluginKey);
            statement.setString(3, action.name());
            try (ResultSet rows = statement.executeQuery()) {
                rows.next();
                return rows.getLong(1);
            }
        }
    }

    private String quote(String identifier) {
        return "\"" + identifier.replace("\"", "\"\"") + "\"";
    }

    private String literal(String value) {
        return "'" + value.replace("'", "''") + "'";
    }
}
