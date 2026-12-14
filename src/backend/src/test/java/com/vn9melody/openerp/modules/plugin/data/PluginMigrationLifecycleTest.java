package com.vn9melody.openerp.modules.plugin.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.vn9melody.openerp.core.api.ApiException;
import com.vn9melody.openerp.modules.plugin.artifact.ArtifactStorage;
import com.vn9melody.openerp.modules.plugin.datasource.TenantDatasourceService;
import io.quarkus.test.InjectMock;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.transaction.Transactional;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Sprint 21 / TASK-605-606 evidence on the real PostgreSQL 16.16 test
 * database: provisioner -> migrator -> owner chain, rollback file/checksum,
 * destructive fail-closed guard, separate-transaction audit, advisory lock
 * timeout and the provisioner preflight denial path.
 */
@QuarkusTest
public class PluginMigrationLifecycleTest {

    @Inject
    PluginMigrationExecutor executor;

    @Inject
    TenantDatasourceService datasourceService;

    @Inject
    EntityManager em;

    @Inject
    ObjectMapper objectMapper;

    @InjectMock
    ArtifactStorage artifactStorage;

    @ConfigProperty(name = "quarkus.datasource.jdbc.url")
    String jdbcUrl;

    @ConfigProperty(name = "quarkus.datasource.username")
    String datasourceUser;

    @ConfigProperty(name = "quarkus.datasource.password")
    String datasourcePassword;

    private String schema;
    private String pluginKey;
    private UUID tenantId;
    private boolean coreMetaCreated;

    @BeforeEach
    @Transactional
    void setUp() {
        String suffix = Long.toHexString(System.nanoTime());
        tenantId = UUID.randomUUID();
        pluginKey = "mig-life-" + suffix;
        schema = datasourceService.ensureDatasource(tenantId, pluginKey).schema();
        coreMetaCreated = createCoreMetaFixtures();
    }

    @AfterEach
    @Transactional
    void tearDown() {
        em.createNativeQuery("DROP SCHEMA IF EXISTS " + schema + " CASCADE").executeUpdate();
        revokeMembership(schema + "_owner", "openerp_migrator");
        dropRole(schema + "_owner");
        dropRole(schema + "_backup");
        dropRole(schema + "_app");
        dropRole(readerRole());
        if (coreMetaCreated) {
            executeAdmin("DROP SCHEMA IF EXISTS core_meta CASCADE");
        }
    }

    @Test
    void rollbackUsesDeclaredFileChecksumAndKeepsHistory() throws Exception {
        byte[] up = "CREATE TABLE rollback_item (id uuid PRIMARY KEY);"
                .getBytes(StandardCharsets.UTF_8);
        byte[] down = "DROP TABLE rollback_item;".getBytes(StandardCharsets.UTF_8);
        JsonNode manifest = manifest(migration("1.0.0", "db/V1.0.0__up.sql", up,
                "db/V1.0.0__down.sql", down, false, false));
        JsonNode distribution = bundle("bundle/rollback.zip", Map.of(
                "db/V1.0.0__up.sql", up, "db/V1.0.0__down.sql", down));

        assertEquals(1, executor.migrate(tenantId, pluginKey, "1.0.0", manifest, distribution, schema));
        assertTrue(tableExists("rollback_item"), "up migration must create the table");

        assertEquals(1, executor.rollback(tenantId, pluginKey, "1.0.0", manifest, distribution,
                schema, "1.0.0"));
        assertTrue(!tableExists("rollback_item"), "rollback must drop the table");
        assertEquals("ROLLED_BACK", historyStatus("1.0.0"));

        ApiException again = assertThrows(ApiException.class,
                () -> executor.rollback(tenantId, pluginKey, "1.0.0", manifest, distribution,
                        schema, "1.0.0"));
        assertEquals(PluginMigrationExecutor.CODE_ROLLBACK_UNAPPLIED, again.getCode());
    }

