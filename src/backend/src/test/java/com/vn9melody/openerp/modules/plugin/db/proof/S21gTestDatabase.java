package com.vn9melody.openerp.modules.plugin.db.proof;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vn9melody.openerp.modules.plugin.datasource.TenantDatasourceService;
import com.vn9melody.openerp.modules.plugin.db.backup.FilesystemPluginDbBackupArtifactVerifier;
import com.vn9melody.openerp.modules.plugin.db.backup.PluginDbBackupArtifactVerifier;
import com.vn9melody.openerp.modules.plugin.db.backup.PluginDbBackupService;
import com.vn9melody.openerp.modules.plugin.db.backup.PluginDbControlSupport;
import com.vn9melody.openerp.modules.plugin.db.health.PluginDbHealthService;
import com.vn9melody.openerp.modules.plugin.db.restore.PluginDbRestoreService;
import com.vn9melody.openerp.modules.plugin.db.settings.PluginDbSettingsGate;
import com.vn9melody.openerp.modules.plugin.db.view.PluginDbContractViewService;
import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Assumptions;

/**
 * Disposable PostgreSQL 16.16 harness for Sprint 21 Package G
 * (TASK-608/616/617). It creates the {@code s21_dev_g} database from the real
 * baseline + V10.0.0 + V11.0.0/1/2 migrations, provisions the DBA roles and
 * one isolated {@code s21g_*} tenant/plugin fixture per test. It never touches
 * {@code openerp_dev} or {@code openerp_test}.
 */
public final class S21gTestDatabase {

    public static final String CONTAINER = System.getProperty("s21g.container",
            "openerp-postgres-primary");
    public static final String URL = System.getProperty("s21g.jdbc.url",
            "jdbc:postgresql://localhost:5432/s21_dev_g");
    public static final String ADMIN_USER = System.getProperty("s21g.db.user", "openerp");
    public static final String ADMIN_PASSWORD = System.getProperty("s21g.db.password",
            "openerp_dev_password");
    public static final String DATABASE = databaseName(URL);

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final String APP_PASSWORD = "s21g-" + UUID.randomUUID();
    private static boolean ready;
    private static Services services;

    private S21gTestDatabase() {}

    public static final class Fixture {
        public final UUID tenantId;
        public final UUID catalogId;
        public final String pluginKey;
        public final String schema;
        public final String keyId;
        public final String ownerRole;
        public final String appRole;
        public final String backupRole;
        public final String readerRole;

        Fixture(UUID tenantId, UUID catalogId, String pluginKey, String schema, String keyId) {
            this.tenantId = tenantId;
            this.catalogId = catalogId;
            this.pluginKey = pluginKey;
            this.schema = schema;
            this.keyId = keyId;
            this.ownerRole = schema + "_owner";
            this.appRole = schema + "_app";
            this.backupRole = schema + "_backup";
            this.readerRole = "tenant_" + tenantId.toString().replace("-", "").substring(0, 8)
                    + "_reader";
        }
    }

    public record Services(PluginDbControlSupport control, PluginDbBackupService backup,
                           PluginDbBackupProofService proof, PluginDbHealthService health,
                           PluginDbRestoreService restore, PluginDbSettingsGate settingsGate,
                           TenantDatasourceService datasource,
                           PluginDbContractViewService contracts) {}

    public static void assumeAvailable() {
        try (Connection ignored = DriverManager.getConnection(serverUrl("postgres"),
                ADMIN_USER, ADMIN_PASSWORD)) {
            // available
        } catch (SQLException e) {
            Assumptions.assumeTrue(false, "PostgreSQL s21g test server is not available");
        }
        boolean docker = dockerAvailable();
        Assumptions.assumeTrue(docker, "Docker CLI is required for pg_dump/pg_restore");
    }

