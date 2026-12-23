package com.vn9melody.openerp.plugins.crm.support;

import java.io.IOException;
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
import java.util.stream.Stream;
import org.flywaydb.core.Flyway;

/**
 * Real PostgreSQL test harness for TASK-805 (CRM migrations, RLS, append-only,
 * backfill). Each test class uses its own dedicated database
 * ({@code openerp_test_s14_805_*}); the shared {@code openerp}/{@code openerp_test}
 * databases and the TASK-804 database are never touched. Credentials come from
 * environment variables or the gitignored local {@code .env} and are never
 * printed or logged.
 */
public final class CrmDbTestSupport {

    /** The 41 CRM tables from DES-DB-S14-001 1.1 §3. */
    public static final List<String> CRM_TABLES = List.of(
            "crm_tenant_settings", "crm_lead_assignment_rules", "crm_duplicate_rules",
            "crm_pipelines", "crm_pipeline_stages", "crm_price_lists", "crm_price_list_items",
            "crm_sla_policies",
            "crm_accounts", "crm_leads", "crm_contacts", "crm_account_addresses",
            "crm_opportunities", "crm_credit_snapshots", "crm_quotations",
            "crm_quotation_versions", "crm_quotation_lines", "crm_contracts",
            "crm_sales_orders", "crm_sales_order_lines", "crm_contract_orders",
            "crm_payment_milestones", "crm_payment_receipts", "crm_payment_allocations",
            "crm_sales_returns", "crm_sales_return_lines", "crm_receivable_ledger",
            "crm_return_settlements", "crm_support_tickets", "crm_ticket_sla_events",
            "crm_csat_responses", "crm_activities", "crm_tasks",
            "crm_approval_history", "crm_field_diffs", "crm_lineage_edges",
            "crm_form_snapshots", "crm_workflow_links", "crm_document_links",
            "crm_email_logs", "crm_processed_events");

    /** The 7 append-only CRM tables (DES-DB-S14-001 1.1 §5.3). */
    public static final List<String> APPEND_ONLY_TABLES = List.of(
            "crm_receivable_ledger", "crm_approval_history", "crm_field_diffs",
            "crm_lineage_edges", "crm_form_snapshots", "crm_ticket_sla_events",
            "crm_processed_events");

    public static final String APP_USER = envOrDefault(
            "OPENERP_TEST_PG_APP_USER", readDotEnv(), "openerp_app");
    public static final String APP_PASSWORD = envOrDefault(
            "OPENERP_TEST_PG_APP_PASSWORD", readDotEnv(), "openerp_app_s22_test");

    private CrmDbTestSupport() {}

    public static String jdbcUrl(String database) {
        return "jdbc:postgresql://" + pgHost() + ":" + pgPort() + "/" + database;
    }

    public static String dbUser() {
        return pgUser();
    }

    public static String dbPassword() {
        return firstNonBlank(System.getenv("OPENERP_TEST_PG_PASSWORD"),
                readDotEnv().get("OPENERP_DB_PASSWORD"), "openerp_dev_password");
    }

    private static String pgHost() {
        return envOrDefault("OPENERP_TEST_PG_HOST", readDotEnv(), "localhost");
    }

    private static String pgPort() {
        return envOrDefault("OPENERP_TEST_PG_PORT", readDotEnv(), "5432");
    }

    private static String pgUser() {
        return envOrDefault("OPENERP_TEST_PG_USER", readDotEnv(), "openerp");
    }

    public static Path repoRoot() {
        Path dir = Path.of("").toAbsolutePath();
        for (int i = 0; i < 6 && dir != null; i++) {
            if (Files.isDirectory(dir.resolve("src/backend/src/main/resources/db/migration"))) {
                return dir;
            }
            dir = dir.getParent();
        }
        throw new IllegalStateException(
                "Repository root (src/backend/...) not found from " + Path.of("").toAbsolutePath());
    }

    public static Path migrationsDir() {
        Path migrations = repoRoot().resolve("src/backend/src/main/resources/db/migration");
        if (!Files.isDirectory(migrations)) {
            throw new IllegalStateException("Migration directory not found: " + migrations);
        }
        return migrations;
    }

    public static void recreateDatabase(String database) throws SQLException {
        validateIdentifier(database);
        try (Connection admin = DriverManager.getConnection(
                jdbcUrl("postgres"), pgUser(), dbPassword());
             Statement statement = admin.createStatement()) {
            statement.execute("DROP DATABASE IF EXISTS \"" + database + "\" WITH (FORCE)");
            statement.execute("CREATE DATABASE \"" + database + "\" OWNER \"" + pgUser() + "\"");
        }
    }

    public static void dropDatabaseQuietly(String database) {
        try {
            validateIdentifier(database);
            try (Connection admin = DriverManager.getConnection(
                    jdbcUrl("postgres"), pgUser(), dbPassword());
                 Statement statement = admin.createStatement()) {
                statement.execute("DROP DATABASE IF EXISTS \"" + database + "\" WITH (FORCE)");
            }
        } catch (Exception ignored) {
            // best effort cleanup
        }
    }

    public static void migrate(String database, String target) {
        var configuration = Flyway.configure()
                .dataSource(jdbcUrl(database), pgUser(), dbPassword())
                .locations("filesystem:" + migrationsDir().toAbsolutePath().toString().replace('\\', '/'))
                .cleanDisabled(true);
        if (target != null && !target.isBlank()) {
            configuration = configuration.target(target);
        }
        configuration.load().migrate();
    }