    @Test
    void destructiveMigrationFailsClosedWithoutBackupProofGate() throws Exception {
        byte[] up = "CREATE TABLE destructive_item (id uuid PRIMARY KEY);"
                .getBytes(StandardCharsets.UTF_8);
        JsonNode manifest = manifest(migration("1.0.0", "db/V1.0.0__destructive.sql", up,
                null, null, true, true));
        JsonNode distribution = bundle("bundle/destructive.zip",
                Map.of("db/V1.0.0__destructive.sql", up));

        ApiException error = assertThrows(ApiException.class,
                () -> executor.migrate(tenantId, pluginKey, "1.0.0", manifest, distribution, schema));
        assertEquals(PluginMigrationExecutor.CODE_BACKUP_PROOF_REQUIRED, error.getCode());
        assertTrue(!tableExists("destructive_item"), "destructive DDL must not run");
    }

    @Test
    void auditIsWrittenInSeparateTransactionsEvenWhenDdlFails() throws Exception {
        byte[] up = "CREATE TABLE audit_item (id uuid PRIMARY KEY);".getBytes(StandardCharsets.UTF_8);
        JsonNode manifest = manifest(migration("1.0.0", "db/V1.0.0__audit.sql", up,
                null, null, false, false));
        JsonNode distribution = bundle("bundle/audit.zip", Map.of("db/V1.0.0__audit.sql", up));
        executor.migrate(tenantId, pluginKey, "1.0.0", manifest, distribution, schema);

        Number successAudits = (Number) em.createNativeQuery("""
                        SELECT count(*) FROM core_meta.plugin_db_audit
                         WHERE tenant_id = ?1 AND plugin_key = ?2
                           AND action = 'MIGRATION_ROLE_USED'
                           AND detail->>'phase' IN ('STARTED','SUCCEEDED')
                        """)
                .setParameter(1, tenantId).setParameter(2, pluginKey).getSingleResult();
        assertEquals(2, successAudits.intValue());

        byte[] broken = "CREATE TABLE broken (;".getBytes(StandardCharsets.UTF_8);
        JsonNode brokenManifest = manifest(migration("1.1.0", "db/V1.1.0__broken.sql", broken,
                null, null, false, false));
        JsonNode brokenDistribution = bundle("bundle/broken.zip",
                Map.of("db/V1.1.0__broken.sql", broken));
        assertThrows(RuntimeException.class, () -> executor.migrate(tenantId, pluginKey, "1.1.0",
                brokenManifest, brokenDistribution, schema));

        Number failedAudits = (Number) em.createNativeQuery("""
                        SELECT count(*) FROM core_meta.plugin_db_audit
                         WHERE tenant_id = ?1 AND plugin_key = ?2
                           AND action = 'MIGRATION_ROLE_USED'
                           AND detail->>'phase' = 'FAILED'
                        """)
                .setParameter(1, tenantId).setParameter(2, pluginKey).getSingleResult();
        assertEquals(1, failedAudits.intValue(),
                "audit must survive the rolled-back DDL transaction (S-17)");

        Number runs = (Number) em.createNativeQuery("""
                        SELECT count(*) FROM core_meta.plugin_migration_run
                         WHERE tenant_id = ?1 AND plugin_key = ?2
                        """)
                .setParameter(1, tenantId).setParameter(2, pluginKey).getSingleResult();
        assertTrue(runs.intValue() >= 2, "successful and failed runs are recorded");
    }

    @Test
    void advisoryLockTimeoutFailsOneWriter() throws Exception {
        byte[] up = "CREATE TABLE lock_item (id uuid PRIMARY KEY);".getBytes(StandardCharsets.UTF_8);
        JsonNode manifest = manifest(migration("1.0.0", "db/V1.0.0__lock.sql", up,
                null, null, false, false));
        JsonNode distribution = bundle("bundle/lock.zip", Map.of("db/V1.0.0__lock.sql", up));

        try (Connection blocker = datasourceService.openProvisionerConnection()) {
            blocker.setAutoCommit(true);
            try (PreparedStatement lock = blocker.prepareStatement(
                    "SELECT pg_advisory_lock(hashtext(?))")) {
                lock.setString(1, "plugin_migration:" + schema);
                lock.execute();
            }
            long started = System.currentTimeMillis();
            ApiException error = assertThrows(ApiException.class,
                    () -> executor.migrate(tenantId, pluginKey, "1.0.0", manifest, distribution, schema));
            assertEquals(PluginMigrationExecutor.CODE_LOCK_TIMEOUT, error.getCode());
            assertTrue(System.currentTimeMillis() - started >= 4000,
                    "executor must wait for the configured lock timeout before failing");
            try (PreparedStatement unlock = blocker.prepareStatement(
                    "SELECT pg_advisory_unlock(hashtext(?))")) {
                unlock.setString(1, "plugin_migration:" + schema);
                unlock.execute();
            }
        }
    }