    public static synchronized void ensure() {
        if (ready) {
            return;
        }
        try {
            createDatabase();
            try (Connection server = DriverManager.getConnection(serverUrl("postgres"),
                    ADMIN_USER, ADMIN_PASSWORD)) {
                applyFile(server, repoRoot().resolve(
                        "docker/postgres/init/03-create-runtime-roles.sql"));
                applyFile(server, repoRoot().resolve(
                        "docker/postgres/init/04-create-plugin-db-roles.sql"));
                execute(server, "ALTER ROLE openerp_app PASSWORD " + literal(APP_PASSWORD));
                execute(server, "REVOKE CREATE, CONNECT ON DATABASE " + quote(DATABASE)
                        + " FROM PUBLIC");
                execute(server, "GRANT CONNECT ON DATABASE " + quote(DATABASE)
                        + " TO openerp, openerp_app, openerp_provisioner");
                execute(server, "GRANT CONNECT ON DATABASE " + quote(DATABASE)
                        + " TO openerp_control WITH GRANT OPTION");
            }
            try (Connection connection = DriverManager.getConnection(URL, ADMIN_USER,
                    ADMIN_PASSWORD)) {
                boolean present = queryLong(connection,
                        "SELECT count(*) FROM pg_class c JOIN pg_namespace n"
                                + " ON n.oid = c.relnamespace WHERE n.nspname = 'core_meta'"
                                + " AND c.relname = 'plugin_db_backup'") > 0;
                if (!present) {
                    Path root = repoRoot();
                    applyFile(connection, root.resolve(
                            "src/backend/src/test/resources/s21/00_fixture_baseline.sql"));
                    applyFile(connection, root.resolve(
                            "src/backend/src/main/resources/db/migration/"
                                    + "V10.0.0__core_rls_tenant_isolation.sql"));
                    applyFile(connection, root.resolve(
                            "src/backend/src/main/resources/db/migration/"
                                    + "V11.0.0__plugin_direct_db_control_plane.sql"));
                    applyFile(connection, root.resolve(
                            "src/backend/src/main/resources/db/migration/"
                                    + "V11.0.1__plugin_data_access_mode.sql"));
                    applyFile(connection, root.resolve(
                            "src/backend/src/main/resources/db/migration/"
                                    + "V11.0.2__plugin_core_read_contract_views.sql"));
                }
            }
            services = buildServices();
            ready = true;
        } catch (Exception e) {
            throw new IllegalStateException("Cannot prepare the s21_dev_g test database", e);
        }
    }

    public static Services services() {
        ensure();
        return services;
    }

    public static String appPassword() {
        return APP_PASSWORD;
    }

    public static String jdbcUrl() {
        return URL;
    }

    public static Connection adminConnection() throws SQLException {
        return DriverManager.getConnection(URL, ADMIN_USER, ADMIN_PASSWORD);
    }

    public static Connection appConnection() throws SQLException {
        return DriverManager.getConnection(URL, "openerp_app", APP_PASSWORD);
    }

    public static String serverUrl(String database) {
        return "jdbc:postgresql://" + authority(URL) + "/" + database;
    }

    public static String databaseName(String url) {
        String withoutQuery = url;
        int query = withoutQuery.indexOf('?');
        if (query > 0) {
            withoutQuery = withoutQuery.substring(0, query);
        }
        return withoutQuery.substring(withoutQuery.lastIndexOf('/') + 1);
    }

    public static Path repoRoot() {
        Path current = Paths.get(System.getProperty("user.dir")).toAbsolutePath();
        while (current != null) {
            if (Files.exists(current.resolve(
                    "docker/postgres/init/03-create-runtime-roles.sql"))) {
                return current;
            }
            current = current.getParent();
        }
        throw new IllegalStateException("Cannot locate the repository root");
    }

    public static Fixture createFixture(String pluginBase) throws SQLException {
        return createFixture(pluginBase, true);
    }

    /** Exact plugin key is required by code-owned contract specs (e.g. employee). */
    public static Fixture createFixtureExact(String pluginKey) throws SQLException {
        return createFixture(pluginKey, false);
    }

