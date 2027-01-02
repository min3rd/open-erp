package com.vn9melody.openerp.plugins.accounting;

import io.quarkus.test.common.QuarkusTestResourceLifecycleManager;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;
import org.flywaydb.core.Flyway;

/** Real PostgreSQL 16 + Redis 7 harness on dedicated DB openerp_test_s17. */
public class AccountingTestEnv implements QuarkusTestResourceLifecycleManager {

    public static final String DB = "openerp_test_s17";
    private static final Map<String, String> DOTENV = readDotEnv();

    public static final String HOST = env("OPENERP_TEST_PG_HOST", "localhost");
    public static final String PORT = env("OPENERP_TEST_PG_PORT", "5432");
    public static final String USER = env("OPENERP_TEST_PG_USER", "openerp");
    public static final String PASS = firstNonBlank(
            System.getenv("OPENERP_TEST_PG_PASSWORD"),
            DOTENV.get("OPENERP_DB_PASSWORD"),
            "openerp_dev_password");

    public static String jdbcUrl() {
        return "jdbc:postgresql://" + HOST + ":" + PORT + "/" + DB;
    }

    @Override
    public Map<String, String> start() {
        String adminUrl = "jdbc:postgresql://" + HOST + ":" + PORT + "/postgres";
        try (Connection conn = DriverManager.getConnection(adminUrl, USER, PASS);
             Statement st = conn.createStatement()) {
            st.execute("SELECT pg_terminate_backend(pid) FROM pg_stat_activity WHERE datname = '" + DB + "' AND pid <> pg_backend_pid()");
            st.execute("DROP DATABASE IF EXISTS " + DB);
            st.execute("CREATE DATABASE " + DB);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to recreate " + DB, e);
        }

        Path migrations = Path.of("../../src/backend/src/main/resources/db/migration").toAbsolutePath().normalize();
        if (!Files.isDirectory(migrations)) {
            migrations = Path.of("src/backend/src/main/resources/db/migration").toAbsolutePath().normalize();
        }
        Flyway.configure()
                .dataSource(jdbcUrl(), USER, PASS)
                .locations("filesystem:" + migrations)
                .schemas("public")
                .baselineOnMigrate(true)
                .load()
                .migrate();

        return Map.of(
                "quarkus.datasource.jdbc.url", jdbcUrl(),
                "quarkus.datasource.username", USER,
                "quarkus.datasource.password", PASS,
                "quarkus.redis.hosts", "redis://localhost:6379/10");
    }

    @Override
    public void stop() {}

    private static String env(String key, String fallback) {
        return firstNonBlank(System.getenv(key), DOTENV.get(key), fallback);
    }

    private static String firstNonBlank(String... values) {
        for (String v : values) {
            if (v != null && !v.isBlank()) return v.trim();
        }
        return "";
    }

    private static Map<String, String> readDotEnv() {
        Map<String, String> map = new HashMap<>();
        for (String rel : new String[]{"../../.env", ".env"}) {
            Path p = Path.of(rel).toAbsolutePath().normalize();
            if (!Files.isRegularFile(p)) continue;
            try {
                for (String line : Files.readAllLines(p, StandardCharsets.UTF_8)) {
                    String t = line.trim();
                    if (t.isEmpty() || t.startsWith("#")) continue;
                    int eq = t.indexOf('=');
                    if (eq <= 0) continue;
                    String k = t.substring(0, eq).trim();
                    String v = t.substring(eq + 1).trim();
                    if ((v.startsWith("\"") && v.endsWith("\"")) || (v.startsWith("'") && v.endsWith("'"))) {
                        v = v.substring(1, v.length() - 1);
                    }
                    map.putIfAbsent(k, v);
                }
            } catch (IOException ignored) {}
        }
        return map;
    }
}