    @Test
    void provisionerPreflightRejectsNonProvisionerLogin() throws Exception {
        String probe = "s21_probe_" + Long.toHexString(System.nanoTime());
        try (Connection admin = datasourceService.openProvisionerConnection();
             Statement statement = admin.createStatement()) {
            statement.execute("CREATE ROLE " + probe
                    + " LOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE PASSWORD 'probe-only'");
            statement.execute("GRANT CONNECT ON DATABASE " + databaseName(admin) + " TO " + probe);
        }
        try (Connection probeConnection = java.sql.DriverManager.getConnection(
                jdbcUrl, probe, "probe-only")) {
            ApiException error = assertThrows(ApiException.class,
                    () -> datasourceService.assertProvisionerReady(probeConnection));
            assertEquals(TenantDatasourceService.CODE_PROVISIONER_NOT_READY, error.getCode());
        } finally {
            executeAdmin("DROP OWNED BY " + probe + " CASCADE");
            executeAdmin("DROP ROLE " + probe);
        }
    }

    private String databaseName(Connection connection) throws Exception {
        try (Statement statement = connection.createStatement();
             ResultSet rows = statement.executeQuery("SELECT current_database()")) {
            rows.next();
            return rows.getString(1);
        }
    }

    private boolean tableExists(String table) {
        Number count = (Number) em.createNativeQuery(
                        "SELECT count(*) FROM information_schema.tables"
                                + " WHERE table_schema = ?1 AND table_name = ?2")
                .setParameter(1, schema).setParameter(2, table).getSingleResult();
        return count.intValue() > 0;
    }

    private String historyStatus(String version) {
        return (String) em.createNativeQuery("SELECT status FROM " + schema
                        + ".plugin_schema_history WHERE version = ?1")
                .setParameter(1, version).getSingleResult();
    }

    private JsonNode manifest(Map<String, Object> entry) throws Exception {
        return objectMapper.readTree(objectMapper.writeValueAsString(Map.of(
                "migrations", List.of(entry))));
    }

    private Map<String, Object> migration(String version, String file, byte[] sql,
                                          String rollbackFile, byte[] rollbackSql,
                                          boolean destructive, boolean requiresBackup) {
        Map<String, Object> entry = new LinkedHashMap<>();
        entry.put("version", version);
        entry.put("file", file);
        entry.put("checksum", PluginMigrationExecutor.checksum(sql));
        entry.put("description", "test " + version);
        if (rollbackFile != null) {
            entry.put("rollback_file", rollbackFile);
            entry.put("rollback_checksum", PluginMigrationExecutor.checksum(rollbackSql));
        }
        entry.put("destructive", destructive);
        entry.put("requires_backup", requiresBackup);
        return entry;
    }