    private static Fixture createFixture(String pluginBase, boolean appendSuffix)
            throws SQLException {
        ensure();
        Services services = services();
        UUID tenantId = UUID.randomUUID();
        UUID catalogId = UUID.randomUUID();
        String suffix = Long.toHexString(System.nanoTime());
        String pluginKey = appendSuffix
                ? (pluginBase + "-" + suffix).toLowerCase(Locale.ROOT) : pluginBase;
        String schema = services.datasource().ensureDatasource(tenantId, pluginKey).schema();
        String keyId = "s21g-key-" + suffix;
        try (Connection admin = adminConnection()) {
            admin.setAutoCommit(false);
            try {
                execute(admin, "INSERT INTO public.tenants (id) VALUES ('" + tenantId + "')");
                execute(admin, "INSERT INTO public.plugin_catalog (id, plugin_key) VALUES ('"
                        + catalogId + "', " + literal(pluginKey) + ")");
                execute(admin, "INSERT INTO public.tenant_plugins"
                        + " (id, tenant_id, catalog_id, plugin_key, status, storage_schema)"
                        + " VALUES (gen_random_uuid(), '" + tenantId + "', '" + catalogId
                        + "', " + literal(pluginKey) + ", 'ACTIVE', " + literal(schema) + ")");
                for (String role : List.of(schema + "_owner", schema + "_app",
                        schema + "_backup", readerRole(tenantId))) {
                    execute(admin, "GRANT " + quote(role)
                            + " TO openerp_control WITH ADMIN TRUE, INHERIT FALSE, SET FALSE");
                }
                execute(admin, "SET LOCAL ROLE openerp_migrator");
                execute(admin, "SET LOCAL ROLE " + quote(schema + "_owner"));
                execute(admin, "CREATE TABLE " + quote(schema)
                        + ".plg_backup_probe (id uuid PRIMARY KEY, tenant_id uuid NOT NULL,"
                        + " label varchar(32) NOT NULL)");
                execute(admin, "CREATE SEQUENCE " + quote(schema) + ".plg_backup_probe_seq");
                for (int index = 1; index <= 4; index++) {
                    execute(admin, "INSERT INTO " + quote(schema)
                            + ".plg_backup_probe (id, tenant_id, label) VALUES"
                            + " (gen_random_uuid(), '" + tenantId + "', 'row-" + index + "')");
                }
                execute(admin, "RESET ROLE");
                execute(admin, "INSERT INTO core_meta.plugin_db_backup_key"
                        + " (key_id, tenant_id, plugin_key, encryption, status, kms_ref,"
                        + " created_by) VALUES (" + literal(keyId) + ", '" + tenantId + "', "
                        + literal(pluginKey) + ", 'AGE_X25519', 'ACTIVE',"
                        + " 'kms://s21g/test-only', 's21g-test')");
                admin.commit();
            } catch (Exception e) {
                try {
                    admin.rollback();
                } catch (SQLException ignored) {
                    // best effort
                }
                throw e;
            }
        }
        return new Fixture(tenantId, catalogId, pluginKey, schema, keyId);
    }

