package com.vn9melody.openerp.modules.plugin.data;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.vn9melody.openerp.core.api.ApiException;
import com.vn9melody.openerp.modules.plugin.api.PluginErrorCode;
import com.vn9melody.openerp.modules.plugin.artifact.ArtifactStorage;
import com.vn9melody.openerp.modules.plugin.datasource.TenantDatasourceService;
import com.vn9melody.openerp.modules.plugin.service.PluginSemver;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Instance;
import jakarta.inject.Inject;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

/**
 * Runs the migrations declared by a plugin bundle and records them in the
 * tenant schema. Plugin containers no longer run Flyway or hold DDL rights.
 *
 * <p>Sprint 21 / TASK-605-606: migrations execute through the dedicated
 * provisioning identity ({@code openerp_provisioner}) and the
 * {@code SET LOCAL ROLE openerp_migrator -> <schema>_owner} chain. A single
 * writer is enforced with a transaction-scoped advisory lock, normalized
 * SHA-256 checksums are compared before applying, rollback metadata is stored
 * in {@code plugin_schema_history}, and destructive/requires_backup
 * migrations fail closed unless a backup proof gate approves them.</p>
 *
 * <p>Audit ({@code MIGRATION_ROLE_USED}) is written by {@code openerp_migrator}
 * in separate transactions before and after the DDL transaction (S-17); the
 * schema owner is never asked to insert audit rows and audit is never rolled
 * back with a failed DDL.</p>
 */
@ApplicationScoped
public class PluginMigrationExecutor {

    private static final Logger LOG = Logger.getLogger(PluginMigrationExecutor.class);
    private static final int MAX_MIGRATION_BYTES = 5 * 1024 * 1024;
    private static final String ACTION_MIGRATION_ROLE_USED = "MIGRATION_ROLE_USED";
    private static final String ACTION_BACKUP_PROOF_CHECK = "BACKUP_PROOF_CHECK";
    private static final String ACTION_BACKUP_PROOF_DENIED = "BACKUP_PROOF_DENIED";
    private static final String ACTION_PROVISIONER_NOT_READY = "PROVISIONER_NOT_READY";
    private static final String OPERATION_MIGRATION_DESTRUCTIVE = "MIGRATION_DESTRUCTIVE";

    public static final String CODE_PROVISIONER_NOT_READY =
            TenantDatasourceService.CODE_PROVISIONER_NOT_READY;
    public static final String CODE_LOCK_TIMEOUT = "PLUGIN_MIGRATION_LOCK_TIMEOUT";
    public static final String CODE_BACKUP_PROOF_REQUIRED =
            PluginErrorCode.PLUGIN_DB_BACKUP_PROOF_REQUIRED;
    public static final String CODE_ROLLBACK_MISSING = "PLUGIN_MIGRATION_ROLLBACK_MISSING";
    public static final String CODE_ROLLBACK_UNAPPLIED = "PLUGIN_MIGRATION_ROLLBACK_UNAPPLIED";

    /**
     * Hook implemented by the Sprint 21 backup proof gate (TASK-616). The
     * migration executor must not run destructive/requires_backup DDL without
     * a valid attestation token, so an absent bean fails closed.
     */
    public interface BackupProofGate {
        void assertProof(UUID tenantId, String pluginKey, String schema, String version,
                         String operation, boolean requiresBackup);
    }

    public record Migration(String version, String file, String checksum, String description,
                            String rollbackFile, String rollbackChecksum,
                            boolean destructive, boolean requiresBackup) {}

    private record HistoryRow(String checksum, String status) {}

    @Inject
    ArtifactStorage artifactStorage;

    @Inject
    TenantDatasourceService datasourceService;

    @Inject
    ObjectMapper objectMapper;

    @Inject
    Instance<BackupProofGate> backupProofGate;

    /** Mounted directory with {@code <pluginKey>/<file>} when no artifact bundle is uploaded. */
    @ConfigProperty(name = "openerp.plugin.migrations.dir")
    java.util.Optional<String> migrationsDir;

    @ConfigProperty(name = "openerp.plugin.db.migrator.role", defaultValue = "openerp_migrator")
    String migratorRole = "openerp_migrator";

