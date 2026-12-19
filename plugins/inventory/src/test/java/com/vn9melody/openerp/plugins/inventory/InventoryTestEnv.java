package com.vn9melody.openerp.plugins.inventory;

import io.quarkus.test.common.QuarkusTestResourceLifecycleManager;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.util.LinkedHashMap;
import java.util.Map;
import org.flywaydb.core.Flyway;

/**
 * Real PostgreSQL + Redis test harness for the inventory module.
 *
 * <p>Uses a dedicated database ({@code openerp_test_s13_r4}) that is recreated and
 * migrated from the existing backend Flyway migration files (no new migration or
 * DDL is introduced). Credentials come from environment variables or the
 * gitignored local {@code .env}; values are never printed or logged. Never touches
 * the {@code openerp} or other existing databases.</p>
 */
public class InventoryTestEnv implements QuarkusTestResourceLifecycleManager {

    public static final String TEST_DB = "openerp_test_s13_r4";

    public static String dbUrl() {
        return "jdbc:postgresql://" + pgHost() + ":" + pgPort() + "/" + TEST_DB;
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

    @Override
    public Map<String, String> start() {
        Map<String, String> fileEnv = readDotEnv();
        String pgHost = pgHost();
        String pgPort = pgPort();
        String pgUser = pgUser();
        String pgPassword = dbPassword();
        String redisHost = envOrDefault("OPENERP_TEST_REDIS_HOST", fileEnv, "localhost");
        String redisPort = envOrDefault("OPENERP_TEST_REDIS_PORT", fileEnv, "6379");
        String redisPassword = firstNonBlank(
            System.getenv("OPENERP_TEST_REDIS_PASSWORD"),
            fileEnv.get("OPENERP_REDIS_PASSWORD"),
            "openerp_redis_password");

        try {
            recreateAndMigrate(pgHost, pgPort, pgUser, pgPassword);
        } catch (Exception e) {
            throw new IllegalStateException("Cannot prepare dedicated test database " + TEST_DB, e);
        }

        Map<String, String> overrides = new LinkedHashMap<>();
        overrides.put("quarkus.datasource.jdbc.url",
            "jdbc:postgresql://" + pgHost + ":" + pgPort + "/" + TEST_DB);
        overrides.put("quarkus.datasource.username", pgUser);
        overrides.put("quarkus.datasource.password", pgPassword);
        overrides.put("quarkus.redis.hosts",
            "redis://:" + redisPassword + "@" + redisHost + ":" + redisPort + "/1");
        return overrides;
    }

    private static void recreateAndMigrate(String host, String port, String user, String password)
            throws Exception {
        String adminUrl = "jdbc:postgresql://" + host + ":" + port + "/postgres";
        try (Connection connection = DriverManager.getConnection(adminUrl, user, password);
             Statement statement = connection.createStatement()) {
            statement.execute("DROP DATABASE IF EXISTS \"" + TEST_DB + "\" WITH (FORCE)");
            statement.execute("CREATE DATABASE \"" + TEST_DB + "\" OWNER \"" + user + "\"");
        }
        Path root = repoRoot();
        Path migrations = root.resolve("src/backend/src/main/resources/db/migration");
        if (!Files.isDirectory(migrations)) {
            throw new IllegalStateException("Existing migration directory not found: " + migrations);
        }
        Flyway.configure()
            .dataSource("jdbc:postgresql://" + host + ":" + port + "/" + TEST_DB, user, password)
            .locations("filesystem:" + migrations.toAbsolutePath().toString().replace('\\', '/'))
            .cleanDisabled(true)
            .load()
            .migrate();
    }

    private static Path repoRoot() {
        Path dir = Path.of("").toAbsolutePath();
        for (int i = 0; i < 6 && dir != null; i++) {
            if (Files.isDirectory(dir.resolve("src/backend/src/main/resources/db/migration"))) {
                return dir;
            }
            dir = dir.getParent();
        }
        throw new IllegalStateException("Repository root (src/backend/...) not found from " + Path.of("").toAbsolutePath());
    }

    private static Map<String, String> readDotEnv() {
        Map<String, String> out = new LinkedHashMap<>();
        try {
            Path root = repoRoot();
            Path file = root.resolve(".env");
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

    @Override
    public void stop() {
        // Dedicated test DB is intentionally left for inspection; next run recreates it.
    }
}