    public static void cleanup(Fixture fixture) {
        if (fixture == null) {
            return;
        }
        try (Connection admin = adminConnection()) {
            List<String> roles = new ArrayList<>();
            try (PreparedStatement statement = admin.prepareStatement(
                    "SELECT role_name FROM core_meta.plugin_db_role_binding WHERE tenant_id = ?")) {
                statement.setObject(1, fixture.tenantId);
                try (ResultSet rows = statement.executeQuery()) {
                    while (rows.next()) {
                        roles.add(rows.getString(1));
                    }
                }
            }
            execute(admin, "DELETE FROM core_meta.plugin_db_backup_attestation a USING "
                    + "core_meta.plugin_db_backup b WHERE a.backup_id = b.id AND b.tenant_id = '"
                    + fixture.tenantId + "'");
            execute(admin, "DELETE FROM core_meta.plugin_db_restore_run WHERE tenant_id = '"
                    + fixture.tenantId + "'");
            execute(admin, "DELETE FROM core_meta.plugin_db_backup WHERE tenant_id = '"
                    + fixture.tenantId + "'");
            execute(admin, "DELETE FROM core_meta.plugin_db_health WHERE tenant_id = '"
                    + fixture.tenantId + "'");
            execute(admin, "DELETE FROM core_meta.plugin_db_backup_key WHERE tenant_id = '"
                    + fixture.tenantId + "'");
            execute(admin, "DELETE FROM core_meta.plugin_cross_plugin_grant WHERE tenant_id = '"
                    + fixture.tenantId + "'");
            execute(admin, "DELETE FROM core_meta.plugin_db_audit WHERE tenant_id = '"
                    + fixture.tenantId + "'");
            execute(admin, "DELETE FROM core_meta.plugin_db_role_binding WHERE tenant_id = '"
                    + fixture.tenantId + "'");
            for (String role : roles) {
                dropRole(admin, role);
            }
            execute(admin, "DROP SCHEMA IF EXISTS " + quote(fixture.schema) + " CASCADE");
            for (String role : List.of(fixture.ownerRole, fixture.appRole, fixture.backupRole,
                    fixture.readerRole)) {
                dropRole(admin, role);
            }
            execute(admin, "DELETE FROM public.tenant_plugins WHERE tenant_id = '"
                    + fixture.tenantId + "'");
            execute(admin, "DELETE FROM public.plugin_catalog WHERE id = '"
                    + fixture.catalogId + "'");
            execute(admin, "DELETE FROM public.tenants WHERE id = '" + fixture.tenantId + "'");
        } catch (SQLException e) {
            System.err.println("S21G_CLEANUP_WARNING tenant=" + fixture.tenantId
                    + " state=" + e.getSQLState() + " message=" + e.getMessage());
        }
    }

    public static void createDrillDatabase(String database, String schema) throws SQLException {
        try (Connection server = DriverManager.getConnection(serverUrl("postgres"),
                ADMIN_USER, ADMIN_PASSWORD)) {
            execute(server, "DROP DATABASE IF EXISTS " + quote(database) + " WITH (FORCE)");
            execute(server, "CREATE DATABASE " + quote(database) + " OWNER openerp");
            execute(server, "REVOKE CREATE, CONNECT ON DATABASE " + quote(database)
                    + " FROM PUBLIC");
            execute(server, "GRANT CONNECT ON DATABASE " + quote(database)
                    + " TO openerp, openerp_app, openerp_provisioner");
            execute(server, "GRANT CONNECT ON DATABASE " + quote(database)
                    + " TO openerp_control WITH GRANT OPTION");
        }
        try (Connection drill = DriverManager.getConnection(serverUrl(database),
                ADMIN_USER, ADMIN_PASSWORD)) {
            execute(drill, "CREATE SCHEMA " + quote(schema) + " AUTHORIZATION "
                    + quote(schema + "_owner"));
        }
    }

    public static void dropDatabase(String database) {
        try (Connection server = DriverManager.getConnection(serverUrl("postgres"),
                ADMIN_USER, ADMIN_PASSWORD)) {
            execute(server, "DROP DATABASE IF EXISTS " + quote(database) + " WITH (FORCE)");
        } catch (SQLException e) {
            System.err.println("S21G_DROP_DATABASE_WARNING db=" + database + " state="
                    + e.getSQLState());
        }
    }

    public static byte[] dockerPgDump(String database, String schema) throws Exception {
        return docker(false, null, "pg_dump", "-U", ADMIN_USER, "-d", database,
                "--format=custom", "--no-owner", "--no-privileges",
                "--schema=" + schema, "--exclude-table=api_*_v");
    }