    @ConfigProperty(name = "openerp.plugin.db.migration.lock-timeout-ms", defaultValue = "5000")
    long lockTimeoutMs = 5000L;

    @ConfigProperty(name = "openerp.plugin.datasource.schema-prefix", defaultValue = "tenant_")
    String schemaPrefix = "tenant_";

    public int migrate(UUID tenantId, String pluginKey, String pluginVersion, JsonNode manifest,
                       JsonNode distribution, String schema) {
        assertManagedSchema(schema);
        List<Migration> migrations = parse(manifest != null ? manifest.path("migrations") : null);
        if (migrations.isEmpty()) {
            return 0;
        }
        migrations.sort(Comparator.comparing(item -> PluginSemver.Version.parse(item.version())));
        Map<String, byte[]> files = loadFiles(pluginKey,
                migrations.stream().map(Migration::file).toList(), distribution);
        long startedAt = System.currentTimeMillis();
        audit(tenantId, pluginKey, schema, pluginVersion, "STARTED", "UP", null,
                ACTION_MIGRATION_ROLE_USED);
        try {
            int applied = apply(tenantId, pluginKey, schema, migrations, files);
            recordRun(tenantId, pluginKey, schema, pluginVersion, "UP", "SUCCEEDED",
                    migrations.get(migrations.size() - 1).checksum(), startedAt,
                    System.currentTimeMillis(), null);
            audit(tenantId, pluginKey, schema, pluginVersion, "SUCCEEDED", "UP", null,
                    ACTION_MIGRATION_ROLE_USED);
            LOG.infof("Plugin migrations: %s@%s applied %d migration(s) to %s",
                    pluginKey, pluginVersion, applied, schema);
            return applied;
        } catch (RuntimeException e) {
            String code = errorCode(e);
            if (CODE_PROVISIONER_NOT_READY.equals(code)) {
                auditProvisionerNotReady(tenantId, pluginKey, schema, pluginVersion);
            }
            recordRun(tenantId, pluginKey, schema, pluginVersion, "UP", "FAILED",
                    migrations.get(migrations.size() - 1).checksum(), startedAt,
                    System.currentTimeMillis(), code);
            audit(tenantId, pluginKey, schema, pluginVersion, "FAILED", "UP", code,
                    ACTION_MIGRATION_ROLE_USED);
            LOG.errorf("Plugin migration failed plugin=%s version=%s schema=%s code=%s: %s",
                    pluginKey, pluginVersion, schema, code, e.getMessage());
            throw e;
        }
    }

    /**
     * Applies the declared rollback file for one applied migration. The
     * rollback file/checksum come from the manifest and are verified before
     * any SQL runs; history keeps the row and only changes its status.
     */
    public int rollback(UUID tenantId, String pluginKey, String pluginVersion, JsonNode manifest,
                        JsonNode distribution, String schema, String targetVersion) {
        assertManagedSchema(schema);
        List<Migration> migrations = parse(manifest != null ? manifest.path("migrations") : null);
        Migration migration = migrations.stream()
                .filter(item -> item.version().equals(targetVersion))
                .findFirst()
                .orElseThrow(() -> new ApiException(400, CODE_ROLLBACK_MISSING,
                        "Migration version is not declared in the manifest: " + targetVersion));
        if (migration.rollbackFile() == null || migration.rollbackFile().isBlank()
                || migration.rollbackChecksum() == null || migration.rollbackChecksum().isBlank()) {
            throw new ApiException(400, CODE_ROLLBACK_MISSING,
                    "Migration has no rollback file/checksum: " + targetVersion);
        }
        Map<String, byte[]> files = loadFiles(pluginKey, List.of(migration.rollbackFile()), distribution);
        byte[] content = files.get(migration.rollbackFile());
        if (content == null) {
            throw new ApiException(400, CODE_ROLLBACK_MISSING,
                    "Rollback file is missing from the bundle: " + migration.rollbackFile());
        }
        if (!checksum(content).equals(migration.rollbackChecksum())) {
            throw new ApiException(400, PluginErrorCode.PLUGIN_MIGRATION_CHECKSUM_MISMATCH,
                    "Rollback checksum does not match the manifest: " + targetVersion);
        }
        long startedAt = System.currentTimeMillis();
        audit(tenantId, pluginKey, schema, targetVersion, "STARTED", "DOWN", null,
                ACTION_MIGRATION_ROLE_USED);
        try {
            int rolledBack = applyRollback(tenantId, pluginKey, schema, migration, content);
            recordRun(tenantId, pluginKey, schema, targetVersion, "DOWN", "ROLLED_BACK",
                    migration.checksum(), startedAt, System.currentTimeMillis(), null);
            audit(tenantId, pluginKey, schema, targetVersion, "ROLLED_BACK", "DOWN", null,
                    ACTION_MIGRATION_ROLE_USED);
            return rolledBack;
        } catch (RuntimeException e) {
            String code = errorCode(e);
            if (CODE_PROVISIONER_NOT_READY.equals(code)) {
                auditProvisionerNotReady(tenantId, pluginKey, schema, targetVersion);
            }
            recordRun(tenantId, pluginKey, schema, targetVersion, "DOWN", "FAILED",
                    migration.checksum(), startedAt, System.currentTimeMillis(), code);
            audit(tenantId, pluginKey, schema, targetVersion, "FAILED", "DOWN", code,
                    ACTION_MIGRATION_ROLE_USED);
            throw e;
        }
    }

