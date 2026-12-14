package com.vn9melody.openerp.modules.plugin.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.vn9melody.openerp.modules.plugin.artifact.ArtifactStorage;
import com.vn9melody.openerp.modules.plugin.datasource.TenantDatasourceService;
import io.quarkus.test.InjectMock;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * BUG-329 / HANDOFF-S21-039 real PostgreSQL 16 evidence:
 *
 * <ol>
 *   <li>the published {@code document-template} V1.0.1 seed migration is byte
 *       identical to HEAD {@code bd8b9f4b} (checksum {@code 28ef...}) and runs
 *       as the schema owner without any tenant GUC, thanks to the minimal
 *       column-level {@code SELECT (id)} grant on {@code public.tenants};</li>
 *   <li>a tenant installed with the legacy history ({@code 1.0.0},
 *       {@code 1.0.1 = 28ef...}) upgrades through the real
 *       {@link PluginMigrationExecutor} without a checksum mismatch and
 *       receives V1.0.2 (BUG-328), so DIRECT role-bound reads see the tenant
 *       rows and unbound roles see none;</li>
 *   <li>the grant stays column-level and only on {@code public.tenants.id}.</li>
 * </ol>
 *
 * <p>No H2 and no mocked repository: the tests use the real PostgreSQL test
 * database, the real migration files from the repository and the real
 * provisioner -&gt; migrator -&gt; owner role chain.</p>
 */
@QuarkusTest
public class DocumentTemplateUpgradeImmutableMigrationPgTest {

    private static final String PLUGIN_KEY = "document-template";
    private static final String V100 = "V1.0.0__document_template_schema.sql";
    private static final String V101 = "V1.0.1__system_seeded_templates.sql";
    private static final String V102 = "V1.0.2__tenant_rls_role_binding.sql";
    private static final String LEGACY_V101_CHECKSUM =
            "sha256:28ef372dac8d552306a71c6cd39440d01e1499f2571d83f178987eb49de1dbda";

    @Inject
    PluginMigrationExecutor executor;

    @Inject
    TenantDatasourceService datasourceService;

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

    private UUID tenantId;
    private String suffix;
    private String schema;
    private JsonNode manifest;
    private Map<String, byte[]> migrationFiles;
    private final List<String> loginRoles = new ArrayList<>();

    @BeforeEach
    void setUp() throws Exception {
        suffix = Long.toHexString(System.nanoTime());
        tenantId = UUID.randomUUID();
        insertTenant(tenantId, "w9-" + suffix);
        schema = datasourceService.ensureDatasource(tenantId, PLUGIN_KEY).schema();
        manifest = objectMapper.readTree(repoRoot()
                .resolve("plugins").resolve(PLUGIN_KEY).resolve("plugin.json").toFile());
        migrationFiles = new LinkedHashMap<>();
        for (JsonNode migration : manifest.path("migrations")) {
            migrationFiles.put(migration.path("file").asText(), readMigration(migration.path("file").asText()));
        }
    }

    @AfterEach
    void tearDown() {
        for (String login : loginRoles) {
            deleteBinding(login);
            executeQuietly("REVOKE \"" + schema + "_app\" FROM \"" + login + "\"");
            dropRole(login);
        }
        dropSchemaArtifacts(schema);
        executeQuietly("DELETE FROM public.tenants WHERE id = '" + tenantId + "'");
        executeQuietly("DELETE FROM core_meta.plugin_migration_run WHERE tenant_id = '" + tenantId + "'");
        executeQuietly("DELETE FROM core_meta.plugin_db_audit WHERE tenant_id = '" + tenantId + "'");
    }

    @Test
    void revertedV101MatchesHeadChecksumAndIsTheOnlyImmutableChange() throws Exception {
        JsonNode entry = migrationEntry("1.0.1");
        assertEquals(V101, entry.path("file").asText());
        assertEquals(LEGACY_V101_CHECKSUM, entry.path("checksum").asText(),
                "plugin.json V1.0.1 checksum must be restored to the published value");
        assertEquals(LEGACY_V101_CHECKSUM,
                PluginMigrationExecutor.checksum(migrationFiles.get(V101)),
                "V1.0.1 file bytes must match the published checksum");
        assertEquals("sha256:34eaa4925d8fc1be366690b5d3f12d764f1a5b10458f072cf70b60e3fd3dc764",
                PluginMigrationExecutor.checksum(migrationFiles.get(V102)),
                "V1.0.2 entry/checksum must stay untouched");
        System.out.println("[S21-039] V1.0.1 checksum=" + LEGACY_V101_CHECKSUM
                + " V1.0.2 checksum=sha256:34eaa4925d8fc1be366690b5d3f12d764f1a5b10458f072cf70b60e3fd3dc764");
    }