    public static void dockerPgRestore(String database, String role, String owner, String schema,
                                       boolean clean, byte[] dump) throws Exception {
        List<String> args = new ArrayList<>(List.of("pg_restore", "-U", role, "-d", database,
                "--role=" + owner, "--no-owner", "--no-privileges",
                "--schema=" + schema, "-j", "1"));
        String suffix = Long.toHexString(System.nanoTime());
        String dumpFile = "/tmp/s21g_dump_" + suffix;
        docker(true, dump, "sh", "-c", "cat > " + dumpFile);
        // S-21: pg_dump --exclude-table does not reliably exclude VIEW entries
        // on PostgreSQL 16.16, so the contract views are removed from the TOC
        // list before restore (Core reprovisions them afterwards).
        String list = new String(docker(false, null, "pg_restore", "--list", dumpFile),
                StandardCharsets.UTF_8);
        StringBuilder filtered = new StringBuilder();
        boolean filteredAny = false;
        for (String line : list.split("\\R")) {
            if (line.contains(" VIEW ") && line.contains("api_")) {
                filtered.append("; ").append(line).append('\n');
                filteredAny = true;
            } else {
                filtered.append(line).append('\n');
            }
        }
        if (filteredAny) {
            String listFile = "/tmp/s21g_restore_" + suffix + ".list";
            docker(true, filtered.toString().getBytes(StandardCharsets.UTF_8),
                    "sh", "-c", "cat > " + listFile);
            args.add("-L");
            args.add(listFile);
        }
        if (clean) {
            args.add("--clean");
            args.add("--if-exists");
        }
        args.add(dumpFile);
        docker(false, null, args.toArray(String[]::new));
    }

    public static boolean dockerAvailable() {
        try {
            Process process = new ProcessBuilder("docker", "version", "--format", "{{.Server.Version}}")
                    .redirectErrorStream(true).start();
            return process.waitFor(10, TimeUnit.SECONDS) && process.exitValue() == 0;
        } catch (Exception e) {
            return false;
        }
    }

    private static byte[] docker(boolean stdin, byte[] input, String... command)
            throws Exception {
        List<String> args = new ArrayList<>();
        args.add("docker");
        args.add("exec");
        if (stdin) {
            args.add("-i");
        }
        args.add(CONTAINER);
        args.addAll(List.of(command));
        Process process = new ProcessBuilder(args).start();
        if (stdin && input != null) {
            process.getOutputStream().write(input);
            process.getOutputStream().close();
        }
        byte[] out = process.getInputStream().readAllBytes();
        byte[] err = process.getErrorStream().readAllBytes();
        int rc = process.waitFor();
        if (rc != 0) {
            throw new IllegalStateException("docker " + String.join(" ", command)
                    + " failed rc=" + rc + " stderr="
                    + new String(err, StandardCharsets.UTF_8));
        }
        return out;
    }