    private int apply(UUID tenantId, String pluginKey, String schema, List<Migration> migrations,
                      Map<String, byte[]> files) {
        return inProvisioningTransaction(tenantId, schema, connection -> {
            String provisioner = currentUser(connection);
            ensureHistory(connection, schema);
            Map<String, HistoryRow> history = history(connection, schema);
            int count = 0;
            for (Migration migration : migrations) {
                byte[] content = files.get(migration.file());
                if (content == null) {
                    throw new PluginDataException(PluginDataException.Code.INVALID_QUERY,
                            "PLUGIN_DATA_MIGRATION_FILE_MISSING:" + migration.file());
                }
                String checksum = checksum(content);
                if (!checksum.equals(migration.checksum())) {
                    throw new ApiException(400, PluginErrorCode.PLUGIN_MIGRATION_CHECKSUM_MISMATCH,
                            "Migration checksum does not match the manifest: " + migration.version());
                }
                HistoryRow previous = history.get(migration.version());
                if (previous != null && "APPLIED".equals(previous.status())) {
                    if (!previous.checksum().equals(checksum)) {
                        throw new ApiException(400, PluginErrorCode.PLUGIN_MIGRATION_CHECKSUM_MISMATCH,
                                "Migration was already applied with another checksum: "
                                        + migration.version());
                    }
                    continue;
                }
                requireBackupProof(tenantId, pluginKey, schema, migration);
                long executionStart = System.currentTimeMillis();
                execute(connection, new String(content, StandardCharsets.UTF_8));
                insertHistory(connection, schema, migration, provisioner,
                        System.currentTimeMillis() - executionStart);
                count++;
            }
            return count;
        });
    }

    private int applyRollback(UUID tenantId, String pluginKey, String schema, Migration migration,
                              byte[] content) {
        return inProvisioningTransaction(tenantId, schema, connection -> {
            ensureHistory(connection, schema);
            Map<String, HistoryRow> history = history(connection, schema);
            HistoryRow previous = history.get(migration.version());
            if (previous == null || !"APPLIED".equals(previous.status())) {
                throw new ApiException(409, CODE_ROLLBACK_UNAPPLIED,
                        "Migration is not in APPLIED state: " + migration.version());
            }
            if (!previous.checksum().equals(migration.checksum())) {
                throw new ApiException(400, PluginErrorCode.PLUGIN_MIGRATION_CHECKSUM_MISMATCH,
                        "Applied checksum differs from the manifest for " + migration.version());
            }
            if (migration.destructive() || migration.requiresBackup()) {
                requireBackupProof(tenantId, pluginKey, schema, migration);
            }
            execute(connection, new String(content, StandardCharsets.UTF_8));
            try (PreparedStatement statement = connection.prepareStatement(
                    "UPDATE " + quote(schema) + ".plugin_schema_history"
                            + " SET status = 'ROLLED_BACK' WHERE version = ?")) {
                statement.setString(1, migration.version());
                statement.executeUpdate();
            }
            return 1;
        });
    }