    /**
     * The dev image creates {@code openerp_app} without a password; tests that
     * prove fail-closed RLS through a direct non-superuser connection set a
     * test-only password on the role as the superuser owner (same approach as
     * the backend PostgresTestSupport).
     */
    public static void ensureAppPassword(String database) throws SQLException {
        String escaped = APP_PASSWORD.replace("'", "''");
        try (Connection connection = ownerConnection(database);
             Statement statement = connection.createStatement()) {
            statement.execute("ALTER ROLE " + APP_USER + " PASSWORD '" + escaped + "'");
        }
    }

    public static Connection ownerConnection(String database) throws SQLException {
        return DriverManager.getConnection(jdbcUrl(database), pgUser(), dbPassword());
    }

    public static Connection appConnection(String database) throws SQLException {
        return DriverManager.getConnection(jdbcUrl(database), APP_USER, APP_PASSWORD);
    }

    public static UUID createTenant(String database, String prefix) throws SQLException {
        UUID id = UUID.randomUUID();
        String slug = prefix + "-" + id.toString().substring(0, 8);
        try (Connection connection = ownerConnection(database);
             PreparedStatement ps = connection.prepareStatement(
                     "INSERT INTO tenants (id, slug, name, type) VALUES (?, ?, ?, 'BUSINESS')")) {
            ps.setObject(1, id);
            ps.setString(2, slug);
            ps.setString(3, "Tenant " + slug);
            ps.executeUpdate();
        }
        return id;
    }

    public static void setTenant(Connection connection, Object tenantId) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(
                "SELECT set_config('app.current_tenant_id', ?, true), set_config('app.tenant_id', ?, true)")) {
            String value = tenantId == null ? "" : tenantId.toString();
            ps.setString(1, value);
            ps.setString(2, value);
            ps.execute();
        }
    }

    public static long count(Connection connection, String sql, Object... params) throws SQLException {
        try (PreparedStatement ps = prepare(connection, sql, params);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getLong(1) : 0L;
        }
    }

    public static long countAsOwner(String database, String sql, Object... params) throws SQLException {
        try (Connection connection = ownerConnection(database)) {
            return count(connection, sql, params);
        }
    }

    public static String stringValue(Connection connection, String sql, Object... params)
            throws SQLException {
        List<String> values = strings(connection, sql, params);
        return values.isEmpty() ? null : values.get(0);
    }

    public static List<String> strings(Connection connection, String sql, Object... params)
            throws SQLException {
        List<String> values = new ArrayList<>();
        try (PreparedStatement ps = prepare(connection, sql, params);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                values.add(rs.getString(1));
            }
        }
        return values;
    }

    public static List<String> publicBaseTables(String database) throws SQLException {
        try (Connection connection = ownerConnection(database)) {
            return strings(connection,
                    "SELECT c.relname FROM pg_class c JOIN pg_namespace n ON n.oid = c.relnamespace "
                            + "WHERE n.nspname = 'public' AND c.relkind = 'r' ORDER BY c.relname");
        }
    }

    public static List<String> flywayVersions(String database) throws SQLException {
        try (Connection connection = ownerConnection(database)) {
            return strings(connection,
                    "SELECT version FROM flyway_schema_history WHERE success = true ORDER BY installed_rank");
        }
    }

    /** Executes a migration SQL file verbatim (used to prove idempotency on re-run). */
    public static void executeSqlFile(String database, String fileName) throws SQLException, IOException {
        Path file = migrationsDir().resolve(fileName);
        String sql = Files.readString(file, StandardCharsets.UTF_8);
        try (Connection connection = ownerConnection(database)) {
            connection.setAutoCommit(false);
            try (Statement statement = connection.createStatement()) {
                statement.execute(sql);
                connection.commit();
            } catch (SQLException e) {
                connection.rollback();
                throw e;
            }
        }
    }

    private static PreparedStatement prepare(Connection connection, String sql, Object... params)
            throws SQLException {
        PreparedStatement ps = connection.prepareStatement(sql);
        for (int i = 0; i < params.length; i++) {
            ps.setObject(i + 1, params[i]);
        }
        return ps;
    }

    private static Map<String, String> readDotEnv() {
        Map<String, String> out = new LinkedHashMap<>();
        try {
            Path file = repoRoot().resolve(".env");
            if (!Files.isRegularFile(file)) {
                return out;
            }
            for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
                String trimmed = line.trim();
                if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                    continue;
                }
                int eq = trimmed.indexOf('=');
                if (eq <= 0) {
                    continue;
                }
                String key = trimmed.substring(0, eq).trim();
                String value = trimmed.substring(eq + 1).trim();
                if (value.length() >= 2 && ((value.startsWith("\"") && value.endsWith("\""))
                        || (value.startsWith("'") && value.endsWith("'")))) {
                    value = value.substring(1, value.length() - 1);
                }
                out.put(key, value);
            }
        } catch (IOException | RuntimeException ignored) {
            // fall back to defaults / environment variables
        }
        return out;
    }

    private static String envOrDefault(String key, Map<String, String> fileEnv, String fallback) {
        return firstNonBlank(System.getenv(key), fileEnv.get(key), fallback);
    }

    private static String firstNonBlank(String... values) {
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        return "";
    }

    private static void validateIdentifier(String value) {
        if (value == null || !value.matches("[A-Za-z0-9_]+")) {
            throw new IllegalArgumentException("Unsafe database identifier: " + value);
        }
    }

    public static List<String> listFiles(Path dir) throws IOException {
        try (Stream<Path> files = Files.list(dir)) {
            return files.map(p -> p.getFileName().toString()).sorted().toList();
        }
    }
}