    @Test
    void freshInstallRunsRevertedV101AsOwnerWithoutTenantGuc() throws Exception {
        List<String> applied = new ArrayList<>();
        try (Connection connection = datasourceService.openProvisionerConnection()) {
            connection.setAutoCommit(false);
            try (Statement statement = connection.createStatement()) {
                statement.execute("SET LOCAL ROLE openerp_migrator");
                statement.execute("SET LOCAL ROLE \"" + schema + "_owner\"");
                statement.execute("SET LOCAL search_path = \"" + schema + "\", pg_catalog");
                try (ResultSet rows = statement.executeQuery(
                        "SELECT current_user, current_setting('app.current_tenant_id', true),"
                                + " (SELECT rolsuper FROM pg_roles WHERE rolname = current_user)")) {
                    assertTrue(rows.next());
                    assertEquals(schema + "_owner", rows.getString(1));
                    String guc = rows.getString(2);
                    assertTrue(guc == null || guc.isBlank(),
                            "fresh install must not set app.current_tenant_id, got: " + guc);
                    assertFalse(rows.getBoolean(3), "migration must run as the non-superuser schema owner");
                }
                for (String file : List.of(V100, V101, V102)) {
                    statement.execute(new String(migrationFiles.get(file), StandardCharsets.UTF_8));
                    applied.add(file);
                }
            }
            connection.commit();
        }

        assertEquals(List.of(V100, V101, V102), applied);
        assertPoliciesBoundToRoleFunction();
        assertEquals(2L, count("SELECT count(*) FROM " + q(schema) + ".plg_doctpl_templates"
                + " WHERE tenant_id = '" + tenantId + "'"),
                "V1.0.1 must seed two system templates for the resolved tenant");
        assertEquals(2L, count("SELECT count(*) FROM " + q(schema) + ".plg_doctpl_template_versions"
                + " WHERE tenant_id = '" + tenantId + "'"));
        assertEquals(tenantId.toString(), scalar("SELECT DISTINCT tenant_id::text FROM "
                + q(schema) + ".plg_doctpl_templates"));
        assertColumnGrantOnlyOnTenantId(schema + "_owner", false);
        System.out.println("[S21-039] fresh install PASS schema=" + schema
                + " owner=" + schema + "_owner guc=<unset>")
        ;
        System.out.println("[S21-039] fresh install seeded templates=2 versions=2 policies=16 op_plugin_tenant");
    }

    @Test
    void nonSuperuserProvisionerRunsRevertedV101UnderOwner() throws Exception {
        Assumptions.assumeTrue(roleExists("openerp_provisioner"),
                "DBA bootstrap role openerp_provisioner is missing");
        Assumptions.assumeTrue(provisionerHasNoPassword(),
                "openerp_provisioner already has an ops-managed password; refusing to overwrite it");

        UUID secondTenant = UUID.randomUUID();
        insertTenant(secondTenant, "w9-prov-" + suffix);
        String secondSchema = datasourceService.ensureDatasource(secondTenant, PLUGIN_KEY).schema();
        String password = "s21w9-" + suffix;
        try {
            executeQuietly("GRANT CONNECT ON DATABASE " + q(currentDatabase())
                    + " TO openerp_provisioner");
            executeQuietly("ALTER ROLE openerp_provisioner PASSWORD '" + password + "'");
            try (Connection connection = DriverManager.getConnection(
                    jdbcUrl, "openerp_provisioner", password)) {
                connection.setAutoCommit(false);
                datasourceService.assertProvisionerReady(connection);
                try (Statement statement = connection.createStatement()) {
                    statement.execute("SET LOCAL ROLE openerp_migrator");
                    statement.execute("SET LOCAL ROLE \"" + secondSchema + "_owner\"");
                    statement.execute("SET LOCAL search_path = \"" + secondSchema + "\", pg_catalog");
                    try (ResultSet rows = statement.executeQuery(
                            "SELECT current_setting('app.current_tenant_id', true)")) {
                        assertTrue(rows.next());
                        String guc = rows.getString(1);
                        assertTrue(guc == null || guc.isBlank(), "provisioner chain must not set a tenant GUC");
                    }
                    statement.execute(new String(migrationFiles.get(V100), StandardCharsets.UTF_8));
                    statement.execute(new String(migrationFiles.get(V101), StandardCharsets.UTF_8));
                }
                connection.commit();
            }
            assertEquals(2L, count("SELECT count(*) FROM " + q(secondSchema) + ".plg_doctpl_templates"
                    + " WHERE tenant_id = '" + secondTenant + "'"),
                    "non-superuser provisioner chain must seed the tenant rows");
            System.out.println("[S21-039] provisioner login chain PASS schema=" + secondSchema
                    + " owner=" + secondSchema + "_owner templates=2");
        } finally {
            executeQuietly("ALTER ROLE openerp_provisioner PASSWORD NULL");
            dropSchemaArtifacts(secondSchema);
            executeQuietly("DELETE FROM public.tenants WHERE id = '" + secondTenant + "'");
        }
    }