    private interface ProvisioningWork {
        int run(Connection connection) throws SQLException;
    }

    private int inProvisioningTransaction(UUID tenantId, String schema, ProvisioningWork work) {
        try (Connection connection = datasourceService.openProvisionerConnection()) {
            boolean previousAutoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);
            try {
                datasourceService.assertProvisionerReady(connection);
                setLocalRole(connection, migratorRole);
                setLocalRole(connection, schema + "_owner");
                setLocal(connection, "search_path", schema + ", pg_catalog");
                if (tenantId != null) {
                    setLocal(connection, "app.current_tenant_id", tenantId.toString());
                }
                setLocal(connection, "lock_timeout", String.valueOf(lockTimeoutMs));
                advisoryLock(connection, schema);
                int outcome = work.run(connection);
                resetRole(connection);
                connection.commit();
                return outcome;
            } catch (SQLException e) {
                rollbackQuietly(connection);
                throw mapSqlException(schema, e);
            } catch (RuntimeException e) {
                rollbackQuietly(connection);
                throw e;
            } finally {
                try {
                    connection.setAutoCommit(previousAutoCommit);
                } catch (SQLException ignored) {
                    // connection is closed below
                }
            }
        } catch (SQLException e) {
            throw new ApiException(503, CODE_PROVISIONER_NOT_READY,
                    "Cannot open the plugin provisioning connection: " + e.getMessage());
        }
    }

    private void assertManagedSchema(String schema) {
        boolean valid = schema != null && schema.startsWith(schemaPrefix)
                && schema.length() > schemaPrefix.length()
                && schema.matches("[A-Za-z0-9_]+");
        if (valid) {
            String rest = schema.substring(schemaPrefix.length());
            int separator = rest.indexOf('_');
            valid = separator == 8
                    && rest.substring(0, separator).matches("[0-9a-f]{8}")
                    && !rest.substring(separator + 1).isBlank()
                    && rest.substring(separator + 1).matches("[a-z0-9_]+");
        }
        if (!valid) {
            throw new PluginDataException(PluginDataException.Code.INVALID_QUERY,
                    "PLUGIN_DATA_MIGRATION_SCHEMA_INVALID:" + schema);
        }
    }

    private void requireBackupProof(UUID tenantId, String pluginKey, String schema, Migration migration) {
        if (!migration.destructive() && !migration.requiresBackup()) {
            return;
        }
        if (backupProofGate == null || backupProofGate.isUnsatisfied()) {
            audit(tenantId, pluginKey, schema, migration.version(), "DENIED", "UP",
                    CODE_BACKUP_PROOF_REQUIRED, ACTION_BACKUP_PROOF_DENIED);
            throw new ApiException(409, CODE_BACKUP_PROOF_REQUIRED,
                    "Destructive/requires_backup migration needs a valid backup proof: "
                            + migration.version());
        }
        try {
            backupProofGate.get().assertProof(tenantId, pluginKey, schema, migration.version(),
                    OPERATION_MIGRATION_DESTRUCTIVE, migration.requiresBackup());
            audit(tenantId, pluginKey, schema, migration.version(), "CHECKED", "UP", null,
                    ACTION_BACKUP_PROOF_CHECK);
        } catch (RuntimeException e) {
            audit(tenantId, pluginKey, schema, migration.version(), "DENIED", "UP", errorCode(e),
                    ACTION_BACKUP_PROOF_DENIED);
            throw e;
        }
    }

    private void audit(UUID tenantId, String pluginKey, String schema, String version,
                       String phase, String direction, String errorCode, String action) {
        if (tenantId == null) {
            return;
        }
        try (Connection connection = datasourceService.openProvisionerConnection()) {
            if (!relationExists(connection, "core_meta.plugin_db_audit")) {
                LOG.debugf("Audit table is absent; skipping %s for %s/%s", action, tenantId, pluginKey);
                return;
            }
            connection.setAutoCommit(false);
            try {
                setLocalRole(connection, migratorRole);
                Map<String, Object> detail = new LinkedHashMap<>();
                detail.put("schema", schema);
                detail.put("version", version);
                detail.put("phase", phase);
                detail.put("direction", direction);
                if (errorCode != null) {
                    detail.put("error_code", errorCode);
                }
                try (PreparedStatement statement = connection.prepareStatement("""
                        INSERT INTO core_meta.plugin_db_audit
                            (tenant_id, plugin_key, action, actor, trace_id, detail)
                        VALUES (?, ?, ?, session_user::text, NULL, CAST(? AS jsonb))
                        """)) {
                    statement.setObject(1, tenantId);
                    statement.setString(2, pluginKey);
                    statement.setString(3, action);
                    statement.setString(4, objectMapper.writeValueAsString(detail));
                    statement.executeUpdate();
                }
                connection.commit();
            } catch (SQLException | IOException | RuntimeException e) {
                rollbackQuietly(connection);
                LOG.warnf("Audit %s failed for %s/%s schema=%s: %s",
                        action, tenantId, pluginKey, schema, e.getMessage());
            }
        } catch (SQLException e) {
            LOG.warnf("Audit connection failed for %s/%s: %s", tenantId, pluginKey, e.getMessage());
        }
    }

    /**
     * Design §9.3: a provisioner preflight denial is audited as
     * {@code PROVISIONER_NOT_READY}. The provisioner/migrator path is by
     * definition unavailable, so use the Core app identity (which has
     * INSERT/SELECT on the audit table and its sequence in V11.0.0).
     */
    private void auditProvisionerNotReady(UUID tenantId, String pluginKey, String schema,
                                          String version) {
        if (tenantId == null) {
            return;
        }
        try (Connection connection = datasourceService.openAdminConnection()) {
            if (!relationExists(connection, "core_meta.plugin_db_audit")) {
                return;
            }
            connection.setAutoCommit(false);
            try {
                setLocalRole(connection, "openerp_app");
                Map<String, Object> detail = new LinkedHashMap<>();
                detail.put("schema", schema);
                detail.put("version", version);
                detail.put("error_code", CODE_PROVISIONER_NOT_READY);
                try (PreparedStatement statement = connection.prepareStatement("""
                        INSERT INTO core_meta.plugin_db_audit
                            (tenant_id, plugin_key, action, actor, trace_id, detail)
                        VALUES (?, ?, ?, session_user::text, NULL, CAST(? AS jsonb))
                        """)) {
                    statement.setObject(1, tenantId);
                    statement.setString(2, pluginKey);
                    statement.setString(3, ACTION_PROVISIONER_NOT_READY);
                    statement.setString(4, objectMapper.writeValueAsString(detail));
                    statement.executeUpdate();
                }
                connection.commit();
            } catch (SQLException | IOException | RuntimeException e) {
                rollbackQuietly(connection);
                LOG.warnf("PROVISIONER_NOT_READY audit failed for %s/%s: %s",
                        tenantId, pluginKey, e.getMessage());
            }
        } catch (SQLException e) {
            LOG.warnf("PROVISIONER_NOT_READY audit connection failed for %s/%s: %s",
                    tenantId, pluginKey, e.getMessage());
        }
    }

    private void recordRun(UUID tenantId, String pluginKey, String schema, String version,
                           String direction, String status, String checksum, long startedAt,
                           long finishedAt, String errorCode) {
        if (tenantId == null) {
            return;
        }
        try (Connection connection = datasourceService.openProvisionerConnection()) {
            if (!relationExists(connection, "core_meta.plugin_migration_run")) {
                return;
            }
            connection.setAutoCommit(false);
            try {
                setLocalRole(connection, migratorRole);
                try (PreparedStatement statement = connection.prepareStatement("""
                        INSERT INTO core_meta.plugin_migration_run
                            (tenant_id, plugin_key, schema_name, version, direction, checksum,
                             status, started_at, finished_at, execution_ms, applied_by, error_code)
                        VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, session_user::text, ?)
                        """)) {
                    statement.setObject(1, tenantId);
                    statement.setString(2, pluginKey);
                    statement.setString(3, schema);
                    statement.setString(4, version);
                    statement.setString(5, direction);
                    statement.setString(6, checksum == null ? "" : checksum);
                    statement.setString(7, status);
                    statement.setTimestamp(8, new Timestamp(startedAt));
                    statement.setTimestamp(9, new Timestamp(finishedAt));
                    statement.setLong(10, Math.max(0L, finishedAt - startedAt));
                    statement.setString(11, errorCode);
                    statement.executeUpdate();
                }
                connection.commit();
            } catch (SQLException e) {
                rollbackQuietly(connection);
                if (!"23505".equals(e.getSQLState())) {
                    LOG.warnf("Migration run record failed for %s/%s: %s",
                            tenantId, pluginKey, e.getMessage());
                }
            }
        } catch (SQLException e) {
            LOG.warnf("Migration run connection failed for %s/%s: %s",
                    tenantId, pluginKey, e.getMessage());
        }
    }

    private void ensureHistory(Connection connection, String schema) throws SQLException {
        execute(connection, "CREATE TABLE IF NOT EXISTS " + quote(schema) + ".plugin_schema_history ("
                + "version varchar(32) PRIMARY KEY,"
                + "description text,"
                + "checksum varchar(80) NOT NULL,"
                + "installed_at timestamptz NOT NULL DEFAULT now())");
        execute(connection, "ALTER TABLE " + quote(schema) + ".plugin_schema_history"
                + " ADD COLUMN IF NOT EXISTS rollback_file varchar(255),"
                + " ADD COLUMN IF NOT EXISTS rollback_checksum varchar(80),"
                + " ADD COLUMN IF NOT EXISTS destructive boolean NOT NULL DEFAULT false,"
                + " ADD COLUMN IF NOT EXISTS applied_by varchar(63),"
                + " ADD COLUMN IF NOT EXISTS execution_ms bigint,"
                + " ADD COLUMN IF NOT EXISTS status varchar(16) NOT NULL DEFAULT 'APPLIED',"
                + " ADD COLUMN IF NOT EXISTS backup_ref varchar(255)");
    }

    private Map<String, HistoryRow> history(Connection connection, String schema) throws SQLException {
        Map<String, HistoryRow> applied = new HashMap<>();
        try (Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery("SELECT version, checksum, status FROM "
                     + quote(schema) + ".plugin_schema_history")) {
            while (resultSet.next()) {
                applied.put(resultSet.getString(1),
                        new HistoryRow(resultSet.getString(2), resultSet.getString(3)));
            }
        }
        return applied;
    }

    private void insertHistory(Connection connection, String schema, Migration migration,
                               String appliedBy, long executionMs) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "INSERT INTO " + quote(schema) + ".plugin_schema_history"
                        + " (version, description, checksum, rollback_file, rollback_checksum,"
                        + " destructive, applied_by, execution_ms, status)"
                        + " VALUES (?, ?, ?, ?, ?, ?, ?, ?, 'APPLIED')"
                        + " ON CONFLICT (version) DO UPDATE SET"
                        + " description = EXCLUDED.description,"
                        + " checksum = EXCLUDED.checksum,"
                        + " rollback_file = EXCLUDED.rollback_file,"
                        + " rollback_checksum = EXCLUDED.rollback_checksum,"
                        + " destructive = EXCLUDED.destructive,"
                        + " applied_by = EXCLUDED.applied_by,"
                        + " execution_ms = EXCLUDED.execution_ms,"
                        + " status = 'APPLIED'")) {
            statement.setString(1, migration.version());
            statement.setString(2, migration.description());
            statement.setString(3, migration.checksum());
            statement.setString(4, migration.rollbackFile());
            statement.setString(5, migration.rollbackChecksum());
            statement.setBoolean(6, migration.destructive() || migration.requiresBackup());
            statement.setString(7, appliedBy);
            statement.setLong(8, Math.max(0L, executionMs));
            statement.executeUpdate();
        }
    }

    private void advisoryLock(Connection connection, String schema) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT pg_advisory_xact_lock(hashtext(?))")) {
            statement.setString(1, "plugin_migration:" + schema);
            statement.execute();
        }
    }

    private void setLocalRole(Connection connection, String role) throws SQLException {
        if (role == null || !role.matches("[A-Za-z0-9_]+")) {
            throw new ApiException(500, CODE_PROVISIONER_NOT_READY, "Invalid migration role name");
        }
        execute(connection, "SET LOCAL ROLE " + quote(role));
    }

    private void resetRole(Connection connection) throws SQLException {
        execute(connection, "RESET ROLE");
    }

    private void setLocal(Connection connection, String key, String value) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("SELECT set_config(?, ?, true)")) {
            statement.setString(1, key);
            statement.setString(2, value);
            statement.execute();
        }
    }

    private String currentUser(Connection connection) throws SQLException {
        try (Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery("SELECT session_user")) {
            resultSet.next();
            return resultSet.getString(1);
        }
    }

    private boolean relationExists(Connection connection, String qualifiedName) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("SELECT to_regclass(?)")) {
            statement.setString(1, qualifiedName);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() && resultSet.getObject(1) != null;
            }
        }
    }

    private void execute(Connection connection, String sql) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.execute(sql);
        }
    }

    private void rollbackQuietly(Connection connection) {
        try {
            connection.rollback();
        } catch (SQLException ignored) {
            // best effort
        }
    }

    private RuntimeException mapSqlException(String schema, SQLException e) {
        if ("55P03".equals(e.getSQLState())) {
            return new ApiException(409, CODE_LOCK_TIMEOUT,
                    "Another migration is running for schema " + schema);
        }
        return new PluginDataException(PluginDataException.Code.EXECUTION_FAILED,
                "PLUGIN_DATA_MIGRATION_FAILED", e);
    }

    private String errorCode(RuntimeException e) {
        if (e instanceof ApiException apiException) {
            return apiException.getCode();
        }
        if (e instanceof PluginDataException dataException) {
            return dataException.code().name();
        }
        return "PLUGIN_DATA_MIGRATION_FAILED";
    }

    private Map<String, byte[]> loadFiles(String pluginKey, List<String> wanted, JsonNode distribution) {
        String artifactRef = distribution != null ? distribution.path("artifact_ref").asText("") : "";
        if (!artifactRef.isBlank()) {
            try (InputStream bundle = artifactStorage.open(artifactRef)) {
                return readBundle(bundle, wanted);
            } catch (IOException e) {
                throw new PluginDataException(PluginDataException.Code.EXECUTION_FAILED,
                        "PLUGIN_DATA_MIGRATION_BUNDLE_INVALID", e);
            }
        }
        return readDirectory(pluginKey, wanted);
    }

    static List<Migration> parse(JsonNode migrationsNode) {
        List<Migration> migrations = new ArrayList<>();
        if (migrationsNode == null || !migrationsNode.isArray()) {
            return migrations;
        }
        Set<String> versions = new HashSet<>();
        for (JsonNode node : migrationsNode) {
            String version = node.path("version").asText("");
            String file = node.path("file").asText("");
            String checksum = node.path("checksum").asText("");
            if (version.isBlank() || file.isBlank() || checksum.isBlank()) {
                throw new PluginDataException(PluginDataException.Code.INVALID_QUERY,
                        "PLUGIN_DATA_MIGRATION_INVALID");
            }
            try {
                PluginSemver.Version.parse(version);
            } catch (IllegalArgumentException e) {
                throw new PluginDataException(PluginDataException.Code.INVALID_QUERY,
                        "PLUGIN_DATA_MIGRATION_VERSION_INVALID:" + version);
            }
            if (!versions.add(version)) {
                throw new PluginDataException(PluginDataException.Code.INVALID_QUERY,
                        "PLUGIN_DATA_MIGRATION_VERSION_DUPLICATE:" + version);
            }
            String rollbackFile = normalizeOrNull(node.path("rollback_file").asText(null));
            String rollbackChecksum = blankToNull(node.path("rollback_checksum").asText(null));
            migrations.add(new Migration(version, normalize(file), checksum,
                    node.path("description").asText(""), rollbackFile, rollbackChecksum,
                    node.path("destructive").asBoolean(false),
                    node.path("requires_backup").asBoolean(false)));
        }
        return migrations;
    }

    /** Reads the declared migration files from the mounted plugin migration directory. */
    private Map<String, byte[]> readDirectory(String pluginKey, List<String> wanted) {
        String root = migrationsDir.orElse("").trim();
        Path base = null;
        if (!root.isEmpty()) {
            Path candidate = Path.of(root, pluginKey).toAbsolutePath().normalize();
            if (Files.isDirectory(candidate)) {
                base = candidate;
            }
        }
        if (base == null) {
            Path candidate1 = Path.of("plugins", pluginKey, "migrations").toAbsolutePath().normalize();
            Path candidate2 = Path.of("..", "..", "plugins", pluginKey, "migrations").toAbsolutePath().normalize();
            if (Files.isDirectory(candidate1)) {
                base = candidate1;
            } else if (Files.isDirectory(candidate2)) {
                base = candidate2;
            }
        }
        if (base == null) {
            throw new PluginDataException(PluginDataException.Code.INVALID_QUERY,
                    "PLUGIN_DATA_MIGRATION_BUNDLE_MISSING");
        }
        Map<String, byte[]> files = new HashMap<>();
        for (String name : wanted) {
            Path file = base.resolve(name).normalize();
            if (!file.startsWith(base)) {
                throw new PluginDataException(PluginDataException.Code.INVALID_QUERY,
                        "PLUGIN_DATA_MIGRATION_FILE_INVALID:" + name);
            }
            try {
                if (!Files.isRegularFile(file) || Files.size(file) > MAX_MIGRATION_BYTES) {
                    throw new PluginDataException(PluginDataException.Code.INVALID_QUERY,
                            "PLUGIN_DATA_MIGRATION_FILE_MISSING:" + name);
                }
                files.put(name, Files.readAllBytes(file));
            } catch (IOException e) {
                throw new PluginDataException(PluginDataException.Code.EXECUTION_FAILED,
                        "PLUGIN_DATA_MIGRATION_BUNDLE_INVALID", e);
            }
        }
        return files;
    }

    static Map<String, byte[]> readBundle(InputStream bundle, List<String> wanted) throws IOException {
        Map<String, byte[]> files = new HashMap<>();
        try (ZipInputStream zip = new ZipInputStream(bundle)) {
            ZipEntry entry;
            while ((entry = zip.getNextEntry()) != null) {
                String name = normalize(entry.getName());
                if (entry.isDirectory() || !wanted.contains(name)) {
                    continue;
                }
                ByteArrayOutputStream buffer = new ByteArrayOutputStream();
                byte[] chunk = new byte[8192];
                int read;
                int total = 0;
                while ((read = zip.read(chunk)) > 0) {
                    total += read;
                    if (total > MAX_MIGRATION_BYTES) {
                        throw new IOException("Migration file exceeds limit: " + name);
                    }
                    buffer.write(chunk, 0, read);
                }
                files.put(name, buffer.toByteArray());
            }
        }
        return files;
    }

    /** SHA-256 over UTF-8 text with CRLF normalized to LF and a leading BOM removed. */
    static String checksum(byte[] content) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            String normalized = new String(content, StandardCharsets.UTF_8);
            if (!normalized.isEmpty() && normalized.codePointAt(0) == 0xFEFF) {
                normalized = normalized.substring(1);
            }
            normalized = normalized.replace("\r\n", "\n");
            return "sha256:" + HexFormat.of().formatHex(
                    digest.digest(normalized.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private static String normalize(String path) {
        String normalized = path.replace('\\', '/');
        while (normalized.startsWith("./")) {
            normalized = normalized.substring(2);
        }
        return normalized;
    }

    private static String normalizeOrNull(String path) {
        return path == null || path.isBlank() ? null : normalize(path);
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value;
    }

    private static String quote(String identifier) {
        return "\"" + identifier.replace("\"", "\"\"") + "\"";
    }
}