    private JsonNode bundle(String ref, Map<String, byte[]> entries) throws Exception {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(output)) {
            for (Map.Entry<String, byte[]> entry : entries.entrySet()) {
                zip.putNextEntry(new ZipEntry(entry.getKey()));
                zip.write(entry.getValue());
                zip.closeEntry();
            }
        }
        byte[] bytes = output.toByteArray();
        when(artifactStorage.open(ref)).thenAnswer(invocation -> new ByteArrayInputStream(bytes));
        return objectMapper.readTree("{\"artifact_ref\":\"" + ref + "\"}");
    }

    private boolean createCoreMetaFixtures() {
        try (Connection connection = datasourceService.openProvisionerConnection();
             Statement statement = connection.createStatement()) {
            try (ResultSet rows = statement.executeQuery(
                    "SELECT to_regclass('core_meta.plugin_db_audit')")) {
                rows.next();
                if (rows.getObject(1) != null) {
                    return false;
                }
            }
            // Package A migration is not part of this package yet; the minimal
            // control-plane tables mirror DES-DB 3.5/3.6 so the audit evidence
            // can run on the real database. They are dropped in teardown when
            // this test created them.
            statement.execute("CREATE SCHEMA IF NOT EXISTS core_meta");
            statement.execute("""
                    CREATE TABLE IF NOT EXISTS core_meta.plugin_db_audit (
                        id bigserial PRIMARY KEY,
                        tenant_id uuid NOT NULL,
                        plugin_key varchar(100) NOT NULL,
                        credential_id uuid,
                        generation integer,
                        action varchar(64) NOT NULL, -- S-26: longest action is 41 chars
                        actor varchar(128) NOT NULL,
                        trace_id varchar(64),
                        detail jsonb NOT NULL DEFAULT '{}'::jsonb,
                        created_at timestamptz NOT NULL DEFAULT now())
                    """);
            statement.execute("""
                    CREATE TABLE IF NOT EXISTS core_meta.plugin_migration_run (
                        id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
                        tenant_id uuid NOT NULL,
                        plugin_key varchar(100) NOT NULL,
                        schema_name varchar(63) NOT NULL,
                        version varchar(32) NOT NULL,
                        direction varchar(8) NOT NULL,
                        checksum varchar(80) NOT NULL,
                        status varchar(16) NOT NULL,
                        started_at timestamptz NOT NULL DEFAULT now(),
                        finished_at timestamptz,
                        execution_ms bigint,
                        applied_by varchar(63) NOT NULL,
                        backup_ref varchar(255),
                        error_code varchar(80),
                        error_detail text,
                        trace_id varchar(64))
                    """);
            statement.execute("GRANT USAGE ON SCHEMA core_meta TO openerp_migrator");
            statement.execute("GRANT INSERT, SELECT ON core_meta.plugin_db_audit TO openerp_migrator");
            statement.execute("GRANT USAGE, SELECT ON SEQUENCE core_meta.plugin_db_audit_id_seq"
                    + " TO openerp_migrator");
            statement.execute("GRANT INSERT, SELECT ON core_meta.plugin_migration_run"
                    + " TO openerp_migrator");
            return true;
        } catch (Exception e) {
            throw new IllegalStateException("Cannot create core_meta test fixtures", e);
        }
    }

    private void executeAdmin(String sql) {
        try (Connection connection = datasourceService.openProvisionerConnection();
             Statement statement = connection.createStatement()) {
            statement.execute(sql);
        } catch (Exception e) {
            throw new IllegalStateException("Admin statement failed: " + sql, e);
        }
    }

    private String readerRole() {
        String rest = schema.substring("tenant_".length());
        int separator = rest.indexOf('_');
        return "tenant_" + (separator > 0 ? rest.substring(0, separator) : rest) + "_reader";
    }

    private void revokeMembership(String role, String member) {
        Number exists = (Number) em.createNativeQuery(
                        "SELECT count(*) FROM pg_roles WHERE rolname = ?1")
                .setParameter(1, role).getSingleResult();
        if (exists.intValue() == 0) {
            return;
        }
        em.createNativeQuery("REVOKE " + role + " FROM " + member).executeUpdate();
    }

    private void dropRole(String role) {
        Number exists = (Number) em.createNativeQuery(
                        "SELECT count(*) FROM pg_roles WHERE rolname = ?1")
                .setParameter(1, role).getSingleResult();
        if (exists.intValue() == 0) {
            return;
        }
        em.createNativeQuery("DROP OWNED BY " + role + " CASCADE").executeUpdate();
        em.createNativeQuery("DROP ROLE " + role).executeUpdate();
    }
}