    @Test
    void upgradeFromLegacyChecksumAppliesV102ThroughExecutor() throws Exception {
        // Legacy install: the tenant already has 1.0.0 + 1.0.1 (28ef...) and no 1.0.2.
        JsonNode legacyManifest = withoutV102(manifest);
        JsonNode legacyBundle = bundle("legacy", legacyManifest);
        assertEquals(2, executor.migrate(tenantId, PLUGIN_KEY, "1.0.1", legacyManifest,
                legacyBundle, schema), "legacy install must apply exactly 1.0.0 and 1.0.1");
        assertEquals(LEGACY_V101_CHECKSUM, historyChecksum("1.0.1"));
        assertEquals(0L, count("SELECT count(*) FROM " + q(schema)
                + ".plugin_schema_history WHERE version = '1.0.2'"));

        // Upgrade with the current manifest: only 1.0.2 is applied, no mismatch.
        JsonNode currentBundle = bundle("current", manifest);
        assertEquals(1, executor.migrate(tenantId, PLUGIN_KEY, "1.0.2", manifest,
                currentBundle, schema), "upgrade must apply only V1.0.2");
        assertEquals("APPLIED", historyStatus("1.0.2"));
        assertEquals(LEGACY_V101_CHECKSUM, historyChecksum("1.0.1"),
                "V1.0.1 history row must keep the published checksum");
        assertPoliciesBoundToRoleFunction();

        String boundRole = "pdb_s21w9_b_" + suffix;
        String unboundRole = "pdb_s21w9_u_" + suffix;
        String password = "S21W9#" + suffix;
        createLoginRole(boundRole, password, schema + "_app");
        createLoginRole(unboundRole, password, schema + "_app");
        execute("INSERT INTO core_meta.plugin_db_role_binding"
                + " (role_name, tenant_id, plugin_key, schema_name, status, settings_status)"
                + " VALUES ('" + boundRole + "', '" + tenantId + "', '" + PLUGIN_KEY + "', '"
                + schema + "', 'ACTIVE', 'APPLIED')");
        grantExecuteOnRoleFunction(boundRole, unboundRole);

        try (Connection bound = DriverManager.getConnection(jdbcUrl, boundRole, password);
             Connection unbound = DriverManager.getConnection(jdbcUrl, unboundRole, password)) {
            assertEquals("", scalar(bound,
                    "SELECT coalesce(current_setting('app.tenant_id', true), '')"),
                    "DIRECT sessions must not rely on the legacy GUC");
            assertEquals(tenantId.toString(),
                    scalar(bound, "SELECT public.op_plugin_tenant()::text"));
            assertEquals("", scalar(unbound, "SELECT coalesce(public.op_plugin_tenant()::text, '')"));
            assertEquals(2L, count(bound, "SELECT count(*) FROM " + q(schema)
                    + ".plg_doctpl_templates"), "bound DIRECT role must see both seeded templates");
            assertEquals(1L, count(bound, "SELECT count(DISTINCT tenant_id) FROM " + q(schema)
                    + ".plg_doctpl_templates"));
            assertEquals(0L, count(unbound, "SELECT count(*) FROM " + q(schema)
                    + ".plg_doctpl_templates"), "unbound role must read 0 rows");
            System.out.println("[S21-039] upgrade PASS history=1.0.0,1.0.1(28ef...),1.0.2"
                    + " boundRows=" + count(bound, "SELECT count(*) FROM " + q(schema)
                    + ".plg_doctpl_templates") + " unboundRows=0 policies=16 op_plugin_tenant");
        }
    }