    public static String sha256(byte[] value) throws Exception {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value));
    }

    public static void execute(Connection connection, String sql) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.execute(sql);
        }
    }

    /** Runs a count as a SET LOCAL ROLE without leaving the admin session changed. */
    public static long queryLongViaRole(Connection connection, String role, String sql)
            throws SQLException {
        boolean autoCommit = connection.getAutoCommit();
        connection.setAutoCommit(false);
        try {
            execute(connection, "SET LOCAL ROLE " + quote(role));
            long value = queryLong(connection, sql);
            execute(connection, "RESET ROLE");
            connection.rollback();
            return value;
        } finally {
            connection.setAutoCommit(autoCommit);
        }
    }

    /**
     * Queries a contract view as a real session_user mapped in
     * {@code plugin_db_role_binding}: the stable consumer {@code _app} role is
     * only a privilege carrier, while the plugin login role carries the tenant
     * mapping used by {@code op_plugin_tenant()}.
     */
    public static String queryStringViaLoginRole(Connection connection, UUID tenantId,
                                                 String consumerPlugin, String sql)
            throws SQLException {
        String suffix = Long.toHexString(System.nanoTime());
        String role = "s21g_viewer_" + suffix;
        String consumerSchema = "tenant_"
                + tenantId.toString().replace("-", "").substring(0, 8) + "_" + consumerPlugin;
        boolean autoCommit = connection.getAutoCommit();
        connection.setAutoCommit(true);
        try {
            execute(connection, "CREATE ROLE " + quote(role) + " NOLOGIN NOSUPERUSER"
                    + " NOBYPASSRLS NOCREATEDB NOCREATEROLE");
            execute(connection, "GRANT " + quote(consumerSchema + "_app") + " TO "
                    + quote(role));
            execute(connection, "GRANT EXECUTE ON FUNCTION public.op_plugin_tenant() TO "
                    + quote(role));
            execute(connection, "INSERT INTO core_meta.plugin_db_role_binding"
                    + " (role_name, tenant_id, plugin_key, schema_name, status, settings_status)"
                    + " VALUES (" + literal(role) + ", '" + tenantId + "', "
                    + literal(consumerPlugin) + ", " + literal(consumerSchema)
                    + ", 'ACTIVE', 'APPLIED')");
            execute(connection, "SET SESSION AUTHORIZATION " + quote(role));
            String value;
            try {
                value = queryString(connection, sql);
            } finally {
                execute(connection, "RESET SESSION AUTHORIZATION");
            }
            return value;
        } finally {
            try {
                execute(connection, "DELETE FROM core_meta.plugin_db_role_binding WHERE role_name = "
                        + literal(role));
                execute(connection, "DROP ROLE IF EXISTS " + quote(role));
            } catch (SQLException ignored) {
                // best effort cleanup
            }
            connection.setAutoCommit(autoCommit);
        }
    }

    public static long queryLong(Connection connection, String sql) throws SQLException {
        try (Statement statement = connection.createStatement();
             ResultSet rows = statement.executeQuery(sql)) {
            rows.next();
            return rows.getLong(1);
        }
    }

    public static String queryString(Connection connection, String sql) throws SQLException {
        try (Statement statement = connection.createStatement();
             ResultSet rows = statement.executeQuery(sql)) {
            return rows.next() ? rows.getString(1) : null;
        }
    }

    public static void applyFile(Connection connection, Path file) throws SQLException {
        try {
            String sql = Files.readString(file, StandardCharsets.UTF_8);
            execute(connection, sql);
        } catch (IOException e) {
            throw new IllegalStateException("Cannot read SQL file " + file, e);
        }
    }

    private static void createDatabase() throws SQLException {
        try (Connection server = DriverManager.getConnection(serverUrl("postgres"),
                ADMIN_USER, ADMIN_PASSWORD)) {
            boolean exists = queryLong(server,
                    "SELECT count(*) FROM pg_database WHERE datname = " + literal(DATABASE)) > 0;
            if (!exists) {
                execute(server, "CREATE DATABASE " + quote(DATABASE) + " OWNER openerp");
            }
        }
    }

    private static Services buildServices() throws Exception {
        ObjectMapper mapper = MAPPER;
        TenantDatasourceService datasource = new TenantDatasourceService();
        set(datasource, "jdbcUrl", URL);
        set(datasource, "provisioningUsername", Optional.of(ADMIN_USER));
        set(datasource, "provisioningPassword", Optional.of(ADMIN_PASSWORD));
        set(datasource, "provisionerUsername", Optional.empty());
        set(datasource, "provisionerPassword", Optional.empty());
        set(datasource, "datasourceUsername", Optional.of(ADMIN_USER));
        set(datasource, "datasourcePassword", Optional.of(ADMIN_PASSWORD));
        set(datasource, "schemaPrefix", "tenant_");
        set(datasource, "runtimeMode", "container");
        set(datasource, "provisionerRole", "openerp_provisioner");
        set(datasource, "migratorRole", "openerp_migrator");

        PluginDbContractViewService contracts = new PluginDbContractViewService();
        set(contracts, "datasourceService", datasource);
        set(contracts, "objectMapper", mapper);
        set(contracts, "migratorRole", "openerp_migrator");
        set(contracts, "provisionerRole", "openerp_provisioner");
        set(contracts, "schemaPrefix", "tenant_");
        set(contracts, "lockTimeoutMs", 5000L);

        PluginDbControlSupport control = new PluginDbControlSupport();
        set(control, "objectMapper", mapper);
        set(control, "jdbcUrl", URL);
        set(control, "datasourceUsername", Optional.of("openerp_app"));
        set(control, "datasourcePassword", Optional.of(APP_PASSWORD));
        set(control, "provisioningUsername", Optional.of(ADMIN_USER));
        set(control, "provisioningPassword", Optional.of(ADMIN_PASSWORD));
        set(control, "controlRole", "openerp_control");
        set(control, "migratorRole", "openerp_migrator");
        set(control, "verifierRole", "openerp_verifier");
        set(control, "schemaPrefix", "tenant_");
        set(control, "endpointHost", Optional.of("localhost"));
        set(control, "endpointPort", 5432);
        set(control, "endpointDatabase", Optional.of(DATABASE));
        set(control, "sslMode", "disable");
        set(control, "configuredBackupRoot",
                Paths.get(System.getProperty("java.io.tmpdir"), "s21g-backups").toString());
        set(control, "healthReportIntervalSeconds", 60L);
        set(control, "healthStaleMultiplier", 3L);
        set(control, "configuredDrillDatabase", "");
        set(control, "drillCleanupAfterComplete", false);

        PluginDbBackupArtifactVerifier verifier = new FilesystemPluginDbBackupArtifactVerifier();
        PluginDbBackupService backup = new PluginDbBackupService();
        set(backup, "support", control);
        set(backup, "artifactVerifier", verifier);

        PluginDbBackupProofService proof = new PluginDbBackupProofService();
        set(proof, "support", control);
        set(proof, "artifactVerifier", verifier);
        set(proof, "proofTokenTtlSeconds", 300);

        PluginDbHealthService health = new PluginDbHealthService();
        set(health, "support", control);

        PluginDbRestoreService restore = new PluginDbRestoreService();
        set(restore, "support", control);
        set(restore, "contractViewService", contracts);
        set(restore, "credentialService", null);

        PluginDbSettingsGate gate = new PluginDbSettingsGate();
        set(gate, "datasourceService", datasource);
        set(gate, "objectMapper", mapper);
        set(gate, "jdbcUrl", URL);
        set(gate, "dbaUsername", Optional.of(ADMIN_USER));
        set(gate, "dbaPassword", Optional.of(ADMIN_PASSWORD));
        set(gate, "controlRole", "openerp_control");
        set(gate, "migratorRole", "openerp_migrator");
        set(gate, "settingsDeadlineSeconds", 900L);

        return new Services(control, backup, proof, health, restore, gate, datasource, contracts);
    }

    public static void configureDrillDatabase(String database) throws Exception {
        set(services().control(), "configuredDrillDatabase", database);
    }

    public static void configureDrillCleanup(boolean cleanup) throws Exception {
        set(services().control(), "drillCleanupAfterComplete", cleanup);
    }

    private static void dropRole(Connection admin, String role) {
        try {
            execute(admin, "ALTER ROLE " + quote(role) + " NOLOGIN VALID UNTIL 'now'");
            execute(admin, "REVOKE ALL ON DATABASE " + quote(DATABASE) + " FROM " + quote(role));
            execute(admin, "DROP OWNED BY " + quote(role) + " CASCADE");
            execute(admin, "DROP ROLE IF EXISTS " + quote(role));
        } catch (SQLException e) {
            // a fixture cleanup must not mask the test result
        }
    }

    private static void set(Object target, String field, Object value) throws Exception {
        Field declared = target.getClass().getDeclaredField(field);
        declared.setAccessible(true);
        declared.set(target, value);
    }

    private static String readerRole(UUID tenantId) {
        return "tenant_" + tenantId.toString().replace("-", "").substring(0, 8) + "_reader";
    }

    private static String authority(String url) {
        String prefix = "jdbc:postgresql://";
        String rest = url.substring(prefix.length());
        int slash = rest.indexOf('/');
        return slash > 0 ? rest.substring(0, slash) : rest;
    }

    private static String quote(String identifier) {
        return "\"" + identifier.replace("\"", "\"\"") + "\"";
    }

    private static String literal(String value) {
        return "'" + value.replace("'", "''") + "'";
    }
}