    @Test
    void tenantLookupGrantIsColumnLevelOnly() throws Exception {
        String owner = schema + "_owner";
        assertColumnGrantOnlyOnTenantId(owner, false);
        assertEquals(0L, count("SELECT count(*) FROM information_schema.role_table_grants"
                + " WHERE table_schema = 'public' AND table_name = 'tenants'"
                + " AND grantee = '" + owner + "'"),
                "owner must not receive table-level privileges on public.tenants");
        assertEquals("false", scalar("SELECT rolbypassrls::text FROM pg_roles WHERE rolname = '"
                + owner + "'"), "schema owner must not gain BYPASSRLS");
        assertEquals("false", scalar("SELECT rolbypassrls::text FROM pg_roles WHERE rolname ="
                + " 'openerp_provisioner'"));
        assertColumnGrantOnlyOnTenantId("openerp_provisioner", true);
        assertEquals(0L, count("SELECT count(*) FROM information_schema.role_table_grants"
                + " WHERE table_schema = 'public' AND table_name = 'tenants'"
                + " AND grantee = 'openerp_provisioner'"),
                "provisioner must not receive table-level privileges on public.tenants");
        System.out.println("[S21-039] grants PASS owner/provisioner: only SELECT(id) on public.tenants");
    }

    private void assertPoliciesBoundToRoleFunction() throws Exception {
        List<String> tables = new ArrayList<>();
        try (Connection connection = datasourceService.openProvisionerConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT tablename, qual, with_check FROM pg_policies"
                             + " WHERE schemaname = ? AND policyname LIKE 'pol_%_tenant'")) {
            statement.setString(1, schema);
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    tables.add(rows.getString(1));
                    assertTrue(rows.getString(2).contains("op_plugin_tenant"),
                            rows.getString(1) + " USING must use op_plugin_tenant()");
                    assertFalse(rows.getString(2).contains("current_setting"),
                            rows.getString(1) + " USING must not use the legacy GUC");
                    assertTrue(rows.getString(3).contains("op_plugin_tenant"),
                            rows.getString(1) + " WITH CHECK must use op_plugin_tenant()");
                }
            }
        }
        assertEquals(16, tables.size(), "expected 16 bound policies, got: " + tables);
    }

    private void assertColumnGrantOnlyOnTenantId(String grantee, boolean expectGrantOption)
            throws Exception {
        List<String> columns = new ArrayList<>();
        try (Connection connection = datasourceService.openProvisionerConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT column_name, privilege_type, is_grantable"
                             + " FROM information_schema.role_column_grants"
                             + " WHERE table_schema = 'public' AND table_name = 'tenants'"
                             + " AND grantee = ?")) {
            statement.setString(1, grantee);
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    columns.add(rows.getString(1) + ":" + rows.getString(2) + ":" + rows.getString(3));
                }
            }
        }
        assertEquals(1, columns.size(), grantee + " must have exactly one column grant, got: " + columns);
        String grant = columns.get(0);
        assertTrue(grant.startsWith("id:SELECT:"), grantee + " may only SELECT (id): " + grant);
        assertEquals(expectGrantOption ? "YES" : "NO", grant.substring(grant.lastIndexOf(':') + 1),
                grantee + " grant option mismatch");
    }

    private JsonNode withoutV102(JsonNode source) {
        ObjectNode copy = objectMapper.createObjectNode();
        ArrayNode migrations = objectMapper.createArrayNode();
        for (JsonNode migration : source.path("migrations")) {
            if (!"1.0.2".equals(migration.path("version").asText())) {
                migrations.add(migration.deepCopy());
            }
        }
        copy.set("migrations", migrations);
        return copy;
    }

    private JsonNode migrationEntry(String version) {
        for (JsonNode migration : manifest.path("migrations")) {
            if (version.equals(migration.path("version").asText())) {
                return migration;
            }
        }
        throw new IllegalStateException("manifest entry missing for " + version);
    }

    private JsonNode bundle(String label, JsonNode source) throws Exception {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(output)) {
            for (JsonNode migration : source.path("migrations")) {
                String file = migration.path("file").asText();
                zip.putNextEntry(new ZipEntry(file));
                zip.write(migrationFiles.get(file));
                zip.closeEntry();
            }
        }
        byte[] bytes = output.toByteArray();
        String ref = "bundle/s21w9-" + label + "-" + suffix + ".zip";
        when(artifactStorage.open(ref)).thenAnswer(invocation -> new ByteArrayInputStream(bytes));
        return objectMapper.readTree("{\"artifact_ref\":\"" + ref + "\"}");
    }

    private void insertTenant(UUID id, String slug) throws Exception {
        try (Connection connection = datasourceService.openProvisionerConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "INSERT INTO public.tenants (id, slug, name) VALUES (?, ?, ?)")) {
            statement.setObject(1, id);
            statement.setString(2, slug + "-" + UUID.randomUUID().toString().substring(0, 8));
            statement.setString(3, "S21 W9 " + slug);
            statement.executeUpdate();
        }
    }

    private void createLoginRole(String role, String password, String memberOf) throws Exception {
        execute("CREATE ROLE \"" + role + "\" LOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE"
                + " PASSWORD '" + password + "'");
        loginRoles.add(role);
        execute("GRANT CONNECT ON DATABASE " + q(currentDatabase()) + " TO \"" + role + "\"");
        execute("GRANT \"" + memberOf + "\" TO \"" + role + "\"");
        execute("GRANT USAGE ON SCHEMA " + q(schema) + " TO \"" + role + "\"");
    }

    private void grantExecuteOnRoleFunction(String... roles) throws Exception {
        for (String role : roles) {
            execute("GRANT EXECUTE ON FUNCTION public.op_plugin_tenant() TO \"" + role + "\"");
        }
    }

    private void dropSchemaArtifacts(String targetSchema) {
        if (targetSchema == null) {
            return;
        }
        executeQuietly("DROP SCHEMA IF EXISTS " + q(targetSchema) + " CASCADE");
        String owner = targetSchema + "_owner";
        if (roleExists(owner)) {
            executeQuietly("REVOKE \"" + owner + "\" FROM openerp_migrator");
        }
        dropRole(owner);
        dropRole(targetSchema + "_backup");
        dropRole(targetSchema + "_app");
        String rest = targetSchema.substring("tenant_".length());
        int separator = rest.indexOf('_');
        if (separator > 0) {
            dropRole("tenant_" + rest.substring(0, separator) + "_reader");
        }
    }

    private void dropRole(String role) {
        if (!roleExists(role)) {
            return;
        }
        executeQuietly("DROP OWNED BY \"" + role + "\" CASCADE");
        executeQuietly("DROP ROLE \"" + role + "\"");
    }

    private void deleteBinding(String role) {
        executeQuietly("DELETE FROM core_meta.plugin_db_role_binding WHERE role_name = '" + role + "'");
    }

    private boolean roleExists(String role) {
        try {
            return "1".equals(scalar("SELECT count(*)::text FROM pg_roles WHERE rolname = '"
                    + role + "'"));
        } catch (SQLException e) {
            return false;
        }
    }

    private boolean provisionerHasNoPassword() {
        try {
            return "true".equals(scalar("SELECT (rolpassword IS NULL)::text FROM pg_authid"
                    + " WHERE rolname = 'openerp_provisioner'"));
        } catch (SQLException e) {
            return false;
        }
    }

    private String historyChecksum(String version) throws Exception {
        return scalar("SELECT checksum FROM " + q(schema) + ".plugin_schema_history"
                + " WHERE version = '" + version + "'");
    }

    private String historyStatus(String version) throws Exception {
        return scalar("SELECT status FROM " + q(schema) + ".plugin_schema_history"
                + " WHERE version = '" + version + "'");
    }

    private String currentDatabase() throws Exception {
        return scalar("SELECT current_database()");
    }

    private String scalar(String sql) throws SQLException {
        try (Connection connection = datasourceService.openProvisionerConnection();
             Statement statement = connection.createStatement();
             ResultSet rows = statement.executeQuery(sql)) {
            assertTrue(rows.next(), "query returned no row: " + sql);
            return rows.getString(1);
        }
    }

    private String scalar(Connection connection, String sql) throws SQLException {
        try (Statement statement = connection.createStatement();
             ResultSet rows = statement.executeQuery(sql)) {
            assertTrue(rows.next(), "query returned no row: " + sql);
            return rows.getString(1);
        }
    }

    private long count(String sql) throws SQLException {
        return Long.parseLong(scalar(sql));
    }

    private long count(Connection connection, String sql) throws SQLException {
        return Long.parseLong(scalar(connection, sql));
    }

    private void execute(String sql) throws SQLException {
        try (Connection connection = datasourceService.openProvisionerConnection();
             Statement statement = connection.createStatement()) {
            statement.execute(sql);
        }
    }

    private void executeQuietly(String sql) {
        try (Connection connection = datasourceService.openProvisionerConnection();
             Statement statement = connection.createStatement()) {
            statement.execute(sql);
        } catch (Exception ignored) {
            // best-effort cleanup / guarded DDL
        }
    }

    private byte[] readMigration(String file) throws Exception {
        return Files.readAllBytes(repoRoot().resolve("plugins").resolve(PLUGIN_KEY)
                .resolve("migrations").resolve(file));
    }

    private static Path repoRoot() {
        Path current = Path.of("").toAbsolutePath();
        while (current != null && !Files.isDirectory(current.resolve("plugins"))) {
            current = current.getParent();
        }
        assertNotNull(current, "cannot locate repository root containing plugins/");
        return current;
    }

    private static String q(String identifier) {
        return "\"" + identifier.replace("\"", "\"\"") + "\"";
    }
}
